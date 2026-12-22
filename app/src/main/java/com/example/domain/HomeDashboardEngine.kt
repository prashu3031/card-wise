package com.example.domain

import com.example.model.BudgetAlertNotice
import com.example.model.BudgetStatusItem
import com.example.model.CardCategories
import com.example.model.CardTransaction
import com.example.model.CardTransactionTypes
import com.example.model.CreditCard
import com.example.model.ExpenseBudget
import com.example.model.SubscriptionItem
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs

enum class SpendingPeriodFilter(val label: String) {
    WEEK("Week"),
    MONTH("Month"),
    THREE_MONTHS("3 Months"),
    YEAR("Year")
}

enum class OverviewSpendingPeriod(val label: String) {
    THIS_MONTH("This Month"),
    LAST_30_DAYS("Last 30 Days"),
    THIS_YEAR("This Year")
}

data class HomeOverviewSpendingSummary(
    val period: OverviewSpendingPeriod,
    val netSpend: Double,
    val grossSpend: Double,
    val refundsTotal: Double,
    val previousPeriodSpend: Double,
    val percentDelta: Double?,
    val transactionCount: Int,
    val rangeLabel: String
)

data class SpendingChartPoint(
    val label: String,
    val amount: Double,
    val transactionCount: Int
)

data class HomeSpendingTrendSummary(
    val period: SpendingPeriodFilter,
    val grossSpend: Double,
    val refundsTotal: Double,
    val netSpend: Double,
    val transactionCount: Int,
    val averageTransactionAmount: Double,
    val previousPeriodSpend: Double,
    val percentDelta: Double?,
    val periodRangeLabel: String,
    val buckets: List<SpendingChartPoint>
)

data class CardRewardSummaryItem(
    val card: CreditCard,
    val rewardCurrency: RewardCurrency,
    val formattedBalance: String,
    val rawUnits: Long,
    val cashbackAmount: Double,
    val estimatedValueUsd: Double,
    val valuationCentsPerUnit: Double,
    val valuationLabel: String
)

data class HomeRewardsBreakdown(
    val pointsTotal: Long,
    val pointsEstimatedValueUsd: Double,
    val pointsCards: List<CardRewardSummaryItem>,
    val milesTotal: Long,
    val milesEstimatedValueUsd: Double,
    val milesCards: List<CardRewardSummaryItem>,
    val cashbackTotalUsd: Double,
    val cashbackCards: List<CardRewardSummaryItem>,
    val totalEstimatedValueUsd: Double,
    val activeRewardCardsCount: Int,
    val allItems: List<CardRewardSummaryItem>
)

data class RenewalReminderItem(
    val card: CreditCard,
    val annualFee: Double,
    val renewalDate: String,
    val daysUntilRenewal: Long?
)

data class HomeFinancialHealthSummary(
    val totalLimit: Double,
    val totalBalance: Double,
    val totalAvailable: Double,
    val overallUtilizationPercent: Double,
    val activeCardsCount: Int,
    val totalCardsCount: Int,
    val totalAnnualFees: Double,
    val feeCardsCount: Int,
    val dueThisCycle: Double,
    val overdueCount: Int,
    val upcomingPayments: List<CreditCard>,
    val renewalReminders: List<RenewalReminderItem>
)

data class HomeMonthlyBudgetSummary(
    val hasBudgets: Boolean,
    val totalLimit: Double,
    val totalSpent: Double,
    val remaining: Double,
    val percentUsed: Double,
    val items: List<BudgetStatusItem>,
    val alerts: List<BudgetAlertNotice>
)

data class ExpiringRewardItem(
    val card: CreditCard,
    val expiringUnits: Long,
    val rewardCurrency: RewardCurrency,
    val expirationDate: String,
    val daysRemaining: Long?,
    val estimatedValueUsd: Double
)

enum class HomeInsightSeverity {
    INFO,
    POSITIVE,
    WARNING,
    ALERT
}

data class HomeAiInsight(
    val id: String,
    val title: String,
    val detail: String,
    val severity: HomeInsightSeverity,
    val targetDestination: com.example.model.CardWiseDestination
)

object HomeDashboardEngine {

    private fun newIsoFormat() = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private fun newYmFormat() = SimpleDateFormat("yyyy-MM", Locale.US)
    private fun newShortDayFormat() = SimpleDateFormat("EEE", Locale.US)
    private fun newMonthDayFormat() = SimpleDateFormat("MMM d", Locale.US)
    private fun newShortMonthFormat() = SimpleDateFormat("MMM", Locale.US)

    fun daysBetween(fromIso: String, toIso: String): Long? {
        if (fromIso.isBlank() || toIso.isBlank()) return null
        return try {
            val fmt = newIsoFormat()
            val d1 = fmt.parse(fromIso) ?: return null
            val d2 = fmt.parse(toIso) ?: return null
            TimeUnit.MILLISECONDS.toDays(d2.time - d1.time)
        } catch (_: Exception) {
            null
        }
    }

