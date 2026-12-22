package com.example.domain

import com.example.model.AnnualFeeAnalysis
import com.example.model.CardBenefit
import com.example.model.CardOffer
import com.example.model.CardTransaction
import com.example.model.CreditCard
import com.example.model.ExtractedTransactionDraft
import com.example.model.SmartWalletRecommendation
import com.example.model.TransactionAnomaly
import com.example.model.UserProfile
import com.example.model.WelcomeBonus
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.roundToLong

object CardWiseEngine {

    private val isoFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun todayIso(timeZoneId: String = CountryCurrencyCatalog.detectDeviceTimeZoneId()): String =
        CountryCurrencyCatalog.todayIsoInZone(timeZoneId)

    fun daysUntil(isoDate: String): Long? {
        if (isoDate.isBlank()) return null
        return try {
            val target = isoFormat.parse(isoDate) ?: return null
            val today = isoFormat.parse(todayIso()) ?: Date()
            val diffMs = target.time - today.time
            TimeUnit.MILLISECONDS.toDays(diffMs)
        } catch (_: Exception) {
            null
        }
    }

    fun convertAmount(
        amount: Double,
        fromCurrency: String,
        toCurrency: String,
        usdToInrRate: Double,
        fxRatesFromUsd: Map<String, Double> = emptyMap()
    ): Double = GlobalCurrencyFormatter.convert(
        amount = amount,
        fromCurrency = fromCurrency,
        toCurrency = toCurrency,
        ratesFromUsd = fxRatesFromUsd,
        usdToInrRate = usdToInrRate
    )

    fun formatMoney(
        amount: Double,
        currency: String = "USD",
        numberLocaleTag: String = "AUTO",
        countryCode: String = "US",
        disambiguateSymbol: Boolean = false
    ): String = GlobalCurrencyFormatter.format(
        amount = amount,
        currencyCode = currency,
        numberLocaleTag = numberLocaleTag,
        countryCode = countryCode,
        disambiguateSymbol = disambiguateSymbol
    )

    fun formatCompactNumber(value: Long, localeTag: String = "en-US"): String {
        val nf = NumberFormat.getIntegerInstance(Locale.forLanguageTag(localeTag))
        return nf.format(value)
    }

