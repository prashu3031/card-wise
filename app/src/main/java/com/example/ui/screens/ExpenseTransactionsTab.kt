package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallSplit
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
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
import androidx.compose.ui.window.DialogProperties
import com.example.domain.CardWiseEngine
import com.example.domain.CountryCurrencyCatalog
import com.example.domain.ExpenseIntelligenceEngine
import com.example.domain.GlobalCurrencyFormatter
import com.example.model.CardCategories
import com.example.model.CardTransaction
import com.example.model.CardTransactionTypes
import com.example.model.DuplicateTransactionPair
import com.example.model.ExpenseExportFormat
import com.example.model.ExpenseReportType
import com.example.model.ExpenseSortOrder
import com.example.model.TransactionSplitPart
import com.example.ui.components.CategoryIconBadge
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberBright
import com.example.ui.theme.AnimatedModalBody
import com.example.ui.theme.CardWiseMotion
import com.example.ui.theme.CobaltSecondary
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.LocalCardWiseVisualStyle
import com.example.ui.theme.asFinancialAmount
import com.example.ui.theme.livelyCardSurface
import com.example.ui.theme.rememberPrefersReducedMotion
import com.example.viewmodel.CardWiseUiState
import com.example.viewmodel.CardWiseViewModel
import kotlin.math.abs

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
    val reducedMotion = rememberPrefersReducedMotion()
    val duplicatePairs = remember(filteredTransactions) {
        ExpenseIntelligenceEngine.detectDuplicatePairs(filteredTransactions)
    }

    var multiSelectMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(setOf<String>()) }
    var editingTx by remember { mutableStateOf<CardTransaction?>(null) }
    var showBulkCategoryDialog by remember { mutableStateOf(false) }
    var showBulkTagDialog by remember { mutableStateOf(false) }
    var showAddTxDialog by remember { mutableStateOf(false) }

    val exportSelectedLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) {
            val out = context.contentResolver.openOutputStream(uri) ?: return@rememberLauncherForActivityResult
            val selectedTxs = filteredTransactions.filter { it.id in selectedIds }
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
            selectedIds = emptySet()
            multiSelectMode = false
        }
    }

    val style = LocalCardWiseVisualStyle.current
    var showSortMenu by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("expense_transactions_tab")
    ) {
        // Search & Sort & Multi-Select Toolbar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = uiState.expenseFilter.searchQuery,
                    onValueChange = { q -> callbacks.onUpdateExpenseFilter { it.copy(searchQuery = q) } },
                    placeholder = {
                        Text(
                            text = "Search merchant or notes",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (uiState.expenseFilter.searchQuery.isNotBlank()) {
                            IconButton(
                                onClick = { callbacks.onUpdateExpenseFilter { it.copy(searchQuery = "") } },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f).testTag("expense_tx_search_input")
                )
                IconButton(
                    onClick = { showAddTxDialog = true },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .testTag("add_expense_tx_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Expense", tint = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }

            val controlShape = RoundedCornerShape(12.dp)
            val controlBg = when {
                style.isLiquidGlass && style.isDark -> Color(0xBF1E2633)
                style.isLiquidGlass -> Color.White.copy(alpha = 0.64f)
                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
            }
            val controlBorder = when {
                style.isLiquidGlass && style.isDark -> Color.White.copy(alpha = 0.16f)
                style.isLiquidGlass -> Color.White.copy(alpha = 0.78f)
                else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "${filteredTransactions.size} ${if (filteredTransactions.size == 1) "transaction" else "transactions"}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.CenterVertically)
                        .padding(end = 8.dp)
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box {
                        Surface(
                            shape = controlShape,
                            color = controlBg,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .border(1.dp, controlBorder, controlShape)
                                .clip(controlShape)
                                .clickable { showSortMenu = true }
                                .testTag("expense_sort_dropdown")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Sort,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = uiState.expenseFilter.sortOrder.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowDown,
                                    contentDescription = "Change sort order",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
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

                    Surface(
                        shape = controlShape,
                        color = if (multiSelectMode) MaterialTheme.colorScheme.primaryContainer else controlBg,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .border(
                                1.dp,
                                if (multiSelectMode) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else controlBorder,
                                controlShape
                            )
                            .clip(controlShape)
                            .clickable {
                                multiSelectMode = !multiSelectMode
                                if (!multiSelectMode) selectedIds = emptySet()
                            }
                            .testTag("toggle_bulk_select_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (multiSelectMode) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                                contentDescription = null,
                                tint = if (multiSelectMode) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (multiSelectMode) "Done" else "Select",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (multiSelectMode) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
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
                                callbacks.onBulkUpdateTransactions(selectedIds, null, null, true, null, null)
                                selectedIds = emptySet()
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text("Mark Reviewed")
                        }
                    }
                    item {
                        OutlinedButton(
                            onClick = {
                                callbacks.onBulkUpdateTransactions(selectedIds, null, null, null, true, null)
                                selectedIds = emptySet()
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
                                callbacks.onBulkUpdateTransactions(selectedIds, null, null, null, true, true)
                                selectedIds = emptySet()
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

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (duplicatePairs.isNotEmpty()) {
                item {
                    DuplicateResolverBanner(
                        pairs = duplicatePairs,
                        onMerge = { pair -> callbacks.onMergeDuplicatePair(pair, true) },
                        onDismissPair = { pair ->
                            callbacks.onUpdateTransactionFull(pair.duplicate.copy(alertStatus = "LEGITIMATE", reviewed = true))
                        }
                    )
                }
            }

            if (filteredTransactions.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .livelyCardSurface(shape = RoundedCornerShape(20.dp))
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("No matching transactions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "Try clearing filters or uploading a statement in the Uploads tab.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(filteredTransactions, key = { it.id }) { tx ->
                    val profile = uiState.portfolio.profile
                    ExpenseTransactionRowCard(
                        tx = tx,
                        displayCurrency = profile.effectiveDisplayCurrency,
                        fxRatesFromUsd = uiState.fxSnapshot.ratesFromUsd,
                        usdToInrRate = profile.usdToInrRate,
                        numberLocaleTag = profile.numberLocaleTag,
                        countryCode = profile.countryCode,
                        dateFormatPreference = profile.dateFormatPreference,
                        multiSelectMode = multiSelectMode,
                        selected = tx.id in selectedIds,
                        onClick = {
                            if (multiSelectMode) {
                                selectedIds = if (tx.id in selectedIds) selectedIds - tx.id else selectedIds + tx.id
                            } else {
                                editingTx = tx
                            }
                        }
                    )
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
            },
            onDeleteAudit = {
                callbacks.onDeleteTransactionAudit(editingTx!!)
                editingTx = null
            },
            onDismiss = { editingTx = null }
        )
    }

    if (showBulkCategoryDialog) {
        var pickedCat by remember { mutableStateOf("SHOPPING") }
        AlertDialog(
            onDismissRequest = { showBulkCategoryDialog = false },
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
                    callbacks.onBulkUpdateTransactions(selectedIds, pickedCat, null, true, null, null)
                    showBulkCategoryDialog = false
                    selectedIds = emptySet()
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
                        callbacks.onBulkUpdateTransactions(selectedIds, null, tagInput.trim(), null, null, null)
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
            },
            onDismiss = { showAddTxDialog = false }
        )
    }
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
    onClick: () -> Unit
) {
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
    val formattedNative = GlobalCurrencyFormatter.format(tx.amount, txCurrency, numberLocaleTag, countryCode)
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

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .livelyCardSurface(shape = RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(12.dp)
            .testTag("expense_tx_card_${tx.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (multiSelectMode) {
            Checkbox(checked = selected, onCheckedChange = { onClick() })
        }
        CategoryIconBadge(category = tx.category, merchant = tx.merchant, size = 42.dp)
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
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "$prefix$formattedNative",
                        style = MaterialTheme.typography.titleSmall.asFinancialAmount(),
                        color = amountColor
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
            if (tx.originalDescription.isNotBlank() && !tx.originalDescription.equals(tx.merchant, ignoreCase = true)) {
                Text(
                    text = tx.originalDescription,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "$formattedDate • ${tx.bankName} ${tx.cardName} ${if (tx.lastFourDigits.isNotBlank()) "••${tx.lastFourDigits}" else ""}".trim(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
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
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                StatusPill(
                    label = CardCategories.displayLabel(tx.category),
                    color = MaterialTheme.colorScheme.primary
                )
                if (normType != "PURCHASE") {
                    StatusPill(
                        label = CardTransactionTypes.displayLabel(normType),
                        color = if (isPayment) CobaltSecondary else if (isFee) CrimsonError else EmeraldPrimary
                    )
                }
                if (splits.size > 1) {
                    StatusPill(label = "Split (${splits.size})", color = CobaltSecondary)
                }
                if (tx.businessExpense) {
                    StatusPill(label = "Business", color = EmeraldPrimary)
                }
                if (tx.pendingStatus == "PENDING") {
                    StatusPill(label = "Pending", color = AmberBright)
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
