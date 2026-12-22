package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ArrowOutward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.PriceCheck
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.CardWiseEngine
import com.example.domain.CountryCurrencyCatalog
import com.example.domain.ExpiringRewardItem
import com.example.domain.GlobalCurrencyFormatter
import com.example.domain.HomeAiInsight
import com.example.domain.HomeFinancialHealthSummary
import com.example.domain.HomeInsightSeverity
import com.example.domain.HomeMonthlyBudgetSummary
import com.example.domain.HomeRewardsBreakdown
import com.example.domain.HomeSpendingTrendSummary
import com.example.domain.RewardCalculationEngine
import com.example.domain.RewardCurrency
import com.example.domain.SpendingPeriodFilter
import com.example.model.CardCategories
import com.example.model.CardTransaction
import com.example.model.CardTransactionTypes
import com.example.model.CardWiseDestination
import com.example.model.SmartWalletRecommendation
import com.example.ui.components.CategoryIconBadge
import com.example.ui.components.KpiMetricTile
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
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun AvailableCreditHeroPanel(
    health: HomeFinancialHealthSummary,
    hideBalances: Boolean,
    onTogglePrivacy: () -> Unit,
    onOpenCards: () -> Unit,
    onOpenBills: () -> Unit,
    onOpenCreditHealth: () -> Unit,
    maskableMoney: (Double) -> String
) {
    val style = LocalCardWiseVisualStyle.current
    val palette = style.availableCreditWidget
    val reducedMotion = rememberPrefersReducedMotion()
    val utilPct = health.overallUtilizationPercent.coerceIn(0.0, 100.0)
    val animatedSweep by animateFloatAsState(
        targetValue = (utilPct.toFloat() / 100f).coerceIn(0f, 1f) * 260f,
        animationSpec = tween(
            durationMillis = CardWiseMotion.duration(CardWiseMotion.ChartMs, reducedMotion),
            easing = CardWiseMotion.GentleDecelEasing
        ),
        label = "utilization_arc"
    )
    val utilTone = when {
        utilPct >= 50.0 -> CrimsonError
        utilPct >= 30.0 -> AmberBright
        else -> palette.accent
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .livelyTintedGlassSurface(
                palette = palette,
                shape = RoundedCornerShape(26.dp),
                borderWidth = 1.35.dp,
                tier = GlassMaterialTier.ELEVATED_GLASS
            )
            .padding(18.dp)
            .testTag("available_credit_panel")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Available credit",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.subtleInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        IconButton(
                            onClick = onTogglePrivacy,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("toggle_privacy_balance")
                        ) {
                            Icon(
                                imageVector = if (hideBalances) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (hideBalances) "Show balances" else "Hide balances",
                                tint = palette.subtleInk,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    FinancialAnimatedText(
                        text = maskableMoney(health.totalAvailable),
                        style = MaterialTheme.typography.displaySmall.asFinancialAmount(fontSize = 31.sp),
                        color = palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = "of ${maskableMoney(health.totalLimit)} total limit",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.subtleInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(Modifier.height(2.dp))

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = palette.innerSurface,
                        modifier = if (style.isAppleLiquidGlass) {
                            Modifier.border(
                                1.dp,
                                Brush.linearGradient(
                                    if (style.isDark) {
                                        listOf(
                                            Color.White.copy(alpha = 0.24f),
                                            Color(0xFF94A3B8).copy(alpha = 0.14f)
                                        )
                                    } else {
                                        listOf(
                                            Color.White.copy(alpha = 0.92f),
                                            palette.accent.copy(alpha = 0.26f)
                                        )
                                    }
                                ),
                                RoundedCornerShape(50)
                            )
                        } else {
                            Modifier
                        }
                    ) {
                        Text(
                            text = "${health.activeCardsCount} active cards • ${"%.1f".format(health.overallUtilizationPercent)}% used",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.ink,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                // Sophisticated Animated Credit Utilization Gauge
                val gaugeInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .size(104.dp)
                        .then(
                            if (style.isDark) {
                                Modifier.drawBehind {
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colors = listOf(
                                                Color(0x3638BDF8),
                                                Color(0x164F8FF7),
                                                Color.Transparent
                                            ),
                                            center = center,
                                            radius = size.maxDimension * 0.80f
                                        ),
                                        radius = size.maxDimension * 0.80f,
                                        center = center
                                    )
                                }
                            } else {
                                Modifier
                            }
                        )
                        .pressableGlassScale(gaugeInteraction, pressedScale = 0.965f)
                        .livelyInnerGlassSurface(
                            shape = RoundedCornerShape(22.dp),
                            tintColor = palette.innerSurface,
                            accentColor = utilTone,
                            tier = GlassMaterialTier.FROSTED_GLASS
                        )
                        .clickable(
                            interactionSource = gaugeInteraction,
                            indication = LocalIndication.current,
                            onClick = onOpenCreditHealth
                        )
                        .padding(8.dp)
                        .testTag("utilization_gauge"),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(84.dp)) {
                        val strokeW = 8.dp.toPx()
                        val pad = strokeW / 2f
                        val arcSize = Size(size.width - strokeW, size.height - strokeW)
                        drawArc(
                            color = palette.ink.copy(alpha = 0.12f),
                            startAngle = 140f,
                            sweepAngle = 260f,
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = arcSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                        drawArc(
                            brush = Brush.sweepGradient(
                                colors = listOf(utilTone.copy(alpha = 0.7f), utilTone, palette.secondaryAccent)
                            ),
                            startAngle = 140f,
                            sweepAngle = animatedSweep.coerceAtLeast(4f),
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = arcSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${"%.1f".format(health.overallUtilizationPercent)}%",
                            style = MaterialTheme.typography.titleMedium.asFinancialAmount(fontSize = 15.sp),
                            color = palette.ink
                        )
                        Text(
                            text = "Utilized",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.subtleInk
                        )
                    }
                }
            }

            HorizontalDivider(color = palette.ink.copy(alpha = 0.10f))

            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HeroSubMetricPill(
                    label = "Current balance",
                    value = maskableMoney(health.totalBalance),
                    bg = palette.innerSurface,
                    ink = palette.ink,
                    subtleInk = palette.subtleInk,
                    onClick = onOpenCards,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
                HeroSubMetricPill(
                    label = if (health.overdueCount > 0) "Due (${health.overdueCount} overdue)" else "Due this cycle",
                    value = maskableMoney(health.dueThisCycle),
                    bg = palette.innerSurface,
                    ink = if (health.overdueCount > 0) CrimsonError else palette.ink,
                    subtleInk = palette.subtleInk,
                    onClick = onOpenBills,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }
        }
    }
}

