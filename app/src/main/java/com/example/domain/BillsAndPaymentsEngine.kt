package com.example.domain

import android.content.Context
import com.example.model.CardTransaction
import com.example.model.CreditCard
import com.example.model.PaymentRecord
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs

/**
 * Valid lifecycle statuses for a recorded payment.
 * Manual entries default to [RECORDED] — never assumed [POSTED] until verified/posted.
 */
object PaymentStatuses {
    const val RECORDED = "RECORDED"
    const val PENDING = "PENDING"
    const val POSTED = "POSTED"
    const val REVERSED = "REVERSED"

    val ALL = listOf(RECORDED, PENDING, POSTED, REVERSED)

    fun normalize(raw: String): String = when (raw.trim().uppercase(Locale.US)) {
        RECORDED -> RECORDED
        PENDING -> PENDING
        POSTED -> POSTED
        REVERSED -> REVERSED
        else -> RECORDED
    }

    fun displayLabel(status: String): String = when (normalize(status)) {
        RECORDED -> "Recorded"
        PENDING -> "Pending"
        POSTED -> "Posted"
        REVERSED -> "Reversed"
        else -> "Recorded"
    }
}

object PaymentMethods {
    val ALL = listOf(
        "ACH",
        "Auto-Pay",
        "Debit Card",
        "Check",
        "Wire",
        "Other"
    )

    fun compactCode(method: String): String = when (method.trim().uppercase(Locale.US)) {
        "BANK TRANSFER / ACH", "ACH", "BANK" -> "ACH"
        "AUTO-PAY", "AUTOPAY" -> "Auto-Pay"
        "DEBIT CARD", "DEBIT" -> "Debit"
        "CHECK", "CHEQUE" -> "Check"
        "WIRE", "WIRE TRANSFER" -> "Wire"
        "OTHER" -> "Other"
        else -> method.trim().take(12).ifBlank { "Manual" }
    }

    fun displayLabel(code: String): String = when (code.trim().uppercase(Locale.US)) {
        "ACH", "BANK" -> "Bank Transfer / ACH"
        "AUTO-PAY", "AUTOPAY" -> "Auto-Pay"
        "DEBIT", "DEBIT CARD" -> "Debit Card"
        "CHECK", "CHEQUE" -> "Check"
        "WIRE" -> "Wire Transfer"
        "OTHER" -> "Other"
        else -> code.ifBlank { "Manual" }
    }
}

data class PaymentMetadata(
    val status: String = PaymentStatuses.POSTED,
    val method: String = "Manual",
    val reference: String = "",
    val notes: String = ""
)

data class CardBillSnapshot(
    val card: CreditCard,
    val statementBalance: Double,
    val currentBalance: Double,
    val postedPaymentsTotal: Double,
    val pendingPaymentsTotal: Double,
    val creditsAndRefundsTotal: Double,
    val remainingStatementBalance: Double,
    val minimumDueRemaining: Double,
    val overdueAmount: Double,
    val lastPaymentAmount: Double,
    val lastPaymentDate: String,
    val lastPaymentStatus: String,
    val daysToDue: Long?,
    val derivedStatus: String
)

data class BillsPortfolioSummary(
    val totalOutstanding: Double = 0.0,
    val remainingStatementTotal: Double = 0.0,
    val totalMinimumDue: Double = 0.0,
    val overdueAmount: Double = 0.0,
    val overdueCardCount: Int = 0,
    val dueSoonCardCount: Int = 0,
    val paidCardCount: Int = 0,
    val pendingCardCount: Int = 0,
    val partiallyPaidCardCount: Int = 0,
    val cardSnapshots: List<CardBillSnapshot> = emptyList(),
    val activePaymentsCount: Int = 0,
    val totalPaymentsCount: Int = 0
)

data class CalendarDayBillSummary(
    val date: LocalDate,
    val dayOfMonth: Int,
    val isToday: Boolean,
    val bills: List<CardBillSnapshot>,
    val statusKind: CalendarDayStatus
)

enum class CalendarDayStatus {
    NONE,
    PAID,
    DUE_SOON,
    OVERDUE,
    UPCOMING
}

