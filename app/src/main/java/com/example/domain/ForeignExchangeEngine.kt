package com.example.domain

import org.json.JSONObject
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.abs

data class FxSnapshot(
    val baseCurrency: String = "USD",
    val ratesFromUsd: Map<String, Double> = emptyMap(),
    val dateIso: String = "",
    val timestampIso: String = "",
    val source: String = "OFFLINE_FALLBACK",
    val isEstimated: Boolean = true,
    val manualOverrides: Map<String, Double> = emptyMap()
)

data class FxConversionBreakdown(
    val originalAmount: Double,
    val originalCurrency: String,
    val convertedAmount: Double,
    val targetCurrency: String,
    val effectiveCrossRate: Double,
    val fxFeePercent: Double,
    val fxFeeAmountInTarget: Double,
    val totalWithFeeInTarget: Double,
    val isEstimated: Boolean,
    val rateTimestamp: String,
    val source: String
)

data class FxSpreadAnalysis(
    val referenceSettlementAmount: Double,
    val actualSettlementAmount: Double,
    val referenceRate: Double,
    val issuerAppliedRate: Double,
    val spreadPercent: Double,
    val extraMarkupCost: Double
)

object ForeignExchangeEngine {

    private val mathCtx = MathContext.DECIMAL64

    fun defaultFallbackRatesFromUsd(usdToInrRate: Double = 84.50): Map<String, Double> = linkedMapOf(
        "USD" to 1.0,
        "INR" to (usdToInrRate.takeIf { it.isFinite() && it > 0.0 } ?: 84.50),
        "EUR" to 0.92,
        "GBP" to 0.79,
        "CAD" to 1.39,
        "AUD" to 1.54,
        "JPY" to 153.50,
        "SGD" to 1.34,
        "AED" to 3.6725,
        "CHF" to 0.88,
        "HKD" to 7.78,
        "NZD" to 1.67,
        "CNY" to 7.24,
        "KRW" to 1395.0,
        "MXN" to 20.20,
        "BRL" to 5.80,
        "SEK" to 10.70,
        "NOK" to 11.00,
        "DKK" to 6.88,
        "SAR" to 3.75,
        "QAR" to 3.64,
        "KWD" to 0.307,
        "BHD" to 0.376,
        "OMR" to 0.385,
        "MYR" to 4.45,
        "THB" to 34.50,
        "IDR" to 15850.0,
        "PHP" to 58.50,
        "VND" to 25400.0,
        "TWD" to 32.40,
        "ZAR" to 18.10,
        "ILS" to 3.68,
        "TRY" to 34.80,
        "PLN" to 4.05,
        "CZK" to 23.40,
        "HUF" to 382.0
    )

    fun effectiveRatesMap(
        snapshot: FxSnapshot,
        usdToInrRate: Double = 84.50
    ): Map<String, Double> {
        val merged = LinkedHashMap<String, Double>()
        merged.putAll(defaultFallbackRatesFromUsd(usdToInrRate))
        snapshot.ratesFromUsd.forEach { (k, v) ->
            if (v.isFinite() && v > 0.0) {
                merged[CountryCurrencyCatalog.normalizeCurrencyCode(k)] = v
            }
        }
        snapshot.manualOverrides.forEach { (k, v) ->
            if (v.isFinite() && v > 0.0) {
                merged[CountryCurrencyCatalog.normalizeCurrencyCode(k)] = v
            }
        }
        merged["USD"] = 1.0
        return merged
    }

    fun crossRate(
        fromCurrency: String,
        toCurrency: String,
        ratesFromUsd: Map<String, Double>,
        usdToInrRate: Double = 84.50
    ): Double {
        val from = CountryCurrencyCatalog.normalizeCurrencyCode(fromCurrency)
        val to = CountryCurrencyCatalog.normalizeCurrencyCode(toCurrency)
        if (from == to) return 1.0
        val table = GlobalCurrencyFormatter.buildEffectiveUsdRateTable(ratesFromUsd, usdToInrRate)
        val fromRate = table[from] ?: return 1.0
        val toRate = table[to] ?: return 1.0
        if (fromRate <= 0.0 || toRate <= 0.0) return 1.0
        return BigDecimal.valueOf(toRate)
            .divide(BigDecimal.valueOf(fromRate), mathCtx)
            .toDouble()
    }

