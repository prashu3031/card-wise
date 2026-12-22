package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.CountryCurrencyCatalog
import com.example.domain.ExpenseIntelligenceEngine
import com.example.model.CardCategories
import com.example.model.CardTransaction
import com.example.model.CardTransactionTypes
import com.example.model.CreditCard
import com.example.model.DetectedRecurringCandidate
import com.example.model.DuplicateTransactionPair
import com.example.model.ExpenseBudget
import com.example.model.ExpenseDateRange
import com.example.model.ExpenseExportFormat
import com.example.model.ExpenseFilter
import com.example.model.ExpenseReportType
import com.example.model.ExpenseSubPage
import com.example.model.MerchantRule
import com.example.model.StatementSummaryEdits
import com.example.model.SubscriptionItem
import com.example.ui.components.CardWiseFilterDropdownPill
import com.example.ui.components.CardWiseFilterPill
import com.example.ui.components.DemoModeBanner
import com.example.ui.theme.AnimatedModalBody
import com.example.ui.theme.CardWiseMotion
import com.example.ui.theme.LocalCardWiseVisualStyle
import com.example.ui.theme.livelyCardSurface
import com.example.ui.theme.rememberPrefersReducedMotion
import com.example.viewmodel.CardWiseUiState
import com.example.viewmodel.CardWiseViewModel
import java.io.OutputStream

@Immutable
data class ExpenseTrackerCallbacks(
    val onSetDemoMode: (Boolean) -> Unit = {},
    val onSelectSubPage: (ExpenseSubPage) -> Unit = {},
    val onUpdateExpenseFilter: ((ExpenseFilter) -> ExpenseFilter) -> Unit = {},
    val onClearExpenseFilter: () -> Unit = {},
    val onAnalyzeUploadedStatement: (String, String, ByteArray) -> Unit = { _, _, _ -> },
    val onReportStatementError: (String) -> Unit = {},
    val onGenerateExpenseAiReport: (String?) -> Unit = {},
    val onDismissStatementDraft: () -> Unit = {},
    val onSaveBudget: (ExpenseBudget, Boolean) -> Unit = { _, _ -> },
    val onDeleteBudget: (String) -> Unit = {},
    val onConfirmRecurringCandidate: (DetectedRecurringCandidate) -> Unit = {},
    val onToggleSubscription: (String, Boolean) -> Unit = { _, _ -> },
    val onAddSubscription: (SubscriptionItem) -> Unit = {},
    val onSaveMerchantRule: (MerchantRule, Boolean) -> Unit = { _, _ -> },
    val onDeleteMerchantRule: (String) -> Unit = {},
    val onExportExpenseReportToStream: (ExpenseReportType, ExpenseExportFormat, OutputStream) -> Unit = { _, _, _ -> },
    val onToggleDraftTransaction: (Int) -> Unit = {},
    val onUpdateDraftTransactionCategory: (Int, String) -> Unit = { _, _ -> },
    val onConfirmStatementImport: (CreditCard, Boolean, StatementSummaryEdits) -> Unit = { _, _, _ -> },
    val onConfirmStatementImportToNewCard: (CreditCard) -> Unit = {},
    val onBulkUpdateTransactions: (Set<String>, String?, String?, Boolean?, Boolean?, Boolean?) -> Unit = { _, _, _, _, _, _ -> },
    val onMergeDuplicatePair: (DuplicateTransactionPair, Boolean) -> Unit = { _, _ -> },
    val onUpdateTransactionFull: (CardTransaction) -> Unit = {},
    val onDeleteTransactionAudit: (CardTransaction) -> Unit = {},
    val onAddTransaction: (CardTransaction) -> Unit = {}
) {
    companion object {
        fun fromViewModel(viewModel: CardWiseViewModel): ExpenseTrackerCallbacks = ExpenseTrackerCallbacks(
            onSetDemoMode = viewModel::setDemoMode,
            onSelectSubPage = viewModel::setExpenseSubPage,
            onUpdateExpenseFilter = viewModel::updateExpenseFilter,
            onClearExpenseFilter = viewModel::clearExpenseFilter,
            onAnalyzeUploadedStatement = viewModel::analyzeUploadedStatement,
            onReportStatementError = viewModel::reportStatementError,
            onGenerateExpenseAiReport = viewModel::generateExpenseAiReport,
            onDismissStatementDraft = viewModel::dismissStatementDraft,
            onSaveBudget = viewModel::saveBudget,
            onDeleteBudget = viewModel::deleteBudget,
            onConfirmRecurringCandidate = viewModel::confirmRecurringCandidate,
            onToggleSubscription = viewModel::toggleSubscription,
            onAddSubscription = viewModel::addSubscription,
            onSaveMerchantRule = viewModel::saveMerchantRule,
            onDeleteMerchantRule = viewModel::deleteMerchantRule,
            onExportExpenseReportToStream = viewModel::exportExpenseReportToStream,
            onToggleDraftTransaction = viewModel::toggleDraftTransaction,
            onUpdateDraftTransactionCategory = viewModel::updateDraftTransactionCategory,
            onConfirmStatementImport = viewModel::confirmStatementImport,
            onConfirmStatementImportToNewCard = viewModel::confirmStatementImportToNewCard,
            onBulkUpdateTransactions = { ids, cat, tag, reviewed, excluded, deleted ->
                viewModel.bulkUpdateTransactions(ids, cat, tag, reviewed, excluded, deleted)
            },
            onMergeDuplicatePair = { pair, keepPrimary ->
                viewModel.mergeDuplicatePair(pair, keepPrimary)
            },
            onUpdateTransactionFull = viewModel::updateTransactionFull,
            onDeleteTransactionAudit = viewModel::deleteTransactionAudit,
            onAddTransaction = viewModel::addTransaction
        )
    }
}