data class PaymentAuditEntry(
    val id: String,
    val paymentId: String,
    val cardName: String,
    val action: String,
    val details: String,
    val timestampMillis: Long
)

object PaymentMetadataCodec {
    private const val PREFIX = "CW|"
    private const val MAX_LEN = 80

    /**
     * Encodes payment status, method, reference, and optional short notes inside the existing
     * Firestore-validated `confirmationRef` field (<= 80 chars) so existing rules & records stay intact.
     */
    fun encode(
        status: String,
        method: String,
        reference: String,
        notes: String = ""
    ): String {
        val cleanStatus = PaymentStatuses.normalize(status)
        val cleanMethod = PaymentMethods.compactCode(method).replace("|", " ").replace("=", " ")
        val cleanRef = reference.trim().replace("|", " ").replace("=", " ").take(24)
        val cleanNotes = notes.trim().replace("|", " ").replace("=", " ").take(24)

        val base = buildString {
            append(PREFIX)
            append("S=").append(cleanStatus)
            if (cleanMethod.isNotBlank()) append("|M=").append(cleanMethod)
            if (cleanRef.isNotBlank()) append("|R=").append(cleanRef)
            if (cleanNotes.isNotBlank()) append("|N=").append(cleanNotes)
        }
        return base.take(MAX_LEN)
    }

    /**
     * Decodes both tagged (`CW|S=...|M=...|R=...|N=...`) and legacy freeform confirmation references.
     * Legacy records created before status tagging default to [PaymentStatuses.POSTED] so historical
     * statement balances remain strictly accurate.
     */
    fun decode(rawConfirmationRef: String): PaymentMetadata {
        val raw = rawConfirmationRef.trim()
        if (raw.isEmpty()) {
            return PaymentMetadata(status = PaymentStatuses.RECORDED, method = "Manual")
        }
        if (raw.startsWith(PREFIX)) {
            var status = PaymentStatuses.RECORDED
            var method = "Manual"
            var ref = ""
            var notes = ""
            raw.removePrefix(PREFIX).split("|").forEach { token ->
                val idx = token.indexOf('=')
                if (idx > 0) {
                    val key = token.substring(0, idx)
                    val value = token.substring(idx + 1).trim()
                    when (key) {
                        "S" -> status = PaymentStatuses.normalize(value)
                        "M" -> method = PaymentMethods.displayLabel(value)
                        "R" -> ref = value
                        "N" -> notes = value
                    }
                }
            }
            return PaymentMetadata(status = status, method = method, reference = ref, notes = notes)
        }
        // Handle Quick Add legacy "Method • Ref • Note" format
        val parts = raw.split("•").map { it.trim() }.filter { it.isNotBlank() }
        if (parts.size >= 2 && parts[0].lowercase(Locale.US) in setOf(
                "bank transfer / ach", "auto-pay", "debit card", "check", "wire transfer", "other", "ach"
            )
        ) {
            return PaymentMetadata(
                status = PaymentStatuses.RECORDED,
                method = parts[0],
                reference = parts.getOrNull(1).orEmpty(),
                notes = parts.drop(2).joinToString(" • ")
            )
        }
        // Legacy historical bank confirmation reference (e.g. CAP1-88412)
        return PaymentMetadata(
            status = PaymentStatuses.POSTED,
            method = "Bank Transfer / ACH",
            reference = raw,
            notes = ""
        )
    }
}

object BillsAndPaymentsEngine {

    private val CREDIT_TX_TYPES = setOf(
        "REFUND",
        "CASHBACK_REWARD_CREDIT",
        "REVERSAL",
        "ADJUSTMENT"
    )

    private val IsoFormatter = DateTimeFormatter.ISO_LOCAL_DATE
    private val ShortDueDateFmt = DateTimeFormatter.ofPattern("MMM d", Locale.US)

    fun parseLocalDate(iso: String): LocalDate? =
        runCatching { LocalDate.parse(iso.trim().take(10), IsoFormatter) }.getOrNull()

    /**
     * Resolves the card's real due day from [CreditCard.paymentDueDate] when present,
     * falling back to [CreditCard.paymentDueDay] so imported cards never falsely show day 5.
     */
    fun resolveEffectiveDueDay(card: CreditCard): Int =
        parseLocalDate(card.paymentDueDate)?.dayOfMonth ?: card.paymentDueDay.coerceIn(1, 31)

