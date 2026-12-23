package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.domain.BillsAndPaymentsEngine
import com.example.domain.CalendarDayStatus
import com.example.domain.CardBillSnapshot
import com.example.domain.CardWiseEngine
import com.example.domain.CountryCurrencyCatalog
import com.example.domain.GlobalCurrencyFormatter
import com.example.domain.HomeDashboardEngine
import com.example.domain.PaymentMetadataCodec
import com.example.domain.PaymentMethods
import com.example.domain.PaymentPreferencesAndAuditStore
import com.example.domain.PaymentStatuses
import com.example.model.CreditCard
import com.example.model.PaymentRecord
import com.example.ui.components.CardWiseFilterPill
import com.example.ui.components.DemoModeBanner
import com.example.ui.components.EditPaymentDialog
import com.example.ui.components.KpiMetricTile
import com.example.ui.components.PaymentAuditTrailDialog
import com.example.ui.components.RecordBillPaymentDialog
import com.example.ui.components.ReminderSettingsDialog
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.paymentStatusColor
import com.example.ui.theme.AmberBright
import com.example.ui.theme.AnimatedModalBody
import com.example.ui.theme.CobaltSecondary
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.FinancialAnimatedText
import com.example.ui.theme.GlassMaterialTier
import com.example.ui.theme.LocalCardWiseVisualStyle
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.asFinancialAmount
import com.example.ui.theme.livelyCardSurface
import com.example.ui.theme.livelyInnerGlassSurface
import com.example.ui.theme.livelyTintedGlassSurface
import com.example.viewmodel.CardWiseUiState
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private fun formatBillCardTitle(bankName: String, cardName: String): String {
    val bank = bankName.trim()
    val name = cardName.trim()
    if (bank.isEmpty()) return name
    if (name.isEmpty()) return bank
    return if (name.startsWith(bank, ignoreCase = true)) name else "$bank $name"
}

private val CalendarMonthTitleFmt = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())
private val CalendarWeekdayFmt = DateTimeFormatter.ofPattern("EEE", Locale.getDefault())

private fun paymentStatusBadgeColor(status: String): Color = when (PaymentStatuses.normalize(status)) {
    PaymentStatuses.POSTED -> EmeraldPrimary
    PaymentStatuses.REVERSED -> CrimsonError
    PaymentStatuses.PENDING -> AmberBright
    else -> CobaltSecondary
}

private fun paymentStatusShortSuffix(status: String): String = when (PaymentStatuses.normalize(status)) {
    PaymentStatuses.POSTED -> "Posted"
    PaymentStatuses.PENDING -> "Pending"
    PaymentStatuses.REVERSED -> "Reversed"
    PaymentStatuses.RECORDED -> "Recorded"
    else -> ""
}

private fun billFilterLabel(code: String, count: Int): String {
    val label = when (code) {
        "ALL" -> "All"
        "OVERDUE" -> "Overdue"
        "DUE_SOON" -> "Due Soon"
        "PENDING" -> "Pending"
        "PARTIALLY_PAID" -> "Partially Paid"
        "PAID" -> "Paid"
        else -> code.replace("_", " ")
    }
    return "$label ($count)"
}

