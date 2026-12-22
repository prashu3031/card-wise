package com.example

import com.example.data.ExpenseReportExporter
import com.example.data.StatementFileParser
import com.example.domain.ExpenseIntelligenceEngine
import com.example.model.CardCategories
import com.example.model.CardTransaction
import com.example.model.CardTransactionTypes
import com.example.model.CreditCard
import com.example.model.ExpenseBudget
import com.example.model.ExpenseExportFormat
import com.example.model.ExpenseReportType
import com.example.model.MerchantRule
import com.example.model.SubscriptionItem
import com.example.model.TransactionSplitPart
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.ZipOutputStream

class ExpenseIntelligenceEngineTest {

    @Test
    fun kpiSummary_strictlyExcludesPaymentsFeesAndCashAdvancesFromNetSpend() {
        val transactions = listOf(
            CardTransaction(
                id = "t1",
                cardId = "c1",
                merchant = "H-E-B",
                amount = 200.0,
                category = "GROCERIES",
                transactionDate = "2026-12-05",
                transactionType = "PURCHASE"
            ),
            CardTransaction(
                id = "t2",
                cardId = "c1",
                merchant = "Costco Wholesale",
                amount = 50.0,
                category = "GROCERIES",
                transactionDate = "2026-12-08",
                transactionType = "REFUND"
            ),
            CardTransaction(
                id = "t3",
                cardId = "c1",
                merchant = "Credit Card Payment",
                amount = 1000.0,
                category = "OTHER",
                transactionDate = "2026-12-10",
                transactionType = "CREDIT_CARD_PAYMENT"
            ),
            CardTransaction(
                id = "t4",
                cardId = "c1",
                merchant = "Late Fee",
                amount = 29.0,
                category = "OTHER",
                transactionDate = "2026-12-11",
                transactionType = "LATE_PAYMENT_FEE"
            ),
            CardTransaction(
                id = "t5",
                cardId = "c1",
                merchant = "Balance Transfer",
                amount = 500.0,
                category = "OTHER",
                transactionDate = "2026-12-12",
                transactionType = "BALANCE_TRANSFER"
            ),
            CardTransaction(
                id = "t6",
                cardId = "c1",
                merchant = "Excluded Purchase",
                amount = 300.0,
                category = "SHOPPING",
                transactionDate = "2026-12-13",
                transactionType = "PURCHASE",
                excludeFromAnalytics = true
            )
        )

        val kpi = ExpenseIntelligenceEngine.computeKpiSummary(transactions)
        assertEquals(200.0, kpi.grossPurchaseSpend, 0.01)
        assertEquals(50.0, kpi.refundsAndReversals, 0.01)
        assertEquals(150.0, kpi.netPurchaseSpend, 0.01)
        assertEquals(1000.0, kpi.totalPaymentsMade, 0.01)
        assertEquals(29.0, kpi.totalFeesAndInterest, 0.01)
        assertEquals(500.0, kpi.cashAdvancesAndTransfers, 0.01)
        assertEquals(1, kpi.purchaseCount)
    }

    @Test
    fun splitTransactions_distributeCategorySpendWithoutDoubleCounting() {
        val splitJson = ExpenseIntelligenceEngine.encodeSplits(
            listOf(
                TransactionSplitPart("GROCERIES", 70.0),
                TransactionSplitPart("HOME_FURNITURE", 30.0)
            )
        )
        val txs = listOf(
            CardTransaction(
                id = "s1",
                cardId = "c1",
                merchant = "Walmart",
                amount = 100.0,
                category = "SHOPPING",
                transactionDate = "2026-12-10",
                transactionType = "PURCHASE",
                splitJson = splitJson
            )
        )

        val breakdown = ExpenseIntelligenceEngine.computeCategoryBreakdown(txs)
        assertEquals(2, breakdown.size)
        val groc = breakdown.first { it.category == "GROCERIES" }
        val home = breakdown.first { it.category == "HOME_FURNITURE" }
        assertEquals(70.0, groc.amount, 0.01)
        assertEquals(30.0, home.amount, 0.01)
        assertEquals(100.0, breakdown.sumOf { it.amount }, 0.01)
    }

    @Test
    fun duplicatePairDetector_flagsPendingVsPostedWithinThreeDays() {
        val txs = listOf(
            CardTransaction(
                id = "d1",
                cardId = "c1",
                merchant = "Starbucks",
                amount = 8.75,
                category = "RESTAURANTS_DINING",
                transactionDate = "2026-12-10",
                transactionType = "PURCHASE",
                pendingStatus = "PENDING"
            ),
            CardTransaction(
                id = "d2",
                cardId = "c1",
                merchant = "Starbucks",
                amount = 8.75,
                category = "RESTAURANTS_DINING",
                transactionDate = "2026-12-11",
                transactionType = "PURCHASE",
                pendingStatus = "POSTED"
            )
        )

        val pairs = ExpenseIntelligenceEngine.detectDuplicatePairs(txs)
        assertEquals(1, pairs.size)
        assertTrue(pairs.first().reason.contains("Pending vs posted", ignoreCase = true))
    }

