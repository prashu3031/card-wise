package com.example

import com.example.domain.BillsAndPaymentsEngine
import com.example.domain.CalendarDayStatus
import com.example.domain.PaymentMetadataCodec
import com.example.domain.PaymentStatuses
import com.example.model.CardTransaction
import com.example.model.CreditCard
import com.example.model.PaymentRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class BillsAndPaymentsEngineTest {

    private val today = LocalDate.of(2026, 12, 23)

    private fun sampleCard(
        id: String = "card_1",
        statementBalance: Double = 1000.0,
        currentBalance: Double = 1450.0,
        minDue: Double = 100.0,
        dueDate: String = "2026-12-26",
        dueDay: Int = 26,
        status: String = "PENDING",
        lastPaymentAmount: Double = 0.0,
        lastPaymentDate: String = ""
    ) = CreditCard(
        id = id,
        cardName = "Sapphire Preferred",
        bankName = "Chase",
        lastFourDigits = "4451",
        currency = "USD",
        statementBalance = statementBalance,
        currentBalance = currentBalance,
        minimumPaymentDue = minDue,
        paymentDueDate = dueDate,
        paymentDueDay = dueDay,
        paymentStatus = status,
        lastPaymentAmount = lastPaymentAmount,
        lastPaymentDate = lastPaymentDate
    )

    private fun samplePayment(
        id: String = "pay_1",
        cardId: String = "card_1",
        amount: Double = 250.0,
        date: String = "2026-12-22",
        confirmationRef: String = PaymentMetadataCodec.encode(
            status = PaymentStatuses.RECORDED,
            method = "ACH",
            reference = "REF123",
            notes = "Dec payment"
        )
    ) = PaymentRecord(
        id = id,
        cardId = cardId,
        cardName = "Sapphire Preferred",
        bankName = "Chase",
        amount = amount,
        currency = "USD",
        paymentDate = date,
        paymentType = "PARTIAL",
        confirmationRef = confirmationRef
    )

    @Test
    fun metadataCodec_roundTripsAndCapsAt80Chars() {
        val encoded = PaymentMetadataCodec.encode(
            status = PaymentStatuses.PENDING,
            method = "Debit Card",
            reference = "TXN-1234567890123456789012345",
            notes = "Long note text exceeding twenty four chars"
        )
        assertTrue("Encoded confirmationRef must stay within Firestore 80-char limit", encoded.length <= 80)

        val decoded = PaymentMetadataCodec.decode(encoded)
        assertEquals(PaymentStatuses.PENDING, decoded.status)
        assertEquals("Debit Card", decoded.method)
        assertTrue(decoded.reference.isNotBlank())
        assertTrue(decoded.notes.isNotBlank())
    }

    @Test
    fun metadataCodec_handlesLegacyBankRefAndQuickAddFormat() {
        val legacyBank = PaymentMetadataCodec.decode("CAP1-88412")
        assertEquals(PaymentStatuses.POSTED, legacyBank.status)
        assertEquals("CAP1-88412", legacyBank.reference)

        val quickAdd = PaymentMetadataCodec.decode("Bank Transfer / ACH • REF99 • Paid online")
        assertEquals(PaymentStatuses.RECORDED, quickAdd.status)
        assertEquals("REF99", quickAdd.reference)
        assertEquals("Paid online", quickAdd.notes)
    }

    @Test
    fun computeCardSnapshot_manualRecordedPaymentDoesNotMarkPaid() {
        val card = sampleCard(statementBalance = 1000.0, currentBalance = 1400.0, minDue = 120.0)
        val recordedFull = samplePayment(amount = 1000.0)

        val snap = BillsAndPaymentsEngine.computeCardSnapshot(
            card = card,
            cardPayments = listOf(recordedFull),
            cardTransactions = emptyList(),
            today = today
        )

        assertEquals(0.0, snap.remainingStatementBalance, 0.001)
        assertEquals(1000.0, snap.pendingPaymentsTotal, 0.001)
        assertEquals(0.0, snap.postedPaymentsTotal, 0.001)
        assertEquals("PENDING", snap.derivedStatus)
        assertEquals(PaymentStatuses.RECORDED, snap.lastPaymentStatus)
    }

    @Test
    fun computeCardSnapshot_reversedPaymentIsIgnoredAndCreditsReduceRemaining() {
        val card = sampleCard(statementBalance = 800.0, currentBalance = 950.0, minDue = 80.0, dueDate = "2026-12-20", status = "OVERDUE")
        val reversedPay = samplePayment(
            id = "p_rev",
            amount = 500.0,
            confirmationRef = PaymentMetadataCodec.encode(PaymentStatuses.REVERSED, "ACH", "REV1", "Bounced")
        )
        val refundTx = CardTransaction(
            id = "tx_refund",
            cardId = "card_1",
            merchant = "Store Refund",
            amount = 150.0,
            transactionDate = "2026-12-10",
            transactionType = "REFUND"
        )
        val oldRefundTx = CardTransaction(
            id = "tx_old_refund",
            cardId = "card_1",
            merchant = "Old Refund",
            amount = 400.0,
            transactionDate = "2026-10-01",
            transactionType = "REFUND"
        )

        val snap = BillsAndPaymentsEngine.computeCardSnapshot(
            card = card,
            cardPayments = listOf(reversedPay),
            cardTransactions = listOf(refundTx, oldRefundTx),
            today = today
        )

        assertEquals(0.0, snap.pendingPaymentsTotal, 0.001)
        assertEquals(150.0, snap.creditsAndRefundsTotal, 0.001)
        assertEquals(650.0, snap.remainingStatementBalance, 0.001)
        assertEquals(650.0, snap.overdueAmount, 0.001)
        assertEquals("OVERDUE", snap.derivedStatus)
    }

    @Test
    fun computePortfolioSummary_distinguishesAllFourMetrics() {
        val c1 = sampleCard(id = "c1", statementBalance = 1000.0, currentBalance = 1600.0, minDue = 100.0, dueDate = "2026-12-25", status = "DUE_SOON")
        val c2 = sampleCard(id = "c2", statementBalance = 500.0, currentBalance = 700.0, minDue = 50.0, dueDate = "2026-12-18", status = "OVERDUE")
        val c3 = sampleCard(id = "c3", statementBalance = 0.0, currentBalance = 250.0, minDue = 0.0, dueDate = "2026-12-28", status = "PAID")
        val pendingOnC1 = samplePayment(id = "p1", cardId = "c1", amount = 200.0)

        val summary = BillsAndPaymentsEngine.computePortfolioSummary(
            cards = listOf(c1, c2, c3),
            payments = listOf(pendingOnC1),
            transactions = emptyList(),
            displayCurrency = "USD",
            fxRatesFromUsd = mapOf("USD" to 1.0),
            usdToInrRate = 84.0,
            today = today
        )

        assertEquals(2550.0, summary.totalOutstanding, 0.001)
        assertEquals(1300.0, summary.remainingStatementTotal, 0.001)
        assertEquals(50.0, summary.totalMinimumDue, 0.001)
        assertEquals(500.0, summary.overdueAmount, 0.001)
        assertEquals(1, summary.overdueCardCount)
        assertEquals(1, summary.paidCardCount)
        assertEquals(1, summary.totalPaymentsCount)
    }

    @Test
    fun findPotentialDuplicate_catchesNearbyMatchAndIgnoresReversed() {
        val existing = samplePayment(id = "p1", cardId = "card_1", amount = 300.0, date = "2026-12-22")
        val reversed = samplePayment(
            id = "p2",
            cardId = "card_2",
            amount = 300.0,
            date = "2026-12-22",
            confirmationRef = PaymentMetadataCodec.encode(PaymentStatuses.REVERSED, "ACH", "R2", "")
        )

        assertNotNull(BillsAndPaymentsEngine.findPotentialDuplicate(listOf(existing, reversed), "card_1", 300.0, "2026-12-23"))
        assertNull(BillsAndPaymentsEngine.findPotentialDuplicate(listOf(existing, reversed), "card_1", 300.0, "2026-12-28"))
        assertNull(BillsAndPaymentsEngine.findPotentialDuplicate(listOf(existing, reversed), "card_1", 305.0, "2026-12-22"))
        assertNull(BillsAndPaymentsEngine.findPotentialDuplicate(listOf(existing, reversed), "card_2", 300.0, "2026-12-22"))
    }

    @Test
    fun buildMonthCalendar_usesRealMonthLengthsTodayAndStatusColors() {
        val febNonLeap = BillsAndPaymentsEngine.buildMonthCalendar(YearMonth.of(2026, 2), emptyList(), today)
        assertEquals(28, febNonLeap.size)

        val febLeap = BillsAndPaymentsEngine.buildMonthCalendar(YearMonth.of(2024, 2), emptyList(), today)
        assertEquals(29, febLeap.size)

        val paidCard = sampleCard(id = "c_paid", statementBalance = 0.0, dueDate = "2026-12-05", dueDay = 5, status = "PAID")
        val dueSoonCard = sampleCard(id = "c_soon", statementBalance = 400.0, dueDate = "2026-12-26", dueDay = 26, status = "DUE_SOON")
        val overdueCard = sampleCard(id = "c_over", statementBalance = 300.0, dueDate = "2026-12-18", dueDay = 18, status = "OVERDUE")

        val snaps = listOf(paidCard, dueSoonCard, overdueCard).map {
            BillsAndPaymentsEngine.computeCardSnapshot(it, emptyList(), emptyList(), today)
        }
        val dec = BillsAndPaymentsEngine.buildMonthCalendar(YearMonth.of(2026, 12), snaps, today)

        assertEquals(31, dec.size)
        assertTrue(dec.first { it.dayOfMonth == 23 }.isToday)
        assertEquals(CalendarDayStatus.PAID, dec.first { it.dayOfMonth == 5 }.statusKind)
        assertEquals(CalendarDayStatus.DUE_SOON, dec.first { it.dayOfMonth == 26 }.statusKind)
        assertEquals(CalendarDayStatus.OVERDUE, dec.first { it.dayOfMonth == 18 }.statusKind)
    }

    @Test
    fun resolveEffectiveDueDate_prefersIsoDueDateOverDefaultDay5() {
        val withIsoDue = sampleCard(id = "c_iso", dueDate = "2027-01-24", dueDay = 5)
        assertEquals(24, BillsAndPaymentsEngine.resolveEffectiveDueDay(withIsoDue))
        assertEquals("Due Jan 24", BillsAndPaymentsEngine.resolveEffectiveDueDateLabel(withIsoDue))

        val withoutIsoDue = sampleCard(id = "c_day", dueDate = "", dueDay = 18)
        assertEquals(18, BillsAndPaymentsEngine.resolveEffectiveDueDay(withoutIsoDue))
        assertEquals("Due day 18", BillsAndPaymentsEngine.resolveEffectiveDueDateLabel(withoutIsoDue))
    }
}
