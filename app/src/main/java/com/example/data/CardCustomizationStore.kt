package com.example.data

import android.content.Context
import android.net.Uri
import com.example.domain.ArtworkInkMode
import com.example.domain.ArtworkOverlayPreset
import com.example.domain.CardArtworkCropConfig
import com.example.domain.CardArtworkMode
import com.example.domain.CardImageFitMode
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
    val localThumbnailFileName: String? = null,
    val artworkMode: String = CardArtworkMode.OFFICIAL.name,
    val artworkVariantId: String? = null,
    val cropZoom: Float = 1f,
    val cropOffsetX: Float = 0f,
    val cropOffsetY: Float = 0f,
    val cropRotationDegrees: Int = 0,
    val cropFitMode: String = CardImageFitMode.COVER.name,
    val overlayPreset: String = ArtworkOverlayPreset.AUTO.name,
    val overlayInkMode: String = ArtworkInkMode.AUTO.name,
    val artworkHasPrintedBranding: Boolean = false,
    val hideCustomBackground: Boolean = false,
    val customRulesSummary: String? = null,
    val lastUpdatedIso: String? = null
) {
    val resolvedArtworkMode: CardArtworkMode
        get() = when {
            !localBackgroundFileName.isNullOrBlank() && artworkMode.equals("CUSTOM", ignoreCase = true) -> CardArtworkMode.CUSTOM
            !localBackgroundFileName.isNullOrBlank() && !hideCustomBackground && artworkMode.isBlank() -> CardArtworkMode.CUSTOM
            else -> CardArtworkMode.OFFICIAL
        }

    val cropConfig: CardArtworkCropConfig
        get() = CardArtworkCropConfig(
            zoom = cropZoom.coerceIn(1f, 3.5f),
            offsetXFraction = cropOffsetX.coerceIn(-1f, 1f),
            offsetYFraction = cropOffsetY.coerceIn(-1f, 1f),
            rotationDegrees = cropRotationDegrees,
            fitMode = CardImageFitMode.fromStored(cropFitMode),
            overlayPreset = ArtworkOverlayPreset.fromStored(overlayPreset),
            overlayInkMode = ArtworkInkMode.fromStored(overlayInkMode),
            artworkHasPrintedBranding = artworkHasPrintedBranding
        )
}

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
            localThumbnailFileName = existing.localThumbnailFileName,
            artworkMode = existing.artworkMode,
            artworkVariantId = existing.artworkVariantId,
            cropZoom = existing.cropZoom,
            cropOffsetX = existing.cropOffsetX,
            cropOffsetY = existing.cropOffsetY,
            cropRotationDegrees = existing.cropRotationDegrees,
            cropFitMode = existing.cropFitMode,
            hideCustomBackground = existing.hideCustomBackground
        )
        saveConfig(userId, cardId, cleared)
    }

    /**
     * Switches between Official Card Design and My Custom Design without deleting saved photos
     * or altering financial data.
     */
    fun setArtworkMode(userId: String, cardId: String, mode: CardArtworkMode) {
        val existing = getConfig(userId, cardId) ?: CardCustomConfig()
        val effectiveMode = if (mode == CardArtworkMode.CUSTOM && existing.localBackgroundFileName.isNullOrBlank()) {
            CardArtworkMode.OFFICIAL
        } else {
            mode
        }
        saveConfig(
            userId,
            cardId,
            existing.copy(
                artworkMode = effectiveMode.name,
                hideCustomBackground = effectiveMode == CardArtworkMode.OFFICIAL
            )
        )
    }

    /**
     * Persists the user's selected physical card design variant (e.g., Classic vs Modern / Rose Gold).
     */
    fun setArtworkVariant(userId: String, cardId: String, variantId: String) {
        val existing = getConfig(userId, cardId) ?: CardCustomConfig()
        saveConfig(userId, cardId, existing.copy(artworkVariantId = variantId.trim().takeIf { it.isNotBlank() }))
    }

    /**
     * Processes, validates, crops, optimizes (full + carousel thumbnail WebP), and securely stores
     * the user's physical card photo strictly inside private app storage.
     */
    fun saveProcessedCustomArtwork(
        userId: String,
        cardId: String,
        uri: Uri,
        cropConfig: CardArtworkCropConfig
    ): Result<CardArtworkImageProcessor.ProcessedCardArtwork> {
        val ctx = appContext ?: return Result.failure(IllegalStateException("Storage context unavailable."))
        val dir = File(ctx.filesDir, ARTWORK_DIR_NAME).apply { mkdirs() }
        val safeUser = userId.ifBlank { "local" }.replace(Regex("[^A-Za-z0-9_-]"), "_").take(8)
        val safeId = cardId.replace(Regex("[^A-Za-z0-9_-]"), "_")

        val result = CardArtworkImageProcessor.processAndSaveCardPhoto(
            context = ctx,
            sourceUri = uri,
            outputDir = dir,
            userPrefix = safeUser,
            safeCardId = safeId,
            cropConfig = cropConfig
        )

        result.onSuccess { processed ->
            val existing = getConfig(userId, cardId) ?: CardCustomConfig()
            // Remove previous private files for this card so unused sensitive photos never linger
            existing.localBackgroundFileName?.let { oldName ->
                if (oldName != processed.fullFileName) File(dir, oldName).delete()
            }
            existing.localThumbnailFileName?.let { oldThumb ->
                if (oldThumb != processed.thumbnailFileName) File(dir, oldThumb).delete()
            }
            saveConfig(
                userId,
                cardId,
                existing.copy(
                    localBackgroundFileName = processed.fullFileName,
                    localThumbnailFileName = processed.thumbnailFileName,
                    artworkMode = CardArtworkMode.CUSTOM.name,
                    cropZoom = cropConfig.zoom,
                    cropOffsetX = cropConfig.offsetXFraction,
                    cropOffsetY = cropConfig.offsetYFraction,
                    cropRotationDegrees = cropConfig.rotationDegrees,
                    cropFitMode = cropConfig.fitMode.name,
                    overlayPreset = cropConfig.overlayPreset.name,
                    overlayInkMode = cropConfig.overlayInkMode.name,
                    artworkHasPrintedBranding = cropConfig.artworkHasPrintedBranding,
                    hideCustomBackground = false
                )
            )
        }
        return result
    }

    /**
     * Backward-compatible wrapper used by quick pick flows.
     */
    fun copyPickedBackgroundImage(userId: String, cardId: String, uri: Uri): String? {
        return saveProcessedCustomArtwork(userId, cardId, uri, CardArtworkCropConfig())
            .getOrNull()?.fullFileName
    }

    /**
     * Permanently deletes both the full custom artwork and its carousel thumbnail from device
     * storage and resets the card to its official design.
     */
    fun clearCustomBackground(userId: String, cardId: String) {
        val existing = getConfig(userId, cardId) ?: CardCustomConfig()
        appContext?.let { ctx ->
            val dir = File(ctx.filesDir, ARTWORK_DIR_NAME)
            existing.localBackgroundFileName?.let { oldName ->
                File(dir, oldName).delete()
            }
            existing.localThumbnailFileName?.let { oldThumb ->
                File(dir, oldThumb).delete()
            }
        }
        saveConfig(
            userId,
            cardId,
            existing.copy(
                localBackgroundFileName = null,
                localThumbnailFileName = null,
                artworkMode = CardArtworkMode.OFFICIAL.name,
                cropZoom = 1f,
                cropOffsetX = 0f,
                cropOffsetY = 0f,
                cropRotationDegrees = 0,
                cropFitMode = CardImageFitMode.COVER.name,
                overlayPreset = ArtworkOverlayPreset.AUTO.name,
                overlayInkMode = ArtworkInkMode.AUTO.name,
                artworkHasPrintedBranding = false,
                hideCustomBackground = true
            )
        )
    }

    companion object {
        const val ARTWORK_DIR_NAME = "card_backgrounds"

        fun resolveBackgroundFile(context: Context, localBackgroundRef: String): File? {
            if (localBackgroundRef.isBlank()) return null
            val name = localBackgroundRef.removePrefix("local_bg:").trim()
            if (name.isBlank()) return null
            val file = File(File(context.filesDir, ARTWORK_DIR_NAME), name)
            return if (file.exists() && file.length() > 0L) file else null
        }

        fun resolveThumbnailFile(context: Context, thumbnailRef: String, fallbackFullRef: String = ""): File? {
            resolveBackgroundFile(context, thumbnailRef)?.let { return it }
            return resolveBackgroundFile(context, fallbackFullRef)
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
            c.localThumbnailFileName?.let { put("localThumbnailFileName", it) }
            put("artworkMode", c.artworkMode)
            c.artworkVariantId?.let { put("artworkVariantId", it) }
            put("cropZoom", c.cropZoom.toDouble())
            put("cropOffsetX", c.cropOffsetX.toDouble())
            put("cropOffsetY", c.cropOffsetY.toDouble())
            put("cropRotationDegrees", c.cropRotationDegrees)
            put("cropFitMode", c.cropFitMode)
            put("overlayPreset", c.overlayPreset)
            put("overlayInkMode", c.overlayInkMode)
            put("artworkHasPrintedBranding", c.artworkHasPrintedBranding)
            put("hideCustomBackground", c.hideCustomBackground)
            c.customRulesSummary?.let { put("customRulesSummary", it) }
            c.lastUpdatedIso?.let { put("lastUpdatedIso", it) }
        }.toString()

        private fun deserialize(raw: String): CardCustomConfig? = runCatching {
            val j = JSONObject(raw)
            fun optD(k: String): Double? = if (j.has(k) && !j.isNull(k)) j.getDouble(k) else null
            fun optS(k: String): String? = if (j.has(k) && !j.isNull(k)) j.optString(k).takeIf { it.isNotBlank() } else null
            val cur = optS("customRewardCurrency")?.let { runCatching { RewardCurrency.valueOf(it) }.getOrNull() }
            val legacyFile = optS("localBackgroundFileName")
            val legacyHide = j.optBoolean("hideCustomBackground", false)
            val defaultMode = if (!legacyFile.isNullOrBlank() && !legacyHide) CardArtworkMode.CUSTOM.name else CardArtworkMode.OFFICIAL.name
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
                localBackgroundFileName = legacyFile,
                localThumbnailFileName = optS("localThumbnailFileName"),
                artworkMode = optS("artworkMode") ?: defaultMode,
                artworkVariantId = optS("artworkVariantId"),
                cropZoom = (optD("cropZoom") ?: 1.0).toFloat().coerceIn(1f, 3.5f),
                cropOffsetX = (optD("cropOffsetX") ?: 0.0).toFloat().coerceIn(-1f, 1f),
                cropOffsetY = (optD("cropOffsetY") ?: 0.0).toFloat().coerceIn(-1f, 1f),
                cropRotationDegrees = j.optInt("cropRotationDegrees", 0),
                cropFitMode = optS("cropFitMode") ?: CardImageFitMode.COVER.name,
                overlayPreset = optS("overlayPreset") ?: ArtworkOverlayPreset.AUTO.name,
                overlayInkMode = optS("overlayInkMode") ?: ArtworkInkMode.AUTO.name,
                artworkHasPrintedBranding = j.optBoolean("artworkHasPrintedBranding", false),
                hideCustomBackground = legacyHide,
                customRulesSummary = optS("customRulesSummary"),
                lastUpdatedIso = optS("lastUpdatedIso")
            )
        }.getOrNull()
    }
}
