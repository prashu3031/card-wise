package com.example.domain

import com.example.data.CardCustomConfig
import com.example.model.CardBenefit
import com.example.model.CardCategories
import com.example.model.CreditCard
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToLong

data class RewardCalculationResult(
    val appliedRate: Double,
    val isCashbackPercent: Boolean,
    val rewardCurrency: RewardCurrency,
    val matchedRuleTitle: String,
    val eligibilityNote: String?,
    val expectedUnitsEarned: Double,
    val estimatedValueUsd: Double,
    val rateDisplay: String,
    val valuationBasisNote: String
)

object RewardCalculationEngine {

    const val LOCAL_BG_PREFIX = "local_bg:"

    fun sanitizeCardImageUrl(rawUrl: String): String {
        val clean = rawUrl.trim()
        // Strictly reject scraped HTTP/HTTPS photos so unrelated faces or buildings never appear on cards.
        return if (clean.startsWith(LOCAL_BG_PREFIX)) clean else ""
    }

    fun resolveProductSpec(card: CreditCard): CardProductSpec? {
        if (card.productId.isNotBlank()) {
            CardProductCatalog.getById(card.productId)?.let { return it }
        }
        return CardProductCatalog.findMatch(card)
    }

    fun resolveVerificationStatus(card: CreditCard, spec: CardProductSpec? = resolveProductSpec(card)): CardVerificationStatus {
        return when {
            card.isUserCustomized -> CardVerificationStatus.USER_CUSTOMIZED
            spec != null -> spec.verificationStatus
            card.verificationStatus == CardVerificationStatus.USER_CUSTOMIZED.name -> CardVerificationStatus.USER_CUSTOMIZED
            else -> CardVerificationStatus.NOT_VERIFIED
        }
    }

    fun resolveRewardCurrency(card: CreditCard, spec: CardProductSpec? = resolveProductSpec(card)): RewardCurrency {
        if (card.rewardCurrencyType.isNotBlank()) {
            runCatching { RewardCurrency.valueOf(card.rewardCurrencyType) }.getOrNull()?.let { return it }
        }
        if (spec != null) return spec.rewardCurrency
        val prog = card.rewardProgram.lowercase(Locale.US)
        return when {
            "mile" in prog -> RewardCurrency.MILES
            "cash" in prog || "cashback" in prog -> RewardCurrency.CASHBACK
            else -> RewardCurrency.POINTS
        }
    }

    fun effectiveValuationCents(card: CreditCard, spec: CardProductSpec? = resolveProductSpec(card)): Double {
        if (card.pointValueCents > 0.0 && (card.isUserCustomized || spec == null || card.pointValueCents != 1.0 || spec.defaultValuationCents == 1.0)) {
            return card.pointValueCents
        }
        return spec?.defaultValuationCents ?: card.pointValueCents.coerceAtLeast(0.0)
    }

    fun effectiveValuationLabel(card: CreditCard, spec: CardProductSpec? = resolveProductSpec(card)): String {
        if (card.valuationBasisLabel.isNotBlank()) return card.valuationBasisLabel
        val cents = effectiveValuationCents(card, spec)
        val unitText = GlobalCurrencyFormatter.formatMinorUnitValuation(cents, card.currency)
        if (card.isUserCustomized) {
            return "Custom User Valuation ($unitText)"
        }
        return spec?.defaultValuationLabel ?: "User Valuation ($unitText est.)"
    }

    fun estimatedRewardsValueUsd(card: CreditCard, spec: CardProductSpec? = resolveProductSpec(card)): Double {
        val cents = effectiveValuationCents(card, spec)
        val ptsValue = (card.pointsBalance * cents) / 100.0
        return ptsValue + card.cashbackEarned
    }

    fun formatRewardBalance(card: CreditCard, spec: CardProductSpec? = resolveProductSpec(card)): String {
        val currency = resolveRewardCurrency(card, spec)
        return when {
            card.pointsBalance == 0L && currency == RewardCurrency.CASHBACK -> {
                CardWiseEngine.formatMoney(card.cashbackEarned, card.currency)
            }
            currency == RewardCurrency.MILES -> {
                "${CardWiseEngine.formatCompactNumber(card.pointsBalance)} miles"
            }
            else -> {
                "${CardWiseEngine.formatCompactNumber(card.pointsBalance)} pts"
            }
        }
    }