    fun resolveEffectiveDueDateLabel(card: CreditCard): String {
        val parsed = parseLocalDate(card.paymentDueDate)
        return if (parsed != null) {
            "Due ${parsed.format(ShortDueDateFmt)}"
        } else {
            "Due day ${card.paymentDueDay.coerceIn(1, 31)}"
        }
    }

    /**
     * Single source of truth for all Bills & Payments KPIs, per-card remaining balances,
     * payment statuses, and credits/refunds accounting.
     */
    fun computePortfolioSummary(
        cards: List<CreditCard>,
        payments: List<PaymentRecord>,
        transactions: List<CardTransaction>,
        displayCurrency: String,
        fxRatesFromUsd: Map<String, Double>,
        usdToInrRate: Double,
        today: LocalDate = LocalDate.now()
    ): BillsPortfolioSummary {
        val paymentsByCard = payments.groupBy { it.cardId }
        val txByCard = transactions.groupBy { it.cardId }

        val snapshots = cards.map { card ->
            computeCardSnapshot(
                card = card,
                cardPayments = paymentsByCard[card.id].orEmpty(),
                cardTransactions = txByCard[card.id].orEmpty(),
                today = today
            )
        }

        var totalOutstanding = 0.0
        var remainingStatementTotal = 0.0
        var totalMinimumDue = 0.0
        var overdueAmount = 0.0
        var overdueCount = 0
        var dueSoonCount = 0
        var paidCount = 0
        var pendingCount = 0
        var partiallyPaidCount = 0

        snapshots.forEach { snap ->
            val curr = snap.card.currency
            totalOutstanding += GlobalCurrencyFormatter.convert(
                snap.currentBalance, curr, displayCurrency, fxRatesFromUsd, usdToInrRate
            )
            remainingStatementTotal += GlobalCurrencyFormatter.convert(
                snap.remainingStatementBalance, curr, displayCurrency, fxRatesFromUsd, usdToInrRate
            )
            totalMinimumDue += GlobalCurrencyFormatter.convert(
                snap.minimumDueRemaining, curr, displayCurrency, fxRatesFromUsd, usdToInrRate
            )
            overdueAmount += GlobalCurrencyFormatter.convert(
                snap.overdueAmount, curr, displayCurrency, fxRatesFromUsd, usdToInrRate
            )
            when (snap.derivedStatus) {
                "OVERDUE" -> overdueCount++
                "DUE_SOON" -> dueSoonCount++
                "PAID" -> paidCount++
                "PENDING" -> pendingCount++
                "PARTIALLY_PAID" -> partiallyPaidCount++
            }
        }

        val activePaymentsCount = payments.count {
            PaymentMetadataCodec.decode(it.confirmationRef).status != PaymentStatuses.REVERSED
        }

        return BillsPortfolioSummary(
            totalOutstanding = totalOutstanding,
            remainingStatementTotal = remainingStatementTotal,
            totalMinimumDue = totalMinimumDue,
            overdueAmount = overdueAmount,
            overdueCardCount = overdueCount,
            dueSoonCardCount = dueSoonCount,
            paidCardCount = paidCount,
            pendingCardCount = pendingCount,
            partiallyPaidCardCount = partiallyPaidCount,
            cardSnapshots = snapshots,
            activePaymentsCount = activePaymentsCount,
            totalPaymentsCount = payments.size
        )
    }