    @Test
    fun customMerchantRule_normalizesAndCategorizesAccurately() {
        val rule = MerchantRule(
            id = "r1",
            matchPattern = "ZSK*CE ANDRETTIS",
            normalizedMerchant = "Andretti Indoor Karting",
            defaultCategory = "ENTERTAINMENT",
            defaultSubcategory = "Events",
            businessDefault = false,
            active = true
        )
        val classified = ExpenseIntelligenceEngine.classifyAndNormalize(
            rawDescription = "ZSK*CE ANDRETTIS DLS P THE COLONY TX",
            customRules = listOf(rule)
        )
        assertEquals("Andretti Indoor Karting", classified.normalizedMerchant)
        assertEquals("ENTERTAINMENT", classified.category)
        assertEquals("PURCHASE", classified.transactionType)
    }

    @Test
    fun budgetEvaluation_calculatesRolloverAlertsAndProjections() {
        val budget = ExpenseBudget(
            id = "b1",
            category = "GROCERIES",
            period = "MONTHLY",
            limitAmount = 400.0,
            rolloverEnabled = true,
            active = true
        )
        val txs = listOf(
            CardTransaction(
                id = "p1",
                cardId = "c1",
                merchant = "H-E-B",
                amount = 300.0,
                category = "GROCERIES",
                transactionDate = "2026-11-15",
                transactionType = "PURCHASE"
            ),
            CardTransaction(
                id = "c1tx",
                cardId = "c1",
                merchant = "Whole Foods",
                amount = 450.0,
                category = "GROCERIES",
                transactionDate = "2026-12-15",
                transactionType = "PURCHASE"
            )
        )
        val (items, alerts) = ExpenseIntelligenceEngine.evaluateBudgets(listOf(budget), txs)
        assertEquals(1, items.size)
        val st = items.first()
        assertEquals(100.0, st.rolloverCarryover, 0.01) // 400 - 300 unused from Nov
        assertEquals(500.0, st.effectiveLimit, 0.01)
        assertEquals(450.0, st.spent, 0.01)
        assertEquals(90, st.alertLevel)
        assertTrue(alerts.isNotEmpty())
    }

    @Test
    fun recurringDetector_identifiesPriceIncreaseAndCsvAndXlsxExportsWork() {
        val card = CreditCard(id = "c1", bankName = "Chase", cardName = "Sapphire", lastFourDigits = "4451")
        val txs = listOf(
            CardTransaction(
                id = "r1",
                cardId = "c1",
                cardName = "Sapphire",
                merchant = "Netflix",
                amount = 15.49,
                category = "SUBSCRIPTIONS",
                transactionDate = "2026-11-05",
                transactionType = "PURCHASE"
            ),
            CardTransaction(
                id = "r2",
                cardId = "c1",
                cardName = "Sapphire",
                merchant = "Netflix",
                amount = 17.99,
                category = "SUBSCRIPTIONS",
                transactionDate = "2026-12-05",
                transactionType = "PURCHASE"
            )
        )
        val candidates = ExpenseIntelligenceEngine.detectRecurringCandidates(txs, emptyList<SubscriptionItem>())
        assertEquals(1, candidates.size)
        assertTrue(candidates.first().priceIncreased)

        val csv = """
            Date,Description,Amount,Category
            2026-12-01,WM SUPERCENTER #2463 FRISCO TX,85.40,Shopping
            2026-12-02,ONLINE PAYMENT THANK YOU,-250.00,Other
        """.trimIndent().toByteArray(Charsets.UTF_8)
        val draft = StatementFileParser.parseStructuredTabularStatement("chase.csv", "text/csv", csv, emptyList(), emptyList())
        assertNotNull(draft)
        assertEquals(2, draft!!.transactions.size)
        assertEquals("CREDIT_CARD_PAYMENT", draft.transactions[1].type)

        val xlsxOut = ByteArrayOutputStream()
        ExpenseReportExporter.exportToStream(
            reportType = ExpenseReportType.CATEGORY_WISE,
            format = ExpenseExportFormat.EXCEL,
            outputStream = xlsxOut,
            cards = listOf(card),
            transactions = txs,
            budgets = emptyList(),
            subscriptions = emptyList(),
            merchantRules = emptyList()
        )
        assertTrue(xlsxOut.size() > 200)
        assertEquals(26, CardCategories.ALL.size)
        assertEquals(12, CardTransactionTypes.ALL.size)
    }
}