    fun formatRate(rate: Double, isCashbackPercent: Boolean): String {
        val clean = if (rate % 1.0 == 0.0) {
            rate.toInt().toString()
        } else {
            "%.1f".format(Locale.US, rate)
        }
        return if (isCashbackPercent) "$clean%" else "${clean}X"
    }

    fun formatCents(cents: Double): String {
        return if ((cents * 10.0) % 1.0 == 0.0) {
            "%.1f".format(Locale.US, cents)
        } else {
            "%.2f".format(Locale.US, cents)
        }
    }

    /**
     * Checks whether an existing saved card still carries stale generic 1x/1.0 defaults or scraped image URLs.
     */
    fun needsCatalogReconciliation(card: CreditCard): Boolean {
        if (card.cardImageUrl.startsWith("http://", true) || card.cardImageUrl.startsWith("https://", true)) {
            return true
        }
        val spec = CardProductCatalog.findMatch(card) ?: return false
        val allRatesFlatOne = card.baseRewardRate == 1.0 &&
            card.diningRate == 1.0 &&
            card.groceryRate == 1.0 &&
            card.travelRate == 1.0 &&
            card.gasRate == 1.0 &&
            card.shoppingRate == 1.0
        val specHasNonOne = spec.baseRate != 1.0 || spec.diningRate != 1.0 || spec.groceryRate != 1.0 ||
            spec.travelDirectRate != 1.0 || spec.gasRate != 1.0 || spec.shoppingRate != 1.0
        val needsFeeFix = card.annualFee == 0.0 && spec.annualFee > 0.0
        val needsColorFix = card.cardColorHex.isBlank() || card.cardColorHex.equals("#1E3A5F", ignoreCase = true)
        return (allRatesFlatOne && specHasNonOne) || needsFeeFix || needsColorFix
    }