    private fun parseIso(iso: String): Date? = runCatching { newIsoFormat().parse(iso) }.getOrNull()

    private fun addDays(base: Date, days: Int): Date =
        Calendar.getInstance().apply {
            time = base
            add(Calendar.DAY_OF_YEAR, days)
        }.time

    private fun convertTxAmount(
        tx: CardTransaction,
        displayCurrency: String,
        fxRatesFromUsd: Map<String, Double>,
        usdToInrRate: Double
    ): Double {
        val srcCurrency = CountryCurrencyCatalog.normalizeCurrencyCode(
            tx.settlementCurrency.ifBlank { tx.currency }
        )
        val raw = if (tx.settlementAmount > 0.0 && tx.settlementCurrency.isNotBlank()) tx.settlementAmount else tx.amount
        return CardWiseEngine.convertAmount(raw, srcCurrency, displayCurrency, usdToInrRate, fxRatesFromUsd)
    }

    fun computeSpendingTrend(
        transactions: List<CardTransaction>,
        period: SpendingPeriodFilter,
        todayIso: String = CardWiseEngine.todayIso(),
        displayCurrency: String = "USD",
        fxRatesFromUsd: Map<String, Double> = emptyMap(),
        usdToInrRate: Double = 84.50
    ): HomeSpendingTrendSummary {
        val fmt = newIsoFormat()
        val anchorDate = parseIso(todayIso) ?: Date()
        val activeTxs = transactions.filter { !it.deletedAudit && !it.excludeFromAnalytics }

        val purchases = activeTxs.filter { CardTransactionTypes.isPurchaseSpending(it.transactionType) }
        val reductions = activeTxs.filter { CardTransactionTypes.isSpendReduction(it.transactionType) }

        val (currentStartIso, currentEndIso, prevStartIso, prevEndIso, rangeLabel) = when (period) {
            SpendingPeriodFilter.WEEK -> {
                val curStart = addDays(anchorDate, -6)
                val prevEnd = addDays(curStart, -1)
                val prevStart = addDays(prevEnd, -6)
                WindowBounds(fmt.format(curStart), fmt.format(anchorDate), fmt.format(prevStart), fmt.format(prevEnd), "Last 7 days")
            }
            SpendingPeriodFilter.MONTH -> {
                val curStart = addDays(anchorDate, -29)
                val prevEnd = addDays(curStart, -1)
                val prevStart = addDays(prevEnd, -29)
                WindowBounds(fmt.format(curStart), fmt.format(anchorDate), fmt.format(prevStart), fmt.format(prevEnd), "Last 30 days")
            }
            SpendingPeriodFilter.THREE_MONTHS -> {
                val curStart = addDays(anchorDate, -89)
                val prevEnd = addDays(curStart, -1)
                val prevStart = addDays(prevEnd, -89)
                WindowBounds(fmt.format(curStart), fmt.format(anchorDate), fmt.format(prevStart), fmt.format(prevEnd), "Last 90 days")
            }
            SpendingPeriodFilter.YEAR -> {
                val curStartCal = Calendar.getInstance().apply {
                    time = anchorDate
                    add(Calendar.MONTH, -11)
                    set(Calendar.DAY_OF_MONTH, 1)
                }
                val prevEndCal = Calendar.getInstance().apply {
                    time = curStartCal.time
                    add(Calendar.DAY_OF_YEAR, -1)
                }
                val prevStartCal = Calendar.getInstance().apply {
                    time = curStartCal.time
                    add(Calendar.YEAR, -1)
                }
                WindowBounds(
                    fmt.format(curStartCal.time),
                    fmt.format(anchorDate),
                    fmt.format(prevStartCal.time),
                    fmt.format(prevEndCal.time),
                    "Last 12 months"
                )
            }
        }

        val currentPurchases = purchases.filter { it.transactionDate in currentStartIso..currentEndIso }
        val currentRefunds = reductions.filter { it.transactionDate in currentStartIso..currentEndIso }
        val prevPurchases = purchases.filter { it.transactionDate in prevStartIso..prevEndIso }
        val prevRefunds = reductions.filter { it.transactionDate in prevStartIso..prevEndIso }

        val grossSpend = currentPurchases.sumOf { convertTxAmount(it, displayCurrency, fxRatesFromUsd, usdToInrRate) }
        val refundsTotal = currentRefunds.sumOf { convertTxAmount(it, displayCurrency, fxRatesFromUsd, usdToInrRate) }
        val netSpend = (grossSpend - refundsTotal).coerceAtLeast(0.0)

        val prevGross = prevPurchases.sumOf { convertTxAmount(it, displayCurrency, fxRatesFromUsd, usdToInrRate) }
        val prevRef = prevRefunds.sumOf { convertTxAmount(it, displayCurrency, fxRatesFromUsd, usdToInrRate) }
        val prevNet = (prevGross - prevRef).coerceAtLeast(0.0)

        val txCount = currentPurchases.size
        val avgAmount = if (txCount > 0) grossSpend / txCount else 0.0
        val percentDelta = if (prevNet > 0.0) ((netSpend - prevNet) / prevNet) * 100.0 else null

        val buckets = buildChartBuckets(
            period = period,
            anchorDate = anchorDate,
            purchases = currentPurchases,
            refunds = currentRefunds,
            displayCurrency = displayCurrency,
            fxRatesFromUsd = fxRatesFromUsd,
            usdToInrRate = usdToInrRate
        )

        return HomeSpendingTrendSummary(
            period = period,
            grossSpend = grossSpend,
            refundsTotal = refundsTotal,
            netSpend = netSpend,
            transactionCount = txCount,
            averageTransactionAmount = avgAmount,
            previousPeriodSpend = prevNet,
            percentDelta = percentDelta,
            periodRangeLabel = rangeLabel,
            buckets = buckets
        )
    }