@Composable
fun BillsScreen(
    uiState: CardWiseUiState,
    hasNotificationPermission: Boolean,
    onEnableNotifications: () -> Unit,
    onSendTestNotification: () -> Unit,
    onRecordPayment: (CreditCard, Double, String, String) -> Unit,
    onRecordBillPayment: ((CreditCard, Double, String, String, String, String, String, String) -> Unit)? = null,
    onUpdatePaymentRecord: (PaymentRecord, String, String, String, String, String) -> Unit = { _, _, _, _, _, _ -> },
    onDeletePaymentRecord: (PaymentRecord) -> Unit = {},
    onResyncPaymentAlerts: () -> Unit = {},
    onGenerateReminders: () -> Unit,
    onOpenNotifications: () -> Unit,
    onSwitchMode: (Boolean) -> Unit,
    listState: LazyListState = rememberLazyListState()
) {
    val context = LocalContext.current
    val style = LocalCardWiseVisualStyle.current
    val portfolio = uiState.portfolio
    val profile = portfolio.profile
    val prefCurrency = profile.effectiveDisplayCurrency
    val fxRates = uiState.fxSnapshot.ratesFromUsd
    val fxRate = profile.usdToInrRate
    val cards = portfolio.cards
    val reducedMotion = com.example.ui.theme.rememberPrefersReducedMotion()
    val today = remember { LocalDate.now() }

    var statusFilter by remember { mutableStateOf("ALL") }
    var paymentDialogSnapshot by remember { mutableStateOf<CardBillSnapshot?>(null) }
    var editingPayment by remember { mutableStateOf<PaymentRecord?>(null) }
    var showAuditDialog by remember { mutableStateOf(false) }
    var showReminderSettingsDialog by remember { mutableStateOf(false) }
    var showAllPayments by remember { mutableStateOf(false) }
    var displayedMonth by remember { mutableStateOf(YearMonth.from(today)) }
    var selectedCalendarDay by remember { mutableStateOf<Int?>(null) }
    var prefsRefreshTick by remember { mutableIntStateOf(0) }

    // Single source of truth for all KPIs, balances, and derived statuses
    val summary = remember(cards, portfolio.payments, portfolio.transactions, prefCurrency, fxRates, fxRate, today) {
        BillsAndPaymentsEngine.computePortfolioSummary(
            cards = cards,
            payments = portfolio.payments,
            transactions = portfolio.transactions,
            displayCurrency = prefCurrency,
            fxRatesFromUsd = fxRates,
            usdToInrRate = fxRate,
            today = today
        )
    }

    val snapshotByCardId = remember(summary.cardSnapshots) {
        summary.cardSnapshots.associateBy { it.card.id }
    }

    val calendarDays = remember(displayedMonth, summary.cardSnapshots, today) {
        BillsAndPaymentsEngine.buildMonthCalendar(displayedMonth, summary.cardSnapshots, today)
    }

    val lastSyncMillis = remember(prefsRefreshTick) {
        PaymentPreferencesAndAuditStore.getLastSyncMillis(context)
    }
    val (reminderHour, reminderMinute) = remember(prefsRefreshTick) {
        PaymentPreferencesAndAuditStore.getReminderTime(context)
    }
    val disabledReminderCardIds = remember(prefsRefreshTick) {
        PaymentPreferencesAndAuditStore.getDisabledReminderCardIds(context)
    }
    val customAlertDates = remember(prefsRefreshTick) {
        PaymentPreferencesAndAuditStore.getCustomAlertDates(context)
    }
    val customAlertCount = remember(cards, customAlertDates) {
        cards.count { !customAlertDates[it.id].isNullOrBlank() }
    }
    val enabledAlertCardsCount = remember(cards, disabledReminderCardIds) {
        cards.count { it.id !in disabledReminderCardIds }
    }
    val reminderTimeLabel = remember(reminderHour, reminderMinute) {
        PaymentPreferencesAndAuditStore.formatReminderTime(reminderHour, reminderMinute)
    }
    val deviceTimezoneLabel = remember {
        ZoneId.systemDefault().id
    }

    val statusFilters = remember { listOf("ALL", "OVERDUE", "DUE_SOON", "PENDING", "PARTIALLY_PAID", "PAID") }
    val filterCounts = remember(summary) {
        mapOf(
            "ALL" to summary.cardSnapshots.size,
            "OVERDUE" to summary.overdueCardCount,
            "DUE_SOON" to summary.dueSoonCardCount,
            "PENDING" to summary.pendingCardCount,
            "PARTIALLY_PAID" to summary.partiallyPaidCardCount,
            "PAID" to summary.paidCardCount
        )
    }

    val filteredSnapshots = remember(summary.cardSnapshots, statusFilter) {
        summary.cardSnapshots
            .filter { statusFilter == "ALL" || it.derivedStatus == statusFilter }
            .sortedWith(
                compareBy<CardBillSnapshot> {
                    when (it.derivedStatus) {
                        "OVERDUE" -> 0
                        "DUE_SOON" -> 1
                        "PARTIALLY_PAID" -> 2
                        "PENDING" -> 3
                        else -> 4
                    }
                }.thenBy { it.card.paymentDueDate.ifBlank { "9999-99-99" } }
            )
    }

    val filteredCardIds = remember(filteredSnapshots) {
        filteredSnapshots.map { it.card.id }.toSet()
    }

    val matchingPayments = remember(portfolio.payments, statusFilter, filteredCardIds) {
        portfolio.payments
            .filter { statusFilter == "ALL" || it.cardId in filteredCardIds }
            .sortedWith(compareByDescending<PaymentRecord> { it.paymentDate }.thenByDescending { it.id })
    }
    val displayedPayments = remember(matchingPayments, showAllPayments) {
        if (showAllPayments) matchingPayments else matchingPayments.take(5)
    }

    val unpaidCardCount = remember(summary.cardSnapshots) {
        summary.cardSnapshots.count { it.derivedStatus != "PAID" }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().testTag("bills_screen"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (uiState.isDemoMode) {
                item { DemoModeBanner(isDemoMode = true, onSwitchMode = { onSwitchMode(false) }) }
            }

            if (uiState.isLoading) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .livelyCardSurface(shape = RoundedCornerShape(16.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Refreshing statement balances & payment records...",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }
            }

            if (!uiState.errorMessage.isNullOrBlank()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .livelyInnerGlassSurface(
                                shape = RoundedCornerShape(16.dp),
                                tintColor = CrimsonError.copy(alpha = if (style.isDark) 0.24f else 0.12f),
                                accentColor = CrimsonError,
                                tier = GlassMaterialTier.CLEAR_GLASS
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = CrimsonError, modifier = Modifier.size(18.dp))
                        Text(
                            text = uiState.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 1. Summary Cards — 4 distinct metrics with explicit calculations
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max)
                    ) {
                        KpiMetricTile(
                            title = "Total Outstanding",
                            value = CardWiseEngine.formatMoney(summary.totalOutstanding, prefCurrency),
                            subtitle = "Current card balances",
                            icon = Icons.Default.AccountBalance,
                            accentColor = CobaltSecondary,
                            widgetPalette = style.totalLimitWidget,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                        KpiMetricTile(
                            title = "Remaining Stmt",
                            value = CardWiseEngine.formatMoney(summary.remainingStatementTotal, prefCurrency),
                            subtitle = "After credits & pending",
                            icon = Icons.Default.Payments,
                            accentColor = CobaltSecondary,
                            widgetPalette = style.spendingWidget,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max)
                    ) {
                        KpiMetricTile(
                            title = "Total Min Due",
                            value = CardWiseEngine.formatMoney(summary.totalMinimumDue, prefCurrency),
                            subtitle = "$unpaidCardCount unpaid card(s)",
                            icon = Icons.Default.CalendarMonth,
                            accentColor = AmberBright,
                            widgetPalette = style.upcomingPaymentsWidget,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                        KpiMetricTile(
                            title = "Overdue Amount",
                            value = CardWiseEngine.formatMoney(summary.overdueAmount, prefCurrency),
                            subtitle = if (summary.overdueCardCount > 0) {
                                "${summary.overdueCardCount} card(s) overdue"
                            } else {
                                "${summary.paidCardCount} card(s) paid"
                            },
                            icon = if (summary.overdueAmount > 0.0) Icons.Default.NotificationsActive else Icons.Default.CheckCircle,
                            accentColor = if (summary.overdueAmount > 0.0) CrimsonError else EmeraldPrimary,
                            widgetPalette = if (summary.overdueAmount > 0.0) style.rewardsWidget else style.availableCreditWidget,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                    }
                }
            }

            // 2. Monthly Payment Calendar (real YearMonth, month nav, today highlight, Green/Orange/Red indicators)
            item {
                val calPalette = style.upcomingPaymentsWidget
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .livelyTintedGlassSurface(
                            palette = calPalette,
                            shape = RoundedCornerShape(22.dp),
                            borderWidth = 1.2.dp,
                            tier = GlassMaterialTier.FROSTED_GLASS
                        )
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Header row + Sync button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .livelyInnerGlassSurface(
                                        shape = RoundedCornerShape(10.dp),
                                        tintColor = calPalette.accent.copy(alpha = if (style.isDark) 0.22f else 0.14f),
                                        accentColor = calPalette.accent,
                                        tier = GlassMaterialTier.CLEAR_GLASS
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.CalendarMonth,
                                    contentDescription = null,
                                    tint = calPalette.accent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Monthly Payment Calendar",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = calPalette.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = PaymentPreferencesAndAuditStore.formatLastSyncLabel(lastSyncMillis),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = calPalette.subtleInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable {
                                    onGenerateReminders()
                                    onResyncPaymentAlerts()
                                    PaymentPreferencesAndAuditStore.markCalendarSyncedNow(context)
                                    prefsRefreshTick++
                                }
                                .testTag("calendar_sync_button"),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            Row(
                                modifier = Modifier
                                    .height(30.dp)
                                    .livelyInnerGlassSurface(
                                        shape = RoundedCornerShape(50),
                                        tintColor = calPalette.accent.copy(alpha = if (style.isDark) 0.22f else 0.13f),
                                        accentColor = calPalette.accent,
                                        tier = GlassMaterialTier.CLEAR_GLASS
                                    )
                                    .padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Default.Sync,
                                    contentDescription = null,
                                    tint = calPalette.accent,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Sync",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = calPalette.accent,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    // Month navigation row (< Month Year >)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = {
                                displayedMonth = displayedMonth.minusMonths(1)
                                selectedCalendarDay = null
                            },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("calendar_prev_month")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Previous month",
                                tint = calPalette.ink
                            )
                        }
                        Text(
                            text = displayedMonth.format(CalendarMonthTitleFmt),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = calPalette.ink,
                            modifier = Modifier.clickable {
                                displayedMonth = YearMonth.from(today)
                                selectedCalendarDay = today.dayOfMonth
                            }
                        )
                        IconButton(
                            onClick = {
                                displayedMonth = displayedMonth.plusMonths(1)
                                selectedCalendarDay = null
                            },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("calendar_next_month")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Next month",
                                tint = calPalette.ink
                            )
                        }
                    }

                    // Days strip for real YearMonth
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        contentPadding = PaddingValues(vertical = 2.dp)
                    ) {
                        items(calendarDays, key = { it.date.toString() }) { dayInfo ->
                            val hasDue = dayInfo.bills.isNotEmpty()
                            val isSelected = selectedCalendarDay == dayInfo.dayOfMonth
                            val badgeColor = when (dayInfo.statusKind) {
                                CalendarDayStatus.OVERDUE -> CrimsonError
                                CalendarDayStatus.DUE_SOON -> AmberBright
                                CalendarDayStatus.PAID -> EmeraldPrimary
                                CalendarDayStatus.UPCOMING -> calPalette.accent
                                CalendarDayStatus.NONE -> Color.Transparent
                            }
                            val activeAccent = when {
                                hasDue -> badgeColor
                                dayInfo.isToday -> MaterialTheme.colorScheme.primary
                                else -> calPalette.accent
                            }
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .semantics {
                                        this.selected = isSelected
                                        this.contentDescription = if (hasDue) {
                                            "${dayInfo.date}, ${dayInfo.bills.size} bill${if (dayInfo.bills.size == 1) "" else "s"}"
                                        } else {
                                            "${dayInfo.date}, no bills due"
                                        }
                                    }
                                    .clickable {
                                        selectedCalendarDay = if (isSelected) null else dayInfo.dayOfMonth
                                    }
                                    .testTag("calendar_day_${dayInfo.dayOfMonth}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    modifier = Modifier
                                        .width(40.dp)
                                        .height(50.dp)
                                        .livelyInnerGlassSurface(
                                            shape = RoundedCornerShape(11.dp),
                                            tintColor = when {
                                                isSelected -> activeAccent.copy(alpha = if (style.isDark) 0.40f else 0.25f)
                                                hasDue -> badgeColor.copy(alpha = if (style.isDark) 0.22f else 0.14f)
                                                dayInfo.isToday -> MaterialTheme.colorScheme.primary.copy(alpha = if (style.isDark) 0.18f else 0.10f)
                                                else -> calPalette.innerSurface
                                            },
                                            accentColor = if (isSelected || hasDue || dayInfo.isToday) activeAccent else calPalette.accent,
                                            tier = if (isSelected) GlassMaterialTier.ELEVATED_GLASS else GlassMaterialTier.CLEAR_GLASS
                                        )
                                        .then(
                                            when {
                                                isSelected -> Modifier.border(1.5.dp, activeAccent, RoundedCornerShape(11.dp))
                                                dayInfo.isToday -> Modifier.border(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.72f), RoundedCornerShape(11.dp))
                                                else -> Modifier
                                            }
                                        ),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = dayInfo.date.dayOfWeek.let { dayInfo.date.format(CalendarWeekdayFmt).take(1) },
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.sp,
                                            lineHeight = 10.sp,
                                            fontWeight = if (dayInfo.isToday) FontWeight.Bold else FontWeight.Medium,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = if (dayInfo.isToday) MaterialTheme.colorScheme.primary else calPalette.subtleInk,
                                        maxLines = 1
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "${dayInfo.dayOfMonth}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = DisplayFontFamily,
                                            fontSize = 12.sp,
                                            lineHeight = 13.sp,
                                            fontWeight = if (isSelected || hasDue || dayInfo.isToday) FontWeight.Bold else FontWeight.Medium,
                                            fontFeatureSettings = "tnum",
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        textAlign = TextAlign.Center,
                                        color = when {
                                            isSelected -> activeAccent
                                            hasDue -> badgeColor
                                            dayInfo.isToday -> MaterialTheme.colorScheme.primary
                                            else -> calPalette.ink.copy(alpha = 0.80f)
                                        },
                                        maxLines = 1
                                    )
                                    Spacer(Modifier.height(3.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    hasDue -> badgeColor
                                                    dayInfo.isToday -> MaterialTheme.colorScheme.primary
                                                    else -> Color.Transparent
                                                }
                                            )
                                    )
                                }
                            }
                        }
                    }

                    // Color legend (never treat reminders as completed payments)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CalendarLegendDot(color = EmeraldPrimary, label = "Paid", ink = calPalette.subtleInk)
                        CalendarLegendDot(color = AmberBright, label = "Due / Pending", ink = calPalette.subtleInk)
                        CalendarLegendDot(color = CrimsonError, label = "Overdue", ink = calPalette.subtleInk)
                    }

                    AnimatedVisibility(
                        visible = selectedCalendarDay != null,
                        enter = com.example.ui.theme.CardWiseMotion.accordionEnter(reducedMotion),
                        exit = com.example.ui.theme.CardWiseMotion.accordionExit(reducedMotion)
                    ) {
                        val activeDay = selectedCalendarDay ?: return@AnimatedVisibility
                        val daySummary = calendarDays.firstOrNull { it.dayOfMonth == activeDay } ?: return@AnimatedVisibility
                        val dayBills = daySummary.bills
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp)
                                .livelyInnerGlassSurface(
                                    shape = RoundedCornerShape(14.dp),
                                    tintColor = calPalette.innerSurface,
                                    accentColor = if (daySummary.statusKind == CalendarDayStatus.OVERDUE) CrimsonError else calPalette.accent,
                                    tier = GlassMaterialTier.FROSTED_GLASS
                                )
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("calendar_day_detail_panel"),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = buildString {
                                        append(daySummary.date.format(DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())))
                                        if (daySummary.isToday) append(" (Today)")
                                        append(" • ")
                                        if (dayBills.isEmpty()) append("No bills due") else append("${dayBills.size} bill(s)")
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = calPalette.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "Clear",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = calPalette.accent,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable { selectedCalendarDay = null }
                                        .padding(horizontal = 6.dp, vertical = 4.dp)
                                        .testTag("calendar_day_clear")
                                )
                            }
                            dayBills.forEach { snap ->
                                val statusTone = when (snap.derivedStatus) {
                                    "OVERDUE" -> CrimsonError
                                    "PAID" -> EmeraldPrimary
                                    "DUE_SOON", "PARTIALLY_PAID", "PENDING" -> AmberBright
                                    else -> calPalette.accent
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(statusTone)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = formatBillCardTitle(snap.card.bankName, snap.card.cardName),
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = calPalette.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${CardWiseEngine.formatMoney(snap.remainingStatementBalance, snap.card.currency)} rem • ${snap.derivedStatus.replace("_", " ")}",
                                            style = MaterialTheme.typography.labelSmall.asFinancialAmount(),
                                            color = calPalette.subtleInk,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clickable { paymentDialogSnapshot = snap },
                                        contentAlignment = Alignment.CenterEnd
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .height(28.dp)
                                                .livelyInnerGlassSurface(
                                                    shape = RoundedCornerShape(50),
                                                    tintColor = statusTone.copy(alpha = if (style.isDark) 0.28f else 0.14f),
                                                    accentColor = statusTone,
                                                    tier = GlassMaterialTier.CLEAR_GLASS
                                                )
                                                .padding(horizontal = 12.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "Pay",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = statusTone,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Text(
                        text = "Manual payment tracking only — CardWise never initiates bank transfers automatically.",
                        style = MaterialTheme.typography.labelSmall,
                        color = calPalette.subtleInk
                    )
                }
            }

            // 3. Phone Payment Alerts (configurable time, timezone, per-card toggles, permission fallback)
            item {
                val alertsPalette = if (hasNotificationPermission) style.totalLimitWidget else style.upcomingPaymentsWidget
                val customHint = if (customAlertCount > 0) " • $customAlertCount custom date(s)" else ""
                val statusSubtitle = when {
                    !hasNotificationPermission ->
                        "Notifications are disabled. Enable for $reminderTimeLabel ($deviceTimezoneLabel) alerts on $enabledAlertCardsCount/${cards.size} card(s)$customHint."
                    uiState.scheduledAlarmCount > 0 ->
                        "${uiState.scheduledAlarmCount} alert(s) • $reminderTimeLabel ($deviceTimezoneLabel) • $enabledAlertCardsCount/${cards.size} cards$customHint\nNext: ${uiState.nextScheduledAlarmLabel ?: "Upcoming cycle"}"
                    else ->
                        "Daily check at $reminderTimeLabel ($deviceTimezoneLabel) • $enabledAlertCardsCount/${cards.size} cards active$customHint"
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .livelyTintedGlassSurface(
                            palette = alertsPalette,
                            shape = RoundedCornerShape(22.dp),
                            borderWidth = 1.2.dp,
                            tier = GlassMaterialTier.FROSTED_GLASS
                        )
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .livelyInnerGlassSurface(
                                    shape = RoundedCornerShape(12.dp),
                                    tintColor = (if (hasNotificationPermission) EmeraldPrimary else AmberBright)
                                        .copy(alpha = if (style.isDark) 0.24f else 0.16f),
                                    accentColor = if (hasNotificationPermission) EmeraldPrimary else AmberBright,
                                    tier = GlassMaterialTier.CLEAR_GLASS
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = null,
                                tint = if (hasNotificationPermission) EmeraldPrimary else AmberBright,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Phone Payment Alerts",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = alertsPalette.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                StatusPill(
                                    label = if (hasNotificationPermission) "ACTIVE" else "OFF",
                                    color = if (hasNotificationPermission) EmeraldPrimary else AmberBright,
                                    modifier = Modifier.testTag("bills_alerts_status_badge")
                                )
                            }
                            Text(
                                text = statusSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = alertsPalette.subtleInk
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clickable { showReminderSettingsDialog = true }
                                .testTag("bills_configure_alerts_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(38.dp)
                                    .livelyInnerGlassSurface(
                                        shape = RoundedCornerShape(12.dp),
                                        tintColor = alertsPalette.innerSurface,
                                        accentColor = alertsPalette.accent,
                                        tier = GlassMaterialTier.CLEAR_GLASS
                                    )
                                    .padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Default.Settings, contentDescription = null, tint = alertsPalette.ink, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "Configure",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = alertsPalette.ink,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        val btnAccent = if (hasNotificationPermission) alertsPalette.accent else MaterialTheme.colorScheme.primary
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clickable(onClick = if (hasNotificationPermission) onSendTestNotification else onEnableNotifications)
                                .testTag(if (hasNotificationPermission) "bills_test_alert_button" else "bills_enable_alerts_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(38.dp)
                                    .livelyInnerGlassSurface(
                                        shape = RoundedCornerShape(12.dp),
                                        tintColor = btnAccent.copy(alpha = if (style.isDark) 0.24f else 0.14f),
                                        accentColor = btnAccent,
                                        tier = GlassMaterialTier.CLEAR_GLASS
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (hasNotificationPermission) "Test Alert" else "Enable Alerts",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = btnAccent,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            // 4. Filter Chips (non-clipped, horizontally scrollable, with live counts)
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(end = 4.dp)
                ) {
                    items(statusFilters, key = { it }) { status ->
                        CardWiseFilterPill(
                            label = billFilterLabel(status, filterCounts[status] ?: 0),
                            selected = statusFilter == status,
                            onClick = { statusFilter = status },
                            compact = false
                        )
                    }
                }
            }

            // 5. Card Bill Items (or clean empty state when filter has zero matches)
            if (filteredSnapshots.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .livelyCardSurface(shape = RoundedCornerShape(20.dp))
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (cards.isEmpty()) {
                                "No credit cards added yet."
                            } else {
                                "No cards match \"${statusFilter.replace("_", " ").lowercase(Locale.US).replaceFirstChar { it.uppercase(Locale.US) }}\"."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                        if (statusFilter != "ALL" && cards.isNotEmpty()) {
                            TextButton(
                                onClick = { statusFilter = "ALL" },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text("Show All Cards")
                            }
                        }
                    }
                }
            }

            items(filteredSnapshots, key = { it.card.id }) { snapshot ->
                val card = snapshot.card
                val cardPalette = when (snapshot.derivedStatus) {
                    "PAID" -> style.totalLimitWidget
                    "OVERDUE" -> style.rewardsWidget
                    "DUE_SOON" -> style.upcomingPaymentsWidget
                    "PARTIALLY_PAID" -> style.annualFeesWidget
                    else -> style.spendingWidget
                }
                val formattedDue = if (card.paymentDueDate.isNotBlank()) {
                    CountryCurrencyCatalog.formatDateForUser(card.paymentDueDate, profile.dateFormatPreference, profile.countryCode)
                } else "Day ${card.paymentDueDay}"
                val dueTimingHint = when {
                    snapshot.derivedStatus == "PAID" -> "Cleared"
                    snapshot.daysToDue == null -> "Due $formattedDue"
                    snapshot.daysToDue < 0L -> "${-snapshot.daysToDue}d overdue"
                    snapshot.daysToDue == 0L -> "Due today"
                    else -> "In ${snapshot.daysToDue}d"
                }
                val displayCardTitle = formatBillCardTitle(card.bankName, card.cardName)
                val lastPaidText = if (snapshot.lastPaymentAmount > 0.0) {
                    val statusTag = paymentStatusShortSuffix(snapshot.lastPaymentStatus)
                    if (statusTag.isNotBlank()) {
                        "${CardWiseEngine.formatMoney(snapshot.lastPaymentAmount, card.currency)} • $statusTag"
                    } else {
                        CardWiseEngine.formatMoney(snapshot.lastPaymentAmount, card.currency)
                    }
                } else "—"

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val compactLayout = maxWidth < 460.dp
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .livelyTintedGlassSurface(
                                palette = cardPalette,
                                shape = RoundedCornerShape(22.dp),
                                borderWidth = 1.2.dp,
                                tier = GlassMaterialTier.FROSTED_GLASS
                            )
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = displayCardTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = cardPalette.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "•••• ${card.lastFourDigits} • $dueTimingHint (${card.currency})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (snapshot.derivedStatus == "OVERDUE") CrimsonError else cardPalette.subtleInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            StatusPill(
                                label = snapshot.derivedStatus.replace("_", " "),
                                color = paymentStatusColor(snapshot.derivedStatus),
                                modifier = Modifier.testTag("bill_status_badge_${card.id}")
                            )
                        }

                        // Distinct statement vs remaining vs current balance + min due + last paid + due date
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                BillMetricGlassCell(
                                    label = "Statement Bal",
                                    value = CardWiseEngine.formatMoney(snapshot.statementBalance, card.currency),
                                    ink = cardPalette.ink,
                                    subtleInk = cardPalette.subtleInk,
                                    tint = cardPalette.innerSurface,
                                    accent = cardPalette.accent,
                                    valueModifier = Modifier.testTag("bill_statement_bal_${card.id}"),
                                    modifier = Modifier.weight(1f).fillMaxHeight()
                                )
                                BillMetricGlassCell(
                                    label = "Remaining Bal",
                                    value = CardWiseEngine.formatMoney(snapshot.remainingStatementBalance, card.currency),
                                    ink = cardPalette.ink,
                                    subtleInk = cardPalette.subtleInk,
                                    tint = cardPalette.innerSurface,
                                    accent = cardPalette.accent,
                                    emphasized = true,
                                    modifier = Modifier.weight(1f).fillMaxHeight()
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                BillMetricGlassCell(
                                    label = "Min Due",
                                    value = CardWiseEngine.formatMoney(snapshot.minimumDueRemaining, card.currency),
                                    ink = cardPalette.ink,
                                    subtleInk = cardPalette.subtleInk,
                                    tint = cardPalette.innerSurface,
                                    accent = cardPalette.accent,
                                    valueModifier = Modifier.testTag("bill_min_due_${card.id}"),
                                    modifier = Modifier.weight(1f).fillMaxHeight()
                                )
                                BillMetricGlassCell(
                                    label = "Last Paid",
                                    value = lastPaidText,
                                    ink = cardPalette.ink,
                                    subtleInk = cardPalette.subtleInk,
                                    tint = cardPalette.innerSurface,
                                    accent = cardPalette.accent,
                                    valueModifier = Modifier.testTag("bill_last_paid_${card.id}"),
                                    modifier = Modifier.weight(1f).fillMaxHeight()
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                BillMetricGlassCell(
                                    label = "Due Date",
                                    value = formattedDue,
                                    ink = cardPalette.ink,
                                    subtleInk = cardPalette.subtleInk,
                                    tint = cardPalette.innerSurface,
                                    accent = cardPalette.accent,
                                    modifier = Modifier.weight(1f).fillMaxHeight()
                                )
                                BillMetricGlassCell(
                                    label = "Current Bal",
                                    value = CardWiseEngine.formatMoney(snapshot.currentBalance, card.currency),
                                    ink = cardPalette.ink,
                                    subtleInk = cardPalette.subtleInk,
                                    tint = cardPalette.innerSurface,
                                    accent = cardPalette.accent,
                                    modifier = Modifier.weight(1f).fillMaxHeight()
                                )
                            }
                        }

                        if (snapshot.pendingPaymentsTotal > 0.01 || snapshot.creditsAndRefundsTotal > 0.01) {
                            val parts = buildList {
                                if (snapshot.pendingPaymentsTotal > 0.01) {
                                    add("Pending/recorded: ${CardWiseEngine.formatMoney(snapshot.pendingPaymentsTotal, card.currency)}")
                                }
                                if (snapshot.creditsAndRefundsTotal > 0.01) {
                                    add("Credits/refunds (30d): ${CardWiseEngine.formatMoney(snapshot.creditsAndRefundsTotal, card.currency)}")
                                }
                            }
                            Text(
                                text = parts.joinToString(" • "),
                                style = MaterialTheme.typography.labelSmall,
                                color = cardPalette.subtleInk,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(cardPalette.innerSurface.copy(alpha = 0.65f))
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }

                        if (compactLayout) {
                            GlassRecordPaymentButton(
                                accent = cardPalette.accent,
                                secondaryAccent = cardPalette.secondaryAccent,
                                onClick = { paymentDialogSnapshot = snapshot },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("record_payment_${card.id}")
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                GlassRecordPaymentButton(
                                    accent = cardPalette.accent,
                                    secondaryAccent = cardPalette.secondaryAccent,
                                    onClick = { paymentDialogSnapshot = snapshot },
                                    modifier = Modifier.testTag("record_payment_${card.id}")
                                )
                            }
                        }
                    }
                }
            }

            // 6. Payment History Section (accurate count, method, status badge, edit/delete, audit trail)
            item {
                val historyTitle = if (statusFilter == "ALL") {
                    "Payment History (${portfolio.payments.size})"
                } else {
                    "Payment History (${matchingPayments.size} of ${portfolio.payments.size})"
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = historyTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = { showAuditDialog = true },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("open_payment_audit_button")
                    ) {
                        Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Audit Log")
                    }
                }
            }

            if (matchingPayments.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .livelyCardSurface(shape = RoundedCornerShape(18.dp))
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "No payments recorded yet",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Tap Record Payment on any card above to log a manual entry.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            items(displayedPayments, key = { it.id }) { pay ->
                val meta = remember(pay.confirmationRef) { PaymentMetadataCodec.decode(pay.confirmationRef) }
                val isReversed = meta.status == PaymentStatuses.REVERSED
                val badgeColor = paymentStatusBadgeColor(meta.status)
                val formattedPayDate = remember(pay.paymentDate, profile.dateFormatPreference, profile.countryCode) {
                    CountryCurrencyCatalog.formatDateForUser(pay.paymentDate, profile.dateFormatPreference, profile.countryCode)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .livelyCardSurface(shape = RoundedCornerShape(18.dp))
                        .padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = formatBillCardTitle(pay.bankName, pay.cardName),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = buildString {
                                append(formattedPayDate)
                                append(" • ")
                                append(PaymentMethods.displayLabel(meta.method))
                                if (meta.reference.isNotBlank()) {
                                    append(" • ")
                                    append(meta.reference)
                                }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(
                                label = PaymentStatuses.displayLabel(meta.status).uppercase(Locale.US),
                                color = badgeColor
                            )
                            Text(
                                text = pay.paymentType.lowercase(Locale.US).replaceFirstChar { it.uppercase(Locale.US) },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = CardWiseEngine.formatMoney(pay.amount, pay.currency),
                            style = MaterialTheme.typography.titleSmall.asFinancialAmount().copy(
                                textDecoration = if (isReversed) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            color = if (isReversed) MaterialTheme.colorScheme.onSurfaceVariant else EmeraldPrimary
                        )
                    }
                    IconButton(
                        onClick = { editingPayment = pay },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("edit_payment_${pay.id}")
                    ) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = "Edit payment",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (matchingPayments.size > 5) {
                item {
                    OutlinedButton(
                        onClick = { showAllPayments = !showAllPayments },
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
                    ) {
                        Text(
                            if (showAllPayments) "Show Fewer Payments"
                            else "View All ${matchingPayments.size} Payment Records"
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }

        paymentDialogSnapshot?.let { snap ->
            RecordBillPaymentDialog(
                snapshot = snap,
                existingPayments = portfolio.payments,
                onDismiss = { paymentDialogSnapshot = null },
                onConfirmSave = { card, amt, type, ref, date, method, notes, status ->
                    if (onRecordBillPayment != null) {
                        onRecordBillPayment(card, amt, type, ref, date, method, notes, status)
                    } else {
                        onRecordPayment(card, amt, type, ref)
                    }
                    paymentDialogSnapshot = null
                    prefsRefreshTick++
                }
            )
        }

        editingPayment?.let { payment ->
            EditPaymentDialog(
                payment = payment,
                onDismiss = { editingPayment = null },
                onSave = { newStatus, newType, newMethod, newRef, newNotes ->
                    onUpdatePaymentRecord(payment, newStatus, newType, newMethod, newRef, newNotes)
                    editingPayment = null
                    prefsRefreshTick++
                },
                onDelete = {
                    onDeletePaymentRecord(payment)
                    editingPayment = null
                    prefsRefreshTick++
                }
            )
        }

        if (showAuditDialog) {
            val auditEntries = remember(prefsRefreshTick) {
                PaymentPreferencesAndAuditStore.loadAuditTrail(context)
            }
            PaymentAuditTrailDialog(
                entries = auditEntries,
                onDismiss = { showAuditDialog = false }
            )
        }

        if (showReminderSettingsDialog) {
            ReminderSettingsDialog(
                cards = cards,
                initialHour = reminderHour,
                initialMinute = reminderMinute,
                initialDisabledCardIds = disabledReminderCardIds,
                initialCustomAlertDates = customAlertDates,
                onDismiss = { showReminderSettingsDialog = false },
                onApply = { hour, minute, newDisabledIds, newCustomAlertDates ->
                    PaymentPreferencesAndAuditStore.setReminderTime(context, hour, minute)
                    PaymentPreferencesAndAuditStore.setAllCustomAlertDates(context, newCustomAlertDates)
                    cards.forEach { card ->
                        PaymentPreferencesAndAuditStore.setCardReminderEnabled(
                            context = context,
                            cardId = card.id,
                            enabled = card.id !in newDisabledIds
                        )
                    }
                    prefsRefreshTick++
                    onResyncPaymentAlerts()
                    showReminderSettingsDialog = false
                }
            )
        }
    }
}

@Composable
private fun CalendarLegendDot(color: Color, label: String, ink: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = ink,
            maxLines = 1
        )
    }
}

@Composable
private fun BillMetricGlassCell(
    label: String,
    value: String,
    ink: Color,
    subtleInk: Color,
    tint: Color,
    accent: Color,
    modifier: Modifier = Modifier,
    emphasized: Boolean = false,
    valueModifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .livelyInnerGlassSurface(
                shape = RoundedCornerShape(14.dp),
                tintColor = tint,
                accentColor = accent,
                tier = GlassMaterialTier.CLEAR_GLASS
            )
            .padding(horizontal = 11.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = subtleInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = if (emphasized) {
                MaterialTheme.typography.titleSmall.asFinancialAmount()
            } else {
                MaterialTheme.typography.bodyMedium.asFinancialAmount(fontWeight = FontWeight.SemiBold)
            },
            color = ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = valueModifier
        )
    }
}

@Composable
private fun GlassRecordPaymentButton(
    accent: Color,
    secondaryAccent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(44.dp)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        accent.copy(alpha = 0.88f),
                        secondaryAccent.copy(alpha = 0.84f)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.72f),
                        Color.White.copy(alpha = 0.24f),
                        Color.White.copy(alpha = 0.50f)
                    )
                ),
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Record Payment",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
fun RewardsScreen(
    uiState: CardWiseUiState,
    onUpdateCard: (CreditCard) -> Unit,
    onUpdateValuation: (CreditCard, Double, String) -> Unit = { _, _, _ -> },
    onOpenRadar: () -> Unit,
    onSwitchMode: (Boolean) -> Unit,
    listState: LazyListState = rememberLazyListState()
) {
    val style = LocalCardWiseVisualStyle.current
    val portfolio = uiState.portfolio
    val profile = portfolio.profile
    val prefCurrency = profile.effectiveDisplayCurrency
    val fxRates = uiState.fxSnapshot.ratesFromUsd
    val fxRate = profile.usdToInrRate
    val cards = portfolio.cards

    var editingRewardsCard by remember { mutableStateOf<CreditCard?>(null) }

    val separated = remember(cards, prefCurrency, fxRates, fxRate) {
        HomeDashboardEngine.computeSeparatedRewards(cards, prefCurrency, fxRates, fxRate)
    }

    Box(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().testTag("rewards_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (uiState.isDemoMode) {
            item { DemoModeBanner(isDemoMode = true, onSwitchMode = { onSwitchMode(false) }) }
        }

        // Rewards Hero Glass Card (strictly currency-separated: Points | Miles | Cashback)
        item {
            val palette = style.rewardsWidget
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .livelyTintedGlassSurface(
                        palette = palette,
                        shape = RoundedCornerShape(24.dp),
                        tier = GlassMaterialTier.ELEVATED_GLASS
                    )
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Est. Total Rewards Value",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.subtleInk
                        )
                        FinancialAnimatedText(
                            text = GlobalCurrencyFormatter.format(
                                separated.totalEstimatedValueUsd,
                                prefCurrency,
                                profile.numberLocaleTag,
                                profile.countryCode
                            ),
                            style = MaterialTheme.typography.headlineMedium.asFinancialAmount(fontSize = 28.sp),
                            color = palette.ink
                        )
                    }
                    TextButton(
                        onClick = onOpenRadar,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text("Expiration Radar", fontWeight = FontWeight.SemiBold)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val pointsAccent = if (style.isDark) Color(0xFF9D8DF1) else CobaltSecondary
                    val cashbackAccent = if (style.isDark) Color(0xFF34D399) else EmeraldPrimary
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .livelyInnerGlassSurface(
                                shape = RoundedCornerShape(16.dp),
                                tintColor = palette.innerSurface,
                                accentColor = pointsAccent
                            )
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.Stars, contentDescription = null, tint = pointsAccent, modifier = Modifier.size(14.dp))
                            Text("Points", style = MaterialTheme.typography.labelSmall, color = palette.subtleInk)
                        }
                        Text(
                            text = "${CardWiseEngine.formatCompactNumber(separated.pointsTotal)} pts",
                            style = MaterialTheme.typography.labelLarge.asFinancialAmount(),
                            color = palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "~${GlobalCurrencyFormatter.format(separated.pointsEstimatedValueUsd, prefCurrency, profile.numberLocaleTag, profile.countryCode)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.subtleInk
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .livelyInnerGlassSurface(
                                shape = RoundedCornerShape(16.dp),
                                tintColor = palette.innerSurface,
                                accentColor = palette.accent
                            )
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.FlightTakeoff, contentDescription = null, tint = palette.accent, modifier = Modifier.size(14.dp))
                            Text("Miles", style = MaterialTheme.typography.labelSmall, color = palette.subtleInk)
                        }
                        Text(
                            text = "${CardWiseEngine.formatCompactNumber(separated.milesTotal)} mi",
                            style = MaterialTheme.typography.labelLarge.asFinancialAmount(),
                            color = palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "~${GlobalCurrencyFormatter.format(separated.milesEstimatedValueUsd, prefCurrency, profile.numberLocaleTag, profile.countryCode)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.subtleInk
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .livelyInnerGlassSurface(
                                shape = RoundedCornerShape(16.dp),
                                tintColor = palette.innerSurface,
                                accentColor = cashbackAccent
                            )
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.Savings, contentDescription = null, tint = cashbackAccent, modifier = Modifier.size(14.dp))
                            Text("Cashback", style = MaterialTheme.typography.labelSmall, color = palette.subtleInk)
                        }
                        Text(
                            text = GlobalCurrencyFormatter.format(separated.cashbackTotalUsd, prefCurrency, profile.numberLocaleTag, profile.countryCode),
                            style = MaterialTheme.typography.labelLarge.asFinancialAmount(),
                            color = palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${separated.cashbackCards.size} card(s)",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.subtleInk
                        )
                    }
                }

                Text(
                    text = "Valuations are editable estimates — points and miles vary by transfer partner.",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.subtleInk
                )
            }
        }

        items(cards, key = { it.id }) { card ->
            val transferPartners = remember(card.rewardProgram) {
                when {
                    card.rewardProgram.contains("Chase", true) -> "Hyatt, United, Air Canada Aeroplan, British Airways"
                    card.rewardProgram.contains("Amex", true) || card.rewardProgram.contains("Membership", true) -> "ANA, Delta, Air France/KLM, Hilton, Marriott"
                    card.rewardProgram.contains("Hilton", true) -> "Hilton Honors stays, airline transfer partners"
                    card.rewardProgram.contains("Capital One", true) -> "Turkish, Air Canada, Emirates, Wyndham"
                    card.rewardProgram.contains("Citi", true) || card.rewardProgram.contains("ThankYou", true) -> "Choice, JetBlue, Singapore KrisFlyer, Avianca"
                    else -> "Statement credit, gift cards, direct deposit"
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .livelyCardSurface(shape = RoundedCornerShape(22.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = card.rewardProgram.ifBlank { "${card.bankName} Rewards" },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${card.bankName} ${card.cardName} (•••• ${card.lastFourDigits})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { editingRewardsCard = card },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit rewards valuation")
                    }
                }

                val spec = remember(card) { com.example.domain.RewardCalculationEngine.resolveProductSpec(card) }
                val effCents = remember(card, spec) { com.example.domain.RewardCalculationEngine.effectiveValuationCents(card, spec) }
                val effLabel = remember(card, spec) { com.example.domain.RewardCalculationEngine.effectiveValuationLabel(card, spec) }
                val estUsd = remember(card, spec) { com.example.domain.RewardCalculationEngine.estimatedRewardsValueUsd(card, spec) }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Balance", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            com.example.domain.RewardCalculationEngine.formatRewardBalance(card, spec),
                            style = MaterialTheme.typography.titleMedium.asFinancialAmount(fontSize = 17.sp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Est. Value (${GlobalCurrencyFormatter.formatMinorUnitValuation(effCents, card.currency)})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            GlobalCurrencyFormatter.format(estUsd, card.currency, profile.numberLocaleTag, profile.countryCode),
                            style = MaterialTheme.typography.titleSmall.asFinancialAmount(),
                            color = EmeraldPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                        Text("Cashback", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            CardWiseEngine.formatMoney(card.cashbackEarned, card.currency),
                            style = MaterialTheme.typography.titleSmall.asFinancialAmount(fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                Text(
                    text = "$effLabel • Earned YTD: ${CardWiseEngine.formatCompactNumber(card.pointsEarnedYear)} • Redeemed: ${CardWiseEngine.formatCompactNumber(card.pointsRedeemed)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                ) {
                    Text(
                        text = "Partners: $transferPartners",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }

    editingRewardsCard?.let { card ->
        val effCents = com.example.domain.RewardCalculationEngine.effectiveValuationCents(card)
        var ptsStr by remember { mutableStateOf(card.pointsBalance.toString()) }
        var valStr by remember { mutableStateOf(com.example.domain.RewardCalculationEngine.formatCents(effCents)) }
        var cbStr by remember { mutableStateOf(card.cashbackEarned.toString()) }
        var expPts by remember { mutableStateOf(card.pointsExpiringSoon.toString()) }
        var expDate by remember { mutableStateOf(card.pointsExpirationDate) }

        AlertDialog(
            onDismissRequest = { editingRewardsCard = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier.padding(horizontal = 24.dp),
            title = { Text("Update Rewards: ${card.cardName}") },
            text = {
                AnimatedModalBody {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = ptsStr,
                            onValueChange = { ptsStr = it.filter { c -> c.isDigit() } },
                            label = { Text("Current Points / Miles") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = valStr,
                            onValueChange = { valStr = it },
                            label = { Text("Custom Valuation (minor units / pt in ${card.currency})") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = cbStr,
                            onValueChange = { cbStr = it },
                            label = { Text("Cashback Earned (${card.currency})") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = expPts,
                            onValueChange = { expPts = it.filter { c -> c.isDigit() } },
                            label = { Text("Points Expiring Soon") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = expDate,
                            onValueChange = { expDate = it },
                            label = { Text("Expiration Date (YYYY-MM-DD)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val newCents = valStr.toDoubleOrNull()?.coerceIn(0.0, 25.0) ?: effCents
                    val updatedCard = card.copy(
                        pointsBalance = ptsStr.toLongOrNull() ?: card.pointsBalance,
                        pointValueCents = newCents,
                        cashbackEarned = cbStr.toDoubleOrNull()?.coerceAtLeast(0.0) ?: card.cashbackEarned,
                        pointsExpiringSoon = expPts.toLongOrNull() ?: card.pointsExpiringSoon,
                        pointsExpirationDate = expDate.trim()
                    )
                    onUpdateCard(updatedCard)
                    onUpdateValuation(updatedCard, newCents, "Custom Valuation (${GlobalCurrencyFormatter.formatMinorUnitValuation(newCents, card.currency)})")
                    editingRewardsCard = null
                }) { Text("Save") }
            },
            dismissButton = {
                OutlinedButton(onClick = { editingRewardsCard = null }) { Text("Cancel") }
            }
        )
    }
    }
}