    /**
     * Enriches any stored CreditCard with verified product catalog specs + optional user overrides.
     */
    fun reconcileCardWithCatalog(
        card: CreditCard,
        customConfig: CardCustomConfig? = null
    ): CreditCard {
        val spec = customConfig?.productOverrideId?.takeIf { it.isNotBlank() }?.let {
            CardProductCatalog.getById(it)
        } ?: CardProductCatalog.findMatch(card)

        val useCustomArtwork = customConfig != null &&
            !customConfig.localBackgroundFileName.isNullOrBlank() &&
            customConfig.resolvedArtworkMode == CardArtworkMode.CUSTOM &&
            !customConfig.hideCustomBackground
        val cleanedImageUrl = when {
            useCustomArtwork -> "$LOCAL_BG_PREFIX${customConfig!!.localBackgroundFileName}"
            customConfig?.hideCustomBackground == true || customConfig?.artworkMode == CardArtworkMode.OFFICIAL.name -> ""
            else -> sanitizeCardImageUrl(card.cardImageUrl)
        }
        val resolvedVariantId = customConfig?.artworkVariantId?.takeIf { it.isNotBlank() } ?: card.artworkVariantId

        val hasCustomUserChanges = customConfig != null && (
            customConfig.customValuationCents != null ||
                customConfig.customAnnualFee != null ||
                customConfig.customBaseRate != null ||
                customConfig.customDiningRate != null ||
                customConfig.customGroceryRate != null ||
                customConfig.customTravelRate != null ||
                customConfig.customGasRate != null ||
                customConfig.customShoppingRate != null ||
                !customConfig.customRewardProgram.isNullOrBlank()
            )

        val allRatesFlatOne = card.baseRewardRate == 1.0 &&
            card.diningRate == 1.0 &&
            card.groceryRate == 1.0 &&
            card.travelRate == 1.0 &&
            card.gasRate == 1.0 &&
            card.shoppingRate == 1.0

        val baseRate = customConfig?.customBaseRate ?: if (allRatesFlatOne && spec != null) spec.baseRate else card.baseRewardRate
        val diningRate = customConfig?.customDiningRate ?: if (allRatesFlatOne && spec != null) spec.diningRate else card.diningRate
        val groceryRate = customConfig?.customGroceryRate ?: if (allRatesFlatOne && spec != null) spec.groceryRate else card.groceryRate
        val travelRate = customConfig?.customTravelRate ?: if (allRatesFlatOne && spec != null) spec.travelDirectRate else card.travelRate
        val gasRate = customConfig?.customGasRate ?: if (allRatesFlatOne && spec != null) spec.gasRate else card.gasRate
        val shoppingRate = customConfig?.customShoppingRate ?: if (allRatesFlatOne && spec != null) spec.shoppingRate else card.shoppingRate

        val resolvedAnnualFee = customConfig?.customAnnualFee
            ?: if (card.annualFee == 0.0 && spec != null && spec.annualFee > 0.0) spec.annualFee else card.annualFee

        val resolvedProgram = customConfig?.customRewardProgram?.takeIf { it.isNotBlank() }
            ?: if (spec != null && (card.rewardProgram.isBlank() || card.rewardProgram.equals("Rewards", true))) {
                spec.rewardProgram
            } else {
                card.rewardProgram
            }

        val resolvedColor = customConfig?.customColorHex?.takeIf { it.isNotBlank() }
            ?: if (spec != null && (card.cardColorHex.isBlank() || card.cardColorHex.equals("#1E3A5F", true))) {
                spec.artwork.primaryHex
            } else {
                card.cardColorHex
            }

        val resolvedNetwork = if (spec != null && card.network == "VISA" && spec.network != "VISA" && card.dataSource != "MANUAL") {
            spec.network
        } else {
            card.network
        }

        val resolvedValuation = customConfig?.customValuationCents
            ?: if (spec != null && card.pointValueCents == 1.0 && spec.defaultValuationCents != 1.0 && !hasCustomUserChanges) {
                spec.defaultValuationCents
            } else {
                card.pointValueCents
            }

        val resolvedValuationLabel = customConfig?.customValuationLabel?.takeIf { it.isNotBlank() }
            ?: if (hasCustomUserChanges && customConfig?.customValuationCents != null) {
                "Custom Valuation (${GlobalCurrencyFormatter.formatMinorUnitValuation(resolvedValuation, card.currency)})"
            } else {
                spec?.defaultValuationLabel ?: "User Valuation (${GlobalCurrencyFormatter.formatMinorUnitValuation(resolvedValuation, card.currency)} est.)"
            }

        val currencyType = (customConfig?.customRewardCurrency ?: spec?.rewardCurrency)?.name
            ?: resolveRewardCurrency(card, spec).name

        val verificationStatus = when {
            hasCustomUserChanges -> CardVerificationStatus.USER_CUSTOMIZED.name
            spec != null -> CardVerificationStatus.VERIFIED.name
            else -> CardVerificationStatus.NOT_VERIFIED.name
        }

        val resolvedCountry = when {
            card.countryCode.isNotBlank() && card.countryCode != "US" -> CountryCurrencyCatalog.normalizeCountryCode(card.countryCode)
            spec != null && spec.countryCode != "GLOBAL" -> spec.countryCode
            else -> CountryCurrencyCatalog.normalizeCountryCode(card.countryCode.ifBlank { "US" })
        }
        val resolvedBillingCurrency = CountryCurrencyCatalog.normalizeCurrencyCode(
            card.currency.ifBlank { spec?.billingCurrency ?: "USD" }
        )
        val resolvedIssuerId = card.issuerId.ifBlank {
            spec?.issuerId?.ifBlank { null }
                ?: GlobalBankCatalog.resolveByName(card.bankName, resolvedCountry)?.issuerId.orEmpty()
        }
        val resolvedFxFee = if (card.foreignTransactionFeePercent == 0.0 && !card.noForeignTransactionFee && spec != null) {
            spec.foreignTransactionFeePercent
        } else {
            card.foreignTransactionFeePercent
        }
        val resolvedNoFx = if (spec != null && card.dataSource != "MANUAL") {
            spec.foreignTransactionFeePercent <= 0.001
        } else {
            card.noForeignTransactionFee || resolvedFxFee <= 0.001
        }

        return card.copy(
            countryCode = resolvedCountry,
            currency = resolvedBillingCurrency,
            issuerId = resolvedIssuerId,
            foreignTransactionFeePercent = resolvedFxFee,
            noForeignTransactionFee = resolvedNoFx,
            network = resolvedNetwork,
            annualFee = resolvedAnnualFee,
            rewardProgram = resolvedProgram,
            pointValueCents = resolvedValuation,
            baseRewardRate = baseRate,
            diningRate = diningRate,
            groceryRate = groceryRate,
            travelRate = travelRate,
            gasRate = gasRate,
            shoppingRate = shoppingRate,
            cardColorHex = resolvedColor,
            cardImageUrl = cleanedImageUrl,
            artworkVariantId = resolvedVariantId,
            productId = spec?.productId.orEmpty(),
            verificationStatus = verificationStatus,
            rewardCurrencyType = currencyType,
            valuationBasisLabel = resolvedValuationLabel,
            localBackgroundFile = customConfig?.localBackgroundFileName.orEmpty(),
            localThumbnailFile = customConfig?.localThumbnailFileName.orEmpty(),
            useCustomArtwork = useCustomArtwork,
            customArtworkFitMode = customConfig?.cropFitMode ?: "COVER",
            customOverlayPreset = customConfig?.overlayPreset ?: "AUTO",
            customOverlayInkMode = customConfig?.overlayInkMode ?: "AUTO",
            customArtworkHasPrintedBranding = customConfig?.artworkHasPrintedBranding ?: false,
            isUserCustomized = hasCustomUserChanges
        )
    }