@Composable
fun HomeSpendingCard(
    trend: HomeSpendingTrendSummary,
    selectedPeriod: SpendingPeriodFilter,
    onSelectPeriod: (SpendingPeriodFilter) -> Unit,
    onOpenDetails: () -> Unit,
    maskableMoney: (Double) -> String,
    compact: Boolean = false,
    actionLabel: String = "View Details"
) {
    val style = LocalCardWiseVisualStyle.current
    val palette = style.spendingWidget
    val reducedMotion = rememberPrefersReducedMotion()
    val delta = trend.percentDelta
    val deltaPositive = delta != null && delta >= 0.0

    val pts = trend.buckets
    var selectedBucketIdx by remember(selectedPeriod, pts) { mutableStateOf<Int?>(null) }
    val chartAnimProgress = remember { Animatable(if (reducedMotion) 1f else 0f) }

    LaunchedEffect(selectedPeriod, trend.netSpend, reducedMotion) {
        if (reducedMotion) {
            chartAnimProgress.snapTo(1f)
        } else {
            chartAnimProgress.snapTo(0f)
            chartAnimProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = CardWiseMotion.ChartMs,
                    easing = CardWiseMotion.GentleDecelEasing
                )
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .livelyTintedGlassSurface(
                palette = palette,
                shape = RoundedCornerShape(24.dp),
                borderWidth = 1.25.dp,
                tier = GlassMaterialTier.FROSTED_GLASS
            )
            .padding(horizontal = 15.dp, vertical = 14.dp)
            .testTag("home_spending_card"),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        // Row 1: Title + clean period range (zero extra touch-target void)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Spending Overview",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = palette.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = trend.periodRangeLabel,
                style = MaterialTheme.typography.labelSmall,
                color = palette.subtleInk,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.height(2.dp))

        // Row 2: Prominent total spend amount
        FinancialAnimatedText(
            text = maskableMoney(trend.netSpend),
            style = MaterialTheme.typography.headlineMedium.asFinancialAmount(fontSize = 26.sp),
            color = palette.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        // Tightly couple the two pill rows so 48dp touch-target padding doesn't create an oversized visual gap
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy((-8).dp)
        ) {
            // Row 3: Prior-period delta pill & View Details pill on a single crisp line
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val badgeTint = when {
                    delta == null -> palette.ink.copy(alpha = 0.08f)
                    deltaPositive -> CrimsonError.copy(alpha = if (style.isDark) 0.24f else 0.14f)
                    else -> EmeraldPrimary.copy(alpha = if (style.isDark) 0.24f else 0.15f)
                }
                val badgeInk = when {
                    delta == null -> palette.subtleInk
                    deltaPositive -> CrimsonError
                    else -> EmeraldPrimary
                }
                Row(
                    modifier = Modifier
                        .height(28.dp)
                        .livelyInnerGlassSurface(
                            shape = RoundedCornerShape(50),
                            tintColor = badgeTint,
                            accentColor = if (delta == null) palette.accent else badgeInk,
                            tier = GlassMaterialTier.CLEAR_GLASS
                        )
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (delta != null) {
                        Icon(
                            imageVector = if (deltaPositive) Icons.AutoMirrored.Filled.TrendingUp else Icons.AutoMirrored.Filled.TrendingDown,
                            contentDescription = null,
                            tint = badgeInk,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Text(
                        text = if (delta != null) {
                            "${if (delta >= 0) "+" else "-"}${"%.1f".format(abs(delta))}% vs prior"
                        } else {
                            "No prior data"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = badgeInk,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onOpenDetails),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Row(
                        modifier = Modifier
                            .height(28.dp)
                            .livelyInnerGlassSurface(
                                shape = RoundedCornerShape(50),
                                tintColor = palette.accent.copy(alpha = if (style.isDark) 0.22f else 0.13f),
                                accentColor = palette.accent,
                                tier = GlassMaterialTier.CLEAR_GLASS
                            )
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = actionLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.accent,
                            maxLines = 1,
                            softWrap = false
                        )
                        Icon(
                            imageVector = Icons.Default.ArrowOutward,
                            contentDescription = "View spending transactions",
                            tint = palette.accent,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }

            // Period Filter Glass Pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SpendingPeriodFilter.entries.forEach { period ->
                    val selected = period == selectedPeriod
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { onSelectPeriod(period) }
                            .testTag("spending_filter_${period.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .height(31.dp)
                                .livelyInnerGlassSurface(
                                    shape = RoundedCornerShape(10.dp),
                                    tintColor = if (selected) {
                                        palette.accent.copy(alpha = if (style.isDark) 0.28f else 0.16f)
                                    } else {
                                        palette.innerSurface
                                    },
                                    accentColor = palette.accent,
                                    tier = if (selected) GlassMaterialTier.FROSTED_GLASS else GlassMaterialTier.CLEAR_GLASS
                                )
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = period.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) palette.accent else palette.ink,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(2.dp))

        // Interactive Animated Canvas Line Chart with Tap Tooltip
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .livelyInnerGlassSurface(
                    shape = RoundedCornerShape(18.dp),
                    tintColor = palette.innerSurface,
                    accentColor = palette.accent,
                    tier = GlassMaterialTier.FROSTED_GLASS
                )
                .padding(horizontal = 12.dp, vertical = 12.dp)
                .testTag("home_spending_chart"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val activeIdx = selectedBucketIdx?.takeIf { it in pts.indices }
            AnimatedVisibility(
                visible = activeIdx != null,
                enter = CardWiseMotion.accordionEnter(reducedMotion),
                exit = CardWiseMotion.accordionExit(reducedMotion)
            ) {
                val inspected = activeIdx?.let { pts.getOrNull(it) }
                if (inspected != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.accent.copy(alpha = 0.14f))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${inspected.label}: ${maskableMoney(inspected.amount)}",
                            style = MaterialTheme.typography.labelMedium.asFinancialAmount(),
                            color = palette.ink
                        )
                        Text(
                            text = "${inspected.transactionCount} tx",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.accent
                        )
                    }
                }
            }

            val lineColor = palette.accent
            val secondaryLineColor = palette.secondaryAccent
            val gridColor = palette.ink.copy(alpha = 0.10f)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (compact) 124.dp else 156.dp)
                    .pointerInput(pts) {
                        if (pts.isEmpty()) return@pointerInput
                        detectTapGestures { tapOffset ->
                            val padX = 8.dp.toPx()
                            val usableW = (size.width - padX * 2).coerceAtLeast(1f)
                            val frac = ((tapOffset.x - padX) / usableW).coerceIn(0f, 1f)
                            val nearest = (frac * (pts.size - 1)).roundToInt().coerceIn(0, pts.lastIndex)
                            selectedBucketIdx = if (selectedBucketIdx == nearest) null else nearest
                        }
                    }
            ) {
                if (pts.isEmpty()) return@Canvas
                val maxV = (pts.maxOfOrNull { it.amount } ?: 1.0).coerceAtLeast(1.0).toFloat()
                val padX = 8.dp.toPx()
                val padTop = 12.dp.toPx()
                val padBottom = 10.dp.toPx()
                val usableW = (size.width - padX * 2).coerceAtLeast(1f)
                val usableH = (size.height - padTop - padBottom).coerceAtLeast(1f)

                val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                listOf(0f, 0.5f, 1f).forEach { frac ->
                    val y = padTop + usableH * frac
                    drawLine(
                        color = gridColor,
                        start = Offset(padX, y),
                        end = Offset(size.width - padX, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = dash
                    )
                }

                val stepX = usableW / (pts.size - 1).coerceAtLeast(1)
                val coords = pts.mapIndexed { idx, point ->
                    val x = padX + idx * stepX
                    val norm = (point.amount.toFloat() / maxV).coerceIn(0f, 1f)
                    val y = padTop + usableH * (1f - norm)
                    Offset(x, y)
                }

                val linePath = Path().apply {
                    moveTo(coords.first().x, coords.first().y)
                    for (i in 1 until coords.size) {
                        val prev = coords[i - 1]
                        val curr = coords[i]
                        val midX = (prev.x + curr.x) / 2f
                        cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                    }
                }

                val fillPath = Path().apply {
                    addPath(linePath)
                    lineTo(coords.last().x, size.height - padBottom)
                    lineTo(coords.first().x, size.height - padBottom)
                    close()
                }

                val clipRight = padX + usableW * chartAnimProgress.value
                clipRect(right = clipRight) {
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(lineColor.copy(alpha = 0.30f), Color.Transparent),
                            startY = padTop,
                            endY = size.height
                        )
                    )
                    drawPath(
                        path = linePath,
                        brush = Brush.horizontalGradient(listOf(lineColor, secondaryLineColor)),
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }

                val highlightIdx = activeIdx ?: coords.lastIndex
                val highlightPt = coords[highlightIdx]
                if (activeIdx != null) {
                    drawLine(
                        color = lineColor.copy(alpha = 0.45f),
                        start = Offset(highlightPt.x, padTop),
                        end = Offset(highlightPt.x, size.height - padBottom),
                        strokeWidth = 1.2.dp.toPx(),
                        pathEffect = dash
                    )
                }

                coords.forEachIndexed { idx, pt ->
                    if (pt.x <= clipRight + 2f) {
                        val isHighlighted = idx == highlightIdx
                        if (isHighlighted) {
                            drawCircle(color = lineColor.copy(alpha = 0.24f), radius = 9.dp.toPx(), center = pt)
                        }
                        drawCircle(
                            color = if (isHighlighted) palette.ink else lineColor,
                            radius = if (isHighlighted) 4.2.dp.toPx() else 2.4.dp.toPx(),
                            center = pt
                        )
                    }
                }
            }

            if (pts.isNotEmpty()) {
                val labelIndices = if (pts.size <= 7) {
                    pts.indices.toList()
                } else {
                    listOf(0, pts.size / 3, (pts.size * 2) / 3, pts.lastIndex)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    labelIndices.forEach { idx ->
                        Text(
                            text = pts[idx].label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selectedBucketIdx == idx) palette.accent else palette.subtleInk,
                            fontWeight = if (selectedBucketIdx == idx) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Total Transactions + Average Transaction Amount
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SpendingMiniStat(
                label = "Transactions",
                value = "${trend.transactionCount} purchases",
                ink = palette.ink,
                subtleInk = palette.subtleInk,
                bg = palette.innerSurface,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            SpendingMiniStat(
                label = "Avg. transaction",
                value = maskableMoney(trend.averageTransactionAmount),
                ink = palette.ink,
                subtleInk = palette.subtleInk,
                bg = palette.innerSurface,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
        }
    }
}

@Composable
private fun SpendingMiniStat(
    label: String,
    value: String,
    ink: Color,
    subtleInk: Color,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .livelyInnerGlassSurface(
                shape = RoundedCornerShape(14.dp),
                tintColor = bg
            )
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = subtleInk
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.asFinancialAmount(),
            color = ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun HomeRewardsCard(
    rewards: HomeRewardsBreakdown,
    expiringCount: Int = 0,
    onOpenRewards: () -> Unit,
    maskableMoney: (Double) -> String
) {
    val style = LocalCardWiseVisualStyle.current
    val palette = style.rewardsWidget
    val topItems = remember(rewards.allItems) { rewards.allItems.take(3) }

    val rewardsInteraction = remember { MutableInteractionSource() }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .pressableGlassScale(rewardsInteraction, pressedScale = 0.985f)
            .livelyTintedGlassSurface(
                palette = palette,
                shape = RoundedCornerShape(24.dp),
                borderWidth = 1.25.dp,
                tier = GlassMaterialTier.FROSTED_GLASS
            )
            .clickable(
                interactionSource = rewardsInteraction,
                indication = LocalIndication.current,
                onClick = onOpenRewards
            )
            .padding(16.dp)
            .testTag("home_rewards_card"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Rewards Portfolio",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (expiringCount > 0) {
                        StatusPill(
                            label = "$expiringCount expiring",
                            color = AmberBright
                        )
                    }
                }
                Text(
                    text = "${rewards.activeRewardCardsCount} earning card(s)",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.subtleInk
                )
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

        // Clean Separated Currency Buckets (Points | Miles | Cashback)
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RewardBucketChip(
                label = "Points",
                amount = "${CardWiseEngine.formatCompactNumber(rewards.pointsTotal)} pts",
                estUsd = maskableMoney(rewards.pointsEstimatedValueUsd),
                icon = Icons.Default.Stars,
                accent = if (style.isDark) Color(0xFF9D8DF1) else CobaltSecondary,
                ink = palette.ink,
                subtleInk = palette.subtleInk,
                bg = palette.innerSurface,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            RewardBucketChip(
                label = "Miles",
                amount = "${CardWiseEngine.formatCompactNumber(rewards.milesTotal)} mi",
                estUsd = maskableMoney(rewards.milesEstimatedValueUsd),
                icon = Icons.Default.FlightTakeoff,
                accent = palette.accent,
                ink = palette.ink,
                subtleInk = palette.subtleInk,
                bg = palette.innerSurface,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            RewardBucketChip(
                label = "Cashback",
                amount = maskableMoney(rewards.cashbackTotalUsd),
                estUsd = "${rewards.cashbackCards.size} card(s)",
                icon = Icons.Default.Savings,
                accent = if (style.isDark) Color(0xFF34D399) else EmeraldPrimary,
                ink = palette.ink,
                subtleInk = palette.subtleInk,
                bg = palette.innerSurface,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
        }

        // Decluttered Top Card Balances (no heavy nested card borders)
        if (topItems.isNotEmpty()) {
            HorizontalDivider(color = palette.ink.copy(alpha = 0.09f))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                topItems.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${item.card.bankName} ${item.card.cardName}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val unitValuation = GlobalCurrencyFormatter.formatMinorUnitValuation(item.valuationCentsPerUnit, item.card.currency)
                            Text(
                                text = when (item.rewardCurrency) {
                                    RewardCurrency.POINTS -> "Points • $unitValuation"
                                    RewardCurrency.MILES -> "Miles • ${unitValuation.replace("/pt", "/mi")}"
                                    RewardCurrency.CASHBACK -> "Cashback rewards (${item.card.currency})"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.subtleInk
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = item.formattedBalance,
                                style = MaterialTheme.typography.labelLarge.asFinancialAmount(),
                                color = palette.ink
                            )
                            Text(
                                text = "~${maskableMoney(item.estimatedValueUsd)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.subtleInk
                            )
                        }
                    }
                }
                if (rewards.allItems.size > 3) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "View all ${rewards.allItems.size} cards",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.accent
                        )
                        Spacer(Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RewardBucketChip(
    label: String,
    amount: String,
    estUsd: String,
    icon: ImageVector,
    accent: Color,
    ink: Color,
    subtleInk: Color,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .livelyInnerGlassSurface(
                shape = RoundedCornerShape(16.dp),
                tintColor = bg,
                accentColor = accent
            )
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = accent, modifier = Modifier.size(14.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = subtleInk
            )
        }
        Text(
            text = amount,
            style = MaterialTheme.typography.labelLarge.asFinancialAmount(),
            color = ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = estUsd,
            style = MaterialTheme.typography.labelSmall,
            color = subtleInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun FinancialSummarySection(
    health: HomeFinancialHealthSummary,
    onNavigate: (CardWiseDestination) -> Unit,
    maskableMoney: (Double) -> String,
    dateFormatPreference: String = "AUTO",
    homeCountryCode: String = "US"
) {
    val style = LocalCardWiseVisualStyle.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader(
            title = "Financial Summary",
            actionLabel = "Health",
            onActionClick = { onNavigate(CardWiseDestination.CREDIT_HEALTH) }
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max)
        ) {
            KpiMetricTile(
                title = "Credit Limit",
                value = maskableMoney(health.totalLimit),
                subtitle = "${maskableMoney(health.totalAvailable)} open",
                icon = Icons.Default.AccountBalanceWallet,
                accentColor = EmeraldPrimary,
                widgetPalette = style.totalLimitWidget,
                onClick = { onNavigate(CardWiseDestination.CREDIT_HEALTH) },
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            KpiMetricTile(
                title = "Credit Utilization",
                value = "${"%.1f".format(health.overallUtilizationPercent)}%",
                subtitle = when {
                    health.overallUtilizationPercent < 10.0 -> "Excellent (<10%)"
                    health.overallUtilizationPercent < 30.0 -> "Healthy (<30%)"
                    else -> "High (>30%)"
                },
                icon = Icons.Default.PieChart,
                accentColor = if (health.overallUtilizationPercent >= 30.0) AmberBright else CobaltSecondary,
                widgetPalette = style.availableCreditWidget,
                onClick = { onNavigate(CardWiseDestination.CREDIT_HEALTH) },
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max)
        ) {
            KpiMetricTile(
                title = "Active Cards",
                value = "${health.activeCardsCount}",
                subtitle = "${health.totalCardsCount} total in wallet",
                icon = Icons.Default.CreditCard,
                accentColor = CobaltSecondary,
                widgetPalette = style.spendingWidget,
                onClick = { onNavigate(CardWiseDestination.CARDS) },
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            KpiMetricTile(
                title = "Annual Fees",
                value = maskableMoney(health.totalAnnualFees),
                subtitle = "${health.feeCardsCount} fee card(s)",
                icon = Icons.Default.PriceCheck,
                accentColor = MaterialTheme.colorScheme.primary,
                widgetPalette = style.annualFeesWidget,
                onClick = { onNavigate(CardWiseDestination.FEE_OPTIMIZER) },
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
        }

        // Annual Fee Renewal Reminders
        if (health.renewalReminders.isNotEmpty()) {
            val feePalette = style.annualFeesWidget
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .livelyTintedGlassSurface(palette = feePalette, shape = RoundedCornerShape(22.dp))
                    .clickable { onNavigate(CardWiseDestination.FEE_OPTIMIZER) }
                    .padding(14.dp)
                    .testTag("annual_fee_renewals_card"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.EventRepeat,
                        contentDescription = "Annual fee renewal reminders",
                        tint = feePalette.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Annual Fee Renewal Reminders",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = feePalette.ink
                    )
                }
                health.renewalReminders.take(3).forEach { item ->
                    val formattedRenewal = CountryCurrencyCatalog.formatDateForUser(item.renewalDate, dateFormatPreference, homeCountryCode)
                    val daysText = when (val d = item.daysUntilRenewal) {
                        null -> formattedRenewal
                        in Long.MIN_VALUE..-1 -> "Renewed ($formattedRenewal)"
                        0L -> "Renews today"
                        in 1..30 -> "In $d days ($formattedRenewal)"
                        else -> "$formattedRenewal • $d days"
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${item.card.bankName} ${item.card.cardName}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = feePalette.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = daysText,
                                style = MaterialTheme.typography.bodySmall,
                                color = if ((item.daysUntilRenewal ?: 999L) in 0..45) AmberBright else feePalette.subtleInk
                            )
                        }
                        Text(
                            text = CardWiseEngine.formatMoney(item.annualFee, item.card.currency),
                            style = MaterialTheme.typography.bodyMedium.asFinancialAmount(),
                            color = feePalette.ink
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun UpcomingPaymentsSection(
    health: HomeFinancialHealthSummary,
    onOpenBills: () -> Unit,
    maskableMoney: (Double) -> String,
    hideBalances: Boolean = false,
    dateFormatPreference: String = "AUTO",
    homeCountryCode: String = "US",
    numberLocaleTag: String = "AUTO"
) {
    val palette = LocalCardWiseVisualStyle.current.upcomingPaymentsWidget
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(
            title = "Upcoming Payments",
            actionLabel = "All Bills",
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
            if (health.upcomingPayments.isEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Payments,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "All tracked card statements are currently marked Paid.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = EmeraldPrimary
                    )
                }
            } else {
                health.upcomingPayments.take(4).forEachIndexed { idx, card ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenBills)
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(paymentStatusColor(card.paymentStatus).copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CalendarMonth,
                                    contentDescription = null,
                                    tint = paymentStatusColor(card.paymentStatus),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                                val dueFormatted = if (card.paymentDueDate.isBlank()) "N/A" else CountryCurrencyCatalog.formatDateForUser(card.paymentDueDate, dateFormatPreference, homeCountryCode)
                                val minLabel = if (hideBalances) GlobalCurrencyFormatter.maskedAmount(card.currency)
                                    else CardWiseEngine.formatMoney(card.minimumPaymentDue, card.currency, numberLocaleTag, card.countryCode)
                                Column {
                                    Text(
                                        text = "${card.bankName} ${card.cardName}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Due $dueFormatted • Min $minLabel",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.subtleInk
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                val stmtLabel = if (hideBalances) GlobalCurrencyFormatter.maskedAmount(card.currency)
                                    else CardWiseEngine.formatMoney(card.statementBalance, card.currency, numberLocaleTag, card.countryCode)
                                Text(
                                    text = stmtLabel,
                                    style = MaterialTheme.typography.bodyMedium.asFinancialAmount(),
                                    color = palette.ink
                                )
                                StatusPill(
                                    label = card.paymentStatus.replace("_", " "),
                                    color = paymentStatusColor(card.paymentStatus)
                                )
                            }
                        }
                        if (idx < health.upcomingPayments.take(4).lastIndex) {
                            HorizontalDivider(color = palette.ink.copy(alpha = 0.10f))
                        }
                }
            }
        }
    }
}

@Composable
fun BestCardQuickPickerSection(
    categories: List<Pair<String, String>>,
    selectedCategoryKey: String,
    onSelectCategory: (String) -> Unit,
    topRecommendation: SmartWalletRecommendation?,
    onOpenSmartWallet: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(
            title = "Best Card to Use",
            actionLabel = "Smart Wallet",
            onActionClick = onOpenSmartWallet
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .livelyCardSurface(shape = RoundedCornerShape(22.dp))
                .padding(14.dp)
                .testTag("best_card_quick_picker"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val pickerStyle = LocalCardWiseVisualStyle.current
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                categories.forEach { (key, label) ->
                    val isSel = key == selectedCategoryKey
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { onSelectCategory(key) },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .height(32.dp)
                                .livelyInnerGlassSurface(
                                    shape = RoundedCornerShape(11.dp),
                                    tintColor = if (isSel) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = if (pickerStyle.isDark) 0.28f else 0.16f)
                                    } else {
                                        pickerStyle.heroInnerPillBg
                                    },
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    tier = if (isSel) GlassMaterialTier.FROSTED_GLASS else GlassMaterialTier.CLEAR_GLASS
                                )
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            if (topRecommendation == null) {
                Text(
                    text = "Add an active card to see category-by-category earn recommendations.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val isCb = RewardCalculationEngine.resolveRewardCurrency(topRecommendation.card).isCashback
                val rateLabel = RewardCalculationEngine.formatRate(topRecommendation.appliedMultiplier, isCb)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .livelyInnerGlassSurface(
                            shape = RoundedCornerShape(16.dp),
                            tintColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            accentColor = MaterialTheme.colorScheme.primary
                        )
                        .clickable(onClick = onOpenSmartWallet)
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Text(
                            text = rateLabel,
                            style = MaterialTheme.typography.titleSmall.asFinancialAmount(),
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${topRecommendation.card.bankName} ${topRecommendation.card.cardName}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = topRecommendation.reason,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Open Smart Wallet",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun MonthlyBudgetSection(
    budgetSummary: HomeMonthlyBudgetSummary,
    onOpenBudgets: () -> Unit,
    maskableMoney: (Double) -> String
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(
            title = "Monthly Budget",
            actionLabel = if (budgetSummary.hasBudgets) "Manage" else "Set Budget",
            onActionClick = onOpenBudgets
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .livelyCardSurface(shape = RoundedCornerShape(22.dp))
                .clickable(onClick = onOpenBudgets)
                .padding(14.dp)
                .testTag("monthly_budget_card"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!budgetSummary.hasBudgets) {
                Text(
                    text = "No monthly spending budgets configured yet. Set category limits in Expense Tracker to monitor monthly pacing.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val reducedMotion = rememberPrefersReducedMotion()
                val rawPct = (budgetSummary.percentUsed / 100.0).toFloat().coerceIn(0f, 1f)
                val animPct by animateFloatAsState(
                    targetValue = rawPct,
                    animationSpec = tween(
                        durationMillis = CardWiseMotion.duration(CardWiseMotion.ChartMs, reducedMotion),
                        easing = CardWiseMotion.GentleDecelEasing
                    ),
                    label = "budget_total_progress"
                )
                val barColor = when {
                    budgetSummary.percentUsed >= 100.0 -> CrimsonError
                    budgetSummary.percentUsed >= 85.0 -> AmberBright
                    else -> EmeraldPrimary
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${maskableMoney(budgetSummary.totalSpent)} spent of ${maskableMoney(budgetSummary.totalLimit)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${maskableMoney(budgetSummary.remaining)} remaining this month",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill(
                        label = "${"%.0f".format(budgetSummary.percentUsed)}%",
                        color = barColor
                    )
                }

                LinearProgressIndicator(
                    progress = { animPct },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50)),
                    color = barColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )

                budgetSummary.items.take(4).forEach { item ->
                    val rawCatPct = (item.percentUsed / 100.0).toFloat().coerceIn(0f, 1f)
                    val animCatPct by animateFloatAsState(
                        targetValue = rawCatPct,
                        animationSpec = tween(
                            durationMillis = CardWiseMotion.duration(CardWiseMotion.ChartMs, reducedMotion),
                            easing = CardWiseMotion.GentleDecelEasing
                        ),
                        label = "budget_cat_progress"
                    )
                    val catColor = when {
                        item.percentUsed >= 100.0 -> CrimsonError
                        item.percentUsed >= 80.0 -> AmberBright
                        else -> MaterialTheme.colorScheme.primary
                    }
                    val catLabel = if (item.budget.category == "ALL") "All Spending" else CardCategories.displayLabel(item.budget.category)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = catLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${maskableMoney(item.spent)} / ${maskableMoney(item.effectiveLimit)}",
                                style = MaterialTheme.typography.labelSmall.asFinancialAmount(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LinearProgressIndicator(
                            progress = { animCatPct },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(50)),
                            color = catColor,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RewardsExpirationSection(
    expiringItems: List<ExpiringRewardItem>,
    onOpenRadar: () -> Unit,
    maskableMoney: (Double) -> String
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(
            title = "Rewards Expiration",
            actionLabel = "Radar",
            onActionClick = onOpenRadar
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .livelyCardSurface(shape = RoundedCornerShape(22.dp))
                .clickable(onClick = onOpenRadar)
                .padding(14.dp)
                .testTag("rewards_expiration_card"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (expiringItems.isEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "No points or miles marked for immediate expiration across your cards.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                expiringItems.take(3).forEach { item ->
                    val unitLabel = if (item.rewardCurrency == RewardCurrency.MILES) "miles" else "pts"
                    val urgencyColor = if ((item.daysRemaining ?: 999L) <= 30L) CrimsonError else AmberBright
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(urgencyColor.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Schedule,
                                    contentDescription = null,
                                    tint = urgencyColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "${item.card.bankName} ${item.card.cardName}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val expiryLabel = if (item.expirationDate.isNotBlank()) {
                                    val d = item.daysRemaining
                                    if (d != null && d >= 0) "Expires ${item.expirationDate} ($d days)"
                                    else "Expires ${item.expirationDate}"
                                } else {
                                    "Expiring soon"
                                }
                                Text(
                                    text = expiryLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = urgencyColor
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${CardWiseEngine.formatCompactNumber(item.expiringUnits)} $unitLabel",
                                style = MaterialTheme.typography.bodyMedium.asFinancialAmount(),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "~${maskableMoney(item.estimatedValueUsd)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AiSpendingInsightsSection(
    insights: List<HomeAiInsight>,
    onNavigate: (CardWiseDestination) -> Unit
) {
    val palette = LocalCardWiseVisualStyle.current.aiInsightsWidget
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(
            title = "AI Spending Insights",
            actionLabel = "Ask Coach",
            onActionClick = { onNavigate(CardWiseDestination.AI_ASSISTANT) }
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .livelyTintedGlassSurface(
                    palette = palette,
                    shape = RoundedCornerShape(24.dp),
                    borderWidth = 1.3.dp
                )
                .padding(14.dp)
                .testTag("ai_spending_insights_card"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (insights.isEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigate(CardWiseDestination.AI_ASSISTANT) },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = palette.accent
                    )
                    Text(
                        text = "Upload statements or log purchases to unlock personalized category shifts and anomaly alerts.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.ink
                    )
                }
            } else {
                insights.forEach { insight ->
                    val (accent, icon) = when (insight.severity) {
                        HomeInsightSeverity.ALERT -> CrimsonError to Icons.Default.WarningAmber
                        HomeInsightSeverity.WARNING -> AmberBright to Icons.Default.Insights
                        HomeInsightSeverity.POSITIVE -> EmeraldPrimary to Icons.Default.AutoAwesome
                        HomeInsightSeverity.INFO -> palette.accent to Icons.Default.Insights
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .livelyInnerGlassSurface(
                                shape = RoundedCornerShape(16.dp),
                                tintColor = palette.innerSurface,
                                accentColor = accent
                            )
                            .clickable { onNavigate(insight.targetDestination) }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(accent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = insight.title,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = palette.ink
                            )
                            Text(
                                text = insight.detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.subtleInk,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Inspect insight",
                            tint = palette.subtleInk
                        )
                    }
                }
            }
        }
    }
}

enum class HomeActivityFilter(val label: String) {
    ALL("All"),
    PURCHASES("Purchases"),
    REFUNDS("Refunds")
}

@Composable
fun RecentActivitySection(
    transactions: List<CardTransaction>,
    filter: HomeActivityFilter,
    onSelectFilter: (HomeActivityFilter) -> Unit,
    onSeeAll: () -> Unit,
    dateFormatPreference: String = "AUTO",
    homeCountryCode: String = "US",
    numberLocaleTag: String = "AUTO"
) {
    val filtered = transactions.filter { tx ->
        if (tx.deletedAudit) return@filter false
        when (filter) {
            HomeActivityFilter.ALL -> true
            HomeActivityFilter.PURCHASES -> CardTransactionTypes.isPurchaseSpending(tx.transactionType)
            HomeActivityFilter.REFUNDS -> CardTransactionTypes.isSpendReduction(tx.transactionType) ||
                CardTransactionTypes.isPayment(tx.transactionType)
        }
    }.take(5)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(
            title = "Recent activity",
            actionLabel = "See all",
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
                .livelyCardSurface(shape = RoundedCornerShape(24.dp))
                .padding(14.dp)
                .testTag("recent_activity_card"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                    val isFeeOrInterest = CardTransactionTypes.isFeeOrInterest(tx.transactionType)
                    val specialTagLabel = when {
                        CardTransactionTypes.isSpendReduction(tx.transactionType) -> "Refund"
                        CardTransactionTypes.isPayment(tx.transactionType) -> "Payment"
                        isFeeOrInterest -> "Fee"
                        else -> null
                    }
                    val specialTagColor = if (isFeeOrInterest) CrimsonError else EmeraldPrimary
                    val formattedDate = CountryCurrencyCatalog.formatDateForUser(tx.transactionDate, dateFormatPreference, homeCountryCode)
                    val hasFxOrigin = tx.originalCurrency.isNotBlank() &&
                        !tx.originalCurrency.equals(tx.currency, ignoreCase = true) &&
                        tx.originalAmount > 0.0

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onSeeAll)
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CategoryIconBadge(category = tx.category, merchant = tx.merchant, size = 38.dp)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = (if (isRefundOrCredit) "+" else "-") + CardWiseEngine.formatMoney(tx.amount, tx.currency, numberLocaleTag, homeCountryCode),
                                style = MaterialTheme.typography.titleSmall.asFinancialAmount(fontSize = 15.sp),
                                color = if (isRefundOrCredit) EmeraldPrimary else MaterialTheme.colorScheme.onSurface
                            )
                            if (hasFxOrigin) {
                                Text(
                                    text = "${CardWiseEngine.formatMoney(tx.originalAmount, tx.originalCurrency)} orig",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else if (specialTagLabel != null) {
                                Text(
                                    text = specialTagLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = specialTagColor
                                )
                            }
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

@Composable
private fun HeroSubMetricPill(
    label: String,
    value: String,
    bg: Color,
    ink: Color,
    subtleInk: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .pressableGlassScale(interaction, pressedScale = 0.972f)
            .livelyInnerGlassSurface(
                shape = RoundedCornerShape(16.dp),
                tintColor = bg,
                tier = GlassMaterialTier.FROSTED_GLASS
            )
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(ink.copy(alpha = 0.09f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.ArrowOutward,
                contentDescription = null,
                tint = ink,
                modifier = Modifier.size(14.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = subtleInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            FinancialAnimatedText(
                text = value,
                style = MaterialTheme.typography.labelLarge.asFinancialAmount(),
                color = ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