@Composable
fun ExpenseTrackerRootScreen(
    uiState: CardWiseUiState,
    viewModel: CardWiseViewModel,
    modifier: Modifier = Modifier
) {
    val callbacks = remember(viewModel) { ExpenseTrackerCallbacks.fromViewModel(viewModel) }
    ExpenseTrackerRootScreen(
        uiState = uiState,
        callbacks = callbacks,
        modifier = modifier
    )
}

@Composable
fun ExpenseTrackerRootScreen(
    uiState: CardWiseUiState,
    callbacks: ExpenseTrackerCallbacks,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val reducedMotion = rememberPrefersReducedMotion()
    val portfolio = uiState.portfolio
    val filter = uiState.expenseFilter

    val filteredTransactions = remember(portfolio.transactions, portfolio.cards, filter) {
        ExpenseIntelligenceEngine.filterTransactions(
            transactions = portfolio.transactions,
            cards = portfolio.cards,
            filter = filter
        )
    }

    var showFilterModal by remember { mutableStateOf(false) }
    val subPageListStates = remember {
        ExpenseSubPage.entries.associateWith { LazyListState() }
    }

    val statementPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
                var fileName = "statement"
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (cursor.moveToFirst() && idx >= 0) {
                        fileName = cursor.getString(idx) ?: "statement"
                    }
                }
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                if (bytes != null && bytes.isNotEmpty()) {
                    callbacks.onAnalyzeUploadedStatement(fileName, mime, bytes)
                } else {
                    callbacks.onReportStatementError("The selected file appears to be empty.")
                }
            } catch (e: Exception) {
                callbacks.onReportStatementError("Could not read statement: ${e.localizedMessage ?: "Permission or format error"}")
            }
        }
    }

    val activeFilterCount = remember(filter) {
        var count = 0
        if (filter.selectedCardIds.isNotEmpty()) count++
        if (filter.selectedBanks.isNotEmpty()) count++
        if (filter.selectedCategories.isNotEmpty()) count++
        if (filter.selectedTypes.isNotEmpty()) count++
        if (filter.dateRange != ExpenseDateRange.ALL_TIME) count++
        if (filter.minAmount != null || filter.maxAmount != null) count++
        if (filter.onlyNeedsReview) count++
        if (filter.businessOnly) count++
        if (filter.includeExcluded) count++
        count
    }

    val launchStatementPicker: () -> Unit = {
        statementPicker.launch(
            arrayOf(
                "application/pdf",
                "text/csv",
                "text/comma-separated-values",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                "application/vnd.ms-excel",
                "*/*"
            )
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("expense_tracker_root")
    ) {
        if (uiState.isDemoMode) {
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                DemoModeBanner(
                    isDemoMode = true,
                    onSwitchMode = { callbacks.onSetDemoMode(false) }
                )
            }
        }

        // 9-Subpage Horizontal Pill Switcher
        ExpenseSubPageBar(
            selected = uiState.expenseSubPage,
            onSelect = { callbacks.onSelectSubPage(it) }
        )

        // Scope & Filter Quick Bar
        ExpenseScopeAndFilterBar(
            uiState = uiState,
            activeFilterCount = activeFilterCount,
            onUpdateFilter = { callbacks.onUpdateExpenseFilter(it) },
            onResetFilter = { callbacks.onClearExpenseFilter() },
            onOpenFilters = { showFilterModal = true },
            onUploadStatement = launchStatementPicker
        )

        // Smooth Subpage Router preserving scroll state per tab
        AnimatedContent(
            targetState = uiState.expenseSubPage,
            transitionSpec = {
                CardWiseMotion.subPageSlideTransform(
                    isForward = uiState.expenseSubPageIsForward,
                    reducedMotion = reducedMotion
                )
            },
            modifier = Modifier.weight(1f).fillMaxWidth(),
            label = "expense_subpage_transition"
        ) { targetSubPage ->
            val tabListState = subPageListStates.getValue(targetSubPage)
            when (targetSubPage) {
                ExpenseSubPage.OVERVIEW -> ExpenseOverviewTab(
                    uiState = uiState,
                    filteredTransactions = filteredTransactions,
                    onNavigateSubPage = { callbacks.onSelectSubPage(it) },
                    onFilterByCategory = { cat ->
                        callbacks.onUpdateExpenseFilter { it.copy(selectedCategories = setOf(cat)) }
                        callbacks.onSelectSubPage(ExpenseSubPage.TRANSACTIONS)
                    },
                    onFilterByMerchant = { merch ->
                        callbacks.onUpdateExpenseFilter { it.copy(searchQuery = merch) }
                        callbacks.onSelectSubPage(ExpenseSubPage.TRANSACTIONS)
                    },
                    onGenerateAiReport = { q -> callbacks.onGenerateExpenseAiReport(q) },
                    listState = tabListState
                )

                ExpenseSubPage.TRANSACTIONS -> ExpenseTransactionsTab(
                    uiState = uiState,
                    filteredTransactions = filteredTransactions,
                    callbacks = callbacks,
                    listState = tabListState
                )

                ExpenseSubPage.UPLOADS -> ExpenseUploadsTab(
                    uiState = uiState,
                    onPickStatement = launchStatementPicker,
                    onDismissError = { callbacks.onDismissStatementDraft() },
                    onViewCardTransactions = { cardId ->
                        callbacks.onUpdateExpenseFilter {
                            ExpenseFilter(selectedCardIds = setOf(cardId))
                        }
                        callbacks.onSelectSubPage(ExpenseSubPage.TRANSACTIONS)
                    },
                    listState = tabListState
                )

                ExpenseSubPage.ANALYTICS -> ExpenseAnalyticsTab(
                    uiState = uiState,
                    filteredTransactions = filteredTransactions,
                    onClearFilters = { callbacks.onClearExpenseFilter() },
                    listState = tabListState
                )

                ExpenseSubPage.CATEGORIES -> ExpenseCategoriesTab(
                    uiState = uiState,
                    filteredTransactions = filteredTransactions,
                    onSelectCategory = { cat ->
                        callbacks.onUpdateExpenseFilter { it.copy(selectedCategories = setOf(cat)) }
                        callbacks.onSelectSubPage(ExpenseSubPage.TRANSACTIONS)
                    },
                    onSelectType = { type ->
                        callbacks.onUpdateExpenseFilter { it.copy(selectedTypes = setOf(type)) }
                        callbacks.onSelectSubPage(ExpenseSubPage.TRANSACTIONS)
                    },
                    listState = tabListState
                )

                ExpenseSubPage.BUDGETS -> ExpenseBudgetsTab(
                    uiState = uiState,
                    filteredTransactions = filteredTransactions,
                    onSaveBudget = { budget, isEdit -> callbacks.onSaveBudget(budget, isEdit) },
                    onDeleteBudget = { id -> callbacks.onDeleteBudget(id) },
                    listState = tabListState
                )

                ExpenseSubPage.RECURRING -> ExpenseRecurringTab(
                    uiState = uiState,
                    filteredTransactions = filteredTransactions,
                    onConfirmCandidate = { callbacks.onConfirmRecurringCandidate(it) },
                    onToggleSubscription = { id, active -> callbacks.onToggleSubscription(id, active) },
                    onAddSubscription = { callbacks.onAddSubscription(it) },
                    listState = tabListState
                )

                ExpenseSubPage.MERCHANTS -> ExpenseMerchantsTab(
                    uiState = uiState,
                    filteredTransactions = filteredTransactions,
                    onFilterByMerchant = { merch ->
                        callbacks.onUpdateExpenseFilter { it.copy(searchQuery = merch) }
                        callbacks.onSelectSubPage(ExpenseSubPage.TRANSACTIONS)
                    },
                    onSaveRule = { rule, isEdit -> callbacks.onSaveMerchantRule(rule, isEdit) },
                    onDeleteRule = { id -> callbacks.onDeleteMerchantRule(id) },
                    listState = tabListState
                )

                ExpenseSubPage.REPORTS -> ExpenseReportsTab(
                    uiState = uiState,
                    filteredTransactions = filteredTransactions,
                    onExportToStream = { reportType, format, out ->
                        callbacks.onExportExpenseReportToStream(reportType, format, out)
                    },
                    listState = tabListState
                )
            }
        }
    }

    if (showFilterModal) {
        ExpenseFilterBottomSheet(
            uiState = uiState,
            current = filter,
            onApply = { updated ->
                callbacks.onUpdateExpenseFilter { updated }
                showFilterModal = false
            },
            onReset = {
                callbacks.onClearExpenseFilter()
                showFilterModal = false
            },
            onDismiss = { showFilterModal = false }
        )
    }

    if (uiState.statementDraft != null) {
        StatementReviewDialog(
            draft = uiState.statementDraft!!,
            cards = portfolio.cards,
            initialCard = portfolio.cards.firstOrNull { it.id == uiState.statementDraft!!.suggestedCardId },
            defaultHolder = portfolio.profile.displayName,
            defaultCountryCode = portfolio.profile.countryCode,
            defaultCurrency = portfolio.profile.effectiveDisplayCurrency,
            onToggleItem = { callbacks.onToggleDraftTransaction(it) },
            onUpdateItemCategory = { idx, cat -> callbacks.onUpdateDraftTransactionCategory(idx, cat) },
            onConfirmExisting = { card, applyBal, edits ->
                callbacks.onConfirmStatementImport(card, applyBal, edits)
            },
            onConfirmNewCard = { newCard ->
                callbacks.onConfirmStatementImportToNewCard(newCard)
            },
            onDismiss = { callbacks.onDismissStatementDraft() }
        )
    }
}