    fun computeOverviewSpendingSummary(
        transactions: List<CardTransaction>,
        period: OverviewSpendingPeriod,
        todayIso: String = CardWiseEngine.todayIso(),
        displayCurrency: String = "USD",
        fxRatesFromUsd: Map<String, Double> = emptyMap(),
        usdToInrRate: Double = 84.50
    ): HomeOverviewSpendingSummary {
        val fmt = newIsoFormat()
        val monthDayFmt = newMonthDayFormat()
        val anchorDate = parseIso(todayIso) ?: Date()
        val activeTxs = transactions.filter { !it.deletedAudit && !it.excludeFromAnalytics }
        val purchases = activeTxs.filter { CardTransactionTypes.isPurchaseSpending(it.transactionType) }
        val reductions = activeTxs.filter { CardTransactionTypes.isSpendReduction(it.transactionType) }

        val bounds = when (period) {
            OverviewSpendingPeriod.THIS_MONTH -> {
                val anchorCal = Calendar.getInstance().apply { time = anchorDate }
                val dayOfMonth = anchorCal.get(Calendar.DAY_OF_MONTH)
                val curStartCal = (anchorCal.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1) }

                val prevMonthCal = (anchorCal.clone() as Calendar).apply {
                    set(Calendar.DAY_OF_MONTH, 1)
                    add(Calendar.MONTH, -1)
                }
                val prevStart = prevMonthCal.time
                val prevMaxDay = prevMonthCal.getActualMaximum(Calendar.DAY_OF_MONTH)
                prevMonthCal.set(Calendar.DAY_OF_MONTH, dayOfMonth.coerceAtMost(prevMaxDay))
                val prevEnd = prevMonthCal.time

                WindowBounds(
                    curStart = fmt.format(curStartCal.time),
                    curEnd = fmt.format(anchorDate),
                    prevStart = fmt.format(prevStart),
                    prevEnd = fmt.format(prevEnd),
                    label = "${monthDayFmt.format(curStartCal.time)} – ${monthDayFmt.format(anchorDate)}"
                )
            }
            OverviewSpendingPeriod.LAST_30_DAYS -> {
                val curStart = addDays(anchorDate, -29)
                val prevEnd = addDays(curStart, -1)
                val prevStart = addDays(prevEnd, -29)
                WindowBounds(
                    curStart = fmt.format(curStart),
                    curEnd = fmt.format(anchorDate),
                    prevStart = fmt.format(prevStart),
                    prevEnd = fmt.format(prevEnd),
                    label = "${monthDayFmt.format(curStart)} – ${monthDayFmt.format(anchorDate)}"
                )
            }
            OverviewSpendingPeriod.THIS_YEAR -> {
                val anchorCal = Calendar.getInstance().apply { time = anchorDate }
                val year = anchorCal.get(Calendar.YEAR)
                val month = anchorCal.get(Calendar.MONTH)
                val day = anchorCal.get(Calendar.DAY_OF_MONTH)

                val curStartCal = Calendar.getInstance().apply { set(year, Calendar.JANUARY, 1, 0, 0, 0) }
                val prevStartCal = Calendar.getInstance().apply { set(year - 1, Calendar.JANUARY, 1, 0, 0, 0) }
                val prevEndCal = Calendar.getInstance().apply {
                    set(year - 1, month, 1, 0, 0, 0)
                    set(Calendar.DAY_OF_MONTH, day.coerceAtMost(getActualMaximum(Calendar.DAY_OF_MONTH)))
                }
                WindowBounds(
                    curStart = fmt.format(curStartCal.time),
                    curEnd = fmt.format(anchorDate),
                    prevStart = fmt.format(prevStartCal.time),
                    prevEnd = fmt.format(prevEndCal.time),
                    label = "Jan 1 – ${monthDayFmt.format(anchorDate)}, $year"
                )
            }
        }

