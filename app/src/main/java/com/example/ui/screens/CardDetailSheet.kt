package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.HideImage
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocalGroceryStore
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
import com.example.domain.RewardCurrency
import com.example.domain.RewardEarnRule
import com.example.model.CardBenefit
import com.example.model.CardCategories
import com.example.model.CardTransaction
import com.example.model.CardTransactionTypes
import com.example.model.CreditCard
import com.example.ui.components.CardArtworkPrivacyWarningDialog
import com.example.ui.components.StatusPill
import com.example.ui.components.VerifiedCardArtwork
import com.example.ui.theme.AmberBright
import com.example.ui.theme.CobaltSecondary
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.LocalCardWiseVisualStyle
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.asFinancialAmount
import com.example.ui.theme.lively3dBentoSurface
import com.example.ui.theme.livelyCardSurface
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun CardDetailSheet(
    card: CreditCard,
    benefits: List<CardBenefit>,
    transactions: List<CardTransaction>,
    customRulesSummary: String?,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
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
    onOpenCardTransactions: () -> Unit
) {
    val style = LocalCardWiseVisualStyle.current
    val uriHandler = LocalUriHandler.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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

    val hasCustomBg = card.useCustomArtwork && card.localBackgroundFile.isNotBlank()
    val utilization = card.utilizationPercent.coerceIn(0.0, 100.0)
    val roundedUtil = utilization.roundToInt()

    var showValuationDialog by remember { mutableStateOf(false) }
    var showConfigDialog by remember { mutableStateOf(false) }
    var showEstimator by remember { mutableStateOf(false) }
    var showPrivacyWarning by remember { mutableStateOf(false) }

    // Zero-permission Photo Picker for optional custom card background
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) onSetCustomBackground(uri)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = if (style.isLiquidGlass && !style.isDark) Color(0xFFF3F8FF) else MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        scrimColor = Color(0xFF0A192F).copy(alpha = 0.48f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp)
                .testTag("card_detail_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Header: Bank, Exact Product Name, Verification Badge & Actions
            CardDetailHeader(
                card = card,
                spec = spec,
                verificationStatus = verificationStatus,
                onOpenOfficialTerms = {
                    val url = spec?.officialUrl.orEmpty()
                    if (url.isNotBlank()) runCatching { uriHandler.openUri(url) }
                },
                onOpenConfig = { showConfigDialog = true },
                onDismiss = onDismiss
            )

            // 2. Hero Card Artwork + Custom Photo Picker Actions
            VerifiedCardArtwork(
                card = card,
                spec = spec,
                showBalancesOnFace = false,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { showPrivacyWarning = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("pick_card_background_button")
                ) {
                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (hasCustomBg) "Change Photo" else "Custom Photo", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (hasCustomBg) {
                    FilledTonalButton(
                        onClick = onClearCustomBackground,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("restore_official_art_button")
                    ) {
                        Icon(Icons.Default.HideImage, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Restore Card Art", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            // 3. Key Metrics 2-Column Equal-Height Bento Row (Available Credit + Rewards & Valuation)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Left Panel: Available Credit & Utilization
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .lively3dBentoSurface(
                            fillBrush = Brush.linearGradient(style.heroGradient),
                            shape = RoundedCornerShape(24.dp),
                            borderBrush = Brush.linearGradient(
                                listOf(Color.White, style.heroBorder, style.heroBorder.copy(alpha = 0.7f))
                            )
                        )
                        .padding(14.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(style.heroInnerPillBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = style.heroInk, modifier = Modifier.size(15.dp))
                            }
                            Text(
                                text = "Available Credit",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = style.heroSubtleInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = CardWiseEngine.formatMoney(card.availableCredit, card.currency),
                                style = MaterialTheme.typography.titleLarge.asFinancialAmount(),
                                color = style.heroInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            LinearProgressIndicator(
                                progress = { (utilization / 100.0).toFloat() },
                                modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                                color = style.heroInk,
                                trackColor = style.heroInnerPillBg,
                                strokeCap = StrokeCap.Round
                            )
                        }
                        Text(
                            text = "$roundedUtil% used of ${CardWiseEngine.formatMoney(card.creditLimit, card.currency)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.heroSubtleInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Right Panel: Rewards Balance & Clickable Valuation Editor
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .lively3dBentoSurface(
                            fillBrush = Brush.linearGradient(listOf(style.rewardsBentoBg, style.rewardsBentoBg.copy(alpha = 0.92f))),
                            shape = RoundedCornerShape(24.dp)
                        )
                        .minimumInteractiveComponentSize()
                        .clickable { showValuationDialog = true }
                        .padding(14.dp)
                        .testTag("edit_valuation_panel")
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(
                                    modifier = Modifier.size(28.dp).clip(CircleShape).background(style.heroInnerPillBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Star, contentDescription = null, tint = style.rewardsBentoAccent, modifier = Modifier.size(15.dp))
                                }
                                Text(
                                    text = "Rewards",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.rewardsBentoInk
                                )
                            }
                            Icon(Icons.Default.Edit, contentDescription = "Edit valuation", tint = style.rewardsBentoAccent, modifier = Modifier.size(14.dp))
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(
                                text = rewardsBalanceText,
                                style = MaterialTheme.typography.titleLarge.asFinancialAmount(),
                                color = style.rewardsBentoInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(style.heroInnerPillBg)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "~${CardWiseEngine.formatMoney(rewardsValueUsd, card.currency)} (${GlobalCurrencyFormatter.formatMinorUnitValuation(effValuationCents, card.currency)})",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = style.rewardsBentoAccent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Text(
                            text = effValuationLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = style.rewardsBentoInk.copy(alpha = 0.78f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // 4. Statement, Billing Cycle, Annual Fee & Last Payment Panel
            StatementPaymentBentoPanel(card = card, spec = spec)

            // 5. Dynamic Earn Multipliers & Quick Reward Estimator
            EarnMultipliersSection(
                card = card,
                spec = spec,
                verificationStatus = verificationStatus,
                rewardCurrency = rewardCurrency,
                customRulesSummary = customRulesSummary,
                showEstimator = showEstimator,
                onToggleEstimator = { showEstimator = !showEstimator },
                onOpenConfig = { showConfigDialog = true }
            )

            // 6. Card Benefits, Credits, Lounge Access & Protections (Strictly Scoped to This Card)
            CardBenefitsAndProtectionsSection(
                card = card,
                spec = spec,
                cardBenefits = cardBenefits,
                onUpdateBenefitUsage = onUpdateBenefitUsage
            )

            // 7. Recent Card Activity + Expense Tracker Link
            RecentCardActivitySection(
                card = card,
                transactions = cardTransactions,
                onOpenCardTransactions = onOpenCardTransactions
            )

            // 8. Footer Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = onUploadStatement,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("detail_import_statement_button")
                ) {
                    Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Import", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { showConfigDialog = true },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("detail_product_rules_button")
                ) {
                    Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Rules", maxLines = 1)
                }
                Button(
                    onClick = onEdit,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("detail_edit_card_button")
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Edit Card", maxLines = 1)
                }
            }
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

    if (showPrivacyWarning) {
        CardArtworkPrivacyWarningDialog(
            sourceLabel = "photo gallery",
            onConfirm = {
                showPrivacyWarning = false
                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onDismiss = { showPrivacyWarning = false }
        )
    }
}

@Composable
private fun CardDetailHeader(
    card: CreditCard,
    spec: CardProductSpec?,
    verificationStatus: CardVerificationStatus,
    onOpenOfficialTerms: () -> Unit,
    onOpenConfig: () -> Unit,
    onDismiss: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                    text = spec?.productName ?: card.cardName,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onOpenConfig,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("detail_header_config_button")
                ) {
                    Icon(Icons.Default.Tune, contentDescription = "Configure card product rules")
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("detail_close_button")
                ) {
                    Box(
                        modifier = Modifier.size(34.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close card details", modifier = Modifier.size(18.dp))
                    }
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
                CardVerificationStatus.USER_CUSTOMIZED -> "Custom Config"
                CardVerificationStatus.NOT_VERIFIED -> "Not Verified"
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = badgeColor.copy(alpha = 0.14f)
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
                        fontWeight = FontWeight.Bold,
                        color = badgeColor
                    )
                }
            }

            if (spec != null && spec.officialUrl.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenOfficialTerms)
                        .testTag("official_terms_link")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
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
}

@Composable
private fun StatementPaymentBentoPanel(card: CreditCard, spec: CardProductSpec?) {
    val style = LocalCardWiseVisualStyle.current
    val lastPaymentLabel = if (card.lastPaymentAmount > 0.0) {
        "${CardWiseEngine.formatMoney(card.lastPaymentAmount, card.currency)} • ${card.lastPaymentDate.ifBlank { "Recent" }}"
    } else {
        "None recorded"
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .lively3dBentoSurface(
                fillBrush = Brush.linearGradient(listOf(style.spendingBentoBg, style.spendingBentoBg.copy(alpha = 0.92f))),
                shape = RoundedCornerShape(24.dp)
            )
            .padding(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                    Box(
                        modifier = Modifier.size(30.dp).clip(CircleShape).background(style.heroInnerPillBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.CalendarToday, contentDescription = null, tint = style.spendingBentoAccent, modifier = Modifier.size(16.dp))
                    }
                    Text(
                        text = "Statement & Payment",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = style.spendingBentoInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusPill(label = card.paymentStatus.replace("_", " "), color = style.spendingBentoAccent)
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(style.heroInnerPillBg)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    BentoStatCol("Statement Bal", CardWiseEngine.formatMoney(card.statementBalance, card.currency), style.spendingBentoInk)
                }
                Box(modifier = Modifier.weight(1f)) {
                    BentoStatCol("Min Due", CardWiseEngine.formatMoney(card.minimumPaymentDue, card.currency), style.spendingBentoInk)
                }
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                    BentoStatCol("Due Date", card.paymentDueDate.ifBlank { "—" }, style.spendingBentoAccent, isDateOrCode = true)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DetailInfoTile("Annual Fee", CardWiseEngine.formatMoney(card.annualFee, card.currency), style, Modifier.weight(1f).fillMaxHeight())
                    DetailInfoTile("Billing Cycle", "Close ${card.statementClosingDay} • Due ${card.paymentDueDay}", style, Modifier.weight(1f).fillMaxHeight())
                }
                Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DetailInfoTile("Last Payment", lastPaymentLabel, style, Modifier.weight(1f).fillMaxHeight())
                    DetailInfoTile("Card Number", "${card.network} •••• ${card.lastFourDigits}", style, Modifier.weight(1f).fillMaxHeight())
                }
                Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DetailInfoTile("Cardholder", card.cardholderName.ifBlank { "Owner" }, style, Modifier.weight(1f).fillMaxHeight())
                    DetailInfoTile("Terms Source", spec?.sourceName ?: card.dataSource, style, Modifier.weight(1f).fillMaxHeight())
                }
                Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DetailInfoTile(
                        "Country & Currency",
                        "${CountryCurrencyCatalog.findCountry(card.countryCode).name} (${card.currency})",
                        style,
                        Modifier.weight(1f).fillMaxHeight()
                    )
                    DetailInfoTile(
                        "Foreign Tx Fee",
                        if (card.noForeignTransactionFee || card.foreignTransactionFeePercent == 0.0) "0% (No FX Fee)" else "${card.foreignTransactionFeePercent}% FX Fee",
                        style,
                        Modifier.weight(1f).fillMaxHeight()
                    )
                }
            }
        }
    }
}

