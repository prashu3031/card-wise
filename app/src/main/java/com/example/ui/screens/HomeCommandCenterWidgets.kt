package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.CardWiseEngine
import com.example.domain.CountryCurrencyCatalog
import com.example.domain.GlobalCurrencyFormatter
import com.example.domain.HomeAiInsight
import com.example.domain.HomeDashboardEngine
import com.example.domain.HomeFinancialHealthSummary
import com.example.domain.HomeInsightSeverity
import com.example.domain.HomeRewardsBreakdown
import com.example.model.CardCategories
import com.example.model.CardTransaction
import com.example.model.CardTransactionTypes
import com.example.model.CardWiseDestination
import com.example.ui.components.CategoryIconBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.paymentStatusColor
import com.example.ui.theme.AmberBright
import com.example.ui.theme.CardWiseMotion
import com.example.ui.theme.CobaltSecondary
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.FinancialAnimatedText
import com.example.ui.theme.GlassMaterialTier
import com.example.ui.theme.LocalCardWiseVisualStyle
import com.example.ui.theme.asFinancialAmount
import com.example.ui.theme.livelyCardSurface
import com.example.ui.theme.livelyInnerGlassSurface
import com.example.ui.theme.livelyTintedGlassSurface
import com.example.ui.theme.pressableGlassScale
import com.example.ui.theme.rememberPrefersReducedMotion

@Composable
internal fun HomeCompactFinancialOverview(
    health: HomeFinancialHealthSummary,
    hideBalances: Boolean,
    expanded: Boolean,
    onTogglePrivacy: () -> Unit,
    onOpenCards: () -> Unit,
    onOpenCreditHealth: () -> Unit,
    maskableMoney: (Double) -> String
) {
    val style = LocalCardWiseVisualStyle.current
    val palette = style.availableCreditWidget
    val reducedMotion = rememberPrefersReducedMotion()
    val utilPct = health.overallUtilizationPercent.coerceIn(0.0, 100.0)
    val animatedUtil by animateFloatAsState(
        targetValue = (utilPct / 100.0).toFloat().coerceIn(0f, 1f),
        animationSpec = tween(
            durationMillis = CardWiseMotion.duration(CardWiseMotion.ChartMs, reducedMotion),
            easing = CardWiseMotion.GentleDecelEasing
        ),
        label = "home_util_bar"
    )
    val utilTone = when {
        utilPct >= 50.0 -> CrimsonError
        utilPct >= 30.0 -> AmberBright
        else -> EmeraldPrimary
    }

    val heroGlassPalette = remember(palette, style.isDark) {
        if (style.isDark) {
            palette
        } else {
            palette.copy(
                gradient = listOf(
                    Color(0xEBFFFFFF),
                    Color(0xC2CBE4FF),
                    Color(0xD8DFF1FF)
                ),
                borderColors = listOf(
                    Color.White,
                    Color(0xE67DD3FC),
                    Color(0xD993C5FD),
                    Color(0xFAFFFFFF)
                ),
                innerSurface = Color(0xBDFFFFFF),
                shadowColor = palette.accent.copy(alpha = 0.20f)
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .livelyTintedGlassSurface(
                palette = heroGlassPalette,
                shape = RoundedCornerShape(24.dp),
                borderWidth = 1.35.dp,
                tier = GlassMaterialTier.ELEVATED_GLASS
            )
            .padding(16.dp)
            .testTag("home_credit_summary_panel"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Outstanding Balance
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onOpenCards)
                    .testTag("overview_outstanding_balance"),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Outstanding Balance",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = heroGlassPalette.subtleInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                FinancialAnimatedText(
                    text = maskableMoney(health.totalBalance),
                    style = MaterialTheme.typography.headlineLarge.asFinancialAmount(
                        fontSize = if (expanded) 32.sp else 29.sp
                    ),
                    color = heroGlassPalette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Across all credit cards",
                    style = MaterialTheme.typography.labelSmall,
                    color = heroGlassPalette.subtleInk.copy(alpha = 0.88f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onTogglePrivacy)
                    .testTag("toggle_privacy_balance"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .livelyInnerGlassSurface(
                            shape = CircleShape,
                            tintColor = heroGlassPalette.accent.copy(alpha = if (style.isDark) 0.24f else 0.14f),
                            accentColor = heroGlassPalette.accent,
                            tier = GlassMaterialTier.CLEAR_GLASS
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (hideBalances) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = if (hideBalances) "Show financial amounts" else "Hide financial amounts",
                        tint = heroGlassPalette.accent,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }

        // 2. Credit Utilization nested glass well
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .livelyInnerGlassSurface(
                    shape = RoundedCornerShape(16.dp),
                    tintColor = heroGlassPalette.innerSurface,
                    accentColor = utilTone,
                    tier = GlassMaterialTier.FROSTED_GLASS
                )
                .clickable(onClick = onOpenCreditHealth)
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .testTag("overview_credit_utilization"),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Credit Utilization",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = heroGlassPalette.ink.copy(alpha = 0.84f),
                    maxLines = 1
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(utilTone.copy(alpha = if (style.isDark) 0.24f else 0.14f))
                        .border(0.8.dp, utilTone.copy(alpha = 0.34f), RoundedCornerShape(50))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${"%.1f".format(utilPct)}%",
                        style = MaterialTheme.typography.labelSmall.asFinancialAmount(),
                        color = utilTone,
                        maxLines = 1
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(50))
                    .background(heroGlassPalette.ink.copy(alpha = if (style.isDark) 0.22f else 0.10f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedUtil.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(utilTone.copy(alpha = 0.85f), utilTone)
                            )
                        )
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${maskableMoney(health.totalBalance)} used",
                    style = MaterialTheme.typography.labelSmall.asFinancialAmount(),
                    color = heroGlassPalette.subtleInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("overview_utilized_amount")
                )
                Text(
                    text = "${maskableMoney(health.totalLimit)} limit",
                    style = MaterialTheme.typography.labelSmall.asFinancialAmount(),
                    color = heroGlassPalette.subtleInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("overview_total_limit")
                )
            }
        }
    }
}

