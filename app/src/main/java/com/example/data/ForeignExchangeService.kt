package com.example.data

import android.content.Context
import android.util.Log
import com.example.domain.CountryCurrencyCatalog
import com.example.domain.ForeignExchangeEngine
import com.example.domain.FxSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

class ForeignExchangeService(
    context: Context? = null,
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()
) {
    private val prefs = context?.applicationContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadCachedSnapshot(fallbackUsdToInr: Double = 84.50): FxSnapshot {
        val manualOverrides = loadManualOverrides()
        val cachedJson = prefs?.getString(KEY_CACHED_RATES_JSON, null)
        val cachedDate = prefs?.getString(KEY_CACHED_DATE, "").orEmpty()
        val cachedTs = prefs?.getString(KEY_CACHED_TIMESTAMP, "").orEmpty()
        val cachedSource = prefs?.getString(KEY_CACHED_SOURCE, "CACHED").orEmpty()

        if (!cachedJson.isNullOrBlank()) {
            val map = parseFlatRatesJson(cachedJson)
            if (map.isNotEmpty()) {
                return FxSnapshot(
                    baseCurrency = "USD",
                    ratesFromUsd = map,
                    dateIso = cachedDate,
                    timestampIso = cachedTs,
                    source = "$cachedSource (cached)",
                    isEstimated = true,
                    manualOverrides = manualOverrides
                )
            }
        }
        return FxSnapshot(
            baseCurrency = "USD",
            ratesFromUsd = ForeignExchangeEngine.defaultFallbackRatesFromUsd(fallbackUsdToInr),
            dateIso = CountryCurrencyCatalog.todayIsoInZone(),
            timestampIso = "",
            source = "Offline reference",
            isEstimated = true,
            manualOverrides = manualOverrides
        )
    }

    suspend fun fetchLatestRates(fallbackUsdToInr: Double = 84.50): FxSnapshot = withContext(Dispatchers.IO) {
        val nowTs = nowUtcIso()
        val primary = fetchUrl("https://api.frankfurter.dev/v1/latest?base=USD")
            ?.let { ForeignExchangeEngine.parseFrankfurterJson(it, nowTs) }
        val secondary = if (primary == null) {
            fetchUrl("https://open.er-api.com/v6/latest/USD")
                ?.let { ForeignExchangeEngine.parseOpenErApiJson(it, nowTs) }
        } else null

        val live = primary ?: secondary
        val manual = loadManualOverrides()
        if (live != null) {
            val fullMap = ForeignExchangeEngine.defaultFallbackRatesFromUsd(fallbackUsdToInr) + live.ratesFromUsd
            val finalSnapshot = live.copy(ratesFromUsd = fullMap, manualOverrides = manual)
            saveSnapshotToCache(finalSnapshot)
            return@withContext finalSnapshot
        }

        val cached = loadCachedSnapshot(fallbackUsdToInr)
        return@withContext cached.copy(manualOverrides = manual, isEstimated = true)
    }

    suspend fun fetchHistoricalRates(dateIso: String, fallbackSnapshot: FxSnapshot): FxSnapshot = withContext(Dispatchers.IO) {
        val cleanDate = dateIso.trim().take(10)
        if (!cleanDate.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$"))) {
            return@withContext fallbackSnapshot
        }
        val cacheKey = "hist_$cleanDate"
        val cached = prefs?.getString(cacheKey, null)
        if (!cached.isNullOrBlank()) {
            val parsed = parseFlatRatesJson(cached)
            if (parsed.isNotEmpty()) {
                return@withContext FxSnapshot(
                    baseCurrency = "USD",
                    ratesFromUsd = parsed,
                    dateIso = cleanDate,
                    timestampIso = cleanDate,
                    source = "Frankfurter ECB ($cleanDate)",
                    isEstimated = false,
                    manualOverrides = loadManualOverrides()
                )
            }
        }
        val body = fetchUrl("https://api.frankfurter.dev/v1/$cleanDate?base=USD")
        val parsed = body?.let { ForeignExchangeEngine.parseFrankfurterJson(it, cleanDate) }
        if (parsed != null) {
            prefs?.edit()?.putString(cacheKey, serializeFlatRatesJson(parsed.ratesFromUsd))?.apply()
            return@withContext parsed.copy(manualOverrides = loadManualOverrides())
        }
        fallbackSnapshot
    }

    fun saveManualOverride(currencyCode: String, unitsPerUsd: Double) {
        if (!unitsPerUsd.isFinite() || unitsPerUsd <= 0.0) return
        val norm = CountryCurrencyCatalog.normalizeCurrencyCode(currencyCode)
        val current = loadManualOverrides().toMutableMap()
        current[norm] = unitsPerUsd
        prefs?.edit()?.putString(KEY_MANUAL_OVERRIDES, serializeFlatRatesJson(current))?.apply()
    }

    fun clearManualOverride(currencyCode: String) {
        val norm = CountryCurrencyCatalog.normalizeCurrencyCode(currencyCode)
        val current = loadManualOverrides().toMutableMap()
        current.remove(norm)
        prefs?.edit()?.putString(KEY_MANUAL_OVERRIDES, serializeFlatRatesJson(current))?.apply()
    }

    fun loadManualOverrides(): Map<String, Double> {
        val raw = prefs?.getString(KEY_MANUAL_OVERRIDES, null) ?: return emptyMap()
        return parseFlatRatesJson(raw)
    }

    private fun saveSnapshotToCache(snapshot: FxSnapshot) {
        prefs?.edit()
            ?.putString(KEY_CACHED_RATES_JSON, serializeFlatRatesJson(snapshot.ratesFromUsd))
            ?.putString(KEY_CACHED_DATE, snapshot.dateIso)
            ?.putString(KEY_CACHED_TIMESTAMP, snapshot.timestampIso)
            ?.putString(KEY_CACHED_SOURCE, snapshot.source)
            ?.apply()
    }

    private fun fetchUrl(url: String): String? {
        return try {
            val req = Request.Builder().url(url).get().build()
            httpClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) resp.body?.string() else null
            }
        } catch (e: Exception) {
            Log.w(TAG, "FX fetch failed for $url: ${e.message}")
            null
        }
    }

    private fun parseFlatRatesJson(raw: String): Map<String, Double> {
        return runCatching {
            val obj = JSONObject(raw)
            val map = LinkedHashMap<String, Double>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = obj.optDouble(k, -1.0)
                if (v.isFinite() && v > 0.0) {
                    map[CountryCurrencyCatalog.normalizeCurrencyCode(k)] = v
                }
            }
            map
        }.getOrDefault(emptyMap())
    }

    private fun serializeFlatRatesJson(map: Map<String, Double>): String {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
    }

    private fun nowUtcIso(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return fmt.format(Date())
    }

    companion object {
        private const val TAG = "ForeignExchangeService"
        private const val PREFS_NAME = "cardwise_fx_cache"
        private const val KEY_CACHED_RATES_JSON = "cached_rates_json"
        private const val KEY_CACHED_DATE = "cached_date"
        private const val KEY_CACHED_TIMESTAMP = "cached_timestamp"
        private const val KEY_CACHED_SOURCE = "cached_source"
        private const val KEY_MANUAL_OVERRIDES = "manual_overrides_json"
    }
}