@Composable
private fun EarnMultipliersSection(
    card: CreditCard,
    spec: CardProductSpec?,
    verificationStatus: CardVerificationStatus,
    rewardCurrency: RewardCurrency,
    customRulesSummary: String?,
    showEstimator: Boolean,
    onToggleEstimator: () -> Unit,
    onOpenConfig: () -> Unit
) {
    val isCashback = rewardCurrency.isCashback

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .livelyCardSurface(shape = RoundedCornerShape(24.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Earn Multipliers & Portal Rules",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Currency: ${rewardCurrency.name.lowercase().replaceFirstChar { it.uppercase() }} • ${card.rewardProgram.ifBlank { "Rewards" }}",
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
                    text = "Product terms could not be verified automatically. Tap Configure to review or customize multipliers and annual fee.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        if (spec != null && !card.isUserCustomized) {
            spec.earnRules.forEach { rule ->
                ProductEarnRuleRow(rule = rule, currencyCode = card.currency)
            }
        } else {
            val fmt = { rate: Double -> RewardCalculationEngine.formatRate(rate, isCashback) }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MultiplierBadge(Icons.Default.Restaurant, "Dining", fmt(card.diningRate), Color(0xFFFFE4D6), Color(0xFFEA580C), Modifier.weight(1f))
                    MultiplierBadge(Icons.Default.LocalGroceryStore, "Grocery", fmt(card.groceryRate), Color(0xFFDCFCE7), Color(0xFF15803D), Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MultiplierBadge(Icons.Default.Flight, "Travel", fmt(card.travelRate), Color(0xFFDBEAFE), Color(0xFF1D4ED8), Modifier.weight(1f))
                    MultiplierBadge(Icons.Default.LocalGasStation, "Gas", fmt(card.gasRate), Color(0xFFFEF3C7), Color(0xFFB45309), Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MultiplierBadge(Icons.Default.ShoppingBag, "Shopping", fmt(card.shoppingRate), Color(0xFFF3E8FF), Color(0xFF7E22CE), Modifier.weight(1f))
                    MultiplierBadge(Icons.Default.Payments, "Base", fmt(card.baseRewardRate), MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant, Modifier.weight(1f))
                }
            }
            if (!customRulesSummary.isNullOrBlank()) {
                Text(
                    text = "Custom Rule Notes: $customRulesSummary",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        AnimatedVisibility(visible = showEstimator) {
            QuickRewardEstimatorBox(card = card)
        }
    }
}

@Composable
private fun ProductEarnRuleRow(rule: RewardEarnRule, currencyCode: String) {
    val rateBg = when {
        rule.rate >= 5.0 -> Color(0xFFDBEAFE)
        rule.rate >= 3.0 -> Color(0xFFDCFCE7)
        rule.rate >= 2.0 -> Color(0xFFFFEDD5)
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val rateInk = when {
        rule.rate >= 5.0 -> Color(0xFF1D4ED8)
        rule.rate >= 3.0 -> Color(0xFF15803D)
        rule.rate >= 2.0 -> Color(0xFFC2410C)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(rateBg)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = rule.formattedRate(),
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
private fun QuickRewardEstimatorBox(card: CreditCard) {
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
            .padding(top = 6.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f))
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f), RoundedCornerShape(16.dp))
            .padding(12.dp)
            .testTag("quick_reward_estimator"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Quick Reward Estimator (Amount × Applicable Rate)",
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
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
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
                calc.eligibilityNote?.let { note ->
                    Text(text = note, style = MaterialTheme.typography.bodySmall, color = AmberBright)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CardBenefitsAndProtectionsSection(
    card: CreditCard,
    spec: CardProductSpec?,
    cardBenefits: List<CardBenefit>,
    onUpdateBenefitUsage: (String, Double) -> Unit
) {
    val nonTrackablePerks = remember(spec) { spec?.benefits?.filter { !it.isTrackableCredit }.orEmpty() }
    val hasLounge = spec?.loungeAccess?.isNotBlank() == true
    val hasWelcome = spec?.welcomeBonusSummary?.isNotBlank() == true
    val hasProtections = spec?.protections?.isNotEmpty() == true

    if (cardBenefits.isEmpty() && nonTrackablePerks.isEmpty() && !hasLounge && !hasWelcome && !hasProtections) return

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .livelyCardSurface(shape = RoundedCornerShape(24.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Default.CardGiftcard, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            Text(
                text = "Card Benefits, Credits & Protections",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }

        if (hasWelcome && spec != null) {
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)) {
                Text(
                    text = "Welcome Bonus: ${spec.welcomeBonusSummary}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.fillMaxWidth().padding(10.dp)
                )
            }
        }

        cardBenefits.forEach { ben ->
            val pct = if (ben.totalValue > 0.0) (ben.usedValue / ben.totalValue).toFloat().coerceIn(0f, 1f) else 0f
            val isFullyUsed = ben.remainingValue <= 0.01
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f))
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
                    progress = { pct },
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

        nonTrackablePerks.forEach { perk ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.30f))
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(16.dp))
                Column {
                    Text("${perk.name} (${perk.frequencyLabel})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Text(perk.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        if (hasLounge && spec != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(CobaltSecondary.copy(alpha = 0.10f))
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
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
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
private fun RecentCardActivitySection(
    card: CreditCard,
    transactions: List<CardTransaction>,
    onOpenCardTransactions: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .livelyCardSurface(shape = RoundedCornerShape(24.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text("Recent Card Activity", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            TextButton(
                onClick = onOpenCardTransactions,
                modifier = Modifier.minimumInteractiveComponentSize().testTag("view_card_transactions_button")
            ) {
                Text("View All")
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.36f))
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tx.merchant.ifBlank { tx.originalDescription.ifBlank { "Transaction" } },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${tx.transactionDate} • ${CardCategories.displayLabel(tx.category)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = (if (isCredit) "-" else "") + CardWiseEngine.formatMoney(tx.amount, card.currency),
                        style = MaterialTheme.typography.labelLarge.asFinancialAmount(),
                        color = if (isCredit) EmeraldPrimary else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun BentoStatCol(label: String, value: String, ink: Color, isDateOrCode: Boolean = false) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = ink.copy(alpha = 0.72f))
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
private fun DetailInfoTile(
    label: String,
    value: String,
    style: com.example.ui.theme.CardWiseVisualStyle,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(style.heroInnerPillBg)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = style.spendingBentoInk.copy(alpha = 0.68f), maxLines = 1)
        Text(text = value, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.spendingBentoInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun MultiplierBadge(
    icon: ImageVector,
    label: String,
    rateText: String,
    bgColor: Color,
    inkColor: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(imageVector = icon, contentDescription = null, tint = inkColor, modifier = Modifier.size(15.dp))
            Text(text = label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = inkColor, maxLines = 1)
        }
        Text(text = rateText, style = MaterialTheme.typography.labelMedium.asFinancialAmount(), color = inkColor, maxLines = 1)
    }
}
