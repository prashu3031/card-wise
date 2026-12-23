package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ai.CardWebMetadata
import com.example.data.CardArtworkImageProcessor
import com.example.domain.CardArtworkCropConfig
import com.example.domain.CardArtworkMode
import com.example.domain.CardWiseEngine
import com.example.domain.CountryCurrencyCatalog
import com.example.domain.RewardCalculationEngine
import com.example.domain.RewardCurrency
import java.io.File
import com.example.model.CardTransactionTypes
import com.example.model.CreditCard
import com.example.model.StatementSummaryEdits
import com.example.ui.components.CardArtworkCropEditorDialog
import com.example.ui.components.CardArtworkPrivacyWarningDialog
import com.example.ui.components.CardWiseFilterPill
import com.example.ui.components.CreditCard3DCarousel
import com.example.ui.components.DemoModeBanner
import com.example.ui.components.EmptyPortfolioCard
import com.example.ui.components.SecurityNoticeFooter
import com.example.ui.theme.AnimatedModalBody
import com.example.ui.theme.CardWiseMotion
import com.example.ui.theme.GlassMaterialTier
import com.example.ui.theme.LocalCardWiseVisualStyle
import com.example.ui.theme.StaggeredSectionEntrance
import com.example.ui.theme.livelyCardSurface
import com.example.ui.theme.livelyInnerGlassSurface
import com.example.ui.theme.rememberPrefersReducedMotion
import com.example.viewmodel.CardWiseUiState
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun CardsScreen(
    uiState: CardWiseUiState,
    selectedCardId: String? = null,
    onSelectCard: (String) -> Unit = {},
    onSaveCard: (CreditCard, Boolean) -> Unit,
    onDeleteCard: (String) -> Unit,
    onAnalyzeStatement: (String, String, ByteArray) -> Unit,
    onToggleDraftTx: (Int) -> Unit,
    onConfirmStatementImport: (CreditCard, Boolean, StatementSummaryEdits) -> Unit,
    onConfirmNewCardImport: (CreditCard) -> Unit,
    onStatementReadError: (String) -> Unit,
    onDismissStatementDraft: () -> Unit,
    onSyncCardMetadata: () -> Unit,
    onLookupCardMetadata: (String, String, (CardWebMetadata) -> Unit) -> Unit,
    onUpdateBenefitUsage: (String, Double) -> Unit = { _, _ -> },
    onUpdateValuation: (CreditCard, Double, String) -> Unit = { _, _, _ -> },
    onSaveProductOverride: (
        CreditCard,
        Double,
        String,
        RewardCurrency,
        Double,
        Double,
        Double,
        Double,
        Double,
        Double,
        Double,
        String,
        String
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
    onResetProductDefaults: (CreditCard) -> Unit = {},
    onSetCustomBackground: (CreditCard, Uri) -> Unit = { _, _ -> },
    onSaveCustomArtwork: (CreditCard, Uri, CardArtworkCropConfig, File?, (Boolean) -> Unit) -> Unit = { card, uri, _, _, cb ->
        onSetCustomBackground(card, uri)
        cb(true)
    },
    onSetArtworkMode: (CreditCard, CardArtworkMode) -> Unit = { _, _ -> },
    onSetArtworkVariant: (CreditCard, String) -> Unit = { _, _ -> },
    onClearCustomBackground: (CreditCard) -> Unit = {},
    onOpenCardTransactions: (String) -> Unit = {},
    onOpenBills: () -> Unit = {},
    onOpenSmartWallet: () -> Unit = {},
    onOpenTravelWallet: () -> Unit = {},
    onRecordPayment: (CreditCard, Double, String, String) -> Unit = { _, _, _, _ -> },
    getCustomRulesSummary: (String) -> String? = { null },
    onSwitchMode: (Boolean) -> Unit,
    listState: LazyListState = rememberLazyListState()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedBankFilter by remember { mutableStateOf("ALL") }
    var selectedCountryFilter by remember { mutableStateOf("ALL") }
    var showAddEditDialog by remember { mutableStateOf(false) }
    var editingCard by remember { mutableStateOf<CreditCard?>(null) }
    var statementTargetCard by remember { mutableStateOf<CreditCard?>(null) }

    var activeSectionKey by rememberSaveable { mutableStateOf(CardModuleSection.OVERVIEW.name) }
    val activeSection = remember(activeSectionKey) {
        runCatching { CardModuleSection.valueOf(activeSectionKey) }.getOrDefault(CardModuleSection.OVERVIEW)
    }
    var showValuationDialog by remember { mutableStateOf(false) }
    var showConfigDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    fun navigateToSection(section: CardModuleSection) {
        activeSectionKey = section.name
    }

    // Intercept system back button when inside a card module sub-screen
    BackHandler(enabled = activeSection != CardModuleSection.OVERVIEW) {
        navigateToSection(CardModuleSection.OVERVIEW)
    }

    // Zero-permission Storage Access Framework document picker for PDF & CSV statements
    val statementPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
                var fileName = "statement"
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (cursor.moveToFirst() && idx >= 0) {
                        fileName = cursor.getString(idx) ?: "statement"
                    }
                }
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                if (bytes != null && bytes.isNotEmpty()) {
                    onAnalyzeStatement(fileName, mime, bytes)
                } else {
                    onStatementReadError("The selected file appears to be empty.")
                }
            } catch (e: Exception) {
                onStatementReadError("Could not read statement file: ${e.localizedMessage ?: "Permission or format error"}")
            }
        }
    }

    val cards = uiState.portfolio.cards
    val countries = remember(cards) {
        listOf("ALL") + cards.map { CountryCurrencyCatalog.normalizeCountryCode(it.countryCode) }.distinct().sorted()
    }
    val banks = remember(cards, selectedCountryFilter) {
        val scoped = cards.filter {
            selectedCountryFilter == "ALL" || CountryCurrencyCatalog.normalizeCountryCode(it.countryCode) == selectedCountryFilter
        }
        listOf("ALL") + scoped.map { it.bankName }.distinct().sorted()
    }
    val filteredCards = remember(cards, selectedBankFilter, selectedCountryFilter) {
        cards.filter { card ->
            val countryOk = selectedCountryFilter == "ALL" || CountryCurrencyCatalog.normalizeCountryCode(card.countryCode) == selectedCountryFilter
            val bankOk = selectedBankFilter == "ALL" || card.bankName == selectedBankFilter
            countryOk && bankOk
        }
    }

    val activeCard = remember(filteredCards, selectedCardId) {
        filteredCards.firstOrNull { it.id == selectedCardId } ?: filteredCards.firstOrNull()
    }
    val activeIndex = remember(filteredCards, activeCard) {
        if (activeCard == null) 0 else filteredCards.indexOfFirst { it.id == activeCard.id }.coerceAtLeast(0)
    }

    LaunchedEffect(activeCard?.id) {
        if (activeCard != null && activeCard.id != selectedCardId) {
            onSelectCard(activeCard.id)
        }
        if (activeCard == null && activeSection != CardModuleSection.OVERVIEW) {
            navigateToSection(CardModuleSection.OVERVIEW)
        }
    }

    var pendingArtworkSource by remember { mutableStateOf<String?>(null) } // "GALLERY" or "CAMERA"
    var pendingCropUri by remember { mutableStateOf<Uri?>(null) }
    var pendingTempCameraFile by remember { mutableStateOf<File?>(null) }
    var isSavingArtwork by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null && activeCard != null) {
            pendingTempCameraFile = null
            pendingCropUri = uri
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success: Boolean ->
        val tempFile = pendingTempCameraFile
        if (success && tempFile != null && tempFile.exists() && activeCard != null) {
            pendingCropUri = Uri.fromFile(tempFile)
        } else {
            CardArtworkImageProcessor.cleanupTempCapture(tempFile)
            pendingTempCameraFile = null
        }
    }

    val style = LocalCardWiseVisualStyle.current
    val reducedMotion = rememberPrefersReducedMotion()
    var previousCardIndex by remember { mutableIntStateOf(activeIndex) }
    var cardSwitchForward by remember { mutableStateOf(true) }
    LaunchedEffect(activeIndex) {
        if (activeIndex != previousCardIndex) {
            cardSwitchForward = activeIndex > previousCardIndex
            previousCardIndex = activeIndex
        }
    }
    val carouselState = rememberLazyListState()
    var programmaticTargetId by remember { mutableStateOf<String?>(null) }

    val currentFilteredCards by rememberUpdatedState(filteredCards)
    val currentActiveCardId by rememberUpdatedState(activeCard?.id)
    val currentOnSelectCard by rememberUpdatedState(onSelectCard)

    suspend fun scrollToCard(idx: Int, cardId: String) {
        if (idx !in currentFilteredCards.indices) return
        programmaticTargetId = cardId
        try {
            carouselState.animateScrollToItem(idx)
        } finally {
            if (programmaticTargetId == cardId) {
                programmaticTargetId = null
            }
        }
    }

    LaunchedEffect(selectedBankFilter, filteredCards.size) {
        val target = activeCard ?: return@LaunchedEffect
        val idx = filteredCards.indexOfFirst { it.id == target.id }
        if (idx >= 0) {
            val isAlreadyVisible = carouselState.layoutInfo.visibleItemsInfo.any { it.index == idx }
            if (!isAlreadyVisible) {
                scrollToCard(idx, target.id)
            }
        }
    }

    LaunchedEffect(carouselState) {
        snapshotFlow {
            val layoutInfo = carouselState.layoutInfo
            val cardsList = currentFilteredCards
            if (cardsList.isEmpty()) {
                null
            } else {
                val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
                val closest = layoutInfo.visibleItemsInfo
                    .filter { it.index in cardsList.indices }
                    .minByOrNull { abs((it.offset + it.size / 2) - viewportCenter) }
                Triple(carouselState.isScrollInProgress, closest?.index, cardsList)
            }
        }
            .distinctUntilChanged()
            .filter { info -> info != null && !info.first && programmaticTargetId == null }
            .collect { info ->
                val idx = info?.second ?: return@collect
                val cardsList = info.third
                val targetCard = cardsList.getOrNull(idx) ?: return@collect
                if (targetCard.id != currentActiveCardId) {
                    currentOnSelectCard(targetCard.id)
                }
            }
    }

    // Derived data for the selected card across overview and module screens
    val activeSpec = remember(activeCard) { activeCard?.let { RewardCalculationEngine.resolveProductSpec(it) } }
    val activeVerification = remember(activeCard, activeSpec) {
        activeCard?.let { RewardCalculationEngine.resolveVerificationStatus(it, activeSpec) }
    }
    val activeRewardCurrency = remember(activeCard, activeSpec) {
        activeCard?.let { RewardCalculationEngine.resolveRewardCurrency(it, activeSpec) } ?: RewardCurrency.POINTS
    }
    val activeValCents = remember(activeCard, activeSpec) {
        activeCard?.let { RewardCalculationEngine.effectiveValuationCents(it, activeSpec) } ?: 1.0
    }
    val activeValLabel = remember(activeCard, activeSpec) {
        activeCard?.let { RewardCalculationEngine.effectiveValuationLabel(it, activeSpec) }.orEmpty()
    }
    val activeRewardsBalanceText = remember(activeCard, activeSpec) {
        activeCard?.let { RewardCalculationEngine.formatRewardBalance(it, activeSpec) } ?: "0 pts"
    }
    val activeRewardsValueUsd = remember(activeCard, activeSpec) {
        activeCard?.let { RewardCalculationEngine.estimatedRewardsValueUsd(it, activeSpec) } ?: 0.0
    }
    val activeBenefits = remember(uiState.portfolio.benefits, activeCard?.id) {
        uiState.portfolio.benefits.filter { it.cardId == activeCard?.id }
    }
    val activeTransactions = remember(uiState.portfolio.transactions, activeCard?.id) {
        uiState.portfolio.transactions
            .filter { !it.deletedAudit && it.cardId == activeCard?.id }
            .sortedByDescending { it.transactionDate }
    }
    val activePayments = remember(uiState.portfolio.payments, activeCard?.id) {
        uiState.portfolio.payments
            .filter { it.cardId == activeCard?.id }
            .sortedByDescending { it.paymentDate }
    }
    val activePaymentTransactions = remember(activeTransactions) {
        activeTransactions.filter { CardTransactionTypes.isPayment(it.transactionType) }
    }

    Box(modifier = Modifier.fillMaxSize().testTag("cards_screen")) {
        AnimatedContent(
            targetState = activeSection,
            transitionSpec = {
                CardWiseMotion.pageSlideTransform(
                    isForward = targetState != CardModuleSection.OVERVIEW,
                    reducedMotion = reducedMotion
                )
            },
            label = "cards_module_transition"
        ) { section ->
            if (section == CardModuleSection.OVERVIEW || activeCard == null || activeVerification == null) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 108.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (uiState.isDemoMode) {
                        item(key = "cards_demo_banner") {
                            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                DemoModeBanner(isDemoMode = true, onSwitchMode = { onSwitchMode(false) })
                            }
                        }
                    }

                    // Compact Issuer Filter Strip + Import Icon Button tightly paired with the Card Carousel
                    item(key = "wallet_filters_and_carousel") {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            if (countries.size > 2 && cards.isNotEmpty()) {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    items(countries, key = { "region_$it" }) { country ->
                                        val label = if (country == "ALL") {
                                            "All Regions"
                                        } else {
                                            "${CountryCurrencyCatalog.findCountry(country).badgeText} • $country"
                                        }
                                        CardWiseFilterPill(
                                            label = label,
                                            selected = selectedCountryFilter == country,
                                            onClick = {
                                                selectedCountryFilter = country
                                                selectedBankFilter = "ALL"
                                            },
                                            chipHeight = 36.dp,
                                            horizontalPadding = 11.dp,
                                            minVisualWidth = 48.dp,
                                            useGradientGlass = true
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 10.dp)
                                    .testTag("cards_issuer_filter_row"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                if (cards.isNotEmpty() && banks.size > 1) {
                                    LazyRow(
                                        modifier = Modifier.weight(1f),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        contentPadding = PaddingValues(end = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        items(banks, key = { "issuer_$it" }) { bank ->
                                            val displayLabel = when {
                                                bank == "ALL" -> "All"
                                                bank.equals("American Express", ignoreCase = true) -> "Amex"
                                                bank.equals("Bank of America", ignoreCase = true) -> "BofA"
                                                else -> bank
                                            }
                                            CardWiseFilterPill(
                                                label = displayLabel,
                                                selected = selectedBankFilter == bank,
                                                onClick = { selectedBankFilter = bank },
                                                chipHeight = 36.dp,
                                                horizontalPadding = 10.dp,
                                                minVisualWidth = 48.dp,
                                                useGradientGlass = true,
                                                modifier = Modifier.testTag(
                                                    "issuer_filter_${bank.lowercase().replace(" ", "_")}"
                                                )
                                            )
                                        }
                                    }
                                } else {
                                    Spacer(modifier = Modifier.weight(1f))
                                }

                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable(enabled = !uiState.isExtractingStatement) {
                                            statementTargetCard = activeCard
                                            statementPicker.launch(arrayOf("*/*"))
                                        }
                                        .testTag("upload_statement_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .livelyInnerGlassSurface(
                                                shape = RoundedCornerShape(11.dp),
                                                tintColor = if (style.isDark) {
                                                    androidx.compose.ui.graphics.Color(0x991E293B)
                                                } else {
                                                    androidx.compose.ui.graphics.Color.White.copy(alpha = 0.72f)
                                                },
                                                accentColor = MaterialTheme.colorScheme.primary,
                                                tier = GlassMaterialTier.FROSTED_GLASS
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (uiState.isExtractingStatement) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Default.UploadFile,
                                                contentDescription = "Import statement (PDF or CSV)",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            AnimatedVisibility(
                                visible = uiState.statementError != null,
                                enter = CardWiseMotion.accordionEnter(reducedMotion),
                                exit = CardWiseMotion.accordionExit(reducedMotion)
                            ) {
                                val errorMsg = uiState.statementError ?: ""
                                Card(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = errorMsg,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextButton(onClick = onDismissStatementDraft) { Text("Dismiss") }
                                    }
                                }
                            }

                            if (filteredCards.isNotEmpty()) {
                                // 3D HORIZONTAL CREDIT CARD WALLET CAROUSEL (~16-20dp visual gap below filter pills)
                                CreditCard3DCarousel(
                                    cards = filteredCards,
                                    activeCardId = activeCard?.id,
                                    carouselState = carouselState,
                                    carouselTag = "horizontal_card_carousel",
                                    onCardClick = { idx, card ->
                                        onSelectCard(card.id)
                                        scope.launch { scrollToCard(idx, card.id) }
                                    },
                                    onSelectIndex = { targetIdx ->
                                        if (targetIdx in filteredCards.indices) {
                                            val target = filteredCards[targetIdx]
                                            onSelectCard(target.id)
                                            scope.launch { scrollToCard(targetIdx, target.id) }
                                        }
                                    },
                                    trailingContent = { cardWidth ->
                                        item(key = "add_new_card_tile") {
                                            AddNewCardCarouselTile(
                                                cardWidth = cardWidth,
                                                onClick = {
                                                    editingCard = null
                                                    showAddEditDialog = true
                                                }
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }

                    if (filteredCards.isEmpty()) {
                        item(key = "empty_portfolio_card") {
                            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                EmptyPortfolioCard(
                                    title = "No Credit Cards Yet",
                                    message = "Tap Add Credit Card to add your first card, or Import PDF/CSV to extract details from a statement.",
                                    actionText = "Add Credit Card",
                                    onAction = {
                                        editingCard = null
                                        showAddEditDialog = true
                                    },
                                    secondaryActionText = "Import PDF/CSV",
                                    onSecondaryAction = {
                                        statementTargetCard = null
                                        statementPicker.launch(arrayOf("*/*"))
                                    }
                                )
                            }
                        }
                    } else {

                        // COMPACT MODULAR CARD OVERVIEW: 4-Metric Financial Overview + 3x2 Card Hub Shortcuts + Recent Activity
                        if (activeCard != null) {
                            val currentCard = activeCard
                            val spec = activeSpec
                            val verification = activeVerification ?: return@LazyColumn
                            val groupedRules = RewardCalculationEngine.groupEarnRulesForDisplay(currentCard, spec)
                            val benefitsTotalCount = activeBenefits.size +
                                (spec?.benefits?.count { !it.isTrackableCredit } ?: 0) +
                                (spec?.protections?.size ?: 0) +
                                (if (spec?.loungeAccess?.isNotBlank() == true) 1 else 0)
                            val earnRulesCount = groupedRules.bonusRules.size + 1
                            val daysToDue = CardWiseEngine.daysUntil(currentCard.paymentDueDate)
                            val paymentUrgent = currentCard.paymentStatus != "PAID" &&
                                (currentCard.paymentStatus == "OVERDUE" || (daysToDue != null && daysToDue <= 5L))
                            val paymentHint = when {
                                currentCard.paymentStatus == "PAID" -> "Paid"
                                currentCard.paymentStatus == "OVERDUE" -> "Overdue"
                                daysToDue == 0L -> "Due today"
                                daysToDue != null && daysToDue > 0L -> "In ${daysToDue}d"
                                else -> currentCard.paymentDueDate.ifBlank { "No due date" }
                            }

                            item(key = "selected_card_overview_header") {
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 16.dp)
                                        .testTag("selected_card_details_${currentCard.id}")
                                ) {
                                    AnimatedContent(
                                        targetState = currentCard,
                                        contentKey = { it.id },
                                        transitionSpec = {
                                            CardWiseMotion.cardDetailsTransform(
                                                isForward = cardSwitchForward,
                                                reducedMotion = reducedMotion
                                            )
                                        },
                                        label = "selected_card_details_anim"
                                    ) { animatedCard ->
                                        val animSpec = remember(animatedCard) { RewardCalculationEngine.resolveProductSpec(animatedCard) }
                                        val animVer = remember(animatedCard, animSpec) { RewardCalculationEngine.resolveVerificationStatus(animatedCard, animSpec) }
                                        val animBal = remember(animatedCard, animSpec) { RewardCalculationEngine.formatRewardBalance(animatedCard, animSpec) }
                                        val animVal = remember(animatedCard, animSpec) { RewardCalculationEngine.estimatedRewardsValueUsd(animatedCard, animSpec) }
                                        CompactCardOverviewHeader(
                                            card = animatedCard,
                                            spec = animSpec,
                                            verificationStatus = animVer,
                                            rewardsBalanceText = animBal,
                                            rewardsValueUsd = animVal
                                        )
                                    }
                                }
                            }

                            item(key = "selected_card_shortcuts_grid") {
                                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                    StaggeredSectionEntrance(index = 1) {
                                        CardShortcutsGrid(
                                            rewardsHint = "~${CardWiseEngine.formatMoney(activeRewardsValueUsd, currentCard.currency)}",
                                            benefitsCount = benefitsTotalCount,
                                            earnRulesCount = earnRulesCount,
                                            transactionsCount = activeTransactions.size,
                                            paymentHint = paymentHint,
                                            paymentUrgent = paymentUrgent,
                                            networkHint = "${currentCard.network} ••${currentCard.lastFourDigits}",
                                            onOpenSection = { target -> navigateToSection(target) }
                                        )
                                    }
                                }
                            }

                            item(key = "selected_card_recent_activity") {
                                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                    StaggeredSectionEntrance(index = 2) {
                                        CardOverviewRecentActivity(
                                            card = currentCard,
                                            transactions = activeTransactions,
                                            onViewAll = { navigateToSection(CardModuleSection.TRANSACTIONS) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Compact Card Tools row preserving Smart Wallet Recommender & Travel Wallet access
                    item(key = "cards_tools_row") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .testTag("cards_tools_row"),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .livelyCardSurface(shape = RoundedCornerShape(16.dp), borderWidth = 1.dp)
                                    .clickable(onClick = onOpenSmartWallet)
                                    .padding(horizontal = 12.dp, vertical = 11.dp)
                                    .testTag("cards_open_smart_wallet"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AccountBalanceWallet,
                                    contentDescription = "Smart Wallet Recommender",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Smart Wallet",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .livelyCardSurface(shape = RoundedCornerShape(16.dp), borderWidth = 1.dp)
                                    .clickable(onClick = onOpenTravelWallet)
                                    .padding(horizontal = 12.dp, vertical = 11.dp)
                                    .testTag("cards_open_travel_wallet"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FlightTakeoff,
                                    contentDescription = "Travel Wallet and FX Converter",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Travel & FX",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    item {
                        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                            SecurityNoticeFooter()
                        }
                    }
                }
            } else {
                when (section) {
                    CardModuleSection.REWARDS -> CardRewardsScreen(
                        card = activeCard,
                        spec = activeSpec,
                        rewardCurrency = activeRewardCurrency,
                        rewardsBalanceText = activeRewardsBalanceText,
                        rewardsValueUsd = activeRewardsValueUsd,
                        effValuationCents = activeValCents,
                        effValuationLabel = activeValLabel,
                        cardTransactions = activeTransactions,
                        onEditValuation = { showValuationDialog = true },
                        onBack = { navigateToSection(CardModuleSection.OVERVIEW) }
                    )

                    CardModuleSection.BENEFITS -> CardBenefitsScreen(
                        card = activeCard,
                        spec = activeSpec,
                        verificationStatus = activeVerification,
                        cardBenefits = activeBenefits,
                        onUpdateBenefitUsage = onUpdateBenefitUsage,
                        onBack = { navigateToSection(CardModuleSection.OVERVIEW) }
                    )

                    CardModuleSection.EARN_RATES -> CardEarnRatesScreen(
                        card = activeCard,
                        spec = activeSpec,
                        verificationStatus = activeVerification,
                        rewardCurrency = activeRewardCurrency,
                        customRulesSummary = getCustomRulesSummary(activeCard.id),
                        cardTransactions = activeTransactions,
                        onOpenConfig = { showConfigDialog = true },
                        onBack = { navigateToSection(CardModuleSection.OVERVIEW) }
                    )

                    CardModuleSection.TRANSACTIONS -> CardTransactionsScreen(
                        card = activeCard,
                        spec = activeSpec,
                        cardTransactions = activeTransactions,
                        onUploadStatement = {
                            statementTargetCard = activeCard
                            statementPicker.launch(arrayOf("*/*"))
                        },
                        onBack = { navigateToSection(CardModuleSection.OVERVIEW) }
                    )

                    CardModuleSection.PAYMENTS -> CardPaymentsScreen(
                        card = activeCard,
                        spec = activeSpec,
                        payments = activePayments,
                        paymentTransactions = activePaymentTransactions,
                        onUploadStatement = {
                            statementTargetCard = activeCard
                            statementPicker.launch(arrayOf("*/*"))
                        },
                        onRecordPayment = { amount, type, ref ->
                            onRecordPayment(activeCard, amount, type, ref)
                        },
                        onOpenBills = onOpenBills,
                        onBack = { navigateToSection(CardModuleSection.OVERVIEW) }
                    )

                    CardModuleSection.CARD_DETAILS -> CardDetailsModuleScreen(
                        card = activeCard,
                        spec = activeSpec,
                        verificationStatus = activeVerification,
                        onSelectArtworkMode = { mode -> onSetArtworkMode(activeCard, mode) },
                        onSelectArtworkVariant = { variantId -> onSetArtworkVariant(activeCard, variantId) },
                        onPickCustomPhoto = { pendingArtworkSource = "GALLERY" },
                        onRequestCameraCapture = { pendingArtworkSource = "CAMERA" },
                        onRestoreOfficialArt = { onClearCustomBackground(activeCard) },
                        onOpenConfig = { showConfigDialog = true },
                        onEditCard = {
                            editingCard = activeCard
                            showAddEditDialog = true
                        },
                        onRequestDelete = { showDeleteConfirmDialog = true },
                        onBack = { navigateToSection(CardModuleSection.OVERVIEW) }
                    )

                    CardModuleSection.OVERVIEW -> Unit
                }
            }
        }
    }

    if (showAddEditDialog) {
        AddEditCardDialog(
            initial = editingCard,
            defaultHolder = uiState.portfolio.profile.displayName,
            defaultCountryCode = uiState.portfolio.profile.homeCountryCode,
            defaultCurrency = uiState.portfolio.profile.effectiveDisplayCurrency,
            onLookupMetadata = onLookupCardMetadata,
            onDismiss = { showAddEditDialog = false },
            onSave = { card, isEdit ->
                onSaveCard(card, isEdit)
                if (isEdit && card.id.isNotBlank()) {
                    onSelectCard(card.id)
                }
                showAddEditDialog = false
            }
        )
    }

    if (showValuationDialog && activeCard != null) {
        CardValuationEditorDialog(
            card = activeCard,
            spec = activeSpec,
            onDismiss = { showValuationDialog = false },
            onSaveValuation = { cents, label ->
                onUpdateValuation(activeCard, cents, label)
                showValuationDialog = false
            }
        )
    }

    if (showConfigDialog && activeCard != null) {
        CardProductConfigDialog(
            card = activeCard,
            spec = activeSpec,
            initialCustomRulesSummary = getCustomRulesSummary(activeCard.id),
            onDismiss = { showConfigDialog = false },
            onSaveConfig = { fee, program, cur, base, dining, grocery, travel, gas, shopping, valCents, valLabel, rulesNote ->
                onSaveProductOverride(activeCard, fee, program, cur, base, dining, grocery, travel, gas, shopping, valCents, valLabel, rulesNote)
                showConfigDialog = false
            },
            onResetToVerifiedDefaults = {
                onResetProductDefaults(activeCard)
                showConfigDialog = false
            }
        )
    }

    if (showDeleteConfirmDialog && activeCard != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = { Text("Delete ${activeCard.cardName}?", fontWeight = FontWeight.Bold) },
            text = {
                AnimatedModalBody {
                    Text("This removes the card ending in ${activeCard.lastFourDigits} from your active wallet. Imported transactions remain archived unless cleared separately.")
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirmDialog = false
                        navigateToSection(CardModuleSection.OVERVIEW)
                        onDeleteCard(activeCard.id)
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

    uiState.statementDraft?.let { draft ->
        StatementReviewDialog(
            draft = draft,
            cards = cards,
            initialCard = statementTargetCard,
            defaultHolder = uiState.portfolio.profile.displayName,
            defaultCurrency = uiState.portfolio.profile.effectiveDisplayCurrency,
            defaultCountryCode = uiState.portfolio.profile.homeCountryCode,
            onToggleItem = onToggleDraftTx,
            onConfirmExisting = { target, applyBal, edits -> onConfirmStatementImport(target, applyBal, edits) },
            onConfirmNewCard = { newCard -> onConfirmNewCardImport(newCard) },
            onDismiss = onDismissStatementDraft
        )
    }

    if (pendingArtworkSource != null && activeCard != null) {
        val source = pendingArtworkSource!!
        CardArtworkPrivacyWarningDialog(
            sourceLabel = if (source == "CAMERA") "camera" else "photo gallery",
            onConfirm = {
                pendingArtworkSource = null
                if (source == "CAMERA") {
                    runCatching {
                        val target = CardArtworkImageProcessor.createCameraCaptureTarget(context)
                        pendingTempCameraFile = target.file
                        cameraLauncher.launch(target.contentUri)
                    }.onFailure { err ->
                        CardArtworkImageProcessor.cleanupTempCapture(pendingTempCameraFile)
                        pendingTempCameraFile = null
                        onStatementReadError("Could not launch camera: ${err.localizedMessage ?: "Unavailable"}")
                    }
                } else {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
            },
            onDismiss = { pendingArtworkSource = null }
        )
    }

    val cropUri = pendingCropUri
    if (cropUri != null && activeCard != null) {
        CardArtworkCropEditorDialog(
            card = activeCard,
            sourceUri = cropUri,
            isSaving = isSavingArtwork,
            onSave = { cropConfig ->
                isSavingArtwork = true
                val tempFile = pendingTempCameraFile
                onSaveCustomArtwork(activeCard, cropUri, cropConfig, tempFile) {
                    isSavingArtwork = false
                    pendingCropUri = null
                    pendingTempCameraFile = null
                }
            },
            onCancel = {
                CardArtworkImageProcessor.cleanupTempCapture(pendingTempCameraFile)
                pendingCropUri = null
                pendingTempCameraFile = null
            }
        )
    }
}

@Composable
private fun AddNewCardCarouselTile(
    cardWidth: Dp,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = Modifier
            .width(cardWidth)
            .aspectRatio(1.586f)
            .livelyCardSurface(shape = shape, borderWidth = 1.3.dp)
            .clickable(onClick = onClick)
            .padding(20.dp)
            .testTag("add_new_card_carousel_tile"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "Add New Card",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(26.dp)
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Add New Card",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "Add manually or auto-fill verified terms",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