    /**
     * Best Card To Use – Smart Wallet Recommendation Engine
     * Ranks all active cards by total estimated reward value (category rate + point valuation +
     * matching offers + welcome bonus awareness) without encouraging unnecessary spend.
     */
    fun recommendBestCards(
        merchant: String,
        amount: Double,
        category: String,
        currency: String,
        cards: List<CreditCard>,
        offers: List<CardOffer>,
        welcomeBonuses: List<WelcomeBonus>,
        usdToInrRate: Double,
        fxRatesFromUsd: Map<String, Double> = emptyMap(),
        merchantCountryCode: String = "",
        channel: BookingChannel = BookingChannel.DIRECT
    ): List<SmartWalletRecommendation> {
        if (amount <= 0.0 || cards.isEmpty()) return emptyList()
        val merchantLower = merchant.trim().lowercase()
        val eligibleCards = cards.filter { it.activeTracking }
        if (eligibleCards.isEmpty()) return emptyList()
        val txCurrency = CountryCurrencyCatalog.normalizeCurrencyCode(currency)
        val normalizedMerchantCountry = merchantCountryCode.trim().uppercase()

        val warehouseWarning = if (
            merchantLower.contains("costco") ||
            merchantLower.contains("sam's") ||
            merchantLower.contains("walmart") ||
            merchantLower.contains("target")
        ) {
            "Warehouse clubs & superstores often code outside standard Groceries; Costco in-store US requires Visa."
        } else null

        val scored = eligibleCards.map { card ->
            val cardCurrency = CountryCurrencyCatalog.normalizeCurrencyCode(card.currency)
            val effectiveAmountInCardCurrency = convertAmount(amount, txCurrency, cardCurrency, usdToInrRate, fxRatesFromUsd)

            // Network restriction check (e.g., Costco US warehouse is Visa-only, domestic-only networks abroad)
            val costcoIncompatible = merchantLower.contains("costco") &&
                cardCurrency == "USD" &&
                card.network != "VISA"
            val crossBorderNetworkNote = when {
                normalizedMerchantCountry.isNotBlank() &&
                    card.countryCode.isNotBlank() &&
                    !normalizedMerchantCountry.equals(card.countryCode, ignoreCase = true) -> {
                    when (card.network) {
                        "RUPAY" -> "RuPay acceptance outside India requires JCB/Diners/Discover international co-badged support."
                        "DISCOVER" -> "Discover international acceptance varies outside North America unless merchant supports Diners/UnionPay."
                        "AMEX" -> "Amex acceptance can vary at smaller international merchants; carry a Visa/Mastercard backup."
                        "UNIONPAY" -> "UnionPay acceptance varies by merchant region."
                        else -> null
                    }
                }
                else -> null
            }

            val calc = RewardCalculationEngine.calculateExpectedRewards(
                card = card,
                amount = effectiveAmountInCardCurrency,
                category = category,
                merchant = merchant,
                channel = channel
            )
            val valuationCents = RewardCalculationEngine.effectiveValuationCents(card)
            val appliedMultiplier = if (costcoIncompatible) 0.0 else calc.appliedRate
            val isCashbackCard = calc.isCashbackPercent

            val estimatedPoints: Long = if (isCashbackCard || costcoIncompatible) 0L else calc.expectedUnitsEarned.roundToLong()
            val baseValueCardCurrency: Double = if (costcoIncompatible) 0.0 else calc.estimatedValueUsd

            // Check matching active non-expired offers
            val matchingOffer = offers.firstOrNull { offer ->
                !offer.used &&
                    (offer.cardId == card.id || offer.cardName.equals(card.cardName, ignoreCase = true)) &&
                    (daysUntil(offer.expirationDate)?.let { it >= 0 } ?: true) &&
                    effectiveAmountInCardCurrency >= offer.minSpend &&
                    (
                        (merchantLower.isNotBlank() && offer.merchant.lowercase().contains(merchantLower)) ||
                            (merchantLower.isNotBlank() && merchantLower.contains(offer.merchant.lowercase())) ||
                            offer.category.equals(category, ignoreCase = true)
                        )
            }

            val offerBonusCardCurrency = if (matchingOffer != null && !costcoIncompatible) {
                val pctValue = if (matchingOffer.discountPercent > 0.0) {
                    effectiveAmountInCardCurrency * (matchingOffer.discountPercent / 100.0)
                } else 0.0
                val ptsValue = (matchingOffer.bonusPoints * valuationCents) / 100.0
                val rawBonus = matchingOffer.cashbackAmount + pctValue + ptsValue
                if (matchingOffer.maxReward > 0.0) rawBonus.coerceAtMost(matchingOffer.maxReward) else rawBonus
            } else 0.0

            // Check active welcome bonus
            val activeBonus = welcomeBonuses.firstOrNull { wb ->
                !wb.bonusReceived &&
                    wb.remainingSpend > 0.0 &&
                    (wb.cardId == card.id || wb.cardName.equals(card.cardName, ignoreCase = true)) &&
                    (daysUntil(wb.deadlineDate)?.let { it >= 0 } ?: true)
            }

            val wbBoostCardCurrency = if (activeBonus != null && !costcoIncompatible && activeBonus.minimumSpend > 0.0) {
                val contributionRatio = (effectiveAmountInCardCurrency / activeBonus.minimumSpend).coerceAtMost(1.0)
                activeBonus.estimatedValue * contributionRatio * 0.35
            } else 0.0

            // Foreign transaction fee estimate when purchase currency != card billing currency
            val isCrossCurrency = txCurrency != cardCurrency ||
                (normalizedMerchantCountry.isNotBlank() && card.countryCode.isNotBlank() && !normalizedMerchantCountry.equals(card.countryCode, ignoreCase = true))
            val fxFeePct = if (isCrossCurrency && !card.noForeignTransactionFee) {
                card.foreignTransactionFeePercent.coerceAtLeast(0.0)
            } else 0.0
            val fxFeeCardCurrency = if (fxFeePct > 0.0) effectiveAmountInCardCurrency * (fxFeePct / 100.0) else 0.0
            val fxFeeDisplay = convertAmount(fxFeeCardCurrency, cardCurrency, txCurrency, usdToInrRate, fxRatesFromUsd)

            val totalValueCardCurrency = baseValueCardCurrency + offerBonusCardCurrency
            val netValueCardCurrency = totalValueCardCurrency - fxFeeCardCurrency
            val totalDisplayValue = convertAmount(totalValueCardCurrency, cardCurrency, txCurrency, usdToInrRate, fxRatesFromUsd)
            val netEffectiveDisplayValue = convertAmount(netValueCardCurrency, cardCurrency, txCurrency, usdToInrRate, fxRatesFromUsd)
            val offerDisplayValue = convertAmount(offerBonusCardCurrency, cardCurrency, txCurrency, usdToInrRate, fxRatesFromUsd)
            val rankScore = convertAmount(netValueCardCurrency + wbBoostCardCurrency, cardCurrency, txCurrency, usdToInrRate, fxRatesFromUsd)

            val reasonParts = mutableListOf<String>()
            if (costcoIncompatible) {
                reasonParts.add("Not accepted in-store at Costco US (Visa network required).")
            } else {
                val unitValuation = GlobalCurrencyFormatter.formatMinorUnitValuation(valuationCents, cardCurrency)
                if (isCashbackCard) {
                    reasonParts.add("${calc.rateDisplay} cashback (${calc.matchedRuleTitle})")
                } else {
                    reasonParts.add("${calc.rateDisplay} ${card.rewardProgram.ifBlank { "points" }} (~$unitValuation)")
                }
                if (matchingOffer != null && offerBonusCardCurrency > 0.0) {
                    val statusTag = if (matchingOffer.activated) "activated" else "needs activation"
                    reasonParts.add("+ Offer '${matchingOffer.title}' ($statusTag)")
                }
                if (activeBonus != null) {
                    reasonParts.add("Counts toward welcome bonus (${formatMoney(activeBonus.remainingSpend, activeBonus.currency)} left)")
                }
                if (isCrossCurrency) {
                    if (card.noForeignTransactionFee || card.foreignTransactionFeePercent == 0.0) {
                        reasonParts.add("0% foreign transaction fee")
                    } else {
                        reasonParts.add("-${"%.1f".format(fxFeePct)}% FX fee (${formatMoney(fxFeeDisplay, txCurrency)})")
                    }
                }
            }

            val uncertainty = when {
                costcoIncompatible -> "Network incompatibility detected for Costco US."
                crossBorderNetworkNote != null -> crossBorderNetworkNote
                calc.eligibilityNote != null -> calc.eligibilityNote
                warehouseWarning != null -> warehouseWarning
                txCurrency != cardCurrency && fxFeePct > 0.0 ->
                    "Purchase ($txCurrency) differs from card ($cardCurrency); estimated ${"%.1f".format(fxFeePct)}% FX fee deducted from net value."
                txCurrency != cardCurrency ->
                    "Card ($cardCurrency) converts from $txCurrency at issuer settlement FX rate."
                else -> null
            }

            Pair(
                rankScore,
                SmartWalletRecommendation(
                    rank = 0,
                    card = card,
                    appliedMultiplier = appliedMultiplier,
                    estimatedPoints = estimatedPoints,
                    estimatedCashback = if (isCashbackCard) convertAmount(baseValueCardCurrency + offerBonusCardCurrency, cardCurrency, txCurrency, usdToInrRate, fxRatesFromUsd) else offerDisplayValue,
                    estimatedMonetaryValue = totalDisplayValue,
                    offerBonusValue = offerDisplayValue,
                    contributesToWelcomeBonus = activeBonus != null && !costcoIncompatible,
                    welcomeBonusRemaining = activeBonus?.remainingSpend ?: 0.0,
                    reason = reasonParts.joinToString(" • "),
                    uncertaintyNote = uncertainty,
                    estimatedFxFeeAmount = fxFeeDisplay,
                    netEffectiveValue = netEffectiveDisplayValue
                )
            )
        }

        return scored
            .sortedByDescending { it.first }
            .mapIndexed { index, pair -> pair.second.copy(rank = index + 1) }
    }

