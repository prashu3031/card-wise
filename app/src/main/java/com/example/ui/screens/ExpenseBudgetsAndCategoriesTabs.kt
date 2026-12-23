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
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import com.example.model.BudgetStatusItem
import com.example.model.CardCategories
import com.example.model.CardTransaction
import com.example.model.CardTransactionTypes
import com.example.model.ExpenseBudget
import com.example.ui.components.CategoryIconBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberBright
import com.example.ui.theme.AnimatedModalBody
import com.example.ui.theme.CobaltSecondary
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.asFinancialAmount
import com.example.ui.theme.livelyCardSurface
import com.example.viewmodel.CardWiseUiState

@Composable
fun ExpenseCategoriesTab(
    uiState: CardWiseUiState,
    filteredTransactions: List<CardTransaction>,
    onSelectCategory: (String) -> Unit,
    onSelectType: (String) -> Unit,
    listState: LazyListState = rememberLazyListState()
) {
    val profile = uiState.portfolio.profile
    val dispCurr = profile.effectiveDisplayCurrency
    val fxRates = uiState.fxSnapshot.ratesFromUsd
    val inrRate = profile.usdToInrRate
    val fmt: (Double) -> String = { GlobalCurrencyFormatter.format(it, dispCurr, profile.numberLocaleTag, profile.countryCode) }
    val breakdown = remember(filteredTransactions, dispCurr, fxRates, inrRate) {
        ExpenseIntelligenceEngine.computeCategoryBreakdown(filteredTransactions, dispCurr, fxRates, inrRate)
    }
    val sliceMap = remember(breakdown) { breakdown.associateBy { it.category } }
    val typeCounts = remember(filteredTransactions) {
        filteredTransactions.groupBy { CardTransactionTypes.normalize(it.transactionType) }
    }

    // Build sorted transaction type summaries (active first, highest total first)
    val sortedTypeSummaries = remember(typeCounts, dispCurr, fxRates, inrRate) {
        CardTransactionTypes.ALL.map { t ->
            val list = typeCounts[t].orEmpty()
            val sum = list.sumOf {
                GlobalCurrencyFormatter.convert(it.amount, it.currency.ifBlank { dispCurr }, dispCurr, fxRates, inrRate)
            }
            Triple(t, list.size, sum)
        }.sortedWith(
            compareByDescending<Triple<String, Int, Double>> { it.second > 0 }
                .thenByDescending { it.third }
                .thenBy { CardTransactionTypes.displayLabel(it.first) }
        )
    }
    val activeTypeSummaries = remember(sortedTypeSummaries) { sortedTypeSummaries.filter { it.second > 0 } }
    var showAllTypes by remember { mutableStateOf(false) }
    val visibleTypes = if (showAllTypes || activeTypeSummaries.isEmpty()) sortedTypeSummaries else activeTypeSummaries
    val hiddenTypeCount = (sortedTypeSummaries.size - activeTypeSummaries.size).coerceAtLeast(0)

    // Build sorted category summaries (highest spend first, then count, then alphabetical)
    val sortedCategories = remember(sliceMap) {
        CardCategories.ALL.map { cat ->
            val slice = sliceMap[cat]
            Triple(cat, slice?.transactionCount ?: 0, slice?.amount ?: 0.0) to (slice?.percent ?: 0.0)
        }.sortedWith(
            compareByDescending<Pair<Triple<String, Int, Double>, Double>> { it.first.third > 0.0 || it.first.second > 0 }
                .thenByDescending { it.first.third }
                .thenByDescending { it.first.second }
                .thenBy { CardCategories.displayLabel(it.first.first) }
        )
    }
    val activeCategories = remember(sortedCategories) { sortedCategories.filter { it.first.third > 0.0 || it.first.second > 0 } }
    var showAllCategories by remember { mutableStateOf(false) }
    val visibleCategories = if (showAllCategories || activeCategories.isEmpty()) sortedCategories else activeCategories
    val hiddenCategoryCount = (sortedCategories.size - activeCategories.size).coerceAtLeast(0)

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .testTag("expense_categories_tab"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Section 1: Clean 2-column Transaction Types summary grid (active first)
        item(key = "transaction_types_section") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SectionHeader(
                    title = "Transaction Types",
                    actionLabel = if (activeTypeSummaries.isNotEmpty() && hiddenTypeCount > 0) {
                        if (showAllTypes) "Active only" else "Show all ${sortedTypeSummaries.size}"
                    } else null,
                    onActionClick = if (activeTypeSummaries.isNotEmpty() && hiddenTypeCount > 0) {
                        { showAllTypes = !showAllTypes }
                    } else null
                )

                val typeRows = visibleTypes.chunked(2)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    typeRows.forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { (typeKey, count, sum) ->
                                val isActive = count > 0
                                val accentColor = when {
                                    !isActive -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                    typeKey == "PURCHASE" -> CobaltSecondary
                                    typeKey == "PAYMENT" -> MaterialTheme.colorScheme.primary
                                    typeKey == "REFUND" || typeKey == "CASHBACK_REWARD_CREDIT" || typeKey == "REVERSAL" -> EmeraldPrimary
                                    typeKey.contains("FEE") || typeKey == "INTEREST_CHARGE" -> AmberBright
                                    else -> MaterialTheme.colorScheme.secondary
                                }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .livelyCardSurface(shape = RoundedCornerShape(16.dp), borderWidth = 1.dp)
                                        .clickable { onSelectType(typeKey) }
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                        .testTag("tx_type_tile_${typeKey.lowercase()}"),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(accentColor)
                                        )
                                        Text(
                                            text = CardTransactionTypes.displayLabel(typeKey),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (isActive) {
                                                MaterialTheme.colorScheme.onSurface
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = fmt(sum),
                                            style = MaterialTheme.typography.titleSmall.asFinancialAmount(),
                                            color = if (isActive) {
                                                MaterialTheme.colorScheme.onSurface
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(
                                                    if (isActive) accentColor.copy(alpha = 0.14f)
                                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                                )
                                                .padding(horizontal = 7.dp, vertical = 2.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "$count tx",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isActive) accentColor else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // Section 2: Single sleek grouped Liquid Glass Expense Categories card
        item(key = "expense_categories_section") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SectionHeader(
                    title = "Expense Categories",
                    actionLabel = if (activeCategories.isNotEmpty() && hiddenCategoryCount > 0) {
                        if (showAllCategories) "Active only" else "Show all ${sortedCategories.size}"
                    } else null,
                    onActionClick = if (activeCategories.isNotEmpty() && hiddenCategoryCount > 0) {
                        { showAllCategories = !showAllCategories }
                    } else null
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .livelyCardSurface(shape = RoundedCornerShape(20.dp), borderWidth = 1.dp)
                ) {
                    if (activeCategories.isEmpty()) {
                        Text(
                            text = "No spending recorded in this filter yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                        )
                    }

                    visibleCategories.forEachIndexed { idx, (triple, pct) ->
                        val (cat, count, amt) = triple
                        val isActive = amt > 0.0 || count > 0
                        val fraction = (pct / 100.0).toFloat().coerceIn(0f, 1f)
                        val purchaseWord = if (count == 1) "purchase" else "purchases"

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectCategory(cat) }
                                .padding(horizontal = 14.dp, vertical = 11.dp)
                                .testTag("category_row_${cat.lowercase()}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CategoryIconBadge(category = cat, size = 36.dp)
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = CardCategories.displayLabel(cat),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (isActive) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = fmt(amt),
                                        style = MaterialTheme.typography.bodyMedium.asFinancialAmount(),
                                        color = if (isActive) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                                        }
                                    )
                                }
                                // Sleek rounded progress bar (no M3 stop-indicator dot)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                                ) {
                                    if (fraction > 0f) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(fraction)
                                                .height(5.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary)
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "$count $purchaseWord",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${"%.1f".format(pct)}% of net spend",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        val isLastRow = idx == visibleCategories.lastIndex
                        if (!isLastRow || (activeCategories.isNotEmpty() && hiddenCategoryCount > 0)) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = if (isLastRow) 0.dp else 62.dp, end = if (isLastRow) 0.dp else 14.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                            )
                        }
                    }

                    if (activeCategories.isNotEmpty() && hiddenCategoryCount > 0) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clickable { showAllCategories = !showAllCategories }
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .testTag("toggle_unused_categories_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = if (showAllCategories) {
                                    "Hide $hiddenCategoryCount unused categories"
                                } else {
                                    "Show $hiddenCategoryCount unused categories"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = if (showAllCategories) {
                                    Icons.Default.KeyboardArrowUp
                                } else {
                                    Icons.Default.KeyboardArrowDown
                                },
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ExpenseBudgetsTab(
    uiState: CardWiseUiState,
    filteredTransactions: List<CardTransaction>,
    onSaveBudget: (ExpenseBudget, Boolean) -> Unit,
    onDeleteBudget: (String) -> Unit,
    listState: LazyListState = rememberLazyListState()
) {
    val profile = uiState.portfolio.profile
    val dispCurr = profile.effectiveDisplayCurrency
    val fxRates = uiState.fxSnapshot.ratesFromUsd
    val inrRate = profile.usdToInrRate
    val budgets = uiState.portfolio.budgets
    val (statuses, alerts) = remember(budgets, filteredTransactions, dispCurr, fxRates, inrRate) {
        ExpenseIntelligenceEngine.evaluateBudgets(budgets, filteredTransactions, dispCurr, fxRates, inrRate)
    }

    var editingBudget by remember { mutableStateOf<ExpenseBudget?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .testTag("expense_budgets_tab"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val stackBtn = maxWidth < 360.dp
                val titleCol: @Composable (Modifier) -> Unit = { m ->
                    Column(modifier = m) {
                        Text("Smart Budgets & Alerts", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Monthly/yearly limits with 50%–100% alerts & rollover", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                val newBtn: @Composable (Modifier) -> Unit = { bm ->
                    Button(
                        onClick = {
                            editingBudget = null
                            showCreateDialog = true
                        },
                        modifier = bm.minimumInteractiveComponentSize().testTag("add_budget_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New Budget", maxLines = 1, softWrap = false)
                    }
                }
                if (stackBtn) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        titleCol(Modifier.fillMaxWidth())
                        newBtn(Modifier.fillMaxWidth())
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        titleCol(Modifier.weight(1f))
                        newBtn(Modifier)
                    }
                }
            }
        }

        if (alerts.isNotEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(AmberBright.copy(alpha = 0.12f))
                        .border(1.dp, AmberBright.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = AmberBright, modifier = Modifier.size(18.dp))
                        Text("Active Budget Threshold Alerts", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    alerts.forEach { a ->
                        Text("• ${a.message}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        if (statuses.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .livelyCardSurface(shape = RoundedCornerShape(20.dp))
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("No active budgets", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Tap New Budget to set a monthly or yearly limit for all spending or any category.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            items(statuses, key = { it.budget.id }) { status ->
                BudgetProgressCard(
                    item = status,
                    displayCurrency = dispCurr,
                    numberLocaleTag = profile.numberLocaleTag,
                    countryCode = profile.countryCode,
                    onEdit = {
                        editingBudget = status.budget
                        showCreateDialog = true
                    },
                    onDelete = { onDeleteBudget(status.budget.id) }
                )
            }
        }
    }

    if (showCreateDialog) {
        AddEditBudgetDialog(
            initial = editingBudget,
            defaultCurrency = dispCurr,
            onSave = { b ->
                onSaveBudget(b, editingBudget != null)
                showCreateDialog = false
            },
            onDismiss = { showCreateDialog = false }
        )
    }
}

@Composable
private fun BudgetProgressCard(
    item: BudgetStatusItem,
    displayCurrency: String,
    numberLocaleTag: String,
    countryCode: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val b = item.budget
    val curr = CountryCurrencyCatalog.normalizeCurrencyCode(b.currency.ifBlank { displayCurrency })
    val fmt: (Double) -> String = { GlobalCurrencyFormatter.format(it, curr, numberLocaleTag, countryCode) }
    val isAll = b.category == "ALL"
    val title = if (isAll) "Overall Portfolio Budget" else CardCategories.displayLabel(b.category)
    val barColor = when {
        item.percentUsed >= 100.0 -> CrimsonError
        item.percentUsed >= 75.0 -> AmberBright
        else -> EmeraldPrimary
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
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                CategoryIconBadge(category = if (isAll) "OTHER" else b.category, size = 38.dp)
                Column {
                    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${b.period} • Limit ${fmt(b.limitAmount)}" +
                            if (item.rolloverCarryover > 0.0) " (+${fmt(item.rolloverCarryover)} rollover)" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row {
                IconButton(onClick = onEdit, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit budget", modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDelete, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete budget", tint = CrimsonError, modifier = Modifier.size(18.dp))
                }
            }
        }

        LinearProgressIndicator(
            progress = { (item.percentUsed / 100.0).toFloat().coerceIn(0f, 1f) },
            color = barColor,
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Spent ${fmt(item.spent)} (${"%.0f".format(item.percentUsed)}%)",
                style = MaterialTheme.typography.labelMedium.asFinancialAmount(),
                color = barColor,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = if (item.remaining >= 0.0) "${fmt(item.remaining)} left" else "Over by ${fmt(-item.remaining)}",
                style = MaterialTheme.typography.labelMedium.asFinancialAmount(),
                color = if (item.remaining >= 0.0) EmeraldPrimary else CrimsonError,
                maxLines = 1,
                softWrap = false
            )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Projected end-of-period: ${fmt(item.projectedEndOfPeriodSpend)}",
                style = MaterialTheme.typography.labelSmall,
                color = CobaltSecondary,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "Prior period: ${fmt(item.priorPeriodSpend)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false
            )
        }
        if (item.alertLevel > 0) {
            StatusPill(
                label = "Alert triggered at ${item.alertLevel}%",
                color = if (item.alertLevel >= 100) CrimsonError else AmberBright
            )
        }
    }
}

@Composable
private fun AddEditBudgetDialog(
    initial: ExpenseBudget?,
    defaultCurrency: String,
    onSave: (ExpenseBudget) -> Unit,
    onDismiss: () -> Unit
) {
    var category by remember(initial) { mutableStateOf(initial?.category ?: "GROCERIES") }
    var period by remember(initial) { mutableStateOf(initial?.period ?: "MONTHLY") }
    var budgetCurrency by remember(initial) { mutableStateOf(CountryCurrencyCatalog.normalizeCurrencyCode(initial?.currency?.ifBlank { defaultCurrency } ?: defaultCurrency)) }
    var limitStr by remember(initial) { mutableStateOf(initial?.limitAmount?.toInt()?.toString() ?: "500") }
    var alert50 by remember(initial) { mutableStateOf(initial?.alertAt50 ?: true) }
    var alert75 by remember(initial) { mutableStateOf(initial?.alertAt75 ?: true) }
    var alert90 by remember(initial) { mutableStateOf(initial?.alertAt90 ?: true) }
    var alert100 by remember(initial) { mutableStateOf(initial?.alertAt100 ?: true) }
    var rollover by remember(initial) { mutableStateOf(initial?.rolloverEnabled ?: false) }
    val bSym = CountryCurrencyCatalog.findCurrency(budgetCurrency).symbol

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        title = { Text(if (initial != null) "Edit Budget" else "New Smart Budget", fontWeight = FontWeight.Bold) },
        text = {
            AnimatedModalBody {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Period", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("MONTHLY", "YEARLY").forEach { p ->
                        FilterChip(selected = period == p, onClick = { period = p }, label = { Text(p) })
                    }
                }
                Text("Scope / Category", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(selected = category == "ALL", onClick = { category = "ALL" }, label = { Text("All Spending") })
                    }
                    items(CardCategories.ALL) { c ->
                        FilterChip(selected = category == c, onClick = { category = c }, label = { Text(CardCategories.displayLabel(c)) })
                    }
                }
                OutlinedTextField(
                    value = limitStr,
                    onValueChange = { limitStr = it },
                    label = { Text("Budget Limit ($bSym $budgetCurrency)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Currency", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("USD", "INR", "GBP", "EUR", "CAD", "AUD", "JPY", "SGD", "AED")) { code ->
                        FilterChip(
                            selected = budgetCurrency == code,
                            onClick = { budgetCurrency = code },
                            label = { Text(code) }
                        )
                    }
                }
                HorizontalDivider()
                Text("Alert Thresholds", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Alert at 50%", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = alert50, onCheckedChange = { alert50 = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Alert at 75%", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = alert75, onCheckedChange = { alert75 = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Alert at 90%", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = alert90, onCheckedChange = { alert90 = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Alert at 100% (Exceeded)", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = alert100, onCheckedChange = { alert100 = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Enable Unused Budget Rollover", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = rollover, onCheckedChange = { rollover = it })
                }
            }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = limitStr.toDoubleOrNull()?.takeIf { it > 0.0 } ?: return@Button
                    onSave(
                        (initial ?: ExpenseBudget()).copy(
                            category = category,
                            period = period,
                            limitAmount = amt,
                            currency = budgetCurrency,
                            alertAt50 = alert50,
                            alertAt75 = alert75,
                            alertAt90 = alert90,
                            alertAt100 = alert100,
                            rolloverEnabled = rollover,
                            active = true
                        )
                    )
                },
                modifier = Modifier.minimumInteractiveComponentSize()
            ) { Text("Save Budget") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) { Text("Cancel") }
        }
    )
}
