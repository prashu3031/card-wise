package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallSplit
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.domain.CardWiseEngine
import com.example.domain.CountryCurrencyCatalog
import com.example.domain.ExpenseIntelligenceEngine
import com.example.domain.GlobalCurrencyFormatter
import com.example.model.CardCategories
import com.example.model.CardTransaction
import com.example.model.CardTransactionTypes
import com.example.model.DuplicateTransactionPair
import com.example.model.ExpenseDateRange
import com.example.model.ExpenseExportFormat
import com.example.model.ExpenseReportType
import com.example.model.ExpenseSortOrder
import com.example.model.TransactionSplitPart
import com.example.ui.components.AnimatedCountingAmount
import com.example.ui.components.AnimatedStatusIndicatorBadge
import com.example.ui.components.CategoryIconBadge
import com.example.ui.components.SlidingFilterChipStrip
import com.example.ui.components.StaggeredTransactionRowItem
import com.example.ui.components.StatusPill
import com.example.ui.components.SwipeableTransactionRowContainer
import com.example.ui.components.TransactionRowSkeletonList
import com.example.ui.components.TransactionSuccessBanner
import com.example.ui.components.TransactionsAnimatedSummaryCard
import com.example.ui.components.TransactionsEmptyStateCard
import com.example.ui.components.buildCategoryAllocationSlices
import com.example.ui.components.resolveCategoryAccentColor
import com.example.ui.theme.AmberBright
import com.example.ui.theme.AnimatedModalBody
import com.example.ui.theme.CardWiseMotion
import com.example.ui.theme.CobaltSecondary
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GlassMaterialTier
import com.example.ui.theme.LocalCardWiseVisualStyle
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.asFinancialAmount
import com.example.ui.theme.livelyCardSurface
import com.example.ui.theme.livelyInnerGlassSurface
import com.example.ui.theme.pressableControlScale
import com.example.ui.theme.rememberPrefersReducedMotion
import com.example.viewmodel.CardWiseUiState
import com.example.viewmodel.CardWiseViewModel
import kotlin.math.abs

private val QUICK_TX_FILTER_OPTIONS = listOf(
    "ALL" to "All",
    "PURCHASES" to "Purchases",
    "REFUNDS" to "Refunds",
    "PENDING" to "Pending",
    "BUSINESS" to "Business",
    "REVIEW" to "Flagged"
)