    /**
     * Annual Fee Optimizer: Evaluates whether each card generates positive net value
     * without assuming non-cash perks equal 100% cash value.
     */
    fun analyzeAnnualFees(
        cards: List<CreditCard>,
        benefits: List<CardBenefit>
    ): List<AnnualFeeAnalysis> {
        return cards.map { card ->
            val cardBenefits = benefits.filter {
                it.cardId == card.id || (card.id.isBlank() && it.cardName.equals(card.cardName, ignoreCase = true))
            }
            val cashCreditsUsed = cardBenefits.filter { it.cashEquivalent }.sumOf { it.usedValue }
            val nonCashPerksUsed = cardBenefits.filter { !it.cashEquivalent }.sumOf { it.usedValue }
            val totalAvail = cardBenefits.sumOf { it.totalValue }
            val remainingCredits = cardBenefits.sumOf { it.remainingValue }

            val valuationCents = RewardCalculationEngine.effectiveValuationCents(card)
            val annualRewardsValue = ((card.pointsEarnedYear * valuationCents) / 100.0) + card.cashbackEarned
            // Conservative weighting: count 100% of used cash credits + 50% of non-cash perks + rewards earned
            val conservativeBenefitValue = cashCreditsUsed + (nonCashPerksUsed * 0.5)
            val netValue = (conservativeBenefitValue + annualRewardsValue) - card.annualFee

            val (verdict, explanation) = when {
                card.annualFee <= 0.0 -> "KEEP" to "No annual fee — strong zero-cost keeper card earning ${formatMoney(annualRewardsValue, card.currency)}/yr in estimated rewards."
                netValue >= card.annualFee * 0.25 -> "KEEP" to "Positive net value of ${formatMoney(netValue, card.currency)} after subtracting the ${formatMoney(card.annualFee, card.currency)} annual fee (counting cash credits at 100% and non-cash perks at 50%)."
                netValue >= 0.0 && remainingCredits > 0.0 -> "USE_BENEFITS" to "Marginally positive (+${formatMoney(netValue, card.currency)}). Redeem ${formatMoney(remainingCredits, card.currency)} in remaining benefits before renewal (${card.renewalDate.ifBlank { "upcoming" }})."
                remainingCredits >= abs(netValue) && remainingCredits > 0.0 -> "USE_BENEFITS" to "Currently below break-even by ${formatMoney(abs(netValue), card.currency)}, but ${formatMoney(remainingCredits, card.currency)} in unused credits could offset the fee if naturally used."
                netValue > -(card.annualFee * 0.5) -> "CONSIDER_DOWNGRADE" to "Net value is ${formatMoney(netValue, card.currency)}. Consider downgrading to a no-annual-fee card in the same issuer family to preserve credit history."
                else -> "CONSIDER_CANCEL" to "Annual fee (${formatMoney(card.annualFee, card.currency)}) significantly exceeds realized cash credits and rewards (${formatMoney(conservativeBenefitValue + annualRewardsValue, card.currency)}). Evaluate cancelling or requesting a product change before ${card.renewalDate.ifBlank { "renewal" }}."
            }

            AnnualFeeAnalysis(
                card = card,
                cashCreditsUsed = cashCreditsUsed,
                nonCashPerksUsed = nonCashPerksUsed,
                totalBenefitsAvailable = totalAvail,
                remainingCredits = remainingCredits,
                estimatedAnnualRewardsValue = annualRewardsValue,
                netAnnualValue = netValue,
                verdict = verdict,
                explanation = explanation
            )
        }.sortedByDescending { it.card.annualFee }
    }

