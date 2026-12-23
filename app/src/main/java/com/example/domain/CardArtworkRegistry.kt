package com.example.domain

import android.content.Context
import com.example.model.CreditCard
import java.util.concurrent.ConcurrentHashMap

/**
 * Artwork source preference persisted per card without altering financial data.
 */
enum class CardArtworkMode {
    OFFICIAL,
    CUSTOM;

    companion object {
        fun fromStored(raw: String?): CardArtworkMode = when (raw?.uppercase()) {
            "CUSTOM" -> CUSTOM
            else -> OFFICIAL
        }
    }
}

/**
 * Scaling preference inside the 1.586:1 ISO/IEC 7810 ID-1 card frame.
 */
enum class CardImageFitMode {
    FIT,
    COVER;

    companion object {
        fun fromStored(raw: String?): CardImageFitMode = when (raw?.uppercase()) {
            "FIT" -> FIT
            else -> COVER
        }
    }
}

/**
 * User crop, zoom, alignment, and rotation configuration for an uploaded physical card photo.
 */
data class CardArtworkCropConfig(
    val zoom: Float = 1f,
    val offsetXFraction: Float = 0f,
    val offsetYFraction: Float = 0f,
    val rotationDegrees: Int = 0,
    val fitMode: CardImageFitMode = CardImageFitMode.COVER,
    val overlayPreset: ArtworkOverlayPreset = ArtworkOverlayPreset.AUTO,
    val overlayInkMode: ArtworkInkMode = ArtworkInkMode.AUTO,
    val artworkHasPrintedBranding: Boolean = false
)

/**
 * Represents a specific physical design generation/edition of a credit card product.
 */
data class CardArtworkVariant(
    val variantId: String,
    val label: String,
    val description: String,
    val officialAssetPath: String,
    val imageSourceReference: String,
    val officialProductUrl: String,
    val imageVersion: String,
    val isDefault: Boolean = false,
    val isLightPlaceholder: Boolean = false,
    val isLightArtwork: Boolean = false,
    val issuerLogoTopRight: Boolean = false,
    val aspectRatio: Float = 1.586f
)

/**
 * Centralized registry entry keyed by unique [productId].
 *
 * Asset contract:
 * Drop authorized issuer-provided raster artwork (PNG/WebP, 1.586:1 ID-1 ratio) into
 * `app/src/main/assets/<officialAssetPath>` to enable authentic raster card faces with zero code
 * changes. When an authorized asset file is not bundled, CardWise renders a clean, restrained
 * neutral issuer/product placeholder instead of generating fictional or AI-created card artwork.
 */
data class CardArtworkRegistryEntry(
    val issuerId: String,
    val issuerName: String,
    val productId: String,
    val productName: String,
    val network: String,
    val officialAssetPath: String,
    val imageSourceReference: String,
    val imageVersion: String,
    val variants: List<CardArtworkVariant>
) {
    val defaultVariant: CardArtworkVariant
        get() = variants.firstOrNull { it.isDefault } ?: variants.first()
}

object CardArtworkRegistry {

    const val IMAGE_VERSION_CURRENT = "2026.1"
    const val STANDARD_CARD_ASPECT_RATIO = 1.586f
    const val ASSET_DIR_PREFIX = "card_artwork"

    private val assetExistenceCache = ConcurrentHashMap<String, Boolean>()

