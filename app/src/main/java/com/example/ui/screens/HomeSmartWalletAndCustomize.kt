package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.CardWiseEngine
import com.example.domain.ExpiringRewardItem
import com.example.domain.HomeMonthlyBudgetSummary
import com.example.domain.RewardCalculationEngine
import com.example.domain.RewardCurrency
import com.example.model.CardOffer
import com.example.model.SmartWalletRecommendation
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberBright
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.asFinancialAmount
import com.example.ui.theme.livelyCardSurface
import com.example.ui.theme.livelyInnerGlassSurface

@Composable
internal fun HomeSmartWalletCompact(
    categories: List<Pair<String, String>>,
    selectedCategoryKey: String,
    offers: List<CardOffer>,
    onSelectCategory: (String) -> Unit,
    topRecommendation: SmartWalletRecommendation?,
    onOpenSmartWallet: () -> Unit
) {
    val calcResult = remember(topRecommendation, selectedCategoryKey) {
        topRecommendation?.let { rec ->
            RewardCalculationEngine.calculateExpectedRewards(
                card = rec.card,
                amount = 100.0,
                category = selectedCategoryKey,
                merchant = categories.firstOrNull { it.first == selectedCategoryKey }?.second ?: ""
            )
        }
    }
    val matchingOffer = remember(topRecommendation, offers, selectedCategoryKey) {
        val cardId = topRecommendation?.card?.id ?: return@remember null
        offers.firstOrNull {
            it.cardId == cardId &&
                !it.used &&
                (it.category.equals(selectedCategoryKey, ignoreCase = true) || it.category.equals("ALL", ignoreCase = true))
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(
            title = "Best Card to Use",
            actionLabel = "Smart Wallet",
            onActionClick = onOpenSmartWallet
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .livelyCardSurface(shape = RoundedCornerShape(22.dp))
                .padding(14.dp)
                .testTag("best_card_quick_picker"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { (key, label) ->
                    FilterChip(
                        selected = key == selectedCategoryKey,
                        onClick = { onSelectCategory(key) },
                        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("best_card_category_${key.lowercase()}")
                    )
                }
            }

            if (topRecommendation == null) {
                Text(
                    text = "Add a card with verified earn rules to see instant category recommendations.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val isCb = RewardCalculationEngine.resolveRewardCurrency(topRecommendation.card).isCashback
                val rateLabel = RewardCalculationEngine.formatRate(topRecommendation.appliedMultiplier, isCb)
                val eligibilityNote = calcResult?.eligibilityNote?.takeIf { it.isNotBlank() }
                val needsActivation = matchingOffer != null && !matchingOffer.activated
                val isVerified = topRecommendation.card.verificationStatus.equals("VERIFIED", ignoreCase = true) ||
                    RewardCalculationEngine.resolveProductSpec(topRecommendation.card) != null

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .livelyInnerGlassSurface(
                            shape = RoundedCornerShape(16.dp),
                            tintColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.48f),
                            accentColor = MaterialTheme.colorScheme.primary
                        )
                        .clickable(onClick = onOpenSmartWallet)
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Text(
                            text = rateLabel,
                            style = MaterialTheme.typography.titleSmall.asFinancialAmount(),
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "${topRecommendation.card.bankName} ${topRecommendation.card.cardName}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (isVerified) {
                                Icon(
                                    imageVector = Icons.Default.Verified,
                                    contentDescription = "Verified earning rules",
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                        Text(
                            text = eligibilityNote ?: topRecommendation.reason,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (topRecommendation.contributesToWelcomeBonus && topRecommendation.welcomeBonusRemaining > 0.0) {
                            Text(
                                text = "Bonus spend remaining: ${CardWiseEngine.formatMoney(topRecommendation.welcomeBonusRemaining, topRecommendation.card.currency)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = EmeraldPrimary
                            )
                        }
                        if (needsActivation) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.WarningAmber, contentDescription = null, tint = AmberBright, modifier = Modifier.size(13.dp))
                                Text(
                                    text = "Activation required in issuer app",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AmberBright
                                )
                            }
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Open Smart Wallet",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
internal fun HomeExpiringRewardsAlertCompact(
    expiringItems: List<ExpiringRewardItem>,
    onOpenRadar: () -> Unit,
    maskableMoney: (Double) -> String
) {
    if (expiringItems.isEmpty()) return
    val top = expiringItems.first()
    val unit = if (top.rewardCurrency == RewardCurrency.MILES) "miles" else "pts"
    val urgency = if ((top.daysRemaining ?: 999L) <= 30L) CrimsonError else AmberBright

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .livelyCardSurface(shape = RoundedCornerShape(18.dp), borderWidth = 1.dp)
            .clickable(onClick = onOpenRadar)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("rewards_expiration_card"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(urgency.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Schedule, contentDescription = null, tint = urgency, modifier = Modifier.size(18.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = "Rewards Expiring Soon",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            val d = top.daysRemaining
            val timing = if (d != null && d >= 0) "in ${d}d" else "soon"
            Text(
                text = "${CardWiseEngine.formatCompactNumber(top.expiringUnits)} $unit (~${maskableMoney(top.estimatedValueUsd)}) on ${top.card.cardName} $timing",
                style = MaterialTheme.typography.bodySmall,
                color = urgency,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "View expiring rewards", tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun HomeMonthlyBudgetCompact(
    budgetSummary: HomeMonthlyBudgetSummary,
    forceShowEmpty: Boolean,
    onOpenBudgets: () -> Unit,
    maskableMoney: (Double) -> String
) {
    if (!budgetSummary.hasBudgets && !forceShowEmpty) return

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(
            title = "Monthly Budget",
            actionLabel = if (budgetSummary.hasBudgets) "Manage" else "Set Budget",
            onActionClick = onOpenBudgets
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .livelyCardSurface(shape = RoundedCornerShape(20.dp))
                .clickable(onClick = onOpenBudgets)
                .padding(14.dp)
                .testTag("monthly_budget_card"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!budgetSummary.hasBudgets) {
                Text(
                    text = "Set monthly category limits in Expense Tracker to track pacing here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val barColor = when {
                    budgetSummary.percentUsed >= 100.0 -> CrimsonError
                    budgetSummary.percentUsed >= 85.0 -> AmberBright
                    else -> EmeraldPrimary
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${maskableMoney(budgetSummary.totalSpent)} of ${maskableMoney(budgetSummary.totalLimit)}",
                        style = MaterialTheme.typography.titleSmall.asFinancialAmount(),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    StatusPill(label = "${"%.0f".format(budgetSummary.percentUsed)}%", color = barColor)
                }
                LinearProgressIndicator(
                    progress = { (budgetSummary.percentUsed / 100.0).toFloat().coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50)),
                    color = barColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
                Text(
                    text = "${maskableMoney(budgetSummary.remaining)} remaining this month",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
