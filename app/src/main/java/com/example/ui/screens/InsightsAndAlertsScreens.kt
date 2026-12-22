package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.domain.CardWiseEngine
import com.example.model.CardCategories
import com.example.model.CardTransaction
import com.example.model.CreditCard
import com.example.model.SubscriptionItem
import com.example.model.TransactionAnomaly
import com.example.ui.components.CardWiseFilterPill
import com.example.ui.components.CategoryIconBadge
import com.example.ui.components.DemoModeBanner
import com.example.ui.components.EmptyPortfolioCard
import com.example.ui.components.KpiMetricTile
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberBright
import com.example.ui.theme.AnimatedModalBody
import com.example.ui.theme.CardWiseMotion
import com.example.ui.theme.CobaltSecondary
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.FinancialAnimatedText
import com.example.ui.theme.LocalCardWiseVisualStyle
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.asFinancialAmount
import com.example.ui.theme.livelyCardSurface
import com.example.ui.theme.rememberPrefersReducedMotion
import com.example.viewmodel.CardWiseUiState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

// ============================================================================
// 1. TRANSACTION ALERTS & DUPLICATE DETECTOR SCREEN
// ============================================================================

@Composable
fun TransactionAlertsScreen(
    uiState: CardWiseUiState,
    onAddTransaction: (CardTransaction) -> Unit,
    onUpdateAlert: (String, String, String) -> Unit,
    onSwitchMode: (Boolean) -> Unit
) {
    val portfolio = uiState.portfolio
    val anomalies = remember(portfolio.transactions) {
        CardWiseEngine.detectAnomalies(portfolio.transactions)
    }
    var showAddTxDialog by remember { mutableStateOf(false) }
    var noteTargetTx by remember { mutableStateOf<CardTransaction?>(null) }
    var selectedFilter by remember { mutableStateOf("ALERTS") } // ALERTS, ALL

    Box(modifier = Modifier.fillMaxSize().testTag("transaction_alerts_screen")) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                DemoModeBanner(
                    isDemoMode = uiState.isDemoMode,
                    onSwitchMode = { onSwitchMode(!uiState.isDemoMode) }
                )
            }

            // Informational-only disclaimer banner
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Informational indicator",
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Alerts highlight potential duplicate charges, unusual purchase sizes, or rapid repeat billing based on your logged data. They are informational indicators — not confirmed fraud. Contact your issuer directly to dispute charges.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            // Summary KPIs
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiMetricTile(
                        title = "Active Alerts",
                        value = "${anomalies.size}",
                        subtitle = "${anomalies.count { it.severity == "HIGH" }} high priority",
                        icon = Icons.Default.Warning,
                        accentColor = if (anomalies.isNotEmpty()) CrimsonError else EmeraldPrimary,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    KpiMetricTile(
                        title = "Logged Activity",
                        value = "${portfolio.transactions.size}",
                        subtitle = "Transactions tracked",
                        icon = Icons.AutoMirrored.Filled.ReceiptLong,
                        accentColor = CobaltSecondary,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
            }

            // Filter Chips
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        CardWiseFilterPill(
                            label = "Potential Alerts (${anomalies.size})",
                            selected = selectedFilter == "ALERTS",
                            onClick = { selectedFilter = "ALERTS" },
                            modifier = Modifier.testTag("filter_alerts_only")
                        )
                    }
                    item {
                        CardWiseFilterPill(
                            label = "All Transactions (${portfolio.transactions.size})",
                            selected = selectedFilter == "ALL",
                            onClick = { selectedFilter = "ALL" },
                            modifier = Modifier.testTag("filter_all_transactions")
                        )
                    }
                }
            }

            if (selectedFilter == "ALERTS") {
                if (anomalies.isEmpty()) {
                    item {
                        EmptyPortfolioCard(
                            title = "No Suspicious Patterns Found",
                            message = "Your recent logged transactions look clean with no duplicate charges or unusual spikes.",
                            actionText = "Log Transaction",
                            onAction = { showAddTxDialog = true }
                        )
                    }
                } else {
                    items(anomalies, key = { "${it.transaction.id}_${it.detectionType}" }) { anomaly ->
                        AnomalyAlertCard(
                            anomaly = anomaly,
                            onMarkLegitimate = { onUpdateAlert(anomaly.transaction.id, "LEGITIMATE", anomaly.transaction.notes) },
                            onFlagSuspicious = { onUpdateAlert(anomaly.transaction.id, "FLAGGED", anomaly.reason) },
                            onDismiss = { onUpdateAlert(anomaly.transaction.id, "DISMISSED", anomaly.transaction.notes) },
                            onEditNote = { noteTargetTx = anomaly.transaction }
                        )
                    }
                }
            } else {
                if (portfolio.transactions.isEmpty()) {
                    item {
                        EmptyPortfolioCard(
                            title = "No Transactions Logged",
                            message = "Add transactions manually or import a CSV/PDF statement from My Credit Cards.",
                            actionText = "Add Transaction",
                            onAction = { showAddTxDialog = true }
                        )
                    }
                } else {
                    items(portfolio.transactions, key = { it.id }) { tx ->
                        TransactionRowCard(
                            tx = tx,
                            onFlag = { onUpdateAlert(tx.id, "FLAGGED", tx.notes.ifBlank { "Flagged for manual check" }) },
                            onMarkLegitimate = { onUpdateAlert(tx.id, "LEGITIMATE", tx.notes) }
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showAddTxDialog = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_transaction_fab")
        ) {
            Icon(Icons.Default.Add, contentDescription = "Log transaction")
        }
    }

    if (showAddTxDialog) {
        AddTransactionDialog(
            cards = portfolio.cards,
            onDismiss = { showAddTxDialog = false },
            onSave = { tx ->
                onAddTransaction(tx)
                showAddTxDialog = false
            }
        )
    }

    noteTargetTx?.let { tx ->
        var noteText by remember(tx.id) { mutableStateOf(tx.notes) }
        AlertDialog(
            onDismissRequest = { noteTargetTx = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            title = { Text("Transaction Note") },
            text = {
                AnimatedModalBody {
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text("Note for ${tx.merchant}") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateAlert(tx.id, tx.alertStatus, noteText.trim())
                    noteTargetTx = null
                }) { Text("Save Note") }
            },
            dismissButton = {
                TextButton(onClick = { noteTargetTx = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun AnomalyAlertCard(
    anomaly: TransactionAnomaly,
    onMarkLegitimate: () -> Unit,
    onFlagSuspicious: () -> Unit,
    onDismiss: () -> Unit,
    onEditNote: () -> Unit
) {
    val tx = anomaly.transaction
    val badgeColor = if (anomaly.severity == "HIGH") CrimsonError else AmberBright
    val badgeLabel = when (anomaly.detectionType) {
        "DUPLICATE_CHARGE" -> "DUPLICATE CHARGE"
        "UNUSUAL_LARGE" -> "UNUSUAL AMOUNT"
        "RAPID_FREQUENCY" -> "RAPID FREQUENCY"
        else -> "USER FLAGGED"
    }

    Card(
        modifier = Modifier.fillMaxWidth().testTag("anomaly_card_${tx.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, badgeColor.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(label = badgeLabel, color = badgeColor)
                Text(
                    text = CardWiseEngine.formatMoney(tx.amount, tx.currency),
                    style = MaterialTheme.typography.titleMedium.asFinancialAmount(fontSize = 17.sp),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = tx.merchant,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${tx.cardName} • ${tx.transactionDate} • ${CardCategories.displayLabel(tx.category)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = anomaly.reason,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Suggested: ${anomaly.recommendedAction}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
            if (tx.notes.isNotBlank()) {
                Text(
                    text = "Note: ${tx.notes}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            HorizontalDivider()
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onMarkLegitimate,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Legitimate")
                }
                OutlinedButton(
                    onClick = onFlagSuspicious,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Default.Flag, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Flag")
                }
                TextButton(
                    onClick = onEditNote,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("Add Note")
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(2.dp))
                    Text("Dismiss")
                }
            }
        }
    }
}

@Composable
private fun TransactionRowCard(
    tx: CardTransaction,
    onFlag: () -> Unit,
    onMarkLegitimate: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = tx.merchant,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${tx.cardName} • ${tx.transactionDate} • ${CardCategories.displayLabel(tx.category)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (tx.alertStatus != "NONE") {
                    val color = when (tx.alertStatus) {
                        "FLAGGED" -> CrimsonError
                        "LEGITIMATE" -> EmeraldPrimary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    StatusPill(label = tx.alertStatus, color = color)
                }
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = CardWiseEngine.formatMoney(tx.amount, tx.currency),
                    style = MaterialTheme.typography.titleSmall.asFinancialAmount(fontSize = 15.sp)
                )
                TextButton(
                    onClick = if (tx.alertStatus == "FLAGGED") onMarkLegitimate else onFlag,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                ) {
                    Text(
                        text = if (tx.alertStatus == "FLAGGED") "Mark OK" else "Flag",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }
}

@Composable
private fun AddTransactionDialog(
    cards: List<CreditCard>,
    onDismiss: () -> Unit,
    onSave: (CardTransaction) -> Unit
) {
    var selectedCard by remember { mutableStateOf(cards.firstOrNull()) }
    var merchant by remember { mutableStateOf("") }
    var amountStr by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("DINING") }
    var dateStr by remember { mutableStateOf(CardWiseEngine.todayIso()) }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        title = { Text("Log Transaction") },
        text = {
            AnimatedModalBody {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (cards.isNotEmpty()) {
                        Text("Card", style = MaterialTheme.typography.labelMedium)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            cards.forEach { card ->
                                FilterChip(
                                    selected = selectedCard?.id == card.id,
                                    onClick = { selectedCard = card },
                                    label = { Text(card.cardName) }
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
                    OutlinedTextField(
                        value = amountStr,
                        onValueChange = { amountStr = it },
                        label = { Text("Amount (${selectedCard?.currency ?: "USD"})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Category", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CardCategories.ALL.forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(CardCategories.displayLabel(cat)) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = dateStr,
                        onValueChange = { dateStr = it },
                        label = { Text("Date (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Notes (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountStr.toDoubleOrNull() ?: return@Button
                    if (merchant.isBlank() || amt <= 0.0) return@Button
                    val card = selectedCard
                    onSave(
                        CardTransaction(
                            cardId = card?.id ?: "",
                            cardName = card?.cardName ?: "Unassigned Card",
                            merchant = merchant.trim(),
                            amount = amt,
                            currency = card?.currency ?: "USD",
                            category = category,
                            transactionDate = dateStr.ifBlank { CardWiseEngine.todayIso() },
                            transactionType = "PURCHASE",
                            rewardPointsEarned = (amt * (card?.baseRewardRate ?: 1.0)).toLong(),
                            notes = notes.trim(),
                            dataSource = "MANUAL"
                        )
                    )
                }
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

// ============================================================================
// 2. SPENDING ANALYTICS & CSV EXPORT SCREEN
// ============================================================================

@Composable
fun SpendingAnalyticsScreen(
    uiState: CardWiseUiState,
    onExportCsv: () -> String,
    onExportFeedback: (String) -> Unit,
    onSwitchMode: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val portfolio = uiState.portfolio
    val prefCurrency = portfolio.profile.preferredCurrency
    val fxRate = portfolio.profile.usdToInrRate
    var selectedCardId by remember { mutableStateOf("ALL") }

    // Zero-permission Storage Access Framework CSV Export
    val csvExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val csv = onExportCsv()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(csv.toByteArray(Charsets.UTF_8))
                }
                onExportFeedback("Exported CardWise CSV report successfully")
            } catch (e: Exception) {
                onExportFeedback("Export failed: ${e.localizedMessage ?: "Unable to write file"}")
            }
        }
    }

    val filteredTx = remember(portfolio.transactions, selectedCardId) {
        portfolio.transactions.filter { tx ->
            tx.transactionType == "PURCHASE" &&
                (selectedCardId == "ALL" || tx.cardId == selectedCardId)
        }
    }

    val totalSpend = remember(filteredTx, prefCurrency, fxRate) {
        filteredTx.sumOf { CardWiseEngine.convertAmount(it.amount, it.currency, prefCurrency, fxRate) }
    }
    val totalPointsEarned = remember(filteredTx) {
        filteredTx.sumOf { it.rewardPointsEarned }
    }

    val categoryBreakdown = remember(filteredTx, prefCurrency, fxRate) {
        filteredTx.groupBy { it.category }
            .map { (cat, list) ->
                cat to list.sumOf { CardWiseEngine.convertAmount(it.amount, it.currency, prefCurrency, fxRate) }
            }
            .sortedByDescending { it.second }
    }

    val cardBreakdown = remember(portfolio.transactions, prefCurrency, fxRate) {
        portfolio.transactions
            .filter { it.transactionType == "PURCHASE" }
            .groupBy { it.cardName.ifBlank { "Card" } }
            .map { (name, list) ->
                name to list.sumOf { CardWiseEngine.convertAmount(it.amount, it.currency, prefCurrency, fxRate) }
            }
            .sortedByDescending { it.second }
    }

    val chartColors = listOf(
        EmeraldPrimary,
        CobaltSecondary,
        AmberBright,
        Color(0xFF8B5CF6),
        Color(0xFFEC4899),
        Color(0xFF06B6D4)
    )

    val style = LocalCardWiseVisualStyle.current
    val reducedMotion = rememberPrefersReducedMotion()
    var weekOffset by remember { mutableStateOf(0) }
    var selectedDayIndex by remember { mutableStateOf(6) }

    val chartSweep = remember(reducedMotion) { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(selectedCardId, filteredTx.size, reducedMotion) {
        if (reducedMotion) {
            chartSweep.snapTo(1f)
        } else {
            chartSweep.snapTo(0f)
            chartSweep.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = CardWiseMotion.ChartMs,
                    easing = CardWiseMotion.GentleDecelEasing
                )
            )
        }
    }

    val dailyBars = remember(filteredTx, weekOffset) {
        val isoFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val weekdayFmt = SimpleDateFormat("EEEEE", Locale.US)
        val dayNumFmt = SimpleDateFormat("d", Locale.US)
        val shortDateFmt = SimpleDateFormat("MMM d", Locale.US)

        // Anchor around the latest transaction date when available so historical statements chart immediately
        val anchorDate = filteredTx.mapNotNull {
            try { isoFmt.parse(it.transactionDate) } catch (_: Exception) { null }
        }.maxOrNull() ?: isoFmt.parse(CardWiseEngine.todayIso())!!

        val spendByIso = filteredTx.groupBy { it.transactionDate }
            .mapValues { (_, txs) -> txs.sumOf { it.amount } to txs.size }

        (6 downTo 0).map { back ->
            val cal = Calendar.getInstance().apply {
                time = anchorDate
                add(Calendar.DAY_OF_YEAR, -(weekOffset * 7 + back))
            }
            val iso = isoFmt.format(cal.time)
            val pair = spendByIso[iso] ?: (0.0 to 0)
            DailySpendSlot(
                isoDate = iso,
                weekdayInitial = weekdayFmt.format(cal.time).uppercase(),
                dayNumber = dayNumFmt.format(cal.time),
                shortLabel = shortDateFmt.format(cal.time),
                amount = pair.first,
                txCount = pair.second
            )
        }
    }

    val activeSlot = dailyBars.getOrElse(selectedDayIndex) { dailyBars.last() }
    val selectedShare = if (totalSpend > 0.0) (activeSlot.amount / totalSpend) * 100.0 else 0.0
    val maxDaySpend = (dailyBars.maxOfOrNull { it.amount } ?: 1.0).coerceAtLeast(1.0)

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("spending_analytics_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            DemoModeBanner(
                isDemoMode = uiState.isDemoMode,
                onSwitchMode = { onSwitchMode(!uiState.isDemoMode) }
            )
        }

        // Export & Title Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Spending",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Daily rhythm & category breakdown (USD $)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = { csvExportLauncher.launch("cardwise_report_${CardWiseEngine.todayIso()}.csv") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("export_analytics_csv_button")
                ) {
                    Icon(Icons.Default.Download, contentDescription = "Export CSV", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("CSV")
                }
            }
        }

        // Card filter chips
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedCardId == "ALL",
                    onClick = { selectedCardId = "ALL" },
                    label = { Text("All Cards") }
                )
                portfolio.cards.forEach { card ->
                    FilterChip(
                        selected = selectedCardId == card.id,
                        onClick = { selectedCardId = card.id },
                        label = { Text(card.cardName) }
                    )
                }
            }
        }

        // Featured Sky-Blue "Your Daily Rhythm" Card (Inspired by screenshot!)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(style.spendingBentoBg)
                    .border(
                        width = if (style.isLiquidGlass) 1.3.dp else 1.dp,
                        color = if (style.isLiquidGlass) Color.White.copy(alpha = if (style.isDark) 0.22f else 0.82f) else style.spendingBentoAccent.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(28.dp)
                    )
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "YOUR DAILY RHYTHM",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = style.spendingBentoAccent
                        )
                        Text(
                            text = activeSlot.shortLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Medium,
                            color = style.spendingBentoInk.copy(alpha = 0.82f)
                        )
                        FinancialAnimatedText(
                            text = CardWiseEngine.formatMoney(activeSlot.amount, prefCurrency),
                            style = MaterialTheme.typography.headlineMedium.asFinancialAmount(fontSize = 28.sp),
                            color = style.spendingBentoInk
                        )
                        Text(
                            text = "${activeSlot.txCount} purchase(s) • ${"%.0f".format(selectedShare)}% of logged spend",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.spendingBentoInk.copy(alpha = 0.72f)
                        )
                    }
                    Image(
                        painter = painterResource(id = R.drawable.img_daily_coffee_1797569329786),
                        contentDescription = "Daily spending coffee illustration",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(84.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .border(1.dp, Color.White.copy(alpha = 0.5f), RoundedCornerShape(22.dp))
                    )
                }

                // 7-day pill bar chart
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    dailyBars.forEachIndexed { idx, slot ->
                        val isSelected = idx == selectedDayIndex
                        val fillRatio = (slot.amount / maxDaySpend).toFloat().coerceIn(0f, 1f)
                        val barColor = if (isSelected) style.spendingBentoInk else style.spendingBentoAccent
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (isSelected) Color.White.copy(alpha = if (style.isDark) 0.16f else 0.78f)
                                    else Color.Transparent
                                )
                                .clickable { selectedDayIndex = idx }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(24.dp)
                                    .height(78.dp),
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                val hDp = (10f + fillRatio * 66f).dp
                                val animatedBarHeight by animateDpAsState(
                                    targetValue = if (slot.amount > 0) hDp * chartSweep.value else 6.dp,
                                    animationSpec = tween(
                                        durationMillis = CardWiseMotion.duration(CardWiseMotion.StandardMs, reducedMotion),
                                        easing = CardWiseMotion.GentleDecelEasing
                                    ),
                                    label = "daily_rhythm_bar_$idx"
                                )
                                Box(
                                    modifier = Modifier
                                        .width(22.dp)
                                        .height(animatedBarHeight.coerceAtLeast(6.dp))
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            if (slot.amount > 0) barColor
                                            else style.spendingBentoAccent.copy(alpha = 0.25f)
                                        )
                                )
                            }
                            Text(
                                text = slot.weekdayInitial,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = style.spendingBentoInk.copy(alpha = 0.70f)
                            )
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(if (isSelected) style.spendingBentoInk else Color.Transparent),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = slot.dayNumber,
                                    fontFamily = MonoFontFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) Color.White else style.spendingBentoInk
                                )
                            }
                        }
                    }
                }

                // Week range switcher
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = { weekOffset += 1 },
                        shape = CircleShape,
                        color = Color.White.copy(alpha = if (style.isDark) 0.14f else 0.70f),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Box(modifier = Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Previous 7 days",
                                tint = style.spendingBentoInk
                            )
                        }
                    }
                    Text(
                        text = "${dailyBars.first().shortLabel} — ${dailyBars.last().shortLabel}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = style.spendingBentoInk
                    )
                    Surface(
                        onClick = { if (weekOffset > 0) weekOffset -= 1 },
                        shape = CircleShape,
                        color = Color.White.copy(alpha = if (style.isDark) 0.14f else 0.70f),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Box(modifier = Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Next 7 days",
                                tint = style.spendingBentoInk.copy(alpha = if (weekOffset > 0) 1f else 0.35f)
                            )
                        }
                    }
                }
            }
        }

        // Summary KPIs
        item {
            Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                KpiMetricTile(
                    title = "Total Spend",
                    value = CardWiseEngine.formatMoney(totalSpend, prefCurrency),
                    subtitle = "${filteredTx.size} purchases",
                    icon = Icons.AutoMirrored.Filled.TrendingUp,
                    accentColor = CobaltSecondary,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
                KpiMetricTile(
                    title = "Points Earned",
                    value = CardWiseEngine.formatCompactNumber(totalPointsEarned),
                    subtitle = "From logged spend",
                    icon = Icons.AutoMirrored.Filled.ReceiptLong,
                    accentColor = EmeraldPrimary,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }
        }

        // Category Bar Chart
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .livelyCardSurface(shape = RoundedCornerShape(22.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Spending by Category",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (categoryBreakdown.isEmpty()) {
                    Text(
                        text = "No purchase transactions match this filter yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    val maxVal = categoryBreakdown.maxOf { it.second }.coerceAtLeast(1.0)
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height((categoryBreakdown.take(6).size * 26).dp)
                    ) {
                        val barHeight = 14.dp.toPx()
                        val gap = 12.dp.toPx()
                        categoryBreakdown.take(6).forEachIndexed { idx, (_, amount) ->
                            val y = idx * (barHeight + gap)
                            drawRoundRect(
                                color = Color.Gray.copy(alpha = 0.14f),
                                topLeft = Offset(0f, y),
                                size = Size(size.width, barHeight),
                                cornerRadius = CornerRadius(barHeight / 2f, barHeight / 2f)
                            )
                            val barW = ((amount / maxVal).toFloat() * size.width * chartSweep.value).coerceAtLeast(barHeight * chartSweep.value)
                            drawRoundRect(
                                color = chartColors[idx % chartColors.size],
                                topLeft = Offset(0f, y),
                                size = Size(barW, barHeight),
                                cornerRadius = CornerRadius(barHeight / 2f, barHeight / 2f)
                            )
                        }
                    }

                    categoryBreakdown.take(6).forEachIndexed { idx, (cat, amt) ->
                        val share = if (totalSpend > 0.0) (amt / totalSpend) * 100.0 else 0.0
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(chartColors[idx % chartColors.size])
                                )
                                Text(
                                    text = CardCategories.displayLabel(cat),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Text(
                                text = "${CardWiseEngine.formatMoney(amt, prefCurrency)} (${"%.0f".format(share)}%)",
                                style = MaterialTheme.typography.bodySmall.asFinancialAmount(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }
                }
            }
        }

        // Card-by-Card Spend Breakdown
        if (cardBreakdown.isNotEmpty()) {
            item { SectionHeader(title = "Spending by Card") }
            items(cardBreakdown) { (cardName, amt) ->
                val share = if (totalSpend > 0.0) (amt / totalSpend).toFloat().coerceIn(0f, 1f) else 0f
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .livelyCardSurface(shape = RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(cardName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            CardWiseEngine.formatMoney(amt, prefCurrency),
                            style = MaterialTheme.typography.titleSmall.asFinancialAmount()
                        )
                    }
                    LinearProgressIndicator(
                        progress = { share * chartSweep.value },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp))
                    )
                }
            }
        }

        // Recent / Largest Purchases with Colorful Badges
        val recentOrLargest = filteredTx.sortedByDescending { it.transactionDate }.take(6)
        if (recentOrLargest.isNotEmpty()) {
            item { SectionHeader(title = "Recent Purchases") }
            items(recentOrLargest, key = { "top_${it.id}" }) { tx ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .livelyCardSurface(shape = RoundedCornerShape(18.dp))
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CategoryIconBadge(category = tx.category, merchant = tx.merchant)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tx.merchant, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "${CardCategories.displayLabel(tx.category)} • ${tx.transactionDate} • ${tx.cardName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "-" + CardWiseEngine.formatMoney(tx.amount, tx.currency),
                        style = MaterialTheme.typography.titleSmall.asFinancialAmount()
                    )
                }
            }
        }
    }
}