@Composable
fun ExpenseTransactionsTab(
    uiState: CardWiseUiState,
    filteredTransactions: List<CardTransaction>,
    viewModel: CardWiseViewModel,
    listState: LazyListState = rememberLazyListState()
) {
    val callbacks = remember(viewModel) { ExpenseTrackerCallbacks.fromViewModel(viewModel) }
    ExpenseTransactionsTab(
        uiState = uiState,
        filteredTransactions = filteredTransactions,
        callbacks = callbacks,
        listState = listState
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExpenseTransactionsTab(
    uiState: CardWiseUiState,
    filteredTransactions: List<CardTransaction>,
    callbacks: ExpenseTrackerCallbacks,
    listState: LazyListState = rememberLazyListState()
) {
    val context = LocalContext.current
    val style = LocalCardWiseVisualStyle.current
    val reducedMotion = rememberPrefersReducedMotion()
    val profile = uiState.portfolio.profile
    val displayCurrency = CountryCurrencyCatalog.normalizeCurrencyCode(profile.effectiveDisplayCurrency)

    var quickFilter by remember { mutableStateOf("ALL") }
    var multiSelectMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(setOf<String>()) }
    var expandedTxId by remember { mutableStateOf<String?>(null) }
    var editingTx by remember { mutableStateOf<CardTransaction?>(null) }
    var categorizingTx by remember { mutableStateOf<CardTransaction?>(null) }
    var pendingDeleteTx by remember { mutableStateOf<CardTransaction?>(null) }
    var showBulkCategoryDialog by remember { mutableStateOf(false) }
    var showBulkTagDialog by remember { mutableStateOf(false) }
    var showAddTxDialog by remember { mutableStateOf(false) }
    var successMessage by remember { mutableStateOf<String?>(null) }
    var showSortMenu by remember { mutableStateOf(false) }

    // Track rows that already ran entrance/amount animations so ordinary scrolling never replays them
    val seenTxIds = remember { mutableSetOf<String>() }
    val animatedAmountKeys = remember { mutableSetOf<String>() }

    val displayTransactions = remember(filteredTransactions, quickFilter) {
        when (quickFilter) {
            "PURCHASES" -> filteredTransactions.filter {
                CardTransactionTypes.normalize(it.transactionType) == "PURCHASE"
            }
            "REFUNDS" -> filteredTransactions.filter {
                val n = CardTransactionTypes.normalize(it.transactionType)
                CardTransactionTypes.isSpendReduction(n) || n == "CASHBACK_REWARD_CREDIT"
            }
            "PENDING" -> filteredTransactions.filter {
                it.pendingStatus.equals("PENDING", ignoreCase = true)
            }
            "BUSINESS" -> filteredTransactions.filter { it.businessExpense }
            "REVIEW" -> filteredTransactions.filter {
                it.alertStatus.equals("FLAGGED", ignoreCase = true) || !it.reviewed
            }
            else -> filteredTransactions
        }
    }

    val duplicatePairs by produceState(
        initialValue = emptyList(),
        key1 = displayTransactions
    ) {
        value = if (displayTransactions.size <= 25) {
            ExpenseIntelligenceEngine.detectDuplicatePairs(displayTransactions)
        } else {
            withContext(Dispatchers.Default) {
                ExpenseIntelligenceEngine.detectDuplicatePairs(displayTransactions)
            }
        }
    }

    val summaryMetrics = remember(displayTransactions, displayCurrency, uiState.fxSnapshot.ratesFromUsd, profile.usdToInrRate, style.isDark) {
        var totalSpend = 0.0
        var totalCredits = 0.0
        var totalPayments = 0.0
        val catTotals = mutableMapOf<String, Double>()

        displayTransactions.forEach { tx ->
            if (tx.excludeFromAnalytics) return@forEach
            val txCurr = CountryCurrencyCatalog.normalizeCurrencyCode(tx.currency.ifBlank { displayCurrency })
            val amt = if (txCurr != displayCurrency) {
                GlobalCurrencyFormatter.convert(tx.amount, txCurr, displayCurrency, uiState.fxSnapshot.ratesFromUsd, profile.usdToInrRate)
            } else tx.amount

            val normType = CardTransactionTypes.normalize(tx.transactionType)
            when {
                CardTransactionTypes.isPayment(normType) -> totalPayments += amt
                CardTransactionTypes.isSpendReduction(normType) || normType == "CASHBACK_REWARD_CREDIT" -> totalCredits += amt
                else -> {
                    totalSpend += amt
                    val normCat = CardCategories.normalize(tx.category)
                    catTotals[normCat] = (catTotals[normCat] ?: 0.0) + amt
                }
            }
        }
        val slices = buildCategoryAllocationSlices(catTotals, totalSpend, isDark = style.isDark, maxNamedSlices = 4)
        Triple(Triple(totalSpend, totalCredits, totalPayments), slices, catTotals)
    }

    val exportSelectedLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) {
            val out = context.contentResolver.openOutputStream(uri) ?: return@rememberLauncherForActivityResult
            val selectedTxs = displayTransactions.filter { it.id in selectedIds }
            val p = uiState.portfolio
            out.use { stream ->
                com.example.data.ExpenseReportExporter.exportToStream(
                    reportType = ExpenseReportType.MONTHLY_EXPENSE,
                    format = ExpenseExportFormat.CSV,
                    outputStream = stream,
                    cards = p.cards,
                    transactions = selectedTxs,
                    budgets = p.budgets,
                    subscriptions = p.subscriptions,
                    merchantRules = p.merchantRules,
                    displayCurrency = p.profile.effectiveDisplayCurrency,
                    fxRatesFromUsd = uiState.fxSnapshot.ratesFromUsd,
                    usdToInrRate = p.profile.usdToInrRate
                )
            }
            successMessage = "Exported ${selectedTxs.size} transaction${if (selectedTxs.size == 1) "" else "s"}"
            selectedIds = emptySet()
            multiSelectMode = false
        }
    }

    val activeFilterCount = remember(uiState.expenseFilter, quickFilter) {
        val f = uiState.expenseFilter
        var count = 0
        if (f.searchQuery.isNotBlank()) count++
        if (f.selectedCardIds.isNotEmpty()) count++
        if (f.selectedBanks.isNotEmpty()) count++
        if (f.selectedCategories.isNotEmpty()) count++
        if (f.selectedTypes.isNotEmpty()) count++
        if (f.dateRange != ExpenseDateRange.ALL_TIME) count++
        if (f.minAmount != null || f.maxAmount != null) count++
        if (quickFilter != "ALL") count++
        count
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("expense_transactions_tab")
    ) {
        // Refined one-shot success feedback banner
        TransactionSuccessBanner(
            message = successMessage,
            onDismiss = { successMessage = null }
        )

        // Single sleek compact toolbar: Search | Sort | Select | Add
        val controlShape = RoundedCornerShape(11.dp)
        val controlBg = when {
            style.isLiquidGlass && style.isDark -> Color(0xBF1E2633)
            style.isLiquidGlass -> Color.White.copy(alpha = 0.66f)
            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
        }
        val controlBorder = when {
            style.isLiquidGlass && style.isDark -> Color.White.copy(alpha = 0.16f)
            style.isLiquidGlass -> Color.White.copy(alpha = 0.80f)
            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 0.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            // Compact glass search pill
            Box(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = if (style.isAppleLiquidGlass) {
                        Modifier
                            .fillMaxWidth()
                            .height(36.dp)
                            .livelyInnerGlassSurface(
                                shape = controlShape,
                                accentColor = style.availableCreditWidget.accent,
                                tier = GlassMaterialTier.CLEAR_GLASS
                            )
                    } else {
                        Modifier
                            .fillMaxWidth()
                            .height(36.dp)
                            .border(1.dp, controlBorder, controlShape)
                            .clip(controlShape)
                            .background(controlBg)
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (uiState.expenseFilter.searchQuery.isEmpty()) {
                                Text(
                                    text = "Search merchant or notes",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = uiState.expenseFilter.searchQuery,
                                onValueChange = { q -> callbacks.onUpdateExpenseFilter { it.copy(searchQuery = q) } },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("expense_tx_search_input")
                            )
                        }
                        if (uiState.expenseFilter.searchQuery.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { callbacks.onUpdateExpenseFilter { it.copy(searchQuery = "") } },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear search",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Compact sort icon pill + dropdown
            Box {
                val isNonDefaultSort = uiState.expenseFilter.sortOrder != ExpenseSortOrder.DATE_DESC
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable { showSortMenu = true }
                        .testTag("expense_sort_dropdown"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = if (style.isAppleLiquidGlass) {
                            Modifier
                                .size(36.dp)
                                .livelyInnerGlassSurface(
                                    shape = controlShape,
                                    tintColor = if (isNonDefaultSort) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f) else null,
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    tier = if (isNonDefaultSort) GlassMaterialTier.FROSTED_GLASS else GlassMaterialTier.CLEAR_GLASS
                                )
                        } else {
                            Modifier
                                .size(36.dp)
                                .border(
                                    1.dp,
                                    if (isNonDefaultSort) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else controlBorder,
                                    controlShape
                                )
                                .clip(controlShape)
                                .background(if (isNonDefaultSort) MaterialTheme.colorScheme.primaryContainer else controlBg)
                        },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Sort,
                            contentDescription = "Sort: ${uiState.expenseFilter.sortOrder.label}",
                            tint = if (isNonDefaultSort) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }

                DropdownMenu(
                    expanded = showSortMenu,
                    onDismissRequest = { showSortMenu = false }
                ) {
                    ExpenseSortOrder.entries.forEach { order ->
                        val isSel = uiState.expenseFilter.sortOrder == order
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = order.label,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            trailingIcon = {
                                if (isSel) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Selected",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            },
                            onClick = {
                                callbacks.onUpdateExpenseFilter { it.copy(sortOrder = order) }
                                showSortMenu = false
                            }
                        )
                    }
                }
            }

            // Compact multi-select toggle icon pill
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable {
                        multiSelectMode = !multiSelectMode
                        if (!multiSelectMode) selectedIds = emptySet()
                    }
                    .testTag("toggle_bulk_select_btn"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = if (style.isAppleLiquidGlass) {
                        Modifier
                            .size(36.dp)
                            .livelyInnerGlassSurface(
                                shape = controlShape,
                                tintColor = if (multiSelectMode) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f) else null,
                                accentColor = MaterialTheme.colorScheme.primary,
                                tier = if (multiSelectMode) GlassMaterialTier.FROSTED_GLASS else GlassMaterialTier.CLEAR_GLASS
                            )
                    } else {
                        Modifier
                            .size(36.dp)
                            .border(
                                1.dp,
                                if (multiSelectMode) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else controlBorder,
                                controlShape
                            )
                            .clip(controlShape)
                            .background(if (multiSelectMode) MaterialTheme.colorScheme.primaryContainer else controlBg)
                    },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (multiSelectMode) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                        contentDescription = if (multiSelectMode) "Exit selection mode" else "Select transactions",
                        tint = if (multiSelectMode) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            // Compact add expense button
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable { showAddTxDialog = true }
                    .testTag("add_expense_tx_button"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = if (style.isAppleLiquidGlass) {
                        Modifier
                            .size(36.dp)
                            .livelyInnerGlassSurface(
                                shape = controlShape,
                                tintColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (style.isDark) 0.78f else 0.84f),
                                accentColor = MaterialTheme.colorScheme.primary,
                                tier = GlassMaterialTier.FROSTED_GLASS
                            )
                    } else {
                        Modifier
                            .size(36.dp)
                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), controlShape)
                            .clip(controlShape)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                    },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add Expense",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Sticky Bulk Action Bar
        AnimatedVisibility(
            visible = multiSelectMode && selectedIds.isNotEmpty(),
            enter = CardWiseMotion.accordionEnter(reducedMotion),
            exit = CardWiseMotion.accordionExit(reducedMotion)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item {
                        Text(
                            text = "${selectedIds.size} selected",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    item {
                        OutlinedButton(onClick = { showBulkCategoryDialog = true }, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Text("Category")
                        }
                    }
                    item {
                        OutlinedButton(onClick = { showBulkTagDialog = true }, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Text("Add Tag")
                        }
                    }
                    item {
                        OutlinedButton(
                            onClick = {
                                val count = selectedIds.size
                                callbacks.onBulkUpdateTransactions(selectedIds, null, null, true, null, null)
                                selectedIds = emptySet()
                                successMessage = "Marked $count as reviewed"
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text("Mark Reviewed")
                        }
                    }
                    item {
                        OutlinedButton(
                            onClick = {
                                val count = selectedIds.size
                                callbacks.onBulkUpdateTransactions(selectedIds, null, null, null, true, null)
                                selectedIds = emptySet()
                                successMessage = "Excluded $count transaction${if (count == 1) "" else "s"}"
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text("Exclude")
                        }
                    }
                    item {
                        OutlinedButton(
                            onClick = { exportSelectedLauncher.launch("cardwise_selected_${CardWiseEngine.todayIso()}.csv") },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text("Export CSV")
                        }
                    }
                    item {
                        OutlinedButton(
                            onClick = {
                                val count = selectedIds.size
                                callbacks.onBulkUpdateTransactions(selectedIds, null, null, null, true, true)
                                selectedIds = emptySet()
                                successMessage = "Deleted $count transaction${if (count == 1) "" else "s"}"
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonError),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text("Delete")
                        }
                    }
                }
            }
        }

        // Smooth transition between shimmer skeletons and live transaction content
        AnimatedContent(
            targetState = uiState.isLoading,
            transitionSpec = {
                if (reducedMotion) fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                else fadeIn(tween(CardWiseMotion.StandardMs, easing = CardWiseMotion.EnterEasing)) togetherWith
                    fadeOut(tween(CardWiseMotion.FastMs, easing = CardWiseMotion.ExitEasing))
            },
            modifier = Modifier.weight(1f).fillMaxWidth(),
            label = "tx_loading_content_switch"
        ) { isLoading ->
            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    TransactionRowSkeletonList(rowCount = 5)
                }
            } else {
                val (totalsTriple, slices, _) = summaryMetrics
                val (totalSpend, totalCredits, totalPayments) = totalsTriple
                val singleSelectedCategory = uiState.expenseFilter.selectedCategories.singleOrNull()

                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 2.dp, bottom = 112.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item(key = "quick_filter_strip") {
                        SlidingFilterChipStrip(
                            options = QUICK_TX_FILTER_OPTIONS,
                            selectedKey = quickFilter,
                            onSelect = { quickFilter = it },
                            testTagPrefix = "tx_quick_filter",
                            compact = true
                        )
                    }

                    if (displayTransactions.isNotEmpty()) {
                        item(key = "animated_summary_card") {
                            TransactionsAnimatedSummaryCard(
                                totalSpend = totalSpend,
                                totalCredits = totalCredits,
                                totalPayments = totalPayments,
                                transactionCount = displayTransactions.size,
                                slices = slices,
                                displayCurrency = displayCurrency,
                                numberLocaleTag = profile.numberLocaleTag,
                                countryCode = profile.countryCode,
                                activeCategoryFilter = singleSelectedCategory,
                                onCategorySliceClick = { cat ->
                                    callbacks.onUpdateExpenseFilter { current ->
                                        val next = if (current.selectedCategories == setOf(cat)) emptySet() else setOf(cat)
                                        current.copy(selectedCategories = next)
                                    }
                                }
                            )
                        }
                    }

                    if (duplicatePairs.isNotEmpty()) {
                        item(key = "duplicate_resolver_banner") {
                            DuplicateResolverBanner(
                                pairs = duplicatePairs,
                                onMerge = { pair ->
                                    callbacks.onMergeDuplicatePair(pair, true)
                                    successMessage = "Merged duplicate transaction"
                                },
                                onDismissPair = { pair ->
                                    callbacks.onUpdateTransactionFull(pair.duplicate.copy(alertStatus = "LEGITIMATE", reviewed = true))
                                    successMessage = "Marked both as legitimate"
                                }
                            )
                        }
                    }

                    if (displayTransactions.isEmpty()) {
                        item(key = "transactions_empty_card") {
                            TransactionsEmptyStateCard(
                                title = "No matching transactions",
                                subtitle = if (activeFilterCount > 0) {
                                    "Try clearing a filter or broadening your date range to view more activity."
                                } else {
                                    "Add an expense manually or import a statement in the Uploads tab."
                                },
                                hasActiveFilters = activeFilterCount > 0,
                                onClearFilters = {
                                    quickFilter = "ALL"
                                    callbacks.onClearExpenseFilter()
                                },
                                onAddTransaction = { showAddTxDialog = true }
                            )
                        }
                    } else {
                        itemsIndexed(
                            items = displayTransactions,
                            key = { _, tx -> tx.id }
                        ) { index, tx ->
                            StaggeredTransactionRowItem(
                                txId = tx.id,
                                index = index,
                                seenTxIds = seenTxIds
                            ) {
                                val isExpanded = !multiSelectMode && expandedTxId == tx.id
                                SwipeableTransactionRowContainer(
                                    enabled = !multiSelectMode,
                                    onEdit = { editingTx = tx },
                                    onCategorize = { categorizingTx = tx },
                                    onDeleteRequest = { pendingDeleteTx = tx }
                                ) {
                                    ExpenseTransactionRowCard(
                                        tx = tx,
                                        displayCurrency = displayCurrency,
                                        fxRatesFromUsd = uiState.fxSnapshot.ratesFromUsd,
                                        usdToInrRate = profile.usdToInrRate,
                                        numberLocaleTag = profile.numberLocaleTag,
                                        countryCode = profile.countryCode,
                                        dateFormatPreference = profile.dateFormatPreference,
                                        multiSelectMode = multiSelectMode,
                                        selected = tx.id in selectedIds,
                                        expanded = isExpanded,
                                        animatedAmountKeys = animatedAmountKeys,
                                        onClick = {
                                            if (multiSelectMode) {
                                                selectedIds = if (tx.id in selectedIds) selectedIds - tx.id else selectedIds + tx.id
                                            } else {
                                                expandedTxId = if (isExpanded) null else tx.id
                                            }
                                        },
                                        onEditClick = { editingTx = tx },
                                        onCategorizeClick = { categorizingTx = tx },
                                        onDeleteClick = { pendingDeleteTx = tx }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (editingTx != null) {
        EditAndSplitTransactionDialog(
            tx = editingTx!!,
            onSave = { updated ->
                callbacks.onUpdateTransactionFull(updated)
                editingTx = null
                successMessage = "Transaction updated"
            },
            onDeleteAudit = {
                val target = editingTx
                editingTx = null
                pendingDeleteTx = target
            },
            onDismiss = { editingTx = null }
        )
    }

    if (categorizingTx != null) {
        val targetTx = categorizingTx!!
        QuickCategorizeTransactionDialog(
            tx = targetTx,
            onSelectCategory = { pickedCat ->
                callbacks.onUpdateTransactionFull(targetTx.copy(category = pickedCat, reviewed = true))
                categorizingTx = null
                successMessage = "Categorized as ${CardCategories.displayLabel(pickedCat)}"
            },
            onDismiss = { categorizingTx = null }
        )
    }

    if (pendingDeleteTx != null) {
        val targetTx = pendingDeleteTx!!
        val txCurr = CountryCurrencyCatalog.normalizeCurrencyCode(targetTx.currency.ifBlank { displayCurrency })
        val amtFmt = GlobalCurrencyFormatter.format(targetTx.amount, txCurr, profile.numberLocaleTag, profile.countryCode)
        AlertDialog(
            onDismissRequest = { pendingDeleteTx = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 0.dp,
            title = { Text("Delete Transaction?", fontWeight = FontWeight.Bold) },
            text = {
                AnimatedModalBody {
                    Text(
                        text = "Remove \"${targetTx.merchant}\" ($amtFmt) from your tracked transactions? This action cannot be undone.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        callbacks.onDeleteTransactionAudit(targetTx)
                        if (expandedTxId == targetTx.id) expandedTxId = null
                        pendingDeleteTx = null
                        successMessage = "Transaction deleted"
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonError, contentColor = Color.White),
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("confirm_delete_tx_button")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteTx = null },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) { Text("Cancel") }
            }
        )
    }

    if (showBulkCategoryDialog) {
        var pickedCat by remember { mutableStateOf("SHOPPING") }
        AlertDialog(
            onDismissRequest = { showBulkCategoryDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 0.dp,
            title = { Text("Change Category (${selectedIds.size} tx)") },
            text = {
                AnimatedModalBody {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        CardCategories.ALL.forEach { cat ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (pickedCat == cat) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                                    .clickable { pickedCat = cat }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CategoryIconBadge(category = cat, size = 28.dp)
                                Text(CardCategories.displayLabel(cat), style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val count = selectedIds.size
                    callbacks.onBulkUpdateTransactions(selectedIds, pickedCat, null, true, null, null)
                    showBulkCategoryDialog = false
                    selectedIds = emptySet()
                    successMessage = "Updated category for $count transaction${if (count == 1) "" else "s"}"
                }) { Text("Apply") }
            },
            dismissButton = {
                TextButton(onClick = { showBulkCategoryDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showBulkTagDialog) {
        var tagInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showBulkTagDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 0.dp,
            title = { Text("Add Tag (${selectedIds.size} tx)") },
            text = {
                AnimatedModalBody {
                    OutlinedTextField(
                        value = tagInput,
                        onValueChange = { tagInput = it },
                        label = { Text("Tag name (e.g. Q4, Reimbursable)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (tagInput.isNotBlank()) {
                        val count = selectedIds.size
                        callbacks.onBulkUpdateTransactions(selectedIds, null, tagInput.trim(), null, null, null)
                        successMessage = "Added tag to $count transaction${if (count == 1) "" else "s"}"
                    }
                    showBulkTagDialog = false
                    selectedIds = emptySet()
                }) { Text("Add Tag") }
            },
            dismissButton = {
                TextButton(onClick = { showBulkTagDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showAddTxDialog) {
        AddManualExpenseDialog(
            cards = uiState.portfolio.cards,
            defaultCurrency = uiState.portfolio.profile.effectiveDisplayCurrency,
            defaultCountryCode = uiState.portfolio.profile.countryCode,
            onSave = { newTx ->
                callbacks.onAddTransaction(newTx)
                showAddTxDialog = false
                successMessage = "Added ${newTx.merchant}"
            },
            onDismiss = { showAddTxDialog = false }
        )
    }
}

@Composable
private fun QuickCategorizeTransactionDialog(
    tx: CardTransaction,
    onSelectCategory: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val currentCat = CardCategories.normalize(tx.category)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 0.dp,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Categorize Transaction", fontWeight = FontWeight.Bold)
                Text(
                    text = tx.merchant,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            AnimatedModalBody {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CardCategories.ALL.forEach { cat ->
                        val isSelected = cat == currentCat
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                                )
                                .clickable { onSelectCategory(cat) }
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CategoryIconBadge(category = cat, size = 30.dp)
                            Text(
                                text = CardCategories.displayLabel(cat),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.weight(1f)
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Current category",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                Text("Close")
            }
        }
    )
}

@Composable
private fun DuplicateResolverBanner(
    pairs: List<DuplicateTransactionPair>,
    onMerge: (DuplicateTransactionPair) -> Unit,
    onDismissPair: (DuplicateTransactionPair) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(CrimsonError.copy(alpha = 0.08f))
            .border(1.dp, CrimsonError.copy(alpha = 0.25f), RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Default.Warning, contentDescription = null, tint = CrimsonError, modifier = Modifier.size(18.dp))
            Text("Duplicate Transaction Detector (${pairs.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = CrimsonError)
        }
        pairs.take(3).forEach { pair ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(pair.reason, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onMerge(pair) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text("Merge & Keep One", style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(
                        onClick = { onDismissPair(pair) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text("Keep Both", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExpenseTransactionRowCard(
    tx: CardTransaction,
    displayCurrency: String,
    fxRatesFromUsd: Map<String, Double>,
    usdToInrRate: Double,
    numberLocaleTag: String,
    countryCode: String,
    dateFormatPreference: String,
    multiSelectMode: Boolean,
    selected: Boolean,
    expanded: Boolean,
    animatedAmountKeys: MutableSet<String>,
    onClick: () -> Unit,
    onEditClick: () -> Unit,
    onCategorizeClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val style = LocalCardWiseVisualStyle.current
    val reducedMotion = rememberPrefersReducedMotion()
    val interactionSource = remember { MutableInteractionSource() }

    val normType = CardTransactionTypes.normalize(tx.transactionType)
    val isReduction = CardTransactionTypes.isSpendReduction(normType) || normType == "CASHBACK_REWARD_CREDIT"
    val isPayment = CardTransactionTypes.isPayment(normType)
    val isFee = CardTransactionTypes.isFeeOrInterest(normType)
    val splits = remember(tx) { ExpenseIntelligenceEngine.parseSplits(tx) }

    val txCurrency = CountryCurrencyCatalog.normalizeCurrencyCode(tx.currency.ifBlank { displayCurrency })
    val normDisplay = CountryCurrencyCatalog.normalizeCurrencyCode(displayCurrency)
    val showConverted = txCurrency != normDisplay
    val convertedAmt = if (showConverted) {
        GlobalCurrencyFormatter.convert(tx.amount, txCurrency, normDisplay, fxRatesFromUsd, usdToInrRate)
    } else tx.amount
    val formattedConverted = if (showConverted) {
        GlobalCurrencyFormatter.format(convertedAmt, normDisplay, numberLocaleTag, countryCode)
    } else null
    val hasOriginalCrossBorder = tx.originalCurrency.isNotBlank() &&
        !tx.originalCurrency.equals(txCurrency, ignoreCase = true) &&
        tx.originalAmount > 0.0
    val formattedDate = CountryCurrencyCatalog.formatDateForUser(tx.transactionDate, dateFormatPreference, countryCode)

    val amountColor = when {
        isReduction -> EmeraldPrimary
        isPayment -> CobaltSecondary
        isFee -> CrimsonError
        else -> MaterialTheme.colorScheme.onSurface
    }
    val prefix = when {
        isReduction || isPayment -> "+"
        else -> "-"
    }

    val statusKey = when {
        tx.alertStatus.equals("FLAGGED", ignoreCase = true) -> "FLAGGED"
        tx.pendingStatus.equals("PENDING", ignoreCase = true) -> "PENDING"
        isReduction -> "REFUNDED"
        else -> "COMPLETED"
    }
    val statusLabel = when (statusKey) {
        "FLAGGED" -> "Flagged"
        "PENDING" -> "Pending"
        "REFUNDED" -> if (normType == "CASHBACK_REWARD_CREDIT") "Credit" else "Refunded"
        else -> "Posted"
    }

    val categoryColor = resolveCategoryAccentColor(tx.category, isDark = style.isDark, merchant = tx.merchant)
    val iconScale by animateFloatAsState(
        targetValue = if (expanded && !reducedMotion) 1.07f else 1f,
        animationSpec = if (reducedMotion) snap() else CardWiseMotion.CardSpring,
        label = "tx_icon_scale"
    )
    val borderAccent by animateColorAsState(
        targetValue = if (expanded) categoryColor.copy(alpha = 0.55f) else Color.Transparent,
        animationSpec = if (reducedMotion) snap() else tween(CardWiseMotion.StandardMs),
        label = "tx_expand_border"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .pressableControlScale(interactionSource = interactionSource, pressedScale = 0.985f)
            .livelyCardSurface(shape = RoundedCornerShape(18.dp))
            .then(
                if (expanded) Modifier.border(1.2.dp, borderAccent, RoundedCornerShape(18.dp))
                else Modifier
            )
            .clip(RoundedCornerShape(18.dp))
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(12.dp)
            .testTag("expense_tx_card_${tx.id}"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (multiSelectMode) {
                Checkbox(checked = selected, onCheckedChange = { onClick() })
            }
            CategoryIconBadge(
                category = tx.category,
                merchant = tx.merchant,
                size = 42.dp,
                modifier = Modifier.graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                }
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tx.merchant,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        AnimatedCountingAmount(
                            targetAmount = tx.amount,
                            currencyCode = txCurrency,
                            numberLocaleTag = numberLocaleTag,
                            countryCode = countryCode,
                            style = MaterialTheme.typography.titleSmall,
                            color = amountColor,
                            prefix = prefix,
                            animationKey = "exp_row_${tx.id}",
                            animatedKeys = animatedAmountKeys,
                            durationMs = 360
                        )
                        if (formattedConverted != null) {
                            Text(
                                text = "≈ $formattedConverted",
                                style = MaterialTheme.typography.labelSmall.asFinancialAmount(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Text(
                    text = "$formattedDate • ${tx.bankName} ${tx.cardName} ${if (tx.lastFourDigits.isNotBlank()) "••${tx.lastFourDigits}" else ""}".trim(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    StatusPill(
                        label = CardCategories.displayLabel(tx.category),
                        color = categoryColor
                    )
                    AnimatedStatusIndicatorBadge(
                        statusKey = statusKey,
                        label = statusLabel
                    )
                    if (splits.size > 1) {
                        StatusPill(label = "Split (${splits.size})", color = CobaltSecondary)
                    }
                    if (tx.businessExpense) {
                        StatusPill(label = "Business", color = EmeraldPrimary)
                    }
                    if (tx.excludeFromAnalytics) {
                        StatusPill(label = "Excluded", color = CrimsonError)
                    }
                    if (showConverted || hasOriginalCrossBorder) {
                        StatusPill(label = txCurrency, color = CobaltSecondary)
                    }
                }
            }
        }

        // Smooth inline expanded details panel
        AnimatedVisibility(
            visible = expanded,
            enter = CardWiseMotion.accordionEnter(reducedMotion),
            exit = CardWiseMotion.accordionExit(reducedMotion)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                if (tx.originalDescription.isNotBlank() && !tx.originalDescription.equals(tx.merchant, ignoreCase = true)) {
                    Text(
                        text = "Statement: ${tx.originalDescription}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (hasOriginalCrossBorder) {
                    val origFmt = GlobalCurrencyFormatter.format(tx.originalAmount, tx.originalCurrency, numberLocaleTag, countryCode)
                    val fxFeeText = if (tx.foreignTransactionFeeAmount > 0.0) {
                        " • FX Fee ${GlobalCurrencyFormatter.format(tx.foreignTransactionFeeAmount, txCurrency, numberLocaleTag, countryCode)}"
                    } else ""
                    Text(
                        text = "Original: $origFmt (${tx.originalCurrency})$fxFeeText",
                        style = MaterialTheme.typography.labelSmall,
                        color = CobaltSecondary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Date: $formattedDate" + if (tx.postingDate.isNotBlank()) " • Posted ${tx.postingDate}" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = CardTransactionTypes.displayLabel(normType),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = amountColor
                    )
                }

                if (splits.size > 1) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Split Breakdown",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        splits.forEach { part ->
                            val frac = if (tx.amount > 0.0) (part.amount / tx.amount).toFloat().coerceIn(0.02f, 1f) else 0f
                            val partColor = resolveCategoryAccentColor(part.category, isDark = style.isDark)
                            val animFrac by animateFloatAsState(
                                targetValue = frac,
                                animationSpec = if (reducedMotion) snap() else tween(420, easing = CardWiseMotion.EnterEasing),
                                label = "split_bar_${part.category}"
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(CardCategories.displayLabel(part.category), style = MaterialTheme.typography.labelSmall)
                                    Text(
                                        GlobalCurrencyFormatter.format(part.amount, txCurrency, numberLocaleTag, countryCode),
                                        style = MaterialTheme.typography.labelSmall.asFinancialAmount()
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(animFrac)
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(partColor)
                                    )
                                }
                            }
                        }
                    }
                }

                if (tx.rewardPointsEarned > 0L || tx.cashbackEarned > 0.0) {
                    Text(
                        text = buildString {
                            append("Rewards: ")
                            if (tx.rewardPointsEarned > 0L) append("${tx.rewardPointsEarned} pts")
                            if (tx.cashbackEarned > 0.0) {
                                if (tx.rewardPointsEarned > 0L) append(" • ")
                                append(GlobalCurrencyFormatter.format(tx.cashbackEarned, txCurrency, numberLocaleTag, countryCode))
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = EmeraldPrimary
                    )
                }

                if (tx.tagsCsv.isNotBlank()) {
                    Text(
                        text = "Tags: ${tx.tagsCsv}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (tx.notes.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (style.isDark) 0.42f else 0.55f)
                    ) {
                        Text(
                            text = tx.notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }

                // Inline Quick Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onEditClick,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Edit", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = onCategorizeClick,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1.2f).minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Default.Category, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Categorize", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                    IconButton(
                        onClick = onDeleteClick,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .background(CrimsonError.copy(alpha = 0.12f))
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete transaction", tint = CrimsonError, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditAndSplitTransactionDialog(
    tx: CardTransaction,
    onSave: (CardTransaction) -> Unit,
    onDeleteAudit: () -> Unit,
    onDismiss: () -> Unit
) {
    var merchant by remember(tx) { mutableStateOf(tx.merchant) }
    var amountStr by remember(tx) { mutableStateOf("%.2f".format(java.util.Locale.US, tx.amount)) }
    var dateStr by remember(tx) { mutableStateOf(tx.transactionDate) }
    var category by remember(tx) { mutableStateOf(CardCategories.normalize(tx.category)) }
    var subcategory by remember(tx) { mutableStateOf(tx.subcategory) }
    var txType by remember(tx) { mutableStateOf(CardTransactionTypes.normalize(tx.transactionType)) }
    var tagsCsv by remember(tx) { mutableStateOf(tx.tagsCsv) }
    var notes by remember(tx) { mutableStateOf(tx.notes) }
    var businessExpense by remember(tx) { mutableStateOf(tx.businessExpense) }
    var excludeFromAnalytics by remember(tx) { mutableStateOf(tx.excludeFromAnalytics) }
    var reviewed by remember(tx) { mutableStateOf(tx.reviewed) }

    val initialSplits = remember(tx) { ExpenseIntelligenceEngine.parseSplits(tx) }
    var splitEnabled by remember(tx) { mutableStateOf(initialSplits.size > 1) }
    val splitParts = remember(tx) {
        mutableStateListOf<Pair<String, String>>().apply {
            if (initialSplits.size > 1) {
                initialSplits.forEach { add(it.category to "%.2f".format(java.util.Locale.US, it.amount)) }
            } else {
                add(category to "%.2f".format(java.util.Locale.US, tx.amount * 0.5))
                add("HOME_FURNITURE" to "%.2f".format(java.util.Locale.US, tx.amount * 0.5))
            }
        }
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    val reducedMotion = rememberPrefersReducedMotion()
    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Edit, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Edit & Classify Transaction", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            AnimatedModalBody {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (tx.originalDescription.isNotBlank()) {
                    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)) {
                        Text(
                            text = "Statement Raw: ${tx.originalDescription}",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = merchant,
                    onValueChange = { merchant = it },
                    label = { Text("Normalized Merchant") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val txCurr = CountryCurrencyCatalog.normalizeCurrencyCode(tx.currency)
                    val txSym = CountryCurrencyCatalog.findCurrency(txCurr).symbol
                    OutlinedTextField(
                        value = amountStr,
                        onValueChange = { amountStr = it },
                        label = { Text("Amount ($txSym $txCurr)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = dateStr,
                        onValueChange = { dateStr = it },
                        label = { Text("Date (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text("Transaction Type", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CardTransactionTypes.ALL.forEach { t ->
                        FilterChip(
                            selected = txType == t,
                            onClick = { txType = t },
                            label = { Text(CardTransactionTypes.displayLabel(t), style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Text("Primary Category (26)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(CardCategories.ALL) { c ->
                        FilterChip(
                            selected = category == c,
                            onClick = { category = c },
                            label = { Text(CardCategories.displayLabel(c), style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                OutlinedTextField(
                    value = subcategory,
                    onValueChange = { subcategory = it },
                    label = { Text("Subcategory (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = tagsCsv,
                    onValueChange = { tagsCsv = it },
                    label = { Text("Tags (comma separated)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes") },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Business Expense", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = businessExpense, onCheckedChange = { businessExpense = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Mark as Reviewed", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = reviewed, onCheckedChange = { reviewed = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Exclude from Analytics", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = excludeFromAnalytics, onCheckedChange = { excludeFromAnalytics = it })
                }

                // Multi-category Split Editor
                HorizontalDivider()
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.AutoMirrored.Filled.CallSplit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("Split Across Categories", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                    Switch(checked = splitEnabled, onCheckedChange = { splitEnabled = it })
                }

                AnimatedVisibility(
                    visible = splitEnabled,
                    enter = CardWiseMotion.accordionEnter(reducedMotion),
                    exit = CardWiseMotion.accordionExit(reducedMotion)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        splitParts.forEachIndexed { idx, (sCat, sAmt) ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
                                    .padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Part ${idx + 1}: ${CardCategories.displayLabel(sCat)}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                    if (splitParts.size > 2) {
                                        IconButton(
                                            onClick = { splitParts.removeAt(idx) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = "Remove split part", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    items(CardCategories.ALL) { c ->
                                        FilterChip(
                                            selected = sCat == c,
                                            onClick = { splitParts[idx] = c to sAmt },
                                            label = { Text(CardCategories.displayLabel(c), style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                                val txCurr = CountryCurrencyCatalog.normalizeCurrencyCode(tx.currency)
                                val txSym = CountryCurrencyCatalog.findCurrency(txCurr).symbol
                                OutlinedTextField(
                                    value = sAmt,
                                    onValueChange = { splitParts[idx] = sCat to it },
                                    label = { Text("Split Amount ($txSym)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        TextButton(
                            onClick = { splitParts.add("OTHER" to "0.00") },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add Split Row")
                        }
                    }
                }

                if (validationError != null) {
                    Text(validationError!!, color = CrimsonError, style = MaterialTheme.typography.bodySmall)
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onSave(tx.copy(alertStatus = "LEGITIMATE", reviewed = true))
                        },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Legitimate")
                    }
                    OutlinedButton(
                        onClick = onDeleteAudit,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonError),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Delete")
                    }
                }
            }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsedAmt = amountStr.toDoubleOrNull()?.takeIf { it > 0.0 }
                    if (merchant.isBlank() || parsedAmt == null) {
                        validationError = "Enter a valid merchant name and positive amount."
                        return@Button
                    }
                    val encodedSplit = if (splitEnabled) {
                        val parsedParts = splitParts.mapNotNull { (c, aStr) ->
                            val a = aStr.toDoubleOrNull() ?: return@mapNotNull null
                            if (a > 0.0) TransactionSplitPart(c, a) else null
                        }
                        val sum = parsedParts.sumOf { it.amount }
                        if (parsedParts.size < 2 || abs(sum - parsedAmt) > 0.02) {
                            val txCurr = CountryCurrencyCatalog.normalizeCurrencyCode(tx.currency)
                            validationError = "Split amounts (${GlobalCurrencyFormatter.format(sum, txCurr)}) must equal total (${GlobalCurrencyFormatter.format(parsedAmt, txCurr)})."
                            return@Button
                        }
                        ExpenseIntelligenceEngine.encodeSplits(parsedParts)
                    } else ""

                    onSave(
                        tx.copy(
                            merchant = merchant.trim(),
                            amount = parsedAmt,
                            transactionDate = dateStr.trim().ifBlank { tx.transactionDate },
                            category = if (splitEnabled) {
                                splitParts.firstOrNull()?.first ?: category
                            } else category,
                            subcategory = subcategory.trim(),
                            transactionType = txType,
                            tagsCsv = tagsCsv.trim(),
                            notes = notes.trim(),
                            businessExpense = businessExpense,
                            excludeFromAnalytics = excludeFromAnalytics,
                            reviewed = reviewed,
                            splitJson = encodedSplit
                        )
                    )
                },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("save_edited_tx_button")
            ) {
                Text("Save Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddManualExpenseDialog(
    cards: List<com.example.model.CreditCard>,
    defaultCurrency: String,
    defaultCountryCode: String,
    onSave: (CardTransaction) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedCard by remember { mutableStateOf(cards.firstOrNull()) }
    var merchant by remember { mutableStateOf("") }
    var amountStr by remember { mutableStateOf("") }
    var dateStr by remember { mutableStateOf(CardWiseEngine.todayIso()) }
    var category by remember { mutableStateOf("SHOPPING") }
    var txType by remember { mutableStateOf("PURCHASE") }
    var notes by remember { mutableStateOf("") }
    var business by remember { mutableStateOf(false) }
    val activeCurrency = CountryCurrencyCatalog.normalizeCurrencyCode(selectedCard?.currency?.ifBlank { defaultCurrency } ?: defaultCurrency)
    val activeSym = CountryCurrencyCatalog.findCurrency(activeCurrency).symbol

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        title = { Text("Add Transaction", fontWeight = FontWeight.Bold) },
        text = {
            AnimatedModalBody {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (cards.isNotEmpty()) {
                    Text("Card", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(cards) { c ->
                            FilterChip(
                                selected = selectedCard?.id == c.id,
                                onClick = { selectedCard = c },
                                label = { Text("${c.cardName} (${c.lastFourDigits})") }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = merchant,
                    onValueChange = { merchant = it },
                    label = { Text("Merchant") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = amountStr,
                        onValueChange = { amountStr = it },
                        label = { Text("Amount ($activeSym $activeCurrency)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = dateStr,
                        onValueChange = { dateStr = it },
                        label = { Text("Date (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text("Type", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("PURCHASE", "REFUND", "CREDIT_CARD_PAYMENT", "ANNUAL_FEE", "INTEREST_CHARGE").forEach { t ->
                        FilterChip(
                            selected = txType == t,
                            onClick = { txType = t },
                            label = { Text(CardTransactionTypes.displayLabel(t), style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Text("Category", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(CardCategories.ALL) { c ->
                        FilterChip(
                            selected = category == c,
                            onClick = { category = c },
                            label = { Text(CardCategories.displayLabel(c), style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Business Expense", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = business, onCheckedChange = { business = it })
                }
            }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountStr.toDoubleOrNull()?.takeIf { it > 0.0 } ?: return@Button
                    val cleanMerch = merchant.trim().ifBlank { return@Button }
                    val c = selectedCard
                    onSave(
                        CardTransaction(
                            cardId = c?.id.orEmpty(),
                            cardName = c?.cardName ?: "Card",
                            bankName = c?.bankName.orEmpty(),
                            lastFourDigits = c?.lastFourDigits.orEmpty(),
                            merchant = ExpenseIntelligenceEngine.normalizeMerchantName(cleanMerch),
                            originalDescription = cleanMerch,
                            amount = amt,
                            currency = activeCurrency,
                            merchantCountryCode = selectedCard?.countryCode?.ifBlank { defaultCountryCode } ?: defaultCountryCode,
                            category = category,
                            transactionDate = dateStr.trim().ifBlank { CardWiseEngine.todayIso() },
                            postingDate = dateStr.trim().ifBlank { CardWiseEngine.todayIso() },
                            transactionType = txType,
                            notes = notes.trim(),
                            businessExpense = business,
                            reviewed = true,
                            dataSource = "MANUAL"
                        )
                    )
                },
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) { Text("Cancel") }
        }
    )
}
