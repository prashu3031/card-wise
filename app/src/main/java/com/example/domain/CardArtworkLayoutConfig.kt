package com.example.domain

/**
 * Dynamic text placement presets available when customizing or uploading card artwork.
 * Default official cards use bespoke per-artwork configurations instead of a generic template.
 */
enum class ArtworkOverlayPreset(val label: String) {
    AUTO("Card Default"),
    BOTTOM_LEFT_CLEAR("Clear Right"),
    TOP_LEFT_CLEAR("Logo Top-Right"),
    MID_LEFT_OPEN("Mid-Left");

    companion object {
        fun fromStored(raw: String?): ArtworkOverlayPreset =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: AUTO
    }
}

/**
 * Ink polarity preference for dynamic overlays placed over card artwork.
 */
enum class ArtworkInkMode(val label: String) {
    AUTO("Auto"),
    LIGHT("Light"),
    DARK("Dark");

    companion object {
        fun fromStored(raw: String?): ArtworkInkMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: AUTO
    }
}

/**
 * Targeted, feather-soft readability wash placed strictly behind dynamic account text
 * so original artwork colors, logos, and network marks remain vibrant and unobstructed.
 */
enum class ArtworkScrimZone {
    NONE,
    BOTTOM_LEFT_DARK,
    BOTTOM_BAND_DARK,
    MID_LEFT_LIGHT_FROST,
    CUSTOM_PHOTO_DARK,
    CUSTOM_PHOTO_LIGHT
}

/**
 * Normalized anchor slot inside the 1.586:1 ISO/IEC 7810 ID-1 card frame (`0f..1f`).
 * Guarantees identical proportions across phones, foldables, and tablets.
 */
data class NormalizedCardSlot(
    val startFraction: Float,
    val topFraction: Float,
    val widthFraction: Float,
    val heightFraction: Float = 0.24f,
    val alignEnd: Boolean = false
)

/**
 * Artwork-aware rendering blueprint for a specific physical card design.
 * Avoids generic hardcoded coordinates so dynamic account info never overlaps
 * printed logos, chips, contactless marks, or network symbols.
 */
data class CardArtworkLayoutConfig(
    val layoutId: String,
    val usesDarkInk: Boolean = false,
    val printsIssuerAndName: Boolean = false,
    val printsChipAndContactless: Boolean = false,
    val printsNetworkMark: Boolean = false,
    val printsCardholderName: Boolean = false,
    val showMaskedLastFourOnly: Boolean = false,
    val useAmexNumberGrouping: Boolean = false,
    val maskedNumberSlot: NormalizedCardSlot,
    val paymentPrimarySlot: NormalizedCardSlot,
    /**
     * When null, due date & payment status are rendered compactly inline with [paymentPrimarySlot]
     * so bottom-right artwork (such as Mastercard circles) stays 100% unobstructed.
     */
    val paymentSecondarySlot: NormalizedCardSlot? = null,
    val scrimZone: ArtworkScrimZone = ArtworkScrimZone.NONE
)

object CardArtworkLayouts {

    /**
     * Chase Freedom Flex (`chase_freedom_flex_v2.webp`):
     * - Printed: Chase octagon + `freedom FLEX` (top-left), chip + contactless (mid-left),
     *   sparkle wave (diagonal), Mastercard logo (bottom-right).
     * - Safe areas: top-right (bare last 4), bottom-left (balance + due + status, clear of Mastercard).
     */
    val CHASE_FREEDOM_FLEX = CardArtworkLayoutConfig(
        layoutId = "chase_freedom_flex_official",
        usesDarkInk = false,
        printsIssuerAndName = true,
        printsChipAndContactless = true,
        printsNetworkMark = true,
        showMaskedLastFourOnly = true,
        maskedNumberSlot = NormalizedCardSlot(
            startFraction = 0.56f,
            topFraction = 0.105f,
            widthFraction = 0.37f,
            heightFraction = 0.14f,
            alignEnd = true
        ),
        paymentPrimarySlot = NormalizedCardSlot(
            startFraction = 0.065f,
            topFraction = 0.60f,
            widthFraction = 0.61f,
            heightFraction = 0.33f
        ),
        paymentSecondarySlot = null,
        scrimZone = ArtworkScrimZone.BOTTOM_LEFT_DARK
    )

