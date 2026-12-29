package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DirectionsTransit
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocalGroceryStore
import androidx.compose.material.icons.filled.LocalPharmacy
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.CardProductSpec
import com.example.domain.CardVerificationStatus
import com.example.domain.CardWiseEngine
import com.example.domain.CountryCurrencyCatalog
import com.example.domain.RewardCategoryBucket
import com.example.model.CardCategories
import com.example.model.CardTransaction
import com.example.model.CardTransactionTypes
import com.example.model.CreditCard
import com.example.ui.components.StatusPill
import com.example.ui.components.paymentStatusColor
import com.example.ui.theme.AmberBright
import com.example.ui.theme.CardWiseMotion
import com.example.ui.theme.CobaltSecondary
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.FinancialAnimatedText
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StatusPaid
import com.example.ui.theme.asFinancialAmount
import com.example.ui.theme.livelyCardSurface
import com.example.ui.theme.livelyInnerGlassSurface
import com.example.ui.theme.pressableGlassScale
import com.example.ui.theme.rememberPrefersReducedMotion
import kotlin.math.roundToInt

enum class CardModuleSection(val title: String, val tagKey: String) {
    OVERVIEW("Overview", "overview"),
    REWARDS("Rewards", "rewards"),
    BENEFITS("Benefits", "benefits"),
    EARN_RATES("Earn Rates", "earn_rates"),
    TRANSACTIONS("Transactions", "transactions"),
    PAYMENTS("Payments", "payments"),
    CARD_DETAILS("Card Details", "card_details")
}

