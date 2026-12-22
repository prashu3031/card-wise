package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.CardProductSpec
import com.example.domain.CardWiseEngine
import com.example.domain.ExpenseIntelligenceEngine
import com.example.model.CardCategories
import com.example.model.CardTransaction
import com.example.model.CardTransactionTypes
import com.example.model.CreditCard
import com.example.ui.theme.AmberBright
import com.example.ui.theme.CardWiseMotion
import com.example.ui.theme.CobaltSecondary
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.asFinancialAmount
import com.example.ui.theme.livelyCardSurface
import com.example.ui.theme.rememberPrefersReducedMotion

@Composable
internal fun CardTransactionsScreen(
    card: CreditCard,
    spec: CardProductSpec?,
    cardTransactions: List<CardTransaction>,
    onUploadStatement: () -> Unit,
    onBack: () -> Unit
) {
    val reducedMotion = rememberPrefersReducedMotion()
    var searchQuery by remember(card.id) { mutableStateOf("") }
    var dateFilter by remember(card.id) { mutableStateOf("ALL") } // ALL, 7D, 30D, 90D
    var categoryFilter by remember(card.id) { mutableStateOf("ALL") }
    var amountFilter by remember(card.id) { mutableStateOf("ALL") } // ALL, SMALL, MID, LARGE
    var statusFilter by remember(card.id) { mutableStateOf("ALL") } // ALL, POSTED, PENDING, REFUNDS, FLAGGED
    var expandedTxId by remember(card.id) { mutableStateOf<String?>(null) }

    val anomaliesById = remember(cardTransactions) {
        ExpenseIntelligenceEngine.detectExpandedAnomalies(cardTransactions)
            .associateBy { it.transaction.id }
    }

    val availableCategories = remember(cardTransactions) {
        listOf("ALL") + cardTransactions
            .map { CardCategories.normalize(it.category) }
            .distinct()
            .sorted()
    }

    val filtered = remember(cardTransactions, searchQuery, dateFilter, categoryFilter, amountFilter, statusFilter, anomaliesById) {
        val q = searchQuery.trim().lowercase()
        val maxDays = when (dateFilter) {
            "7D" -> 7L
            "30D" -> 30L
            "90D" -> 90L
            else -> null
        }
        cardTransactions.filter { tx ->
            val matchQuery = q.isBlank() ||
                tx.merchant.lowercase().contains(q) ||
                tx.originalDescription.lowercase().contains(q) ||
                CardCategories.displayLabel(tx.category).lowercase().contains(q) ||
                tx.notes.lowercase().contains(q)

            val matchDate = if (maxDays == null) {
                true
            } else {
                val days = CardWiseEngine.daysUntil(tx.transactionDate)
                days == null || days >= -maxDays
            }

            val matchCat = categoryFilter == "ALL" || CardCategories.normalize(tx.category) == categoryFilter

            val matchAmt = when (amountFilter) {
                "SMALL" -> tx.amount < 50.0
                "MID" -> tx.amount in 50.0..250.0
                "LARGE" -> tx.amount > 250.0
                else -> true
            }

            val isRefund = CardTransactionTypes.isSpendReduction(tx.transactionType)
            val isPending = tx.pendingStatus.equals("PENDING", ignoreCase = true)
            val isFlagged = anomaliesById.containsKey(tx.id) || tx.alertStatus.equals("FLAGGED", ignoreCase = true)
            val matchStatus = when (statusFilter) {
                "POSTED" -> !isPending
                "PENDING" -> isPending
                "REFUNDS" -> isRefund
                "FLAGGED" -> isFlagged
                else -> true
            }
            matchQuery && matchDate && matchCat && matchAmt && matchStatus
        }.sortedByDescending { it.transactionDate }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("card_module_transactions_screen")
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp)) {
            CardModuleTopBar(
                card = card,
                spec = spec,
                section = CardModuleSection.TRANSACTIONS,
                onBack = onBack,
                trailingAction = {
                    FilledTonalButton(
                        onClick = onUploadStatement,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Import", style = MaterialTheme.typography.labelMedium)
                    }
                }
            )
        }
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {

        // Search & Filter Card
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .livelyCardSurface(shape = RoundedCornerShape(18.dp), borderWidth = 1.dp)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search merchant, note, or category") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("card_tx_search_input")
                )

                // Date + Status Filters
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("ALL" to "All Dates", "7D" to "7d", "30D" to "30d", "90D" to "90d")) { (key, label) ->
                        FilterChip(
                            selected = dateFilter == key,
                            onClick = { dateFilter = key },
                            label = { Text(label) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                    items(listOf("POSTED" to "Posted", "PENDING" to "Pending", "REFUNDS" to "Refunds", "FLAGGED" to "Flagged")) { (key, label) ->
                        FilterChip(
                            selected = statusFilter == key,
                            onClick = { statusFilter = if (statusFilter == key) "ALL" else key },
                            label = { Text(label) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }

                // Amount + Category Filters
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("ALL" to "Any Amount", "SMALL" to "<50", "MID" to "50–250", "LARGE" to "250+")) { (key, label) ->
                        FilterChip(
                            selected = amountFilter == key,
                            onClick = { amountFilter = key },
                            label = { Text(label) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }

                if (availableCategories.size > 2) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(availableCategories) { cat ->
                            FilterChip(
                                selected = categoryFilter == cat,
                                onClick = { categoryFilter = cat },
                                label = { Text(if (cat == "ALL") "All Categories" else CardCategories.displayLabel(cat)) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }
                }

                Text(
                    text = "${filtered.size} transaction${if (filtered.size == 1) "" else "s"} shown" +
                        if (anomaliesById.isNotEmpty()) " • ${anomaliesById.size} flagged/duplicate check" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (filtered.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .livelyCardSurface(shape = RoundedCornerShape(18.dp), borderWidth = 1.dp)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("No Matching Transactions", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        text = if (cardTransactions.isEmpty()) {
                            "Import a PDF or CSV statement to view activity for this card."
                        } else {
                            "Adjust your search or filters to see more transactions."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(filtered, key = { it.id }) { tx ->
                val isCredit = CardTransactionTypes.isPayment(tx.transactionType) ||
                    CardTransactionTypes.isSpendReduction(tx.transactionType) ||
                    CardTransactionTypes.normalize(tx.transactionType) == "CASHBACK_REWARD_CREDIT"
                val isRefund = CardTransactionTypes.isSpendReduction(tx.transactionType)
                val statusLabel = tx.pendingStatus.ifBlank { "POSTED" }.uppercase()
                val anomaly = anomaliesById[tx.id]
                val isExpanded = expandedTxId == tx.id
                val txCurrency = tx.currency.ifBlank { card.currency }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .livelyCardSurface(shape = RoundedCornerShape(16.dp), borderWidth = 1.dp)
                        .clickable { expandedTxId = if (isExpanded) null else tx.id }
                        .padding(13.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = tx.merchant.ifBlank { tx.originalDescription.ifBlank { "Transaction" } },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${tx.transactionDate} • ${CardCategories.displayLabel(tx.category)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = (if (isCredit) "-" else "") + CardWiseEngine.formatMoney(tx.amount, txCurrency),
                                style = MaterialTheme.typography.labelLarge.asFinancialAmount(),
                                color = if (isCredit) EmeraldPrimary else MaterialTheme.colorScheme.onSurface
                            )
                            if (tx.originalCurrency.isNotBlank() &&
                                tx.originalAmount > 0.0 &&
                                !tx.originalCurrency.equals(txCurrency, ignoreCase = true)
                            ) {
                                Text(
                                    text = "Orig: ${CardWiseEngine.formatMoney(tx.originalAmount, tx.originalCurrency)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CobaltSecondary
                                )
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CardModuleBadgePill(
                            label = statusLabel,
                            tint = if (statusLabel == "PENDING") AmberBright else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (isRefund) {
                            CardModuleBadgePill(label = "REFUND", tint = EmeraldPrimary)
                        }
                        if (anomaly != null) {
                            CardModuleBadgePill(
                                label = if (anomaly.detectionType == "DUPLICATE_CHARGE") "DUPLICATE?" else "REVIEW",
                                tint = CrimsonError,
                                icon = Icons.Default.WarningAmber
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = isExpanded,
                        enter = CardWiseMotion.accordionEnter(reducedMotion),
                        exit = CardWiseMotion.accordionExit(reducedMotion)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            if (tx.originalDescription.isNotBlank() && tx.originalDescription != tx.merchant) {
                                Text(
                                    text = "Statement Text: ${tx.originalDescription}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (anomaly != null) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = CrimsonError.copy(alpha = 0.10f)
                                ) {
                                    Text(
                                        text = "${anomaly.reason} ${anomaly.recommendedAction}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CrimsonError,
                                        modifier = Modifier.padding(8.dp)
                                    )
                                }
                            }
                            if (tx.foreignTransactionFeeAmount > 0.0) {
                                Text(
                                    text = "FX Fee: ${CardWiseEngine.formatMoney(tx.foreignTransactionFeeAmount, txCurrency)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AmberBright
                                )
                            }
                            if (tx.rewardPointsEarned > 0L || tx.cashbackEarned > 0.0) {
                                Text(
                                    text = buildString {
                                        append("Rewards earned: ")
                                        if (tx.rewardPointsEarned > 0L) append("${tx.rewardPointsEarned} pts")
                                        if (tx.cashbackEarned > 0.0) {
                                            if (tx.rewardPointsEarned > 0L) append(" • ")
                                            append(CardWiseEngine.formatMoney(tx.cashbackEarned, txCurrency))
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (tx.notes.isNotBlank()) {
                                Text(
                                    text = "Note: ${tx.notes}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (tx.postingDate.isNotBlank()) {
                                Text(
                                    text = "Posting Date: ${tx.postingDate}",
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
    }
}
