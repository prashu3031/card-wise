package com.example

import com.example.domain.HomeDashboardEngine
import com.example.domain.HomeInsightSeverity
import com.example.domain.RewardCurrency
import com.example.domain.SpendingPeriodFilter
import com.example.model.CardTransaction
import com.example.model.CreditCard
import com.example.model.ExpenseBudget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeDashboardEngineTest {

    private val today = "2026-12-19"

    private fun tx(
        id: String,
        date: String,
        amount: Double,
        category: String = "RESTAURANTS_DINING",
        type: String = "PURCHASE",
        merchant: String = "Whole Foods"
    ) = CardTransaction(
        id = id,
        cardId = "c1",
        cardName = "Sapphire Preferred",
        merchant = merchant,
        amount = amount,
        category = category,
        transactionDate = date,
        transactionType = type
    )

    @Test
    fun spendingTrend_computesWeekMonthThreeMonthsYear_andPercentDelta() {
        val transactions = listOf(
            // Current week (2026-12-13..2026-12-19): 150 + 50 - 20 refund = 180 net, avg = 100
            tx("1", "2026-12-18", 150.0, merchant = "Chipotle"),
            tx("2", "2026-12-14", 50.0, merchant = "Starbucks"),
            tx("3", "2026-12-15", 20.0, type = "REFUND", merchant = "Starbucks"),
            // Prior week (2026-12-06..2026-12-12): 90 -> delta = (180 - 90)/90 = +100%
            tx("4", "2026-12-08", 90.0, merchant = "Trader Joe's"),
            // 2 months ago -> included in 3 Months & Year
            tx("5", "2026-10-10", 300.0, category = "TRAVEL", merchant = "Delta Air Lines"),
            // Payment should never count toward spend
            tx("6", "2026-12-19", 500.0, type = "CREDIT_CARD_PAYMENT", merchant = "Credit Card Payment")
        )

        val week = HomeDashboardEngine.computeSpendingTrend(transactions, SpendingPeriodFilter.WEEK, today)
        assertEquals(200.0, week.grossSpend, 0.01)
        assertEquals(20.0, week.refundsTotal, 0.01)
        assertEquals(180.0, week.netSpend, 0.01)
        assertEquals(2, week.transactionCount)
        assertEquals(100.0, week.averageTransactionAmount, 0.01)
        assertEquals(90.0, week.previousPeriodSpend, 0.01)
        assertNotNull(week.percentDelta)
        assertEquals(100.0, week.percentDelta!!, 0.01)
        assertEquals(7, week.buckets.size)

        val month = HomeDashboardEngine.computeSpendingTrend(transactions, SpendingPeriodFilter.MONTH, today)
        assertEquals(270.0, month.netSpend, 0.01)
        assertEquals(3, month.transactionCount)
        assertNull(month.percentDelta)
        assertEquals(6, month.buckets.size)

        val threeMonths = HomeDashboardEngine.computeSpendingTrend(transactions, SpendingPeriodFilter.THREE_MONTHS, today)
        assertEquals(570.0, threeMonths.netSpend, 0.01)
        assertEquals(4, threeMonths.transactionCount)

        val year = HomeDashboardEngine.computeSpendingTrend(transactions, SpendingPeriodFilter.YEAR, today)
        assertEquals(570.0, year.netSpend, 0.01)
        assertEquals(12, year.buckets.size)
    }

    @Test
    fun separatedRewards_keepsPointsMilesCashbackDistinct() {
        val chaseSapphire = CreditCard(
            id = "c1",
            bankName = "Chase",
            cardName = "Sapphire Preferred",
            pointsBalance = 60_000L,
            pointValueCents = 2.0,
            rewardCurrencyType = RewardCurrency.POINTS.name
        )
        val ventureX = CreditCard(
            id = "c2",
            bankName = "Capital One",
            cardName = "Venture X",
            pointsBalance = 100_000L,
            pointValueCents = 1.85,
            rewardCurrencyType = RewardCurrency.MILES.name
        )
        val freedomFlex = CreditCard(
            id = "c3",
            bankName = "Chase",
            cardName = "Freedom Flex",
            cashbackEarned = 145.50,
            rewardCurrencyType = RewardCurrency.CASHBACK.name
        )

        val breakdown = HomeDashboardEngine.computeSeparatedRewards(listOf(chaseSapphire, ventureX, freedomFlex))
        assertEquals(60_000L, breakdown.pointsTotal)
        assertEquals(1200.0, breakdown.pointsEstimatedValueUsd, 0.01)
        assertEquals(100_000L, breakdown.milesTotal)
        assertEquals(1850.0, breakdown.milesEstimatedValueUsd, 0.01)
        assertEquals(145.50, breakdown.cashbackTotalUsd, 0.01)
        assertEquals(3195.50, breakdown.totalEstimatedValueUsd, 0.01)
        assertEquals(3, breakdown.activeRewardCardsCount)
    }

    @Test
    fun financialHealth_andRenewalReminders_sortSoonestFirst() {
        val cards = listOf(
            CreditCard(
                id = "c1",
                bankName = "Chase",
                cardName = "Sapphire Preferred",
                creditLimit = 10_000.0,
                currentBalance = 1_500.0,
                statementBalance = 800.0,
                annualFee = 95.0,
                renewalDate = "2027-03-10",
                paymentStatus = "PENDING",
                paymentDueDate = "2026-12-28",
                activeTracking = true
            ),
            CreditCard(
                id = "c2",
                bankName = "Capital One",
                cardName = "Venture X",
                creditLimit = 20_000.0,
                currentBalance = 500.0,
                statementBalance = 500.0,
                annualFee = 395.0,
                renewalDate = "2027-01-15",
                paymentStatus = "OVERDUE",
                paymentDueDate = "2026-12-15",
                activeTracking = true
            )
        )

        val health = HomeDashboardEngine.computeFinancialHealth(cards, today)
        assertEquals(30_000.0, health.totalLimit, 0.01)
        assertEquals(2_000.0, health.totalBalance, 0.01)
        assertEquals(28_000.0, health.totalAvailable, 0.01)
        assertEquals(6.666, health.overallUtilizationPercent, 0.05)
        assertEquals(490.0, health.totalAnnualFees, 0.01)
        assertEquals(1, health.overdueCount)
        assertEquals("c2", health.upcomingPayments.first().id)
        assertEquals("c2", health.renewalReminders.first().card.id)
        assertEquals(27L, health.renewalReminders.first().daysUntilRenewal)
    }

    @Test
    fun monthlyBudgetRollup_andAiInsights_reflectRealPortfolioSignals() {
        val budgets = listOf(
            ExpenseBudget(id = "b1", category = "RESTAURANTS_DINING", period = "MONTHLY", limitAmount = 400.0, active = true),
            ExpenseBudget(id = "b2", category = "GROCERIES", period = "MONTHLY", limitAmount = 600.0, active = true)
        )
        val txs = listOf(
            tx("1", "2026-12-18", 240.0, category = "RESTAURANTS_DINING", merchant = "Dining A"),
            tx("2", "2026-12-17", 240.0, category = "RESTAURANTS_DINING", merchant = "Dining A"),
            tx("3", "2026-11-15", 100.0, category = "RESTAURANTS_DINING", merchant = "Dining B")
        )

        val budgetSummary = HomeDashboardEngine.computeMonthlyBudgetRollup(budgets, txs)
        assertTrue(budgetSummary.hasBudgets)
        assertEquals(1000.0, budgetSummary.totalLimit, 0.01)
        assertEquals(480.0, budgetSummary.totalSpent, 0.01)
        assertEquals(520.0, budgetSummary.remaining, 0.01)

        val insights = HomeDashboardEngine.computeAiSpendingInsights(
            transactions = txs,
            cards = emptyList(),
            budgets = budgets,
            subscriptions = emptyList(),
            period = SpendingPeriodFilter.MONTH,
            todayIso = today
        )
        assertTrue(insights.isNotEmpty())
        assertTrue(insights.any { it.severity == HomeInsightSeverity.ALERT || it.severity == HomeInsightSeverity.WARNING })
    }
}
