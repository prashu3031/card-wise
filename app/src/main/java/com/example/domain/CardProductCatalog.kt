package com.example.domain

import com.example.model.CreditCard

enum class RewardCurrency(val unitSingular: String, val unitPlural: String, val isCashback: Boolean) {
    POINTS("pt", "pts", false),
    MILES("mile", "miles", false),
    CASHBACK("%", "%", true)
}

enum class BookingChannel(val label: String) {
    ANY("All Channels"),
    DIRECT("Direct Purchase"),
    ISSUER_PORTAL("Bank Travel Portal")
}

enum class CardVerificationStatus(val label: String) {
    VERIFIED("Verified"),
    USER_CUSTOMIZED("Custom Config"),
    NOT_VERIFIED("Not Verified")
}

enum class CardFinishStyle {
    BRUSHED_TITANIUM,
    METALLIC_SAPPHIRE,
    SATIN_CARBON,
    GOLD_FOIL,
    PLATINUM_SILVER,
    DEEP_TEAL,
    CRIMSON_SATIN
}

enum class CardPatternStyle {
    CONCENTRIC_ARCS,
    DIAGONAL_WEAVE,
    MICRO_GRID,
    PRISM_SHARD,
    MINIMAL_HAIRLINE
}

enum class RewardCategoryBucket(val label: String) {
    DINING("Dining"),
    GROCERIES("Groceries & Supermarkets"),
    TRAVEL_PORTAL_HOTELS_CARS("Hotels & Cars (Portal)"),
    TRAVEL_PORTAL_FLIGHTS("Flights (Portal)"),
    TRAVEL_GENERAL("Travel (Direct / General)"),
    HOTELS_BRAND("Partner Hotels"),
    GAS("Gas & EV Charging"),
    DRUGSTORES("Drugstores"),
    SHOPPING("Online & Retail Shopping"),
    ENTERTAINMENT("Entertainment & Streaming"),
    TRANSIT("Transit"),
    ROTATING_QUARTERLY("Quarterly Bonus Categories"),
    TOP_CATEGORY("Top Eligible Category"),
    RENT("Rent Payments"),
    BASE("All Other Purchases")
}

data class CardArtworkSpec(
    val primaryHex: String,
    val secondaryHex: String,
    val accentHex: String,
    val finish: CardFinishStyle,
    val pattern: CardPatternStyle,
    val tierLabel: String,
    val isLightSurface: Boolean = false
)

data class RewardEarnRule(
    val id: String,
    val title: String,
    val shortLabel: String,
    val categoryBucket: RewardCategoryBucket,
    val channel: BookingChannel = BookingChannel.ANY,
    val rate: Double,
    val isCashbackPercent: Boolean = false,
    val spendCapAmount: Double? = null,
    val capPeriodLabel: String? = null,
    val eligibilityNote: String = "",
    val isPromotional: Boolean = false,
    val promoEndDate: String? = null
) {
    fun formattedRate(): String {
        val num = if (rate % 1.0 == 0.0) rate.toInt().toString() else "%.1f".format(java.util.Locale.US, rate)
        return if (isCashbackPercent) "$num%" else "${num}X"
    }
}

data class ValuationOption(
    val id: String,
    val label: String,
    val centsPerPoint: Double,
    val redemptionType: String,
    val methodologyNote: String,
    val transferPartners: String = ""
)

data class ProductBenefitSpec(
    val id: String,
    val name: String,
    val category: String,
    val annualValueUsd: Double,
    val frequencyLabel: String,
    val isCashEquivalent: Boolean,
    val isTrackableCredit: Boolean,
    val summary: String
)