    /**
     * Capital One Venture X (`capital_one_venture_x_v2.webp`):
     * - Printed: `Capital One` (top-right), chip + contactless (mid-left), `VENTURE X` (lower-left).
     * - Safe areas: top-left (bare last 4), bottom-left (balance below VENTURE X), bottom-right (due + status).
     */
    val CAPITAL_ONE_VENTURE_X = CardArtworkLayoutConfig(
        layoutId = "capital_one_venture_x_official",
        usesDarkInk = false,
        printsIssuerAndName = true,
        printsChipAndContactless = true,
        printsNetworkMark = true,
        showMaskedLastFourOnly = true,
        maskedNumberSlot = NormalizedCardSlot(
            startFraction = 0.07f,
            topFraction = 0.11f,
            widthFraction = 0.42f,
            heightFraction = 0.14f
        ),
        paymentPrimarySlot = NormalizedCardSlot(
            startFraction = 0.07f,
            topFraction = 0.70f,
            widthFraction = 0.48f,
            heightFraction = 0.24f
        ),
        paymentSecondarySlot = NormalizedCardSlot(
            startFraction = 0.55f,
            topFraction = 0.70f,
            widthFraction = 0.38f,
            heightFraction = 0.24f,
            alignEnd = true
        ),
        scrimZone = ArtworkScrimZone.BOTTOM_BAND_DARK
    )

    /**
     * Citi Strata (`citi_strata_v1.webp`):
     * - Printed: `citi STRATA` (top-left), contactless + chip (mid-left), flowing dark waves,
     *   `LINDA WALKER` (bottom-left), Mastercard logo (bottom-right).
     * - Safe areas: top-right (bare charcoal last 4), mid-left silver zone (balance + due + status,
     *   clear of chip above, cardholder name below, and Mastercard bottom-right).
     */
    val CITI_STRATA = CardArtworkLayoutConfig(
        layoutId = "citi_strata_official",
        usesDarkInk = true,
        printsIssuerAndName = true,
        printsChipAndContactless = true,
        printsNetworkMark = true,
        printsCardholderName = true,
        showMaskedLastFourOnly = true,
        maskedNumberSlot = NormalizedCardSlot(
            startFraction = 0.56f,
            topFraction = 0.105f,
            widthFraction = 0.37f,
            heightFraction = 0.14f,
            alignEnd = true
        ),
        paymentPrimarySlot = NormalizedCardSlot(
            startFraction = 0.055f,
            topFraction = 0.535f,
            widthFraction = 0.59f,
            heightFraction = 0.295f
        ),
        paymentSecondarySlot = null,
        scrimZone = ArtworkScrimZone.MID_LEFT_LIGHT_FROST
    )

    /**
     * American Express Hilton Honors (clean matte pearl placeholder):
     * - Authentic Amex front spacing with 15-digit grouped masking (`••••  ••••••  •XXXX`).
     */
    val AMEX_HILTON_HONORS = CardArtworkLayoutConfig(
        layoutId = "amex_hilton_honors_placeholder",
        usesDarkInk = true,
        printsIssuerAndName = false,
        printsChipAndContactless = false,
        printsNetworkMark = false,
        useAmexNumberGrouping = true,
        maskedNumberSlot = NormalizedCardSlot(
            startFraction = 0.28f,
            topFraction = 0.41f,
            widthFraction = 0.65f,
            heightFraction = 0.14f,
            alignEnd = true
        ),
        paymentPrimarySlot = NormalizedCardSlot(
            startFraction = 0.065f,
            topFraction = 0.67f,
            widthFraction = 0.49f,
            heightFraction = 0.25f
        ),
        paymentSecondarySlot = NormalizedCardSlot(
            startFraction = 0.55f,
            topFraction = 0.67f,
            widthFraction = 0.385f,
            heightFraction = 0.25f,
            alignEnd = true
        ),
        scrimZone = ArtworkScrimZone.NONE
    )

