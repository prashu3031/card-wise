package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.domain.CardWiseEngine
import com.example.domain.CountryCurrencyCatalog
import com.example.domain.ExpenseIntelligenceEngine
import com.example.domain.GlobalCurrencyFormatter
import com.example.model.CardCategories
import com.example.model.CardTransaction
import com.example.model.CardTransactionTypes
import com.example.ui.components.CategoryIconBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.parseCardColor
import com.example.ui.theme.AmberBright
import com.example.ui.theme.AnimatedModalBody
import com.example.ui.theme.CardWiseMotion
import com.example.ui.theme.CobaltSecondary
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.LocalCardWiseVisualStyle
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.asFinancialAmount
import com.example.ui.theme.livelyCardSurface
import com.example.ui.theme.rememberPrefersReducedMotion
import com.example.viewmodel.CardWiseUiState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

private val CHART_PALETTE = listOf(
    Color(0xFF0F8B5F),
    Color(0xFF1D6CE0),
    Color(0xFFE06D32),
    Color(0xFF7C3AED),
    Color(0xFFE11D48),
    Color(0xFF0284C7),
    Color(0xFFD97706),
    Color(0xFF0D9488)
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExpenseAnalyticsTab(
    uiState: CardWiseUiState,
    filteredTransactions: List<CardTransaction>,
    onClearFilters: () -> Unit,
    listState: LazyListState = rememberLazyListState()
) {
    val style = LocalCardWiseVisualStyle.current
    val reducedMotion = rememberPrefersReducedMotion()
    val cards = uiState.portfolio.cards
    val rules = uiState.portfolio.merchantRules

    val chartProgress = remember(reducedMotion) { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(filteredTransactions.size, reducedMotion) {
        if (reducedMotion) {
            chartProgress.snapTo(1f)
        } else {
            chartProgress.snapTo(0f)
            chartProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = CardWiseMotion.ChartMs,
                    easing = CardWiseMotion.GentleDecelEasing
                )
            )
        }
    }

    val profile = uiState.portfolio.profile
    val dispCurr = profile.effectiveDisplayCurrency
    val fxRates = uiState.fxSnapshot.ratesFromUsd
    val inrRate = profile.usdToInrRate
    val dispSym = CountryCurrencyCatalog.findCurrency(dispCurr).symbol
    val fmt: (Double) -> String = { GlobalCurrencyFormatter.format(it, dispCurr, profile.numberLocaleTag, profile.countryCode) }

    var trendMonthsBack by remember { mutableStateOf(6) }
    val monthlyTrend = remember(filteredTransactions, trendMonthsBack, dispCurr, fxRates, inrRate) {
        ExpenseIntelligenceEngine.buildMonthlySpendingTrend(filteredTransactions, monthsBack = trendMonthsBack, displayCurrency = dispCurr, fxRatesFromUsd = fxRates, usdToInrRate = inrRate)
    }
    val categorySlices = remember(filteredTransactions, dispCurr, fxRates, inrRate) {
        ExpenseIntelligenceEngine.computeCategoryBreakdown(filteredTransactions, dispCurr, fxRates, inrRate)
    }
    val cardComparison = remember(filteredTransactions, cards, dispCurr, fxRates, inrRate) {
        ExpenseIntelligenceEngine.buildCardComparison(filteredTransactions, cards, dispCurr, fxRates, inrRate)
    }
    val weeklyPattern = remember(filteredTransactions, dispCurr, fxRates, inrRate) {
        ExpenseIntelligenceEngine.buildWeeklyPattern(filteredTransactions, dispCurr, fxRates, inrRate)
    }
    val topMerchants = remember(filteredTransactions, rules, dispCurr, fxRates, inrRate) {
        ExpenseIntelligenceEngine.computeTopMerchants(filteredTransactions, rules, limit = 8, displayCurrency = dispCurr, fxRatesFromUsd = fxRates, usdToInrRate = inrRate)
    }
    val monthlyCategoryData = remember(filteredTransactions, dispCurr, fxRates, inrRate) {
        ExpenseIntelligenceEngine.buildMonthlyCategoryComparison(filteredTransactions, monthsBack = 4, topCategoryCount = 4, displayCurrency = dispCurr, fxRatesFromUsd = fxRates, usdToInrRate = inrRate)
    }
    val fixedVsVar = remember(filteredTransactions, dispCurr, fxRates, inrRate) {
        ExpenseIntelligenceEngine.buildFixedVsVariable(filteredTransactions, dispCurr, fxRates, inrRate)
    }
    val defaultYm = remember(filteredTransactions) {
        filteredTransactions.maxOfOrNull { it.transactionDate.take(7) }?.takeIf { it.length == 7 }
            ?: CardWiseEngine.todayIso().take(7)
    }
    var heatmapYm by remember(defaultYm) { mutableStateOf(defaultYm) }
    val heatmapDays = remember(filteredTransactions, heatmapYm, dispCurr, fxRates, inrRate) {
        ExpenseIntelligenceEngine.buildSpendingHeatmap(filteredTransactions, heatmapYm, dispCurr, fxRates, inrRate)
    }
    val refundFeeSummary = remember(filteredTransactions, dispCurr, fxRates, inrRate) {
        ExpenseIntelligenceEngine.buildRefundFeeSummary(filteredTransactions, dispCurr, fxRates, inrRate)
    }
    val cumulativePoints = remember(filteredTransactions, dispCurr, fxRates, inrRate) {
        ExpenseIntelligenceEngine.buildCumulativeSpending(filteredTransactions, dispCurr, fxRates, inrRate)
    }

    var drillTitle by remember { mutableStateOf<String?>(null) }
    var drillTxs by remember { mutableStateOf<List<CardTransaction>>(emptyList()) }

    fun openDrill(title: String, txs: List<CardTransaction>) {
        drillTitle = title
        drillTxs = txs
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .testTag("expense_analytics_tab"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (filteredTransactions.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .livelyCardSurface(shape = RoundedCornerShape(22.dp))
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("No analytics data for this filter", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    TextButton(onClick = onClearFilters, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Text("Reset Filters")
                    }
                }
            }
            return@LazyColumn
        }

        // Chart 1: Monthly Spending Trend (Current Year vs Prior Year)
        item {
            var inspectedMonthIdx by remember(monthlyTrend) { mutableStateOf<Int?>(null) }
            ChartContainerCard(
                title = "1. Monthly Spending Trend",
                subtitle = "Current period vs prior year • Tap chart or month pill to inspect"
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(3 to "3M", 6 to "6M", 12 to "12M").forEach { (months, label) ->
                        val selected = trendMonthsBack == months
                        FilterChip(
                            selected = selected,
                            onClick = { trendMonthsBack = months },
                            label = { Text(label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CobaltSecondary.copy(alpha = 0.22f),
                                selectedLabelColor = if (style.isDark) Color.White else MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }
                val maxVal = (monthlyTrend.maxOfOrNull { maxOf(it.currentAmount, it.priorYearAmount) } ?: 1.0).coerceAtLeast(1.0)
                val gridLineColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                val selectedMonth = inspectedMonthIdx?.let { monthlyTrend.getOrNull(it) }
                AnimatedVisibility(
                    visible = selectedMonth != null,
                    enter = CardWiseMotion.accordionEnter(reducedMotion),
                    exit = CardWiseMotion.accordionExit(reducedMotion)
                ) {
                    if (selectedMonth != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = style.spendingWidget.innerSurface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = selectedMonth.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = style.spendingWidget.ink
                                )
                                Text(
                                    text = "Now ${fmt(selectedMonth.currentAmount)} • Prior ${fmt(selectedMonth.priorYearAmount)}",
                                    style = MaterialTheme.typography.labelSmall.asFinancialAmount(fontWeight = FontWeight.SemiBold),
                                    color = EmeraldPrimary
                                )
                            }
                        }
                    }
                }
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(192.dp)
                        .pointerInput(monthlyTrend) {
                            detectTapGestures { offset ->
                                if (monthlyTrend.size >= 2 && size.width > 0) {
                                    val stepX = size.width.toFloat() / (monthlyTrend.size - 1).coerceAtLeast(1)
                                    val idx = (offset.x / stepX).roundToInt().coerceIn(0, monthlyTrend.lastIndex)
                                    inspectedMonthIdx = if (inspectedMonthIdx == idx) null else idx
                                }
                            }
                        }
                ) {
                    // Subtle reference gridlines
                    listOf(0.22f, 0.54f, 0.88f).forEach { frac ->
                        val y = size.height * frac
                        drawLine(
                            color = gridLineColor,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.dp.toPx()
                        )
                    }
                    if (monthlyTrend.size >= 2) {
                        val stepX = size.width / (monthlyTrend.size - 1).coerceAtLeast(1)
                        val baselineY = size.height * 0.90f
                        val curPts = monthlyTrend.mapIndexed { i, pt ->
                            Offset(i * stepX, (size.height * (0.90f - (pt.currentAmount / maxVal).toFloat() * 0.78f)))
                        }
                        val prevPts = monthlyTrend.mapIndexed { i, pt ->
                            Offset(i * stepX, (size.height * (0.90f - (pt.priorYearAmount / maxVal).toFloat() * 0.78f)))
                        }

                        val prevPath = buildSmoothBezierPath(prevPts)
                        val curPath = buildSmoothBezierPath(curPts)
                        val curFill = Path().apply {
                            addPath(curPath)
                            lineTo(curPts.last().x, baselineY)
                            lineTo(curPts.first().x, baselineY)
                            close()
                        }

                        clipRect(right = size.width * chartProgress.value) {
                            drawPath(
                                path = curFill,
                                brush = Brush.verticalGradient(
                                    colors = listOf(EmeraldPrimary.copy(alpha = 0.24f), Color.Transparent),
                                    startY = 0f,
                                    endY = baselineY
                                )
                            )
                            drawPath(prevPath, color = AmberBright.copy(alpha = 0.78f), style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round))
                            drawPath(curPath, color = EmeraldPrimary, style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))

                            curPts.forEachIndexed { idx, pt ->
                                val isSel = inspectedMonthIdx == idx
                                if (isSel) {
                                    drawCircle(color = EmeraldPrimary.copy(alpha = 0.22f), radius = 9.5.dp.toPx(), center = pt)
                                }
                                drawCircle(color = EmeraldPrimary, radius = if (isSel) 5.5.dp.toPx() else 4.dp.toPx(), center = pt)
                                drawCircle(color = Color.White, radius = if (isSel) 2.2.dp.toPx() else 1.6.dp.toPx(), center = pt)
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ChartLegendDot(color = EmeraldPrimary, label = "Current Period")
                    ChartLegendDot(color = AmberBright, label = "Prior Year")
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    monthlyTrend.forEachIndexed { idx, mp ->
                        val isSel = inspectedMonthIdx == idx
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSel) EmeraldPrimary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    inspectedMonthIdx = idx
                                    openDrill(
                                        "Purchases in ${mp.label}",
                                        filteredTransactions.filter { it.transactionDate.startsWith(mp.yearMonth) }
                                    )
                                }
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                Text(mp.label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    fmt(mp.currentAmount),
                                    style = MaterialTheme.typography.labelSmall.asFinancialAmount(fontWeight = FontWeight.SemiBold)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Chart 2: Expense Category Breakdown (Donut + Interactive Rows)
        item {
            ChartContainerCard(
                title = "2. Expense Category Breakdown",
                subtitle = "Split-aware net purchases • Tap any category to view transactions"
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val stackDonut = maxWidth < 380.dp
                    val topDonut = categorySlices.take(6)
                    val totalDonut = topDonut.sumOf { it.amount }.coerceAtLeast(1.0)

                    val donutBox: @Composable () -> Unit = {
                        Box(
                            modifier = Modifier.size(if (stackDonut) 124.dp else 132.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val strokeW = 24.dp.toPx()
                                var startAngle = -90f
                                topDonut.forEachIndexed { idx, slice ->
                                    val sweep = ((slice.amount / totalDonut) * 360.0).toFloat() * chartProgress.value
                                    if (sweep > 0.5f) {
                                        drawArc(
                                            color = CHART_PALETTE[idx % CHART_PALETTE.size],
                                            startAngle = startAngle,
                                            sweepAngle = (sweep - 2.2f).coerceAtLeast(1.5f),
                                            useCenter = false,
                                            topLeft = Offset(strokeW / 2, strokeW / 2),
                                            size = Size(size.width - strokeW, size.height - strokeW),
                                            style = Stroke(width = strokeW, cap = StrokeCap.Butt)
                                        )
                                    }
                                    startAngle += ((slice.amount / totalDonut) * 360.0).toFloat()
                                }
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${categorySlices.size}",
                                    style = MaterialTheme.typography.titleMedium.asFinancialAmount()
                                )
                                Text(
                                    text = "Categories",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    val legendCol: @Composable (Modifier) -> Unit = { legendMod ->
                        Column(modifier = legendMod, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            categorySlices.take(6).forEachIndexed { idx, slice ->
                                val c = CHART_PALETTE[idx % CHART_PALETTE.size]
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            openDrill(
                                                CardCategories.displayLabel(slice.category),
                                                filteredTransactions.filter {
                                                    CardCategories.normalize(it.category) == slice.category ||
                                                        ExpenseIntelligenceEngine.parseSplits(it).any { s -> s.category == slice.category }
                                                }
                                            )
                                        }
                                        .padding(horizontal = 4.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(c))
                                        Text(
                                            CardCategories.displayLabel(slice.category),
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        "${"%.0f".format(slice.percent)}% • ${fmt(slice.amount)}",
                                        style = MaterialTheme.typography.labelSmall.asFinancialAmount(),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }

                    if (stackDonut) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            donutBox()
                            legendCol(Modifier.fillMaxWidth())
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            donutBox()
                            legendCol(Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Chart 3: Credit Card Spending Comparison
        item {
            ChartContainerCard(
                title = "3. Credit Card Spending Comparison",
                subtitle = "Net spend, refunds & fees by card • Tap bar to view card activity"
            ) {
                val maxCardSpend = (cardComparison.maxOfOrNull { it.netSpend } ?: 1.0).coerceAtLeast(1.0)
                cardComparison.forEach { cs ->
                    val frac = (cs.netSpend / maxCardSpend).toFloat().coerceIn(0f, 1f)
                    val cardColor = parseCardColor(cs.colorHex)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                openDrill(
                                    "${cs.cardName} (${cs.lastFour})",
                                    filteredTransactions.filter { it.cardId == cs.cardId }
                                )
                            },
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${cs.bankName} ${cs.cardName}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(fmt(cs.netSpend), style = MaterialTheme.typography.labelLarge.asFinancialAmount())
                        }
                        LinearProgressIndicator(
                            progress = { frac * chartProgress.value },
                            color = cardColor,
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                        )
                        Text(
                            "${cs.transactionCount} purchases • Refunds ${fmt(cs.refunds)} • Fees/Int ${fmt(cs.feesAndInterest)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Chart 4: Weekly Spending Pattern (Mon-Sun)
        item {
            val peakDay = weeklyPattern.maxByOrNull { it.totalSpend }
            val weekdayAvg = weeklyPattern.take(5).map { it.totalSpend }.average()
            val weekendAvg = weeklyPattern.drop(5).map { it.totalSpend }.average()
            ChartContainerCard(
                title = "4. Weekly Spending Pattern (Mon–Sun)",
                subtitle = "Peak day: ${peakDay?.label ?: "-"} • Weekday avg ${fmt(weekdayAvg)} vs Weekend ${fmt(weekendAvg)} • Tap bar to inspect"
            ) {
                val maxDay = (weeklyPattern.maxOfOrNull { it.totalSpend } ?: 1.0).coerceAtLeast(1.0)
                Row(
                    modifier = Modifier.fillMaxWidth().height(176.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    weeklyPattern.forEach { day ->
                        val hFrac = (day.totalSpend / maxDay).toFloat().coerceIn(0.05f, 1f)
                        val isPeak = peakDay?.dayIndex == day.dayIndex && day.totalSpend > 0
                        val compactSpend = when {
                            day.totalSpend <= 0.0 -> ""
                            day.totalSpend >= 1000.0 -> "$dispSym${"%.1fk".format(day.totalSpend / 1000.0)}"
                            else -> "$dispSym${day.totalSpend.toInt()}"
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = day.totalSpend > 0.0) {
                                    openDrill(
                                        "${day.label} Purchases",
                                        filteredTransactions.filter { tx ->
                                            !tx.deletedAudit && !tx.excludeFromAnalytics &&
                                                CardTransactionTypes.isPurchaseSpending(tx.transactionType) &&
                                                isoWeekdayIndexMon0(tx.transactionDate) == day.dayIndex
                                        }
                                    )
                                }
                                .padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            Text(
                                text = compactSpend,
                                style = MaterialTheme.typography.labelSmall.asFinancialAmount(
                                    fontSize = 11.sp,
                                    fontWeight = if (isPeak) FontWeight.Bold else FontWeight.SemiBold
                                ),
                                color = if (isPeak) CobaltSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                            Spacer(Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.72f)
                                    .height((116.dp * hFrac * chartProgress.value).coerceAtLeast(8.dp))
                                    .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                    .background(
                                        Brush.verticalGradient(
                                            colors = if (isPeak) {
                                                listOf(CobaltSecondary, CobaltSecondary.copy(alpha = 0.72f))
                                            } else {
                                                listOf(EmeraldPrimary.copy(alpha = 0.85f), EmeraldPrimary.copy(alpha = 0.45f))
                                            }
                                        )
                                    )
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(day.label, style = MaterialTheme.typography.labelSmall, fontWeight = if (isPeak) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
            }
        }

        // Chart 5: Top Merchants Spending Analysis
        item {
            ChartContainerCard(
                title = "5. Top Merchants Analysis",
                subtitle = "Consolidated merchant spend • Tap a merchant to inspect purchases"
            ) {
                val maxMerch = (topMerchants.maxOfOrNull { it.totalSpend } ?: 1.0).coerceAtLeast(1.0)
                topMerchants.forEach { m ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                openDrill(
                                    m.merchant,
                                    filteredTransactions.filter {
                                        ExpenseIntelligenceEngine.normalizeMerchantName(it.merchant, rules) == m.merchant
                                    }
                                )
                            },
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${m.merchant} (${m.transactionCount}x)", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(fmt(m.totalSpend), style = MaterialTheme.typography.labelLarge.asFinancialAmount())
                        }
                        LinearProgressIndicator(
                            progress = { ((m.totalSpend / maxMerch).toFloat().coerceIn(0f, 1f)) * chartProgress.value },
                            color = CobaltSecondary,
                            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp))
                        )
                    }
                }
            }
        }

        // Chart 6: Monthly Category Comparison
        item {
            val (topCats, monthRows) = monthlyCategoryData
            ChartContainerCard(
                title = "6. Monthly Category Comparison",
                subtitle = "Multi-month comparison across top categories • Tap a month to view purchases"
            ) {
                if (topCats.isEmpty()) {
                    Text("Not enough categorized purchases yet.", style = MaterialTheme.typography.bodySmall)
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        topCats.forEachIndexed { idx, cat ->
                            ChartLegendDot(color = CHART_PALETTE[idx % CHART_PALETTE.size], label = CardCategories.displayLabel(cat))
                        }
                    }
                    val maxTotal = (monthRows.maxOfOrNull { it.categoryAmounts.values.sum() } ?: 1.0).coerceAtLeast(1.0)
                    monthRows.forEach { row ->
                        val rowTotal = row.categoryAmounts.values.sum()
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    openDrill(
                                        "${row.label} Purchases",
                                        filteredTransactions.filter {
                                            !it.deletedAudit && !it.excludeFromAnalytics &&
                                                CardTransactionTypes.isPurchaseSpending(it.transactionType) &&
                                                it.transactionDate.startsWith(row.yearMonth)
                                        }
                                    )
                                }
                                .padding(vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(row.label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                Text(fmt(rowTotal), style = MaterialTheme.typography.labelMedium.asFinancialAmount())
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(18.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                if (rowTotal > 0) {
                                    topCats.forEachIndexed { idx, cat ->
                                        val amt = row.categoryAmounts[cat] ?: 0.0
                                        if (amt > 0.0) {
                                            Box(
                                                modifier = Modifier
                                                    .weight((amt / maxTotal).toFloat().coerceAtLeast(0.01f))
                                                    .height(18.dp)
                                                    .background(CHART_PALETTE[idx % CHART_PALETTE.size])
                                            )
                                        }
                                    }
                                    val rem = ((maxTotal - rowTotal) / maxTotal).toFloat()
                                    if (rem > 0.01f) Spacer(Modifier.weight(rem))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Chart 7: Fixed vs Variable Expenses
        item {
            fun openFixedDrill() {
                openDrill(
                    "Fixed & Recurring Expenses",
                    filteredTransactions.filter {
                        !it.deletedAudit && !it.excludeFromAnalytics &&
                            CardTransactionTypes.isPurchaseSpending(it.transactionType) &&
                            isFixedExpenseTx(it)
                    }
                )
            }
            fun openVariableDrill() {
                openDrill(
                    "Variable Discretionary Purchases",
                    filteredTransactions.filter {
                        !it.deletedAudit && !it.excludeFromAnalytics &&
                            CardTransactionTypes.isPurchaseSpending(it.transactionType) &&
                            !isFixedExpenseTx(it)
                    }
                )
            }
            ChartContainerCard(
                title = "7. Fixed vs Variable Expenses",
                subtitle = "Recurring bills/insurance/utilities vs discretionary • Tap segment to inspect"
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(26.dp).clip(RoundedCornerShape(13.dp))
                ) {
                    val fWeight = (fixedVsVar.fixedPercent / 100.0).toFloat().coerceIn(0.05f, 0.95f)
                    val vWeight = (1f - fWeight).coerceAtLeast(0.05f)
                    Box(
                        modifier = Modifier
                            .weight(fWeight)
                            .height(26.dp)
                            .background(CobaltSecondary)
                            .clickable { openFixedDrill() }
                    )
                    Box(
                        modifier = Modifier
                            .weight(vWeight)
                            .height(26.dp)
                            .background(EmeraldPrimary)
                            .clickable { openVariableDrill() }
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { openFixedDrill() }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        ChartLegendDot(color = CobaltSecondary, label = "Fixed (${"%.0f".format(fixedVsVar.fixedPercent)}%)")
                        Text(
                            fmt(fixedVsVar.fixedAmount),
                            style = MaterialTheme.typography.titleSmall.asFinancialAmount()
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.End,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { openVariableDrill() }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        ChartLegendDot(color = EmeraldPrimary, label = "Variable (${"%.0f".format(fixedVsVar.variablePercent)}%)")
                        Text(
                            fmt(fixedVsVar.variableAmount),
                            style = MaterialTheme.typography.titleSmall.asFinancialAmount()
                        )
                    }
                }
            }
        }

        // Chart 8: Spending Heatmap (Calendar Month Grid)
        item {
            ChartContainerCard(
                title = "8. Monthly Spending Heatmap",
                subtitle = "Tap any highlighted day to view daily purchases"
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { heatmapYm = shiftYearMonth(heatmapYm, -1) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month")
                    }
                    Text(heatmapYm, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                    IconButton(
                        onClick = { heatmapYm = shiftYearMonth(heatmapYm, 1) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month")
                    }
                }
                val maxDayAmt = (heatmapDays.maxOfOrNull { it.totalSpend } ?: 1.0).coerceAtLeast(1.0)
                val firstDayOffset = remember(heatmapYm) { firstDaySundayOffset(heatmapYm) }
                val paddedDays = remember(heatmapDays, firstDayOffset) {
                    List(firstDayOffset) { null } + heatmapDays
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("S", "M", "T", "W", "T", "F", "S").forEach { wd ->
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            Text(
                                text = wd,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                AnimatedContent(
                    targetState = heatmapYm,
                    transitionSpec = {
                        fadeIn(tween(CardWiseMotion.duration(CardWiseMotion.StandardMs, reducedMotion), easing = CardWiseMotion.EnterEasing)) togetherWith
                            fadeOut(tween(CardWiseMotion.duration(CardWiseMotion.FastMs, reducedMotion), easing = CardWiseMotion.ExitEasing))
                    },
                    label = "heatmap_month_anim"
                ) { _ ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        paddedDays.chunked(7).forEach { week ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                week.forEach { d ->
                                    if (d == null) {
                                        Spacer(Modifier.weight(1f).height(48.dp))
                                    } else {
                                        val intensity = (d.totalSpend / maxDayAmt).toFloat().coerceIn(0f, 1f)
                                        val bg = if (d.totalSpend <= 0.0) {
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                        } else {
                                            EmeraldPrimary.copy(alpha = (0.22f + intensity * 0.78f).coerceIn(0.22f, 1f))
                                        }
                                        val compactDaySpend = when {
                                            d.totalSpend <= 0.0 -> ""
                                            d.totalSpend >= 1000.0 -> "$dispSym${"%.1f".format(d.totalSpend / 1000.0)}k"
                                            else -> "$dispSym${d.totalSpend.toInt()}"
                                        }
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(bg)
                                                .clickable(enabled = d.txCount > 0) {
                                                    openDrill(
                                                        "Purchases on ${d.isoDate}",
                                                        filteredTransactions.filter { it.transactionDate == d.isoDate }
                                                    )
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text(
                                                    text = "${d.dayOfMonth}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (intensity > 0.55f) Color.White else MaterialTheme.colorScheme.onSurface
                                                )
                                                if (compactDaySpend.isNotEmpty()) {
                                                    Text(
                                                        text = compactDaySpend,
                                                        style = MaterialTheme.typography.labelSmall.asFinancialAmount(
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.SemiBold
                                                        ),
                                                        color = if (intensity > 0.55f) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                repeat(7 - week.size) { Spacer(Modifier.weight(1f).height(48.dp)) }
                            }
                        }
                    }
                }
            }
        }

        // Chart 9: Refund, Fee, Interest & Payment Reconciliation
        item {
            val activeTxs = remember(filteredTransactions) {
                filteredTransactions.filter { !it.deletedAudit && !it.excludeFromAnalytics }
            }
            ChartContainerCard(
                title = "9. Refunds, Fees, Interest & Payments",
                subtitle = "Card bill payments are excluded from spending totals • Tap any row to view"
            ) {
                MetricKeyValueRow(
                    label = "Gross Purchases",
                    value = fmt(refundFeeSummary.grossPurchases),
                    valueColor = MaterialTheme.colorScheme.onSurface,
                    onClick = {
                        openDrill(
                            "Gross Purchases",
                            activeTxs.filter { CardTransactionTypes.isPurchaseSpending(it.transactionType) }
                        )
                    }
                )
                MetricKeyValueRow(
                    label = "Refunds & Reversals (-)",
                    value = "-${fmt(refundFeeSummary.refundsAndReversals)}",
                    valueColor = EmeraldPrimary,
                    onClick = {
                        openDrill(
                            "Refunds & Reversals",
                            activeTxs.filter { CardTransactionTypes.isSpendReduction(it.transactionType) }
                        )
                    }
                )
                HorizontalDivider()
                MetricKeyValueRow(
                    label = "Net Purchase Spend",
                    value = fmt(refundFeeSummary.netPurchases),
                    valueColor = MaterialTheme.colorScheme.primary,
                    onClick = {
                        openDrill(
                            "Purchase & Refund Activity",
                            activeTxs.filter {
                                CardTransactionTypes.isPurchaseSpending(it.transactionType) ||
                                    CardTransactionTypes.isSpendReduction(it.transactionType)
                            }
                        )
                    }
                )
                MetricKeyValueRow(
                    label = "Fees Charged",
                    value = fmt(refundFeeSummary.feesPaid),
                    valueColor = if (refundFeeSummary.feesPaid > 0) CrimsonError else MaterialTheme.colorScheme.onSurfaceVariant,
                    onClick = {
                        openDrill(
                            "Fees Charged",
                            activeTxs.filter {
                                CardTransactionTypes.normalize(it.transactionType) in setOf(
                                    "ANNUAL_FEE",
                                    "LATE_PAYMENT_FEE",
                                    "FOREIGN_TRANSACTION_FEE"
                                )
                            }
                        )
                    }
                )
                MetricKeyValueRow(
                    label = "Interest Charged",
                    value = fmt(refundFeeSummary.interestPaid),
                    valueColor = if (refundFeeSummary.interestPaid > 0) CrimsonError else MaterialTheme.colorScheme.onSurfaceVariant,
                    onClick = {
                        openDrill(
                            "Interest Charges",
                            activeTxs.filter { CardTransactionTypes.normalize(it.transactionType) == "INTEREST_CHARGE" }
                        )
                    }
                )
                MetricKeyValueRow(
                    label = "Cashback / Reward Credits",
                    value = fmt(refundFeeSummary.rewardCredits),
                    valueColor = EmeraldPrimary,
                    onClick = {
                        openDrill(
                            "Cashback & Reward Credits",
                            activeTxs.filter { CardTransactionTypes.normalize(it.transactionType) == "CASHBACK_REWARD_CREDIT" }
                        )
                    }
                )
                MetricKeyValueRow(
                    label = "Card Payments (Excluded)",
                    value = fmt(refundFeeSummary.paymentsMade),
                    valueColor = CobaltSecondary,
                    onClick = {
                        openDrill(
                            "Card Bill Payments (Excluded)",
                            activeTxs.filter { CardTransactionTypes.isPayment(it.transactionType) }
                        )
                    }
                )
            }
        }

        // Chart 10: Cumulative Spending Comparison (YTD vs Prior Year)
        item {
            var inspectedCumIdx by remember(cumulativePoints) { mutableStateOf<Int?>(null) }
            val inspectedCum = inspectedCumIdx?.let { cumulativePoints.getOrNull(it) }
            ChartContainerCard(
                title = "10. Cumulative Spending (YTD vs Prior Year)",
                subtitle = "Running net purchase curve • Tap chart to inspect milestone"
            ) {
                AnimatedVisibility(
                    visible = inspectedCum != null,
                    enter = CardWiseMotion.accordionEnter(reducedMotion),
                    exit = CardWiseMotion.accordionExit(reducedMotion)
                ) {
                    if (inspectedCum != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = style.spendingWidget.innerSurface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = inspectedCum.dayLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = style.spendingWidget.ink
                                )
                                Text(
                                    text = "YTD ${fmt(inspectedCum.currentYearCumulative)} • Prior ${fmt(inspectedCum.priorYearCumulative)}",
                                    style = MaterialTheme.typography.labelSmall.asFinancialAmount(fontWeight = FontWeight.SemiBold),
                                    color = CobaltSecondary
                                )
                            }
                        }
                    }
                }
                val maxCum = (cumulativePoints.maxOfOrNull { maxOf(it.currentYearCumulative, it.priorYearCumulative) } ?: 1.0).coerceAtLeast(1.0)
                val cumGridColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(182.dp)
                        .pointerInput(cumulativePoints) {
                            detectTapGestures { offset ->
                                if (cumulativePoints.size >= 2 && size.width > 0) {
                                    val stepX = size.width.toFloat() / (cumulativePoints.size - 1).coerceAtLeast(1)
                                    val idx = (offset.x / stepX).roundToInt().coerceIn(0, cumulativePoints.lastIndex)
                                    inspectedCumIdx = if (inspectedCumIdx == idx) null else idx
                                }
                            }
                        }
                ) {
                    listOf(0.24f, 0.56f, 0.88f).forEach { frac ->
                        val y = size.height * frac
                        drawLine(cumGridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                    }
                    if (cumulativePoints.size >= 2) {
                        val stepX = size.width / (cumulativePoints.size - 1).coerceAtLeast(1)
                        val baselineY = size.height * 0.90f
                        val curPts = cumulativePoints.mapIndexed { i, pt ->
                            Offset(i * stepX, size.height * (0.90f - (pt.currentYearCumulative / maxCum).toFloat() * 0.78f))
                        }
                        val prevPts = cumulativePoints.mapIndexed { i, pt ->
                            Offset(i * stepX, size.height * (0.90f - (pt.priorYearCumulative / maxCum).toFloat() * 0.78f))
                        }
                        val pPath = buildSmoothBezierPath(prevPts)
                        val cPath = buildSmoothBezierPath(curPts)
                        val cFill = Path().apply {
                            addPath(cPath)
                            lineTo(curPts.last().x, baselineY)
                            lineTo(curPts.first().x, baselineY)
                            close()
                        }
                        clipRect(right = size.width * chartProgress.value) {
                            drawPath(
                                path = cFill,
                                brush = Brush.verticalGradient(
                                    colors = listOf(CobaltSecondary.copy(alpha = 0.24f), Color.Transparent),
                                    startY = 0f,
                                    endY = baselineY
                                )
                            )
                            drawPath(pPath, color = AmberBright.copy(alpha = 0.80f), style = Stroke(width = 2.4.dp.toPx()))
                            drawPath(cPath, color = CobaltSecondary, style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                            val focusIdx = inspectedCumIdx ?: curPts.lastIndex
                            val focusPt = curPts[focusIdx]
                            if (inspectedCumIdx != null) {
                                drawLine(
                                    color = CobaltSecondary.copy(alpha = 0.35f),
                                    start = Offset(focusPt.x, 0f),
                                    end = Offset(focusPt.x, baselineY),
                                    strokeWidth = 1.5.dp.toPx()
                                )
                            }
                            drawCircle(color = CobaltSecondary.copy(alpha = 0.22f), radius = 9.dp.toPx(), center = focusPt)
                            drawCircle(color = CobaltSecondary, radius = 4.5.dp.toPx(), center = focusPt)
                            drawCircle(color = Color.White, radius = 2.dp.toPx(), center = focusPt)
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(cumulativePoints.firstOrNull()?.dayLabel ?: "Jan", style = MaterialTheme.typography.labelSmall)
                    Text("Mid-Year", style = MaterialTheme.typography.labelSmall)
                    Text(
                        "YTD: ${fmt(cumulativePoints.lastOrNull()?.currentYearCumulative ?: 0.0)}",
                        style = MaterialTheme.typography.labelSmall.asFinancialAmount()
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ChartLegendDot(color = CobaltSecondary, label = "Current Year Cumulative")
                    ChartLegendDot(color = AmberBright, label = "Prior Year Cumulative")
                }
            }
        }
    }

    if (drillTitle != null) {
        AlertDialog(
            onDismissRequest = { drillTitle = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            title = {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(drillTitle!!, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    IconButton(onClick = { drillTitle = null }, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Default.Close, contentDescription = "Close drill-down")
                    }
                }
            },
            text = {
                AnimatedModalBody {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (drillTxs.isEmpty()) {
                            Text("No matching transactions in this selection.", style = MaterialTheme.typography.bodySmall)
                        } else {
                            drillTxs.forEach { tx ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                                        CategoryIconBadge(category = tx.category, size = 30.dp)
                                        Column {
                                            Text(tx.merchant, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("${tx.transactionDate} • ${CardTransactionTypes.displayLabel(tx.transactionType)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    Text(
                                        GlobalCurrencyFormatter.format(tx.amount, tx.currency.ifBlank { dispCurr }, profile.numberLocaleTag, profile.countryCode),
                                        style = MaterialTheme.typography.labelLarge.asFinancialAmount()
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { drillTitle = null }, modifier = Modifier.minimumInteractiveComponentSize()) { Text("Done") }
            }
        )
    }
}

@Composable
private fun ChartContainerCard(
    title: String,
    subtitle: String,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .livelyCardSurface(shape = RoundedCornerShape(22.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        content()
    }
}

@Composable
private fun ChartLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun MetricKeyValueRow(
    label: String,
    value: String,
    valueColor: Color,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onClick)
                        .padding(horizontal = 4.dp, vertical = 6.dp)
                } else {
                    Modifier.padding(vertical = 4.dp)
                }
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall.asFinancialAmount(), color = valueColor)
    }
}

private fun isoWeekdayIndexMon0(isoDate: String): Int? {
    val parsed = runCatching { SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(isoDate) }.getOrNull() ?: return null
    val cal = Calendar.getInstance().apply { time = parsed }
    return (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7
}

private fun firstDaySundayOffset(ym: String): Int {
    val parsed = runCatching { SimpleDateFormat("yyyy-MM-dd", Locale.US).parse("$ym-01") }.getOrNull() ?: return 0
    val cal = Calendar.getInstance().apply { time = parsed }
    return (cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY).coerceIn(0, 6)
}

private fun isFixedExpenseTx(tx: CardTransaction): Boolean {
    val m = tx.merchant.lowercase(Locale.US)
    val isHousingRent = "rent" in m || "mortgage" in m
    return isHousingRent || ExpenseIntelligenceEngine.parseSplits(tx).any { it.category in CardCategories.FIXED_CATEGORIES }
}

private fun buildSmoothBezierPath(points: List<Offset>): Path {
    return Path().apply {
        if (points.isEmpty()) return@apply
        moveTo(points.first().x, points.first().y)
        if (points.size == 1) return@apply
        for (i in 0 until points.lastIndex) {
            val p0 = points[i]
            val p1 = points[i + 1]
            val midX = (p0.x + p1.x) / 2f
            cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
        }
    }
}

private fun shiftYearMonth(ym: String, deltaMonths: Int): String {
    val fmt = SimpleDateFormat("yyyy-MM", Locale.US)
    val parsed = runCatching { fmt.parse(ym) }.getOrNull() ?: return ym
    val cal = Calendar.getInstance().apply {
        time = parsed
        add(Calendar.MONTH, deltaMonths)
    }
    return fmt.format(cal.time)
}