    private val curatedVariants: Map<String, List<CardArtworkVariant>> = mapOf(
        "chase_freedom_flex" to listOf(
            CardArtworkVariant(
                variantId = "cff_wave_v2",
                label = "Modern Blue (Current)",
                description = "Current Chase Freedom Flex Mastercard design.",
                officialAssetPath = "$ASSET_DIR_PREFIX/chase_freedom_flex_v2.webp",
                imageSourceReference = "Chase Official Card Media",
                officialProductUrl = "https://creditcards.chase.com/cash-back-credit-cards/freedom/flex",
                imageVersion = IMAGE_VERSION_CURRENT,
                isDefault = true
            ),
            CardArtworkVariant(
                variantId = "cff_classic_v1",
                label = "Classic Navy (Legacy)",
                description = "Earlier dark-navy wave Freedom Flex issuance.",
                officialAssetPath = "$ASSET_DIR_PREFIX/chase_freedom_flex_v1.webp",
                imageSourceReference = "Chase Official Card Archive",
                officialProductUrl = "https://creditcards.chase.com/cash-back-credit-cards/freedom/flex",
                imageVersion = "2022.1"
            )
        ),
        "chase_freedom_unlimited" to listOf(
            CardArtworkVariant(
                variantId = "cfu_modern_v2",
                label = "Modern Blue (Current)",
                description = "Current Chase Freedom Unlimited Visa Signature design.",
                officialAssetPath = "$ASSET_DIR_PREFIX/chase_freedom_unlimited_v2.webp",
                imageSourceReference = "Chase Official Card Media",
                officialProductUrl = "https://creditcards.chase.com/cash-back-credit-cards/freedom/unlimited",
                imageVersion = IMAGE_VERSION_CURRENT,
                isDefault = true
            ),
            CardArtworkVariant(
                variantId = "cfu_classic_v1",
                label = "Classic Slate (Legacy)",
                description = "Earlier Freedom Unlimited card face.",
                officialAssetPath = "$ASSET_DIR_PREFIX/chase_freedom_unlimited_v1.webp",
                imageSourceReference = "Chase Official Card Archive",
                officialProductUrl = "https://creditcards.chase.com/cash-back-credit-cards/freedom/unlimited",
                imageVersion = "2021.1"
            )
        ),
        "chase_sapphire_preferred" to listOf(
            CardArtworkVariant(
                variantId = "csp_metal_v2",
                label = "Refreshed Metal (Current)",
                description = "Refreshed sapphire metal face with minimal typography.",
                officialAssetPath = "$ASSET_DIR_PREFIX/chase_sapphire_preferred_v2.webp",
                imageSourceReference = "Chase Official Card Media",
                officialProductUrl = "https://creditcards.chase.com/rewards-credit-cards/sapphire/preferred",
                imageVersion = IMAGE_VERSION_CURRENT,
                isDefault = true
            ),
            CardArtworkVariant(
                variantId = "csp_legacy_v1",
                label = "Classic Sapphire (Legacy)",
                description = "Pre-refresh Chase Sapphire Preferred card face.",
                officialAssetPath = "$ASSET_DIR_PREFIX/chase_sapphire_preferred_v1.webp",
                imageSourceReference = "Chase Official Card Archive",
                officialProductUrl = "https://creditcards.chase.com/rewards-credit-cards/sapphire/preferred",
                imageVersion = "2021.1"
            )
        ),
        "chase_sapphire_reserve" to listOf(
            CardArtworkVariant(
                variantId = "csr_metal_v2",
                label = "Reserve Metal (Current)",
                description = "Current Chase Sapphire Reserve Visa Infinite metal design.",
                officialAssetPath = "$ASSET_DIR_PREFIX/chase_sapphire_reserve_v2.webp",
                imageSourceReference = "Chase Official Card Media",
                officialProductUrl = "https://creditcards.chase.com/rewards-credit-cards/sapphire/reserve",
                imageVersion = IMAGE_VERSION_CURRENT,
                isDefault = true
            ),
            CardArtworkVariant(
                variantId = "csr_classic_v1",
                label = "Original Metal (Legacy)",
                description = "First-generation brushed Reserve issuance.",
                officialAssetPath = "$ASSET_DIR_PREFIX/chase_sapphire_reserve_v1.webp",
                imageSourceReference = "Chase Official Card Archive",
                officialProductUrl = "https://creditcards.chase.com/rewards-credit-cards/sapphire/reserve",
                imageVersion = "2020.1"
            )
        ),
        "capital_one_venture_x" to listOf(
            CardArtworkVariant(
                variantId = "vx_metal_v2",
                label = "Midnight Metal (Current)",
                description = "Brushed dark-navy metal Venture X Visa Infinite.",
                officialAssetPath = "$ASSET_DIR_PREFIX/capital_one_venture_x_v2.webp",
                imageSourceReference = "Capital One Official Press & Card Media",
                officialProductUrl = "https://www.capitalone.com/credit-cards/venture-x/",
                imageVersion = IMAGE_VERSION_CURRENT,
                isDefault = true,
                issuerLogoTopRight = true
            ),
            CardArtworkVariant(
                variantId = "vx_slate_v1",
                label = "Early Launch Metal (2021)",
                description = "Initial Venture X Visa Infinite launch edition.",
                officialAssetPath = "$ASSET_DIR_PREFIX/capital_one_venture_x_v1.webp",
                imageSourceReference = "Capital One Official Archive",
                officialProductUrl = "https://www.capitalone.com/credit-cards/venture-x/",
                imageVersion = "2021.1",
                issuerLogoTopRight = true
            )
        ),
        "capital_one_venture" to listOf(
            CardArtworkVariant(
                variantId = "venture_cobalt_v2",
                label = "Venture Cobalt (Current)",
                description = "Current Capital One Venture Rewards design.",
                officialAssetPath = "$ASSET_DIR_PREFIX/capital_one_venture_v2.webp",
                imageSourceReference = "Capital One Official Card Media",
                officialProductUrl = "https://www.capitalone.com/credit-cards/venture/",
                imageVersion = IMAGE_VERSION_CURRENT,
                isDefault = true
            ),
            CardArtworkVariant(
                variantId = "venture_classic_v1",
                label = "Venture Classic (Legacy)",
                description = "Earlier Venture Rewards metallic finish.",
                officialAssetPath = "$ASSET_DIR_PREFIX/capital_one_venture_v1.webp",
                imageSourceReference = "Capital One Official Archive",
                officialProductUrl = "https://www.capitalone.com/credit-cards/venture/",
                imageVersion = "2020.1"
            )
        ),
        "capital_one_savor" to listOf(
            CardArtworkVariant(
                variantId = "savor_copper_v2",
                label = "Savor Copper (Current)",
                description = "Current Capital One Savor Rewards copper design.",
                officialAssetPath = "$ASSET_DIR_PREFIX/capital_one_savor_v2.webp",
                imageSourceReference = "Capital One Official Card Media",
                officialProductUrl = "https://www.capitalone.com/credit-cards/savor/",
                imageVersion = IMAGE_VERSION_CURRENT,
                isDefault = true
            )
        ),
        "amex_hilton_honors" to listOf(
            CardArtworkVariant(
                variantId = "hilton_honors_white_v2",
                label = "Clean White (Current)",
                description = "Refreshed white Hilton Honors American Express design.",
                officialAssetPath = "$ASSET_DIR_PREFIX/amex_hilton_honors_v2.webp",
                imageSourceReference = "American Express Official Card Media",
                officialProductUrl = "https://www.americanexpress.com/us/credit-cards/card/hilton-honors/",
                imageVersion = IMAGE_VERSION_CURRENT,
                isDefault = true,
                isLightPlaceholder = true
            ),
            CardArtworkVariant(
                variantId = "hilton_honors_blue_v1",
                label = "Classic Blue (Legacy)",
                description = "Prior deep-blue Hilton Honors issuance.",
                officialAssetPath = "$ASSET_DIR_PREFIX/amex_hilton_honors_v1.webp",
                imageSourceReference = "American Express Official Archive",
                officialProductUrl = "https://www.americanexpress.com/us/credit-cards/card/hilton-honors/",
                imageVersion = "2022.1"
            )
        ),
        "amex_hilton_surpass" to listOf(
            CardArtworkVariant(
                variantId = "hilton_surpass_v2",
                label = "Surpass Current (2023+)",
                description = "Updated Hilton Honors Surpass card design.",
                officialAssetPath = "$ASSET_DIR_PREFIX/amex_hilton_surpass_v2.webp",
                imageSourceReference = "American Express Official Card Media",
                officialProductUrl = "https://www.americanexpress.com/us/credit-cards/card/hilton-honors-surpass/",
                imageVersion = IMAGE_VERSION_CURRENT,
                isDefault = true
            )
        ),
        "amex_hilton_aspire" to listOf(
            CardArtworkVariant(
                variantId = "hilton_aspire_v2",
                label = "Aspire Current (2023+)",
                description = "Updated Hilton Honors Aspire card design.",
                officialAssetPath = "$ASSET_DIR_PREFIX/amex_hilton_aspire_v2.webp",
                imageSourceReference = "American Express Official Card Media",
                officialProductUrl = "https://www.americanexpress.com/us/credit-cards/card/hilton-honors-aspire/",
                imageVersion = IMAGE_VERSION_CURRENT,
                isDefault = true
            )
        ),
        "amex_gold" to listOf(
            CardArtworkVariant(
                variantId = "amex_gold_classic",
                label = "Gold",
                description = "Classic American Express Gold metal design.",
                officialAssetPath = "$ASSET_DIR_PREFIX/amex_gold_classic.webp",
                imageSourceReference = "American Express Official Card Media",
                officialProductUrl = "https://www.americanexpress.com/us/credit-cards/card/gold-card/",
                imageVersion = IMAGE_VERSION_CURRENT,
                isDefault = true,
                isLightPlaceholder = true
            ),
            CardArtworkVariant(
                variantId = "amex_gold_rose",
                label = "Rose Gold",
                description = "Rose Gold edition of the American Express Gold Card.",
                officialAssetPath = "$ASSET_DIR_PREFIX/amex_gold_rose.webp",
                imageSourceReference = "American Express Official Card Media",
                officialProductUrl = "https://www.americanexpress.com/us/credit-cards/card/gold-card/",
                imageVersion = IMAGE_VERSION_CURRENT,
                isLightPlaceholder = true
            ),
            CardArtworkVariant(
                variantId = "amex_gold_white",
                label = "White Gold",
                description = "Limited White Gold edition.",
                officialAssetPath = "$ASSET_DIR_PREFIX/amex_gold_white.webp",
                imageSourceReference = "American Express Official Card Media",
                officialProductUrl = "https://www.americanexpress.com/us/credit-cards/card/gold-card/",
                imageVersion = IMAGE_VERSION_CURRENT,
                isLightPlaceholder = true
            )
        ),
        "amex_platinum" to listOf(
            CardArtworkVariant(
                variantId = "amex_plat_classic",
                label = "Classic Platinum",
                description = "Standard brushed Platinum metal design.",
                officialAssetPath = "$ASSET_DIR_PREFIX/amex_platinum_classic.webp",
                imageSourceReference = "American Express Official Card Media",
                officialProductUrl = "https://www.americanexpress.com/us/credit-cards/card/platinum/",
                imageVersion = IMAGE_VERSION_CURRENT,
                isDefault = true,
                isLightPlaceholder = true
            ),
            CardArtworkVariant(
                variantId = "amex_plat_kehinde",
                label = "Art Edition (Floral)",
                description = "Kehinde Wiley botanical artist series edition.",
                officialAssetPath = "$ASSET_DIR_PREFIX/amex_platinum_floral.webp",
                imageSourceReference = "American Express Official Card Media",
                officialProductUrl = "https://www.americanexpress.com/us/credit-cards/card/platinum/",
                imageVersion = IMAGE_VERSION_CURRENT,
                isLightPlaceholder = true
            ),
            CardArtworkVariant(
                variantId = "amex_plat_julie",
                label = "Art Edition (Geometric)",
                description = "Julie Mehretu abstract artist series edition.",
                officialAssetPath = "$ASSET_DIR_PREFIX/amex_platinum_geometric.webp",
                imageSourceReference = "American Express Official Card Media",
                officialProductUrl = "https://www.americanexpress.com/us/credit-cards/card/platinum/",
                imageVersion = IMAGE_VERSION_CURRENT,
                isLightPlaceholder = true
            )
        ),
        "citi_strata" to listOf(
            CardArtworkVariant(
                variantId = "citi_strata_v1",
                label = "Strata Mastercard (Current)",
                description = "No-annual-fee Citi Strata Mastercard design.",
                officialAssetPath = "$ASSET_DIR_PREFIX/citi_strata_v1.webp",
                imageSourceReference = "Citi Official Card Media",
                officialProductUrl = "https://www.citi.com/credit-cards/citi-strata-credit-card",
                imageVersion = IMAGE_VERSION_CURRENT,
                isDefault = true,
                isLightArtwork = true
            )
        ),
        "citi_strata_premier" to listOf(
            CardArtworkVariant(
                variantId = "citi_strata_premier_v2",
                label = "Strata Premier (Current)",
                description = "Current Citi Strata Premier World Elite Mastercard design.",
                officialAssetPath = "$ASSET_DIR_PREFIX/citi_strata_premier_v2.webp",
                imageSourceReference = "Citi Official Card Media",
                officialProductUrl = "https://www.citi.com/credit-cards/citi-strata-premier-credit-card",
                imageVersion = IMAGE_VERSION_CURRENT,
                isDefault = true
            ),
            CardArtworkVariant(
                variantId = "citi_premier_v1",
                label = "Citi Premier (Legacy)",
                description = "Pre-rebrand Citi Premier card face.",
                officialAssetPath = "$ASSET_DIR_PREFIX/citi_premier_v1.webp",
                imageSourceReference = "Citi Official Card Archive",
                officialProductUrl = "https://www.citi.com/credit-cards/citi-strata-premier-credit-card",
                imageVersion = "2023.1"
            )
        )
    )