    fun resolveOfficialLayout(
        productId: String,
        isLightArtwork: Boolean,
        issuerLogoTopRight: Boolean,
        network: String
    ): CardArtworkLayoutConfig = when (productId) {
        "chase_freedom_flex" -> CHASE_FREEDOM_FLEX
        "capital_one_venture_x" -> CAPITAL_ONE_VENTURE_X
        "citi_strata" -> CITI_STRATA
        "amex_hilton_honors" -> AMEX_HILTON_HONORS
        else -> {
            val isAmex = network.equals("AMEX", ignoreCase = true)
            CardArtworkLayoutConfig(
                layoutId = "official_default_$productId",
                usesDarkInk = isLightArtwork,
                printsIssuerAndName = true,
                printsChipAndContactless = true,
                printsNetworkMark = true,
                showMaskedLastFourOnly = true,
                useAmexNumberGrouping = isAmex,
                maskedNumberSlot = if (issuerLogoTopRight) {
                    NormalizedCardSlot(0.07f, 0.11f, 0.42f, 0.14f)
                } else {
                    NormalizedCardSlot(0.56f, 0.105f, 0.37f, 0.14f, alignEnd = true)
                },
                paymentPrimarySlot = NormalizedCardSlot(0.065f, 0.60f, 0.60f, 0.32f),
                paymentSecondarySlot = null,
                scrimZone = if (isLightArtwork) ArtworkScrimZone.MID_LEFT_LIGHT_FROST else ArtworkScrimZone.BOTTOM_LEFT_DARK
            )
        }
    }