    fun computeCardSnapshot(
        card: CreditCard,
        cardPayments: List<PaymentRecord>,
        cardTransactions: List<CardTransaction>,
        today: LocalDate = LocalDate.now()
    ): CardBillSnapshot {
        val rawStmt = card.statementBalance.coerceAtLeast(0.0)
        val rawCurr = card.currentBalance.coerceAtLeast(0.0)

        val decodedPayments = cardPayments.map { it to PaymentMetadataCodec.decode(it.confirmationRef) }
        val nonReversed = decodedPayments.filter { it.second.status != PaymentStatuses.REVERSED }

        val postedTotal = nonReversed
            .filter { it.second.status == PaymentStatuses.POSTED }
            .sumOf { it.first.amount.coerceAtLeast(0.0) }

        val pendingManualTotal = nonReversed
            .filter {
                it.second.status == PaymentStatuses.RECORDED || it.second.status == PaymentStatuses.PENDING
            }
            .sumOf { it.first.amount.coerceAtLeast(0.0) }

        // Credits, refunds, reversals, and adjustments in the current 30-day cycle
        val cycleWindowStart = today.minusDays(30)
        val creditsTotal = cardTransactions
            .filter { tx ->
                tx.transactionType.uppercase(Locale.US) in CREDIT_TX_TYPES &&
                    (parseLocalDate(tx.transactionDate)?.let { !it.isBefore(cycleWindowStart) } == true)
            }
            .sumOf { abs(it.amount) }

        // Note: posted payments are already deducted from card.statementBalance upon posting.
        // Pending/recorded manual payments & recent credits reduce Remaining Statement Balance
        // without prematurely marking the card PAID before the bank posts them.
        val remainingStatement = (rawStmt - pendingManualTotal - creditsTotal).coerceAtLeast(0.0)

        val daysToDue = parseLocalDate(card.paymentDueDate)?.let {
            ChronoUnit.DAYS.between(today, it)
        }

        val derivedStatus = when {
            card.paymentStatus == "PAID" && pendingManualTotal <= 0.01 && rawStmt <= 0.01 -> "PAID"
            rawStmt <= 0.01 && card.paymentStatus != "OVERDUE" -> "PAID"
            pendingManualTotal > 0.01 && remainingStatement <= 0.01 -> "PENDING"
            daysToDue != null && daysToDue < 0L && remainingStatement > 0.01 -> "OVERDUE"
            card.paymentStatus == "OVERDUE" && remainingStatement > 0.01 -> "OVERDUE"
            card.paymentStatus == "PARTIALLY_PAID" && remainingStatement > 0.01 -> "PARTIALLY_PAID"
            pendingManualTotal > 0.01 -> "PENDING"
            daysToDue != null && daysToDue in 0L..5L && remainingStatement > 0.01 -> "DUE_SOON"
            card.paymentStatus == "DUE_SOON" && remainingStatement > 0.01 -> "DUE_SOON"
            else -> "PENDING"
        }

        val minimumDueRemaining = when {
            derivedStatus == "PAID" || remainingStatement <= 0.01 -> 0.0
            else -> (card.minimumPaymentDue.coerceAtLeast(0.0) - pendingManualTotal)
                .coerceAtLeast(0.0)
                .coerceAtMost(remainingStatement)
        }

        val overdueAmount = if (derivedStatus == "OVERDUE") remainingStatement else 0.0

        val latestPayment = nonReversed
            .maxWithOrNull(compareBy<Pair<PaymentRecord, PaymentMetadata>> { it.first.paymentDate }.thenBy { it.first.id })

        val lastPayAmount = latestPayment?.first?.amount ?: card.lastPaymentAmount.coerceAtLeast(0.0)
        val lastPayDate = latestPayment?.first?.paymentDate?.ifBlank { card.lastPaymentDate } ?: card.lastPaymentDate
        val lastPayStatus = latestPayment?.second?.status ?: if (card.lastPaymentAmount > 0.0) PaymentStatuses.POSTED else ""

        return CardBillSnapshot(
            card = card,
            statementBalance = rawStmt,
            currentBalance = rawCurr,
            postedPaymentsTotal = postedTotal,
            pendingPaymentsTotal = pendingManualTotal,
            creditsAndRefundsTotal = creditsTotal,
            remainingStatementBalance = remainingStatement,
            minimumDueRemaining = minimumDueRemaining,
            overdueAmount = overdueAmount,
            lastPaymentAmount = lastPayAmount,
            lastPaymentDate = lastPayDate,
            lastPaymentStatus = lastPayStatus,
            daysToDue = daysToDue,
            derivedStatus = derivedStatus
        )
    }

