package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.CardWiseEngine
import com.example.domain.CountryCurrencyCatalog
import com.example.domain.ExpenseIntelligenceEngine
import com.example.domain.GlobalCurrencyFormatter
import com.example.model.CardCategories
import com.example.model.CardTransaction
import com.example.model.ExpenseSubPage
import com.example.model.StatementUploadRecord
import com.example.ui.components.CategoryIconBadge
import com.example.ui.components.KpiMetricTile
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberBright
import com.example.ui.theme.CobaltSecondary
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GlassMaterialTier
import com.example.ui.theme.GlassWidgetPalette
import com.example.ui.theme.LocalCardWiseVisualStyle
import com.example.ui.theme.asFinancialAmount
import com.example.ui.theme.livelyCardSurface
import com.example.ui.theme.livelyInnerGlassSurface
import com.example.ui.theme.livelyTintedGlassSurface
import com.example.ui.theme.rememberPrefersReducedMotion
import com.example.viewmodel.CardWiseUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExpenseOverviewTab(
    uiState: CardWiseUiState,
    filteredTransactions: List<CardTransaction>,
    onNavigateSubPage: (ExpenseSubPage) -> Unit,
    onFilterByCategory: (String) -> Unit,
    onFilterByMerchant: (String) -> Unit,
    onGenerateAiReport: (String?) -> Unit,
    listState: LazyListState = rememberLazyListState()
) {
    val style = LocalCardWiseVisualStyle.current
    val reducedMotion = rememberPrefersReducedMotion()
    val portfolio = uiState.portfolio
    val profile = portfolio.profile
    val dispCurr = profile.effectiveDisplayCurrency
    val fxRates = uiState.fxSnapshot.ratesFromUsd
    val inrRate = profile.usdToInrRate
    val fmt: (Double) -> String = { GlobalCurrencyFormatter.format(it, dispCurr, profile.numberLocaleTag, profile.countryCode) }
    val kpi = remember(filteredTransactions, portfolio.merchantRules, dispCurr, fxRates, inrRate) {
        ExpenseIntelligenceEngine.computeKpiSummary(filteredTransactions, portfolio.merchantRules, dispCurr, fxRates, inrRate)
    }
    val topCategories = remember(filteredTransactions, dispCurr, fxRates, inrRate) {
        ExpenseIntelligenceEngine.computeCategoryBreakdown(filteredTransactions, dispCurr, fxRates, inrRate).take(5)
    }
    val topMerchants = remember(filteredTransactions, portfolio.merchantRules, dispCurr, fxRates, inrRate) {
        ExpenseIntelligenceEngine.computeTopMerchants(filteredTransactions, portfolio.merchantRules, limit = 5, displayCurrency = dispCurr, fxRatesFromUsd = fxRates, usdToInrRate = inrRate)
    }
    val (_, budgetAlerts) = remember(portfolio.budgets, filteredTransactions, dispCurr, fxRates, inrRate) {
        ExpenseIntelligenceEngine.evaluateBudgets(portfolio.budgets, filteredTransactions, dispCurr, fxRates, inrRate)
    }
    val duplicatePairs = remember(filteredTransactions) {
        ExpenseIntelligenceEngine.detectDuplicatePairs(filteredTransactions)
    }
    val recurring = remember(filteredTransactions, portfolio.subscriptions, portfolio.merchantRules) {
        ExpenseIntelligenceEngine.detectRecurringCandidates(filteredTransactions, portfolio.subscriptions, portfolio.merchantRules)
    }
    val monthlyRecurringEstimate = remember(portfolio.subscriptions, recurring, dispCurr, fxRates, inrRate) {
        val activeSubs = portfolio.subscriptions.filter { it.active }.sumOf {
            GlobalCurrencyFormatter.convert(it.monthlyEquivalent, it.currency.ifBlank { dispCurr }, dispCurr, fxRates, inrRate)
        }
        if (activeSubs > 0) activeSubs else recurring.sumOf { it.typicalAmount }
    }
    val needsReviewCount = remember(filteredTransactions) {
        filteredTransactions.count { !it.reviewed || CardCategories.normalize(it.category) == "OTHER" }
    }

    var aiQuestion by remember { mutableStateOf("") }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .testTag("expense_overview_tab"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Net Spending Hero Card (strictly excluding Credit Card Payments)
        item {
            val heroPalette = style.spendingWidget
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .livelyTintedGlassSurface(
                        palette = heroPalette,
                        shape = RoundedCornerShape(26.dp),
                        borderWidth = 1.35.dp,
                        tier = GlassMaterialTier.ELEVATED_GLASS
                    )
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Net Purchase Spend (${uiState.expenseFilter.dateRange.label})",
                                style = MaterialTheme.typography.labelLarge,
                                color = heroPalette.subtleInk,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = fmt(kpi.netPurchaseSpend),
                                style = MaterialTheme.typography.displaySmall.asFinancialAmount(fontSize = 30.sp),
                                color = heroPalette.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = heroPalette.innerSurface
                        ) {
                            Text(
                                text = "${kpi.purchaseCount} Purchases",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = heroPalette.accent,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        HeroInfoChip("Gross ${fmt(kpi.grossPurchaseSpend)}", heroPalette.innerSurface, heroPalette.ink)
                        HeroInfoChip("Refunds -${fmt(kpi.refundsAndReversals)}", heroPalette.innerSurface, EmeraldPrimary)
                        HeroInfoChip("Payments ${fmt(kpi.totalPaymentsMade)} (Excluded)", heroPalette.innerSurface, heroPalette.subtleInk)
                        HeroInfoChip(dispCurr, heroPalette.innerSurface, heroPalette.accent)
                    }

                    HorizontalDivider(color = heroPalette.ink.copy(alpha = 0.12f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
                            Text("This Month", style = MaterialTheme.typography.labelSmall, color = heroPalette.subtleInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                fmt(kpi.thisMonthNetSpend),
                                style = MaterialTheme.typography.titleSmall.asFinancialAmount(),
                                color = heroPalette.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("This Year", style = MaterialTheme.typography.labelSmall, color = heroPalette.subtleInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                fmt(kpi.thisYearNetSpend),
                                style = MaterialTheme.typography.titleSmall.asFinancialAmount(),
                                color = heroPalette.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                            Text("Fees & Interest", style = MaterialTheme.typography.labelSmall, color = heroPalette.subtleInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                fmt(kpi.totalFeesAndInterest),
                                style = MaterialTheme.typography.titleSmall.asFinancialAmount(),
                                color = if (kpi.totalFeesAndInterest > 0.0) CrimsonError else heroPalette.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 2. Quick Alerts Row (Budget Alerts, Duplicates, Needs Review)
        if (budgetAlerts.isNotEmpty() || duplicatePairs.isNotEmpty() || needsReviewCount > 0) {
            item {
                val alertPalette = style.upcomingPaymentsWidget
                val issueCount = (if (duplicatePairs.isNotEmpty()) 1 else 0) +
                    (if (needsReviewCount > 0) 1 else 0) +
                    budgetAlerts.take(2).size
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .livelyTintedGlassSurface(
                            palette = alertPalette,
                            shape = RoundedCornerShape(24.dp),
                            borderWidth = 1.25.dp
                        )
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(AmberBright.copy(alpha = if (style.isDark) 0.20f else 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.WarningAmber,
                                    contentDescription = "Attention Required",
                                    tint = AmberBright,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            Text(
                                "Attention Required",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = alertPalette.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        StatusPill(
                            label = "$issueCount ${if (issueCount == 1) "item" else "items"}",
                            color = AmberBright
                        )
                    }
                    if (duplicatePairs.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(14.dp))
                                .background(alertPalette.innerSurface)
                                .border(1.dp, CrimsonError.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
                                .clickable { onNavigateSubPage(ExpenseSubPage.TRANSACTIONS) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(CrimsonError.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = null, tint = CrimsonError, modifier = Modifier.size(15.dp))
                            }
                            Text(
                                text = "${duplicatePairs.size} potential duplicate charge(s) detected",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = alertPalette.ink,
                                modifier = Modifier.weight(1f)
                            )
                            StatusPill(label = "Resolve", color = CrimsonError)
                        }
                    }
                    if (needsReviewCount > 0) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(14.dp))
                                .background(alertPalette.innerSurface)
                                .border(1.dp, AmberBright.copy(alpha = 0.30f), RoundedCornerShape(14.dp))
                                .clickable { onNavigateSubPage(ExpenseSubPage.TRANSACTIONS) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(AmberBright.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.RateReview, contentDescription = null, tint = AmberBright, modifier = Modifier.size(15.dp))
                            }
                            Text(
                                text = "$needsReviewCount ${if (needsReviewCount == 1) "transaction needs" else "transactions need"} review",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = alertPalette.ink,
                                modifier = Modifier.weight(1f)
                            )
                            StatusPill(label = "Review", color = CobaltSecondary)
                        }
                    }
                    budgetAlerts.take(2).forEach { alert ->
                        val alertTone = if (alert.thresholdPercent >= 100) CrimsonError else AmberBright
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(14.dp))
                                .background(alertPalette.innerSurface)
                                .border(1.dp, alertTone.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
                                .clickable { onNavigateSubPage(ExpenseSubPage.BUDGETS) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(alertTone.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = alertTone, modifier = Modifier.size(15.dp))
                            }
                            Text(
                                text = alert.message,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = alertPalette.ink,
                                modifier = Modifier.weight(1f)
                            )
                            StatusPill(
                                label = "${alert.thresholdPercent}%",
                                color = alertTone
                            )
                        }
                    }
                }
            }
        }

        // 3. Secondary KPI Tiles (Avg Purchase + Monthly Recurring)
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max)
            ) {
                KpiMetricTile(
                    title = "Avg Purchase",
                    value = fmt(kpi.averagePurchase),
                    subtitle = kpi.largestPurchase?.let {
                        val maxFmt = GlobalCurrencyFormatter.format(it.amount, it.currency.ifBlank { dispCurr }, profile.numberLocaleTag, profile.countryCode)
                        "Max $maxFmt · ${it.merchant}"
                    } ?: "No purchases yet",
                    icon = Icons.AutoMirrored.Filled.ReceiptLong,
                    accentColor = CobaltSecondary,
                    onClick = { onNavigateSubPage(ExpenseSubPage.ANALYTICS) },
                    widgetPalette = style.availableCreditWidget,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
                KpiMetricTile(
                    title = "Recurring",
                    value = fmt(monthlyRecurringEstimate),
                    subtitle = "${recurring.size} detected ${if (recurring.size == 1) "charge" else "charges"}",
                    icon = Icons.Default.Repeat,
                    accentColor = EmeraldPrimary,
                    onClick = { onNavigateSubPage(ExpenseSubPage.RECURRING) },
                    widgetPalette = style.totalLimitWidget,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }
        }

        // 4. Quick Navigation Bento Grid (10 Charts, Uploads, Reports)
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max)
            ) {
                QuickNavShortcutCard(
                    title = "10 Charts",
                    subtitle = "Analytics",
                    icon = Icons.Default.Analytics,
                    palette = style.spendingWidget,
                    onClick = { onNavigateSubPage(ExpenseSubPage.ANALYTICS) },
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
                QuickNavShortcutCard(
                    title = "Import",
                    subtitle = "PDF / CSV",
                    icon = Icons.Default.UploadFile,
                    palette = style.rewardsWidget,
                    onClick = { onNavigateSubPage(ExpenseSubPage.UPLOADS) },
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
                QuickNavShortcutCard(
                    title = "Exports",
                    subtitle = "CSV / PDF",
                    icon = Icons.Default.Description,
                    palette = style.aiInsightsWidget,
                    onClick = { onNavigateSubPage(ExpenseSubPage.REPORTS) },
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }
        }

        // 5. Top Categories Mini Preview
        if (topCategories.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Top Expense Categories",
                    actionLabel = "All 26",
                    onActionClick = { onNavigateSubPage(ExpenseSubPage.CATEGORIES) }
                )
                Spacer(Modifier.height(6.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .livelyCardSurface(shape = RoundedCornerShape(22.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    topCategories.forEach { slice ->
                        val animatedProgress by animateFloatAsState(
                            targetValue = (slice.percent / 100.0).toFloat().coerceIn(0f, 1f),
                            animationSpec = tween(durationMillis = if (reducedMotion) 0 else 550),
                            label = "category_progress_${slice.category}"
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onFilterByCategory(slice.category) },
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CategoryIconBadge(category = slice.category, size = 32.dp)
                                    Text(
                                        text = CardCategories.displayLabel(slice.category),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Text(
                                    text = "${fmt(slice.amount)} (${"%.0f".format(slice.percent)}%)",
                                    style = MaterialTheme.typography.labelLarge.asFinancialAmount()
                                )
                            }
                            LinearProgressIndicator(
                                progress = { animatedProgress },
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
                                gapSize = 0.dp,
                                drawStopIndicator = {}
                            )
                        }
                    }
                }
            }
        }

        // 6. Top Merchants Mini Preview
        if (topMerchants.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Top Merchants",
                    actionLabel = "All Merchants",
                    onActionClick = { onNavigateSubPage(ExpenseSubPage.MERCHANTS) }
                )
                Spacer(Modifier.height(6.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .livelyCardSurface(shape = RoundedCornerShape(22.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    topMerchants.forEach { m ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onFilterByMerchant(m.merchant) },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(17.dp))
                                }
                                Column {
                                    Text(m.merchant, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${m.transactionCount} tx • Avg ${fmt(m.averageAmount)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                fmt(m.totalSpend),
                                style = MaterialTheme.typography.titleSmall.asFinancialAmount()
                            )
                        }
                    }
                }
            }
        }

        // 7. Gemini AI Spending Intelligence Card
        item {
            val aiPalette = style.aiInsightsWidget
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val stackAiHeader = maxWidth < 400.dp
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .livelyTintedGlassSurface(
                            palette = aiPalette,
                            shape = RoundedCornerShape(24.dp)
                        )
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (stackAiHeader) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(aiPalette.innerSurface),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = aiPalette.accent, modifier = Modifier.size(17.dp))
                            }
                            Text(
                                text = "AI Spending Intelligence",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = aiPalette.ink,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("ai_intelligence_heading")
                            )
                        }
                        Button(
                            onClick = { onGenerateAiReport(null) },
                            enabled = !uiState.isGeneratingExpenseReport,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("generate_expense_ai_report_btn")
                        ) {
                            if (uiState.isGeneratingExpenseReport) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                Spacer(Modifier.width(6.dp))
                                Text("Analyzing...", maxLines = 1, softWrap = false)
                            } else {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Generate Report", maxLines = 1, softWrap = false)
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(aiPalette.innerSurface),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = aiPalette.accent, modifier = Modifier.size(17.dp))
                                }
                                Text(
                                    text = "AI Spending Intelligence",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = aiPalette.ink,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("ai_intelligence_heading")
                                )
                            }
                            Button(
                                onClick = { onGenerateAiReport(null) },
                                enabled = !uiState.isGeneratingExpenseReport,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("generate_expense_ai_report_btn")
                            ) {
                                if (uiState.isGeneratingExpenseReport) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Analyzing...", maxLines = 1, softWrap = false)
                                } else {
                                    Text("Generate Report", maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }

                if (uiState.expenseAiReport.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = aiPalette.innerSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = uiState.expenseAiReport,
                            style = MaterialTheme.typography.bodySmall,
                            color = aiPalette.ink,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                } else {
                    Text(
                        text = "Get an AI-powered breakdown of category spikes, recurring leaks, rewards optimization, and card-level savings opportunities based on your filtered transactions.",
                        style = MaterialTheme.typography.bodySmall,
                        color = aiPalette.subtleInk
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = aiQuestion,
                        onValueChange = { aiQuestion = it },
                        placeholder = { Text("Ask about your filtered spending...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            if (aiQuestion.isNotBlank()) {
                                onGenerateAiReport(aiQuestion.trim())
                                aiQuestion = ""
                            }
                        },
                        enabled = aiQuestion.isNotBlank() && !uiState.isGeneratingExpenseReport,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Ask Spending AI", tint = aiPalette.accent)
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun HeroInfoChip(text: String, bg: Color, ink: Color) {
    Surface(shape = RoundedCornerShape(12.dp), color = bg) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = ink,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun QuickNavShortcutCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    palette: GlassWidgetPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .livelyTintedGlassSurface(
                palette = palette,
                shape = RoundedCornerShape(16.dp),
                borderWidth = 1.dp
            )
            .clickable(onClick = onClick)
            .padding(12.dp),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(palette.innerSurface),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = title, tint = palette.accent, modifier = Modifier.size(17.dp))
        }
        Spacer(Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = palette.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = palette.subtleInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExpenseUploadsTab(
    uiState: CardWiseUiState,
    onPickStatement: () -> Unit,
    onDismissError: () -> Unit,
    onViewCardTransactions: (String) -> Unit,
    listState: LazyListState = rememberLazyListState()
) {
    val style = LocalCardWiseVisualStyle.current
    val uploads = uiState.portfolio.statementUploads

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .testTag("expense_uploads_tab"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            val uploadPalette = style.spendingWidget
            val btnShape = RoundedCornerShape(14.dp)
            val btnGradient = if (style.isDark) {
                Brush.linearGradient(listOf(Color(0xFF3B82F6), Color(0xFF0284C7)))
            } else {
                Brush.linearGradient(listOf(Color(0xFF2563EB), Color(0xFF0EA5E9)))
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .livelyTintedGlassSurface(
                        palette = uploadPalette,
                        shape = RoundedCornerShape(22.dp)
                    )
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .livelyInnerGlassSurface(
                                shape = RoundedCornerShape(14.dp),
                                tintColor = uploadPalette.innerSurface,
                                accentColor = uploadPalette.accent,
                                tier = GlassMaterialTier.CLEAR_GLASS
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.UploadFile,
                            contentDescription = "Upload statement",
                            tint = uploadPalette.accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Upload Statement",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = uploadPalette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Auto-extract transactions & detect duplicates.",
                            style = MaterialTheme.typography.bodySmall,
                            color = uploadPalette.subtleInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Single uniform row of supported formats
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("PDF", "CSV", "XLSX", "OFX").forEach { fmt ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(30.dp)
                                .livelyInnerGlassSurface(
                                    shape = RoundedCornerShape(10.dp),
                                    tintColor = uploadPalette.innerSurface,
                                    accentColor = uploadPalette.accent,
                                    tier = GlassMaterialTier.CLEAR_GLASS
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = fmt,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = uploadPalette.ink,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Uniform Liquid Glass primary action button
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .height(46.dp)
                        .shadow(
                            elevation = 5.dp,
                            shape = btnShape,
                            ambientColor = Color(0xFF2563EB).copy(alpha = 0.24f),
                            spotColor = Color(0xFF0EA5E9).copy(alpha = 0.34f)
                        )
                        .clip(btnShape)
                        .background(if (uiState.isExtractingStatement) Brush.linearGradient(listOf(Color(0xFF64748B), Color(0xFF64748B))) else btnGradient)
                        .border(
                            width = 1.dp,
                            brush = Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = if (style.isDark) 0.42f else 0.66f),
                                    Color.White.copy(alpha = 0.16f)
                                )
                            ),
                            shape = btnShape
                        )
                        .clickable(enabled = !uiState.isExtractingStatement, onClick = onPickStatement)
                        .testTag("expense_upload_statement_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (uiState.isExtractingStatement) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                            Text(
                                text = "Analyzing Statement...",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                maxLines = 1
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.UploadFile,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Select Statement File",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        if (uiState.statementError != null) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = uiState.statementError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onDismissError, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Text("Dismiss")
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(title = "Statement Import History (${uploads.size})")
        }

        if (uploads.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .livelyCardSurface(shape = RoundedCornerShape(20.dp))
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        "No uploads yet",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Import a file above to review transactions before saving.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            items(uploads, key = { it.id }) { rec ->
                val cardCurr = uiState.portfolio.cards.firstOrNull { it.id == rec.cardId }?.currency
                    ?: uiState.portfolio.profile.effectiveDisplayCurrency
                StatementUploadHistoryCard(
                    record = rec,
                    currencyCode = cardCurr,
                    numberLocaleTag = uiState.portfolio.profile.numberLocaleTag,
                    countryCode = uiState.portfolio.profile.countryCode,
                    onViewTransactions = {
                        if (rec.cardId.isNotBlank()) onViewCardTransactions(rec.cardId)
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StatementUploadHistoryCard(
    record: StatementUploadRecord,
    currencyCode: String,
    numberLocaleTag: String,
    countryCode: String,
    onViewTransactions: () -> Unit
) {
    val statusColor = when (record.status) {
        "IMPORTED" -> EmeraldPrimary
        "DUPLICATE_FILE" -> CrimsonError
        else -> AmberBright
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .livelyCardSurface(shape = RoundedCornerShape(20.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = record.fileName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${record.bankName} ${record.cardName} ${if (record.lastFourDigits.isNotBlank()) "•••• ${record.lastFourDigits}" else ""}".trim(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            StatusPill(label = record.status.replace("_", " "), color = statusColor)
        }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            UploadStatChip("Format: ${record.fileFormat}")
            if (record.statementPeriod.isNotBlank()) UploadStatChip("Period: ${record.statementPeriod}")
            UploadStatChip("Uploaded: ${record.uploadDate}")
            UploadStatChip("${record.importedCount}/${record.extractedCount} Imported")
            if (record.duplicatesSkippedCount > 0) UploadStatChip("${record.duplicatesSkippedCount} Dup Skipped")
            if (record.reviewRequiredCount > 0) UploadStatChip("${record.reviewRequiredCount} Need Review")
        }

        if (record.openingBalance > 0.0 || record.closingBalance > 0.0) {
            Text(
                text = "Opening: ${GlobalCurrencyFormatter.format(record.openingBalance, currencyCode, numberLocaleTag, countryCode)} • Closing Balance: ${GlobalCurrencyFormatter.format(record.closingBalance, currencyCode, numberLocaleTag, countryCode)}",
                style = MaterialTheme.typography.labelMedium.asFinancialAmount(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (record.cardId.isNotBlank()) {
            OutlinedButton(
                onClick = onViewTransactions,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text("View Card Transactions")
            }
        }
    }
}

@Composable
private fun UploadStatChip(label: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