    /**
     * Dynamic reward calculation engine:
     * Expected rewards = Eligible amount × Applicable rate
     * Considers category, merchant, booking channel (Direct vs Issuer Portal), caps, and valuation basis.
     */
    fun calculateExpectedRewards(
        card: CreditCard,
        amount: Double,
        category: String,
        merchant: String = "",
        channel: BookingChannel = BookingChannel.DIRECT,
        valuationOverrideCents: Double? = null
    ): RewardCalculationResult {
        val spec = resolveProductSpec(card)
        val currency = resolveRewardCurrency(card, spec)
        val isCashback = currency.isCashback
        val valuationCents = valuationOverrideCents ?: effectiveValuationCents(card, spec)
        val normCat = CardCategories.normalize(category)
        val bucket = CardCategories.toRewardBucket(normCat)
        val merchantLower = merchant.trim().lowercase(Locale.US)
        val isWarehouseOrSuperstore = listOf("costco", "sam's", "sams club", "walmart", "target").any { it in merchantLower }
        val isHiltonMerchant = "hilton" in merchantLower || "waldorf" in merchantLower || "conrad" in merchantLower ||
            "doubletree" in merchantLower || "hampton inn" in merchantLower || "embassy suites" in merchantLower
        val isPharmacyMerchant = normCat == "PHARMACY" || listOf("cvs", "walgreens", "rite aid").any { it in merchantLower }

        var matchedRule: RewardEarnRule? = null

        if (spec != null && !card.isUserCustomized) {
            matchedRule = matchSpecRule(
                spec = spec,
                normCat = normCat,
                bucket = bucket,
                merchantLower = merchantLower,
                isWarehouseOrSuperstore = isWarehouseOrSuperstore,
                isHiltonMerchant = isHiltonMerchant,
                isPharmacyMerchant = isPharmacyMerchant,
                channel = channel
            )
        }

        val appliedRate: Double
        val ruleTitle: String
        val eligibilityNote: String?

        if (matchedRule != null) {
            appliedRate = matchedRule.rate
            ruleTitle = matchedRule.title
            val capWarning = if (matchedRule.spendCapAmount != null && amount > matchedRule.spendCapAmount) {
                "Exceeds ${CardWiseEngine.formatMoney(matchedRule.spendCapAmount, card.currency)} ${matchedRule.capPeriodLabel ?: "cap"}; spend above cap earns base rate."
            } else {
                matchedRule.capPeriodLabel?.let { capPeriod ->
                    matchedRule.spendCapAmount?.let { cap ->
                        "Cap: ${CardWiseEngine.formatMoney(cap, card.currency)} $capPeriod."
                    }
                }
            }
            eligibilityNote = listOfNotNull(
                matchedRule.eligibilityNote.takeIf { it.isNotBlank() },
                capWarning
            ).joinToString(" ").ifBlank { null }
        } else {
            appliedRate = when (bucket) {
                "DINING" -> card.diningRate
                "GROCERIES" -> if (isWarehouseOrSuperstore && card.groceryRate > card.baseRewardRate) card.baseRewardRate else card.groceryRate
                "TRAVEL" -> card.travelRate
                "GAS" -> card.gasRate
                "SHOPPING" -> card.shoppingRate
                else -> card.baseRewardRate
            }.coerceAtLeast(card.baseRewardRate)
            ruleTitle = "${CardCategories.displayLabel(normCat)} rate"
            eligibilityNote = if (isWarehouseOrSuperstore) {
                "Warehouse clubs & superstores usually earn the base rate rather than grocery multipliers."
            } else null
        }

        val effectiveEligibleAmount = if (matchedRule?.spendCapAmount != null && matchedRule.spendCapAmount < 10000.0 && amount > matchedRule.spendCapAmount) {
            matchedRule.spendCapAmount
        } else {
            amount
        }
        val overflowAmount = (amount - effectiveEligibleAmount).coerceAtLeast(0.0)
        val overflowBaseRate = spec?.baseRate ?: card.baseRewardRate

        val expectedUnitsEarned: Double
        val estimatedValueUsd: Double
        if (isCashback) {
            expectedUnitsEarned = (effectiveEligibleAmount * (appliedRate / 100.0)) +
                (overflowAmount * (overflowBaseRate / 100.0))
            estimatedValueUsd = if (valuationCents > 1.0 && spec?.rewardProgram?.contains("Ultimate Rewards", true) == true) {
                // Cashback dollar equivalent scaled if pooled with transfer partners
                expectedUnitsEarned * valuationCents
            } else {
                expectedUnitsEarned
            }
        } else {
            expectedUnitsEarned = ((effectiveEligibleAmount * appliedRate) + (overflowAmount * overflowBaseRate)).roundToLong().toDouble()
            estimatedValueUsd = (expectedUnitsEarned * valuationCents) / 100.0
        }

        return RewardCalculationResult(
            appliedRate = appliedRate,
            isCashbackPercent = isCashback,
            rewardCurrency = currency,
            matchedRuleTitle = ruleTitle,
            eligibilityNote = eligibilityNote,
            expectedUnitsEarned = expectedUnitsEarned,
            estimatedValueUsd = estimatedValueUsd,
            rateDisplay = formatRate(appliedRate, isCashback),
            valuationBasisNote = effectiveValuationLabel(card, spec)
        )
    }