        val curP = purchases.filter { it.transactionDate in bounds.curStart..bounds.curEnd }
        val curR = reductions.filter { it.transactionDate in bounds.curStart..bounds.curEnd }
        val prevP = purchases.filter { it.transactionDate in bounds.prevStart..bounds.prevEnd }
        val prevR = reductions.filter { it.transactionDate in bounds.prevStart..bounds.prevEnd }

        val grossSpend = curP.sumOf { convertTxAmount(it, displayCurrency, fxRatesFromUsd, usdToInrRate) }
        val refundsTotal = curR.sumOf { convertTxAmount(it, displayCurrency, fxRatesFromUsd, usdToInrRate) }
        val netSpend = (grossSpend - refundsTotal).coerceAtLeast(0.0)

        val prevGross = prevP.sumOf { convertTxAmount(it, displayCurrency, fxRatesFromUsd, usdToInrRate) }
        val prevRefunds = prevR.sumOf { convertTxAmount(it, displayCurrency, fxRatesFromUsd, usdToInrRate) }
        val prevNet = (prevGross - prevRefunds).coerceAtLeast(0.0)

        val meaningfulFloor = CardWiseEngine.convertAmount(10.0, "USD", displayCurrency, usdToInrRate, fxRatesFromUsd)
        val delta = if (prevNet >= meaningfulFloor) ((netSpend - prevNet) / prevNet) * 100.0 else null