@Composable
internal fun HomeUpcomingPaymentsCompact(
    health: HomeFinancialHealthSummary,
    todayIso: String,
    expandedByDefault: Boolean,
    hideBalances: Boolean,
    dateFormatPreference: String,
    homeCountryCode: String,
    numberLocaleTag: String,
    onOpenBills: () -> Unit
) {
    val palette = LocalCardWiseVisualStyle.current.upcomingPaymentsWidget
    var showAll by remember(expandedByDefault) { mutableStateOf(expandedByDefault) }
    val allUpcoming = health.upcomingPayments
    if (allUpcoming.isEmpty()) return

    val visibleItems = if (showAll) allUpcoming else allUpcoming.take(2)
    val hiddenCount = (allUpcoming.size - 2).coerceAtLeast(0)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(
            title = "Upcoming Payments",
            actionLabel = "View All",
            onActionClick = onOpenBills
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .livelyTintedGlassSurface(palette = palette, shape = RoundedCornerShape(22.dp))
                .padding(14.dp)
                .testTag("upcoming_payments_card"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            visibleItems.forEachIndexed { idx, card ->
                val daysUntil = HomeDashboardEngine.daysBetween(todayIso, card.paymentDueDate)
                val isOverdue = card.paymentStatus.equals("OVERDUE", ignoreCase = true) || (daysUntil != null && daysUntil < 0)
                val isDueSoon = !isOverdue && daysUntil != null && daysUntil in 0..5
                val accent = when {
                    isOverdue -> CrimsonError
                    isDueSoon -> AmberBright
                    else -> paymentStatusColor(card.paymentStatus)
                }
                val dueFormatted = if (card.paymentDueDate.isBlank()) "N/A"
                else CountryCurrencyCatalog.formatDateForUser(card.paymentDueDate, dateFormatPreference, homeCountryCode)
                val minLabel = if (hideBalances) GlobalCurrencyFormatter.maskedAmount(card.currency)
                else CardWiseEngine.formatMoney(card.minimumPaymentDue, card.currency, numberLocaleTag, card.countryCode)
                val stmtLabel = if (hideBalances) GlobalCurrencyFormatter.maskedAmount(card.currency)
                else CardWiseEngine.formatMoney(card.statementBalance, card.currency, numberLocaleTag, card.countryCode)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenBills)
                        .padding(vertical = 3.dp)
                        .testTag("upcoming_payment_row_${card.id}"),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(accent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = "${card.bankName} ${card.cardName}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val urgencyHint = when {
                            isOverdue -> "Overdue • $dueFormatted"
                            isDueSoon && daysUntil == 0L -> "Due today"
                            isDueSoon -> "Due in ${daysUntil}d ($dueFormatted)"
                            else -> "Due $dueFormatted"
                        }
                        Text(
                            text = "$urgencyHint • Min $minLabel",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isOverdue || isDueSoon) accent else palette.subtleInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stmtLabel,
                            style = MaterialTheme.typography.bodyMedium.asFinancialAmount(),
                            color = palette.ink
                        )
                        StatusPill(
                            label = if (isOverdue) "OVERDUE" else if (isDueSoon) "DUE SOON" else card.paymentStatus.replace("_", " "),
                            color = accent
                        )
                    }
                }
                if (idx < visibleItems.lastIndex) {
                    HorizontalDivider(color = palette.ink.copy(alpha = 0.10f))
                }
            }

            if (hiddenCount > 0) {
                TextButton(
                    onClick = { showAll = !showAll },
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .minimumInteractiveComponentSize()
                        .testTag("upcoming_payments_expand_button")
                ) {
                    Icon(
                        imageVector = if (showAll) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(if (showAll) "Show less" else "Show $hiddenCount more")
                }
            }
        }
    }
}