    private fun matchSpecRule(
        spec: CardProductSpec,
        normCat: String,
        bucket: String,
        merchantLower: String,
        isWarehouseOrSuperstore: Boolean,
        isHiltonMerchant: Boolean,
        isPharmacyMerchant: Boolean,
        channel: BookingChannel
    ): RewardEarnRule? {
        val rules = spec.earnRules
        val baseRule = rules.firstOrNull { it.categoryBucket == RewardCategoryBucket.BASE } ?: rules.lastOrNull()

        // Brand hotel match (e.g. Hilton Honors at Hilton)
        if (isHiltonMerchant) {
            rules.firstOrNull { it.categoryBucket == RewardCategoryBucket.HOTELS_BRAND }?.let { return it }
        }

        val topEligibleRule = if (!isWarehouseOrSuperstore && normCat in setOf(
                "RESTAURANTS_DINING", "GROCERIES", "FUEL_GAS", "PHARMACY", "TRANSPORTATION",
                "SUBSCRIPTIONS", "ENTERTAINMENT", "MOVIES_EVENTS", "FITNESS_GYM", "HOME_FURNITURE"
            )
        ) {
            rules.firstOrNull { it.categoryBucket == RewardCategoryBucket.TOP_CATEGORY }
        } else null

        // Drugstores (e.g. Chase Freedom Flex / Unlimited 3% at CVS/Walgreens)
        if (isPharmacyMerchant) {
            rules.firstOrNull { it.categoryBucket == RewardCategoryBucket.DRUGSTORES }?.let { return it }
            if (topEligibleRule != null) return topEligibleRule
        }

        // Portal travel distinction (Capital One Travel, Chase Travel, Citi Travel, AmexTravel)
        if (normCat in setOf("HOTELS_ACCOMMODATION", "TRAVEL", "AUTOMOTIVE") && channel == BookingChannel.ISSUER_PORTAL) {
            rules.firstOrNull { it.categoryBucket == RewardCategoryBucket.TRAVEL_PORTAL_HOTELS_CARS }?.let { return it }
        }
        if (normCat in setOf("AIRLINES", "TRAVEL") && channel == BookingChannel.ISSUER_PORTAL) {
            rules.firstOrNull { it.categoryBucket == RewardCategoryBucket.TRAVEL_PORTAL_FLIGHTS }?.let { return it }
            rules.firstOrNull { it.categoryBucket == RewardCategoryBucket.TRAVEL_PORTAL_HOTELS_CARS }?.let { return it }
        }

        // Entertainment / Streaming
        if (normCat in setOf("ENTERTAINMENT", "MOVIES_EVENTS", "SUBSCRIPTIONS")) {
            val portalEnt = if (channel == BookingChannel.ISSUER_PORTAL) {
                rules.firstOrNull { it.categoryBucket == RewardCategoryBucket.ENTERTAINMENT && it.channel == BookingChannel.ISSUER_PORTAL }
            } else null
            if (portalEnt != null) return portalEnt
            rules.firstOrNull { it.categoryBucket == RewardCategoryBucket.ENTERTAINMENT && it.channel != BookingChannel.ISSUER_PORTAL }?.let { return it }
            if (topEligibleRule != null) return topEligibleRule
        }

        // Standard categories
        return when (bucket) {
            "DINING" -> rules.firstOrNull { it.categoryBucket == RewardCategoryBucket.DINING } ?: topEligibleRule ?: baseRule
            "GROCERIES" -> if (isWarehouseOrSuperstore) {
                baseRule
            } else {
                rules.firstOrNull { it.categoryBucket == RewardCategoryBucket.GROCERIES } ?: topEligibleRule ?: baseRule
            }
            "TRAVEL" -> {
                if (normCat == "TRANSPORTATION") {
                    rules.firstOrNull { it.categoryBucket == RewardCategoryBucket.TRANSIT }
                        ?: topEligibleRule
                        ?: rules.firstOrNull { it.categoryBucket == RewardCategoryBucket.TRAVEL_GENERAL }
                        ?: baseRule
                } else {
                    rules.firstOrNull { it.categoryBucket == RewardCategoryBucket.TRAVEL_GENERAL } ?: baseRule
                }
            }
            "GAS" -> rules.firstOrNull { it.categoryBucket == RewardCategoryBucket.GAS } ?: topEligibleRule ?: baseRule
            "SHOPPING" -> rules.firstOrNull { it.categoryBucket == RewardCategoryBucket.SHOPPING } ?: topEligibleRule ?: baseRule
            else -> topEligibleRule ?: baseRule
        }
    }