data class CardProductSpec(
    val productId: String,
    val issuer: String,
    val productName: String,
    val matchAliases: List<String>,
    val network: String,
    val rewardCurrency: RewardCurrency,
    val rewardProgram: String,
    val artwork: CardArtworkSpec,
    val annualFee: Double,
    val baseRate: Double,
    val diningRate: Double,
    val groceryRate: Double,
    val travelDirectRate: Double,
    val travelPortalMaxRate: Double,
    val gasRate: Double,
    val shoppingRate: Double,
    val earnRules: List<RewardEarnRule>,
    val defaultValuationCents: Double,
    val defaultValuationLabel: String,
    val valuationOptions: List<ValuationOption>,
    val welcomeBonusSummary: String,
    val loungeAccess: String,
    val protections: List<String>,
    val benefits: List<ProductBenefitSpec>,
    val officialUrl: String,
    val sourceName: String,
    val lastVerifiedDate: String,
    val verificationStatus: CardVerificationStatus = CardVerificationStatus.VERIFIED,
    val countryCode: String = "US",
    val billingCurrency: String = "USD",
    val issuerId: String = "",
    val foreignTransactionFeePercent: Double = 0.0,
    val partnerAirlinesHotels: String = ""
)

object CardProductCatalog {

    val ALL_PRODUCTS: List<CardProductSpec> by lazy {
        CardCatalogEntries.buildAll() + InternationalCardCatalogEntries.buildAll()
    }

    fun getById(productId: String): CardProductSpec? =
        ALL_PRODUCTS.firstOrNull { it.productId == productId }

    fun productsForCountry(countryCode: String, bankName: String? = null): List<CardProductSpec> {
        val normCountry = CountryCurrencyCatalog.normalizeCountryCode(countryCode)
        val normBank = bankName?.trim().orEmpty()
        return ALL_PRODUCTS.filter { spec ->
            val countryMatch = spec.countryCode.equals(normCountry, ignoreCase = true) ||
                spec.countryCode == "GLOBAL" ||
                (normCountry in setOf("DE", "FR", "ES", "IT", "NL", "IE", "AT", "BE", "PT") && spec.billingCurrency == "EUR")
            val bankMatch = normBank.isBlank() ||
                spec.issuer.contains(normBank, ignoreCase = true) ||
                normBank.contains(spec.issuer, ignoreCase = true)
            countryMatch && bankMatch
        }
    }

    fun findMatch(card: CreditCard): CardProductSpec? =
        findMatch(card.bankName, card.cardName, card.rewardProgram, card.countryCode)

    fun findMatch(
        bankName: String,
        cardName: String,
        rewardProgram: String = "",
        countryCode: String? = null
    ): CardProductSpec? {
        val cleanCard = normalizeToken(cardName)
        val cleanBank = normalizeToken(bankName)
        if (cleanCard.isBlank() && cleanBank.isBlank()) return null

        val normCountry = countryCode?.takeIf { it.isNotBlank() }?.let { CountryCurrencyCatalog.normalizeCountryCode(it) }
        val combined = "$cleanBank $cleanCard ${normalizeToken(rewardProgram)}".trim()

        // 1. Exact or alias priority match scored by specificity + country isolation
        var bestSpec: CardProductSpec? = null
        var bestScore = 0

        for (spec in ALL_PRODUCTS) {
            if (normCountry != null && normCountry != "GLOBAL") {
                val sameCountry = spec.countryCode.equals(normCountry, ignoreCase = true)
                val isGlobal = spec.countryCode.equals("GLOBAL", ignoreCase = true)
                val euroZoneMatch = normCountry in setOf("DE", "FR", "ES", "IT", "NL", "IE", "AT", "BE", "PT") &&
                    spec.billingCurrency == "EUR"
                if (!sameCountry && !isGlobal && !euroZoneMatch) {
                    continue
                }
            }

            val issuerTokens = normalizeToken(spec.issuer).split(" ").filter { it.length >= 3 }
            val bankCompatible = cleanBank.isBlank() ||
                normalizeToken(spec.issuer) in cleanBank ||
                cleanBank in normalizeToken(spec.issuer) ||
                issuerTokens.any { it in combined }

            val normProduct = normalizeToken(spec.productName)
            var score = 0

            if (cleanCard == normProduct && bankCompatible) {
                score += 100
            }

            for (alias in spec.matchAliases) {
                val normAlias = normalizeToken(alias)
                if (normAlias.isBlank()) continue
                if (cleanCard == normAlias) {
                    score = maxOf(score, if (bankCompatible) 95 else 75)
                } else if (normAlias in combined) {
                    // Prefer longer more specific phrases (e.g. "venture x" over "venture", "hilton aspire" over "hilton")
                    val candidateScore = 40 + normAlias.length + if (bankCompatible) 20 else 0
                    score = maxOf(score, candidateScore)
                }
            }

            // Avoid matching generic "Venture" when user has "Venture X" or "VentureOne"
            if (spec.productId == "capital_one_venture" &&
                ("venture x" in combined || "ventureone" in combined || "venture one" in combined)
            ) {
                score = 0
            }
            if (spec.productId == "amex_hilton_honors" &&
                ("surpass" in combined || "aspire" in combined)
            ) {
                score = 0
            }
            if (spec.productId == "citi_strata_premier" && "premier" !in combined) {
                score = 0
            }
            if (spec.productId == "citi_strata" && "premier" in combined) {
                score = 0
            }

            if (score > bestScore && score >= 48) {
                bestScore = score
                bestSpec = spec
            }
        }
        return bestSpec
    }