@Composable
internal fun CardModuleTopBar(
    card: CreditCard,
    spec: CardProductSpec?,
    section: CardModuleSection,
    onBack: () -> Unit,
    trailingAction: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .livelyCardSurface(shape = RoundedCornerShape(18.dp), borderWidth = 1.dp)
            .padding(horizontal = 6.dp, vertical = 6.dp)
            .testTag("card_module_topbar_${section.tagKey}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("card_module_back_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back to card overview",
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = section.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${spec?.issuer ?: card.bankName} • ${spec?.productName ?: card.cardName} •••• ${card.lastFourDigits}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (trailingAction != null) {
            trailingAction()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CompactCardOverviewHeader(
    card: CreditCard,
    spec: CardProductSpec?,
    verificationStatus: CardVerificationStatus,
    rewardsBalanceText: String,
    rewardsValueUsd: Double
) {
    val reducedMotion = rememberPrefersReducedMotion()
    val utilization = card.utilizationPercent.coerceIn(0.0, 100.0)
    val animatedUtil by animateFloatAsState(
        targetValue = (utilization / 100.0).toFloat(),
        animationSpec = tween(
            durationMillis = CardWiseMotion.duration(CardWiseMotion.ChartMs, reducedMotion),
            easing = CardWiseMotion.GentleDecelEasing
        ),
        label = "overview_util_progress"
    )
    val roundedUtil = utilization.roundToInt()
    val utilColor = when {
        utilization > 60.0 -> CrimsonError
        utilization > 30.0 -> AmberBright
        else -> StatusPaid
    }
    val statusColor = paymentStatusColor(card.paymentStatus)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .livelyCardSurface(shape = RoundedCornerShape(22.dp), borderWidth = 1.dp)
            .padding(16.dp)
            .testTag("financial_overview_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Selected Card Identity + Due/Status Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            val compactDue = if (card.paymentDueDate.isNotBlank()) {
                runCatching {
                    java.time.LocalDate.parse(card.paymentDueDate)
                        .format(java.time.format.DateTimeFormatter.ofPattern("MMM d"))
                }.getOrDefault(card.paymentDueDate)
            } else ""
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = (spec?.issuer ?: card.bankName).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = spec?.productName ?: card.cardName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${card.network} •••• ${card.lastFourDigits}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                StatusPill(
                    label = card.paymentStatus.replace("_", " "),
                    color = statusColor
                )
                if (compactDue.isNotBlank()) {
                    Text(
                        text = "Due $compactDue",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val badgeColor = when (verificationStatus) {
                CardVerificationStatus.VERIFIED -> EmeraldPrimary
                CardVerificationStatus.USER_CUSTOMIZED -> CobaltSecondary
                CardVerificationStatus.NOT_VERIFIED -> AmberBright
            }
            val badgeLabel = when (verificationStatus) {
                CardVerificationStatus.VERIFIED -> "Verified"
                CardVerificationStatus.USER_CUSTOMIZED -> "Custom Rules"
                CardVerificationStatus.NOT_VERIFIED -> "Unverified"
            }
            CardModuleBadgePill(
                label = badgeLabel,
                tint = badgeColor,
                icon = if (verificationStatus == CardVerificationStatus.NOT_VERIFIED) Icons.Default.WarningAmber else Icons.Default.Verified
            )
            val fxLabel = if (card.noForeignTransactionFee || card.foreignTransactionFeePercent == 0.0) {
                "0% FX"
            } else {
                "${card.foreignTransactionFeePercent}% FX"
            }
            CardModuleBadgePill(
                label = "${CountryCurrencyCatalog.findCountry(card.countryCode).badgeText} • ${card.currency} • $fxLabel",
                tint = MaterialTheme.colorScheme.secondary
            )
        }

        // Compact 2-Column Financial Overview Grid (4 Key Metrics)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CardModuleMetricCell(
                    label = "Outstanding Balance",
                    value = CardWiseEngine.formatMoney(card.currentBalance, card.currency),
                    subtext = if (card.currentBalance > 0) "Current balance" else "Zero balance",
                    accentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
                CardModuleMetricCell(
                    label = "Available Credit",
                    value = CardWiseEngine.formatMoney(card.availableCredit, card.currency),
                    subtext = "Ready to spend",
                    accentColor = EmeraldPrimary,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CardModuleMetricCell(
                    label = "Total Credit Limit",
                    value = CardWiseEngine.formatMoney(card.creditLimit, card.currency),
                    subtext = "Approved line",
                    accentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
                CardModuleMetricCell(
                    label = "Reward Balance",
                    value = rewardsBalanceText,
                    subtext = "~${CardWiseEngine.formatMoney(rewardsValueUsd, card.currency)} est.",
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }
        }

        // Compact Credit Utilization Bar
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Credit Utilization",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "$roundedUtil% used",
                    style = MaterialTheme.typography.labelSmall.asFinancialAmount(fontWeight = FontWeight.Bold),
                    color = utilColor
                )
            }
            LinearProgressIndicator(
                progress = { animatedUtil },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = utilColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                strokeCap = StrokeCap.Round
            )
        }
    }
}

private data class CardShortcutItem(
    val section: CardModuleSection,
    val label: String,
    val hint: String,
    val icon: ImageVector,
    val accent: Color
)

@Composable
internal fun CardShortcutsGrid(
    rewardsHint: String,
    benefitsCount: Int,
    earnRulesCount: Int,
    transactionsCount: Int,
    paymentHint: String,
    paymentUrgent: Boolean,
    networkHint: String,
    onOpenSection: (CardModuleSection) -> Unit
) {
    val items = remember(rewardsHint, benefitsCount, earnRulesCount, transactionsCount, paymentHint, paymentUrgent, networkHint) {
        listOf(
            CardShortcutItem(CardModuleSection.REWARDS, "Rewards", rewardsHint, Icons.Default.Star, Color(0xFFD97706)),
            CardShortcutItem(CardModuleSection.BENEFITS, "Benefits", "$benefitsCount perks", Icons.Default.CardGiftcard, Color(0xFF7C3AED)),
            CardShortcutItem(CardModuleSection.EARN_RATES, "Earn Rates", "$earnRulesCount rules", Icons.Default.Percent, Color(0xFF059669)),
            CardShortcutItem(CardModuleSection.TRANSACTIONS, "Transactions", "$transactionsCount logged", Icons.AutoMirrored.Filled.ReceiptLong, Color(0xFF2563EB)),
            CardShortcutItem(CardModuleSection.PAYMENTS, "Payments", paymentHint, Icons.Default.CalendarToday, if (paymentUrgent) CrimsonError else Color(0xFF0284C7)),
            CardShortcutItem(CardModuleSection.CARD_DETAILS, "Card Details", networkHint, Icons.Default.CreditCard, Color(0xFF475569))
        )
    }

    Column(
        modifier = Modifier.fillMaxWidth().testTag("card_shortcuts_grid"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Card Hub",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Explore all card features",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val columns = if (maxWidth >= 660.dp) 6 else 3
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items.chunked(columns).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { shortcut ->
                            CardShortcutTile(
                                item = shortcut,
                                highlightUrgent = shortcut.section == CardModuleSection.PAYMENTS && paymentUrgent,
                                onClick = { onOpenSection(shortcut.section) },
                                modifier = Modifier.weight(1f).fillMaxHeight()
                            )
                        }
                        repeat(columns - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CardShortcutTile(
    item: CardShortcutItem,
    highlightUrgent: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("card_shortcut_${item.section.tagKey}")
            .pressableGlassScale(interactionSource = interactionSource, pressedScale = 0.96f)
            .livelyCardSurface(
                shape = shape,
                borderWidth = if (highlightUrgent) 1.4.dp else 1.dp
            )
            .then(
                if (highlightUrgent) {
                    Modifier.border(1.2.dp, CrimsonError.copy(alpha = 0.55f), shape)
                } else {
                    Modifier
                }
            )
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.foundation.LocalIndication.current,
                onClick = onClick
            )
            .padding(horizontal = 8.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(item.accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = item.label,
                tint = item.accent,
                modifier = Modifier.size(20.dp)
            )
        }
        Text(
            text = item.label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = item.hint,
            style = MaterialTheme.typography.labelSmall,
            color = if (highlightUrgent) CrimsonError else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun CardOverviewRecentActivity(
    card: CreditCard,
    transactions: List<CardTransaction>,
    onViewAll: () -> Unit
) {
    val latest = remember(transactions) { transactions.take(4) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .livelyCardSurface(shape = RoundedCornerShape(20.dp), borderWidth = 1.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("recent_transactions_section"),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Recent Activity",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onViewAll)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .testTag("view_card_transactions_button"),
                contentAlignment = Alignment.CenterEnd
            ) {
                Text(
                    text = "View All",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        if (latest.isEmpty()) {
            Text(
                text = "No transactions logged for this card yet. Import a PDF or CSV statement to sync activity.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 6.dp)
            )
        } else {
            latest.forEachIndexed { idx, tx ->
                val isCredit = CardTransactionTypes.isPayment(tx.transactionType) ||
                    CardTransactionTypes.isSpendReduction(tx.transactionType) ||
                    CardTransactionTypes.normalize(tx.transactionType) == "CASHBACK_REWARD_CREDIT"
                val statusLabel = tx.pendingStatus.ifBlank { "POSTED" }.uppercase()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = tx.merchant.ifBlank { tx.originalDescription.ifBlank { "Transaction" } },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${tx.transactionDate} • ${CardCategories.displayLabel(tx.category)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (statusLabel == "PENDING") {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = AmberBright.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = "PENDING",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AmberBright,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = (if (isCredit) "-" else "") + CardWiseEngine.formatMoney(tx.amount, tx.currency.ifBlank { card.currency }),
                        style = MaterialTheme.typography.labelLarge.asFinancialAmount(),
                        color = if (isCredit) EmeraldPrimary else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                if (idx < latest.lastIndex) {
                    androidx.compose.material3.HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f)
                    )
                }
            }
        }
    }
}

@Composable
internal fun CardModuleMetricCell(
    label: String,
    value: String,
    subtext: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .livelyInnerGlassSurface(
                shape = RoundedCornerShape(14.dp),
                accentColor = accentColor
            )
            .padding(horizontal = 11.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(4.dp))
        FinancialAnimatedText(
            text = value,
            style = MaterialTheme.typography.titleMedium.asFinancialAmount(),
            color = accentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subtext,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.82f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun CardModuleInfoTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    isMono: Boolean = false
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = if (isMono) {
                MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.SemiBold)
            } else {
                MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
            },
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun CardModuleBadgePill(
    label: String,
    tint: Color,
    icon: ImageVector? = null
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = tint.copy(alpha = 0.12f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(13.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

internal fun cardModuleCategoryIcon(bucket: RewardCategoryBucket): ImageVector = when (bucket) {
    RewardCategoryBucket.DINING -> Icons.Default.Restaurant
    RewardCategoryBucket.GROCERIES -> Icons.Default.LocalGroceryStore
    RewardCategoryBucket.TRAVEL_PORTAL_HOTELS_CARS, RewardCategoryBucket.HOTELS_BRAND -> Icons.Default.Hotel
    RewardCategoryBucket.TRAVEL_PORTAL_FLIGHTS, RewardCategoryBucket.TRAVEL_GENERAL -> Icons.Default.Flight
    RewardCategoryBucket.GAS -> Icons.Default.LocalGasStation
    RewardCategoryBucket.DRUGSTORES -> Icons.Default.LocalPharmacy
    RewardCategoryBucket.SHOPPING -> Icons.Default.ShoppingBag
    RewardCategoryBucket.ENTERTAINMENT -> Icons.Default.Movie
    RewardCategoryBucket.TRANSIT -> Icons.Default.DirectionsTransit
    RewardCategoryBucket.ROTATING_QUARTERLY, RewardCategoryBucket.TOP_CATEGORY -> Icons.Default.AutoAwesome
    RewardCategoryBucket.RENT -> Icons.Default.Home
    RewardCategoryBucket.BASE -> Icons.Default.Payments
}