private data class DailySpendSlot(
    val isoDate: String,
    val weekdayInitial: String,
    val dayNumber: String,
    val shortLabel: String,
    val amount: Double,
    val txCount: Int
)

// ============================================================================
// 3. CREDIT HEALTH & UTILIZATION SCREEN
// ============================================================================

@Composable
fun CreditHealthScreen(
    uiState: CardWiseUiState,
    onSwitchMode: (Boolean) -> Unit
) {
    val portfolio = uiState.portfolio
    val prefCurrency = portfolio.profile.preferredCurrency
    val fxRate = portfolio.profile.usdToInrRate
    val threshold = portfolio.profile.utilizationAlertThreshold

    val totalLimit = portfolio.cards.sumOf { CardWiseEngine.convertAmount(it.creditLimit, it.currency, prefCurrency, fxRate) }
    val totalBalance = portfolio.cards.sumOf { CardWiseEngine.convertAmount(it.currentBalance, it.currency, prefCurrency, fxRate) }
    val totalAvail = (totalLimit - totalBalance).coerceAtLeast(0.0)
    val overallUtil = if (totalLimit > 0.0) (totalBalance / totalLimit) * 100.0 else 0.0

    val healthLabel = when {
        overallUtil <= 10.0 -> "Excellent"
        overallUtil <= 30.0 -> "Good"
        overallUtil <= 50.0 -> "Elevated"
        else -> "High Risk"
    }
    val healthColor = when {
        overallUtil <= 10.0 -> EmeraldPrimary
        overallUtil <= 30.0 -> CobaltSecondary
        overallUtil <= 50.0 -> AmberBright
        else -> CrimsonError
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("credit_health_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            DemoModeBanner(
                isDemoMode = uiState.isDemoMode,
                onSwitchMode = { onSwitchMode(!uiState.isDemoMode) }
            )
        }

        // Explicit Bureau Disclaimer
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.HealthAndSafety,
                        contentDescription = "Credit utilization estimate",
                        tint = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                    Text(
                        text = "Estimated utilization indicator based only on US cards tracked in CardWise. This is NOT an official credit bureau score (FICO or VantageScore).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }
        }

        // Radial Gauge Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Overall Credit Utilization",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    val reducedMotion = rememberPrefersReducedMotion()
                    val animatedGaugeSweep by animateFloatAsState(
                        targetValue = ((overallUtil / 100.0).coerceIn(0.0, 1.0) * 240.0).toFloat(),
                        animationSpec = tween(
                            durationMillis = CardWiseMotion.duration(CardWiseMotion.ChartMs, reducedMotion),
                            easing = CardWiseMotion.GentleDecelEasing
                        ),
                        label = "credit_health_gauge_sweep"
                    )
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(180.dp)) {
                        val sweep = animatedGaugeSweep
                        val trackColor = MaterialTheme.colorScheme.outlineVariant
                        Canvas(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                            val strokeW = 16.dp.toPx()
                            drawArc(
                                color = trackColor,
                                startAngle = 150f,
                                sweepAngle = 240f,
                                useCenter = false,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = healthColor,
                                startAngle = 150f,
                                sweepAngle = sweep,
                                useCenter = false,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${"%.1f".format(overallUtil)}%",
                                style = MaterialTheme.typography.displaySmall.asFinancialAmount(fontSize = 30.sp),
                                color = healthColor
                            )
                            StatusPill(label = healthLabel, color = healthColor)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Balances", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(CardWiseEngine.formatMoney(totalBalance, prefCurrency), style = MaterialTheme.typography.titleSmall.asFinancialAmount())
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Total Limit", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(CardWiseEngine.formatMoney(totalLimit, prefCurrency), style = MaterialTheme.typography.titleSmall.asFinancialAmount())
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Available", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(CardWiseEngine.formatMoney(totalAvail, prefCurrency), style = MaterialTheme.typography.titleSmall.asFinancialAmount(), color = EmeraldPrimary)
                        }
                    }

                    Text(
                        text = "Your alert threshold is set to $threshold%. Paying balances down before statement closing dates keeps reported utilization lower.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Per-card utilization breakdown
        item { SectionHeader(title = "Per-Card Utilization") }
        items(portfolio.cards.sortedByDescending { it.utilizationPercent }, key = { it.id }) { card ->
            val util = card.utilizationPercent
            val isOverThreshold = util > threshold
            val barColor = when {
                util > 50.0 -> CrimsonError
                isOverThreshold -> AmberBright
                else -> EmeraldPrimary
            }
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                card.cardName,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "${card.bankName} •••• ${card.lastFourDigits}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        StatusPill(label = "${"%.1f".format(util)}%", color = barColor)
                    }
                    val cardReducedMotion = rememberPrefersReducedMotion()
                    val animCardUtil by animateFloatAsState(
                        targetValue = (util / 100.0).toFloat().coerceIn(0f, 1f),
                        animationSpec = tween(
                            durationMillis = CardWiseMotion.duration(CardWiseMotion.ChartMs, cardReducedMotion),
                            easing = CardWiseMotion.GentleDecelEasing
                        ),
                        label = "credit_health_card_${card.id}"
                    )
                    LinearProgressIndicator(
                        progress = { animCardUtil },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                        color = barColor
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Balance ${CardWiseEngine.formatMoney(card.currentBalance, card.currency)}",
                            style = MaterialTheme.typography.bodySmall.asFinancialAmount(fontWeight = FontWeight.SemiBold)
                        )
                        Text(
                            "Limit ${CardWiseEngine.formatMoney(card.creditLimit, card.currency)}",
                            style = MaterialTheme.typography.bodySmall.asFinancialAmount(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (isOverThreshold) {
                        val targetPaydown = (card.currentBalance - (card.creditLimit * (threshold / 100.0))).coerceAtLeast(0.0)
                        Text(
                            text = "Above $threshold% target — paying ${CardWiseEngine.formatMoney(targetPaydown, card.currency)} brings this card under threshold.",
                            style = MaterialTheme.typography.bodySmall,
                            color = AmberBright,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

// ============================================================================
// 4. SUBSCRIPTIONS & RECURRING PAYMENTS SCREEN
// ============================================================================

@Composable
fun SubscriptionsScreen(
    uiState: CardWiseUiState,
    onAddSubscription: (SubscriptionItem) -> Unit,
    onToggleSubscription: (String, Boolean) -> Unit,
    onSwitchMode: (Boolean) -> Unit
) {
    val portfolio = uiState.portfolio
    val prefCurrency = portfolio.profile.preferredCurrency
    val fxRate = portfolio.profile.usdToInrRate
    var showAddDialog by remember { mutableStateOf(false) }

    val activeSubs = portfolio.subscriptions.filter { it.active }
    val monthlyTotal = activeSubs.sumOf {
        CardWiseEngine.convertAmount(it.monthlyEquivalent, it.currency, prefCurrency, fxRate)
    }
    val yearlyTotal = monthlyTotal * 12.0
    val priceHikes = activeSubs.filter { it.priceIncreased }

    Box(modifier = Modifier.fillMaxSize().testTag("subscriptions_screen")) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                DemoModeBanner(
                    isDemoMode = uiState.isDemoMode,
                    onSwitchMode = { onSwitchMode(!uiState.isDemoMode) }
                )
            }

            item {
                Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiMetricTile(
                        title = "Monthly Recurring",
                        value = CardWiseEngine.formatMoney(monthlyTotal, prefCurrency),
                        subtitle = "${activeSubs.size} active plans",
                        icon = Icons.Default.Autorenew,
                        accentColor = CobaltSecondary,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    KpiMetricTile(
                        title = "Annual Projection",
                        value = CardWiseEngine.formatMoney(yearlyTotal, prefCurrency),
                        subtitle = "${priceHikes.size} price hike(s)",
                        icon = Icons.AutoMirrored.Filled.TrendingUp,
                        accentColor = if (priceHikes.isNotEmpty()) AmberBright else EmeraldPrimary,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
            }

            if (priceHikes.isNotEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = AmberBright.copy(alpha = 0.16f)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = "Price increase", tint = AmberBright)
                            Text(
                                text = "Price increase detected on ${priceHikes.joinToString(", ") { it.merchant }}. Review whether you still need these plans.",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            if (portfolio.subscriptions.isEmpty()) {
                item {
                    EmptyPortfolioCard(
                        title = "No Subscriptions Tracked",
                        message = "Track streaming, software, cloud storage, and gym memberships across your credit cards.",
                        actionText = "Add Subscription",
                        onAction = { showAddDialog = true }
                    )
                }
            } else {
                items(portfolio.subscriptions, key = { it.id }) { sub ->
                    Card(
                        modifier = Modifier.fillMaxWidth().testTag("subscription_card_${sub.id}"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        sub.merchant,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (sub.priceIncreased) {
                                        StatusPill(label = "PRICE HIKE", color = AmberBright)
                                    }
                                }
                                Text(
                                    text = "${sub.cardName} • ${sub.frequency} • Next ${sub.nextBillingDate.ifBlank { "—" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (sub.priceIncreased) {
                                    Text(
                                        text = "Increased from ${CardWiseEngine.formatMoney(sub.previousAmount, sub.currency)} to ${CardWiseEngine.formatMoney(sub.amount, sub.currency)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = AmberBright,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = CardWiseEngine.formatMoney(sub.amount, sub.currency),
                                    style = MaterialTheme.typography.titleMedium.asFinancialAmount(fontSize = 16.sp)
                                )
                                Switch(
                                    checked = sub.active,
                                    onCheckedChange = { onToggleSubscription(sub.id, it) }
                                )
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showAddDialog = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_subscription_fab")
        ) {
            Icon(Icons.Default.Add, contentDescription = "Add subscription")
        }
    }

    if (showAddDialog) {
        AddSubscriptionDialog(
            cards = portfolio.cards,
            onDismiss = { showAddDialog = false },
            onSave = {
                onAddSubscription(it)
                showAddDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddSubscriptionDialog(
    cards: List<CreditCard>,
    onDismiss: () -> Unit,
    onSave: (SubscriptionItem) -> Unit
) {
    var selectedCard by remember { mutableStateOf(cards.firstOrNull()) }
    var merchant by remember { mutableStateOf("") }
    var amountStr by remember { mutableStateOf("") }
    var prevAmountStr by remember { mutableStateOf("") }
    var frequency by remember { mutableStateOf("MONTHLY") }
    var nextDate by remember { mutableStateOf(CardWiseEngine.todayIso()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        title = { Text("Add Subscription") },
        text = {
            AnimatedModalBody {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (cards.isNotEmpty()) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            cards.forEach { card ->
                                FilterChip(
                                    selected = selectedCard?.id == card.id,
                                    onClick = { selectedCard = card },
                                    label = { Text(card.cardName) }
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = merchant,
                        onValueChange = { merchant = it },
                        label = { Text("Service Name (e.g. Spotify)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = amountStr,
                        onValueChange = { amountStr = it },
                        label = { Text("Amount (${selectedCard?.currency ?: "USD"})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = prevAmountStr,
                        onValueChange = { prevAmountStr = it },
                        label = { Text("Previous Amount (optional, tracks price hike)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("MONTHLY", "QUARTERLY", "YEARLY").forEach { freq ->
                            FilterChip(
                                selected = frequency == freq,
                                onClick = { frequency = freq },
                                label = { Text(freq.lowercase().replaceFirstChar { it.uppercase() }) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = nextDate,
                        onValueChange = { nextDate = it },
                        label = { Text("Next Billing Date (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val amt = amountStr.toDoubleOrNull() ?: return@Button
                if (merchant.isBlank() || amt <= 0.0) return@Button
                onSave(
                    SubscriptionItem(
                        cardId = selectedCard?.id ?: "",
                        cardName = selectedCard?.cardName ?: "Card",
                        merchant = merchant.trim(),
                        amount = amt,
                        previousAmount = prevAmountStr.toDoubleOrNull() ?: 0.0,
                        currency = selectedCard?.currency ?: "USD",
                        frequency = frequency,
                        nextBillingDate = nextDate.ifBlank { CardWiseEngine.todayIso() },
                        active = true
                    )
                )
            }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