    /**
     * Duplicate Charge & Unusual Spending Alert Detector
     * Informational indicator only — never confirms fraud or initiates disputes.
     */
    fun detectAnomalies(transactions: List<CardTransaction>): List<TransactionAnomaly> {
        val anomalies = mutableListOf<TransactionAnomaly>()
        val purchases = transactions.filter {
            !it.deletedAudit && !it.excludeFromAnalytics &&
                com.example.model.CardTransactionTypes.isPurchaseSpending(it.transactionType) &&
                it.alertStatus != "DISMISSED"
        }
        val seenIds = mutableSetOf<String>()

        // 1. User-flagged transactions
        purchases.filter { it.alertStatus == "FLAGGED" }.forEach { tx ->
            seenIds.add(tx.id)
            anomalies.add(
                TransactionAnomaly(
                    transaction = tx,
                    detectionType = "USER_FLAGGED",
                    severity = "HIGH",
                    reason = tx.alertReason.ifBlank { "Flagged by you for review." },
                    recommendedAction = "Verify receipt or contact your card issuer directly if unrecognized."
                )
            )
        }

        // 2. Potential duplicate charges (same card + merchant + exact amount within 2 days)
        val sortedByDate = purchases.sortedByDescending { it.transactionDate }
        for (i in sortedByDate.indices) {
            val a = sortedByDate[i]
            if (a.alertStatus == "LEGITIMATE") continue
            for (j in i + 1 until sortedByDate.size) {
                val b = sortedByDate[j]
                if (a.cardId == b.cardId &&
                    a.merchant.equals(b.merchant, ignoreCase = true) &&
                    abs(a.amount - b.amount) < 0.01 &&
                    daysBetween(a.transactionDate, b.transactionDate) <= 2L
                ) {
                    if (seenIds.add(a.id)) {
                        anomalies.add(
                            TransactionAnomaly(
                                transaction = a,
                                detectionType = "DUPLICATE_CHARGE",
                                severity = "HIGH",
                                reason = "Potential duplicate charge: identical ${formatMoney(a.amount, a.currency)} at ${a.merchant} within 48 hours (${b.transactionDate} & ${a.transactionDate}).",
                                recommendedAction = "Check if one charge is pending or an accidental double-bill before contacting the merchant."
                            )
                        )
                    }
                }
            }
        }

        // 3. Unusual large purchase (> 2.2x average purchase and above currency-appropriate floor)
        val byCurrency = purchases.groupBy { CountryCurrencyCatalog.normalizeCurrencyCode(it.currency) }
        byCurrency.forEach { (curr, list) ->
            if (list.size >= 3) {
                val avg = list.map { it.amount }.average()
                val floor = when (curr) {
                    "JPY", "KRW", "CLP" -> 25000.0
                    "INR" -> 15000.0
                    "VND", "IDR" -> 2500000.0
                    else -> 250.0
                }
                list.filter {
                    it.alertStatus != "LEGITIMATE" &&
                        it.amount >= floor &&
                        it.amount >= avg * 2.2
                }.forEach { tx ->
                    if (seenIds.add(tx.id)) {
                        anomalies.add(
                            TransactionAnomaly(
                                transaction = tx,
                                detectionType = "UNUSUAL_LARGE",
                                severity = "MEDIUM",
                                reason = "Unusually large purchase (${formatMoney(tx.amount, tx.currency)}) — ${"%.1f".format(tx.amount / avg)}x your typical ${curr} transaction average (${formatMoney(avg, curr)}).",
                                recommendedAction = "Confirm this purchase matches your records and mark as legitimate if expected."
                            )
                        )
                    }
                }
            }
        }

        // 4. Rapid merchant frequency (>= 3 charges at same merchant within 7 days)
        purchases.groupBy { "${it.cardId}|${it.merchant.lowercase()}" }.values.forEach { group ->
            if (group.size >= 3) {
                val latest = group.maxByOrNull { it.transactionDate } ?: return@forEach
                val earliest = group.minByOrNull { it.transactionDate } ?: return@forEach
                if (latest.alertStatus != "LEGITIMATE" && daysBetween(latest.transactionDate, earliest.transactionDate) <= 7L) {
                    if (seenIds.add(latest.id)) {
                        anomalies.add(
                            TransactionAnomaly(
                                transaction = latest,
                                detectionType = "RAPID_FREQUENCY",
                                severity = "MEDIUM",
                                reason = "${group.size} charges at ${latest.merchant} within 7 days.",
                                recommendedAction = "Review multiple charges to ensure no unintended repeat billing."
                            )
                        )
                    }
                }
            }
        }

        return anomalies.sortedByDescending { it.severity == "HIGH" }
    }

