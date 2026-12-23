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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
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

private fun formatBillCardTitle(bankName: String, cardName: String): String {
    val bank = bankName.trim()
    val name = cardName.trim()
    if (bank.isEmpty()) return name
    if (name.isEmpty()) return bank
    return if (name.startsWith(bank, ignoreCase = true)) name else "$bank $name"
}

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
    var selectedCalendarDay by remember { mutableStateOf<Int?>(null) }
    val reducedMotion = com.example.ui.theme.rememberPrefersReducedMotion()

    val (totalStatement, totalMinDue, totalClearAll, overdueTotal) = remember(cards, prefCurrency, fxRates, fxRate) {
        var stmt = 0.0
        var minDue = 0.0
        var clearAll = 0.0
        var overdue = 0.0
        cards.forEach { card ->
            val convStmt = GlobalCurrencyFormatter.convert(card.statementBalance, card.currency, prefCurrency, fxRates, fxRate)
            stmt += convStmt
            if (card.paymentStatus != "PAID") {
                clearAll += convStmt
                minDue += GlobalCurrencyFormatter.convert(card.minimumPaymentDue, card.currency, prefCurrency, fxRates, fxRate)
            }
            if (card.paymentStatus == "OVERDUE") {
                overdue += convStmt
            }
        }
        listOf(stmt, minDue, clearAll, overdue)
    }

    val filteredCards = remember(cards, statusFilter) {
        cards.filter { statusFilter == "ALL" || it.paymentStatus == statusFilter }
            .sortedBy { it.paymentDueDate }
    }
    val recentPayments = remember(portfolio.payments) {
        portfolio.payments.sortedByDescending { it.paymentDate }.take(10)
    }
    val calendarDays = remember { (1..31).toList() }
    val statusFilters = remember { listOf("ALL", "OVERDUE", "DUE_SOON", "PENDING", "PARTIALLY_PAID", "PAID") }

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
                        title = "Unpaid Balance",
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
                        title = "Statement Total",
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

        // Monthly Payment Calendar Strip (Days 1..31 with compact symmetrical Liquid Glass cells)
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
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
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
                                .size(28.dp)
                                .livelyInnerGlassSurface(
                                    shape = RoundedCornerShape(9.dp),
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
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Text(
                            text = "Monthly Payment Calendar",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = calPalette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable(onClick = onGenerateReminders),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        Box(
                            modifier = Modifier
                                .height(28.dp)
                                .livelyInnerGlassSurface(
                                    shape = RoundedCornerShape(50),
                                    tintColor = calPalette.accent.copy(alpha = if (style.isDark) 0.22f else 0.12f),
                                    accentColor = calPalette.accent,
                                    tier = GlassMaterialTier.CLEAR_GLASS
                                )
                                .padding(horizontal = 11.dp),
                            contentAlignment = Alignment.Center
                        ) {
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

                val dueDayMap = remember(cards) { cards.groupBy { it.paymentDueDay } }
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy((-4).dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    items(calendarDays, key = { it }) { day ->
                        val dueCards = dueDayMap[day].orEmpty()
                        val hasOverdue = dueCards.any { it.paymentStatus == "OVERDUE" }
                        val hasDue = dueCards.isNotEmpty()
                        val isSelected = selectedCalendarDay == day
                        val badgeColor = when {
                            hasOverdue -> CrimsonError
                            hasDue -> EmeraldPrimary
                            else -> Color.Transparent
                        }
                        val activeAccent = when {
                            hasDue -> badgeColor
                            else -> calPalette.accent
                        }
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .semantics {
                                    this.selected = isSelected
                                    this.contentDescription = if (hasDue) {
                                        "Day $day, ${dueCards.size} payment${if (dueCards.size == 1) "" else "s"} due"
                                    } else {
                                        "Day $day, no payments due"
                                    }
                                }
                                .clickable {
                                    selectedCalendarDay = if (isSelected) null else day
                                }
                                .testTag("calendar_day_$day"),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                modifier = Modifier
                                    .width(36.dp)
                                    .height(42.dp)
                                    .livelyInnerGlassSurface(
                                        shape = RoundedCornerShape(10.dp),
                                        tintColor = when {
                                            isSelected -> activeAccent.copy(alpha = if (style.isDark) 0.42f else 0.28f)
                                            hasDue -> badgeColor.copy(alpha = if (style.isDark) 0.24f else 0.16f)
                                            else -> calPalette.innerSurface
                                        },
                                        accentColor = if (isSelected || hasDue) activeAccent else calPalette.accent,
                                        tier = if (isSelected) GlassMaterialTier.ELEVATED_GLASS else GlassMaterialTier.CLEAR_GLASS
                                    )
                                    .then(
                                        if (isSelected) {
                                            Modifier.border(1.4.dp, activeAccent, RoundedCornerShape(10.dp))
                                        } else {
                                            Modifier
                                        }
                                    ),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "$day",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = DisplayFontFamily,
                                        fontSize = 12.sp,
                                        lineHeight = 13.sp,
                                        letterSpacing = 0.sp,
                                        fontWeight = if (isSelected || hasDue) FontWeight.Bold else FontWeight.Medium,
                                        fontFeatureSettings = "tnum",
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    textAlign = TextAlign.Center,
                                    color = when {
                                        isSelected -> activeAccent
                                        hasDue -> badgeColor
                                        else -> calPalette.ink.copy(alpha = 0.78f)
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
                                                isSelected -> activeAccent.copy(alpha = 0.70f)
                                                else -> Color.Transparent
                                            }
                                        )
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = selectedCalendarDay != null,
                    enter = com.example.ui.theme.CardWiseMotion.accordionEnter(reducedMotion),
                    exit = com.example.ui.theme.CardWiseMotion.accordionExit(reducedMotion)
                ) {
                    val activeDay = selectedCalendarDay ?: return@AnimatedVisibility
                    val dayCards = dueDayMap[activeDay].orEmpty()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                            .livelyInnerGlassSurface(
                                shape = RoundedCornerShape(14.dp),
                                tintColor = calPalette.innerSurface,
                                accentColor = if (dayCards.any { it.paymentStatus == "OVERDUE" }) CrimsonError else calPalette.accent,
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
                                text = if (dayCards.isEmpty()) {
                                    "Day $activeDay • No payments due"
                                } else {
                                    "Day $activeDay • ${dayCards.size} due"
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
                        dayCards.forEach { card ->
                            val statusTone = when (card.paymentStatus) {
                                "OVERDUE" -> CrimsonError
                                "PAID" -> EmeraldPrimary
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
                                        text = formatBillCardTitle(card.bankName, card.cardName),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = calPalette.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${CardWiseEngine.formatMoney(card.statementBalance, card.currency)} • ${card.paymentStatus.replace("_", " ")}",
                                        style = MaterialTheme.typography.labelSmall.asFinancialAmount(),
                                        color = calPalette.subtleInk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable { paymentDialogCard = card },
                                    contentAlignment = Alignment.CenterEnd
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .height(26.dp)
                                            .livelyInnerGlassSurface(
                                                shape = RoundedCornerShape(50),
                                                tintColor = statusTone.copy(alpha = if (style.isDark) 0.28f else 0.14f),
                                                accentColor = statusTone,
                                                tier = GlassMaterialTier.CLEAR_GLASS
                                            )
                                            .padding(horizontal = 10.dp),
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

                Spacer(Modifier.height(6.dp))

                Text(
                    text = "Manual payment tracking only — CardWise never initiates bank transfers automatically.",
                    style = MaterialTheme.typography.bodySmall,
                    color = calPalette.subtleInk
                )
            }
        }

        // Phone Payment Alerts status & quick test
        item {
            val alertsPalette = if (hasNotificationPermission) style.totalLimitWidget else style.upcomingPaymentsWidget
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
                        if (!stackAction) {
                            val btnAccent = if (hasNotificationPermission) alertsPalette.accent else MaterialTheme.colorScheme.primary
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable(onClick = if (hasNotificationPermission) onSendTestNotification else onEnableNotifications)
                                    .testTag(if (hasNotificationPermission) "bills_test_alert_button" else "bills_enable_alerts_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .height(38.dp)
                                        .livelyInnerGlassSurface(
                                            shape = RoundedCornerShape(12.dp),
                                            tintColor = btnAccent.copy(alpha = if (style.isDark) 0.24f else 0.14f),
                                            accentColor = btnAccent,
                                            tier = GlassMaterialTier.CLEAR_GLASS
                                        )
                                        .padding(horizontal = 14.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (hasNotificationPermission) "Test Alert" else "Enable",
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

                    if (stackAction) {
                        val btnAccent = if (hasNotificationPermission) alertsPalette.accent else MaterialTheme.colorScheme.primary
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clickable(onClick = if (hasNotificationPermission) onSendTestNotification else onEnableNotifications)
                                .testTag(if (hasNotificationPermission) "bills_test_alert_button" else "bills_enable_alerts_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(40.dp)
                                    .livelyInnerGlassSurface(
                                        shape = RoundedCornerShape(13.dp),
                                        tintColor = btnAccent.copy(alpha = if (style.isDark) 0.24f else 0.15f),
                                        accentColor = btnAccent,
                                        tier = GlassMaterialTier.CLEAR_GLASS
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (hasNotificationPermission) "Test Alert" else "Enable Alerts",
                                    style = MaterialTheme.typography.labelLarge,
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
        }

        // Status filter pills (compact Liquid Glass)
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(statusFilters, key = { it }) { status ->
                    CardWiseFilterPill(
                        label = status.replace("_", " "),
                        selected = statusFilter == status,
                        onClick = { statusFilter = status },
                        compact = true
                    )
                }
            }
        }

        // Card Bill Items (Rewards Snapshot-style tinted Liquid Glass + inner metric wells)
        items(filteredCards, key = { it.id }) { card ->
            val cardPalette = when (card.paymentStatus) {
                "PAID" -> style.totalLimitWidget
                "OVERDUE" -> style.rewardsWidget
                "DUE_SOON" -> style.upcomingPaymentsWidget
                "PARTIALLY_PAID" -> style.annualFeesWidget
                else -> style.spendingWidget
            }
            val formattedDue = if (card.paymentDueDate.isNotBlank()) {
                CountryCurrencyCatalog.formatDateForUser(card.paymentDueDate, profile.dateFormatPreference, profile.countryCode)
            } else "Day ${card.paymentDueDay}"
            val displayCardTitle = formatBillCardTitle(card.bankName, card.cardName)

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val twoColLayout = maxWidth < 420.dp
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
                    verticalArrangement = Arrangement.spacedBy(12.dp)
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
                                text = "•••• ${card.lastFourDigits} • Due $formattedDue (${card.currency})",
                                style = MaterialTheme.typography.bodySmall,
                                color = cardPalette.subtleInk,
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
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                BillMetricGlassCell(
                                    label = "Statement Bal",
                                    value = CardWiseEngine.formatMoney(card.statementBalance, card.currency),
                                    ink = cardPalette.ink,
                                    subtleInk = cardPalette.subtleInk,
                                    tint = cardPalette.innerSurface,
                                    accent = cardPalette.accent,
                                    emphasized = true,
                                    valueModifier = Modifier.testTag("bill_statement_bal_${card.id}"),
                                    modifier = Modifier.weight(1f).fillMaxHeight()
                                )
                                BillMetricGlassCell(
                                    label = "Min Due",
                                    value = CardWiseEngine.formatMoney(card.minimumPaymentDue, card.currency),
                                    ink = cardPalette.ink,
                                    subtleInk = cardPalette.subtleInk,
                                    tint = cardPalette.innerSurface,
                                    accent = cardPalette.accent,
                                    valueModifier = Modifier.testTag("bill_min_due_${card.id}"),
                                    modifier = Modifier.weight(1f).fillMaxHeight()
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                BillMetricGlassCell(
                                    label = "Last Paid",
                                    value = if (card.lastPaymentAmount > 0) CardWiseEngine.formatMoney(card.lastPaymentAmount, card.currency) else "—",
                                    ink = cardPalette.ink,
                                    subtleInk = cardPalette.subtleInk,
                                    tint = cardPalette.innerSurface,
                                    accent = cardPalette.accent,
                                    valueModifier = Modifier.testTag("bill_last_paid_${card.id}"),
                                    modifier = Modifier.weight(1f).fillMaxHeight()
                                )
                                BillMetricGlassCell(
                                    label = "Due Date",
                                    value = formattedDue,
                                    ink = cardPalette.ink,
                                    subtleInk = cardPalette.subtleInk,
                                    tint = cardPalette.innerSurface,
                                    accent = cardPalette.accent,
                                    modifier = Modifier.weight(1f).fillMaxHeight()
                                )
                            }
                        }
                        GlassRecordPaymentButton(
                            accent = cardPalette.accent,
                            secondaryAccent = cardPalette.secondaryAccent,
                            onClick = { paymentDialogCard = card },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("record_payment_${card.id}")
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BillMetricGlassCell(
                                label = "Statement Bal",
                                value = CardWiseEngine.formatMoney(card.statementBalance, card.currency),
                                ink = cardPalette.ink,
                                subtleInk = cardPalette.subtleInk,
                                tint = cardPalette.innerSurface,
                                accent = cardPalette.accent,
                                emphasized = true,
                                valueModifier = Modifier.testTag("bill_statement_bal_${card.id}"),
                                modifier = Modifier.weight(1f).fillMaxHeight()
                            )
                            BillMetricGlassCell(
                                label = "Min Due",
                                value = CardWiseEngine.formatMoney(card.minimumPaymentDue, card.currency),
                                ink = cardPalette.ink,
                                subtleInk = cardPalette.subtleInk,
                                tint = cardPalette.innerSurface,
                                accent = cardPalette.accent,
                                valueModifier = Modifier.testTag("bill_min_due_${card.id}"),
                                modifier = Modifier.weight(1f).fillMaxHeight()
                            )
                            BillMetricGlassCell(
                                label = "Last Paid",
                                value = if (card.lastPaymentAmount > 0) CardWiseEngine.formatMoney(card.lastPaymentAmount, card.currency) else "—",
                                ink = cardPalette.ink,
                                subtleInk = cardPalette.subtleInk,
                                tint = cardPalette.innerSurface,
                                accent = cardPalette.accent,
                                valueModifier = Modifier.testTag("bill_last_paid_${card.id}"),
                                modifier = Modifier.weight(1f).fillMaxHeight()
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            GlassRecordPaymentButton(
                                accent = cardPalette.accent,
                                secondaryAccent = cardPalette.secondaryAccent,
                                onClick = { paymentDialogCard = card },
                                modifier = Modifier.testTag("record_payment_${card.id}")
                            )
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
        items(recentPayments, key = { it.id }) { pay ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .livelyCardSurface(shape = RoundedCornerShape(18.dp))
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = formatBillCardTitle(pay.bankName, pay.cardName),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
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