    /**
     * Generates missing verified CardBenefit entries strictly scoped to a single card.
     * Never duplicates existing benefits or copies benefits across cards.
     */
    fun missingVerifiedBenefitsForCard(
        card: CreditCard,
        existingBenefits: List<CardBenefit>
    ): List<CardBenefit> {
        val spec = resolveProductSpec(card) ?: return emptyList()
        val cardExisting = existingBenefits.filter { it.cardId == card.id }
        val existingNames = cardExisting.map { it.benefitName.lowercase(Locale.US).trim() }.toSet()

        return spec.benefits
            .filter { it.isTrackableCredit && it.annualValueUsd > 0.0 }
            .filter { benSpec ->
                val norm = benSpec.name.lowercase(Locale.US).trim()
                norm !in existingNames && existingNames.none { it in norm || norm in it }
            }
            .map { benSpec ->
                CardBenefit(
                    id = "auto_ben_${card.id}_${benSpec.id}_${UUID.randomUUID().toString().take(4)}",
                    userId = card.userId,
                    cardId = card.id,
                    cardName = card.cardName,
                    bankName = card.bankName,
                    benefitName = benSpec.name,
                    category = benSpec.category,
                    totalValue = benSpec.annualValueUsd,
                    usedValue = 0.0,
                    currency = card.currency,
                    expirationDate = card.renewalDate.ifBlank { "2027-12-31" },
                    cashEquivalent = benSpec.isCashEquivalent
                )
            }
    }

    data class EarnRuleDisplayItem(
        val id: String,
        val title: String,
        val rateDisplay: String,
        val rate: Double,
        val isCashbackPercent: Boolean,
        val categoryBucket: RewardCategoryBucket,
        val channel: BookingChannel = BookingChannel.ANY,
        val spendCapAmount: Double? = null,
        val capPeriodLabel: String? = null,
        val eligibilityNote: String = ""
    )

    data class GroupedEarnRules(
        val bonusRules: List<EarnRuleDisplayItem>,
        val baseRateDisplay: String,
        val baseRuleTitle: String,
        val baseCategoriesIncluded: List<String>,
        val baseEligibilityNote: String? = null
    )