    val ENTRIES_BY_PRODUCT_ID: Map<String, CardArtworkRegistryEntry> by lazy {
        CardProductCatalog.ALL_PRODUCTS.associate { spec ->
            spec.productId to buildEntryFromSpec(spec)
        }
    }

    private fun buildEntryFromSpec(spec: CardProductSpec): CardArtworkRegistryEntry {
        val issuerId = spec.issuerId.ifBlank {
            spec.issuer.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
        }
        val variants = curatedVariants[spec.productId] ?: listOf(
            CardArtworkVariant(
                variantId = "${spec.productId}_official_v1",
                label = "Standard Official Design",
                description = "Official ${spec.issuer} ${spec.productName} design.",
                officialAssetPath = "$ASSET_DIR_PREFIX/${spec.productId}.webp",
                imageSourceReference = spec.sourceName.ifBlank { "${spec.issuer} Official Product Media" },
                officialProductUrl = spec.officialUrl,
                imageVersion = IMAGE_VERSION_CURRENT,
                isDefault = true,
                isLightPlaceholder = spec.artwork.isLightSurface
            )
        )
        val defaultVariant = variants.firstOrNull { it.isDefault } ?: variants.first()
        return CardArtworkRegistryEntry(
            issuerId = issuerId,
            issuerName = spec.issuer,
            productId = spec.productId,
            productName = spec.productName,
            network = spec.network,
            officialAssetPath = defaultVariant.officialAssetPath,
            imageSourceReference = defaultVariant.imageSourceReference,
            imageVersion = defaultVariant.imageVersion,
            variants = variants
        )
    }