@Composable
private fun ExpenseSubPageBar(
    selected: ExpenseSubPage,
    onSelect: (ExpenseSubPage) -> Unit
) {
    val style = LocalCardWiseVisualStyle.current
    val unselectedContainer = when {
        style.isLiquidGlass && style.isDark -> Color(0xBF1E2633)
        style.isLiquidGlass -> Color.White.copy(alpha = 0.62f)
        else -> MaterialTheme.colorScheme.surface
    }
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("expense_subpage_bar"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(ExpenseSubPage.entries) { page ->
            val isSelected = selected == page
            FilterChip(
                selected = isSelected,
                onClick = { onSelect(page) },
                label = {
                    Text(
                        text = page.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    containerColor = unselectedContainer,
                    labelColor = MaterialTheme.colorScheme.onSurface
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = isSelected,
                    borderColor = if (style.isDark) {
                        Color.White.copy(alpha = 0.16f)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)
                    },
                    selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("expense_tab_${page.name.lowercase()}")
            )
        }
    }
}

@Composable
private fun ExpenseScopeAndFilterBar(
    uiState: CardWiseUiState,
    activeFilterCount: Int,
    onUpdateFilter: ((ExpenseFilter) -> ExpenseFilter) -> Unit,
    onResetFilter: () -> Unit,
    onOpenFilters: () -> Unit,
    onUploadStatement: () -> Unit
) {
    val style = LocalCardWiseVisualStyle.current
    val filter = uiState.expenseFilter
    val cards = uiState.portfolio.cards
    val banks = remember(cards) { cards.map { it.bankName }.filter { it.isNotBlank() }.distinct().sorted() }

    var showScopeMenu by remember { mutableStateOf(false) }
    var showDateMenu by remember { mutableStateOf(false) }

    val hasCardOrBankScope = filter.selectedCardIds.isNotEmpty() || filter.selectedBanks.isNotEmpty()
    val scopeLabel = remember(filter.selectedCardIds, filter.selectedBanks, cards) {
        when {
            !hasCardOrBankScope -> "All Cards"
            filter.selectedCardIds.size == 1 && filter.selectedBanks.isEmpty() -> {
                val c = cards.firstOrNull { it.id in filter.selectedCardIds }
                if (c != null) "${c.cardName} ••${c.lastFourDigits}" else "1 Card"
            }
            filter.selectedBanks.size == 1 && filter.selectedCardIds.isEmpty() -> filter.selectedBanks.first()
            else -> "${filter.selectedCardIds.size + filter.selectedBanks.size} Scoped"
        }
    }

    val pillShape = RoundedCornerShape(14.dp)
    val defaultPillColor = when {
        style.isLiquidGlass && style.isDark -> Color(0xBF1E2633)
        style.isLiquidGlass -> Color.White.copy(alpha = 0.66f)
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
    }
    val defaultBorderColor = when {
        style.isLiquidGlass && style.isDark -> Color.White.copy(alpha = 0.16f)
        style.isLiquidGlass -> Color.White.copy(alpha = 0.80f)
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Row 1: Card/Bank Scope + Date Range with standardized dropdown pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Card / Bank Scope Dropdown Pill
            Box(modifier = Modifier.weight(1.1f)) {
                CardWiseFilterDropdownPill(
                    label = scopeLabel,
                    active = hasCardOrBankScope,
                    leadingIcon = Icons.Default.CreditCard,
                    contentDescription = "Select card or bank scope",
                    onClick = { showScopeMenu = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expense_scope_dropdown")
                )

                DropdownMenu(
                    expanded = showScopeMenu,
                    onDismissRequest = { showScopeMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("All Cards", fontWeight = if (!hasCardOrBankScope) FontWeight.Bold else FontWeight.Normal) },
                        trailingIcon = {
                            if (!hasCardOrBankScope) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        },
                        onClick = {
                            onUpdateFilter { it.copy(selectedCardIds = emptySet(), selectedBanks = emptySet()) }
                            showScopeMenu = false
                        }
                    )
                    if (cards.isNotEmpty()) {
                        HorizontalDivider()
                        Text(
                            text = "Cards",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                        )
                        cards.forEach { card ->
                            val isSel = card.id in filter.selectedCardIds
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "${card.cardName} ••${card.lastFourDigits}",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                },
                                trailingIcon = {
                                    if (isSel) {
                                        Icon(
                                            Icons.Default.Check,
                                            contentDescription = "Selected",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                },
                                onClick = {
                                    onUpdateFilter { cur ->
                                        val next = if (isSel) cur.selectedCardIds - card.id else cur.selectedCardIds + card.id
                                        cur.copy(selectedCardIds = next)
                                    }
                                }
                            )
                        }
                    }
                    if (banks.size > 1) {
                        HorizontalDivider()
                        Text(
                            text = "Banks",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                        )
                        banks.forEach { bank ->
                            val isBankSel = bank in filter.selectedBanks
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = bank,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontWeight = if (isBankSel) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                },
                                trailingIcon = {
                                    if (isBankSel) {
                                        Icon(
                                            Icons.Default.Check,
                                            contentDescription = "Selected",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                },
                                onClick = {
                                    onUpdateFilter { cur ->
                                        val next = if (isBankSel) cur.selectedBanks - bank else cur.selectedBanks + bank
                                        cur.copy(selectedBanks = next)
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // Date Period Dropdown Pill
            val isDateFiltered = filter.dateRange != ExpenseDateRange.ALL_TIME
            Box(modifier = Modifier.weight(0.95f)) {
                CardWiseFilterDropdownPill(
                    label = filter.dateRange.label,
                    active = isDateFiltered,
                    leadingIcon = Icons.Default.CalendarMonth,
                    contentDescription = "Select date range",
                    onClick = { showDateMenu = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expense_date_dropdown")
                )

                DropdownMenu(
                    expanded = showDateMenu,
                    onDismissRequest = { showDateMenu = false }
                ) {
                    ExpenseDateRange.entries.forEach { range ->
                        val selected = filter.dateRange == range
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = range.label,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            trailingIcon = {
                                if (selected) {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = "Selected",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            },
                            onClick = {
                                showDateMenu = false
                                if (range == ExpenseDateRange.CUSTOM) {
                                    onOpenFilters()
                                } else {
                                    onUpdateFilter { it.copy(dateRange = range) }
                                }
                            }
                        )
                    }
                }
            }
        }

        // Row 2: Standardized Filters (with badge) + Import Statement Pill + Conditional Reset
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CardWiseFilterPill(
                label = "All Filters",
                selected = activeFilterCount > 0,
                badgeCount = activeFilterCount,
                leadingIcon = Icons.Default.Tune,
                onClick = onOpenFilters,
                modifier = Modifier
                    .weight(1f)
                    .testTag("expense_open_filters_button")
            )

            Surface(
                shape = pillShape,
                color = MaterialTheme.colorScheme.primary.copy(alpha = if (style.isDark) 0.22f else 0.14f),
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                        pillShape
                    )
                    .clip(pillShape)
                    .clickable(onClick = onUploadStatement)
                    .testTag("expense_quick_upload_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                ) {
                    Icon(
                        imageVector = Icons.Default.UploadFile,
                        contentDescription = "Upload Statement",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Import File",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (activeFilterCount > 0 || filter.searchQuery.isNotBlank()) {
                Surface(
                    shape = pillShape,
                    color = defaultPillColor,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .border(1.dp, defaultBorderColor, pillShape)
                        .clip(pillShape)
                        .clickable(onClick = onResetFilter)
                        .testTag("expense_quick_reset_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Reset filters",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // Conditional Active Filter Strip (hidden when unfiltered to eliminate visual noise)
        val reducedMotion = rememberPrefersReducedMotion()
        AnimatedVisibility(
            visible = activeFilterCount > 0 || filter.searchQuery.isNotBlank(),
            enter = CardWiseMotion.accordionEnter(reducedMotion),
            exit = CardWiseMotion.accordionExit(reducedMotion)
        ) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (filter.searchQuery.isNotBlank()) {
                    item {
                        InputChip(
                            selected = true,
                            onClick = { onUpdateFilter { it.copy(searchQuery = "") } },
                            label = { Text("\"${filter.searchQuery.take(14)}\"", style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                            trailingIcon = { Icon(Icons.Default.Close, contentDescription = "Clear search", modifier = Modifier.size(14.dp)) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }
                if (filter.dateRange != ExpenseDateRange.ALL_TIME) {
                    item {
                        InputChip(
                            selected = true,
                            onClick = { onUpdateFilter { it.copy(dateRange = ExpenseDateRange.ALL_TIME) } },
                            label = { Text(filter.dateRange.label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                            trailingIcon = { Icon(Icons.Default.Close, contentDescription = "Clear date filter", modifier = Modifier.size(14.dp)) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }
                items(filter.selectedCardIds.toList(), key = { "card_$it" }) { cardId ->
                    val card = cards.firstOrNull { it.id == cardId }
                    val chipText = card?.let { "${it.cardName.take(14)} ••${it.lastFourDigits}" } ?: "Card"
                    InputChip(
                        selected = true,
                        onClick = { onUpdateFilter { cur -> cur.copy(selectedCardIds = cur.selectedCardIds - cardId) } },
                        label = { Text(chipText, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                        trailingIcon = { Icon(Icons.Default.Close, contentDescription = "Remove card filter", modifier = Modifier.size(14.dp)) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                }
                items(filter.selectedBanks.toList(), key = { "bank_$it" }) { bank ->
                    InputChip(
                        selected = true,
                        onClick = { onUpdateFilter { cur -> cur.copy(selectedBanks = cur.selectedBanks - bank) } },
                        label = { Text(bank, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                        trailingIcon = { Icon(Icons.Default.Close, contentDescription = "Remove bank filter", modifier = Modifier.size(14.dp)) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                }
                items(filter.selectedCategories.toList(), key = { "cat_$it" }) { cat ->
                    InputChip(
                        selected = true,
                        onClick = { onUpdateFilter { cur -> cur.copy(selectedCategories = cur.selectedCategories - cat) } },
                        label = { Text(CardCategories.displayLabel(cat), style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                        trailingIcon = { Icon(Icons.Default.Close, contentDescription = "Remove category filter", modifier = Modifier.size(14.dp)) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                }
                items(filter.selectedTypes.toList(), key = { "type_$it" }) { type ->
                    InputChip(
                        selected = true,
                        onClick = { onUpdateFilter { cur -> cur.copy(selectedTypes = cur.selectedTypes - type) } },
                        label = { Text(CardTransactionTypes.displayLabel(type), style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                        trailingIcon = { Icon(Icons.Default.Close, contentDescription = "Remove type filter", modifier = Modifier.size(14.dp)) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                }
                if (filter.minAmount != null || filter.maxAmount != null) {
                    item {
                        val dispCurrency = uiState.portfolio.profile.effectiveDisplayCurrency
                        val sym = CountryCurrencyCatalog.findCurrency(dispCurrency).symbol
                        val amtLabel = buildString {
                            if (filter.minAmount != null) append("$sym${filter.minAmount.toInt()}+")
                            if (filter.minAmount != null && filter.maxAmount != null) append(" – ")
                            if (filter.maxAmount != null) append("≤$sym${filter.maxAmount.toInt()}")
                        }
                        InputChip(
                            selected = true,
                            onClick = { onUpdateFilter { it.copy(minAmount = null, maxAmount = null) } },
                            label = { Text(amtLabel, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                            trailingIcon = { Icon(Icons.Default.Close, contentDescription = "Clear amount filter", modifier = Modifier.size(14.dp)) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }
                if (filter.onlyNeedsReview) {
                    item {
                        InputChip(
                            selected = true,
                            onClick = { onUpdateFilter { it.copy(onlyNeedsReview = false) } },
                            label = { Text("Needs Review", style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                            trailingIcon = { Icon(Icons.Default.Close, contentDescription = "Clear review filter", modifier = Modifier.size(14.dp)) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }
                if (filter.businessOnly) {
                    item {
                        InputChip(
                            selected = true,
                            onClick = { onUpdateFilter { it.copy(businessOnly = false) } },
                            label = { Text("Business", style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                            trailingIcon = { Icon(Icons.Default.Close, contentDescription = "Clear business filter", modifier = Modifier.size(14.dp)) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }
                if (filter.includeExcluded) {
                    item {
                        InputChip(
                            selected = true,
                            onClick = { onUpdateFilter { it.copy(includeExcluded = false) } },
                            label = { Text("Incl. Excluded", style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                            trailingIcon = { Icon(Icons.Default.Close, contentDescription = "Hide excluded", modifier = Modifier.size(14.dp)) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }
                item {
                    TextButton(
                        onClick = onResetFilter,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Clear All", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ExpenseFilterBottomSheet(
    uiState: CardWiseUiState,
    current: ExpenseFilter,
    onApply: (ExpenseFilter) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val cards = uiState.portfolio.cards
    val banks = remember(cards) { cards.map { it.bankName }.filter { it.isNotBlank() }.distinct().sorted() }

    var selectedCards by remember(current) { mutableStateOf(current.selectedCardIds) }
    var selectedBanks by remember(current) { mutableStateOf(current.selectedBanks) }
    var selectedCategories by remember(current) { mutableStateOf(current.selectedCategories) }
    var selectedTypes by remember(current) { mutableStateOf(current.selectedTypes) }
    var dateRange by remember(current) { mutableStateOf(current.dateRange) }
    var customStart by remember(current) { mutableStateOf(current.customStartDate) }
    var customEnd by remember(current) { mutableStateOf(current.customEndDate) }
    var minAmt by remember(current) { mutableStateOf(current.minAmount?.toString() ?: "") }
    var maxAmt by remember(current) { mutableStateOf(current.maxAmount?.toString() ?: "") }
    var onlyNeedsReview by remember(current) { mutableStateOf(current.onlyNeedsReview) }
    var businessOnly by remember(current) { mutableStateOf(current.businessOnly) }
    var includeExcluded by remember(current) { mutableStateOf(current.includeExcluded) }

    val draftActiveCount = remember(
        selectedCards, selectedBanks, selectedCategories, selectedTypes,
        dateRange, minAmt, maxAmt, onlyNeedsReview, businessOnly, includeExcluded
    ) {
        var c = 0
        if (selectedCards.isNotEmpty()) c++
        if (selectedBanks.isNotEmpty()) c++
        if (selectedCategories.isNotEmpty()) c++
        if (selectedTypes.isNotEmpty()) c++
        if (dateRange != ExpenseDateRange.ALL_TIME) c++
        if (minAmt.toDoubleOrNull() != null || maxAmt.toDoubleOrNull() != null) c++
        if (onlyNeedsReview) c++
        if (businessOnly) c++
        if (includeExcluded) c++
        c
    }

    val style = LocalCardWiseVisualStyle.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = if (style.isLiquidGlass && !style.isDark) Color(0xFFF3F8FF) else MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        scrimColor = Color(0xFF0A192F).copy(alpha = 0.48f)
    ) {
        AnimatedModalBody(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Sheet Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Filter Expenses", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        text = if (draftActiveCount == 0) "Showing all expenses" else "$draftActiveCount filter group(s) selected",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Default.Close, contentDescription = "Close filters")
                }
            }

            HorizontalDivider(modifier = Modifier.padding(top = 8.dp))

            // Scrollable Grouped Filter Sections
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (cards.isNotEmpty()) {
                    FilterSectionCard(title = "Cards (multi-select)") {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            cards.forEach { c ->
                                val sel = c.id in selectedCards
                                FilterChip(
                                    selected = sel,
                                    onClick = { selectedCards = if (sel) selectedCards - c.id else selectedCards + c.id },
                                    label = { Text("${c.cardName} ••${c.lastFourDigits}", maxLines = 1) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                        }
                    }
                }

                if (banks.size > 1) {
                    FilterSectionCard(title = "Banks") {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            banks.forEach { bank ->
                                val sel = bank in selectedBanks
                                FilterChip(
                                    selected = sel,
                                    onClick = { selectedBanks = if (sel) selectedBanks - bank else selectedBanks + bank },
                                    label = { Text(bank, maxLines = 1) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                        }
                    }
                }

                FilterSectionCard(title = "Date Range") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ExpenseDateRange.entries.forEach { r ->
                            FilterChip(
                                selected = dateRange == r,
                                onClick = { dateRange = r },
                                label = { Text(r.label, maxLines = 1) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }
                    if (dateRange == ExpenseDateRange.CUSTOM) {
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = customStart,
                                onValueChange = { customStart = it },
                                label = { Text("Start YYYY-MM-DD") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = customEnd,
                                onValueChange = { customEnd = it },
                                label = { Text("End YYYY-MM-DD") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                val dispCurrency = uiState.portfolio.profile.effectiveDisplayCurrency
                val sym = CountryCurrencyCatalog.findCurrency(dispCurrency).symbol
                FilterSectionCard(title = "Amount Range ($dispCurrency)") {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = minAmt,
                            onValueChange = { minAmt = it },
                            label = { Text("Min $sym") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = maxAmt,
                            onValueChange = { maxAmt = it },
                            label = { Text("Max $sym") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                FilterSectionCard(
                    title = if (selectedTypes.isEmpty()) "Transaction Types" else "Transaction Types (${selectedTypes.size})"
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CardTransactionTypes.ALL.forEach { t ->
                            val sel = t in selectedTypes
                            FilterChip(
                                selected = sel,
                                onClick = { selectedTypes = if (sel) selectedTypes - t else selectedTypes + t },
                                label = { Text(CardTransactionTypes.displayLabel(t), maxLines = 1) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }
                }

                FilterSectionCard(
                    title = if (selectedCategories.isEmpty()) "Categories" else "Categories (${selectedCategories.size})"
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CardCategories.ALL.forEach { c ->
                            val sel = c in selectedCategories
                            FilterChip(
                                selected = sel,
                                onClick = { selectedCategories = if (sel) selectedCategories - c else selectedCategories + c },
                                label = { Text(CardCategories.displayLabel(c), maxLines = 1) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }
                }

                FilterSectionCard(title = "Options") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Needs Review / Other Only", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = onlyNeedsReview, onCheckedChange = { onlyNeedsReview = it })
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Business Expenses Only", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = businessOnly, onCheckedChange = { businessOnly = it })
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Include Excluded from Analytics", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = includeExcluded, onCheckedChange = { includeExcluded = it })
                        }
                    }
                }
            }

            HorizontalDivider()

            // Sticky Bottom CTA Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onReset,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                ) {
                    Text("Reset All")
                }
                Button(
                    onClick = {
                        onApply(
                            current.copy(
                                selectedCardIds = selectedCards,
                                selectedBanks = selectedBanks,
                                selectedCategories = selectedCategories,
                                selectedTypes = selectedTypes,
                                dateRange = dateRange,
                                customStartDate = customStart.trim(),
                                customEndDate = customEnd.trim(),
                                minAmount = minAmt.toDoubleOrNull(),
                                maxAmount = maxAmt.toDoubleOrNull(),
                                onlyNeedsReview = onlyNeedsReview,
                                businessOnly = businessOnly,
                                includeExcluded = includeExcluded
                            )
                        )
                    },
                    modifier = Modifier
                        .weight(1.4f)
                        .minimumInteractiveComponentSize()
                        .testTag("apply_expense_filters_button")
                ) {
                    Text("Apply Filters")
                }
            }
        }
        }
    }
}

@Composable
private fun FilterSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            content()
        }
    }
}

