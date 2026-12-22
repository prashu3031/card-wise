package com.example.ui.screens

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
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.domain.CardWiseEngine
import com.example.domain.CountryCurrencyCatalog
import com.example.domain.GlobalCurrencyFormatter
import com.example.domain.HomeDashboardEngine
import com.example.model.CreditCard
import com.example.ui.components.CardWiseFilterPill
import com.example.ui.components.DemoModeBanner
import com.example.ui.components.KpiMetricTile
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.paymentStatusColor
import com.example.ui.theme.AmberBright
import com.example.ui.theme.AnimatedModalBody
import com.example.ui.theme.CobaltSecondary
import com.example.ui.theme.CrimsonError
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

@Composable
fun BillsScreen(
    uiState: CardWiseUiState,
    hasNotificationPermission: Boolean,
    onEnableNotifications: () -> Unit,
    onSendTestNotification: () -> Unit,
    onRecordPayment: (CreditCard, Double, String, String) -> Unit,
    onGenerateReminders: () -> Unit,
    onOpenNotifications: () -> Unit,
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

    var statusFilter by remember { mutableStateOf("ALL") }
    var paymentDialogCard by remember { mutableStateOf<CreditCard?>(null) }

    val totalStatement = cards.sumOf { GlobalCurrencyFormatter.convert(it.statementBalance, it.currency, prefCurrency, fxRates, fxRate) }
    val totalMinDue = cards.filter { it.paymentStatus != "PAID" }
        .sumOf { GlobalCurrencyFormatter.convert(it.minimumPaymentDue, it.currency, prefCurrency, fxRates, fxRate) }
    val totalClearAll = cards.filter { it.paymentStatus != "PAID" }
        .sumOf { GlobalCurrencyFormatter.convert(it.statementBalance, it.currency, prefCurrency, fxRates, fxRate) }
    val overdueTotal = cards.filter { it.paymentStatus == "OVERDUE" }
        .sumOf { GlobalCurrencyFormatter.convert(it.statementBalance, it.currency, prefCurrency, fxRates, fxRate) }

    val filteredCards = remember(cards, statusFilter) {
        cards.filter { statusFilter == "ALL" || it.paymentStatus == statusFilter }
            .sortedBy { it.paymentDueDate }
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

        // Bill KPIs
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max)
                ) {
                    KpiMetricTile(
                        title = "Clear All Statements",
                        value = CardWiseEngine.formatMoney(totalClearAll, prefCurrency),
                        subtitle = "Unpaid cycle total",
                        icon = Icons.Default.Payments,
                        accentColor = CobaltSecondary,
                        widgetPalette = style.spendingWidget,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    KpiMetricTile(
                        title = "Total Min Due",
                        value = CardWiseEngine.formatMoney(totalMinDue, prefCurrency),
                        subtitle = "Across unpaid cards",
                        icon = Icons.Default.AccountBalance,
                        accentColor = AmberBright,
                        widgetPalette = style.upcomingPaymentsWidget,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max)
                ) {
                    KpiMetricTile(
                        title = "Overdue Balance",
                        value = CardWiseEngine.formatMoney(overdueTotal, prefCurrency),
                        subtitle = "${cards.count { it.paymentStatus == "OVERDUE" }} card(s) overdue",
                        icon = Icons.Default.NotificationsActive,
                        accentColor = if (overdueTotal > 0) CrimsonError else EmeraldPrimary,
                        widgetPalette = if (overdueTotal > 0) style.rewardsWidget else style.totalLimitWidget,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    KpiMetricTile(
                        title = "Total Statement Bal",
                        value = CardWiseEngine.formatMoney(totalStatement, prefCurrency),
                        subtitle = "${cards.count { it.paymentStatus == "PAID" }} paid",
                        icon = Icons.Default.CheckCircle,
                        accentColor = EmeraldPrimary,
                        widgetPalette = style.availableCreditWidget,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
            }
        }

        // Monthly Payment Calendar Strip (Days 1..31 with due date highlights)
        item {
            val calPalette = style.upcomingPaymentsWidget
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .livelyTintedGlassSurface(palette = calPalette, shape = RoundedCornerShape(22.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = calPalette.accent)
                        Text(
                            "Monthly Payment Calendar",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = calPalette.ink
                        )
                    }
                    TextButton(onClick = onGenerateReminders, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Text("Sync Reminders")
                    }
                }

                val dueDayMap = remember(cards) { cards.groupBy { it.paymentDueDay } }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items((1..31).toList()) { day ->
                        val dueCards = dueDayMap[day].orEmpty()
                        val hasOverdue = dueCards.any { it.paymentStatus == "OVERDUE" }
                        val hasDue = dueCards.isNotEmpty()
                        val badgeColor = when {
                            hasOverdue -> CrimsonError
                            hasDue -> EmeraldPrimary
                            else -> Color.Transparent
                        }
                        Column(
                            modifier = Modifier
                                .width(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (hasDue) badgeColor.copy(alpha = 0.16f)
                                    else calPalette.innerSurface
                                )
                                .border(
                                    1.dp,
                                    if (hasDue) badgeColor else Color.Transparent,
                                    RoundedCornerShape(12.dp)
                                )
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "$day",
                                fontFamily = MonoFontFamily,
                                fontWeight = if (hasDue) FontWeight.Bold else FontWeight.Normal,
                                color = if (hasDue) badgeColor else calPalette.subtleInk
                            )
                            if (hasDue) {
                                Spacer(Modifier.height(3.dp))
                                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(badgeColor))
                            }
                        }
                    }
                }

                Text(
                    text = "Manual payment tracking only — CardWise never initiates bank transfers automatically.",
                    style = MaterialTheme.typography.bodySmall,
                    color = calPalette.subtleInk
                )
            }
        }

        // Phone Payment Alerts status & quick test
        item {
            val statusSubtitle = when {
                !hasNotificationPermission ->
                    "Allow notifications for 9:00 AM alerts (${portfolio.profile.reminderDaysCsv} days before due)."
                uiState.scheduledAlarmCount > 0 ->
                    "${uiState.scheduledAlarmCount} alert(s) scheduled • Next: ${uiState.nextScheduledAlarmLabel ?: "Upcoming cycle"}"
                else ->
                    "Enabled for ${portfolio.profile.reminderDaysCsv} days before due at 9:00 AM."
            }
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val stackAction = maxWidth < 400.dp
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .livelyCardSurface(shape = RoundedCornerShape(20.dp))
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
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    (if (hasNotificationPermission) EmeraldPrimary else AmberBright)
                                        .copy(alpha = if (style.isDark) 0.22f else 0.14f)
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
                            verticalArrangement = Arrangement.spacedBy(4.dp)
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
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (!stackAction) {
                            if (!hasNotificationPermission) {
                                Button(
                                    onClick = onEnableNotifications,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("bills_enable_alerts_button")
                                ) {
                                    Text("Enable", maxLines = 1, softWrap = false)
                                }
                            } else {
                                OutlinedButton(
                                    onClick = onSendTestNotification,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("bills_test_alert_button")
                                ) {
                                    Text("Test Alert", maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }

                    if (stackAction) {
                        if (!hasNotificationPermission) {
                            Button(
                                onClick = onEnableNotifications,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("bills_enable_alerts_button")
                            ) {
                                Text("Enable Alerts", maxLines = 1, softWrap = false)
                            }
                        } else {
                            OutlinedButton(
                                onClick = onSendTestNotification,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("bills_test_alert_button")
                            ) {
                                Text("Test Alert", maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
        }

        // Status filter pills
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("ALL", "OVERDUE", "DUE_SOON", "PENDING", "PARTIALLY_PAID", "PAID")) { status ->
                    CardWiseFilterPill(
                        label = status.replace("_", " "),
                        selected = statusFilter == status,
                        onClick = { statusFilter = status }
                    )
                }
            }
        }

        // Card Bill Items
        items(filteredCards, key = { it.id }) { card ->
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val twoColLayout = maxWidth < 420.dp
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .livelyCardSurface(shape = RoundedCornerShape(20.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${card.bankName} ${card.cardName}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val formattedDue = if (card.paymentDueDate.isNotBlank()) {
                                CountryCurrencyCatalog.formatDateForUser(card.paymentDueDate, profile.dateFormatPreference, profile.countryCode)
                            } else "Day ${card.paymentDueDay}"
                            Text(
                                text = "•••• ${card.lastFourDigits} • Due $formattedDue (${card.currency})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        StatusPill(
                            label = card.paymentStatus.replace("_", " "),
                            color = paymentStatusColor(card.paymentStatus),
                            modifier = Modifier.testTag("bill_status_badge_${card.id}")
                        )
                    }

                    if (twoColLayout) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Statement Bal",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = CardWiseEngine.formatMoney(card.statementBalance, card.currency),
                                        style = MaterialTheme.typography.titleSmall.asFinancialAmount(),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.testTag("bill_statement_bal_${card.id}")
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "Min Due",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = CardWiseEngine.formatMoney(card.minimumPaymentDue, card.currency),
                                        style = MaterialTheme.typography.bodyMedium.asFinancialAmount(fontWeight = FontWeight.Medium),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.testTag("bill_min_due_${card.id}")
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Last Paid",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (card.lastPaymentAmount > 0) CardWiseEngine.formatMoney(card.lastPaymentAmount, card.currency) else "—",
                                        style = MaterialTheme.typography.bodyMedium.asFinancialAmount(fontWeight = FontWeight.Medium),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.testTag("bill_last_paid_${card.id}")
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "Due Date",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = card.paymentDueDate.ifBlank { "Day ${card.paymentDueDay}" },
                                        style = MaterialTheme.typography.bodyMedium.asFinancialAmount(fontWeight = FontWeight.Medium),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        Button(
                            onClick = { paymentDialogCard = card },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("record_payment_${card.id}")
                        ) {
                            Text("Record Payment", maxLines = 1, softWrap = false)
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Statement Bal", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    CardWiseEngine.formatMoney(card.statementBalance, card.currency),
                                    style = MaterialTheme.typography.titleSmall.asFinancialAmount(),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("bill_statement_bal_${card.id}")
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Min Due", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    CardWiseEngine.formatMoney(card.minimumPaymentDue, card.currency),
                                    style = MaterialTheme.typography.bodyMedium.asFinancialAmount(fontWeight = FontWeight.Medium),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("bill_min_due_${card.id}")
                                )
                            }
                            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                                Text("Last Paid", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    if (card.lastPaymentAmount > 0) CardWiseEngine.formatMoney(card.lastPaymentAmount, card.currency) else "—",
                                    style = MaterialTheme.typography.bodyMedium.asFinancialAmount(fontWeight = FontWeight.Medium),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("bill_last_paid_${card.id}")
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Button(
                                onClick = { paymentDialogCard = card },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("record_payment_${card.id}")
                            ) {
                                Text("Record Payment", maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
        }

        // Payment History Section
        item {
            SectionHeader(
                title = "Payment History (${portfolio.payments.size})",
                actionLabel = "Reminders",
                onActionClick = onOpenNotifications
            )
        }
        items(portfolio.payments.sortedByDescending { it.paymentDate }.take(10), key = { it.id }) { pay ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .livelyCardSurface(shape = RoundedCornerShape(16.dp))
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("${pay.bankName} ${pay.cardName}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "${pay.paymentDate} • ${pay.paymentType} • Ref: ${pay.confirmationRef.ifBlank { "Manual" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    CardWiseEngine.formatMoney(pay.amount, pay.currency),
                    style = MaterialTheme.typography.titleSmall.asFinancialAmount(),
                    color = EmeraldPrimary
                )
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }

    paymentDialogCard?.let { card ->
        RecordPaymentDialog(
            card = card,
            onDismiss = { paymentDialogCard = null },
            onConfirm = { amount, type, ref ->
                onRecordPayment(card, amount, type, ref)
                paymentDialogCard = null
            }
        )
    }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecordPaymentDialog(
    card: CreditCard,
    onDismiss: () -> Unit,
    onConfirm: (Double, String, String) -> Unit
) {
    var paymentType by remember { mutableStateOf("FULL") }
    var amountStr by remember { mutableStateOf(card.statementBalance.toString()) }
    var refStr by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.padding(horizontal = 24.dp),
        title = { Text("Record Payment: ${card.cardName}") },
        text = {
            AnimatedModalBody {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Log a payment you completed through your bank. This updates balances and stops payment reminders.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("FULL", "MINIMUM", "PARTIAL").forEach { type ->
                            FilterChip(
                                selected = paymentType == type,
                                onClick = {
                                    paymentType = type
                                    amountStr = when (type) {
                                        "FULL" -> card.statementBalance.toString()
                                        "MINIMUM" -> card.minimumPaymentDue.toString()
                                        else -> (card.statementBalance / 2.0).toString()
                                    }
                                },
                                label = { Text(type) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = amountStr,
                        onValueChange = { amountStr = it },
                        label = { Text("Amount (${card.currency})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("payment_amount_input")
                    )
                    OutlinedTextField(
                        value = refStr,
                        onValueChange = { refStr = it },
                        label = { Text("Confirmation Ref (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountStr.toDoubleOrNull() ?: 0.0
                    if (amt > 0.0) onConfirm(amt, paymentType, refStr.trim())
                },
                modifier = Modifier.testTag("confirm_payment_button")
            ) {
                Text("Save Payment")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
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
