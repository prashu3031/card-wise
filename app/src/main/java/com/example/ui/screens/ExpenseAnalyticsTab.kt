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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.PathEffect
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
    val fmtCompact: (Double) -> String = { amt ->
        when {
            amt >= 1000.0 -> "$dispSym${"%.1fk".format(amt / 1000.0)}"
            amt == 0.0 -> "${dispSym}0"
            else -> "$dispSym${amt.roundToInt()}"
        }
    }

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
        verticalArrangement = Arrangement.spacedBy(12.dp)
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

        // Monthly Spending Trend
        item {
            var inspectedMonthIdx by remember(monthlyTrend) { mutableStateOf<Int?>(null) }
            val totalPeriodSpend = remember(monthlyTrend) { monthlyTrend.sumOf { it.currentAmount } }
            ChartContainerCard(
                title = "Monthly Spending Trend",
                trailingBadge = fmtCompact(totalPeriodSpend),
                trailingBadgeColor = EmeraldPrimary
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(3 to "3M", 6 to "6M", 12 to "12M").forEach { (months, label) ->
                            val selected = trendMonthsBack == months
                            FilterChip(
                                selected = selected,
                                onClick = { trendMonthsBack = months },
                                label = {
                                    Text(
                                        label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EmeraldPrimary.copy(alpha = 0.16f),
                                    selectedLabelColor = if (style.isDark) Color.White else EmeraldPrimary
                                ),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ChartLegendDot(color = EmeraldPrimary, label = "Now")
                        ChartLegendDot(color = AmberBright, label = "Prior")
                    }
                }
                val maxVal = (monthlyTrend.maxOfOrNull { maxOf(it.currentAmount, it.priorYearAmount) } ?: 1.0).coerceAtLeast(1.0)
                val gridLineColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)
                val selectedMonth = inspectedMonthIdx?.let { monthlyTrend.getOrNull(it) }
                AnimatedVisibility(
                    visible = selectedMonth != null,
                    enter = CardWiseMotion.accordionEnter(reducedMotion),
                    exit = CardWiseMotion.accordionExit(reducedMotion)
                ) {
                    if (selectedMonth != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = EmeraldPrimary.copy(alpha = 0.10f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    openDrill(
                                        "Purchases in ${selectedMonth.label}",
                                        filteredTransactions.filter { it.transactionDate.startsWith(selectedMonth.yearMonth) }
                                    )
                                }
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
                                    text = "Now ${fmt(selectedMonth.currentAmount)}  •  Prior ${fmt(selectedMonth.priorYearAmount)}",
                                    style = MaterialTheme.typography.labelSmall.asFinancialAmount(fontWeight = FontWeight.SemiBold),
                                    color = EmeraldPrimary
                                )
                            }
                        }
                    }
                }
                val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f) }
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(186.dp)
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
                    val padH = 8.dp.toPx()
                    val plotW = (size.width - padH * 2).coerceAtLeast(1f)
                    val baselineY = size.height * 0.90f
                    listOf(0.20f, 0.55f, 0.90f).forEach { frac ->
                        val y = size.height * frac
                        drawLine(
                            color = gridLineColor,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = if (frac < 0.89f) dashEffect else null
                        )
                    }
                    if (monthlyTrend.size >= 2) {
                        val stepX = plotW / (monthlyTrend.size - 1).coerceAtLeast(1)
                        val curPts = monthlyTrend.mapIndexed { i, pt ->
                            Offset(padH + i * stepX, size.height * (0.90f - (pt.currentAmount / maxVal).toFloat() * 0.78f))
                        }
                        val prevPts = monthlyTrend.mapIndexed { i, pt ->
                            Offset(padH + i * stepX, size.height * (0.90f - (pt.priorYearAmount / maxVal).toFloat() * 0.78f))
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
                                    colors = listOf(EmeraldPrimary.copy(alpha = 0.28f), EmeraldPrimary.copy(alpha = 0.01f)),
                                    startY = 0f,
                                    endY = baselineY
                                )
                            )
                            drawPath(
                                prevPath,
                                color = AmberBright.copy(alpha = 0.80f),
                                style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, pathEffect = dashEffect)
                            )
                            drawPath(
                                curPath,
                                color = EmeraldPrimary,
                                style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                            inspectedMonthIdx?.let { sel ->
                                val pt = curPts.getOrNull(sel)
                                if (pt != null) {
                                    drawLine(
                                        color = EmeraldPrimary.copy(alpha = 0.35f),
                                        start = Offset(pt.x, 8.dp.toPx()),
                                        end = Offset(pt.x, baselineY),
                                        strokeWidth = 1.5.dp.toPx(),
                                        pathEffect = dashEffect
                                    )
                                }
                            }
                            curPts.forEachIndexed { idx, pt ->
                                val isSel = inspectedMonthIdx == idx
                                if (isSel) {
                                    drawCircle(color = EmeraldPrimary.copy(alpha = 0.24f), radius = 10.dp.toPx(), center = pt)
                                }
                                drawCircle(color = EmeraldPrimary, radius = if (isSel) 5.5.dp.toPx() else 3.8.dp.toPx(), center = pt)
                                drawCircle(color = Color.White, radius = if (isSel) 2.3.dp.toPx() else 1.5.dp.toPx(), center = pt)
                            }
                        }
                    }
                }
                // Clean inline x-axis month labels instead of bulky wrapped pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val labelStep = if (monthlyTrend.size > 7) 2 else 1
                    monthlyTrend.forEachIndexed { idx, mp ->
                        if (idx % labelStep == 0 || idx == monthlyTrend.lastIndex) {
                            val isSel = inspectedMonthIdx == idx
                            Text(
                                text = mp.label.substringBefore(" "),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSel) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        inspectedMonthIdx = idx
                                        openDrill(
                                            "Purchases in ${mp.label}",
                                            filteredTransactions.filter { it.transactionDate.startsWith(mp.yearMonth) }
                                        )
                                    }
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }

        // Expense Category Breakdown (Donut + Clean Rows)
        item {
            val totalCatSpend = remember(categorySlices) { categorySlices.sumOf { it.amount } }
            ChartContainerCard(
                title = "Expense Categories",
                trailingBadge = "${categorySlices.size}",
                trailingBadgeColor = CobaltSecondary
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val stackDonut = maxWidth < 360.dp
                    val topDonut = categorySlices.take(6)
                    val totalDonut = topDonut.sumOf { it.amount }.coerceAtLeast(1.0)

                    val donutBox: @Composable () -> Unit = {
                        Box(
                            modifier = Modifier.size(if (stackDonut) 138.dp else 144.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val strokeW = 22.dp.toPx()
                                val inset = strokeW / 2
                                val arcSize = Size(size.width - strokeW, size.height - strokeW)
                                drawArc(
                                    color = gridRingColor(style.isDark),
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(width = strokeW)
                                )
                                var startAngle = -90f
                                topDonut.forEachIndexed { idx, slice ->
                                    val fullSweep = ((slice.amount / totalDonut) * 360.0).toFloat()
                                    val sweep = (fullSweep * chartProgress.value - 2.6f).coerceAtLeast(0f)
                                    if (sweep > 0.6f) {
                                        drawArc(
                                            color = CHART_PALETTE[idx % CHART_PALETTE.size],
                                            startAngle = startAngle,
                                            sweepAngle = sweep,
                                            useCenter = false,
                                            topLeft = Offset(inset, inset),
                                            size = arcSize,
                                            style = Stroke(width = strokeW, cap = StrokeCap.Butt)
                                        )
                                    }
                                    startAngle += fullSweep
                                }
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = fmtCompact(totalCatSpend),
                                    style = MaterialTheme.typography.titleMedium.asFinancialAmount(fontWeight = FontWeight.Bold),
                                    maxLines = 1
                                )
                                Text(
                                    text = "Total",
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
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            openDrill(
                                                CardCategories.displayLabel(slice.category),
                                                filteredTransactions.filter {
                                                    CardCategories.normalize(it.category) == slice.category ||
                                                        ExpenseIntelligenceEngine.parseSplits(it).any { s -> s.category == slice.category }
                                                }
                                            )
                                        }
                                        .padding(horizontal = 6.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(c))
                                    Text(
                                        CardCategories.displayLabel(slice.category),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = c.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = "${"%.0f".format(slice.percent)}%",
                                            style = MaterialTheme.typography.labelSmall.asFinancialAmount(fontWeight = FontWeight.Bold),
                                            color = c,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                    Text(
                                        fmt(slice.amount),
                                        style = MaterialTheme.typography.labelSmall.asFinancialAmount(fontWeight = FontWeight.SemiBold),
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
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            donutBox()
                            legendCol(Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Credit Card Spending Comparison
        item {
            ChartContainerCard(
                title = "Card Spending Comparison",
                trailingBadge = "${cardComparison.size} cards",
                trailingBadgeColor = MaterialTheme.colorScheme.primary
            ) {
                val maxCardSpend = (cardComparison.maxOfOrNull { it.netSpend } ?: 1.0).coerceAtLeast(1.0)
                val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (style.isDark) 0.55f else 0.72f)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    cardComparison.forEach { cs ->
                        val frac = (cs.netSpend / maxCardSpend).toFloat().coerceIn(0f, 1f)
                        val cardColor = parseCardColor(cs.colorHex)
                        val displayName = ExpenseIntelligenceEngine.formatCardDisplayName(cs.bankName, cs.cardName)
                        val txLabel = if (cs.transactionCount == 1) "1 purchase" else "${cs.transactionCount} purchases"
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    val titleLabel = if (cs.lastFour.isNotBlank()) "$displayName (••••${cs.lastFour})" else displayName
                                    openDrill(
                                        titleLabel,
                                        filteredTransactions.filter { tx ->
                                            tx.cardId == cs.cardId ||
                                                (cs.lastFour.length == 4 && tx.lastFourDigits == cs.lastFour) ||
                                                ExpenseIntelligenceEngine.formatCardDisplayName(tx.bankName, tx.cardName)
                                                    .equals(displayName, ignoreCase = true)
                                        }
                                    )
                                }
                                .padding(vertical = 2.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(cardColor)
                                    )
                                    Text(
                                        text = displayName,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = fmt(cs.netSpend),
                                    style = MaterialTheme.typography.labelLarge.asFinancialAmount(fontWeight = FontWeight.Bold)
                                )
                            }
                            // Rounded capsule bar
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(trackColor)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth((frac * chartProgress.value).coerceIn(0f, 1f))
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(
                                            Brush.horizontalGradient(
                                                colors = listOf(cardColor, cardColor.copy(alpha = 0.78f))
                                            )
                                        )
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                CompactChartTag(text = txLabel, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (cs.refunds > 0.0) {
                                    CompactChartTag(text = "Refunds ${fmt(cs.refunds)}", color = EmeraldPrimary)
                                }
                                if (cs.feesAndInterest > 0.0) {
                                    CompactChartTag(text = "Fees ${fmt(cs.feesAndInterest)}", color = CrimsonError)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Weekly Spending Pattern (Mon-Sun)
        item {
            val peakDay = weeklyPattern.maxByOrNull { it.totalSpend }
            val weekdayAvg = weeklyPattern.take(5).map { it.totalSpend }.average()
            val weekendAvg = weeklyPattern.drop(5).map { it.totalSpend }.average()
            ChartContainerCard(
                title = "Weekly Spending Pattern",
                trailingBadge = peakDay?.takeIf { it.totalSpend > 0 }?.let { "Peak: ${it.label}" },
                trailingBadgeColor = CobaltSecondary
            ) {
                val maxDay = (weeklyPattern.maxOfOrNull { it.totalSpend } ?: 1.0).coerceAtLeast(1.0)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompactChartTag(text = "Weekday avg ${fmtCompact(weekdayAvg)}", color = EmeraldPrimary)
                    CompactChartTag(text = "Weekend avg ${fmtCompact(weekendAvg)}", color = CobaltSecondary)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(174.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    weeklyPattern.forEach { day ->
                        val hFrac = (day.totalSpend / maxDay).toFloat().coerceIn(0.06f, 1f)
                        val isPeak = peakDay?.dayIndex == day.dayIndex && day.totalSpend > 0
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
                                text = if (day.totalSpend > 0.0) fmtCompact(day.totalSpend) else "",
                                style = MaterialTheme.typography.labelSmall.asFinancialAmount(
                                    fontSize = 10.sp,
                                    fontWeight = if (isPeak) FontWeight.Bold else FontWeight.SemiBold
                                ),
                                color = if (isPeak) CobaltSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                            Spacer(Modifier.height(5.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.76f)
                                    .height((118.dp * hFrac * chartProgress.value).coerceAtLeast(8.dp))
                                    .clip(RoundedCornerShape(topStart = 9.dp, topEnd = 9.dp, bottomStart = 3.dp, bottomEnd = 3.dp))
                                    .background(
                                        Brush.verticalGradient(
                                            colors = if (isPeak) {
                                                listOf(CobaltSecondary, CobaltSecondary.copy(alpha = 0.65f))
                                            } else {
                                                listOf(EmeraldPrimary.copy(alpha = 0.88f), EmeraldPrimary.copy(alpha = 0.38f))
                                            }
                                        )
                                    )
                            )
                            Spacer(Modifier.height(5.dp))
                            Text(
                                text = day.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isPeak) FontWeight.Bold else FontWeight.Medium,
                                color = if (isPeak) CobaltSecondary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Top Merchants Analysis
        item {
            ChartContainerCard(
                title = "Top Merchants",
                trailingBadge = "Top ${topMerchants.size}",
                trailingBadgeColor = CobaltSecondary
            ) {
                val maxMerch = (topMerchants.maxOfOrNull { it.totalSpend } ?: 1.0).coerceAtLeast(1.0)
                val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (style.isDark) 0.55f else 0.72f)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    topMerchants.forEachIndexed { idx, m ->
                        val barColor = CHART_PALETTE[idx % CHART_PALETTE.size]
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    openDrill(
                                        m.merchant,
                                        filteredTransactions.filter {
                                            ExpenseIntelligenceEngine.normalizeMerchantName(it.merchant, rules) == m.merchant
                                        }
                                    )
                                }
                                .padding(vertical = 2.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(barColor.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${idx + 1}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = barColor
                                        )
                                    }
                                    Text(
                                        text = m.merchant,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    CompactChartTag(text = "${m.transactionCount}×", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(
                                    text = fmt(m.totalSpend),
                                    style = MaterialTheme.typography.labelLarge.asFinancialAmount(fontWeight = FontWeight.Bold)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(trackColor)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(((m.totalSpend / maxMerch).toFloat().coerceIn(0f, 1f)) * chartProgress.value)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(barColor)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Monthly Category Comparison
        item {
            val (topCats, monthRows) = monthlyCategoryData
            ChartContainerCard(title = "Monthly Category Mix") {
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
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(row.label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                Text(fmt(rowTotal), style = MaterialTheme.typography.labelMedium.asFinancialAmount(fontWeight = FontWeight.SemiBold))
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(16.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                            ) {
                                if (rowTotal > 0) {
                                    topCats.forEachIndexed { idx, cat ->
                                        val amt = row.categoryAmounts[cat] ?: 0.0
                                        if (amt > 0.0) {
                                            Box(
                                                modifier = Modifier
                                                    .weight((amt / maxTotal).toFloat().coerceAtLeast(0.01f))
                                                    .height(16.dp)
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

        // Fixed vs Variable Expenses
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
            ChartContainerCard(title = "Fixed vs Variable") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(28.dp)
                        .clip(RoundedCornerShape(14.dp)),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    val fWeight = (fixedVsVar.fixedPercent / 100.0).toFloat().coerceIn(0.05f, 0.95f)
                    val vWeight = (1f - fWeight).coerceAtLeast(0.05f)
                    Box(
                        modifier = Modifier
                            .weight(fWeight)
                            .height(28.dp)
                            .background(CobaltSecondary)
                            .clickable { openFixedDrill() }
                    )
                    Box(
                        modifier = Modifier
                            .weight(vWeight)
                            .height(28.dp)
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
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        ChartLegendDot(color = CobaltSecondary, label = "Fixed • ${"%.0f".format(fixedVsVar.fixedPercent)}%")
                        Text(fmt(fixedVsVar.fixedAmount), style = MaterialTheme.typography.titleSmall.asFinancialAmount(fontWeight = FontWeight.Bold))
                    }
                    Column(
                        horizontalAlignment = Alignment.End,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { openVariableDrill() }
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        ChartLegendDot(color = EmeraldPrimary, label = "Variable • ${"%.0f".format(fixedVsVar.variablePercent)}%")
                        Text(fmt(fixedVsVar.variableAmount), style = MaterialTheme.typography.titleSmall.asFinancialAmount(fontWeight = FontWeight.Bold))
                    }
                }
            }
        }

        // Spending Heatmap
        item {
            ChartContainerCard(title = "Spending Heatmap") {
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
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    ) {
                        Text(
                            text = formatYearMonthNice(heatmapYm),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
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
                                        Spacer(Modifier.weight(1f).height(46.dp))
                                    } else {
                                        val intensity = (d.totalSpend / maxDayAmt).toFloat().coerceIn(0f, 1f)
                                        val bg = if (d.totalSpend <= 0.0) {
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.36f)
                                        } else {
                                            EmeraldPrimary.copy(alpha = (0.20f + intensity * 0.80f).coerceIn(0.20f, 1f))
                                        }
                                        val compactDaySpend = if (d.totalSpend > 0.0) fmtCompact(d.totalSpend) else ""
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(46.dp)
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
                                                            fontSize = 10.sp,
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
                                repeat(7 - week.size) { Spacer(Modifier.weight(1f).height(46.dp)) }
                            }
                        }
                    }
                }
            }
        }

        // Cumulative Spending Curve
        item {
            var inspectedCumIdx by remember(cumulativePoints) { mutableStateOf<Int?>(null) }
            val inspectedCum = inspectedCumIdx?.let { cumulativePoints.getOrNull(it) }
            val ytdVal = cumulativePoints.lastOrNull()?.currentYearCumulative ?: 0.0
            ChartContainerCard(
                title = "Cumulative Spending",
                trailingBadge = "YTD ${fmtCompact(ytdVal)}",
                trailingBadgeColor = CobaltSecondary
            ) {
                AnimatedVisibility(
                    visible = inspectedCum != null,
                    enter = CardWiseMotion.accordionEnter(reducedMotion),
                    exit = CardWiseMotion.accordionExit(reducedMotion)
                ) {
                    if (inspectedCum != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CobaltSecondary.copy(alpha = 0.10f),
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
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "YTD ${fmt(inspectedCum.currentYearCumulative)}  •  Prior ${fmt(inspectedCum.priorYearCumulative)}",
                                    style = MaterialTheme.typography.labelSmall.asFinancialAmount(fontWeight = FontWeight.SemiBold),
                                    color = CobaltSecondary
                                )
                            }
                        }
                    }
                }
                val maxCum = (cumulativePoints.maxOfOrNull { maxOf(it.currentYearCumulative, it.priorYearCumulative) } ?: 1.0).coerceAtLeast(1.0)
                val cumGridColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)
                val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f) }
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp)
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
                    listOf(0.22f, 0.56f, 0.90f).forEach { frac ->
                        val y = size.height * frac
                        drawLine(
                            cumGridColor,
                            Offset(0f, y),
                            Offset(size.width, y),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = if (frac < 0.89f) dashEffect else null
                        )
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
                                    colors = listOf(CobaltSecondary.copy(alpha = 0.26f), CobaltSecondary.copy(alpha = 0.01f)),
                                    startY = 0f,
                                    endY = baselineY
                                )
                            )
                            drawPath(
                                pPath,
                                color = AmberBright.copy(alpha = 0.80f),
                                style = Stroke(width = 2.2.dp.toPx(), pathEffect = dashEffect)
                            )
                            drawPath(cPath, color = CobaltSecondary, style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                            val focusIdx = inspectedCumIdx ?: curPts.lastIndex
                            val focusPt = curPts[focusIdx]
                            if (inspectedCumIdx != null) {
                                drawLine(
                                    color = CobaltSecondary.copy(alpha = 0.35f),
                                    start = Offset(focusPt.x, 8.dp.toPx()),
                                    end = Offset(focusPt.x, baselineY),
                                    strokeWidth = 1.5.dp.toPx(),
                                    pathEffect = dashEffect
                                )
                            }
                            drawCircle(color = CobaltSecondary.copy(alpha = 0.24f), radius = 9.dp.toPx(), center = focusPt)
                            drawCircle(color = CobaltSecondary, radius = 4.5.dp.toPx(), center = focusPt)
                            drawCircle(color = Color.White, radius = 2.dp.toPx(), center = focusPt)
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(cumulativePoints.firstOrNull()?.dayLabel ?: "Jan", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ChartLegendDot(color = CobaltSecondary, label = "This Year")
                        ChartLegendDot(color = AmberBright, label = "Prior Year")
                    }
                    Text(cumulativePoints.lastOrNull()?.dayLabel ?: "Now", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // Spend Reconciliation (Compact visual summary)
        item {
            val activeTxs = remember(filteredTransactions) {
                filteredTransactions.filter { !it.deletedAudit && !it.excludeFromAnalytics }
            }
            val gross = refundFeeSummary.grossPurchases.coerceAtLeast(0.0)
            val refunds = refundFeeSummary.refundsAndReversals.coerceAtLeast(0.0)
            val fees = refundFeeSummary.feesPaid.coerceAtLeast(0.0)
            val interest = refundFeeSummary.interestPaid.coerceAtLeast(0.0)
            val rewards = refundFeeSummary.rewardCredits.coerceAtLeast(0.0)
            val payments = refundFeeSummary.paymentsMade.coerceAtLeast(0.0)
            val barTotal = (gross + refunds + fees + interest + payments).coerceAtLeast(1.0)

            ChartContainerCard(
                title = "Spend Reconciliation",
                trailingBadge = fmt(refundFeeSummary.netPurchases),
                trailingBadgeColor = MaterialTheme.colorScheme.primary
            ) {
                // Highlighted Net Spend banner
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (style.isDark) 0.36f else 0.58f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            openDrill(
                                "Purchase & Refund Activity",
                                activeTxs.filter {
                                    CardTransactionTypes.isPurchaseSpending(it.transactionType) ||
                                        CardTransactionTypes.isSpendReduction(it.transactionType)
                                }
                            )
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = "Net Spend",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "${fmt(gross)} − ${fmt(refunds)} refunds",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f)
                            )
                        }
                        Text(
                            text = fmt(refundFeeSummary.netPurchases),
                            style = MaterialTheme.typography.titleMedium.asFinancialAmount(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                // Proportional activity bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (gross > 0.0) {
                        Box(
                            modifier = Modifier
                                .weight((gross / barTotal).toFloat().coerceAtLeast(0.03f))
                                .fillMaxHeight()
                                .background(CobaltSecondary)
                        )
                    }
                    if (refunds > 0.0) {
                        Box(
                            modifier = Modifier
                                .weight((refunds / barTotal).toFloat().coerceAtLeast(0.03f))
                                .fillMaxHeight()
                                .background(EmeraldPrimary)
                        )
                    }
                    if ((fees + interest) > 0.0) {
                        Box(
                            modifier = Modifier
                                .weight(((fees + interest) / barTotal).toFloat().coerceAtLeast(0.03f))
                                .fillMaxHeight()
                                .background(CrimsonError)
                        )
                    }
                    if (payments > 0.0) {
                        Box(
                            modifier = Modifier
                                .weight((payments / barTotal).toFloat().coerceAtLeast(0.03f))
                                .fillMaxHeight()
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
                        )
                    }
                }

                // Compact 2-column stat tile grid
                data class ReconTileData(
                    val label: String,
                    val amountText: String,
                    val accent: Color,
                    val icon: androidx.compose.ui.graphics.vector.ImageVector,
                    val badge: String? = null,
                    val onClick: () -> Unit
                )

                val tiles = buildList {
                    add(
                        ReconTileData(
                            label = "Gross Purchases",
                            amountText = fmt(gross),
                            accent = CobaltSecondary,
                            icon = Icons.Default.ShoppingBag,
                            onClick = {
                                openDrill("Gross Purchases", activeTxs.filter { CardTransactionTypes.isPurchaseSpending(it.transactionType) })
                            }
                        )
                    )
                    add(
                        ReconTileData(
                            label = "Refunds & Credits",
                            amountText = "-${fmt(refunds)}",
                            accent = EmeraldPrimary,
                            icon = Icons.Default.Replay,
                            onClick = {
                                openDrill("Refunds & Reversals", activeTxs.filter { CardTransactionTypes.isSpendReduction(it.transactionType) })
                            }
                        )
                    )
                    if (fees > 0.0) {
                        add(
                            ReconTileData(
                                label = "Fees Charged",
                                amountText = fmt(fees),
                                accent = CrimsonError,
                                icon = Icons.Default.ReceiptLong,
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
                        )
                    }
                    if (interest > 0.0) {
                        add(
                            ReconTileData(
                                label = "Interest",
                                amountText = fmt(interest),
                                accent = CrimsonError,
                                icon = Icons.Default.Percent,
                                onClick = {
                                    openDrill("Interest Charges", activeTxs.filter { CardTransactionTypes.normalize(it.transactionType) == "INTEREST_CHARGE" })
                                }
                            )
                        )
                    }
                    if (rewards > 0.0) {
                        add(
                            ReconTileData(
                                label = "Reward Credits",
                                amountText = fmt(rewards),
                                accent = EmeraldPrimary,
                                icon = Icons.Default.CardGiftcard,
                                onClick = {
                                    openDrill("Cashback & Reward Credits", activeTxs.filter { CardTransactionTypes.normalize(it.transactionType) == "CASHBACK_REWARD_CREDIT" })
                                }
                            )
                        )
                    }
                    add(
                        ReconTileData(
                            label = "Bill Payments",
                            amountText = fmt(payments),
                            accent = MaterialTheme.colorScheme.primary,
                            icon = Icons.Default.AccountBalance,
                            badge = "Excluded",
                            onClick = {
                                openDrill("Card Bill Payments (Excluded)", activeTxs.filter { CardTransactionTypes.isPayment(it.transactionType) })
                            }
                        )
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    tiles.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { tile ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = tile.accent.copy(alpha = if (style.isDark) 0.14f else 0.08f),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable(onClick = tile.onClick)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(tile.accent.copy(alpha = 0.18f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = tile.icon,
                                                contentDescription = null,
                                                tint = tile.accent,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = tile.label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                            }
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = tile.amountText,
                                                    style = MaterialTheme.typography.labelLarge.asFinancialAmount(fontWeight = FontWeight.Bold),
                                                    color = tile.accent,
                                                    maxLines = 1
                                                )
                                                if (tile.badge != null) {
                                                    Text(
                                                        text = tile.badge,
                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                                        color = tile.accent.copy(alpha = 0.85f),
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            if (pair.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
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

private fun gridRingColor(isDark: Boolean): Color =
    if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f)

@Composable
private fun ChartContainerCard(
    title: String,
    trailingBadge: String? = null,
    trailingBadgeColor: Color = EmeraldPrimary,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .livelyCardSurface(shape = RoundedCornerShape(22.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            if (!trailingBadge.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = trailingBadgeColor.copy(alpha = 0.13f)
                ) {
                    Text(
                        text = trailingBadge,
                        style = MaterialTheme.typography.labelSmall.asFinancialAmount(fontWeight = FontWeight.Bold),
                        color = trailingBadgeColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
        content()
    }
}

@Composable
private fun CompactChartTag(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = color.copy(alpha = 0.11f)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            maxLines = 1
        )
    }
}

@Composable
private fun ChartLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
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
                        .padding(horizontal = 4.dp, vertical = 5.dp)
                } else {
                    Modifier.padding(vertical = 4.dp)
                }
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall.asFinancialAmount(fontWeight = FontWeight.SemiBold), color = valueColor)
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

private fun formatYearMonthNice(ym: String): String {
    val parsed = runCatching { SimpleDateFormat("yyyy-MM", Locale.US).parse(ym) }.getOrNull() ?: return ym
    return SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(parsed)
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