    fun convertWithBreakdown(
        amount: Double,
        fromCurrency: String,
        toCurrency: String,
        snapshot: FxSnapshot,
        usdToInrRate: Double = 84.50,
        fxFeePercent: Double = 0.0
    ): FxConversionBreakdown {
        val from = CountryCurrencyCatalog.normalizeCurrencyCode(fromCurrency)
        val to = CountryCurrencyCatalog.normalizeCurrencyCode(toCurrency)
        val effectiveRates = effectiveRatesMap(snapshot, usdToInrRate)
        val rate = crossRate(from, to, effectiveRates, usdToInrRate)
        val converted = GlobalCurrencyFormatter.convert(
            amount = amount,
            fromCurrency = from,
            toCurrency = to,
            ratesFromUsd = effectiveRates,
            usdToInrRate = usdToInrRate
        )
        val appliedFeePct = if (from != to) fxFeePercent.coerceAtLeast(0.0) else 0.0
        val feeAmt = if (appliedFeePct > 0.0) {
            BigDecimal.valueOf(converted)
                .multiply(BigDecimal.valueOf(appliedFeePct), mathCtx)
                .divide(BigDecimal.valueOf(100.0), mathCtx)
                .setScale(GlobalCurrencyFormatter.minorUnitDigits(to), RoundingMode.HALF_UP)
                .toDouble()
        } else 0.0
        val totalWithFee = converted + feeAmt
        val hasDirectFeed = snapshot.ratesFromUsd.containsKey(from) && snapshot.ratesFromUsd.containsKey(to)
        val isManual = snapshot.manualOverrides.containsKey(from) || snapshot.manualOverrides.containsKey(to)
        val estimated = snapshot.isEstimated || (!hasDirectFeed && from != "USD" && to != "USD" && !isManual)

        return FxConversionBreakdown(
            originalAmount = amount,
            originalCurrency = from,
            convertedAmount = converted,
            targetCurrency = to,
            effectiveCrossRate = rate,
            fxFeePercent = appliedFeePct,
            fxFeeAmountInTarget = feeAmt,
            totalWithFeeInTarget = totalWithFee,
            isEstimated = estimated,
            rateTimestamp = snapshot.timestampIso.ifBlank { snapshot.dateIso },
            source = when {
                isManual -> "MANUAL_OVERRIDE"
                estimated -> "OFFLINE_ESTIMATED"
                else -> snapshot.source
            }
        )
    }

    /**
     * Compares an issuer's billed settlement amount against reference mid-market FX rate
     * to reveal hidden spread / markup percentages.
     */
    fun analyzeIssuerFxSpread(
        originalAmount: Double,
        settlementAmount: Double,
        referenceRate: Double
    ): FxSpreadAnalysis? {
        if (originalAmount <= 0.0 || settlementAmount <= 0.0 || referenceRate <= 0.0) return null
        val bdOrig = BigDecimal.valueOf(originalAmount)
        val bdSettle = BigDecimal.valueOf(settlementAmount)
        val bdRef = BigDecimal.valueOf(referenceRate)
        val refSettle = bdOrig.multiply(bdRef, mathCtx).toDouble()
        val appliedRate = bdSettle.divide(bdOrig, mathCtx).toDouble()
        val spreadPct = ((appliedRate - referenceRate) / referenceRate) * 100.0
        val extraCost = settlementAmount - refSettle
        if (!spreadPct.isFinite() || abs(spreadPct) > 500.0) return null
        return FxSpreadAnalysis(
            referenceSettlementAmount = refSettle,
            actualSettlementAmount = settlementAmount,
            referenceRate = referenceRate,
            issuerAppliedRate = appliedRate,
            spreadPercent = spreadPct,
            extraMarkupCost = extraCost
        )
    }

    fun parseFrankfurterJson(json: String, nowIso: String): FxSnapshot? {
        return runCatching {
            val obj = JSONObject(json)
            val base = CountryCurrencyCatalog.normalizeCurrencyCode(obj.optString("base", "USD"))
            val date = obj.optString("date", nowIso)
            val ratesObj = obj.optJSONObject("rates") ?: return null
            val map = LinkedHashMap<String, Double>()
            map[base] = 1.0
            val keys = ratesObj.keys()
            while (keys.hasNext()) {
                val code = keys.next()
                val v = ratesObj.optDouble(code, -1.0)
                if (v.isFinite() && v > 0.0) {
                    map[CountryCurrencyCatalog.normalizeCurrencyCode(code)] = v
                }
            }
            if (map.size < 3) return null
            FxSnapshot(
                baseCurrency = base,
                ratesFromUsd = map,
                dateIso = date,
                timestampIso = nowIso,
                source = "Frankfurter ECB",
                isEstimated = false
            )
        }.getOrNull()
    }

    fun parseOpenErApiJson(json: String, nowIso: String): FxSnapshot? {
        return runCatching {
            val obj = JSONObject(json)
            if (obj.optString("result") != "success") return null
            val ratesObj = obj.optJSONObject("rates") ?: return null
            val map = LinkedHashMap<String, Double>()
            val keys = ratesObj.keys()
            while (keys.hasNext()) {
                val code = keys.next()
                val v = ratesObj.optDouble(code, -1.0)
                if (v.isFinite() && v > 0.0) {
                    map[CountryCurrencyCatalog.normalizeCurrencyCode(code)] = v
                }
            }
            if (map.size < 3) return null
            FxSnapshot(
                baseCurrency = "USD",
                ratesFromUsd = map,
                dateIso = nowIso.take(10),
                timestampIso = nowIso,
                source = "Open Exchange Rates",
                isEstimated = false
            )
        }.getOrNull()
    }
}