@Composable
internal fun HomeRewardsSnapshotCompact(
    rewards: HomeRewardsBreakdown,
    expiringCount: Int,
    expanded: Boolean,
    onOpenRewards: () -> Unit,
    maskableMoney: (Double) -> String
) {
    val style = LocalCardWiseVisualStyle.current
    val palette = style.rewardsWidget
    val interaction = remember { MutableInteractionSource() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .pressableGlassScale(interaction, pressedScale = 0.985f)
            .livelyTintedGlassSurface(
                palette = palette,
                shape = RoundedCornerShape(22.dp),
                borderWidth = 1.2.dp,
                tier = GlassMaterialTier.FROSTED_GLASS
            )
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                onClick = onOpenRewards
            )
            .padding(14.dp)
            .testTag("home_rewards_card"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "Rewards Snapshot",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.ink
                )
                if (expiringCount > 0) {
                    StatusPill(label = "$expiringCount expiring", color = AmberBright)
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                FinancialAnimatedText(
                    text = maskableMoney(rewards.totalEstimatedValueUsd),
                    style = MaterialTheme.typography.titleMedium.asFinancialAmount(),
                    color = palette.ink
                )
                Text(
                    text = "Est. total value",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.subtleInk
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CompactRewardCell(
                icon = Icons.Default.Stars,
                label = "Points",
                value = "${CardWiseEngine.formatCompactNumber(rewards.pointsTotal)} pts",
                sub = if (expanded) maskableMoney(rewards.pointsEstimatedValueUsd) else null,
                accent = if (style.isDark) Color(0xFF9D8DF1) else CobaltSecondary,
                bg = palette.innerSurface,
                ink = palette.ink,
                subtleInk = palette.subtleInk,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            CompactRewardCell(
                icon = Icons.Default.FlightTakeoff,
                label = "Miles",
                value = "${CardWiseEngine.formatCompactNumber(rewards.milesTotal)} mi",
                sub = if (expanded) maskableMoney(rewards.milesEstimatedValueUsd) else null,
                accent = palette.accent,
                bg = palette.innerSurface,
                ink = palette.ink,
                subtleInk = palette.subtleInk,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            CompactRewardCell(
                icon = Icons.Default.Savings,
                label = "Cashback",
                value = maskableMoney(rewards.cashbackTotalUsd),
                sub = if (expanded) "${rewards.cashbackCards.size} card(s)" else null,
                accent = if (style.isDark) Color(0xFF34D399) else EmeraldPrimary,
                bg = palette.innerSurface,
                ink = palette.ink,
                subtleInk = palette.subtleInk,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
        }
    }
}

@Composable
private fun CompactRewardCell(
    icon: ImageVector,
    label: String,
    value: String,
    sub: String?,
    accent: Color,
    bg: Color,
    ink: Color,
    subtleInk: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .livelyInnerGlassSurface(shape = RoundedCornerShape(14.dp), tintColor = bg, accentColor = accent)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(13.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = subtleInk, fontWeight = FontWeight.SemiBold)
        }
        Text(value, style = MaterialTheme.typography.labelLarge.asFinancialAmount(), color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (!sub.isNullOrBlank()) {
            Text(sub, style = MaterialTheme.typography.labelSmall, color = subtleInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
internal fun HomeAiInsightsCompact(
    insights: List<HomeAiInsight>,
    onDismissInsight: (String) -> Unit,
    onNavigate: (CardWiseDestination) -> Unit
) {
    val visible = remember(insights) { insights.take(2) }
    if (visible.isEmpty()) return
    val palette = LocalCardWiseVisualStyle.current.aiInsightsWidget

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(
            title = "AI Financial Insights",
            actionLabel = "Ask AI",
            onActionClick = { onNavigate(CardWiseDestination.AI_ASSISTANT) }
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .livelyTintedGlassSurface(palette = palette, shape = RoundedCornerShape(22.dp), borderWidth = 1.2.dp)
                .padding(12.dp)
                .testTag("ai_spending_insights_card"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            visible.forEach { insight ->
                val (accent, icon) = when (insight.severity) {
                    HomeInsightSeverity.ALERT -> CrimsonError to Icons.Default.WarningAmber
                    HomeInsightSeverity.WARNING -> AmberBright to Icons.Default.Insights
                    HomeInsightSeverity.POSITIVE -> EmeraldPrimary to Icons.Default.AutoAwesome
                    HomeInsightSeverity.INFO -> palette.accent to Icons.Default.Insights
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .livelyInnerGlassSurface(shape = RoundedCornerShape(14.dp), tintColor = palette.innerSurface, accentColor = accent)
                        .clickable { onNavigate(insight.targetDestination) }
                        .padding(start = 10.dp, end = 2.dp, top = 8.dp, bottom = 8.dp)
                        .testTag("home_insight_item_${insight.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(17.dp))
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = insight.title,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = insight.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.subtleInk,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = { onDismissInsight(insight.id) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("dismiss_insight_${insight.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Mark insight reviewed",
                            tint = palette.subtleInk,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun HomeRecentActivityCompact(
    transactions: List<CardTransaction>,
    filter: HomeActivityFilter,
    onSelectFilter: (HomeActivityFilter) -> Unit,
    onSeeAll: () -> Unit,
    dateFormatPreference: String,
    homeCountryCode: String,
    numberLocaleTag: String
) {
    val filtered = remember(transactions, filter) {
        transactions.filter { tx ->
            if (tx.deletedAudit) return@filter false
            when (filter) {
                HomeActivityFilter.ALL -> true
                HomeActivityFilter.PURCHASES -> CardTransactionTypes.isPurchaseSpending(tx.transactionType)
                HomeActivityFilter.REFUNDS -> CardTransactionTypes.isSpendReduction(tx.transactionType) ||
                    CardTransactionTypes.isPayment(tx.transactionType)
            }
        }.take(3)
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(
            title = "Recent Activity",
            actionLabel = "View All",
            onActionClick = onSeeAll
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HomeActivityFilter.entries.forEach { option ->
                FilterChip(
                    selected = option == filter,
                    onClick = { onSelectFilter(option) },
                    label = { Text(option.label, style = MaterialTheme.typography.labelMedium) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("recent_filter_${option.name.lowercase()}")
                )
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .livelyCardSurface(shape = RoundedCornerShape(22.dp))
                .padding(14.dp)
                .testTag("recent_activity_card"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (filtered.isEmpty()) {
                Text(
                    text = "No ${filter.label.lowercase()} transactions found.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                filtered.forEachIndexed { idx, tx ->
                    val isRefundOrCredit = CardTransactionTypes.isSpendReduction(tx.transactionType) ||
                        CardTransactionTypes.isPayment(tx.transactionType)
                    val isFee = CardTransactionTypes.isFeeOrInterest(tx.transactionType)
                    val statusLabel = when {
                        CardTransactionTypes.isSpendReduction(tx.transactionType) -> "Refund"
                        CardTransactionTypes.isPayment(tx.transactionType) -> "Payment"
                        isFee -> "Fee"
                        tx.postingDate.isBlank() -> "Pending"
                        else -> "Posted"
                    }
                    val statusColor = when {
                        isRefundOrCredit -> EmeraldPrimary
                        isFee -> CrimsonError
                        tx.postingDate.isBlank() -> AmberBright
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    val displayCur = tx.originalCurrency.ifBlank { tx.currency }
                    val displayAmt = if (tx.originalAmount > 0.0 && tx.originalCurrency.isNotBlank()) tx.originalAmount else tx.amount
                    val formattedDate = CountryCurrencyCatalog.formatDateForUser(tx.transactionDate, dateFormatPreference, homeCountryCode)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onSeeAll)
                            .padding(vertical = 2.dp)
                            .testTag("recent_tx_row_${tx.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CategoryIconBadge(category = tx.category, merchant = tx.merchant, size = 36.dp)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = tx.merchant,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${CardCategories.displayLabel(tx.category)} • $formattedDate • ${tx.cardName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = (if (isRefundOrCredit) "+" else "-") + CardWiseEngine.formatMoney(displayAmt, displayCur, numberLocaleTag, homeCountryCode),
                                style = MaterialTheme.typography.labelLarge.asFinancialAmount(),
                                color = if (isRefundOrCredit) EmeraldPrimary else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = statusColor
                            )
                        }
                    }
                    if (idx < filtered.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                    }
                }
            }
        }
    }
}