    /**
     * Checks for likely duplicate payment records (same card, same amount within $0.01,
     * same date or within 2 days, and not reversed).
     */
    fun findPotentialDuplicate(
        existingPayments: List<PaymentRecord>,
        cardId: String,
        amount: Double,
        paymentDateIso: String,
        excludePaymentId: String? = null
    ): PaymentRecord? {
        val targetDate = parseLocalDate(paymentDateIso) ?: return null
        return existingPayments.firstOrNull { pay ->
            if (excludePaymentId != null && pay.id == excludePaymentId) return@firstOrNull false
            if (pay.cardId != cardId) return@firstOrNull false
            val meta = PaymentMetadataCodec.decode(pay.confirmationRef)
            if (meta.status == PaymentStatuses.REVERSED) return@firstOrNull false
            val sameAmount = abs(pay.amount - amount) < 0.01
            val payDate = parseLocalDate(pay.paymentDate)
            val nearDate = payDate != null && abs(ChronoUnit.DAYS.between(payDate, targetDate)) <= 2L
            sameAmount && nearDate
        }
    }

    /**
     * Builds calendar day summaries for a given [YearMonth].
     * Color indicators strictly reflect actual bill status (never treating scheduled reminders as paid).
     */
    fun buildMonthCalendar(
        yearMonth: YearMonth,
        snapshots: List<CardBillSnapshot>,
        today: LocalDate = LocalDate.now()
    ): List<CalendarDayBillSummary> {
        val daysInMonth = yearMonth.lengthOfMonth()
        return (1..daysInMonth).map { day ->
            val date = yearMonth.atDay(day)
            val matching = snapshots.filter { snap ->
                val exactDue = parseLocalDate(snap.card.paymentDueDate)
                when {
                    exactDue != null && exactDue.year == yearMonth.year && exactDue.monthValue == yearMonth.monthValue ->
                        exactDue.dayOfMonth == day
                    exactDue == null && snap.card.paymentDueDay == day -> true
                    snap.card.paymentDueDay == day && (exactDue == null || !YearMonth.from(exactDue).equals(yearMonth)) ->
                        yearMonth.isAfter(today.let { YearMonth.from(it) })
                    else -> false
                }
            }
            val statusKind = when {
                matching.isEmpty() -> CalendarDayStatus.NONE
                matching.any { it.derivedStatus == "OVERDUE" } -> CalendarDayStatus.OVERDUE
                matching.any {
                    it.derivedStatus == "DUE_SOON" ||
                        it.derivedStatus == "PARTIALLY_PAID" ||
                        it.derivedStatus == "PENDING"
                } -> CalendarDayStatus.DUE_SOON
                matching.all { it.derivedStatus == "PAID" } -> CalendarDayStatus.PAID
                else -> CalendarDayStatus.UPCOMING
            }
            CalendarDayBillSummary(
                date = date,
                dayOfMonth = day,
                isToday = date == today,
                bills = matching,
                statusKind = statusKind
            )
        }
    }
}

/**
 * Local persistent audit trail & reminder preference store for Bills & Payments.
 * Zero Firestore rule/schema changes required.
 */
object PaymentPreferencesAndAuditStore {
    private const val PREFS_NAME = "cardwise_bills_preferences"
    private const val KEY_AUDIT_JSON = "payment_audit_json"
    private const val KEY_LAST_SYNC_MS = "last_calendar_sync_ms"
    private const val KEY_REMINDER_HOUR = "reminder_hour_of_day"
    private const val KEY_REMINDER_MINUTE = "reminder_minute_of_hour"
    private const val KEY_DISABLED_CARD_IDS = "disabled_reminder_card_ids"
    private const val KEY_CUSTOM_ALERT_DATES_JSON = "custom_alert_dates_json"
    private const val MAX_AUDIT_ENTRIES = 60

