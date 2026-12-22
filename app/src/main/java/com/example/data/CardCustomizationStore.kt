package com.example.data

import android.content.Context
import android.net.Uri
import com.example.domain.RewardCurrency
import org.json.JSONObject
import java.io.File
import java.util.concurrent.ConcurrentHashMap

data class CardCustomConfig(
    val productOverrideId: String? = null,
    val customValuationCents: Double? = null,
    val customValuationLabel: String? = null,
    val customAnnualFee: Double? = null,
    val customRewardProgram: String? = null,
    val customRewardCurrency: RewardCurrency? = null,
    val customBaseRate: Double? = null,
    val customDiningRate: Double? = null,
    val customGroceryRate: Double? = null,
    val customTravelRate: Double? = null,
    val customGasRate: Double? = null,
    val customShoppingRate: Double? = null,
    val customColorHex: String? = null,
    val localBackgroundFileName: String? = null,
    val hideCustomBackground: Boolean = false,
    val customRulesSummary: String? = null,
    val lastUpdatedIso: String? = null
)

class CardCustomizationStore(private val appContext: Context? = null) {

    private val memoryStore = ConcurrentHashMap<String, CardCustomConfig>()
    private val prefs by lazy {
        appContext?.getSharedPreferences("cardwise_card_customizations", Context.MODE_PRIVATE)
    }

    private fun key(userId: String, cardId: String): String = "${userId.ifBlank { "local" }}_$cardId"

    fun getConfig(userId: String, cardId: String): CardCustomConfig? {
        if (cardId.isBlank()) return null
        val k = key(userId, cardId)
        memoryStore[k]?.let { return it }
        val raw = prefs?.getString(k, null) ?: return null
        val parsed = deserialize(raw) ?: return null
        memoryStore[k] = parsed
        return parsed
    }

    fun saveConfig(userId: String, cardId: String, config: CardCustomConfig) {
        if (cardId.isBlank()) return
        val k = key(userId, cardId)
        memoryStore[k] = config
        prefs?.edit()?.putString(k, serialize(config))?.apply()
    }

    fun clearProductOverrides(userId: String, cardId: String) {
        val existing = getConfig(userId, cardId) ?: return
        val cleared = CardCustomConfig(
            localBackgroundFileName = existing.localBackgroundFileName,
            hideCustomBackground = existing.hideCustomBackground
        )
        saveConfig(userId, cardId, cleared)
    }

    fun copyPickedBackgroundImage(userId: String, cardId: String, uri: Uri): String? {
        val ctx = appContext ?: return null
        return runCatching {
            val dir = File(ctx.filesDir, "card_backgrounds").apply { mkdirs() }
            val safeId = cardId.replace(Regex("[^A-Za-z0-9_-]"), "_")
            val fileName = "bg_${userId.take(8)}_${safeId}_${System.currentTimeMillis()}.jpg"
            val destFile = File(dir, fileName)
            ctx.contentResolver.openInputStream(uri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            if (destFile.exists() && destFile.length() > 0L) {
                // Clean up previous background image file for this card if present
                getConfig(userId, cardId)?.localBackgroundFileName?.let { oldName ->
                    if (oldName != fileName) {
                        File(dir, oldName).delete()
                    }
                }
                val current = getConfig(userId, cardId) ?: CardCustomConfig()
                saveConfig(
                    userId,
                    cardId,
                    current.copy(localBackgroundFileName = fileName, hideCustomBackground = false)
                )
                fileName
            } else {
                null
            }
        }.getOrNull()
    }

    fun clearCustomBackground(userId: String, cardId: String) {
        val existing = getConfig(userId, cardId) ?: CardCustomConfig()
        appContext?.let { ctx ->
            existing.localBackgroundFileName?.let { oldName ->
                File(File(ctx.filesDir, "card_backgrounds"), oldName).delete()
            }
        }
        saveConfig(userId, cardId, existing.copy(localBackgroundFileName = null, hideCustomBackground = true))
    }

    companion object {
        fun resolveBackgroundFile(context: Context, localBackgroundRef: String): File? {
            if (localBackgroundRef.isBlank()) return null
            val name = localBackgroundRef.removePrefix("local_bg:").trim()
            if (name.isBlank()) return null
            val file = File(File(context.filesDir, "card_backgrounds"), name)
            return if (file.exists() && file.length() > 0L) file else null
        }

        private fun serialize(c: CardCustomConfig): String = JSONObject().apply {
            c.productOverrideId?.let { put("productOverrideId", it) }
            c.customValuationCents?.let { put("customValuationCents", it) }
            c.customValuationLabel?.let { put("customValuationLabel", it) }
            c.customAnnualFee?.let { put("customAnnualFee", it) }
            c.customRewardProgram?.let { put("customRewardProgram", it) }
            c.customRewardCurrency?.let { put("customRewardCurrency", it.name) }
            c.customBaseRate?.let { put("customBaseRate", it) }
            c.customDiningRate?.let { put("customDiningRate", it) }
            c.customGroceryRate?.let { put("customGroceryRate", it) }
            c.customTravelRate?.let { put("customTravelRate", it) }
            c.customGasRate?.let { put("customGasRate", it) }
            c.customShoppingRate?.let { put("customShoppingRate", it) }
            c.customColorHex?.let { put("customColorHex", it) }
            c.localBackgroundFileName?.let { put("localBackgroundFileName", it) }
            put("hideCustomBackground", c.hideCustomBackground)
            c.customRulesSummary?.let { put("customRulesSummary", it) }
            c.lastUpdatedIso?.let { put("lastUpdatedIso", it) }
        }.toString()

        private fun deserialize(raw: String): CardCustomConfig? = runCatching {
            val j = JSONObject(raw)
            fun optD(k: String): Double? = if (j.has(k) && !j.isNull(k)) j.getDouble(k) else null
            fun optS(k: String): String? = if (j.has(k) && !j.isNull(k)) j.optString(k).takeIf { it.isNotBlank() } else null
            val cur = optS("customRewardCurrency")?.let { runCatching { RewardCurrency.valueOf(it) }.getOrNull() }
            CardCustomConfig(
                productOverrideId = optS("productOverrideId"),
                customValuationCents = optD("customValuationCents"),
                customValuationLabel = optS("customValuationLabel"),
                customAnnualFee = optD("customAnnualFee"),
                customRewardProgram = optS("customRewardProgram"),
                customRewardCurrency = cur,
                customBaseRate = optD("customBaseRate"),
                customDiningRate = optD("customDiningRate"),
                customGroceryRate = optD("customGroceryRate"),
                customTravelRate = optD("customTravelRate"),
                customGasRate = optD("customGasRate"),
                customShoppingRate = optD("customShoppingRate"),
                customColorHex = optS("customColorHex"),
                localBackgroundFileName = optS("localBackgroundFileName"),
                hideCustomBackground = j.optBoolean("hideCustomBackground", false),
                customRulesSummary = optS("customRulesSummary"),
                lastUpdatedIso = optS("lastUpdatedIso")
            )
        }.getOrNull()
    }
}