    private fun daysBetween(d1: String, d2: String): Long {
        return try {
            val t1 = isoFormat.parse(d1)?.time ?: return 999L
            val t2 = isoFormat.parse(d2)?.time ?: return 999L
            TimeUnit.MILLISECONDS.toDays(abs(t1 - t2))
        } catch (_: Exception) {
            999L
        }
    }

    /**
     * Local deterministic CSV statement parser for fast preview + duplicate check
     */
    fun parseCsvTransactions(
        csvContent: String,
        existingTransactions: List<CardTransaction>
    ): List<ExtractedTransactionDraft> {
        val lines = csvContent.lines().map { it.trim() }.filter { it.isNotBlank() }
        if (lines.isEmpty()) return emptyList()

        val result = mutableListOf<ExtractedTransactionDraft>()
        val startIndex = if (lines.first().lowercase().contains("date") || lines.first().lowercase().contains("merchant") || lines.first().lowercase().contains("amount")) 1 else 0

        for (i in startIndex until lines.size) {
            val cols = lines[i].split(",").map { it.trim().trim('"') }
            if (cols.size < 3) continue
            val dateStr = cols.getOrNull(0).orEmpty().ifBlank { todayIso() }
            val merchant = cols.getOrNull(1).orEmpty().ifBlank { "Imported Merchant" }
            val rawAmt = cols.getOrNull(2).orEmpty()
                .replace(Regex("[₹£€¥\$]"), "")
                .replace(Regex("\\b(USD|INR|GBP|EUR|CAD|AUD|JPY|SGD|AED|CHF|HKD|NZD)\\b", RegexOption.IGNORE_CASE), "")
                .replace(",", "")
                .trim()
            val parsedAmt = rawAmt.toDoubleOrNull() ?: continue
            val amount = abs(parsedAmt)
            val category = cols.getOrNull(3)?.uppercase()?.takeIf { it in com.example.model.CardCategories.ALL }
                ?: inferCategory(merchant)
            val txType = if (parsedAmt < 0) "REFUND" else "PURCHASE"
            val isDup = existingTransactions.any {
                it.merchant.equals(merchant, ignoreCase = true) &&
                    abs(it.amount - amount) < 0.01 &&
                    it.transactionDate == dateStr
            }
            result.add(
                ExtractedTransactionDraft(
                    merchant = merchant.take(100),
                    amount = amount,
                    date = dateStr.take(20),
                    category = category,
                    type = txType,
                    potentialDuplicate = isDup,
                    selected = !isDup
                )
            )
        }
        return result
    }

