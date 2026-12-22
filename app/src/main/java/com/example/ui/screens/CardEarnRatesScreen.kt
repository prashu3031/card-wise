package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.BookingChannel
import com.example.domain.CardProductSpec
import com.example.domain.CardVerificationStatus
import com.example.domain.CardWiseEngine
import com.example.domain.RewardCalculationEngine
import com.example.domain.RewardCategoryBucket
import com.example.domain.RewardCurrency
import com.example.model.CardCategories
import com.example.model.CardTransaction
import com.example.model.CardTransactionTypes
import com.example.model.CreditCard
import com.example.ui.theme.AmberBright
import com.example.ui.theme.CardWiseMotion
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.asFinancialAmount
import com.example.ui.theme.livelyCardSurface
import com.example.ui.theme.rememberPrefersReducedMotion

@Composable
internal fun CardEarnRatesScreen(
    card: CreditCard,
    spec: CardProductSpec?,
    verificationStatus: CardVerificationStatus,
    rewardCurrency: RewardCurrency,
    customRulesSummary: String?,
    cardTransactions: List<CardTransaction>,
    onOpenConfig: () -> Unit,
    onBack: () -> Unit
) {
    val reducedMotion = rememberPrefersReducedMotion()
    val grouped = remember(card, spec) { RewardCalculationEngine.groupEarnRulesForDisplay(card, spec) }
    var showBaseCategories by remember(card.id) { mutableStateOf(false) }

    // Track real category spend for rules with spending caps
    val trackedSpendByBucket = remember(cardTransactions) {
        val currentYear = CardWiseEngine.todayIso().take(4)
        val purchases = cardTransactions.filter {
            !it.deletedAudit && CardTransactionTypes.isPurchaseSpending(it.transactionType) &&
                it.transactionDate.startsWith(currentYear)
        }
        val map = mutableMapOf<RewardCategoryBucket, Double>()
        purchases.forEach { tx ->
            val bucket = mapTxCategoryToBucket(tx.category)
            map[bucket] = (map[bucket] ?: 0.0) + tx.amount
        }
        map
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("card_module_earn_rates_screen")
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp)) {
            CardModuleTopBar(
                card = card,
                spec = spec,
                section = CardModuleSection.EARN_RATES,
                onBack = onBack,
                trailingAction = {
                    FilledTonalButton(
                        onClick = onOpenConfig,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("earn_rates_config_button")
                    ) {
                        Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Rules", style = MaterialTheme.typography.labelMedium)
                    }
                }
            )
        }
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

        // Program & Verification Banner
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .livelyCardSurface(shape = RoundedCornerShape(18.dp), borderWidth = 1.dp)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Percent, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                        Text(
                            text = card.rewardProgram.ifBlank { spec?.rewardProgram ?: "Rewards" },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    CardModuleBadgePill(
                        label = rewardCurrency.name.lowercase().replaceFirstChar { it.uppercase() },
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                if (verificationStatus == CardVerificationStatus.NOT_VERIFIED) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = AmberBright.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenConfig)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(Icons.Default.WarningAmber, contentDescription = null, tint = AmberBright, modifier = Modifier.size(16.dp))
                            Text(
                                text = "Rates for this card are not verified in the catalog. Tap Rules to configure exact issuer multipliers manually.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Bonus / Elevated Earn Rules
        if (grouped.bonusRules.isNotEmpty()) {
            item {
                Text(
                    text = "Bonus Categories & Multipliers",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 2.dp)
                )
            }
            items(grouped.bonusRules, key = { it.id }) { rule ->
                val trackedSpend = trackedSpendByBucket[rule.categoryBucket]
                EarnRateModuleRuleCard(
                    rule = rule,
                    currencyCode = card.currency,
                    trackedSpend = trackedSpend
                )
            }
        }

        // Base Rate Summary Card
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .livelyCardSurface(shape = RoundedCornerShape(18.dp), borderWidth = 1.dp)
                    .clickable { showBaseCategories = !showBaseCategories }
                    .padding(14.dp)
                    .testTag("base_rate_summary_card"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = grouped.baseRateDisplay,
                            style = MaterialTheme.typography.labelLarge.asFinancialAmount(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Base Rate • ${grouped.baseRuleTitle}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${grouped.baseCategoriesIncluded.size} categories & all other purchases",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = if (showBaseCategories) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (showBaseCategories) "Hide base rate categories" else "Show base rate categories",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                AnimatedVisibility(
                    visible = showBaseCategories,
                    enter = CardWiseMotion.accordionEnter(reducedMotion),
                    exit = CardWiseMotion.accordionExit(reducedMotion)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Text(
                            text = "Includes: ${grouped.baseCategoriesIncluded.joinToString(" • ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!grouped.baseEligibilityNote.isNullOrBlank()) {
                            Text(
                                text = grouped.baseEligibilityNote,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        if (!customRulesSummary.isNullOrBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.48f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Custom Rule Notes: $customRulesSummary",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        // Interactive Reward Earnings Calculator
        item {
            RewardEarningsCalculatorCard(card = card)
        }
        }
    }
}

@Composable
private fun EarnRateModuleRuleCard(
    rule: RewardCalculationEngine.EarnRuleDisplayItem,
    currencyCode: String,
    trackedSpend: Double?
) {
    val rateBg = when {
        rule.rate >= 5.0 -> MaterialTheme.colorScheme.primaryContainer
        rule.rate >= 3.0 -> EmeraldPrimary.copy(alpha = 0.14f)
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val rateInk = when {
        rule.rate >= 5.0 -> MaterialTheme.colorScheme.onPrimaryContainer
        rule.rate >= 3.0 -> EmeraldPrimary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .livelyCardSurface(shape = RoundedCornerShape(16.dp), borderWidth = 1.dp)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = cardModuleCategoryIcon(rule.categoryBucket),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(rateBg)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = rule.rateDisplay,
                    style = MaterialTheme.typography.labelLarge.asFinancialAmount(fontWeight = FontWeight.ExtraBold),
                    color = rateInk
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = rule.title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (rule.channel != BookingChannel.ANY) {
                    Text(
                        text = if (rule.channel == BookingChannel.ISSUER_PORTAL) "Bank Travel Portal Required" else "Direct Merchant Purchase",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        if (rule.spendCapAmount != null && rule.spendCapAmount > 0.0) {
            val spent = (trackedSpend ?: 0.0).coerceAtLeast(0.0)
            val remaining = (rule.spendCapAmount - spent).coerceAtLeast(0.0)
            val progress = (spent / rule.spendCapAmount).toFloat().coerceIn(0f, 1f)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Cap: ${CardWiseEngine.formatMoney(rule.spendCapAmount, currencyCode)} ${rule.capPeriodLabel.orEmpty()}".trim(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (spent > 0.0) "${CardWiseEngine.formatMoney(remaining, currencyCode)} left (YTD)" else "No spend tracked yet",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (remaining <= 0.0) AmberBright else EmeraldPrimary
                    )
                }
                if (spent > 0.0) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(4.dp)),
                        color = if (progress >= 1f) AmberBright else EmeraldPrimary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        strokeCap = StrokeCap.Round
                    )
                }
            }
        }

        if (rule.eligibilityNote.isNotBlank()) {
            Text(
                text = rule.eligibilityNote,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun RewardEarningsCalculatorCard(card: CreditCard) {
    var amountStr by remember(card.id) { mutableStateOf("250") }
    var selectedCat by remember(card.id) { mutableStateOf("RESTAURANTS_DINING") }
    var usePortal by remember(card.id) { mutableStateOf(false) }

    val quickCats = remember {
        listOf(
            "RESTAURANTS_DINING" to "Dining",
            "GROCERIES" to "Groceries",
            "HOTELS_ACCOMMODATION" to "Hotels",
            "AIRLINES" to "Flights",
            "TRAVEL" to "Travel",
            "FUEL_GAS" to "Gas",
            "SHOPPING" to "Shopping",
            "PHARMACY" to "Drugstores"
        )
    }

    val amount = amountStr.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val calc = remember(card, amount, selectedCat, usePortal) {
        RewardCalculationEngine.calculateExpectedRewards(
            card = card,
            amount = amount,
            category = selectedCat,
            channel = if (usePortal) BookingChannel.ISSUER_PORTAL else BookingChannel.DIRECT
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .livelyCardSurface(shape = RoundedCornerShape(20.dp), borderWidth = 1.dp)
            .padding(16.dp)
            .testTag("quick_reward_estimator"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Default.Calculate, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Text(
                text = "Reward Earnings Calculator",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }
        OutlinedTextField(
            value = amountStr,
            onValueChange = { amountStr = it },
            label = { Text("Purchase Amount (${card.currency})") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("estimator_amount_input")
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(quickCats) { (code, label) ->
                FilterChip(
                    selected = selectedCat == code,
                    onClick = { selectedCat = code },
                    label = { Text(label) },
                    modifier = Modifier.minimumInteractiveComponentSize()
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Booked via Bank Travel Portal",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium
            )
            Switch(
                checked = usePortal,
                onCheckedChange = { usePortal = it },
                modifier = Modifier.testTag("estimator_portal_switch")
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.56f))
                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${calc.rateDisplay} • ${calc.matchedRuleTitle}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "~${CardWiseEngine.formatMoney(calc.estimatedValueUsd, card.currency)}",
                    style = MaterialTheme.typography.titleMedium.asFinancialAmount(),
                    color = EmeraldPrimary,
                    modifier = Modifier.testTag("estimator_result_value")
                )
            }
            val earnedLabel = if (calc.isCashbackPercent) {
                "Estimated Cashback: ${CardWiseEngine.formatMoney(calc.expectedUnitsEarned, card.currency)}"
            } else {
                "Estimated Rewards: +${CardWiseEngine.formatCompactNumber(calc.expectedUnitsEarned.toLong())} ${calc.rewardCurrency.unitPlural}"
            }
            Text(text = earnedLabel, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
            Text(
                text = calc.valuationBasisNote,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun mapTxCategoryToBucket(category: String): RewardCategoryBucket {
    val norm = CardCategories.normalize(category)
    return when (norm) {
        "RESTAURANTS_DINING" -> RewardCategoryBucket.DINING
        "GROCERIES" -> RewardCategoryBucket.GROCERIES
        "HOTELS_ACCOMMODATION" -> RewardCategoryBucket.HOTELS_BRAND
        "AIRLINES", "TRAVEL" -> RewardCategoryBucket.TRAVEL_GENERAL
        "FUEL_GAS" -> RewardCategoryBucket.GAS
        "PHARMACY" -> RewardCategoryBucket.DRUGSTORES
        "SHOPPING" -> RewardCategoryBucket.SHOPPING
        "ENTERTAINMENT" -> RewardCategoryBucket.ENTERTAINMENT
        "TRANSIT" -> RewardCategoryBucket.TRANSIT
        else -> RewardCategoryBucket.BASE
    }
}
