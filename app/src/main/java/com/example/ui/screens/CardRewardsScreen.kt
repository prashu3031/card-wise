package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Redeem
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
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
import com.example.domain.CardProductSpec
import com.example.domain.CardWiseEngine
import com.example.domain.GlobalCurrencyFormatter
import com.example.domain.RewardCalculationEngine
import com.example.domain.RewardCurrency
import com.example.model.CardTransaction
import com.example.model.CreditCard
import com.example.ui.theme.AmberBright
import com.example.ui.theme.CobaltSecondary
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.FinancialAnimatedText
import com.example.ui.theme.asFinancialAmount
import com.example.ui.theme.livelyCardSurface

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CardRewardsScreen(
    card: CreditCard,
    spec: CardProductSpec?,
    rewardCurrency: RewardCurrency,
    rewardsBalanceText: String,
    rewardsValueUsd: Double,
    effValuationCents: Double,
    effValuationLabel: String,
    cardTransactions: List<CardTransaction>,
    onEditValuation: () -> Unit,
    onBack: () -> Unit
) {
    val hasExpirationAlert = card.pointsExpiringSoon > 0L || card.pointsExpirationDate.isNotBlank()
    val rewardHistory = remember(cardTransactions) {
        cardTransactions.filter { it.rewardPointsEarned > 0L || it.cashbackEarned > 0.0 }
            .sortedByDescending { it.transactionDate }
            .take(30)
    }
    val partnerList = remember(spec) {
        spec?.partnerAirlinesHotels
            ?.split(",", ";", "•")
            ?.map { it.trim() }
            ?.filter { it.isNotBlank() }
            .orEmpty()
    }
    val conversionSummary = remember(effValuationCents, card.currency, rewardCurrency) {
        if (rewardCurrency.isCashback) {
            "Direct cashback in ${card.currency}"
        } else {
            val cashPer1k = (1000.0 * effValuationCents) / 100.0
            "1,000 ${rewardCurrency.unitPlural} ≈ ${CardWiseEngine.formatMoney(cashPer1k, card.currency)}"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("card_module_rewards_screen")
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp)) {
            CardModuleTopBar(
                card = card,
                spec = spec,
                section = CardModuleSection.REWARDS,
                onBack = onBack,
                trailingAction = {
                    FilledTonalButton(
                        onClick = onEditValuation,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("edit_valuation_panel")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Value", style = MaterialTheme.typography.labelMedium)
                    }
                }
            )
        }
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {

        // Balance Hero Card
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .livelyCardSurface(shape = RoundedCornerShape(22.dp), borderWidth = 1.dp)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Star, contentDescription = null, tint = AmberBright, modifier = Modifier.size(20.dp))
                    Text(
                        text = card.rewardProgram.ifBlank { spec?.rewardProgram ?: "Rewards Program" },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    CardModuleBadgePill(
                        label = rewardCurrency.name.lowercase().replaceFirstChar { it.uppercase() },
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Available Balance",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FinancialAnimatedText(
                            text = rewardsBalanceText,
                            style = MaterialTheme.typography.headlineSmall.asFinancialAmount(),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Est. Cash Value",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FinancialAnimatedText(
                            text = CardWiseEngine.formatMoney(rewardsValueUsd, card.currency),
                            style = MaterialTheme.typography.titleLarge.asFinancialAmount(),
                            color = EmeraldPrimary
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.56f))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        Column {
                            Text(
                                text = conversionSummary,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = effValuationLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        text = GlobalCurrencyFormatter.formatMinorUnitValuation(effValuationCents, card.currency),
                        style = MaterialTheme.typography.labelMedium.asFinancialAmount(),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                if (card.pointsEarnedMonth > 0L || card.pointsEarnedYear > 0L || card.pointsRedeemed > 0L) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CardModuleInfoTile(
                            label = "Earned (Month)",
                            value = CardWiseEngine.formatCompactNumber(card.pointsEarnedMonth),
                            modifier = Modifier.weight(1f)
                        )
                        CardModuleInfoTile(
                            label = "Earned (Year)",
                            value = CardWiseEngine.formatCompactNumber(card.pointsEarnedYear),
                            modifier = Modifier.weight(1f)
                        )
                        CardModuleInfoTile(
                            label = "Redeemed",
                            value = CardWiseEngine.formatCompactNumber(card.pointsRedeemed),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Expiration Info
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .livelyCardSurface(shape = RoundedCornerShape(18.dp), borderWidth = 1.dp)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.WarningAmber,
                        contentDescription = null,
                        tint = if (hasExpirationAlert) AmberBright else EmeraldPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Expiration Status",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = if (hasExpirationAlert) {
                        buildString {
                            if (card.pointsExpiringSoon > 0L) {
                                append("${CardWiseEngine.formatCompactNumber(card.pointsExpiringSoon)} ${rewardCurrency.unitPlural} expiring soon")
                            } else {
                                append("Upcoming reward expiration")
                            }
                            if (card.pointsExpirationDate.isNotBlank()) {
                                append(" • ${card.pointsExpirationDate}")
                            }
                        }
                    } else {
                        "No expiring rewards recorded for this card."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Welcome Offer if verified
        if (spec != null && spec.welcomeBonusSummary.isNotBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Welcome Offer Benchmark",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = spec.welcomeBonusSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }

        // Redemption Options
        if (spec != null && spec.valuationOptions.isNotEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .livelyCardSurface(shape = RoundedCornerShape(20.dp), borderWidth = 1.dp)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Redeem, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text("Redemption Options", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    spec.valuationOptions.forEach { opt ->
                        val estValue = (card.pointsBalance * opt.centsPerPoint) / 100.0 + card.cashbackEarned
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f))
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = opt.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = GlobalCurrencyFormatter.formatMinorUnitValuation(opt.centsPerPoint, card.currency),
                                    style = MaterialTheme.typography.labelLarge.asFinancialAmount(),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text = "${opt.redemptionType} • Worth ~${CardWiseEngine.formatMoney(estValue, card.currency)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = opt.methodologyNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (opt.transferPartners.isNotBlank()) {
                                Text(
                                    text = "Partners: ${opt.transferPartners}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CobaltSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Verified Transfer Partners
        if (partnerList.isNotEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .livelyCardSurface(shape = RoundedCornerShape(20.dp), borderWidth = 1.dp)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Flight, contentDescription = null, tint = CobaltSecondary, modifier = Modifier.size(18.dp))
                        Text("Transfer & Redemption Partners", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        partnerList.forEach { partner ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = CobaltSecondary.copy(alpha = 0.10f)
                            ) {
                                Text(
                                    text = partner,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = CobaltSecondary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Reward History from Real Transactions
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 2.dp)
            ) {
                Icon(Icons.Default.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text("Reward History", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
        }

        if (rewardHistory.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .livelyCardSurface(shape = RoundedCornerShape(18.dp), borderWidth = 1.dp)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "No transaction-level rewards yet",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Earned points and cashback recorded from imported statements or logged expenses appear here automatically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(rewardHistory, key = { it.id }) { tx ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .livelyCardSurface(shape = RoundedCornerShape(14.dp), borderWidth = 1.dp)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = tx.merchant.ifBlank { "Transaction" },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${tx.transactionDate} • Spend ${CardWiseEngine.formatMoney(tx.amount, tx.currency.ifBlank { card.currency })}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    val rewardStr = buildString {
                        if (tx.rewardPointsEarned > 0L) {
                            append("+${CardWiseEngine.formatCompactNumber(tx.rewardPointsEarned)} ${rewardCurrency.unitPlural}")
                        }
                        if (tx.cashbackEarned > 0.0) {
                            if (isNotEmpty()) append(" • ")
                            append("+${CardWiseEngine.formatMoney(tx.cashbackEarned, tx.currency.ifBlank { card.currency })}")
                        }
                    }
                    Text(
                        text = rewardStr,
                        style = MaterialTheme.typography.labelLarge.asFinancialAmount(),
                        color = EmeraldPrimary
                    )
                }
            }
        }

        // Source Footer
        item {
            val sourceNote = if (spec != null) {
                "Valuation & redemption benchmarks verified from ${spec.sourceName} (${spec.lastVerifiedDate})."
            } else {
                "Using your configured valuation (${RewardCalculationEngine.formatCents(effValuationCents)} minor units/pt in ${card.currency}). Tap Value to update."
            }
            Text(
                text = sourceNote,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
        }
    }
}
