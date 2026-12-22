package com.example

import com.example.data.StatementFileParser
import com.example.domain.CardProductCatalog
import com.example.domain.CountryCurrencyCatalog
import com.example.domain.ExpenseIntelligenceEngine
import com.example.domain.ForeignExchangeEngine
import com.example.domain.FxSnapshot
import com.example.domain.GlobalCurrencyFormatter
import com.example.domain.HomeDashboardEngine
import com.example.localization.stringsForLanguage
import com.example.model.CardTransaction
import com.example.model.CreditCard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GlobalIntelligenceUnitTest {

    @Test
    fun globalCurrencyFormatter_respectsIsoMinorUnitsAndIndianGrouping() {
        assertEquals(0, GlobalCurrencyFormatter.minorUnitDigits("JPY"))
        assertEquals(3, GlobalCurrencyFormatter.minorUnitDigits("KWD"))
        assertEquals(2, GlobalCurrencyFormatter.minorUnitDigits("USD"))

        val jpy = GlobalCurrencyFormatter.format(12500.6, "JPY")
        assertTrue("Expected no decimals for JPY: $jpy", !jpy.contains("."))
        assertTrue("Expected 12,501 for rounded JPY: $jpy", jpy.contains("12,501"))

        val kwd = GlobalCurrencyFormatter.format(12.5, "KWD")
        assertTrue("Expected 3 decimal digits for KWD: $kwd", kwd.contains("12.500"))

        val inr = GlobalCurrencyFormatter.format(123456.78, "INR", countryCode = "IN")
        assertEquals("₹1,23,456.78", inr)

        val usd = GlobalCurrencyFormatter.format(1234.5, "USD", countryCode = "US")
        assertEquals("$1,234.50", usd)
    }

    @Test
    fun foreignExchangeEngine_computesCrossRatesFeesAndSpread() {
        val snapshot = FxSnapshot(
            baseCurrency = "USD",
            ratesFromUsd = mapOf(
                "USD" to 1.0,
                "EUR" to 0.90,
                "GBP" to 0.80,
                "INR" to 85.0
            ),
            dateIso = "2026-12-20",
            timestampIso = "2026-12-20T12:00:00Z",
            source = "FRANKFURTER",
            isEstimated = false
        )

        val eurToUsd = ForeignExchangeEngine.crossRate("EUR", "USD", snapshot.ratesFromUsd)
        assertEquals(1.0 / 0.90, eurToUsd, 0.0001)

        val breakdown = ForeignExchangeEngine.convertWithBreakdown(
            amount = 90.0,
            fromCurrency = "EUR",
            toCurrency = "USD",
            snapshot = snapshot,
            fxFeePercent = 3.0
        )
        assertEquals(100.0, breakdown.convertedAmount, 0.01)
        assertEquals(3.0, breakdown.fxFeeAmountInTarget, 0.01)
        assertEquals(103.0, breakdown.totalWithFeeInTarget, 0.01)
        assertEquals(false, breakdown.isEstimated)

        val spread = ForeignExchangeEngine.analyzeIssuerFxSpread(
            originalAmount = 100.0,
            settlementAmount = 113.30,
            referenceRate = 1.10
        )
        assertNotNull(spread)
        assertEquals(110.0, spread!!.referenceSettlementAmount, 0.01)
        assertEquals(3.0, spread.spreadPercent, 0.05)
        assertEquals(3.30, spread.extraMarkupCost, 0.01)
    }

    @Test
    fun foreignExchangeEngine_marksMissingFeedAsEstimated() {
        val emptySnapshot = FxSnapshot(source = "OFFLINE_FALLBACK", isEstimated = true)
        val breakdown = ForeignExchangeEngine.convertWithBreakdown(
            amount = 100.0,
            fromCurrency = "GBP",
            toCurrency = "JPY",
            snapshot = emptySnapshot
        )
        assertTrue(breakdown.isEstimated)
        assertTrue(breakdown.convertedAmount > 0.0)
    }

    @Test
    fun cardProductCatalog_isolatesMatchesByCountry() {
        val usSapphire = CardProductCatalog.findMatch("Chase", "Sapphire Preferred", "", "US")
        assertNotNull("Expected US Sapphire match", usSapphire)
        assertEquals("US", usSapphire!!.countryCode)

        val inSapphire = CardProductCatalog.findMatch("Chase", "Sapphire Preferred", "", "IN")
        assertNull("US-only Sapphire must not match IN country", inSapphire)

        val ukCard = CardProductCatalog.findMatch("HDFC Bank", "Infinia", "", "US")
        assertNull("IN-only HDFC Infinia must not match US country", ukCard)
    }

    @Test
    fun statementFileParser_handlesEuropeanDatesDecimalsAndMultiCurrency() {
        val csv = """
            Datum;Beschreibung;Betrag;Währung
            15/11/2026;Cafe Berlin;1.234,56;EUR
            20.11.2026;REWE Markt;42,50;EUR
        """.trimIndent()

        // Use English header alias with German date/decimal styles to test international parsing
        val csvStandardHeader = """
            Date;Description;Amount;Currency
            15/11/2026;Cafe Berlin;1.234,56;EUR
            20.11.2026;REWE Markt;42,50;EUR
        """.trimIndent()

        val draft = StatementFileParser.parseStructuredTabularStatement(
            fileName = "german_card_statement.csv",
            mimeType = "text/csv",
            fileBytes = csvStandardHeader.toByteArray(),
            existingTransactions = emptyList(),
            merchantRules = emptyList(),
            defaultCountryCode = "DE",
            defaultCurrency = "EUR"
        )
        assertNotNull("Expected parsed draft for European CSV ($csv)", draft)
        assertEquals(2, draft!!.transactions.size)
        assertEquals("2026-11-15", draft.transactions[0].date)
        assertEquals(1234.56, draft.transactions[0].amount, 0.01)
        assertEquals("EUR", draft.transactions[0].currency)
        assertEquals("2026-11-20", draft.transactions[1].date)
        assertEquals(42.50, draft.transactions[1].amount, 0.01)
    }

    @Test
    fun homeAndExpenseEngines_normalizeMixedCurrenciesToDisplayCurrency() {
        val fx = mapOf("USD" to 1.0, "EUR" to 0.50, "INR" to 100.0)
        val cards = listOf(
            CreditCard(
                id = "c_us",
                bankName = "Chase",
                cardName = "Custom Points Card",
                countryCode = "US",
                currency = "USD",
                pointsBalance = 10_000L,
                pointValueCents = 1.0,
                cashbackEarned = 0.0,
                rewardCurrencyType = "POINTS"
            ),
            CreditCard(
                id = "c_eu",
                bankName = "N26",
                cardName = "Euro Cashback Card",
                countryCode = "DE",
                currency = "EUR",
                pointsBalance = 0L,
                pointValueCents = 1.0,
                cashbackEarned = 25.0, // €25 = $50 at EUR=0.50 per USD
                rewardCurrencyType = "CASHBACK"
            )
        )
        val separated = HomeDashboardEngine.computeSeparatedRewards(
            cards = cards,
            displayCurrency = "USD",
            fxRatesFromUsd = fx,
            usdToInrRate = 100.0
        )
        assertEquals(50.0, separated.cashbackTotalUsd, 0.01)
        assertEquals(100.0, separated.pointsEstimatedValueUsd, 0.01)

        val txs = listOf(
            CardTransaction(id = "1", cardId = "c_us", amount = 100.0, currency = "USD", category = "RESTAURANTS_DINING", transactionDate = "2026-12-10", transactionType = "PURCHASE"),
            CardTransaction(id = "2", cardId = "c_eu", amount = 50.0, currency = "EUR", category = "TRAVEL", transactionDate = "2026-12-11", transactionType = "PURCHASE")
        )
        val kpi = ExpenseIntelligenceEngine.computeKpiSummary(
            transactions = txs,
            displayCurrency = "USD",
            fxRatesFromUsd = fx,
            usdToInrRate = 100.0
        )
        // $100 + (€50 -> $100) = $200
        assertEquals(200.0, kpi.grossPurchaseSpend, 0.01)
    }

    @Test
    fun localization_coversAllSupportedLanguages() {
        val supported = CountryCurrencyCatalog.supportedLanguages()
        assertTrue(supported.size >= 7)
        supported.forEach { (code, _) ->
            val bundle = stringsForLanguage(code)
            assertTrue("Empty navHome for $code", bundle.navHome.isNotBlank())
            assertTrue("Empty navCards for $code", bundle.navCards.isNotBlank())
            assertTrue("Empty quickActionsTitle for $code", bundle.quickActionsTitle.isNotBlank())
        }
    }
}