    fun getByProductId(productId: String): CardArtworkRegistryEntry? {
        if (productId.isBlank()) return null
        return ENTRIES_BY_PRODUCT_ID[productId]
    }

    fun resolveEntry(card: CreditCard, spec: CardProductSpec? = null): CardArtworkRegistryEntry? {
        if (card.productId.isNotBlank()) {
            ENTRIES_BY_PRODUCT_ID[card.productId]?.let { return it }
        }
        val resolvedSpec = spec ?: CardProductCatalog.findMatch(card) ?: return null
        return ENTRIES_BY_PRODUCT_ID[resolvedSpec.productId]
    }

    fun resolveVariant(entry: CardArtworkRegistryEntry?, variantId: String): CardArtworkVariant? {
        if (entry == null) return null
        if (variantId.isBlank()) return entry.defaultVariant
        return entry.variants.firstOrNull { it.variantId == variantId } ?: entry.defaultVariant
    }

    /**
     * Checks once whether an authorized official image file is bundled under `assets/`
     * and caches the result so 120Hz carousels perform zero disk I/O during scrolling.
     */
    fun isOfficialAssetBundled(context: Context, assetPath: String): Boolean {
        if (assetPath.isBlank()) return false
        assetExistenceCache[assetPath]?.let { return it }
        val exists = runCatching {
            context.assets.open(assetPath).use { true }
        }.getOrDefault(false)
        assetExistenceCache[assetPath] = exists
        return exists
    }

    fun officialAssetUri(assetPath: String): String = "file:///android_asset/$assetPath"

    /**
     * Exposes registry coverage for audits and automated unit tests.
     */
    fun allEntries(): List<CardArtworkRegistryEntry> = ENTRIES_BY_PRODUCT_ID.values.toList()

    /**
     * Clears cached asset existence lookups (useful in unit tests).
     */
    fun clearAssetCache() {
        assetExistenceCache.clear()
    }
}
