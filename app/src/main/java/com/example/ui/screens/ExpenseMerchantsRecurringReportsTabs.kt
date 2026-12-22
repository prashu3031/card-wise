package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Rule
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.model.DetectedRecurringCandidate
import com.example.model.ExpenseExportFormat
import com.example.model.ExpenseReportType
import com.example.model.MerchantRule
import com.example.model.SubscriptionItem
import com.example.ui.components.CategoryIconBadge
import com.example.ui.components.KpiMetricTile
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
import java.io.OutputStream

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExpenseRecurringTab(
    uiState: CardWiseUiState,
    filteredTransactions: List<CardTransaction>,
    onConfirmCandidate: (DetectedRecurringCandidate) -> Unit,
    onToggleSubscription: (String, Boolean) -> Unit,
    onAddSubscription: (SubscriptionItem) -> Unit,
    listState: LazyListState = rememberLazyListState()
) {
    val profile = uiState.portfolio.profile
    val dispCurr = profile.effectiveDisplayCurrency
    val fxRates = uiState.fxSnapshot.ratesFromUsd
    val inrRate = profile.usdToInrRate
    val fmt: (Double) -> String = { GlobalCurrencyFormatter.format(it, dispCurr, profile.numberLocaleTag, profile.countryCode) }
    val subs = uiState.portfolio.subscriptions
    val rules = uiState.portfolio.merchantRules
    val candidates = remember(filteredTransactions, subs, rules) {
        ExpenseIntelligenceEngine.detectRecurringCandidates(filteredTransactions, subs, rules)
    }

    val monthlyTotal = remember(subs, candidates, dispCurr, fxRates, inrRate) {
        val activeSum = subs.filter { it.active }.sumOf {
            GlobalCurrencyFormatter.convert(it.monthlyEquivalent, it.currency.ifBlank { dispCurr }, dispCurr, fxRates, inrRate)
        }
        if (activeSum > 0.0) activeSum else candidates.sumOf { it.typicalAmount }
    }
    val annualTotal = monthlyTotal * 12.0
    var showAddDialog by remember { mutableStateOf(false) }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .testTag("expense_recurring_tab"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max)
            ) {
                KpiMetricTile(
                    title = "Monthly Recurring",
                    value = fmt(monthlyTotal),
                    subtitle = "${subs.count { it.active }} active subscription(s)",
                    icon = Icons.Default.Repeat,
                    accentColor = EmeraldPrimary,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
                KpiMetricTile(
                    title = "Annual Run Rate",
                    value = fmt(annualTotal),
                    subtitle = "${candidates.count { it.priceIncreased }} price hike(s)",
                    icon = Icons.Default.Repeat,
                    accentColor = CobaltSecondary,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                SectionHeader(title = "Auto-Detected Recurring (${candidates.size})", modifier = Modifier.weight(1f))
                TextButton(onClick = { showAddDialog = true }, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("Add")
                }
            }
        }

        items(candidates, key = { "${it.merchant}_${it.cardId}" }) { cand ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .livelyCardSurface(shape = RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(cand.merchant, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            "${cand.frequency} • ${cand.cardName} • Next ${cand.nextExpectedDate}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        fmt(cand.typicalAmount),
                        style = MaterialTheme.typography.titleSmall.asFinancialAmount()
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (cand.priceIncreased) {
                        StatusPill(
                            label = "Price hiked from ${fmt(cand.previousAmount)}",
                            color = AmberBright
                        )
                    }
                    if (cand.alreadyTracked) {
                        StatusPill(label = "Tracked", color = EmeraldPrimary)
                    } else {
                        Button(
                            onClick = { onConfirmCandidate(cand) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Confirm Subscription", maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }

        if (subs.isNotEmpty()) {
            item { SectionHeader(title = "Confirmed Subscriptions (${subs.size})") }
            items(subs, key = { it.id }) { sub ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .livelyCardSurface(shape = RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(sub.merchant, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            "${sub.frequency} • ${sub.cardName} • Next ${sub.nextBillingDate}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (sub.priceIncreased) {
                            val sCurr = sub.currency.ifBlank { dispCurr }
                            Text(
                                "Up from ${GlobalCurrencyFormatter.format(sub.previousAmount, sCurr, profile.numberLocaleTag, profile.countryCode)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberBright
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val sCurr = sub.currency.ifBlank { dispCurr }
                        Text(
                            GlobalCurrencyFormatter.format(sub.amount, sCurr, profile.numberLocaleTag, profile.countryCode),
                            style = MaterialTheme.typography.titleSmall.asFinancialAmount()
                        )
                        Switch(checked = sub.active, onCheckedChange = { onToggleSubscription(sub.id, it) })
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var merchant by remember { mutableStateOf("") }
        var amountStr by remember { mutableStateOf("") }
        var frequency by remember { mutableStateOf("MONTHLY") }
        val firstCard = uiState.portfolio.cards.firstOrNull()
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            title = { Text("Add Recurring Subscription") },
            text = {
                AnimatedModalBody {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = merchant, onValueChange = { merchant = it }, label = { Text("Merchant") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    val firstCurr = firstCard?.currency?.ifBlank { dispCurr } ?: dispCurr
                    val firstSym = CountryCurrencyCatalog.findCurrency(firstCurr).symbol
                    OutlinedTextField(
                        value = amountStr,
                        onValueChange = { amountStr = it },
                        label = { Text("Amount ($firstSym $firstCurr)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("MONTHLY", "QUARTERLY", "YEARLY").forEach { f ->
                            FilterChip(selected = frequency == f, onClick = { frequency = f }, label = { Text(f) })
                        }
                    }
                }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amt = amountStr.toDoubleOrNull()?.takeIf { it > 0.0 } ?: return@Button
                    if (merchant.isBlank()) return@Button
                    val firstCurr = firstCard?.currency?.ifBlank { dispCurr } ?: dispCurr
                    onAddSubscription(
                        SubscriptionItem(
                            cardId = firstCard?.id.orEmpty(),
                            cardName = firstCard?.cardName ?: "Card",
                            merchant = merchant.trim(),
                            amount = amt,
                            currency = firstCurr,
                            frequency = frequency,
                            nextBillingDate = CardWiseEngine.todayIso(),
                            active = true
                        )
                    )
                    showAddDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancel") } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExpenseMerchantsTab(
    uiState: CardWiseUiState,
    filteredTransactions: List<CardTransaction>,
    onFilterByMerchant: (String) -> Unit,
    onSaveRule: (MerchantRule, Boolean) -> Unit,
    onDeleteRule: (String) -> Unit,
    listState: LazyListState = rememberLazyListState()
) {
    val profile = uiState.portfolio.profile
    val dispCurr = profile.effectiveDisplayCurrency
    val fxRates = uiState.fxSnapshot.ratesFromUsd
    val inrRate = profile.usdToInrRate
    val fmt: (Double) -> String = { GlobalCurrencyFormatter.format(it, dispCurr, profile.numberLocaleTag, profile.countryCode) }
    val rules = uiState.portfolio.merchantRules
    val merchants = remember(filteredTransactions, rules, dispCurr, fxRates, inrRate) {
        ExpenseIntelligenceEngine.buildMerchantIntelligence(filteredTransactions, rules, dispCurr, fxRates, inrRate)
    }
    var editingRule by remember { mutableStateOf<MerchantRule?>(null) }
    var showRuleDialog by remember { mutableStateOf(false) }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .testTag("expense_merchants_tab"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Custom Merchant Rules (${rules.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Auto-normalize statement descriptions & set categories", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Button(
                    onClick = {
                        editingRule = null
                        showRuleDialog = true
                    },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("add_merchant_rule_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Rule")
                }
            }
        }

        items(rules, key = { it.id }) { rule ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .livelyCardSurface(shape = RoundedCornerShape(16.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                    Icon(Icons.AutoMirrored.Filled.Rule, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text("\"${rule.matchPattern}\" → ${rule.normalizedMerchant}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            "${CardCategories.displayLabel(rule.defaultCategory)}${if (rule.businessDefault) " • Business" else ""}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row {
                    IconButton(
                        onClick = {
                            editingRule = rule
                            showRuleDialog = true
                        },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit rule", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { onDeleteRule(rule.id) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete rule", tint = CrimsonError, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        item {
            SectionHeader(title = "Merchant Intelligence (${merchants.size})")
        }

        items(merchants, key = { it.normalizedMerchant }) { m ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .livelyCardSurface(shape = RoundedCornerShape(18.dp))
                    .clickable { onFilterByMerchant(m.normalizedMerchant) }
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                        CategoryIconBadge(category = m.primaryCategory, merchant = m.normalizedMerchant, size = 38.dp)
                        Column {
                            Text(m.normalizedMerchant, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "${m.transactionCount} tx • Avg ${fmt(m.averageAmount)} • ${m.firstDate}..${m.lastDate}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            fmt(m.totalSpend),
                            style = MaterialTheme.typography.titleSmall.asFinancialAmount()
                        )
                        if (m.trendDeltaPercent != 0.0) {
                            Text(
                                text = "${if (m.trendDeltaPercent > 0) "+" else ""}${"%.0f".format(m.trendDeltaPercent)}% vs prior",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (m.trendDeltaPercent > 0) AmberBright else EmeraldPrimary
                            )
                        }
                    }
                }
                if (m.originalVariations.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        m.originalVariations.take(3).forEach { orig ->
                            Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)) {
                                Text(orig, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRuleDialog) {
        var pattern by remember(editingRule) { mutableStateOf(editingRule?.matchPattern ?: "") }
        var normalized by remember(editingRule) { mutableStateOf(editingRule?.normalizedMerchant ?: "") }
        var category by remember(editingRule) { mutableStateOf(editingRule?.defaultCategory ?: "GROCERIES") }
        var subcat by remember(editingRule) { mutableStateOf(editingRule?.defaultSubcategory ?: "") }
        var business by remember(editingRule) { mutableStateOf(editingRule?.businessDefault ?: false) }

        AlertDialog(
            onDismissRequest = { showRuleDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            title = { Text(if (editingRule != null) "Edit Merchant Rule" else "New Merchant Rule", fontWeight = FontWeight.Bold) },
            text = {
                AnimatedModalBody {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = pattern, onValueChange = { pattern = it }, label = { Text("Statement Match Pattern (e.g. WM SUPERCENTER)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = normalized, onValueChange = { normalized = it }, label = { Text("Clean Merchant Name (e.g. Walmart)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Text("Default Category", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(CardCategories.ALL) { c ->
                            FilterChip(selected = category == c, onClick = { category = c }, label = { Text(CardCategories.displayLabel(c)) })
                        }
                    }
                    OutlinedTextField(value = subcat, onValueChange = { subcat = it }, label = { Text("Subcategory (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Mark Matching Tx as Business", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = business, onCheckedChange = { business = it })
                    }
                }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (pattern.isBlank() || normalized.isBlank()) return@Button
                    onSaveRule(
                        (editingRule ?: MerchantRule()).copy(
                            matchPattern = pattern.trim(),
                            normalizedMerchant = normalized.trim(),
                            defaultCategory = category,
                            defaultSubcategory = subcat.trim(),
                            businessDefault = business,
                            active = true
                        ),
                        editingRule != null
                    )
                    showRuleDialog = false
                }) { Text("Save Rule") }
            },
            dismissButton = { TextButton(onClick = { showRuleDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun ExpenseReportsTab(
    uiState: CardWiseUiState,
    filteredTransactions: List<CardTransaction>,
    onExportToStream: (ExpenseReportType, ExpenseExportFormat, OutputStream) -> Unit,
    listState: LazyListState = rememberLazyListState()
) {
    val context = LocalContext.current
    var pendingReportType by remember { mutableStateOf<ExpenseReportType?>(null) }
    var pendingFormat by remember { mutableStateOf<ExpenseExportFormat?>(null) }

    val csvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(ExpenseExportFormat.CSV.mimeType)
    ) { uri: Uri? ->
        val rType = pendingReportType
        val fmt = pendingFormat
        if (uri != null && rType != null && fmt != null) {
            context.contentResolver.openOutputStream(uri)?.let { out -> onExportToStream(rType, fmt, out) }
        }
    }

    val xlsxLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(ExpenseExportFormat.EXCEL.mimeType)
    ) { uri: Uri? ->
        val rType = pendingReportType
        val fmt = pendingFormat
        if (uri != null && rType != null && fmt != null) {
            context.contentResolver.openOutputStream(uri)?.let { out -> onExportToStream(rType, fmt, out) }
        }
    }

    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(ExpenseExportFormat.PDF.mimeType)
    ) { uri: Uri? ->
        val rType = pendingReportType
        val fmt = pendingFormat
        if (uri != null && rType != null && fmt != null) {
            context.contentResolver.openOutputStream(uri)?.let { out -> onExportToStream(rType, fmt, out) }
        }
    }

    fun launchExport(reportType: ExpenseReportType, format: ExpenseExportFormat) {
        pendingReportType = reportType
        pendingFormat = format
        val slug = reportType.name.lowercase()
        val fileName = "cardwise_${slug}_${CardWiseEngine.todayIso()}.${format.extension}"
        when (format) {
            ExpenseExportFormat.CSV -> csvLauncher.launch(fileName)
            ExpenseExportFormat.EXCEL -> xlsxLauncher.launch(fileName)
            ExpenseExportFormat.PDF -> pdfLauncher.launch(fileName)
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .testTag("expense_reports_tab"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .livelyCardSurface(shape = RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("Financial Reports & Exports", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                val dispCurr = uiState.portfolio.profile.effectiveDisplayCurrency
                Text(
                    "Exporting ${filteredTransactions.size} filtered transaction(s) in $dispCurr. Payments are strictly separated from purchase spending.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        items(ExpenseReportType.entries) { report ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .livelyCardSurface(shape = RoundedCornerShape(20.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(report.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(report.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    ExpenseExportFormat.entries.forEach { fmt ->
                        OutlinedButton(
                            onClick = { launchExport(report, fmt) },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("export_${report.name.lowercase()}_${fmt.name.lowercase()}")
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = when (fmt) {
                                    ExpenseExportFormat.CSV -> "CSV"
                                    ExpenseExportFormat.EXCEL -> "Excel"
                                    ExpenseExportFormat.PDF -> "PDF"
                                },
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}