    fun resolveCustomLayout(
        preset: ArtworkOverlayPreset,
        inkMode: ArtworkInkMode,
        artworkHasPrintedBranding: Boolean,
        network: String,
        fallbackOfficial: CardArtworkLayoutConfig
    ): CardArtworkLayoutConfig {
        val usesDarkInk = when (inkMode) {
            ArtworkInkMode.DARK -> true
            ArtworkInkMode.LIGHT -> false
            ArtworkInkMode.AUTO -> if (artworkHasPrintedBranding) fallbackOfficial.usesDarkInk else false
        }
        val scrim = if (usesDarkInk) ArtworkScrimZone.CUSTOM_PHOTO_LIGHT else ArtworkScrimZone.CUSTOM_PHOTO_DARK
        val isAmex = network.equals("AMEX", ignoreCase = true)
        return when (preset) {
            ArtworkOverlayPreset.BOTTOM_LEFT_CLEAR -> CardArtworkLayoutConfig(
                layoutId = "custom_bottom_left_clear",
                usesDarkInk = usesDarkInk,
                printsIssuerAndName = artworkHasPrintedBranding,
                printsChipAndContactless = artworkHasPrintedBranding,
                printsNetworkMark = artworkHasPrintedBranding,
                showMaskedLastFourOnly = artworkHasPrintedBranding,
                useAmexNumberGrouping = isAmex,
                maskedNumberSlot = NormalizedCardSlot(0.56f, 0.105f, 0.37f, 0.14f, alignEnd = true),
                paymentPrimarySlot = NormalizedCardSlot(0.065f, 0.60f, 0.60f, 0.32f),
                paymentSecondarySlot = null,
                scrimZone = scrim
            )
            ArtworkOverlayPreset.TOP_LEFT_CLEAR -> CardArtworkLayoutConfig(
                layoutId = "custom_top_left_clear",
                usesDarkInk = usesDarkInk,
                printsIssuerAndName = artworkHasPrintedBranding,
                printsChipAndContactless = artworkHasPrintedBranding,
                printsNetworkMark = artworkHasPrintedBranding,
                showMaskedLastFourOnly = artworkHasPrintedBranding,
                useAmexNumberGrouping = isAmex,
                maskedNumberSlot = NormalizedCardSlot(0.07f, 0.11f, 0.42f, 0.14f),
                paymentPrimarySlot = NormalizedCardSlot(0.07f, 0.70f, 0.48f, 0.24f),
                paymentSecondarySlot = NormalizedCardSlot(0.55f, 0.70f, 0.38f, 0.24f, alignEnd = true),
                scrimZone = scrim
            )
            ArtworkOverlayPreset.MID_LEFT_OPEN -> CardArtworkLayoutConfig(
                layoutId = "custom_mid_left_open",
                usesDarkInk = usesDarkInk,
                printsIssuerAndName = artworkHasPrintedBranding,
                printsChipAndContactless = artworkHasPrintedBranding,
                printsNetworkMark = artworkHasPrintedBranding,
                showMaskedLastFourOnly = artworkHasPrintedBranding,
                useAmexNumberGrouping = isAmex,
                maskedNumberSlot = NormalizedCardSlot(0.56f, 0.105f, 0.37f, 0.14f, alignEnd = true),
                paymentPrimarySlot = NormalizedCardSlot(0.055f, 0.535f, 0.59f, 0.295f),
                paymentSecondarySlot = null,
                scrimZone = if (usesDarkInk) ArtworkScrimZone.MID_LEFT_LIGHT_FROST else ArtworkScrimZone.BOTTOM_LEFT_DARK
            )
            ArtworkOverlayPreset.AUTO -> if (artworkHasPrintedBranding) {
                fallbackOfficial.copy(
                    layoutId = "custom_auto_printed",
                    usesDarkInk = usesDarkInk,
                    scrimZone = if (usesDarkInk) ArtworkScrimZone.MID_LEFT_LIGHT_FROST else ArtworkScrimZone.BOTTOM_LEFT_DARK
                )
            } else {
                CardArtworkLayoutConfig(
                    layoutId = "custom_auto_full",
                    usesDarkInk = usesDarkInk,
                    printsIssuerAndName = false,
                    printsChipAndContactless = false,
                    printsNetworkMark = false,
                    useAmexNumberGrouping = isAmex,
                    maskedNumberSlot = NormalizedCardSlot(0.28f, 0.41f, 0.65f, 0.14f, alignEnd = true),
                    paymentPrimarySlot = NormalizedCardSlot(0.065f, 0.67f, 0.49f, 0.25f),
                    paymentSecondarySlot = NormalizedCardSlot(0.55f, 0.67f, 0.385f, 0.25f, alignEnd = true),
                    scrimZone = scrim
                )
            }
        }
    }

    fun resolvePlaceholderLayout(
        productId: String,
        isLightPlaceholder: Boolean,
        network: String
    ): CardArtworkLayoutConfig {
        if (productId == "amex_hilton_honors") return AMEX_HILTON_HONORS
        val isAmex = network.equals("AMEX", ignoreCase = true)
        return CardArtworkLayoutConfig(
            layoutId = "placeholder_$productId",
            usesDarkInk = isLightPlaceholder,
            printsIssuerAndName = false,
            printsChipAndContactless = false,
            printsNetworkMark = false,
            useAmexNumberGrouping = isAmex,
            maskedNumberSlot = NormalizedCardSlot(0.28f, 0.41f, 0.65f, 0.14f, alignEnd = true),
            paymentPrimarySlot = NormalizedCardSlot(0.065f, 0.67f, 0.49f, 0.25f),
            paymentSecondarySlot = NormalizedCardSlot(0.55f, 0.67f, 0.385f, 0.25f, alignEnd = true),
            scrimZone = ArtworkScrimZone.NONE
        )
    }

    fun formatMaskedCardNumber(lastFourRaw: String, lastFourOnly: Boolean, useAmexGrouping: Boolean): String {
        val lastFour = lastFourRaw.filter { it.isDigit() }.takeLast(4).ifBlank { "0000" }
        return when {
            lastFourOnly -> "•••• $lastFour"
            useAmexGrouping -> "••••  ••••••  •$lastFour"
            else -> "••••  ••••  ••••  $lastFour"
        }
    }
}