    fun inferCategory(merchant: String): String {
        val m = merchant.lowercase()
        return when {
            listOf("whole foods", "trader joe", "kroger", "safeway", "costco", "h-e-b", "grocery", "market").any { it in m } -> "GROCERIES"
            listOf("starbucks", "chipotle", "restaurant", "cafe", "dining", "doordash", "ubereats", "bistro").any { it in m } -> "DINING"
            listOf("delta", "united", "marriott", "hilton", "airbnb", "uber", "lyft", "airline", "hotel", "expedia").any { it in m } -> "TRAVEL"
            listOf("shell", "chevron", "exxon", "bp", "fuel", "gas").any { it in m } -> "GAS"
            listOf("netflix", "spotify", "icloud", "adobe", "prime", "youtube", "chatgpt", "gym").any { it in m } -> "SUBSCRIPTIONS"
            listOf("amazon", "apple", "target", "best buy", "walmart", "nike", "store").any { it in m } -> "SHOPPING"
            listOf("electric", "water", "verizon", "at&t", "comcast", "internet").any { it in m } -> "UTILITIES"
            listOf("geico", "progressive", "insurance", "allstate").any { it in m } -> "INSURANCE"
            listOf("cvs", "walgreens", "pharmacy", "hospital", "clinic", "dental", "health").any { it in m } -> "HEALTHCARE"
            listOf("amc", "cinema", "ticketmaster", "concert", "movie", "game").any { it in m } -> "ENTERTAINMENT"
            else -> "OTHER"
        }
    }

    /**
     * Export complete CardWise financial data to clean CSV format (for zero-permission CreateDocument).
     */
    fun buildExportCsv(
        profile: UserProfile,
        cards: List<CreditCard>,
        transactions: List<CardTransaction>
    ): String {
        val sb = StringBuilder()
        val displayCurr = profile.effectiveDisplayCurrency
        sb.appendLine("# CardWise Global Export - Generated ${todayIso(profile.timeZoneId)} - Country: ${profile.homeCountryCode} - Display Currency: $displayCurr")
        sb.appendLine()
        sb.appendLine("SECTION,COUNTRY,BANK,CARD_NAME,LAST4,CURRENCY,CREDIT_LIMIT,CURRENT_BALANCE,STATEMENT_BALANCE,DUE_DATE,STATUS,POINTS_BALANCE,ANNUAL_FEE,FX_FEE_PCT")
        cards.forEach { c ->
            sb.appendLine("CARD,${c.countryCode},\"${c.bankName}\",\"${c.cardName}\",${c.lastFourDigits},${c.currency},${c.creditLimit},${c.currentBalance},${c.statementBalance},${c.paymentDueDate},${c.paymentStatus},${c.pointsBalance},${c.annualFee},${c.foreignTransactionFeePercent}")
        }
        sb.appendLine()
        sb.appendLine("SECTION,DATE,CARD_NAME,MERCHANT,CATEGORY,TYPE,CURRENCY,AMOUNT,ORIGINAL_CURRENCY,ORIGINAL_AMOUNT,FX_FEE,TRIP_ID,POINTS,ALERT_STATUS")
        transactions.forEach { t ->
            sb.appendLine("TRANSACTION,${t.transactionDate},\"${t.cardName}\",\"${t.merchant}\",${t.category},${t.transactionType},${t.currency},${t.amount},${t.originalCurrency},${t.originalAmount},${t.foreignTransactionFeeAmount},${t.tripId},${t.rewardPointsEarned},${t.alertStatus}")
        }
        return sb.toString()
    }
}