    fun appendAudit(
        context: Context,
        paymentId: String,
        cardName: String,
        action: String,
        details: String
    ) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val existing = loadAuditTrail(context).toMutableList()
        val entry = PaymentAuditEntry(
            id = "aud_${System.currentTimeMillis()}_${existing.size}",
            paymentId = paymentId,
            cardName = cardName,
            action = action,
            details = details,
            timestampMillis = System.currentTimeMillis()
        )
        existing.add(0, entry)
        val trimmed = existing.take(MAX_AUDIT_ENTRIES)
        val arr = JSONArray()
        trimmed.forEach { e ->
            arr.put(
                JSONObject().apply {
                    put("id", e.id)
                    put("paymentId", e.paymentId)
                    put("cardName", e.cardName)
                    put("action", e.action)
                    put("details", e.details)
                    put("timestampMillis", e.timestampMillis)
                }
            )
        }
        prefs.edit().putString(KEY_AUDIT_JSON, arr.toString()).apply()
    }

    fun loadAuditTrail(context: Context): List<PaymentAuditEntry> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_AUDIT_JSON, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                PaymentAuditEntry(
                    id = obj.optString("id"),
                    paymentId = obj.optString("paymentId"),
                    cardName = obj.optString("cardName"),
                    action = obj.optString("action"),
                    details = obj.optString("details"),
                    timestampMillis = obj.optLong("timestampMillis")
                )
            }
        }.getOrDefault(emptyList())
    }

    fun markCalendarSyncedNow(context: Context): Long {
        val now = System.currentTimeMillis()
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_LAST_SYNC_MS, now)
            .apply()
        return now
    }

    fun getLastSyncMillis(context: Context): Long =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getLong(KEY_LAST_SYNC_MS, 0L)

    fun formatLastSyncLabel(millis: Long): String {
        if (millis <= 0L) return "Not synced yet"
        val dt = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
        val formatter = DateTimeFormatter.ofPattern("MMM d, h:mm a", Locale.getDefault())
        return "Synced ${dt.format(formatter)}"
    }

    fun getReminderTime(context: Context): Pair<Int, Int> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val hour = prefs.getInt(KEY_REMINDER_HOUR, 9).coerceIn(0, 23)
        val minute = prefs.getInt(KEY_REMINDER_MINUTE, 0).coerceIn(0, 59)
        return hour to minute
    }

    fun setReminderTime(context: Context, hour: Int, minute: Int) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_REMINDER_HOUR, hour.coerceIn(0, 23))
            .putInt(KEY_REMINDER_MINUTE, minute.coerceIn(0, 59))
            .apply()
    }

    fun formatReminderTime(hour: Int, minute: Int): String {
        val amPm = if (hour >= 12) "PM" else "AM"
        val h12 = when {
            hour == 0 -> 12
            hour > 12 -> hour - 12
            else -> hour
        }
        return String.format(Locale.getDefault(), "%d:%02d %s", h12, minute, amPm)
    }

    fun getDisabledReminderCardIds(context: Context): Set<String> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getStringSet(KEY_DISABLED_CARD_IDS, emptySet())
        return raw?.toSet().orEmpty()
    }

    fun setCardReminderEnabled(context: Context, cardId: String, enabled: Boolean) {
        val current = getDisabledReminderCardIds(context).toMutableSet()
        if (enabled) current.remove(cardId) else current.add(cardId)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putStringSet(KEY_DISABLED_CARD_IDS, current)
            .apply()
    }

    /**
     * Returns per-card custom alert date overrides (`cardId -> "yyyy-MM-dd"`).
     */
    fun getCustomAlertDates(context: Context): Map<String, String> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_CUSTOM_ALERT_DATES_JSON, null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val result = mutableMapOf<String, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val cardId = keys.next()
                val dateIso = obj.optString(cardId).trim()
                if (cardId.isNotBlank() && BillsAndPaymentsEngine.parseLocalDate(dateIso) != null) {
                    result[cardId] = dateIso
                }
            }
            result
        }.getOrDefault(emptyMap())
    }

    fun setCustomAlertDate(context: Context, cardId: String, isoDate: String?) {
        val updated = getCustomAlertDates(context).toMutableMap()
        val clean = isoDate?.trim().orEmpty()
        if (clean.isNotBlank() && BillsAndPaymentsEngine.parseLocalDate(clean) != null) {
            updated[cardId] = clean
        } else {
            updated.remove(cardId)
        }
        setAllCustomAlertDates(context, updated)
    }

    fun setAllCustomAlertDates(context: Context, overrides: Map<String, String>) {
        val obj = JSONObject()
        overrides.forEach { (cardId, dateIso) ->
            val clean = dateIso.trim()
            if (cardId.isNotBlank() && BillsAndPaymentsEngine.parseLocalDate(clean) != null) {
                obj.put(cardId, clean)
            }
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CUSTOM_ALERT_DATES_JSON, obj.toString())
            .apply()
    }
}
