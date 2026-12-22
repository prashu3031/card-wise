package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import com.example.ui.components.AnimatedCountingAmount
import com.example.ui.components.AnimatedStatusIndicatorBadge
import com.example.ui.components.CategoryIconBadge
import com.example.ui.components.SlidingFilterChipStrip
import com.example.ui.components.StaggeredTransactionRowItem
import com.example.ui.components.TransactionsAnimatedSummaryCard
import com.example.ui.components.TransactionsEmptyStateCard
import com.example.ui.components.buildCategoryAllocationSlices
import com.example.ui.components.resolveCategoryAccentColor
import com.example.ui.theme.AmberBright
import com.example.ui.theme.CardWiseMotion
import com.example.ui.theme.CobaltSecondary
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.LocalCardWiseVisualStyle
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.livelyCardSurface
import com.example.ui.theme.pressableControlScale
import com.example.ui.theme.rememberPrefersReducedMotion

@Composable
internal fun CardTransactionsScreen(
    card: CreditCard,
    spec: CardProductSpec?,
    cardTransactions: List<CardTransaction>,
    onUploadStatement: () -> Unit,
    onBack: () -> Unit
) {
    val style = LocalCardWiseVisualStyle.current
    val reducedMotion = rememberPrefersReducedMotion()
    var searchQuery by remember(card.id) { mutableStateOf("") }
    var dateFilter by remember(card.id) { mutableStateOf("ALL") } // ALL, 7D, 30D, 90D
    var categoryFilter by remember(card.id) { mutableStateOf("ALL") }
    var amountFilter by remember(card.id) { mutableStateOf("ALL") } // ALL, SMALL, MID, LARGE
    var statusFilter by remember(card.id) { mutableStateOf("ALL") } // ALL, POSTED, PENDING, REFUNDS, FLAGGED
    var expandedTxId by remember(card.id) { mutableStateOf<String?>(null) }

    val seenTxIds = remember(card.id) { mutableSetOf<String>() }
    val animatedAmountKeys = remember(card.id) { mutableSetOf<String>() }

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

    val summary = remember(filtered, style.isDark) {
        var spend = 0.0
        var credits = 0.0
        var payments = 0.0
        val catTotals = mutableMapOf<String, Double>()
        filtered.forEach { tx ->
            val n = CardTransactionTypes.normalize(tx.transactionType)
            when {
                CardTransactionTypes.isPayment(n) -> payments += tx.amount
                CardTransactionTypes.isSpendReduction(n) || n == "CASHBACK_REWARD_CREDIT" -> credits += tx.amount
                else -> {
                    spend += tx.amount
                    val c = CardCategories.normalize(tx.category)
                    catTotals[c] = (catTotals[c] ?: 0.0) + tx.amount
                }
            }
        }
        val slices = buildCategoryAllocationSlices(catTotals, spend, isDark = style.isDark, maxNamedSlices = 4)
        Triple(Triple(spend, credits, payments), slices, catTotals)
    }

    val hasActiveFilters = searchQuery.isNotBlank() ||
        dateFilter != "ALL" ||
        categoryFilter != "ALL" ||
        amountFilter != "ALL" ||
        statusFilter != "ALL"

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
            if (filtered.isNotEmpty()) {
                item(key = "card_tx_animated_summary") {
                    val (totals, slices, _) = summary
                    TransactionsAnimatedSummaryCard(
                        totalSpend = totals.first,
                        totalCredits = totals.second,
                        totalPayments = totals.third,
                        transactionCount = filtered.size,
                        slices = slices,
                        displayCurrency = card.currency,
                        numberLocaleTag = "",
                        countryCode = card.countryCode,
                        activeCategoryFilter = categoryFilter,
                        onCategorySliceClick = { cat ->
                            categoryFilter = if (categoryFilter == cat) "ALL" else cat
                        }
                    )
                }
            }

            // Search & Sliding Filter Card
            item(key = "card_tx_filter_card") {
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
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("card_tx_search_input")
                    )

                    SlidingFilterChipStrip(
                        options = listOf("ALL" to "All Dates", "7D" to "7d", "30D" to "30d", "90D" to "90d"),
                        selectedKey = dateFilter,
                        onSelect = { dateFilter = it },
                        testTagPrefix = "card_tx_date"
                    )

                    SlidingFilterChipStrip(
                        options = listOf("ALL" to "All", "POSTED" to "Posted", "PENDING" to "Pending", "REFUNDS" to "Refunds", "FLAGGED" to "Flagged"),
                        selectedKey = statusFilter,
                        onSelect = { statusFilter = it },
                        testTagPrefix = "card_tx_status"
                    )

                    SlidingFilterChipStrip(
                        options = listOf("ALL" to "Any Amount", "SMALL" to "<50", "MID" to "50–250", "LARGE" to "250+"),
                        selectedKey = amountFilter,
                        onSelect = { amountFilter = it },
                        testTagPrefix = "card_tx_amount"
                    )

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

                    AnimatedContent(
                        targetState = filtered.size,
                        transitionSpec = {
                            if (reducedMotion) fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                            else fadeIn(tween(CardWiseMotion.FastMs)) togetherWith fadeOut(tween(CardWiseMotion.FastMs))
                        },
                        label = "card_tx_count"
                    ) { count ->
                        Text(
                            text = "$count transaction${if (count == 1) "" else "s"} shown" +
                                if (anomaliesById.isNotEmpty()) " • ${anomaliesById.size} flagged/duplicate check" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item(key = "card_tx_empty_state") {
                    TransactionsEmptyStateCard(
                        title = "No Matching Transactions",
                        subtitle = if (cardTransactions.isEmpty()) {
                            "Import a PDF or CSV statement to view activity for this card."
                        } else {
                            "Adjust your search or filters to see more transactions."
                        },
                        hasActiveFilters = hasActiveFilters,
                        onClearFilters = {
                            searchQuery = ""
                            dateFilter = "ALL"
                            categoryFilter = "ALL"
                            amountFilter = "ALL"
                            statusFilter = "ALL"
                        }
                    )
                }
            } else {
                itemsIndexed(filtered, key = { _, tx -> tx.id }) { index, tx ->
                    StaggeredTransactionRowItem(
                        txId = tx.id,
                        index = index,
                        seenTxIds = seenTxIds
                    ) {
                        val isCredit = CardTransactionTypes.isPayment(tx.transactionType) ||
                            CardTransactionTypes.isSpendReduction(tx.transactionType) ||
                            CardTransactionTypes.normalize(tx.transactionType) == "CASHBACK_REWARD_CREDIT"
                        val isRefund = CardTransactionTypes.isSpendReduction(tx.transactionType)
                        val isPending = tx.pendingStatus.equals("PENDING", ignoreCase = true)
                        val anomaly = anomaliesById[tx.id]
                        val isExpanded = expandedTxId == tx.id
                        val txCurrency = tx.currency.ifBlank { card.currency }
                        val statusKey = when {
                            anomaly != null || tx.alertStatus.equals("FLAGGED", ignoreCase = true) -> "FLAGGED"
                            isPending -> "PENDING"
                            isRefund -> "REFUNDED"
                            else -> "COMPLETED"
                        }
                        val statusLabel = when (statusKey) {
                            "FLAGGED" -> if (anomaly?.detectionType == "DUPLICATE_CHARGE") "Duplicate?" else "Review"
                            "PENDING" -> "Pending"
                            "REFUNDED" -> "Refunded"
                            else -> "Posted"
                        }

                        val interactionSource = remember { MutableInteractionSource() }
                        val categoryColor = resolveCategoryAccentColor(tx.category, isDark = style.isDark, merchant = tx.merchant)
                        val iconScale by animateFloatAsState(
                            targetValue = if (isExpanded && !reducedMotion) 1.07f else 1f,
                            animationSpec = if (reducedMotion) snap() else CardWiseMotion.CardSpring,
                            label = "card_tx_icon_scale"
                        )
                        val borderColor by animateColorAsState(
                            targetValue = if (isExpanded) categoryColor.copy(alpha = 0.55f) else Color.Transparent,
                            animationSpec = if (reducedMotion) snap() else tween(CardWiseMotion.StandardMs),
                            label = "card_tx_border"
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .pressableControlScale(interactionSource = interactionSource, pressedScale = 0.985f)
                                .livelyCardSurface(shape = RoundedCornerShape(16.dp), borderWidth = 1.dp)
                                .then(
                                    if (isExpanded) Modifier.border(1.2.dp, borderColor, RoundedCornerShape(16.dp))
                                    else Modifier
                                )
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(interactionSource = interactionSource, indication = null) {
                                    expandedTxId = if (isExpanded) null else tx.id
                                }
                                .padding(13.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CategoryIconBadge(
                                    category = tx.category,
                                    merchant = tx.merchant,
                                    size = 38.dp,
                                    modifier = Modifier.graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    }
                                )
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
                                Column(horizontalAlignment = Alignment.End) {
                                    AnimatedCountingAmount(
                                        targetAmount = tx.amount,
                                        currencyCode = txCurrency,
                                        numberLocaleTag = "",
                                        countryCode = card.countryCode,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isCredit) EmeraldPrimary else MaterialTheme.colorScheme.onSurface,
                                        prefix = if (isCredit) "+" else "-",
                                        animationKey = "card_row_${tx.id}",
                                        animatedKeys = animatedAmountKeys,
                                        durationMs = 360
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
                                AnimatedStatusIndicatorBadge(
                                    statusKey = statusKey,
                                    label = statusLabel
                                )
                                if (isRefund && statusKey != "REFUNDED") {
                                    AnimatedStatusIndicatorBadge(statusKey = "REFUNDED", label = "Refund")
                                }
                                if (anomaly != null && statusKey != "FLAGGED") {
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
}