    fun resolveArtwork(card: CreditCard): CardArtworkSpec {
        val matched = findMatch(card)
        if (matched != null) return matched.artwork

        val fallbackHex = if (card.cardColorHex.isNotBlank() &&
            !card.cardColorHex.equals("#1E3A5F", ignoreCase = true)
        ) {
            card.cardColorHex
        } else {
            suggestIssuerColor(card.bankName, card.cardName)
        }
        return CardArtworkSpec(
            primaryHex = fallbackHex,
            secondaryHex = darkenHex(fallbackHex, 0.58f),
            accentHex = "#E2E8F0",
            finish = CardFinishStyle.SATIN_CARBON,
            pattern = CardPatternStyle.MINIMAL_HAIRLINE,
            tierLabel = when (card.network.uppercase()) {
                "AMEX" -> "American Express"
                "MASTERCARD" -> "Mastercard"
                "DISCOVER" -> "Discover"
                "RUPAY" -> "RuPay"
                "JCB" -> "JCB"
                "UNIONPAY" -> "UnionPay"
                "DINERS" -> "Diners Club"
                else -> "Visa"
            },
            isLightSurface = false
        )
    }

    fun suggestIssuerColor(bankName: String, cardName: String): String {
        val matched = findMatch(bankName, cardName)
        if (matched != null) return matched.artwork.primaryHex

        val combined = "${bankName.trim()} ${cardName.trim()}".lowercase()
        return when {
            "capital one" in combined -> "#1B263B"
            "chase" in combined -> "#0F2D6B"
            "american express" in combined || "amex" in combined -> "#1E3A5F"
            "citi" in combined -> "#0E4D64"
            "discover" in combined -> "#9A3412"
            "wells fargo" in combined -> "#7F1D1D"
            "bank of america" in combined -> "#991B1B"
            "bilt" in combined -> "#18181B"
            "hdfc" in combined -> "#0F2D6B"
            "icici" in combined -> "#9A3412"
            "sbi" in combined -> "#0F3D91"
            "axis" in combined -> "#6B0F47"
            "barclay" in combined -> "#0369A1"
            "hsbc" in combined -> "#991B1B"
            "rbc" in combined -> "#1E3A8A"
            "scotiabank" in combined -> "#991B1B"
            "commbank" in combined -> "#18181B"
            "smbc" in combined -> "#14532D"
            "dbs" in combined -> "#0F172A"
            "emirates" in combined -> "#1E1B4B"
            "wise" in combined -> "#163300"
            "revolut" in combined -> "#0F172A"
            else -> "#1E293B"
        }
    }

    private fun normalizeToken(raw: String): String =
        raw.lowercase()
            .replace("®", "")
            .replace("™", "")
            .replace("-", " ")
            .replace(Regex("[^a-z0-9 ]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun darkenHex(hex: String, factor: Float): String {
        return try {
            val clean = hex.removePrefix("#")
            val rgb = clean.toLong(16).toInt()
            val r = (((rgb shr 16) and 0xFF) * factor).toInt().coerceIn(0, 255)
            val g = (((rgb shr 8) and 0xFF) * factor).toInt().coerceIn(0, 255)
            val b = ((rgb and 0xFF) * factor).toInt().coerceIn(0, 255)
            "#%02X%02X%02X".format(r, g, b)
        } catch (_: Exception) {
            "#0F172A"
        }
    }
}