        return HomeOverviewSpendingSummary(
            period = period,
            netSpend = netSpend,
            grossSpend = grossSpend,
            refundsTotal = refundsTotal,
            previousPeriodSpend = prevNet,
            percentDelta = delta,
            transactionCount = curP.size,
            rangeLabel = bounds.label
        )
    }

    private data class WindowBounds(
        val curStart: String,
        val curEnd: String,
        val prevStart: String,
        val prevEnd: String,
        val label: String
    )

    private fun buildChartBuckets(
        period: SpendingPeriodFilter,
        anchorDate: Date,
        purchases: List<CardTransaction>,
        refunds: List<CardTransaction>,
        displayCurrency: String = "USD",
        fxRatesFromUsd: Map<String, Double> = emptyMap(),
        usdToInrRate: Double = 84.50
    ): List<SpendingChartPoint> {
        val fmt = newIsoFormat()
        val shortDayFmt = newShortDayFormat()
        val monthDayFmt = newMonthDayFormat()
        val ymFmt = newYmFormat()
        val shortMonthFmt = newShortMonthFormat()

        return when (period) {
            SpendingPeriodFilter.WEEK -> {
                (6 downTo 0).map { daysAgo ->
                    val d = addDays(anchorDate, -daysAgo)
                    val iso = fmt.format(d)
                    val dayP = purchases.filter { it.transactionDate == iso }
                    val dayR = refunds.filter { it.transactionDate == iso }
                    val net = (
                        dayP.sumOf { convertTxAmount(it, displayCurrency, fxRatesFromUsd, usdToInrRate) } -
                            dayR.sumOf { convertTxAmount(it, displayCurrency, fxRatesFromUsd, usdToInrRate) }
                        ).coerceAtLeast(0.0)
                    SpendingChartPoint(
                        label = shortDayFmt.format(d),
                        amount = net,
                        transactionCount = dayP.size
                    )
                }
            }
            SpendingPeriodFilter.MONTH -> {
                (5 downTo 0).map { sliceIdx ->
                    val endOffset = -(sliceIdx * 5)
                    val startOffset = endOffset - 4
                    val startIso = fmt.format(addDays(anchorDate, startOffset))
                    val endIso = fmt.format(addDays(anchorDate, endOffset))
                    val sliceP = purchases.filter { it.transactionDate in startIso..endIso }
                    val sliceR = refunds.filter { it.transactionDate in startIso..endIso }
                    val net = (
                        sliceP.sumOf { convertTxAmount(it, displayCurrency, fxRatesFromUsd, usdToInrRate) } -
                            sliceR.sumOf { convertTxAmount(it, displayCurrency, fxRatesFromUsd, usdToInrRate) }
                        ).coerceAtLeast(0.0)
                    SpendingChartPoint(
                        label = monthDayFmt.format(addDays(anchorDate, startOffset)),
                        amount = net,
                        transactionCount = sliceP.size
                    )
                }
            }
            SpendingPeriodFilter.THREE_MONTHS -> {
                (5 downTo 0).map { sliceIdx ->
                    val endOffset = -(sliceIdx * 15)
                    val startOffset = endOffset - 14
                    val startIso = fmt.format(addDays(anchorDate, startOffset))
                    val endIso = fmt.format(addDays(anchorDate, endOffset))
                    val sliceP = purchases.filter { it.transactionDate in startIso..endIso }
                    val sliceR = refunds.filter { it.transactionDate in startIso..endIso }
                    val net = (
                        sliceP.sumOf { convertTxAmount(it, displayCurrency, fxRatesFromUsd, usdToInrRate) } -
                            sliceR.sumOf { convertTxAmount(it, displayCurrency, fxRatesFromUsd, usdToInrRate) }
                        ).coerceAtLeast(0.0)
                    SpendingChartPoint(
                        label = monthDayFmt.format(addDays(anchorDate, startOffset)),
                        amount = net,
                        transactionCount = sliceP.size
                    )
                }
            }
            SpendingPeriodFilter.YEAR -> {
                (11 downTo 0).map { monthsBack ->
                    val cal = Calendar.getInstance().apply {
                        time = anchorDate
                        add(Calendar.MONTH, -monthsBack)
                    }
                    val ym = ymFmt.format(cal.time)
                    val monthP = purchases.filter { it.transactionDate.startsWith(ym) }
                    val monthR = refunds.filter { it.transactionDate.startsWith(ym) }
                    val net = (
                        monthP.sumOf { convertTxAmount(it, displayCurrency, fxRatesFromUsd, usdToInrRate) } -
                            monthR.sumOf { convertTxAmount(it, displayCurrency, fxRatesFromUsd, usdToInrRate) }
                        ).coerceAtLeast(0.0)
                    SpendingChartPoint(
                        label = shortMonthFmt.format(cal.time),
                        amount = net,
                        transactionCount = monthP.size
                    )
                }
            }
        }
    }

    fun computeSeparatedRewards(
        cards: List<CreditCard>,
        displayCurrency: String = "USD",
        fxRatesFromUsd: Map<String, Double> = emptyMap(),
        usdToInrRate: Double = 84.50
    ): HomeRewardsBreakdown {
        val items = cards.map { card ->
            val spec = RewardCalculationEngine.resolveProductSpec(card)
            val currency = RewardCalculationEngine.resolveRewardCurrency(card, spec)
            val valuationCents = RewardCalculationEngine.effectiveValuationCents(card, spec)
            val nativeVal = RewardCalculationEngine.estimatedRewardsValueUsd(card, spec)
            val convertedVal = CardWiseEngine.convertAmount(
                nativeVal,
                card.currency,
                displayCurrency,
                usdToInrRate,
                fxRatesFromUsd
            )
            val convertedCb = CardWiseEngine.convertAmount(
                card.cashbackEarned,
                card.currency,
                displayCurrency,
                usdToInrRate,
                fxRatesFromUsd
            )
            val label = RewardCalculationEngine.effectiveValuationLabel(card, spec)
            CardRewardSummaryItem(
                card = card,
                rewardCurrency = currency,
                formattedBalance = RewardCalculationEngine.formatRewardBalance(card, spec),
                rawUnits = card.pointsBalance,
                cashbackAmount = convertedCb,
                estimatedValueUsd = convertedVal,
                valuationCentsPerUnit = valuationCents,
                valuationLabel = label
            )
        }

        val pointsCards = items.filter { it.rewardCurrency == RewardCurrency.POINTS }
            .sortedByDescending { it.estimatedValueUsd }
        val milesCards = items.filter { it.rewardCurrency == RewardCurrency.MILES }
            .sortedByDescending { it.estimatedValueUsd }
        val cashbackCards = items.filter { it.rewardCurrency == RewardCurrency.CASHBACK }
            .sortedByDescending { it.estimatedValueUsd }

        val pointsTotal = pointsCards.sumOf { it.rawUnits }
        val pointsValueUsd = pointsCards.sumOf { it.estimatedValueUsd }
        val milesTotal = milesCards.sumOf { it.rawUnits }
        val milesValueUsd = milesCards.sumOf { it.estimatedValueUsd }
        val cashbackValueUsd = cashbackCards.sumOf { it.estimatedValueUsd } +
            pointsCards.sumOf { it.cashbackAmount } +
            milesCards.sumOf { it.cashbackAmount }

        val totalEstimated = pointsValueUsd + milesValueUsd + cashbackCards.sumOf { it.estimatedValueUsd } +
            pointsCards.sumOf { it.cashbackAmount } + milesCards.sumOf { it.cashbackAmount }

        val activeCount = items.count { it.rawUnits > 0L || it.cashbackAmount > 0.0 }

        return HomeRewardsBreakdown(
            pointsTotal = pointsTotal,
            pointsEstimatedValueUsd = pointsValueUsd,
            pointsCards = pointsCards,
            milesTotal = milesTotal,
            milesEstimatedValueUsd = milesValueUsd,
            milesCards = milesCards,
            cashbackTotalUsd = cashbackValueUsd,
            cashbackCards = cashbackCards,
            totalEstimatedValueUsd = totalEstimated,
            activeRewardCardsCount = activeCount,
            allItems = items.sortedByDescending { it.estimatedValueUsd }
        )
    }

    fun computeFinancialHealth(
        cards: List<CreditCard>,
        todayIso: String = CardWiseEngine.todayIso(),
        displayCurrency: String = "USD",
        fxRatesFromUsd: Map<String, Double> = emptyMap(),
        usdToInrRate: Double = 84.50
    ): HomeFinancialHealthSummary {
        val totalLimit = cards.sumOf {
            CardWiseEngine.convertAmount(it.creditLimit.coerceAtLeast(0.0), it.currency, displayCurrency, usdToInrRate, fxRatesFromUsd)
        }
        val totalBalance = cards.sumOf {
            CardWiseEngine.convertAmount(it.currentBalance.coerceAtLeast(0.0), it.currency, displayCurrency, usdToInrRate, fxRatesFromUsd)
        }
        val totalAvailable = (totalLimit - totalBalance).coerceAtLeast(0.0)
        val utilPct = if (totalLimit > 0.0) (totalBalance / totalLimit) * 100.0 else 0.0
        val activeCount = cards.count { it.activeTracking }
        val totalFees = cards.sumOf {
            CardWiseEngine.convertAmount(it.annualFee.coerceAtLeast(0.0), it.currency, displayCurrency, usdToInrRate, fxRatesFromUsd)
        }
        val feeCardsCount = cards.count { it.annualFee > 0.0 }
        val upcoming = cards
            .filter { it.paymentStatus != "PAID" }
            .sortedWith(compareBy<CreditCard> { it.paymentStatus != "OVERDUE" }.thenBy { it.paymentDueDate.ifBlank { "9999-99-99" } })
        val dueCycle = upcoming.sumOf {
            CardWiseEngine.convertAmount(it.statementBalance.coerceAtLeast(0.0), it.currency, displayCurrency, usdToInrRate, fxRatesFromUsd)
        }
        val overdueCount = cards.count { it.paymentStatus == "OVERDUE" }

        val renewals = cards
            .filter { it.annualFee > 0.0 && it.renewalDate.isNotBlank() }
            .map { card ->
                RenewalReminderItem(
                    card = card,
                    annualFee = card.annualFee,
                    renewalDate = card.renewalDate,
                    daysUntilRenewal = daysBetween(todayIso, card.renewalDate)
                )
            }
            .sortedBy { it.daysUntilRenewal ?: Long.MAX_VALUE }

        return HomeFinancialHealthSummary(
            totalLimit = totalLimit,
            totalBalance = totalBalance,
            totalAvailable = totalAvailable,
            overallUtilizationPercent = utilPct,
            activeCardsCount = activeCount,
            totalCardsCount = cards.size,
            totalAnnualFees = totalFees,
            feeCardsCount = feeCardsCount,
            dueThisCycle = dueCycle,
            overdueCount = overdueCount,
            upcomingPayments = upcoming,
            renewalReminders = renewals
        )
    }

    fun computeMonthlyBudgetRollup(
        budgets: List<ExpenseBudget>,
        transactions: List<CardTransaction>,
        displayCurrency: String = "USD",
        fxRatesFromUsd: Map<String, Double> = emptyMap(),
        usdToInrRate: Double = 84.50
    ): HomeMonthlyBudgetSummary {
        val monthly = budgets.filter { it.active && it.period.equals("MONTHLY", ignoreCase = true) }
        if (monthly.isEmpty()) {
            return HomeMonthlyBudgetSummary(
                hasBudgets = false,
                totalLimit = 0.0,
                totalSpent = 0.0,
                remaining = 0.0,
                percentUsed = 0.0,
                items = emptyList(),
                alerts = emptyList()
            )
        }
        val normalizedBudgets = monthly.map { b ->
            val convLimit = CardWiseEngine.convertAmount(b.limitAmount, b.currency, displayCurrency, usdToInrRate, fxRatesFromUsd)
            b.copy(limitAmount = convLimit, currency = displayCurrency)
        }
        val normalizedTxs = transactions.map { tx ->
            val conv = convertTxAmount(tx, displayCurrency, fxRatesFromUsd, usdToInrRate)
            tx.copy(amount = conv, currency = displayCurrency)
        }
        val (items, alerts) = ExpenseIntelligenceEngine.evaluateBudgets(normalizedBudgets, normalizedTxs)
        val allBudgetItem = items.firstOrNull { it.budget.category == "ALL" }
        val categoryItems = items.filter { it.budget.category != "ALL" }

        val totalLimit: Double
        val totalSpent: Double
        if (allBudgetItem != null) {
            totalLimit = allBudgetItem.effectiveLimit
            totalSpent = allBudgetItem.spent
        } else {
            totalLimit = categoryItems.sumOf { it.effectiveLimit }
            totalSpent = categoryItems.sumOf { it.spent }
        }
        val remaining = (totalLimit - totalSpent).coerceAtLeast(0.0)
        val pct = if (totalLimit > 0.0) (totalSpent / totalLimit) * 100.0 else 0.0

        return HomeMonthlyBudgetSummary(
            hasBudgets = true,
            totalLimit = totalLimit,
            totalSpent = totalSpent,
            remaining = remaining,
            percentUsed = pct,
            items = if (categoryItems.isNotEmpty()) categoryItems else items,
            alerts = alerts
        )
    }

    fun computeExpiringRewards(
        cards: List<CreditCard>,
        todayIso: String = CardWiseEngine.todayIso(),
        displayCurrency: String = "USD",
        fxRatesFromUsd: Map<String, Double> = emptyMap(),
        usdToInrRate: Double = 84.50
    ): List<ExpiringRewardItem> {
        return cards
            .filter { it.pointsExpiringSoon > 0L }
            .map { card ->
                val spec = RewardCalculationEngine.resolveProductSpec(card)
                val currency = RewardCalculationEngine.resolveRewardCurrency(card, spec)
                val cents = RewardCalculationEngine.effectiveValuationCents(card, spec)
                val nativeEst = (card.pointsExpiringSoon * cents) / 100.0
                val convEst = CardWiseEngine.convertAmount(nativeEst, card.currency, displayCurrency, usdToInrRate, fxRatesFromUsd)
                ExpiringRewardItem(
                    card = card,
                    expiringUnits = card.pointsExpiringSoon,
                    rewardCurrency = currency,
                    expirationDate = card.pointsExpirationDate,
                    daysRemaining = daysBetween(todayIso, card.pointsExpirationDate),
                    estimatedValueUsd = convEst
                )
            }
            .sortedBy { it.daysRemaining ?: Long.MAX_VALUE }
    }

    fun computeAiSpendingInsights(
        transactions: List<CardTransaction>,
        cards: List<CreditCard>,
        budgets: List<ExpenseBudget>,
        subscriptions: List<SubscriptionItem>,
        period: SpendingPeriodFilter = SpendingPeriodFilter.MONTH,
        todayIso: String = CardWiseEngine.todayIso(),
        displayCurrency: String = "USD",
        fxRatesFromUsd: Map<String, Double> = emptyMap(),
        usdToInrRate: Double = 84.50
    ): List<HomeAiInsight> {
        val insights = mutableListOf<HomeAiInsight>()
        val activeTxs = transactions.filter { !it.deletedAudit && !it.excludeFromAnalytics }
        val purchases = activeTxs.filter { CardTransactionTypes.isPurchaseSpending(it.transactionType) }

        // 1. Period-over-period category shift
        val fmt = newIsoFormat()
        val anchorDate = parseIso(todayIso) ?: Date()
        val windowDays = when (period) {
            SpendingPeriodFilter.WEEK -> 7
            SpendingPeriodFilter.MONTH -> 30
            SpendingPeriodFilter.THREE_MONTHS -> 90
            SpendingPeriodFilter.YEAR -> 365
        }
        val curStart = fmt.format(addDays(anchorDate, -(windowDays - 1)))
        val curEnd = fmt.format(anchorDate)
        val prevEndDate = addDays(anchorDate, -windowDays)
        val prevEnd = fmt.format(prevEndDate)
        val prevStart = fmt.format(addDays(prevEndDate, -(windowDays - 1)))

        val curCatSpend = mutableMapOf<String, Double>()
        val prevCatSpend = mutableMapOf<String, Double>()
        purchases.forEach { tx ->
            val cat = CardCategories.normalize(tx.category)
            val amt = convertTxAmount(tx, displayCurrency, fxRatesFromUsd, usdToInrRate)
            when {
                tx.transactionDate in curStart..curEnd -> curCatSpend[cat] = (curCatSpend[cat] ?: 0.0) + amt
                tx.transactionDate in prevStart..prevEnd -> prevCatSpend[cat] = (prevCatSpend[cat] ?: 0.0) + amt
            }
        }

        val shiftMinFloor = CardWiseEngine.convertAmount(25.0, "USD", displayCurrency, usdToInrRate, fxRatesFromUsd)
        val biggestShift = curCatSpend.entries
            .mapNotNull { (cat, curAmt) ->
                val prevAmt = prevCatSpend[cat] ?: 0.0
                if (prevAmt >= shiftMinFloor && curAmt > 0.0) {
                    val pct = ((curAmt - prevAmt) / prevAmt) * 100.0
                    Triple(cat, curAmt - prevAmt, pct)
                } else null
            }
            .maxByOrNull { abs(it.second) }

        if (biggestShift != null && abs(biggestShift.third) >= 10.0) {
            val (cat, deltaAmt, pct) = biggestShift
            val catName = CardCategories.displayLabel(cat)
            val increased = deltaAmt > 0
            insights.add(
                HomeAiInsight(
                    id = "cat_shift_$cat",
                    title = if (increased) "$catName spending up ${pct.toInt()}%" else "$catName spending down ${abs(pct).toInt()}%",
                    detail = if (increased) {
                        "${CardWiseEngine.formatMoney(deltaAmt, displayCurrency)} more in $catName vs the prior ${period.label.lowercase()} window."
                    } else {
                        "You saved ${CardWiseEngine.formatMoney(abs(deltaAmt), displayCurrency)} in $catName compared to the prior period."
                    },
                    severity = if (increased && pct >= 35.0) HomeInsightSeverity.WARNING else if (!increased) HomeInsightSeverity.POSITIVE else HomeInsightSeverity.INFO,
                    targetDestination = com.example.model.CardWiseDestination.EXPENSE_TRACKER
                )
            )
        } else {
            val convertedTxs = activeTxs.map {
                it.copy(amount = convertTxAmount(it, displayCurrency, fxRatesFromUsd, usdToInrRate), currency = displayCurrency)
            }
            val topCat = ExpenseIntelligenceEngine.computeCategoryBreakdown(convertedTxs).firstOrNull()
            if (topCat != null) {
                insights.add(
                    HomeAiInsight(
                        id = "top_cat_${topCat.category}",
                        title = "${CardCategories.displayLabel(topCat.category)} leads spend (${"%.0f".format(topCat.percent)}%)",
                        detail = "${CardWiseEngine.formatMoney(topCat.amount, displayCurrency)} across ${topCat.transactionCount} transaction(s). Use your highest-multiplier card here.",
                        severity = HomeInsightSeverity.INFO,
                        targetDestination = com.example.model.CardWiseDestination.SMART_WALLET
                    )
                )
            }
        }

        // 2. Anomaly alert (duplicate, spike, unfamiliar merchant, or subscription hike)
        val anomalies = ExpenseIntelligenceEngine.detectExpandedAnomalies(transactions, subscriptions)
        anomalies.firstOrNull()?.let { anomaly ->
            insights.add(
                HomeAiInsight(
                    id = "anomaly_${anomaly.transaction.id}",
                    title = when (anomaly.detectionType) {
                        "DUPLICATE_CHARGE" -> "Possible duplicate: ${anomaly.transaction.merchant}"
                        "SUBSCRIPTION_INCREASE" -> "Subscription price increase"
                        "CATEGORY_SPIKE" -> "Unusual category spike"
                        else -> "Spend alert: ${anomaly.transaction.merchant}"
                    },
                    detail = anomaly.reason,
                    severity = if (anomaly.severity == "HIGH") HomeInsightSeverity.ALERT else HomeInsightSeverity.WARNING,
                    targetDestination = com.example.model.CardWiseDestination.TRANSACTION_ALERTS
                )
            )
        }

        // 3. Budget threshold or utilization optimization tip
        val budgetRollup = computeMonthlyBudgetRollup(budgets, transactions, displayCurrency, fxRatesFromUsd, usdToInrRate)
        val topBudgetAlert = budgetRollup.alerts.firstOrNull()
        val highUtilCard = cards.filter { it.creditLimit > 0.0 && it.utilizationPercent >= 30.0 }
            .maxByOrNull { it.utilizationPercent }

        when {
            topBudgetAlert != null -> {
                insights.add(
                    HomeAiInsight(
                        id = "budget_alert_${topBudgetAlert.category}",
                        title = "Budget watch: ${topBudgetAlert.category}",
                        detail = topBudgetAlert.message,
                        severity = if (topBudgetAlert.thresholdPercent >= 90) HomeInsightSeverity.WARNING else HomeInsightSeverity.INFO,
                        targetDestination = com.example.model.CardWiseDestination.EXPENSE_TRACKER
                    )
                )
            }
            highUtilCard != null -> {
                insights.add(
                    HomeAiInsight(
                        id = "util_${highUtilCard.id}",
                        title = "${highUtilCard.cardName} utilization at ${"%.0f".format(highUtilCard.utilizationPercent)}%",
                        detail = "Paying down before statement closing keeps utilization under 30% for healthier credit scores.",
                        severity = HomeInsightSeverity.WARNING,
                        targetDestination = com.example.model.CardWiseDestination.CREDIT_HEALTH
                    )
                )
            }
            cards.isNotEmpty() -> {
                val totalPointsVal = computeSeparatedRewards(cards, displayCurrency, fxRatesFromUsd, usdToInrRate).totalEstimatedValueUsd
                if (totalPointsVal > 0.0) {
                    insights.add(
                        HomeAiInsight(
                            id = "rewards_opt",
                            title = "${CardWiseEngine.formatMoney(totalPointsVal, displayCurrency)} in wallet rewards",
                            detail = "Check Smart Wallet before large purchases to route each category to its top-earning card.",
                            severity = HomeInsightSeverity.POSITIVE,
                            targetDestination = com.example.model.CardWiseDestination.SMART_WALLET
                        )
                    )
                }
            }
        }

        return insights.take(3)
    }
}