    /**
     * Groups earn multipliers so categories sharing the base earning rate are never duplicated
     * across repetitive tiles, while preserving bonus multipliers, portal distinctions, and caps.
     */
    fun groupEarnRulesForDisplay(
        card: CreditCard,
        spec: CardProductSpec? = resolveProductSpec(card)
    ): GroupedEarnRules {
        val currency = resolveRewardCurrency(card, spec)
        val isCashback = currency.isCashback

        if (spec != null && !card.isUserCustomized) {
            val baseRate = spec.baseRate
            val bonusRules = mutableListOf<EarnRuleDisplayItem>()
            val baseCategories = linkedSetOf<String>()
            var baseEligibility: String? = null
            var baseTitle = "Everyday Base Rate"

            val coveredBuckets = mutableSetOf<RewardCategoryBucket>()
            for (rule in spec.earnRules) {
                val isBaseOnly = rule.rate <= baseRate + 1e-6 &&
                    rule.channel == BookingChannel.ANY &&
                    rule.spendCapAmount == null &&
                    !rule.isPromotional
                if (isBaseOnly) {
                    if (rule.categoryBucket == RewardCategoryBucket.BASE) {
                        baseTitle = rule.title
                        if (rule.eligibilityNote.isNotBlank()) baseEligibility = rule.eligibilityNote
                    } else {
                        baseCategories.add(rule.categoryBucket.label)
                    }
                } else {
                    coveredBuckets.add(rule.categoryBucket)
                    bonusRules.add(
                        EarnRuleDisplayItem(
                            id = rule.id,
                            title = rule.title,
                            rateDisplay = rule.formattedRate(),
                            rate = rule.rate,
                            isCashbackPercent = rule.isCashbackPercent,
                            categoryBucket = rule.categoryBucket,
                            channel = rule.channel,
                            spendCapAmount = rule.spendCapAmount,
                            capPeriodLabel = rule.capPeriodLabel,
                            eligibilityNote = rule.eligibilityNote
                        )
                    )
                }
            }

            if (RewardCategoryBucket.DINING !in coveredBuckets) baseCategories.add("Dining")
            if (RewardCategoryBucket.GROCERIES !in coveredBuckets) baseCategories.add("Groceries")
            if (RewardCategoryBucket.TRAVEL_GENERAL !in coveredBuckets) baseCategories.add("Travel (Direct)")
            if (RewardCategoryBucket.GAS !in coveredBuckets) baseCategories.add("Gas")
            if (RewardCategoryBucket.SHOPPING !in coveredBuckets) baseCategories.add("Shopping")
            baseCategories.add("All other eligible purchases")

            return GroupedEarnRules(
                bonusRules = bonusRules,
                baseRateDisplay = formatRate(baseRate, isCashback),
                baseRuleTitle = baseTitle,
                baseCategoriesIncluded = baseCategories.toList(),
                baseEligibilityNote = baseEligibility
            )
        } else {
            val baseRate = card.baseRewardRate
            val categoryRates = listOf(
                Triple("dining", RewardCategoryBucket.DINING, card.diningRate),
                Triple("grocery", RewardCategoryBucket.GROCERIES, card.groceryRate),
                Triple("travel", RewardCategoryBucket.TRAVEL_GENERAL, card.travelRate),
                Triple("gas", RewardCategoryBucket.GAS, card.gasRate),
                Triple("shopping", RewardCategoryBucket.SHOPPING, card.shoppingRate)
            )
            val bonusRules = mutableListOf<EarnRuleDisplayItem>()
            val baseCategories = linkedSetOf<String>()
            for ((key, bucket, rate) in categoryRates) {
                if (rate > baseRate + 1e-6) {
                    bonusRules.add(
                        EarnRuleDisplayItem(
                            id = "custom_$key",
                            title = bucket.label,
                            rateDisplay = formatRate(rate, isCashback),
                            rate = rate,
                            isCashbackPercent = isCashback,
                            categoryBucket = bucket
                        )
                    )
                } else {
                    baseCategories.add(bucket.label)
                }
            }
            baseCategories.add("All other eligible purchases")
            return GroupedEarnRules(
                bonusRules = bonusRules,
                baseRateDisplay = formatRate(baseRate, isCashback),
                baseRuleTitle = "Base Earning Rate",
                baseCategoriesIncluded = baseCategories.toList()
            )
        }
    }

    fun formatStatementClosingDate(closingDay: Int): String {
        val day = closingDay.coerceIn(1, 31)
        val suffix = when {
            day in 11..13 -> "th"
            day % 10 == 1 -> "st"
            day % 10 == 2 -> "nd"
            day % 10 == 3 -> "rd"
            else -> "th"
        }
        return "$day$suffix of each month"
    }
}
