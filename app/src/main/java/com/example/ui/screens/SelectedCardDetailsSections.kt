package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsTransit
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.HideImage
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocalGroceryStore
import androidx.compose.material.icons.filled.LocalPharmacy
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.BookingChannel
import com.example.domain.CardProductSpec
import com.example.domain.CardVerificationStatus
import com.example.domain.CardWiseEngine
import com.example.domain.CountryCurrencyCatalog
import com.example.domain.GlobalCurrencyFormatter
import com.example.domain.RewardCalculationEngine
import com.example.domain.RewardCategoryBucket
import com.example.domain.RewardCurrency
import com.example.model.CardBenefit
import com.example.model.CardCategories
import com.example.model.CardTransaction
import com.example.model.CardTransactionTypes
import com.example.model.CreditCard
import com.example.model.PaymentRecord
import com.example.ui.components.StatusPill
import com.example.ui.components.paymentStatusColor
import com.example.ui.theme.AmberBright
import com.example.ui.theme.AnimatedModalBody
import com.example.ui.theme.CardWiseMotion
import com.example.ui.theme.CobaltSecondary
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.FinancialAnimatedText
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StaggeredSectionEntrance
import com.example.ui.theme.StatusPaid
import com.example.ui.theme.asFinancialAmount
import com.example.ui.theme.livelyCardSurface
import com.example.ui.theme.rememberPrefersReducedMotion
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
internal fun SelectedCardDetailsBody(
    card: CreditCard,
    benefits: List<CardBenefit>,
    transactions: List<CardTransaction>,
    payments: List<PaymentRecord>,
    customRulesSummary: String?,
    onEditCard: () -> Unit,
    onDeleteCard: () -> Unit,
    onUploadStatement: () -> Unit,
    onUpdateBenefitUsage: (String, Double) -> Unit,
    onUpdateValuation: (Double, String) -> Unit,
    onSaveProductOverride: (
        annualFee: Double,
        rewardProgram: String,
        rewardCurrency: RewardCurrency,
        baseRate: Double,
        diningRate: Double,
        groceryRate: Double,
        travelRate: Double,
        gasRate: Double,
        shoppingRate: Double,
        valuationCents: Double,
        valuationLabel: String,
        customRulesSummary: String
    ) -> Unit,
    onResetProductDefaults: () -> Unit,
    onSetCustomBackground: (Uri) -> Unit,
    onClearCustomBackground: () -> Unit,
    onOpenCardTransactions: () -> Unit,
    onOpenBills: () -> Unit
) {
    val uriHandler = LocalUriHandler.current
    val spec = remember(card) { RewardCalculationEngine.resolveProductSpec(card) }
    val verificationStatus = remember(card, spec) { RewardCalculationEngine.resolveVerificationStatus(card, spec) }
    val rewardCurrency = remember(card, spec) { RewardCalculationEngine.resolveRewardCurrency(card, spec) }
    val effValuationCents = remember(card, spec) { RewardCalculationEngine.effectiveValuationCents(card, spec) }
    val effValuationLabel = remember(card, spec) { RewardCalculationEngine.effectiveValuationLabel(card, spec) }
    val rewardsBalanceText = remember(card, spec) { RewardCalculationEngine.formatRewardBalance(card, spec) }
    val rewardsValueUsd = remember(card, spec) { RewardCalculationEngine.estimatedRewardsValueUsd(card, spec) }

    val cardBenefits = remember(benefits, card.id) { benefits.filter { it.cardId == card.id } }
    val cardTransactions = remember(transactions, card.id) {
        transactions.filter { !it.deletedAudit && it.cardId == card.id }
            .sortedByDescending { it.transactionDate }
            .take(5)
    }
    val cardPayments = remember(payments, card.id) {
        payments.filter { it.cardId == card.id }.sortedByDescending { it.paymentDate }
    }

    var showValuationDialog by remember { mutableStateOf(false) }
    var showConfigDialog by remember { mutableStateOf(false) }
    var showPaymentHistoryDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var showEstimator by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) onSetCustomBackground(uri)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("selected_card_details_${card.id}"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Selected Card Header Summary Bar
        StaggeredSectionEntrance(index = 0) {
            SelectedCardIdentityHeader(
                card = card,
                spec = spec,
                verificationStatus = verificationStatus,
                onEdit = onEditCard,
                onOpenConfig = { showConfigDialog = true },
                onOpenOfficialTerms = {
                    val url = spec?.officialUrl.orEmpty()
                    if (url.isNotBlank()) runCatching { uriHandler.openUri(url) }
                }
            )
        }

        // A. Financial Overview (4 cards + Utilization bar)
        StaggeredSectionEntrance(index = 1) {
            FinancialOverviewSection(
                card = card,
                rewardsBalanceText = rewardsBalanceText,
                rewardsValueUsd = rewardsValueUsd
            )
        }

        // B. Statement & Payment Details
        StaggeredSectionEntrance(index = 2) {
            StatementAndPaymentSection(
                card = card,
                paymentCount = cardPayments.size,
                onViewPaymentHistory = { showPaymentHistoryDialog = true },
                onUploadStatement = onUploadStatement
            )
        }

        // C. Earn Multipliers (Grouped Base Rate + Bonus Rules + Estimator)
        StaggeredSectionEntrance(index = 3) {
            EarnMultipliersInlineSection(
                card = card,
                spec = spec,
                verificationStatus = verificationStatus,
                rewardCurrency = rewardCurrency,
                customRulesSummary = customRulesSummary,
                showEstimator = showEstimator,
                onToggleEstimator = { showEstimator = !showEstimator },
                onOpenConfig = { showConfigDialog = true }
            )
        }

        // D. Rewards & Benefits (Valuation, Expiring Alert, Lounge, Credits, Perks)
        StaggeredSectionEntrance(index = 4) {
            RewardsAndBenefitsSection(
                card = card,
                spec = spec,
                rewardCurrency = rewardCurrency,
                rewardsBalanceText = rewardsBalanceText,
                rewardsValueUsd = rewardsValueUsd,
                effValuationCents = effValuationCents,
                effValuationLabel = effValuationLabel,
                cardBenefits = cardBenefits,
                onEditValuation = { showValuationDialog = true },
                onUpdateBenefitUsage = onUpdateBenefitUsage
            )
        }

        // E. Recent Transactions
        StaggeredSectionEntrance(index = 5) {
            RecentTransactionsInlineSection(
                card = card,
                transactions = cardTransactions,
                onOpenCardTransactions = onOpenCardTransactions
            )
        }

        // F. Additional Card Information (Expandable Accordion)
        StaggeredSectionEntrance(index = 6) {
            AdditionalCardInfoAccordion(
                card = card,
                spec = spec,
                onPickPhoto = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                onRestoreOfficialArt = onClearCustomBackground,
                onOpenConfig = { showConfigDialog = true },
                onEditCard = onEditCard,
                onRequestDelete = { showDeleteConfirmDialog = true },
                onOpenOfficialTerms = {
                    val url = spec?.officialUrl.orEmpty()
                    if (url.isNotBlank()) runCatching { uriHandler.openUri(url) }
                }
            )
        }
    }

    if (showValuationDialog) {
        CardValuationEditorDialog(
            card = card,
            spec = spec,
            onDismiss = { showValuationDialog = false },
            onSaveValuation = { cents, label ->
                onUpdateValuation(cents, label)
                showValuationDialog = false
            }
        )
    }

    if (showConfigDialog) {
        CardProductConfigDialog(
            card = card,
            spec = spec,
            initialCustomRulesSummary = customRulesSummary,
            onDismiss = { showConfigDialog = false },
            onSaveConfig = { fee, program, cur, base, dining, grocery, travel, gas, shopping, valCents, valLabel, rulesNote ->
                onSaveProductOverride(fee, program, cur, base, dining, grocery, travel, gas, shopping, valCents, valLabel, rulesNote)
                showConfigDialog = false
            },
            onResetToVerifiedDefaults = {
                onResetProductDefaults()
                showConfigDialog = false
            }
        )
    }

    if (showPaymentHistoryDialog) {
        PaymentHistoryDialog(
            card = card,
            payments = cardPayments,
            paymentTransactions = transactions.filter {
                !it.deletedAudit && it.cardId == card.id && CardTransactionTypes.isPayment(it.transactionType)
            }.sortedByDescending { it.transactionDate },
            onOpenBills = {
                showPaymentHistoryDialog = false
                onOpenBills()
            },
            onDismiss = { showPaymentHistoryDialog = false }
        )
    }

    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = { Text("Delete ${card.cardName}?", fontWeight = FontWeight.Bold) },
            text = {
                AnimatedModalBody {
                    Text("This removes the card ending in ${card.lastFourDigits} from your active wallet. Imported transactions remain archived unless cleared separately.")
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirmDialog = false
                        onDeleteCard()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete Card")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SelectedCardIdentityHeader(
    card: CreditCard,
    spec: CardProductSpec?,
    verificationStatus: CardVerificationStatus,
    onEdit: () -> Unit,
    onOpenConfig: () -> Unit,
    onOpenOfficialTerms: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = (spec?.issuer ?: card.bankName).uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "${spec?.productName ?: card.cardName} •••• ${card.lastFourDigits}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onOpenConfig,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("detail_header_config_button")
                ) {
                    Icon(
                        Icons.Default.Tune,
                        contentDescription = "Configure card product rules",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("edit_card_${card.id}")
                ) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = "Edit ${card.cardName}",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val badgeColor = when (verificationStatus) {
                CardVerificationStatus.VERIFIED -> EmeraldPrimary
                CardVerificationStatus.USER_CUSTOMIZED -> CobaltSecondary
                CardVerificationStatus.NOT_VERIFIED -> AmberBright
            }
            val badgeLabel = when (verificationStatus) {
                CardVerificationStatus.VERIFIED -> "Verified • ${spec?.lastVerifiedDate ?: "Official"}"
                CardVerificationStatus.USER_CUSTOMIZED -> "Custom Rules"
                CardVerificationStatus.NOT_VERIFIED -> "Unverified Terms"
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = badgeColor.copy(alpha = 0.12f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (verificationStatus == CardVerificationStatus.NOT_VERIFIED) Icons.Default.WarningAmber else Icons.Default.Verified,
                        contentDescription = null,
                        tint = badgeColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = badgeColor
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
            ) {
                val fxLabel = if (card.noForeignTransactionFee || card.foreignTransactionFeePercent == 0.0) {
                    "0% FX"
                } else {
                    "${card.foreignTransactionFeePercent}% FX"
                }
                Text(
                    text = "${CountryCurrencyCatalog.findCountry(card.countryCode).badgeText} • ${card.currency} • $fxLabel",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            if (spec != null && spec.officialUrl.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                        .clickable(onClick = onOpenOfficialTerms)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("official_terms_link"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Official Terms",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = "Open official card terms",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun FinancialOverviewSection(
    card: CreditCard,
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
        label = "detail_util_progress"
    )
    val roundedUtil = utilization.roundToInt()
    val utilColor = when {
        utilization > 60.0 -> CrimsonError
        utilization > 30.0 -> AmberBright
        else -> StatusPaid
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .livelyCardSurface(shape = RoundedCornerShape(20.dp), borderWidth = 1.dp)
            .padding(16.dp)
            .testTag("financial_overview_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(
                Icons.Default.AccountBalanceWallet,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "Financial Overview",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OverviewMetricCell(
                    label = "Outstanding Balance",
                    value = CardWiseEngine.formatMoney(card.currentBalance, card.currency),
                    subtext = if (card.currentBalance > 0) "Current balance" else "Zero balance",
                    accentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
                OverviewMetricCell(
                    label = "Available Credit",
                    value = CardWiseEngine.formatMoney(card.availableCredit, card.currency),
                    subtext = "Ready to spend",
                    accentColor = EmeraldPrimary,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OverviewMetricCell(
                    label = "Credit Limit",
                    value = CardWiseEngine.formatMoney(card.creditLimit, card.currency),
                    subtext = "Total line",
                    accentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
                OverviewMetricCell(
                    label = "Reward Balance",
                    value = rewardsBalanceText,
                    subtext = "~${CardWiseEngine.formatMoney(rewardsValueUsd, card.currency)} est.",
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }
        }

        // Credit Utilization Progress Bar
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Credit Utilization",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "$roundedUtil% used of ${CardWiseEngine.formatMoney(card.creditLimit, card.currency)}",
                    style = MaterialTheme.typography.labelMedium.asFinancialAmount(fontWeight = FontWeight.SemiBold),
                    color = utilColor
                )
            }
            LinearProgressIndicator(
                progress = { animatedUtil },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = utilColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                strokeCap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun OverviewMetricCell(
    label: String,
    value: String,
    subtext: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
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
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun StatementAndPaymentSection(
    card: CreditCard,
    paymentCount: Int,
    onViewPaymentHistory: () -> Unit,
    onUploadStatement: () -> Unit
) {
    val daysToDue = remember(card.paymentDueDate) { CardWiseEngine.daysUntil(card.paymentDueDate) }
    val isUrgent = card.paymentStatus != "PAID" && (card.paymentStatus == "OVERDUE" || (daysToDue != null && daysToDue <= 5L))
    val statusColor = paymentStatusColor(card.paymentStatus)

    val dueNote = when {
        card.paymentStatus == "PAID" -> "Paid in full"
        daysToDue == null -> card.paymentStatus.replace("_", " ")
        daysToDue < 0 -> "${abs(daysToDue)}d overdue"
        daysToDue == 0L -> "Due today"
        daysToDue == 1L -> "Due tomorrow"
        else -> "In $daysToDue days"
    }

    val lastPaymentDisplay = if (card.lastPaymentAmount > 0.0) {
        CardWiseEngine.formatMoney(card.lastPaymentAmount, card.currency)
    } else {
        "None recorded"
    }
    val closingLabel = RewardCalculationEngine.formatStatementClosingDate(card.statementClosingDay)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .livelyCardSurface(shape = RoundedCornerShape(20.dp), borderWidth = 1.dp)
            .padding(16.dp)
            .testTag("statement_payment_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Default.CalendarToday,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Statement & Payment Details",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            StatusPill(
                label = card.paymentStatus.replace("_", " "),
                color = statusColor
            )
        }

        if (isUrgent && card.statementBalance > 0.0) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = statusColor.copy(alpha = 0.12f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.WarningAmber, contentDescription = null, tint = statusColor, modifier = Modifier.size(16.dp))
                    Text(
                        text = if (card.paymentStatus == "OVERDUE" || (daysToDue != null && daysToDue < 0)) {
                            "Payment overdue ($dueNote) — pay ${CardWiseEngine.formatMoney(card.minimumPaymentDue.coerceAtLeast(card.statementBalance), card.currency)} to protect credit health."
                        } else {
                            "Payment due soon ($dueNote) • Statement balance ${CardWiseEngine.formatMoney(card.statementBalance, card.currency)}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Primary Statement Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(modifier = Modifier.weight(1f)) {
                StatementStatCol("Statement Bal", CardWiseEngine.formatMoney(card.statementBalance, card.currency), MaterialTheme.colorScheme.onSurface)
            }
            Box(modifier = Modifier.weight(1f)) {
                StatementStatCol("Minimum Due", CardWiseEngine.formatMoney(card.minimumPaymentDue, card.currency), MaterialTheme.colorScheme.onSurface)
            }
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                StatementStatCol(
                    label = "Due Date",
                    value = card.paymentDueDate.ifBlank { "—" },
                    ink = if (isUrgent) statusColor else MaterialTheme.colorScheme.primary,
                    isDateOrCode = true
                )
            }
        }

        // Secondary Payment & Cycle Grid
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CompactDetailTile("Last Payment Date", card.lastPaymentDate.ifBlank { "Not recorded" }, Modifier.weight(1f).fillMaxHeight())
                CompactDetailTile("Last Payment Amount", lastPaymentDisplay, Modifier.weight(1f).fillMaxHeight())
            }
            Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CompactDetailTile("Billing Cycle", "Close ${card.statementClosingDay} • Due ${card.paymentDueDay}", Modifier.weight(1f).fillMaxHeight())
                CompactDetailTile("Statement Closing", closingLabel, Modifier.weight(1f).fillMaxHeight())
            }
            Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CompactDetailTile(
                    "Country & Currency",
                    "${CountryCurrencyCatalog.findCountry(card.countryCode).name} (${card.currency})",
                    Modifier.weight(1f).fillMaxHeight()
                )
                CompactDetailTile(
                    "Foreign Tx Fee",
                    if (card.noForeignTransactionFee || card.foreignTransactionFeePercent == 0.0) "0% (No FX Fee)" else "${card.foreignTransactionFeePercent}% FX Fee",
                    Modifier.weight(1f).fillMaxHeight()
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onViewPaymentHistory,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("view_payment_history_button")
            ) {
                Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (paymentCount > 0) "Payment History ($paymentCount)" else "Payment History",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            FilledTonalButton(
                onClick = onUploadStatement,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("inline_import_statement_button")
            ) {
                Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Import", maxLines = 1)
            }
        }
    }
}

@Composable
private fun EarnMultipliersInlineSection(
    card: CreditCard,
    spec: CardProductSpec?,
    verificationStatus: CardVerificationStatus,
    rewardCurrency: RewardCurrency,
    customRulesSummary: String?,
    showEstimator: Boolean,
    onToggleEstimator: () -> Unit,
    onOpenConfig: () -> Unit
) {
    val reducedMotion = rememberPrefersReducedMotion()
    val grouped = remember(card, spec) { RewardCalculationEngine.groupEarnRulesForDisplay(card, spec) }
    var showBaseCategories by remember(card.id) { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .livelyCardSurface(shape = RoundedCornerShape(20.dp), borderWidth = 1.dp)
            .padding(16.dp)
            .testTag("earn_multipliers_section"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Earn Multipliers",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${card.rewardProgram.ifBlank { "Rewards" }} • ${rewardCurrency.name.lowercase().replaceFirstChar { it.uppercase() }}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            FilledTonalButton(
                onClick = onToggleEstimator,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.minimumInteractiveComponentSize().testTag("toggle_reward_estimator_button")
            ) {
                Icon(Icons.Default.Calculate, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("Estimator", style = MaterialTheme.typography.labelMedium)
                Icon(
                    imageVector = if (showEstimator) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        if (verificationStatus == CardVerificationStatus.NOT_VERIFIED) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = AmberBright.copy(alpha = 0.14f),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenConfig)
            ) {
                Text(
                    text = "Unverified card terms — tap Configure to enter exact category multipliers or annual fee.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        // Elevated / Bonus / Channel-Restricted / Capped Multipliers
        grouped.bonusRules.forEach { rule ->
            EarnRuleDisplayRow(rule = rule, currencyCode = card.currency)
        }

        // Grouped Base Earning Rate Summary with Expandable Category Breakdown
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.50f))
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                .clickable { showBaseCategories = !showBaseCategories }
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .testTag("base_rate_summary_card"),
            verticalArrangement = Arrangement.spacedBy(6.dp)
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
                        fontWeight = FontWeight.SemiBold,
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

        if (!customRulesSummary.isNullOrBlank()) {
            Text(
                text = "Custom Rule Notes: $customRulesSummary",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
        }

        AnimatedVisibility(
            visible = showEstimator,
            enter = CardWiseMotion.accordionEnter(reducedMotion),
            exit = CardWiseMotion.accordionExit(reducedMotion)
        ) {
            InlineRewardEstimatorBox(card = card)
        }
    }
}

@Composable
private fun EarnRuleDisplayRow(rule: RewardCalculationEngine.EarnRuleDisplayItem, currencyCode: String) {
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

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.36f))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = categoryBucketIcon(rule.categoryBucket),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = rule.title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (rule.channel != BookingChannel.ANY) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = if (rule.channel == BookingChannel.ISSUER_PORTAL) "Bank Portal" else "Direct",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            val metaLine = listOfNotNull(
                rule.spendCapAmount?.let { cap -> "Cap: ${CardWiseEngine.formatMoney(cap, currencyCode)} ${rule.capPeriodLabel.orEmpty()}".trim() },
                rule.eligibilityNote.takeIf { it.isNotBlank() }
            ).joinToString(" • ")
            if (metaLine.isNotBlank()) {
                Text(
                    text = metaLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun InlineRewardEstimatorBox(card: CreditCard) {
    var amountStr by remember { mutableStateOf("250") }
    var selectedCat by remember { mutableStateOf("RESTAURANTS_DINING") }
    var usePortal by remember { mutableStateOf(false) }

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
            .padding(top = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f))
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.26f), RoundedCornerShape(14.dp))
            .padding(12.dp)
            .testTag("quick_reward_estimator"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Reward Estimator (Amount × Applicable Rate)",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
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
                    label = { Text(label) }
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
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(10.dp),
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
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "~${CardWiseEngine.formatMoney(calc.estimatedValueUsd, card.currency)}",
                        style = MaterialTheme.typography.titleMedium.asFinancialAmount(),
                        color = EmeraldPrimary
                    )
                }
                val earnedLabel = if (calc.isCashbackPercent) {
                    "Expected Cashback: ${CardWiseEngine.formatMoney(calc.expectedUnitsEarned, card.currency)}"
                } else {
                    "Expected Rewards: +${CardWiseEngine.formatCompactNumber(calc.expectedUnitsEarned.toLong())} ${calc.rewardCurrency.unitPlural}"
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
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RewardsAndBenefitsSection(
    card: CreditCard,
    spec: CardProductSpec?,
    rewardCurrency: RewardCurrency,
    rewardsBalanceText: String,
    rewardsValueUsd: Double,
    effValuationCents: Double,
    effValuationLabel: String,
    cardBenefits: List<CardBenefit>,
    onEditValuation: () -> Unit,
    onUpdateBenefitUsage: (String, Double) -> Unit
) {
    val reducedMotion = rememberPrefersReducedMotion()
    val nonTrackablePerks = remember(spec) { spec?.benefits?.filter { !it.isTrackableCredit }.orEmpty() }
    val hasLounge = spec?.loungeAccess?.isNotBlank() == true
    val hasWelcome = spec?.welcomeBonusSummary?.isNotBlank() == true
    val hasProtections = spec?.protections?.isNotEmpty() == true
    val hasExpirationAlert = card.pointsExpiringSoon > 0L || card.pointsExpirationDate.isNotBlank()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .livelyCardSurface(shape = RoundedCornerShape(20.dp), borderWidth = 1.dp)
            .padding(16.dp)
            .testTag("rewards_benefits_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Star, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text(
                    text = "Rewards & Benefits",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            TextButton(
                onClick = onEditValuation,
                modifier = Modifier.minimumInteractiveComponentSize().testTag("edit_valuation_panel")
            ) {
                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text("Edit Valuation")
            }
        }

        // Rewards Balance + Currency + Estimated Value Card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "${card.rewardProgram.ifBlank { "Rewards" }} (${rewardCurrency.name.lowercase().replaceFirstChar { it.uppercase() }})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FinancialAnimatedText(
                    text = rewardsBalanceText,
                    style = MaterialTheme.typography.titleLarge.asFinancialAmount()
                )
                Text(
                    text = effValuationLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "Est. Value",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FinancialAnimatedText(
                    text = CardWiseEngine.formatMoney(rewardsValueUsd, card.currency),
                    style = MaterialTheme.typography.titleMedium.asFinancialAmount(),
                    color = EmeraldPrimary
                )
                Text(
                    text = GlobalCurrencyFormatter.formatMinorUnitValuation(effValuationCents, card.currency),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        if (hasExpirationAlert) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = AmberBright.copy(alpha = 0.14f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.WarningAmber, contentDescription = null, tint = AmberBright, modifier = Modifier.size(16.dp))
                    Text(
                        text = buildString {
                            if (card.pointsExpiringSoon > 0L) {
                                append("${CardWiseEngine.formatCompactNumber(card.pointsExpiringSoon)} rewards expiring soon")
                            } else {
                                append("Reward expiration notice")
                            }
                            if (card.pointsExpirationDate.isNotBlank()) {
                                append(" • ${card.pointsExpirationDate}")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        if (hasWelcome && spec != null) {
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)) {
                Text(
                    text = "Welcome Offer: ${spec.welcomeBonusSummary}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.fillMaxWidth().padding(10.dp)
                )
            }
        }

        cardBenefits.forEach { ben ->
            val pct = if (ben.totalValue > 0.0) (ben.usedValue / ben.totalValue).toFloat().coerceIn(0f, 1f) else 0f
            val animatedPct by animateFloatAsState(
                targetValue = pct,
                animationSpec = tween(
                    durationMillis = CardWiseMotion.duration(CardWiseMotion.ChartMs, reducedMotion),
                    easing = CardWiseMotion.GentleDecelEasing
                ),
                label = "benefit_pct_${ben.id}"
            )
            val isFullyUsed = ben.remainingValue <= 0.01
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ben.benefitName, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Text(
                            text = "${CardWiseEngine.formatMoney(ben.usedValue, ben.currency)} used of ${CardWiseEngine.formatMoney(ben.totalValue, ben.currency)} • ${CardWiseEngine.formatMoney(ben.remainingValue, ben.currency)} left",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (isFullyUsed) {
                        Icon(Icons.Default.CheckCircle, contentDescription = "Fully used", tint = EmeraldPrimary)
                    }
                }
                LinearProgressIndicator(
                    progress = { animatedPct },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
                    color = if (isFullyUsed) EmeraldPrimary else MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
                if (!isFullyUsed) {
                    val quickStep = when (ben.currency.uppercase()) {
                        "JPY", "KRW", "HUF" -> 2500.0
                        "INR" -> 1000.0
                        else -> 25.0
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onUpdateBenefitUsage(ben.id, (ben.usedValue + quickStep).coerceAtMost(ben.totalValue)) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text("+${CardWiseEngine.formatMoney(quickStep, ben.currency)} Used", style = MaterialTheme.typography.labelSmall)
                        }
                        FilledTonalButton(
                            onClick = { onUpdateBenefitUsage(ben.id, ben.totalValue) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text("Mark Used", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        if (hasLounge && spec != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(CobaltSecondary.copy(alpha = 0.08f))
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(Icons.Default.Flight, contentDescription = null, tint = CobaltSecondary, modifier = Modifier.size(16.dp))
                Column {
                    Text("Lounge Access", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = CobaltSecondary)
                    Text(spec.loungeAccess, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        nonTrackablePerks.forEach { perk ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.34f))
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(Icons.Default.CardGiftcard, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                Column {
                    Text("${perk.name} (${perk.frequencyLabel})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Text(perk.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        if (hasProtections && spec != null) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
                    Text("Travel & Purchase Protections", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    spec.protections.forEach { protection ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                        ) {
                            Text(
                                text = protection,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentTransactionsInlineSection(
    card: CreditCard,
    transactions: List<CardTransaction>,
    onOpenCardTransactions: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .livelyCardSurface(shape = RoundedCornerShape(20.dp), borderWidth = 1.dp)
            .padding(16.dp)
            .testTag("recent_transactions_section"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text("Recent Transactions", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            TextButton(
                onClick = onOpenCardTransactions,
                modifier = Modifier.minimumInteractiveComponentSize().testTag("view_card_transactions_button")
            ) {
                Text("View All Transactions")
            }
        }

        if (transactions.isEmpty()) {
            Text(
                text = "No transactions logged for this card yet. Import a PDF/CSV statement or add transactions in Expense Tracker.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            transactions.forEach { tx ->
                val isCredit = CardTransactionTypes.isPayment(tx.transactionType) ||
                    CardTransactionTypes.isSpendReduction(tx.transactionType) ||
                    CardTransactionTypes.normalize(tx.transactionType) == "CASHBACK_REWARD_CREDIT"
                val statusLabel = tx.pendingStatus.ifBlank { "POSTED" }.uppercase()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = tx.merchant.ifBlank { tx.originalDescription.ifBlank { "Transaction" } },
                            style = MaterialTheme.typography.labelLarge,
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
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (statusLabel == "PENDING") AmberBright.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface
                            ) {
                                Text(
                                    text = statusLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (statusLabel == "PENDING") AmberBright else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = (if (isCredit) "-" else "") + CardWiseEngine.formatMoney(tx.amount, tx.currency.ifBlank { card.currency }),
                            style = MaterialTheme.typography.labelLarge.asFinancialAmount(),
                            color = if (isCredit) EmeraldPrimary else MaterialTheme.colorScheme.onSurface
                        )
                        if (tx.originalCurrency.isNotBlank() &&
                            tx.originalAmount > 0.0 &&
                            !tx.originalCurrency.equals(tx.currency.ifBlank { card.currency }, ignoreCase = true)
                        ) {
                            Text(
                                text = "Orig: ${CardWiseEngine.formatMoney(tx.originalAmount, tx.originalCurrency)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdditionalCardInfoAccordion(
    card: CreditCard,
    spec: CardProductSpec?,
    onPickPhoto: () -> Unit,
    onRestoreOfficialArt: () -> Unit,
    onOpenConfig: () -> Unit,
    onEditCard: () -> Unit,
    onRequestDelete: () -> Unit,
    onOpenOfficialTerms: () -> Unit
) {
    val reducedMotion = rememberPrefersReducedMotion()
    var expanded by remember(card.id) { mutableStateOf(false) }
    val hasCustomBg = card.localBackgroundFile.isNotBlank() || card.cardImageUrl.startsWith(RewardCalculationEngine.LOCAL_BG_PREFIX)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .livelyCardSurface(shape = RoundedCornerShape(20.dp), borderWidth = 1.dp)
            .padding(16.dp)
            .testTag("additional_card_info_section"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .clickable { expanded = !expanded }
                .testTag("additional_card_info_toggle"),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Column {
                    Text(
                        text = "Additional Card Information",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Fee ${CardWiseEngine.formatMoney(card.annualFee, card.currency)} • ${card.network} •••• ${card.lastFourDigits}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = if (expanded) "Collapse additional card information" else "Expand additional card information",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = CardWiseMotion.accordionEnter(reducedMotion),
            exit = CardWiseMotion.accordionExit(reducedMotion)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CompactDetailTile("Annual Fee", CardWiseEngine.formatMoney(card.annualFee, card.currency), Modifier.weight(1f).fillMaxHeight())
                    CompactDetailTile("Masked Number", "${card.network} •••• ${card.lastFourDigits}", Modifier.weight(1f).fillMaxHeight())
                }
                Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CompactDetailTile("Opening Date", card.openingDate.ifBlank { "Not recorded" }, Modifier.weight(1f).fillMaxHeight())
                    CompactDetailTile("Renewal Date", card.renewalDate.ifBlank { "Not recorded" }, Modifier.weight(1f).fillMaxHeight())
                }
                Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CompactDetailTile("Cardholder", card.cardholderName.ifBlank { "Primary Member" }, Modifier.weight(1f).fillMaxHeight())
                    CompactDetailTile("Data Source", spec?.sourceName ?: card.dataSource, Modifier.weight(1f).fillMaxHeight())
                }

                // Artwork & Official Terms Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onPickPhoto,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("pick_card_background_button")
                    ) {
                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (hasCustomBg) "Change Art" else "Custom Photo", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (hasCustomBg) {
                        FilledTonalButton(
                            onClick = onRestoreOfficialArt,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("restore_official_art_button")
                        ) {
                            Icon(Icons.Default.HideImage, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Official Art", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    } else if (spec != null && spec.officialUrl.isNotBlank()) {
                        OutlinedButton(
                            onClick = onOpenOfficialTerms,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Terms URL", maxLines = 1)
                        }
                    }
                }

                // Config, Edit & Delete Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenConfig,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("detail_product_rules_button")
                    ) {
                        Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Rules", maxLines = 1)
                    }
                    Button(
                        onClick = onEditCard,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("detail_edit_card_button")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Edit", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onRequestDelete,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("delete_card_${card.id}")
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete ${card.cardName}", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun PaymentHistoryDialog(
    card: CreditCard,
    payments: List<PaymentRecord>,
    paymentTransactions: List<CardTransaction>,
    onOpenBills: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${card.cardName} Payments", fontWeight = FontWeight.Bold) },
        text = {
            AnimatedModalBody {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                if (payments.isEmpty() && paymentTransactions.isEmpty()) {
                    Text(
                        text = if (card.lastPaymentAmount > 0.0) {
                            "Last recorded payment: ${CardWiseEngine.formatMoney(card.lastPaymentAmount, card.currency)} on ${card.lastPaymentDate.ifBlank { "recent cycle" }}."
                        } else {
                            "No recorded payments for this card yet. Record payments in Bills & Reminders or import a statement."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    payments.forEach { p ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${p.paymentType.replace("_", " ")} • ${p.paymentDate}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                if (p.confirmationRef.isNotBlank()) {
                                    Text("Ref: ${p.confirmationRef}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Text(
                                text = CardWiseEngine.formatMoney(p.amount, p.currency),
                                style = MaterialTheme.typography.labelLarge.asFinancialAmount(),
                                color = EmeraldPrimary
                            )
                        }
                    }
                    paymentTransactions.forEach { tx ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tx.merchant.ifBlank { "Statement Payment" }, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                Text(tx.transactionDate, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                text = CardWiseEngine.formatMoney(tx.amount, tx.currency),
                                style = MaterialTheme.typography.labelLarge.asFinancialAmount(),
                                color = EmeraldPrimary
                            )
                        }
                    }
                }
                }
            }
        },
        confirmButton = {
            Button(onClick = onOpenBills) {
                Text("Go to Bills & Pay")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun StatementStatCol(label: String, value: String, ink: Color, isDateOrCode: Boolean = false) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = if (isDateOrCode) {
                MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold)
            } else {
                MaterialTheme.typography.titleSmall.asFinancialAmount()
            },
            color = ink
        )
    }
}

@Composable
private fun CompactDetailTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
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
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun categoryBucketIcon(bucket: RewardCategoryBucket): ImageVector = when (bucket) {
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
