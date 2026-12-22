package com.example.ui.screens

import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.PriceCheck
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.domain.CardWiseEngine
import com.example.model.CreditCard
import com.example.model.WelcomeBonus
import com.example.ui.components.CardWiseFilterPill
import com.example.ui.components.DemoModeBanner
import com.example.ui.components.KpiMetricTile
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberBright
import com.example.ui.theme.AnimatedModalBody
import com.example.ui.theme.CobaltSecondary
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.asFinancialAmount
import com.example.viewmodel.CardWiseUiState

@Composable
fun ExpirationRadarScreen(
    uiState: CardWiseUiState,
    onSwitchMode: (Boolean) -> Unit
) {
    val portfolio = uiState.portfolio
    val prefCurrency = portfolio.profile.preferredCurrency
    val fxRate = portfolio.profile.usdToInrRate
    var windowDays by remember { mutableStateOf(180L) }

    val expiringCards = remember(portfolio.cards, windowDays) {
        portfolio.cards
            .filter { it.pointsExpiringSoon > 0 && it.pointsExpirationDate.isNotBlank() }
            .map { card -> card to (CardWiseEngine.daysUntil(card.pointsExpirationDate) ?: 999L) }
            .filter { (_, days) -> days <= windowDays }
            .sortedBy { it.second }
    }

    val totalPtsAtRisk = expiringCards.sumOf { it.first.pointsExpiringSoon }
    val totalValAtRisk = expiringCards.sumOf { (card, _) ->
        val effCents = com.example.domain.RewardCalculationEngine.effectiveValuationCents(card)
        val cardVal = (card.pointsExpiringSoon * effCents) / 100.0
        CardWiseEngine.convertAmount(cardVal, card.currency, prefCurrency, fxRate)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("expiration_radar_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (uiState.isDemoMode) {
            item { DemoModeBanner(isDemoMode = true, onSwitchMode = { onSwitchMode(false) }) }
        }

        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max)
            ) {
                KpiMetricTile(
                    title = "Points at Risk",
                    value = CardWiseEngine.formatCompactNumber(totalPtsAtRisk),
                    subtitle = "Within ${windowDays}d window",
                    icon = Icons.Default.Schedule,
                    accentColor = if (totalPtsAtRisk > 0) AmberBright else EmeraldPrimary,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
                KpiMetricTile(
                    title = "Est. Value at Risk",
                    value = CardWiseEngine.formatMoney(totalValAtRisk, prefCurrency),
                    subtitle = "Redeem before expiry",
                    icon = Icons.Default.PriceCheck,
                    accentColor = if (totalValAtRisk > 0) CrimsonError else EmeraldPrimary,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf(30L to "30 Days", 60L to "60 Days", 90L to "90 Days", 180L to "6 Months")) { (d, label) ->
                    CardWiseFilterPill(
                        label = label,
                        selected = windowDays == d,
                        onClick = { windowDays = d }
                    )
                }
            }
        }

        if (expiringCards.isEmpty()) {
            item {
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Text(
                        "No reward points or miles are scheduled to expire within the next $windowDays days.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            items(expiringCards, key = { it.first.id }) { (card, daysLeft) ->
                val effCents = com.example.domain.RewardCalculationEngine.effectiveValuationCents(card)
                val valueAtRisk = (card.pointsExpiringSoon * effCents) / 100.0
                val urgencyColor = when {
                    daysLeft <= 30 -> CrimsonError
                    daysLeft <= 60 -> AmberBright
                    else -> CobaltSecondary
                }
                Card(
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
                                    card.rewardProgram.ifBlank { card.cardName },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${card.bankName} ${card.cardName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            StatusPill(
                                label = if (daysLeft < 0) "EXPIRED" else "${daysLeft}d LEFT",
                                color = urgencyColor
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                "${CardWiseEngine.formatCompactNumber(card.pointsExpiringSoon)} pts expiring",
                                style = MaterialTheme.typography.titleSmall.asFinancialAmount(),
                                color = urgencyColor
                            )
                            Text(
                                "~${CardWiseEngine.formatMoney(valueAtRisk, card.currency)} est.",
                                style = MaterialTheme.typography.titleSmall.asFinancialAmount(fontWeight = FontWeight.SemiBold)
                            )
                        }
                        Text(
                            text = "Expiration Date: ${card.pointsExpirationDate} • Suggested Action: Transfer to an airline/hotel partner, book travel, or redeem for statement credit to prevent forfeiture.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
fun AnnualFeeOptimizerScreen(
    uiState: CardWiseUiState,
    onSwitchMode: (Boolean) -> Unit
) {
    val portfolio = uiState.portfolio
    val analyses = remember(portfolio.cards, portfolio.benefits) {
        CardWiseEngine.analyzeAnnualFees(portfolio.cards, portfolio.benefits)
    }
    var showOnlyFeeCards by remember { mutableStateOf(true) }
    val displayed = remember(analyses, showOnlyFeeCards) {
        if (showOnlyFeeCards) analyses.filter { it.card.annualFee > 0 } else analyses
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("fee_optimizer_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (uiState.isDemoMode) {
            item { DemoModeBanner(isDemoMode = true, onSwitchMode = { onSwitchMode(false) }) }
        }

        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val stackHeader = maxWidth < 360.dp
                if (stackHeader) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Annual Fee ROI Analysis", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        CardWiseFilterPill(
                            label = if (showOnlyFeeCards) "Fee Cards Only" else "All Cards",
                            selected = showOnlyFeeCards,
                            onClick = { showOnlyFeeCards = !showOnlyFeeCards }
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Annual Fee ROI Analysis",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        CardWiseFilterPill(
                            label = if (showOnlyFeeCards) "Fee Cards Only" else "All Cards",
                            selected = showOnlyFeeCards,
                            onClick = { showOnlyFeeCards = !showOnlyFeeCards }
                        )
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            ) {
                Text(
                    "Methodology: Net Value = (Cash Credits Used × 100%) + (Non-Cash Perks Used × 50%) + Est. Annual Rewards − Annual Fee. We never assume unused perks equal cash.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        items(displayed, key = { it.card.id }) { item ->
            val verdictColor = when (item.verdict) {
                "KEEP" -> EmeraldPrimary
                "USE_BENEFITS" -> AmberBright
                "CONSIDER_DOWNGRADE" -> CobaltSecondary
                else -> CrimsonError
            }
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val useTwoByTwo = maxWidth < 420.dp
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${item.card.bankName} ${item.card.cardName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "Renewal: ${item.card.renewalDate.ifBlank { "Not set" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            StatusPill(label = item.verdict.replace("_", " "), color = verdictColor)
                        }

                        if (useTwoByTwo) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    FeeMetricCol("Annual Fee", CardWiseEngine.formatMoney(item.card.annualFee, item.card.currency), CrimsonError, Modifier.weight(1f))
                                    FeeMetricCol("Credits Used", CardWiseEngine.formatMoney(item.cashCreditsUsed + item.nonCashPerksUsed, item.card.currency), CobaltSecondary, Modifier.weight(1f))
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    FeeMetricCol("Est. Rewards", CardWiseEngine.formatMoney(item.estimatedAnnualRewardsValue, item.card.currency), EmeraldPrimary, Modifier.weight(1f))
                                    FeeMetricCol(
                                        "Net Value",
                                        CardWiseEngine.formatMoney(item.netAnnualValue, item.card.currency),
                                        if (item.netAnnualValue >= 0) EmeraldPrimary else CrimsonError,
                                        Modifier.weight(1f)
                                    )
                                }
                            }
                        } else {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                FeeMetricCol("Annual Fee", CardWiseEngine.formatMoney(item.card.annualFee, item.card.currency), CrimsonError, Modifier.weight(1f))
                                FeeMetricCol("Credits Used", CardWiseEngine.formatMoney(item.cashCreditsUsed + item.nonCashPerksUsed, item.card.currency), CobaltSecondary, Modifier.weight(1f))
                                FeeMetricCol("Est. Rewards", CardWiseEngine.formatMoney(item.estimatedAnnualRewardsValue, item.card.currency), EmeraldPrimary, Modifier.weight(1f))
                                FeeMetricCol(
                                    "Net Value",
                                    CardWiseEngine.formatMoney(item.netAnnualValue, item.card.currency),
                                    if (item.netAnnualValue >= 0) EmeraldPrimary else CrimsonError,
                                    Modifier.weight(1f)
                                )
                            }
                        }

                        if (item.remainingCredits > 0) {
                            Text(
                                "Unused benefits remaining: ${CardWiseEngine.formatMoney(item.remainingCredits, item.card.currency)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = AmberBright
                            )
                        }

                        Text(
                            text = item.explanation,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun FeeMetricCol(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            value,
            style = MaterialTheme.typography.labelLarge.asFinancialAmount(fontSize = 13.sp),
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun WelcomeBonusTrackerScreen(
    uiState: CardWiseUiState,
    onAddBonus: (WelcomeBonus) -> Unit,
    onUpdateBonus: (String, Double, Boolean) -> Unit,
    onSwitchMode: (Boolean) -> Unit
) {
    val portfolio = uiState.portfolio
    var showAddDialog by remember { mutableStateOf(false) }
    var editingBonus by remember { mutableStateOf<WelcomeBonus?>(null) }

    Box(modifier = Modifier.fillMaxSize().testTag("welcome_bonus_screen")) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (uiState.isDemoMode) {
                item { DemoModeBanner(isDemoMode = true, onSwitchMode = { onSwitchMode(false) }) }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                ) {
                    Text(
                        "Track minimum spending deadlines for signup offers. Stick to planned expenses — never make unnecessary purchases just to earn a bonus.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            items(portfolio.welcomeBonuses, key = { it.id }) { wb ->
                val daysLeft = CardWiseEngine.daysUntil(wb.deadlineDate) ?: 0L
                val dailyNeeded = if (!wb.bonusReceived && wb.remainingSpend > 0 && daysLeft > 0) wb.remainingSpend / daysLeft else 0.0
                val milestoneLabel = when {
                    wb.bonusReceived -> "RECEIVED"
                    wb.progressPercent >= 100.0 -> "COMPLETED"
                    wb.progressPercent >= 90.0 -> "90%+ MILESTONE"
                    wb.progressPercent >= 75.0 -> "75%+ MILESTONE"
                    wb.progressPercent >= 50.0 -> "50%+ MILESTONE"
                    else -> "IN PROGRESS"
                }

                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${wb.bankName} ${wb.cardName}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${CardWiseEngine.formatCompactNumber(wb.bonusAmount)} ${wb.rewardType} (~${CardWiseEngine.formatMoney(wb.estimatedValue, wb.currency)} est.)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = EmeraldPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            StatusPill(
                                label = milestoneLabel,
                                color = if (wb.bonusReceived || wb.progressPercent >= 100.0) EmeraldPrimary else AmberBright
                            )
                        }

                        LinearProgressIndicator(
                            progress = { (wb.progressPercent / 100.0).toFloat() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(6.dp)),
                            color = if (wb.progressPercent >= 100.0) EmeraldPrimary else CobaltSecondary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${CardWiseEngine.formatMoney(wb.qualifyingSpend, wb.currency)} / ${CardWiseEngine.formatMoney(wb.minimumSpend, wb.currency)}",
                                style = MaterialTheme.typography.bodySmall.asFinancialAmount(),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                "${"%.0f".format(wb.progressPercent)}%",
                                style = MaterialTheme.typography.labelLarge.asFinancialAmount(),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Remaining: ${CardWiseEngine.formatMoney(wb.remainingSpend, wb.currency)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                if (daysLeft > 0) "$daysLeft days left (${wb.deadlineDate})" else "Deadline: ${wb.deadlineDate}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (daysLeft in 1..21 && !wb.bonusReceived) CrimsonError else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (dailyNeeded > 0.0) {
                            Text(
                                "Average daily spend pace needed: ${CardWiseEngine.formatMoney(dailyNeeded, wb.currency)}/day",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            OutlinedButton(
                                onClick = { editingBonus = wb },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text("Update Progress", maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }

        FloatingActionButton(
            onClick = { showAddDialog = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(18.dp).testTag("add_bonus_fab"),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ) {
            Icon(Icons.Default.Add, contentDescription = "Add Welcome Bonus Tracker")
        }
    }

    if (showAddDialog) {
        AddWelcomeBonusDialog(
            cards = portfolio.cards,
            defaultCurrency = portfolio.profile.preferredCurrency,
            onDismiss = { showAddDialog = false },
            onSave = { wb ->
                onAddBonus(wb)
                showAddDialog = false
            }
        )
    }

    editingBonus?.let { wb ->
        var spendStr by remember { mutableStateOf(wb.qualifyingSpend.toString()) }
        var received by remember { mutableStateOf(wb.bonusReceived) }
        AlertDialog(
            onDismissRequest = { editingBonus = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            title = { Text("Update Bonus: ${wb.cardName}") },
            text = {
                AnimatedModalBody {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = spendStr,
                        onValueChange = { spendStr = it },
                        label = { Text("Qualifying Spend Completed (${wb.currency})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Welcome Bonus Received?")
                        Switch(checked = received, onCheckedChange = { received = it })
                    }
                }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateBonus(wb.id, spendStr.toDoubleOrNull() ?: wb.qualifyingSpend, received)
                    editingBonus = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingBonus = null }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddWelcomeBonusDialog(
    cards: List<CreditCard>,
    defaultCurrency: String,
    onDismiss: () -> Unit,
    onSave: (WelcomeBonus) -> Unit
) {
    var selectedCard by remember { mutableStateOf(cards.firstOrNull()) }
    var bonusAmt by remember { mutableStateOf("60000") }
    var rewardType by remember { mutableStateOf("POINTS") }
    var estVal by remember { mutableStateOf("900") }
    var minSpend by remember { mutableStateOf("4000") }
    var currentSpend by remember { mutableStateOf("0") }
    var deadline by remember { mutableStateOf("2027-04-30") }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        title = { Text("Track Welcome Bonus") },
        text = {
            AnimatedModalBody {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (cards.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(cards) { c ->
                            FilterChip(selected = selectedCard?.id == c.id, onClick = { selectedCard = c }, label = { Text(c.cardName) })
                        }
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("POINTS", "MILES", "CASHBACK").forEach { rt ->
                        FilterChip(selected = rewardType == rt, onClick = { rewardType = rt }, label = { Text(rt) })
                    }
                }
                OutlinedTextField(
                    value = bonusAmt,
                    onValueChange = { bonusAmt = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Bonus Amount") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = minSpend,
                        onValueChange = { minSpend = it },
                        label = { Text("Min Spend") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = currentSpend,
                        onValueChange = { currentSpend = it },
                        label = { Text("Spent So Far") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = estVal,
                        onValueChange = { estVal = it },
                        label = { Text("Est. Value") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = deadline,
                        onValueChange = { deadline = it },
                        label = { Text("Deadline") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            }
        },
        confirmButton = {
            Button(onClick = {
                val card = selectedCard
                onSave(
                    WelcomeBonus(
                        cardId = card?.id.orEmpty(),
                        cardName = card?.cardName ?: "New Card",
                        bankName = card?.bankName ?: "Issuer",
                        bonusAmount = bonusAmt.toLongOrNull()?.coerceAtLeast(1L) ?: 50000L,
                        rewardType = rewardType,
                        estimatedValue = estVal.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 500.0,
                        currency = card?.currency ?: defaultCurrency,
                        minimumSpend = minSpend.toDoubleOrNull()?.coerceAtLeast(1.0) ?: 4000.0,
                        qualifyingSpend = currentSpend.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                        openingDate = CardWiseEngine.todayIso(),
                        deadlineDate = deadline.trim().ifBlank { "2027-04-30" }
                    )
                )
            }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
