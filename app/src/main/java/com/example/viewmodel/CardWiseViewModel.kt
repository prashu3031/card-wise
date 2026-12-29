package com.example.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.CardWebMetadata
import com.example.ai.CardWebMetadataService
import com.example.ai.CardWiseAiService
import com.example.data.CardArtworkImageProcessor
import com.example.data.CardCustomConfig
import com.example.data.CardCustomizationStore
import com.example.data.CardWisePortfolioData
import com.example.data.CardWiseRepository
import com.example.data.DemoPortfolioFactory
import com.example.data.ExpenseReportExporter
import com.example.data.ForeignExchangeService
import com.example.data.StatementFileParser
import com.example.data.ThemePreferences
import com.example.domain.CardArtworkCropConfig
import com.example.domain.CardArtworkMode
import com.example.domain.CardProductCatalog
import com.example.domain.CardWiseEngine
import com.example.domain.CountryCurrencyCatalog
import com.example.domain.ExpenseIntelligenceEngine
import com.example.domain.ForeignExchangeEngine
import com.example.domain.FxSnapshot
import com.example.domain.GlobalCurrencyFormatter
import com.example.domain.RewardCalculationEngine
import com.example.domain.RewardCurrency
import com.example.model.AiChatMessage
import com.example.model.CardBenefit
import com.example.model.CardCategories
import com.example.model.CardOffer
import com.example.model.CardTransaction
import com.example.model.CardTransactionTypes
import com.example.model.CardWiseDestination
import com.example.model.CreditCard
import com.example.model.DashboardPortfolioFilter
import com.example.model.DetectedRecurringCandidate
import com.example.model.DuplicateTransactionPair
import com.example.model.ExpenseBudget
import com.example.model.ExpenseExportFormat
import com.example.model.ExpenseFilter
import com.example.model.ExpenseReportType
import com.example.model.ExpenseSubPage
import com.example.model.ExtractedStatementDraft
import com.example.model.FamilyMember
import com.example.model.MerchantRule
import com.example.model.PaymentRecord
import com.example.model.ReminderItem
import com.example.model.StatementSummaryEdits
import com.example.model.StatementUploadRecord
import com.example.model.SubscriptionItem
import com.example.model.TravelTrip
import com.example.model.UserProfile
import com.example.model.WelcomeBonus
import com.example.notifications.AlarmScheduleSummary
import com.example.notifications.PaymentReminderScheduler
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

private const val TAG = "CardWiseVM"

@Immutable
data class CardWiseUiState(
    val isLoading: Boolean = true,
    val isDemoMode: Boolean = false,
    val liveHasCards: Boolean = false,
    val currentDestination: CardWiseDestination = CardWiseDestination.OVERVIEW,
    val portfolio: CardWisePortfolioData = CardWisePortfolioData(),
    val errorMessage: String? = null,
    val snackbarMessage: String? = null,
    val aiMessages: List<AiChatMessage> = emptyList(),
    val isAiResponding: Boolean = false,
    val statementDraft: ExtractedStatementDraft? = null,
    val isExtractingStatement: Boolean = false,
    val statementError: String? = null,
    val isEnrichingCards: Boolean = false,
    val scheduledAlarmCount: Int = 0,
    val nextScheduledAlarmLabel: String? = null,
    val expenseSubPage: ExpenseSubPage = ExpenseSubPage.OVERVIEW,
    val expenseSubPageIsForward: Boolean = true,
    val expenseFilter: ExpenseFilter = ExpenseFilter(),
    val expenseAiReport: String = "",
    val isGeneratingExpenseReport: Boolean = false,
    val selectedCardId: String? = null,
    val navIsForward: Boolean = true,
    val navIsDeepLink: Boolean = false,
    val fxSnapshot: FxSnapshot = FxSnapshot(),
    val isRefreshingFx: Boolean = false,
    val dashboardFilter: DashboardPortfolioFilter = DashboardPortfolioFilter()
) {
    val effectiveFxRates: Map<String, Double>
        get() = ForeignExchangeEngine.effectiveRatesMap(fxSnapshot, portfolio.profile.usdToInrRate)
}

class CardWiseViewModel(
    private val repository: CardWiseRepository,
    private val aiService: CardWiseAiService,
    private val currentUserId: String,
    private val userDisplayName: String,
    private val userEmail: String?,
    private val webMetadataService: CardWebMetadataService = CardWebMetadataService(),
    private val appContext: Context? = null
) : ViewModel() {

    private val _isDemoMode = MutableStateFlow(false)
    private val _userToggledMode = MutableStateFlow(false)
    private val _demoData = MutableStateFlow(DemoPortfolioFactory.create(userDisplayName, userEmail))
    private val _destination = MutableStateFlow(CardWiseDestination.OVERVIEW)
    private val _navDirection = MutableStateFlow(true to false)
    private val _backStack = mutableListOf<CardWiseDestination>()
    private val _isEnrichingCards = MutableStateFlow(false)
    private val _selectedCardId = MutableStateFlow<String?>(null)
    private val _optimisticThemeMode = MutableStateFlow<String?>(
        if (ThemePreferences.hasExplicitThemeChoice(appContext)) ThemePreferences.getSavedThemeMode(appContext) else null
    )
    private val _alarmSummary = MutableStateFlow(
        appContext?.let { PaymentReminderScheduler.getCurrentSummary(it) } ?: AlarmScheduleSummary()
    )
    private val attemptedEnrichmentIds = mutableSetOf<String>()
    private val attemptedBenefitSyncIds = mutableSetOf<String>()
    private var lastSyncedAlarmKey: String? = null
    private val customizationStore = CardCustomizationStore(appContext)
    private val _customStoreTick = MutableStateFlow(0)
    private val fxService = ForeignExchangeService(appContext)
    private val _fxSnapshot = MutableStateFlow(fxService.loadCachedSnapshot())
    private val _isRefreshingFx = MutableStateFlow(false)
    private val _dashboardFilter = MutableStateFlow(DashboardPortfolioFilter())

    private val _errorMessage = MutableStateFlow<String?>(null)
    private val _snackbarMessage = MutableStateFlow<String?>(null)

    private val _aiMessages = MutableStateFlow<List<AiChatMessage>>(
        listOf(
            AiChatMessage(
                id = "welcome_ai",
                isUser = false,
                text = "Hi ${userDisplayName.substringBefore(" ").ifBlank { "there" }}! I'm your CardWise AI Financial Assistant. Ask me anything about your cards, balances, payment deadlines, rewards, annual fees, or which card to use next.",
                timestampLabel = "Now"
            )
        )
    )
    private val _isAiResponding = MutableStateFlow(false)
    private val aiHistory = mutableListOf<Content>()
    private var activeAiJob: kotlinx.coroutines.Job? = null

    private val _statementDraft = MutableStateFlow<ExtractedStatementDraft?>(null)
    private val _isExtractingStatement = MutableStateFlow(false)
    private val _statementError = MutableStateFlow<String?>(null)

    private val _expenseSubPage = MutableStateFlow(ExpenseSubPage.OVERVIEW)
    private val _expenseSubPageIsForward = MutableStateFlow(true)
    private val _expenseFilter = MutableStateFlow(ExpenseFilter())
    private val _expenseAiReport = MutableStateFlow("")
    private val _isGeneratingExpenseReport = MutableStateFlow(false)

    private fun <T> Flow<T>.safeCollect(defaultValue: T, label: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing $label", root)
            _errorMessage.value = "Sync notice ($label): ${root.localizedMessage ?: "Check connection"}"
            emit(defaultValue)
        }

    private val liveCoreFlow: Flow<Triple<UserProfile?, List<CreditCard>, List<CardTransaction>>> = combine(
        repository.observeUserProfile(currentUserId).safeCollect(null, "profile"),
        repository.observeCards(currentUserId).safeCollect(emptyList(), "cards"),
        repository.observeTransactions(currentUserId).safeCollect(emptyList(), "transactions")
    ) { profile, cards, txs ->
        if (cards.isNotEmpty() && !_userToggledMode.value) {
            _isDemoMode.value = false
        }
        val toReconcile = cards.filter { card ->
            card.id.isNotBlank() &&
                card.id !in attemptedEnrichmentIds &&
                RewardCalculationEngine.needsCatalogReconciliation(card)
        }
        if (toReconcile.isNotEmpty()) {
            toReconcile.forEach { card ->
                attemptedEnrichmentIds.add(card.id)
                enrichCardInBackground(card, forceFeeOverride = card.annualFee == 0.0)
            }
        }
        val reminderCsv = profile?.reminderDaysCsv?.ifBlank { "7,3,1,0" } ?: "7,3,1,0"
        if (!_isDemoMode.value) {
            val fingerprint = cards.joinToString("|") {
                "${it.id}:${it.paymentDueDate}:${it.paymentStatus}:${it.activeTracking}:${it.statementBalance}:${it.minimumPaymentDue}"
            } + "#$reminderCsv"
            if (fingerprint != lastSyncedAlarmKey) {
                lastSyncedAlarmKey = fingerprint
                syncDeviceAlarms(cards, reminderCsv)
            }
        }
        Triple(profile, cards, txs)
    }

    private val liveSecondaryFlow: Flow<Triple<List<PaymentRecord>, List<CardOffer>, List<WelcomeBonus>>> = combine(
        repository.observePayments(currentUserId).safeCollect(emptyList(), "payments"),
        repository.observeOffers(currentUserId).safeCollect(emptyList(), "offers"),
        repository.observeWelcomeBonuses(currentUserId).safeCollect(emptyList(), "bonuses")
    ) { payments, offers, bonuses ->
        Triple(payments, offers, bonuses)
    }

    private val liveTertiaryFlow: Flow<Quadruple<List<CardBenefit>, List<SubscriptionItem>, List<FamilyMember>, List<ReminderItem>>> = combine(
        repository.observeBenefits(currentUserId).safeCollect(emptyList(), "benefits"),
        repository.observeSubscriptions(currentUserId).safeCollect(emptyList(), "subscriptions"),
        repository.observeFamilyMembers(currentUserId).safeCollect(emptyList(), "family"),
        repository.observeReminders(currentUserId).safeCollect(emptyList(), "reminders")
    ) { benefits, subs, family, reminders ->
        Quadruple(benefits, subs, family, reminders)
    }

    private val liveExpenseExtrasFlow: Flow<Quadruple<List<StatementUploadRecord>, List<ExpenseBudget>, List<MerchantRule>, List<TravelTrip>>> = combine(
        repository.observeStatementUploads(currentUserId).safeCollect(emptyList(), "statementUploads"),
        repository.observeBudgets(currentUserId).safeCollect(emptyList(), "budgets"),
        repository.observeMerchantRules(currentUserId).safeCollect(emptyList(), "merchantRules"),
        repository.observeTrips(currentUserId).safeCollect(emptyList(), "trips")
    ) { uploads, budgets, rules, trips ->
        Quadruple(uploads, budgets, rules, trips)
    }

    private val livePortfolioFlow: Flow<CardWisePortfolioData> = combine(
        liveCoreFlow,
        liveSecondaryFlow,
        liveTertiaryFlow,
        liveExpenseExtrasFlow
    ) { core, sec, ter, exp ->
        val deviceCountry = CountryCurrencyCatalog.detectDeviceCountryCode()
        val deviceProfile = CountryCurrencyCatalog.findCountry(deviceCountry)
        CardWisePortfolioData(
            profile = core.first ?: UserProfile(
                id = currentUserId,
                userId = currentUserId,
                displayName = userDisplayName,
                email = userEmail,
                preferredCurrency = deviceProfile.defaultCurrencyCode,
                homeCountryCode = deviceProfile.isoCode,
                dashboardCurrency = deviceProfile.defaultCurrencyCode,
                timeZoneId = CountryCurrencyCatalog.detectDeviceTimeZoneId()
            ),
            cards = core.second,
            transactions = core.third,
            payments = sec.first,
            offers = sec.second,
            welcomeBonuses = sec.third,
            benefits = ter.first,
            subscriptions = ter.second,
            familyMembers = ter.third,
            reminders = ter.fourth,
            statementUploads = exp.first,
            budgets = exp.second,
            merchantRules = exp.third,
            trips = exp.fourth
        )
    }

    private val navMetaFlow = combine(
        _destination,
        _navDirection
    ) { dest, dir -> dest to dir }

    private val metaFlow = combine(
        _isDemoMode,
        navMetaFlow,
        _errorMessage,
        _snackbarMessage,
        _aiMessages
    ) { demo, navMeta, err, snack, msgs ->
        MetaBundle(
            isDemoMode = demo,
            destination = navMeta.first,
            navIsForward = navMeta.second.first,
            navIsDeepLink = navMeta.second.second,
            errorMessage = err,
            snackbarMessage = snack,
            aiMessages = msgs
        )
    }

    private val statusExtrasFlow = combine(
        _isEnrichingCards,
        _alarmSummary,
        _optimisticThemeMode,
        _selectedCardId
    ) { enriching, alarmSummary, optimisticTheme, selectedCardId ->
        Quadruple(enriching, alarmSummary, optimisticTheme, selectedCardId)
    }

    private val expenseUiFlow = combine(
        _expenseSubPage,
        _expenseSubPageIsForward,
        _expenseFilter,
        _expenseAiReport,
        _isGeneratingExpenseReport
    ) { page, subForward, filter, report, gen ->
        ExpenseUiBundle(page, subForward, filter, report, gen)
    }

    private val auxFlow = combine(
        _isAiResponding,
        _statementDraft,
        _isExtractingStatement,
        _statementError,
        statusExtrasFlow
    ) { aiBusy, draft, extracting, stmtErr, statusExtras ->
        AuxBundle(
            isAiResponding = aiBusy,
            statementDraft = draft,
            isExtractingStatement = extracting,
            statementError = stmtErr,
            isEnrichingCards = statusExtras.first,
            alarmSummary = statusExtras.second,
            optimisticThemeMode = statusExtras.third,
            selectedCardId = statusExtras.fourth
        )
    }

    private val fxBundleFlow = combine(
        _fxSnapshot,
        _isRefreshingFx,
        _dashboardFilter
    ) { fx, refreshing, dashFilter ->
        Triple(fx, refreshing, dashFilter)
    }

    private val reconciledPortfoliosFlow = combine(
        livePortfolioFlow,
        _demoData,
        _customStoreTick,
        _isDemoMode
    ) { live, demo, _, isDemo ->
        val rawPortfolio = if (isDemo) demo else live
        val ownerId = if (isDemo) "demo" else currentUserId
        val reconciledCards = rawPortfolio.cards.map { card ->
            RewardCalculationEngine.reconcileCardWithCatalog(
                card = card,
                customConfig = customizationStore.getConfig(ownerId, card.id)
            )
        }
        val reconciledPortfolio = rawPortfolio.copy(cards = reconciledCards)
        Triple(reconciledPortfolio, live.cards.isNotEmpty(), isDemo)
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()

    private val portfolioAndTickFlow = combine(
        reconciledPortfoliosFlow,
        fxBundleFlow
    ) { reconciledTriple, fxTriple ->
        Quadruple(reconciledTriple.first, reconciledTriple.second, reconciledTriple.third, fxTriple)
    }

    val uiState: StateFlow<CardWiseUiState> = combine(
        portfolioAndTickFlow,
        metaFlow,
        auxFlow,
        expenseUiFlow
    ) { portfolioTuple, meta, aux, expUi ->
        val reconciledPortfolio = portfolioTuple.first
        val liveHasCards = portfolioTuple.second
        val fxTriple = portfolioTuple.fourth
        val fxSnapshot = fxTriple.first
        val isRefreshingFx = fxTriple.second
        val dashFilter = fxTriple.third

        if (!meta.isDemoMode && reconciledPortfolio.cards.isNotEmpty()) {
            syncMissingBenefitsForLiveCards(reconciledPortfolio.cards, reconciledPortfolio.benefits)
        }
        val effectiveTheme = aux.optimisticThemeMode ?: when {
            !ThemePreferences.hasExplicitThemeChoice(appContext) && reconciledPortfolio.profile.themeMode == "MINTDAY" ->
                ThemePreferences.DEFAULT_THEME_MODE
            reconciledPortfolio.profile.themeMode.isBlank() -> ThemePreferences.DEFAULT_THEME_MODE
            else -> reconciledPortfolio.profile.themeMode
        }
        val activePortfolio = if (effectiveTheme != reconciledPortfolio.profile.themeMode) {
            reconciledPortfolio.copy(
                profile = reconciledPortfolio.profile.copy(themeMode = effectiveTheme)
            )
        } else {
            reconciledPortfolio
        }
        CardWiseUiState(
            isLoading = false,
            isDemoMode = meta.isDemoMode,
            liveHasCards = liveHasCards,
            currentDestination = meta.destination,
            portfolio = activePortfolio,
            errorMessage = meta.errorMessage,
            snackbarMessage = meta.snackbarMessage,
            aiMessages = meta.aiMessages,
            isAiResponding = aux.isAiResponding,
            statementDraft = aux.statementDraft,
            isExtractingStatement = aux.isExtractingStatement,
            statementError = aux.statementError,
            isEnrichingCards = aux.isEnrichingCards,
            scheduledAlarmCount = aux.alarmSummary.scheduledCount,
            nextScheduledAlarmLabel = aux.alarmSummary.nextReminderLabel,
            expenseSubPage = expUi.subPage,
            expenseSubPageIsForward = expUi.subPageIsForward,
            expenseFilter = expUi.filter,
            expenseAiReport = expUi.aiReport,
            isGeneratingExpenseReport = expUi.isGeneratingReport,
            selectedCardId = aux.selectedCardId,
            navIsForward = meta.navIsForward,
            navIsDeepLink = meta.navIsDeepLink,
            fxSnapshot = fxSnapshot,
            isRefreshingFx = isRefreshingFx,
            dashboardFilter = dashFilter
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = CardWiseUiState(isLoading = true, isDemoMode = false, portfolio = CardWisePortfolioData())
    )

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(userDisplayName, userEmail)
        }
        refreshFxRates(silent = true)
    }

    // --- FX Rates, Travel Trips & Global Filters ---

    fun refreshFxRates(silent: Boolean = false) {
        if (_isRefreshingFx.value) return
        _isRefreshingFx.value = true
        viewModelScope.launch {
            try {
                val fallbackInr = uiState.value.portfolio.profile.usdToInrRate
                val next = fxService.fetchLatestRates(fallbackInr)
                _fxSnapshot.value = next
                if (!silent) {
                    showSnackbar(
                        if (next.isEstimated) "Offline — using cached reference FX rates (${next.dateIso})"
                        else "FX rates synced (${next.source} • ${next.dateIso})"
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "FX refresh failed", e)
                if (!silent) showSnackbar("Using cached FX rates (offline)")
            } finally {
                _isRefreshingFx.value = false
            }
        }
    }

    fun setManualFxRate(currencyCode: String, unitsPerUsd: Double) {
        if (!unitsPerUsd.isFinite() || unitsPerUsd <= 0.0) return
        val norm = CountryCurrencyCatalog.normalizeCurrencyCode(currencyCode)
        fxService.saveManualOverride(norm, unitsPerUsd)
        _fxSnapshot.update { it.copy(manualOverrides = fxService.loadManualOverrides()) }
        if (norm == "INR") {
            updateProfile(uiState.value.portfolio.profile.copy(usdToInrRate = unitsPerUsd, exchangeRateDate = CardWiseEngine.todayIso()))
        } else {
            showSnackbar("Saved manual FX override: 1 USD = $unitsPerUsd $norm")
        }
    }

    fun clearManualFxRate(currencyCode: String) {
        val norm = CountryCurrencyCatalog.normalizeCurrencyCode(currencyCode)
        fxService.clearManualOverride(norm)
        _fxSnapshot.update { it.copy(manualOverrides = fxService.loadManualOverrides()) }
        showSnackbar("Cleared manual override for $norm")
    }

    fun updateDashboardFilter(filter: DashboardPortfolioFilter) {
        _dashboardFilter.value = filter
    }

    fun saveTrip(trip: TravelTrip, isEdit: Boolean) {
        if (_isDemoMode.value) {
            val id = if (isEdit && trip.id.isNotBlank()) trip.id else "demo_trip_${UUID.randomUUID().toString().take(8)}"
            val saved = trip.copy(id = id, userId = "demo")
            _demoData.update { d ->
                val list = if (isEdit) d.trips.map { if (it.id == id) saved else it } else listOf(saved) + d.trips
                d.copy(trips = list)
            }
            showSnackbar(if (isEdit) "Trip updated (Demo)" else "Added ${trip.name} (Demo)")
            return
        }
        viewModelScope.launch {
            repository.saveTrip(trip, isEdit)
                .onSuccess { showSnackbar(if (isEdit) "Trip updated" else "Trip saved") }
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Failed to save trip" }
        }
    }

    fun deleteTrip(tripId: String) {
        if (_isDemoMode.value) {
            _demoData.update { d -> d.copy(trips = d.trips.filterNot { it.id == tripId }) }
            showSnackbar("Trip removed")
            return
        }
        viewModelScope.launch {
            repository.deleteTrip(tripId)
                .onSuccess { showSnackbar("Trip deleted") }
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Failed to delete trip" }
        }
    }

    // --- Navigation ---

    private fun destinationOrder(dest: CardWiseDestination): Int = when (dest) {
        CardWiseDestination.OVERVIEW -> 0
        CardWiseDestination.EXPENSE_TRACKER -> 1
        CardWiseDestination.CARDS -> 2
        CardWiseDestination.BILLS -> 3
        else -> 4 + CardWiseDestination.entries.indexOf(dest)
    }

    fun navigateTo(dest: CardWiseDestination, isDeepLink: Boolean = false) {
        val current = _destination.value
        if (current != dest) {
            val isFwd = destinationOrder(dest) >= destinationOrder(current)
            _navDirection.value = isFwd to isDeepLink
            _backStack.add(current)
            if (_backStack.size > 20) _backStack.removeAt(0)
            _destination.value = dest
        }
    }

    fun navigateBack(): Boolean {
        return if (_backStack.isNotEmpty()) {
            _navDirection.value = false to false
            _destination.value = _backStack.removeAt(_backStack.lastIndex)
            true
        } else if (_destination.value != CardWiseDestination.OVERVIEW) {
            _navDirection.value = false to false
            _destination.value = CardWiseDestination.OVERVIEW
            true
        } else {
            false
        }
    }

    fun setDemoMode(enabled: Boolean) {
        _userToggledMode.value = true
        _isDemoMode.value = enabled
        showSnackbar(if (enabled) "Switched to isolated Demo Portfolio" else "Switched to My Cloud Account")
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun clearError() {
        _errorMessage.value = null
    }

    private fun showSnackbar(message: String) {
        _snackbarMessage.value = message
    }

    // --- Card Selection & Profile ---

    fun selectCard(cardId: String?) {
        _selectedCardId.value = cardId
    }

    fun toggleLightDarkTheme(currentlyDark: Boolean) {
        val nextTheme = if (currentlyDark) "PREMIUM_LIGHT" else "PREMIUM_DARK"
        updateProfile(uiState.value.portfolio.profile.copy(themeMode = nextTheme))
    }

    fun updateProfile(updated: UserProfile) {
        _optimisticThemeMode.value = updated.themeMode
        ThemePreferences.saveThemeMode(appContext, updated.themeMode)
        if (_isDemoMode.value) {
            _demoData.update { it.copy(profile = updated) }
            showSnackbar("Theme & preferences updated")
            return
        }
        viewModelScope.launch {
            repository.updateUserProfile(updated)
                .onSuccess { showSnackbar("Preferences saved") }
                .onFailure {
                    _errorMessage.value = it.localizedMessage ?: "Failed to save settings"
                }
        }
    }

    // --- Credit Cards ---

    fun saveCard(card: CreditCard, isEdit: Boolean) {
        val ownerId = if (_isDemoMode.value) "demo" else currentUserId
        val customCfg = if (isEdit && card.id.isNotBlank()) customizationStore.getConfig(ownerId, card.id) else null
        val fallbackCountry = CountryCurrencyCatalog.normalizeCountryCode(
            card.countryCode.ifBlank { uiState.value.portfolio.profile.homeCountryCode }
        )
        val fallbackCurrency = CountryCurrencyCatalog.normalizeCurrencyCode(
            card.currency.ifBlank { CountryCurrencyCatalog.findCountry(fallbackCountry).defaultCurrencyCode }
        )
        val reconciled = RewardCalculationEngine.reconcileCardWithCatalog(
            card = card.copy(
                countryCode = fallbackCountry,
                currency = fallbackCurrency
            ),
            customConfig = customCfg
        ).copy(cardImageUrl = RewardCalculationEngine.sanitizeCardImageUrl(card.cardImageUrl))

        if (_isDemoMode.value) {
            val id = if (isEdit && reconciled.id.isNotBlank()) reconciled.id else "demo_card_${UUID.randomUUID().toString().take(8)}"
            val saved = reconciled.copy(id = id, userId = "demo", dataSource = "DEMO")
            _demoData.update { data ->
                val list = if (isEdit) data.cards.map { if (it.id == id) saved else it } else listOf(saved) + data.cards
                data.copy(cards = list)
            }
            showSnackbar(if (isEdit) "Demo card updated" else "Added ${card.cardName} (Demo)")
            return
        }
        viewModelScope.launch {
            repository.saveCard(reconciled.copy(dataSource = "MANUAL"), isEdit)
                .onSuccess { cardId ->
                    showSnackbar(if (isEdit) "Card updated" else "Added ${card.cardName}")
                    val savedCard = reconciled.copy(id = cardId)
                    if (RewardCalculationEngine.resolveProductSpec(savedCard) == null) {
                        attemptedEnrichmentIds.add(cardId)
                        enrichCardInBackground(savedCard, forceFeeOverride = reconciled.annualFee == 0.0)
                    }
                }
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Failed to save card" }
        }
    }

    fun deleteCard(cardId: String) {
        if (_isDemoMode.value) {
            _demoData.update { data -> data.copy(cards = data.cards.filterNot { it.id == cardId }) }
            showSnackbar("Removed card from Demo Portfolio")
            return
        }
        viewModelScope.launch {
            repository.deleteCard(cardId)
                .onSuccess { showSnackbar("Card deleted") }
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Failed to delete card" }
        }
    }

    fun lookupMetadataForDraft(
        bankName: String,
        cardName: String,
        onResult: (CardWebMetadata) -> Unit
    ) {
        viewModelScope.launch {
            _isEnrichingCards.value = true
            try {
                val profile = uiState.value.portfolio.profile
                val meta = webMetadataService.fetchMetadata(
                    bankName = bankName,
                    cardName = cardName,
                    countryCode = profile.homeCountryCode,
                    currencyCode = profile.effectiveDisplayCurrency
                )
                onResult(meta)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Draft terms lookup failed", e)
                showSnackbar("Loaded issuer card styling defaults")
            } finally {
                _isEnrichingCards.value = false
            }
        }
    }

    fun refreshAllCardsMetadata() {
        val cards = uiState.value.portfolio.cards
        if (cards.isEmpty() || _isEnrichingCards.value) return
        viewModelScope.launch {
            _isEnrichingCards.value = true
            var updatedCount = 0
            val ownerId = if (_isDemoMode.value) "demo" else currentUserId
            try {
                cards.forEach { card ->
                    attemptedEnrichmentIds.add(card.id)
                    val reconciled = RewardCalculationEngine.reconcileCardWithCatalog(
                        card = card,
                        customConfig = customizationStore.getConfig(ownerId, card.id)
                    )
                    val spec = RewardCalculationEngine.resolveProductSpec(reconciled)
                    if (spec != null) {
                        if (!_isDemoMode.value) {
                            repository.reconcileCardMetadata(reconciled).onSuccess { updatedCount++ }
                        } else {
                            updatedCount++
                        }
                    } else {
                        val meta = webMetadataService.fetchMetadata(card.bankName, card.cardName, card.countryCode, card.currency)
                        val updated = reconciled.copy(
                            network = meta.network ?: reconciled.network,
                            annualFee = meta.annualFee ?: reconciled.annualFee,
                            rewardProgram = meta.rewardProgram ?: reconciled.rewardProgram,
                            baseRewardRate = meta.baseRate ?: reconciled.baseRewardRate,
                            diningRate = meta.diningRate ?: reconciled.diningRate,
                            groceryRate = meta.groceryRate ?: reconciled.groceryRate,
                            travelRate = meta.travelRate ?: reconciled.travelRate,
                            gasRate = meta.gasRate ?: reconciled.gasRate,
                            shoppingRate = meta.shoppingRate ?: reconciled.shoppingRate,
                            cardColorHex = meta.cardColorHex.ifBlank { reconciled.cardColorHex },
                            cardImageUrl = RewardCalculationEngine.sanitizeCardImageUrl(reconciled.cardImageUrl)
                        )
                        if (!_isDemoMode.value) {
                            repository.reconcileCardMetadata(updated).onSuccess { updatedCount++ }
                        } else {
                            _demoData.update { d -> d.copy(cards = d.cards.map { if (it.id == card.id) updated else it }) }
                            updatedCount++
                        }
                    }
                }
                showSnackbar(
                    if (updatedCount > 0) "Verified card artwork, multipliers & fees for $updatedCount card(s)"
                    else "All card product terms & artwork are up to date"
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Batch card catalog sync failed", e)
                _errorMessage.value = "Could not complete card catalog sync: ${e.localizedMessage ?: "Network error"}"
            } finally {
                _isEnrichingCards.value = false
            }
        }
    }

    private fun enrichCardInBackground(card: CreditCard, forceFeeOverride: Boolean) {
        viewModelScope.launch {
            try {
                val cfg = customizationStore.getConfig(currentUserId, card.id)
                val reconciled = RewardCalculationEngine.reconcileCardWithCatalog(card, cfg)
                val spec = RewardCalculationEngine.resolveProductSpec(reconciled)
                if (spec != null) {
                    if (reconciled.cardImageUrl != card.cardImageUrl ||
                        reconciled.annualFee != card.annualFee ||
                        reconciled.baseRewardRate != card.baseRewardRate ||
                        reconciled.diningRate != card.diningRate ||
                        reconciled.travelRate != card.travelRate ||
                        reconciled.pointValueCents != card.pointValueCents ||
                        reconciled.cardColorHex != card.cardColorHex
                    ) {
                        repository.reconcileCardMetadata(reconciled)
                    }
                } else {
                    val meta = webMetadataService.fetchMetadata(card.bankName, card.cardName, card.countryCode, card.currency)
                    val nextColor = if (card.cardColorHex.isBlank() || card.cardColorHex.equals("#1E3A5F", ignoreCase = true)) {
                        meta.cardColorHex
                    } else card.cardColorHex
                    val nextFee = if ((card.annualFee == 0.0 || forceFeeOverride) && meta.annualFee != null) {
                        meta.annualFee
                    } else card.annualFee
                    val updated = reconciled.copy(
                        network = meta.network ?: reconciled.network,
                        annualFee = nextFee,
                        rewardProgram = reconciled.rewardProgram.ifBlank { meta.rewardProgram.orEmpty() },
                        baseRewardRate = meta.baseRate ?: reconciled.baseRewardRate,
                        diningRate = meta.diningRate ?: reconciled.diningRate,
                        groceryRate = meta.groceryRate ?: reconciled.groceryRate,
                        travelRate = meta.travelRate ?: reconciled.travelRate,
                        gasRate = meta.gasRate ?: reconciled.gasRate,
                        shoppingRate = meta.shoppingRate ?: reconciled.shoppingRate,
                        cardColorHex = nextColor,
                        cardImageUrl = RewardCalculationEngine.sanitizeCardImageUrl(card.cardImageUrl)
                    )
                    repository.reconcileCardMetadata(updated)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Background card verification skipped for ${card.cardName}: ${e.message}")
            }
        }
    }

    private fun syncMissingBenefitsForLiveCards(cards: List<CreditCard>, benefits: List<CardBenefit>) {
        val pendingCards = cards.filter { it.id.isNotBlank() && it.id !in attemptedBenefitSyncIds }
        if (pendingCards.isEmpty()) return
        pendingCards.forEach { attemptedBenefitSyncIds.add(it.id) }
        viewModelScope.launch {
            pendingCards.forEach { card ->
                val missing = RewardCalculationEngine.missingVerifiedBenefitsForCard(card, benefits)
                missing.forEach { benefit ->
                    repository.addBenefit(benefit)
                }
            }
        }
    }

    fun updateCardValuation(card: CreditCard, centsPerPoint: Double, basisLabel: String) {
        val ownerId = if (_isDemoMode.value) "demo" else currentUserId
        val safeCents = centsPerPoint.coerceIn(0.0, 25.0)
        val existing = customizationStore.getConfig(ownerId, card.id) ?: CardCustomConfig()
        customizationStore.saveConfig(
            ownerId,
            card.id,
            existing.copy(
                customValuationCents = safeCents,
                customValuationLabel = basisLabel.trim(),
                lastUpdatedIso = CardWiseEngine.todayIso()
            )
        )
        _customStoreTick.update { it + 1 }
        val updated = card.copy(pointValueCents = safeCents)
        val unitLabel = GlobalCurrencyFormatter.formatMinorUnitValuation(safeCents, card.currency)
        if (_isDemoMode.value) {
            _demoData.update { d -> d.copy(cards = d.cards.map { if (it.id == card.id) updated else it }) }
            showSnackbar("Updated ${card.cardName} valuation to $unitLabel")
        } else {
            viewModelScope.launch {
                repository.reconcileCardMetadata(updated)
                    .onSuccess { showSnackbar("Valuation updated ($unitLabel)") }
                    .onFailure { _errorMessage.value = it.localizedMessage ?: "Failed to save valuation" }
            }
        }
    }

    fun saveCardProductOverride(
        card: CreditCard,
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
    ) {
        val ownerId = if (_isDemoMode.value) "demo" else currentUserId
        val existing = customizationStore.getConfig(ownerId, card.id) ?: CardCustomConfig()
        val safeCents = valuationCents.coerceIn(0.0, 25.0)
        customizationStore.saveConfig(
            ownerId,
            card.id,
            existing.copy(
                customAnnualFee = annualFee.coerceAtLeast(0.0),
                customRewardProgram = rewardProgram.trim(),
                customRewardCurrency = rewardCurrency,
                customBaseRate = baseRate.coerceIn(0.0, 25.0),
                customDiningRate = diningRate.coerceIn(0.0, 25.0),
                customGroceryRate = groceryRate.coerceIn(0.0, 25.0),
                customTravelRate = travelRate.coerceIn(0.0, 25.0),
                customGasRate = gasRate.coerceIn(0.0, 25.0),
                customShoppingRate = shoppingRate.coerceIn(0.0, 25.0),
                customValuationCents = safeCents,
                customValuationLabel = valuationLabel.trim(),
                customRulesSummary = customRulesSummary.trim().takeIf { it.isNotBlank() },
                lastUpdatedIso = CardWiseEngine.todayIso()
            )
        )
        _customStoreTick.update { it + 1 }
        val updated = card.copy(
            annualFee = annualFee.coerceAtLeast(0.0),
            rewardProgram = rewardProgram.trim(),
            pointValueCents = safeCents,
            baseRewardRate = baseRate.coerceIn(0.0, 25.0),
            diningRate = diningRate.coerceIn(0.0, 25.0),
            groceryRate = groceryRate.coerceIn(0.0, 25.0),
            travelRate = travelRate.coerceIn(0.0, 25.0),
            gasRate = gasRate.coerceIn(0.0, 25.0),
            shoppingRate = shoppingRate.coerceIn(0.0, 25.0)
        )
        if (_isDemoMode.value) {
            _demoData.update { d -> d.copy(cards = d.cards.map { if (it.id == card.id) updated else it }) }
            showSnackbar("Saved custom configuration for ${card.cardName}")
        } else {
            viewModelScope.launch {
                repository.reconcileCardMetadata(updated)
                    .onSuccess { showSnackbar("Saved configuration for ${card.cardName}") }
                    .onFailure { _errorMessage.value = it.localizedMessage ?: "Failed to save card configuration" }
            }
        }
    }

    fun resetCardToVerifiedDefaults(card: CreditCard) {
        val ownerId = if (_isDemoMode.value) "demo" else currentUserId
        customizationStore.clearProductOverrides(ownerId, card.id)
        _customStoreTick.update { it + 1 }
        val spec = CardProductCatalog.findMatch(card)
        if (spec != null) {
            val reset = card.copy(
                network = spec.network,
                annualFee = spec.annualFee,
                rewardProgram = spec.rewardProgram,
                pointValueCents = spec.defaultValuationCents,
                baseRewardRate = spec.baseRate,
                diningRate = spec.diningRate,
                groceryRate = spec.groceryRate,
                travelRate = spec.travelDirectRate,
                gasRate = spec.gasRate,
                shoppingRate = spec.shoppingRate,
                cardColorHex = spec.artwork.primaryHex,
                cardImageUrl = RewardCalculationEngine.sanitizeCardImageUrl(card.cardImageUrl)
            )
            if (_isDemoMode.value) {
                _demoData.update { d -> d.copy(cards = d.cards.map { if (it.id == card.id) reset else it }) }
                showSnackbar("Restored verified catalog defaults for ${card.cardName}")
            } else {
                viewModelScope.launch {
                    repository.reconcileCardMetadata(reset)
                        .onSuccess { showSnackbar("Restored verified defaults for ${card.cardName}") }
                }
            }
        } else {
            showSnackbar("Cleared custom overrides for ${card.cardName}")
        }
    }

    fun saveCardCustomArtwork(
        card: CreditCard,
        uri: Uri,
        cropConfig: CardArtworkCropConfig,
        tempCaptureFile: java.io.File? = null,
        onComplete: (Boolean) -> Unit = {}
    ) {
        val ownerId = if (_isDemoMode.value) "demo" else currentUserId
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                try {
                    customizationStore.saveProcessedCustomArtwork(ownerId, card.id, uri, cropConfig)
                } finally {
                    CardArtworkImageProcessor.cleanupTempCapture(tempCaptureFile)
                }
            }
            result.onSuccess { processed ->
                _customStoreTick.update { it + 1 }
                showSnackbar(
                    "Saved custom artwork for ${card.cardName} (${CardArtworkImageProcessor.formatFileSizeKb(processed.fullByteSize)})"
                )
                onComplete(true)
            }.onFailure { err ->
                showSnackbar(err.localizedMessage ?: "Could not save selected card image")
                onComplete(false)
            }
        }
    }

    fun setCardArtworkMode(card: CreditCard, mode: CardArtworkMode) {
        val ownerId = if (_isDemoMode.value) "demo" else currentUserId
        customizationStore.setArtworkMode(ownerId, card.id, mode)
        _customStoreTick.update { it + 1 }
        val label = if (mode == CardArtworkMode.CUSTOM) "My Custom Design" else "Official Card Design"
        showSnackbar("Switched ${card.cardName} to $label")
    }

    fun setCardArtworkVariant(card: CreditCard, variantId: String) {
        val ownerId = if (_isDemoMode.value) "demo" else currentUserId
        customizationStore.setArtworkVariant(ownerId, card.id, variantId)
        _customStoreTick.update { it + 1 }
        if (_isDemoMode.value) {
            _demoData.update { d ->
                d.copy(cards = d.cards.map { if (it.id == card.id) it.copy(artworkVariantId = variantId) else it })
            }
        } else {
            viewModelScope.launch {
                repository.saveCard(card.copy(artworkVariantId = variantId), isEdit = true)
            }
        }
        showSnackbar("Updated card design variant for ${card.cardName}")
    }

    fun setCardCustomBackground(card: CreditCard, uri: Uri) {
        saveCardCustomArtwork(card, uri, CardArtworkCropConfig())
    }

    fun clearCardCustomBackground(card: CreditCard) {
        val ownerId = if (_isDemoMode.value) "demo" else currentUserId
        customizationStore.clearCustomBackground(ownerId, card.id)
        _customStoreTick.update { it + 1 }
        if (!_isDemoMode.value && card.cardImageUrl.isNotBlank()) {
            viewModelScope.launch {
                repository.updateCardWebMetadata(card.id, null, "", null)
            }
        }
        showSnackbar("Permanently deleted custom photo & restored official design")
    }

    fun openTransactionsForCard(cardId: String) {
        _expenseSubPage.value = ExpenseSubPage.TRANSACTIONS
        _expenseFilter.value = ExpenseFilter(selectedCardIds = setOf(cardId))
        navigateTo(CardWiseDestination.EXPENSE_TRACKER)
    }

    fun getCardCustomRulesSummary(cardId: String): String? {
        val ownerId = if (_isDemoMode.value) "demo" else currentUserId
        return customizationStore.getConfig(ownerId, cardId)?.customRulesSummary
    }

    // --- Bills & Payments ---

    fun recordPayment(
        card: CreditCard,
        amount: Double,
        paymentType: String,
        confirmationRef: String,
        paymentDate: String = CardWiseEngine.todayIso(),
        paymentMethod: String = "ACH",
        notes: String = "",
        paymentStatus: String = com.example.domain.PaymentStatuses.RECORDED
    ) {
        if (amount <= 0.0) {
            _errorMessage.value = "Payment amount must be greater than zero."
            return
        }
        val effectiveDate = paymentDate.trim().takeIf { it.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$")) }
            ?: CardWiseEngine.todayIso()
        val normalizedStatus = com.example.domain.PaymentStatuses.normalize(paymentStatus)
        val encodedRef = com.example.domain.PaymentMetadataCodec.encode(
            status = normalizedStatus,
            method = paymentMethod.ifBlank { "Manual" },
            reference = confirmationRef.ifBlank { "MANUAL-${effectiveDate.replace("-", "")}" },
            notes = notes
        )
        val applyToBalances = normalizedStatus == com.example.domain.PaymentStatuses.POSTED
        val newCurrent = if (applyToBalances) (card.currentBalance - amount).coerceAtLeast(0.0) else card.currentBalance
        val newStatement = if (applyToBalances) (card.statementBalance - amount).coerceAtLeast(0.0) else card.statementBalance
        val newStatus = when {
            !applyToBalances -> if (card.paymentStatus == "PAID") "PAID" else "PENDING"
            newStatement <= 0.01 -> "PAID"
            else -> "PARTIALLY_PAID"
        }
        val updatedCard = card.copy(
            currentBalance = newCurrent,
            statementBalance = newStatement,
            paymentStatus = newStatus,
            lastPaymentAmount = amount,
            lastPaymentDate = effectiveDate
        )
        val record = PaymentRecord(
            id = "pay_${UUID.randomUUID().toString().take(8)}",
            userId = if (_isDemoMode.value) "demo" else currentUserId,
            cardId = card.id,
            cardName = card.cardName,
            bankName = card.bankName,
            amount = amount,
            currency = card.currency,
            paymentDate = effectiveDate,
            paymentType = if (paymentType in listOf("FULL", "MINIMUM", "PARTIAL", "CUSTOM")) paymentType else "CUSTOM",
            confirmationRef = encodedRef
        )
        val auditDetail = "${CardWiseEngine.formatMoney(amount, card.currency)} (${com.example.domain.PaymentStatuses.displayLabel(normalizedStatus)}) via ${com.example.domain.PaymentMethods.displayLabel(paymentMethod)}"

        if (_isDemoMode.value) {
            _demoData.update { data ->
                data.copy(
                    cards = data.cards.map { if (it.id == card.id) updatedCard else it },
                    payments = listOf(record) + data.payments,
                    reminders = data.reminders.map { rem ->
                        if (rem.cardId == card.id && rem.reminderType == "PAYMENT_DUE" && newStatus == "PAID") {
                            rem.copy(resolved = true, read = true)
                        } else rem
                    }
                )
            }
            appContext?.let { ctx ->
                com.example.domain.PaymentPreferencesAndAuditStore.appendAudit(ctx, record.id, card.cardName, "RECORDED", auditDetail)
            }
            resyncDevicePaymentAlarms()
            showSnackbar("Recorded ${CardWiseEngine.formatMoney(amount, card.currency)} payment (${com.example.domain.PaymentStatuses.displayLabel(normalizedStatus)}) for ${card.cardName}")
            return
        }
        viewModelScope.launch {
            repository.recordPayment(record, updatedCard)
                .onSuccess {
                    if (newStatus == "PAID") {
                        uiState.value.portfolio.reminders
                            .filter { it.cardId == card.id && it.reminderType == "PAYMENT_DUE" && !it.resolved }
                            .forEach { rem -> repository.updateReminderState(rem.id, true, "", true) }
                    }
                    appContext?.let { ctx ->
                        com.example.domain.PaymentPreferencesAndAuditStore.appendAudit(ctx, record.id, card.cardName, "RECORDED", auditDetail)
                    }
                    resyncDevicePaymentAlarms()
                    showSnackbar("Payment recorded (${com.example.domain.PaymentStatuses.displayLabel(normalizedStatus)}) for ${card.cardName}")
                }
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Failed to record payment" }
        }
    }

    fun updatePaymentRecord(
        existingPayment: PaymentRecord,
        newStatus: String,
        newPaymentType: String,
        newMethod: String,
        newReference: String,
        newNotes: String
    ) {
        val oldMeta = com.example.domain.PaymentMetadataCodec.decode(existingPayment.confirmationRef)
        val cleanStatus = com.example.domain.PaymentStatuses.normalize(newStatus)
        val encodedRef = com.example.domain.PaymentMetadataCodec.encode(
            status = cleanStatus,
            method = newMethod,
            reference = newReference,
            notes = newNotes
        )
        val wasPosted = oldMeta.status == com.example.domain.PaymentStatuses.POSTED
        val isNowPosted = cleanStatus == com.example.domain.PaymentStatuses.POSTED
        val card = uiState.value.portfolio.cards.firstOrNull { it.id == existingPayment.cardId }
        val updatedCard = if (card != null && wasPosted != isNowPosted) {
            val delta = if (isNowPosted) -existingPayment.amount else existingPayment.amount
            val nextStmt = (card.statementBalance + delta).coerceAtLeast(0.0)
            val nextCurr = (card.currentBalance + delta).coerceAtLeast(0.0)
            val nextCardStatus = when {
                nextStmt <= 0.01 -> "PAID"
                cleanStatus == com.example.domain.PaymentStatuses.REVERSED -> "PENDING"
                cleanStatus == com.example.domain.PaymentStatuses.POSTED -> "PARTIALLY_PAID"
                else -> if (card.paymentStatus == "PAID") "PENDING" else card.paymentStatus
            }
            card.copy(
                currentBalance = nextCurr,
                statementBalance = nextStmt,
                paymentStatus = nextCardStatus
            )
        } else null

        val actionLabel = when {
            cleanStatus == com.example.domain.PaymentStatuses.REVERSED -> "REVERSED"
            oldMeta.status != cleanStatus -> "STATUS_CHANGED"
            else -> "EDITED"
        }
        val auditDetail = "${CardWiseEngine.formatMoney(existingPayment.amount, existingPayment.currency)}: ${com.example.domain.PaymentStatuses.displayLabel(oldMeta.status)} → ${com.example.domain.PaymentStatuses.displayLabel(cleanStatus)}"

        if (_isDemoMode.value) {
            _demoData.update { data ->
                data.copy(
                    payments = data.payments.map { pay ->
                        if (pay.id == existingPayment.id) {
                            pay.copy(
                                paymentType = if (newPaymentType in listOf("FULL", "MINIMUM", "PARTIAL", "CUSTOM")) newPaymentType else pay.paymentType,
                                confirmationRef = encodedRef
                            )
                        } else pay
                    },
                    cards = if (updatedCard != null) {
                        data.cards.map { if (it.id == updatedCard.id) updatedCard else it }
                    } else data.cards
                )
            }
            appContext?.let { ctx ->
                com.example.domain.PaymentPreferencesAndAuditStore.appendAudit(ctx, existingPayment.id, existingPayment.cardName, actionLabel, auditDetail)
            }
            resyncDevicePaymentAlarms()
            showSnackbar("Updated payment (${com.example.domain.PaymentStatuses.displayLabel(cleanStatus)})")
            return
        }
        viewModelScope.launch {
            repository.updatePayment(existingPayment.id, newPaymentType, encodedRef, updatedCard)
                .onSuccess {
                    appContext?.let { ctx ->
                        com.example.domain.PaymentPreferencesAndAuditStore.appendAudit(ctx, existingPayment.id, existingPayment.cardName, actionLabel, auditDetail)
                    }
                    resyncDevicePaymentAlarms()
                    showSnackbar("Updated payment (${com.example.domain.PaymentStatuses.displayLabel(cleanStatus)})")
                }
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Failed to update payment" }
        }
    }

    fun deletePaymentRecord(payment: PaymentRecord) {
        val oldMeta = com.example.domain.PaymentMetadataCodec.decode(payment.confirmationRef)
        val card = uiState.value.portfolio.cards.firstOrNull { it.id == payment.cardId }
        val updatedCard = if (card != null && oldMeta.status == com.example.domain.PaymentStatuses.POSTED) {
            val restoredStmt = (card.statementBalance + payment.amount).coerceAtLeast(0.0)
            val restoredCurr = (card.currentBalance + payment.amount).coerceAtLeast(0.0)
            val remainingPayments = uiState.value.portfolio.payments
                .filter { it.id != payment.id && it.cardId == card.id }
                .filter { com.example.domain.PaymentMetadataCodec.decode(it.confirmationRef).status != com.example.domain.PaymentStatuses.REVERSED }
            val latestRemaining = remainingPayments.maxByOrNull { it.paymentDate }
            card.copy(
                currentBalance = restoredCurr,
                statementBalance = restoredStmt,
                paymentStatus = if (restoredStmt <= 0.01) "PAID" else "PENDING",
                lastPaymentAmount = latestRemaining?.amount ?: 0.0,
                lastPaymentDate = latestRemaining?.paymentDate.orEmpty()
            )
        } else null
        val auditDetail = "Deleted ${CardWiseEngine.formatMoney(payment.amount, payment.currency)} (${payment.paymentDate})"

        if (_isDemoMode.value) {
            _demoData.update { data ->
                data.copy(
                    payments = data.payments.filterNot { it.id == payment.id },
                    cards = if (updatedCard != null) {
                        data.cards.map { if (it.id == updatedCard.id) updatedCard else it }
                    } else data.cards
                )
            }
            appContext?.let { ctx ->
                com.example.domain.PaymentPreferencesAndAuditStore.appendAudit(ctx, payment.id, payment.cardName, "DELETED", auditDetail)
            }
            resyncDevicePaymentAlarms()
            showSnackbar("Payment deleted for ${payment.cardName}")
            return
        }
        viewModelScope.launch {
            repository.deletePayment(payment.id, updatedCard)
                .onSuccess {
                    appContext?.let { ctx ->
                        com.example.domain.PaymentPreferencesAndAuditStore.appendAudit(ctx, payment.id, payment.cardName, "DELETED", auditDetail)
                    }
                    resyncDevicePaymentAlarms()
                    showSnackbar("Payment deleted for ${payment.cardName}")
                }
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Failed to delete payment" }
        }
    }

    suspend fun scanReceiptBitmap(bitmap: android.graphics.Bitmap): Result<com.example.ai.ExtractedReceiptDraft> {
        return runCatching {
            val portfolio = uiState.value.portfolio
            aiService.extractReceipt(
                bitmap = bitmap,
                existingCardNames = portfolio.cards.map { "${it.bankName} ${it.cardName}".trim() },
                defaultCurrency = portfolio.profile.effectiveDisplayCurrency
            )
        }
    }

    // --- Transactions & Anomaly Alerts ---

    fun addTransaction(tx: CardTransaction) {
        if (_isDemoMode.value) {
            val saved = tx.copy(id = "demo_tx_${UUID.randomUUID().toString().take(8)}", userId = "demo", dataSource = "DEMO")
            _demoData.update { it.copy(transactions = listOf(saved) + it.transactions) }
            showSnackbar("Transaction added (Demo)")
            return
        }
        viewModelScope.launch {
            repository.addTransaction(tx)
                .onSuccess { showSnackbar("Transaction saved") }
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Failed to save transaction" }
        }
    }

    fun updateTransactionAlert(txId: String, alertStatus: String, notes: String) {
        if (_isDemoMode.value) {
            _demoData.update { data ->
                data.copy(transactions = data.transactions.map {
                    if (it.id == txId) it.copy(alertStatus = alertStatus, notes = notes) else it
                })
            }
            showSnackbar("Transaction marked as ${alertStatus.lowercase()}")
            return
        }
        viewModelScope.launch {
            repository.updateTransactionAlert(txId, alertStatus, notes)
                .onSuccess { showSnackbar("Alert updated") }
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Failed to update alert" }
        }
    }

    // --- Offers ---

    fun addOffer(offer: CardOffer) {
        if (_isDemoMode.value) {
            val saved = offer.copy(id = "demo_off_${UUID.randomUUID().toString().take(8)}", userId = "demo", sourceLabel = "DEMO")
            _demoData.update { it.copy(offers = listOf(saved) + it.offers) }
            showSnackbar("Offer added (Demo)")
            return
        }
        viewModelScope.launch {
            repository.addOffer(offer.copy(sourceLabel = "MANUAL"))
                .onSuccess { showSnackbar("Offer saved") }
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Failed to save offer" }
        }
    }

    fun updateOfferFlags(offer: CardOffer, activated: Boolean, favorite: Boolean, used: Boolean) {
        if (_isDemoMode.value) {
            _demoData.update { data ->
                data.copy(offers = data.offers.map {
                    if (it.id == offer.id) it.copy(activated = activated, favorite = favorite, used = used) else it
                })
            }
            return
        }
        viewModelScope.launch {
            repository.updateOfferFlags(offer.id, activated, favorite, used)
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Failed to update offer" }
        }
    }

    // --- Welcome Bonuses ---

    fun addWelcomeBonus(wb: WelcomeBonus) {
        if (_isDemoMode.value) {
            val saved = wb.copy(id = "demo_wb_${UUID.randomUUID().toString().take(8)}", userId = "demo")
            _demoData.update { it.copy(welcomeBonuses = listOf(saved) + it.welcomeBonuses) }
            showSnackbar("Welcome bonus tracker added")
            return
        }
        viewModelScope.launch {
            repository.addWelcomeBonus(wb)
                .onSuccess { showSnackbar("Welcome bonus tracker saved") }
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Failed to save tracker" }
        }
    }

    fun updateWelcomeBonus(bonusId: String, qualifyingSpend: Double, bonusReceived: Boolean) {
        if (_isDemoMode.value) {
            _demoData.update { data ->
                data.copy(welcomeBonuses = data.welcomeBonuses.map {
                    if (it.id == bonusId) it.copy(qualifyingSpend = qualifyingSpend, bonusReceived = bonusReceived) else it
                })
            }
            showSnackbar("Welcome bonus progress updated")
            return
        }
        viewModelScope.launch {
            repository.updateWelcomeBonusProgress(bonusId, qualifyingSpend, bonusReceived)
                .onSuccess { showSnackbar("Bonus progress updated") }
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Failed to update bonus" }
        }
    }

    // --- Benefits ---

    fun addBenefit(benefit: CardBenefit) {
        if (_isDemoMode.value) {
            val saved = benefit.copy(id = "demo_ben_${UUID.randomUUID().toString().take(8)}", userId = "demo")
            _demoData.update { it.copy(benefits = listOf(saved) + it.benefits) }
            showSnackbar("Benefit added")
            return
        }
        viewModelScope.launch {
            repository.addBenefit(benefit)
                .onSuccess { showSnackbar("Card benefit saved") }
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Failed to save benefit" }
        }
    }

    fun updateBenefitUsage(benefitId: String, usedValue: Double) {
        if (_isDemoMode.value) {
            _demoData.update { data ->
                data.copy(benefits = data.benefits.map {
                    if (it.id == benefitId) it.copy(usedValue = usedValue) else it
                })
            }
            showSnackbar("Benefit usage updated")
            return
        }
        viewModelScope.launch {
            repository.updateBenefitUsage(benefitId, usedValue)
                .onSuccess { showSnackbar("Benefit usage saved") }
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Failed to update benefit" }
        }
    }

    // --- Subscriptions ---

    fun addSubscription(sub: SubscriptionItem) {
        if (_isDemoMode.value) {
            val saved = sub.copy(id = "demo_sub_${UUID.randomUUID().toString().take(8)}", userId = "demo")
            _demoData.update { it.copy(subscriptions = listOf(saved) + it.subscriptions) }
            showSnackbar("Subscription added")
            return
        }
        viewModelScope.launch {
            repository.addSubscription(sub)
                .onSuccess { showSnackbar("Subscription saved") }
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Failed to save subscription" }
        }
    }

    fun toggleSubscription(subId: String, active: Boolean) {
        if (_isDemoMode.value) {
            _demoData.update { data ->
                data.copy(subscriptions = data.subscriptions.map {
                    if (it.id == subId) it.copy(active = active) else it
                })
            }
            return
        }
        viewModelScope.launch {
            repository.toggleSubscriptionActive(subId, active)
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Failed to update subscription" }
        }
    }

    // --- Family Management ---

    fun inviteFamilyMember(member: FamilyMember) {
        if (_isDemoMode.value) {
            val saved = member.copy(id = "demo_fam_${UUID.randomUUID().toString().take(8)}", userId = "demo")
            _demoData.update { it.copy(familyMembers = listOf(saved) + it.familyMembers) }
            showSnackbar("Invited ${member.memberName} (Demo)")
            return
        }
        viewModelScope.launch {
            repository.addFamilyMember(member)
                .onSuccess { showSnackbar("Household member invitation recorded") }
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Failed to invite member" }
        }
    }

    fun updateFamilyRole(memberId: String, role: String, inviteStatus: String) {
        if (_isDemoMode.value) {
            _demoData.update { data ->
                data.copy(familyMembers = data.familyMembers.map {
                    if (it.id == memberId) it.copy(role = role, inviteStatus = inviteStatus) else it
                })
            }
            showSnackbar("Member permissions updated")
            return
        }
        viewModelScope.launch {
            repository.updateFamilyMemberRole(memberId, role, inviteStatus)
                .onSuccess { showSnackbar("Member permissions saved") }
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Failed to update member" }
        }
    }

    // --- Reminders ---

    fun updateReminder(reminder: ReminderItem, read: Boolean, snoozedUntil: String, resolved: Boolean) {
        if (_isDemoMode.value) {
            _demoData.update { data ->
                data.copy(reminders = data.reminders.map {
                    if (it.id == reminder.id) it.copy(read = read, snoozedUntil = snoozedUntil, resolved = resolved) else it
                })
            }
            return
        }
        viewModelScope.launch {
            repository.updateReminderState(reminder.id, read, snoozedUntil, resolved)
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Failed to update reminder" }
        }
    }

    private fun syncDeviceAlarms(cards: List<CreditCard>, reminderDaysCsv: String): AlarmScheduleSummary {
        val ctx = appContext ?: return AlarmScheduleSummary()
        val profile = uiState.value.portfolio.profile
        val summary = PaymentReminderScheduler.reschedulePaymentAlarms(
            context = ctx,
            cards = cards,
            reminderDaysCsv = reminderDaysCsv,
            timeZoneId = profile.timeZoneId,
            dateFormatPreference = profile.dateFormatPreference,
            countryCode = profile.homeCountryCode
        )
        _alarmSummary.value = summary
        return summary
    }

    fun resyncDevicePaymentAlarms() {
        val portfolio = uiState.value.portfolio
        lastSyncedAlarmKey = null
        syncDeviceAlarms(portfolio.cards, portfolio.profile.reminderDaysCsv)
    }

    fun sendTestPaymentNotification() {
        val ctx = appContext ?: return
        if (!PaymentReminderScheduler.hasNotificationPermission(ctx)) {
            showSnackbar("Grant notification permission first to receive phone alerts.")
            return
        }
        val upcomingCard = uiState.value.portfolio.cards
            .filter { it.activeTracking && !it.paymentStatus.equals("PAID", ignoreCase = true) }
            .sortedBy { it.paymentDueDate.ifBlank { "9999-12-31" } }
            .firstOrNull()

        val title = if (upcomingCard != null) {
            "Payment Alert Preview: ${upcomingCard.cardName}"
        } else {
            "CardWise Payment Alerts Active"
        }
        val body = if (upcomingCard != null) {
            val bal = CardWiseEngine.formatMoney(upcomingCard.statementBalance, upcomingCard.currency)
            val due = upcomingCard.paymentDueDate.ifBlank { "upcoming cycle" }
            "Statement balance $bal due $due. Reminders are armed for ${uiState.value.portfolio.profile.reminderDaysCsv} day(s) before due at 9:00 AM."
        } else {
            "Phone alerts are active! Add a card or import a statement to schedule automatic reminders ${uiState.value.portfolio.profile.reminderDaysCsv} day(s) before due."
        }
        val sent = PaymentReminderScheduler.sendPaymentNotificationNow(ctx, 9001, title, body)
        showSnackbar(if (sent) "Test notification sent — check your phone shade" else "Could not display notification")
    }

    fun generateSmartReminders() {
        val portfolio = uiState.value.portfolio
        val existingKeys = portfolio.reminders.map { "${it.cardId}|${it.reminderType}|${it.dueDate}" }.toSet()
        val generated = mutableListOf<ReminderItem>()

        portfolio.cards.filter { it.activeTracking && it.paymentStatus != "PAID" }.forEach { card ->
            val days = CardWiseEngine.daysUntil(card.paymentDueDate)
            if (days != null && days <= 7) {
                val key = "${card.id}|PAYMENT_DUE|${card.paymentDueDate}"
                if (key !in existingKeys) {
                    val label = if (days < 0) "Overdue by ${-days}d" else if (days == 0L) "Due Today" else "Due in ${days}d"
                    generated.add(
                        ReminderItem(
                            id = "rem_${UUID.randomUUID().toString().take(8)}",
                            userId = if (_isDemoMode.value) "demo" else currentUserId,
                            cardId = card.id,
                            title = "$label: ${card.cardName}",
                            message = "Statement balance ${CardWiseEngine.formatMoney(card.statementBalance, card.currency)} (min ${CardWiseEngine.formatMoney(card.minimumPaymentDue, card.currency)}) due ${card.paymentDueDate}.",
                            reminderType = "PAYMENT_DUE",
                            dueDate = card.paymentDueDate
                        )
                    )
                }
            }
        }

        val alarmSummary = syncDeviceAlarms(portfolio.cards, portfolio.profile.reminderDaysCsv)

        if (generated.isEmpty()) {
            val alertText = if (alarmSummary.scheduledCount > 0) {
                "Reminders synced • ${alarmSummary.scheduledCount} phone alert(s) scheduled"
            } else {
                "All reminders are already up to date"
            }
            showSnackbar(alertText)
            return
        }

        if (_isDemoMode.value) {
            _demoData.update { it.copy(reminders = generated + it.reminders) }
            showSnackbar("Generated ${generated.size} reminder(s) & ${alarmSummary.scheduledCount} phone alert(s)")
            return
        }
        viewModelScope.launch {
            generated.forEach { repository.addReminder(it) }
            showSnackbar("Synced ${generated.size} reminder(s) & ${alarmSummary.scheduledCount} phone alert(s)")
        }
    }

    // --- Statement Extraction (PDF/CSV/Excel/OFX via Local Parser + Gemini AI + Review Confirmation) ---

    fun analyzeUploadedStatement(fileName: String, mimeType: String, fileBytes: ByteArray) {
        viewModelScope.launch {
            _isExtractingStatement.value = true
            _statementError.value = null
            _statementDraft.value = null
            try {
                val portfolio = uiState.value.portfolio
                val existingTx = portfolio.transactions
                val rules = portfolio.merchantRules
                val cards = portfolio.cards
                val fileHash = StatementFileParser.sha256Hex(fileBytes)
                val priorUpload = portfolio.statementUploads.firstOrNull {
                    it.fileHash.isNotBlank() && it.fileHash == fileHash
                }
                val duplicateFileWarning = priorUpload?.let {
                    "Duplicate statement detected: '${it.fileName}' was already uploaded on ${it.uploadDate} (${it.importedCount} imported)."
                }

                val format = StatementFileParser.detectFileFormat(fileName, mimeType, fileBytes)
                val rawDraft: ExtractedStatementDraft = if (format != "PDF") {
                    val structured = withContext(Dispatchers.Default) {
                        StatementFileParser.parseStructuredTabularStatement(
                            fileName = fileName,
                            mimeType = mimeType,
                            fileBytes = fileBytes,
                            existingTransactions = existingTx,
                            merchantRules = rules,
                            defaultCountryCode = portfolio.profile.countryCode,
                            defaultCurrency = portfolio.profile.effectiveDisplayCurrency
                        )
                    }
                    structured ?: aiService.extractStatement(
                        fileName = fileName,
                        mimeType = mimeType,
                        fileBytes = fileBytes,
                        existingCardNames = cards.map { it.cardName }
                    )
                } else {
                    aiService.extractStatement(
                        fileName = fileName,
                        mimeType = mimeType,
                        fileBytes = fileBytes,
                        existingCardNames = cards.map { it.cardName }
                    )
                }

                // Apply custom merchant rules, 26-category classifier, and duplicate detection
                val enrichedTxs = rawDraft.transactions.map { item ->
                    val classified = ExpenseIntelligenceEngine.classifyAndNormalize(
                        rawDescription = item.originalDescription.ifBlank { item.merchant },
                        explicitCategory = item.category,
                        explicitType = item.type,
                        customRules = rules
                    )
                    val dupReason = if (item.potentialDuplicate && item.potentialDuplicateReason.isNotBlank()) {
                        item.potentialDuplicateReason
                    } else {
                        ExpenseIntelligenceEngine.findDuplicateForDraft(
                            merchant = classified.normalizedMerchant,
                            originalDescription = item.originalDescription,
                            amount = item.amount,
                            date = item.date,
                            pending = item.pending,
                            existingTransactions = existingTx
                        )
                    }
                    item.copy(
                        merchant = classified.normalizedMerchant.take(100),
                        category = classified.category,
                        type = classified.transactionType,
                        potentialDuplicate = dupReason != null,
                        potentialDuplicateReason = dupReason.orEmpty(),
                        needsReview = item.needsReview || classified.category == "OTHER" || dupReason != null,
                        selected = dupReason == null && item.selected
                    )
                }

                val (matchedCard, confidentMatch) = matchCardFromStatement(
                    cards = cards,
                    lastFour = rawDraft.lastFourDigits,
                    bankName = rawDraft.bankName,
                    cardName = rawDraft.cardName
                )

                _statementDraft.value = rawDraft.copy(
                    fileFormat = format,
                    fileHash = fileHash,
                    transactions = enrichedTxs,
                    duplicateUploadWarning = duplicateFileWarning,
                    suggestedCardId = matchedCard?.id,
                    cardMatchedConfidently = confidentMatch
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Statement extraction timed out", e)
                _statementError.value = "Statement analysis timed out. Try a smaller file or CSV/Excel export."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Statement extraction failed", e)
                _statementError.value = e.localizedMessage ?: "Unable to extract statement. Check file format."
            } finally {
                _isExtractingStatement.value = false
            }
        }
    }

    private fun matchCardFromStatement(
        cards: List<CreditCard>,
        lastFour: String?,
        bankName: String?,
        cardName: String?
    ): Pair<CreditCard?, Boolean> {
        if (cards.isEmpty()) return null to false
        if (!lastFour.isNullOrBlank()) {
            val clean4 = lastFour.filter { it.isDigit() }.takeLast(4)
            val byLast4 = cards.firstOrNull { it.lastFourDigits == clean4 }
            if (byLast4 != null) return byLast4 to true
        }
        val bLower = bankName.orEmpty().lowercase(Locale.US)
        val cLower = cardName.orEmpty().lowercase(Locale.US)
        val byName = cards.firstOrNull { card ->
            val bankOk = bLower.isNotBlank() && card.bankName.lowercase(Locale.US) in bLower
            val nameOk = cLower.isNotBlank() && (
                card.cardName.lowercase(Locale.US) in cLower ||
                    cLower in card.cardName.lowercase(Locale.US)
                )
            bankOk && nameOk
        }
        if (byName != null) return byName to true
        val byBank = if (bLower.isNotBlank()) cards.filter { it.bankName.lowercase(Locale.US) in bLower } else emptyList()
        if (byBank.size == 1) return byBank.first() to false
        return cards.firstOrNull() to false
    }

    fun toggleDraftTransaction(index: Int) {
        _statementDraft.update { draft ->
            if (draft == null) return@update null
            val updated = draft.transactions.mapIndexed { i, tx ->
                if (i == index) tx.copy(selected = !tx.selected) else tx
            }
            draft.copy(transactions = updated)
        }
    }

    fun updateDraftTransactionCategory(index: Int, category: String) {
        _statementDraft.update { draft ->
            if (draft == null) return@update null
            val updated = draft.transactions.mapIndexed { i, tx ->
                if (i == index) tx.copy(category = CardCategories.normalize(category), needsReview = false) else tx
            }
            draft.copy(transactions = updated)
        }
    }

    fun dismissStatementDraft() {
        _statementDraft.value = null
        _statementError.value = null
    }

    fun reportStatementError(message: String) {
        _statementError.value = message
    }

    fun confirmStatementImport(
        targetCard: CreditCard,
        applyBalanceUpdate: Boolean,
        summaryEdits: StatementSummaryEdits? = null
    ) {
        val draft = _statementDraft.value ?: return
        val selected = draft.transactions.filter { it.selected }
        val dupSkipped = draft.transactions.count { !it.selected && it.potentialDuplicate }
        val reviewNeeded = selected.count { it.needsReview || it.category == "OTHER" }
        val importId = "imp_${UUID.randomUUID().toString().take(8)}"
        val rules = uiState.value.portfolio.merchantRules

        viewModelScope.launch {
            val newTransactions = selected.map { item ->
                val ruleMatch = rules.firstOrNull {
                    it.active && it.matchPattern.isNotBlank() &&
                        it.matchPattern.lowercase(Locale.US) in item.originalDescription.lowercase(Locale.US)
                }
                val normType = CardTransactionTypes.normalize(item.type)
                val earnedPts = if (CardTransactionTypes.isPurchaseSpending(normType)) {
                    (item.amount * targetCard.baseRewardRate).toLong()
                } else 0L
                CardTransaction(
                    id = "imp_tx_${UUID.randomUUID().toString().take(8)}",
                    userId = if (_isDemoMode.value) "demo" else currentUserId,
                    cardId = targetCard.id,
                    cardName = targetCard.cardName,
                    bankName = targetCard.bankName,
                    lastFourDigits = targetCard.lastFourDigits,
                    merchant = item.merchant,
                    originalDescription = item.originalDescription.ifBlank { item.merchant },
                    amount = item.amount,
                    currency = targetCard.currency,
                    category = CardCategories.normalize(item.category),
                    subcategory = ruleMatch?.defaultSubcategory.orEmpty(),
                    transactionDate = item.date,
                    postingDate = item.postingDate.ifBlank { item.date },
                    transactionType = normType,
                    statementPeriod = draft.statementPeriod.orEmpty(),
                    importId = importId,
                    rewardPointsEarned = earnedPts,
                    cashbackEarned = 0.0,
                    alertStatus = "NONE",
                    alertReason = "",
                    notes = "Imported from ${draft.fileName}",
                    businessExpense = ruleMatch?.businessDefault ?: false,
                    reviewed = !item.needsReview && item.category != "OTHER",
                    pendingStatus = if (item.pending) "PENDING" else "POSTED",
                    dataSource = if (_isDemoMode.value) "DEMO" else "IMPORTED"
                )
            }

            val uploadRecord = StatementUploadRecord(
                id = importId,
                userId = if (_isDemoMode.value) "demo" else currentUserId,
                fileName = draft.fileName,
                fileFormat = draft.fileFormat,
                fileHash = draft.fileHash,
                bankName = targetCard.bankName,
                cardId = targetCard.id,
                cardName = targetCard.cardName,
                lastFourDigits = targetCard.lastFourDigits,
                statementPeriod = draft.statementPeriod.orEmpty(),
                openingBalance = draft.openingBalance ?: 0.0,
                closingBalance = draft.closingBalance ?: draft.statementBalance ?: 0.0,
                uploadDate = CardWiseEngine.todayIso(),
                extractedCount = draft.transactions.size,
                importedCount = newTransactions.size,
                duplicatesSkippedCount = dupSkipped,
                reviewRequiredCount = reviewNeeded,
                status = when {
                    draft.duplicateUploadWarning != null && newTransactions.isEmpty() -> "DUPLICATE_FILE"
                    newTransactions.size < draft.transactions.size -> "PARTIAL"
                    else -> "IMPORTED"
                },
                notes = draft.extractionNote.take(300)
            )

            val editedBal = summaryEdits?.statementBalance ?: draft.statementBalance
            val editedLimit = summaryEdits?.creditLimit ?: draft.creditLimit
            val editedMinPay = summaryEdits?.minimumPaymentDue ?: draft.minimumPaymentDue
            val editedDueDate = summaryEdits?.paymentDueDate?.takeIf { it.isNotBlank() } ?: draft.paymentDueDate
            val editedPoints = summaryEdits?.pointsBalance ?: draft.pointsBalance
            val editedProgram = summaryEdits?.rewardProgram?.takeIf { it.isNotBlank() } ?: draft.rewardProgram

            val hasSummaryUpdates = editedBal != null ||
                editedDueDate != null ||
                editedLimit != null ||
                draft.availableCredit != null ||
                editedPoints != null ||
                editedMinPay != null ||
                draft.pointsEarnedThisPeriod != null

            val updatedCard = if (applyBalanceUpdate && hasSummaryUpdates) {
                val stmtBal = editedBal ?: targetCard.statementBalance
                val nextLimit = editedLimit?.takeIf { it > 0.0 }
                    ?: if (draft.availableCredit != null && editedBal != null) {
                        draft.availableCredit + editedBal
                    } else {
                        targetCard.creditLimit
                    }
                targetCard.copy(
                    creditLimit = nextLimit,
                    currentBalance = if (editedBal != null) stmtBal else targetCard.currentBalance,
                    statementBalance = stmtBal,
                    minimumPaymentDue = editedMinPay ?: targetCard.minimumPaymentDue,
                    paymentDueDate = editedDueDate ?: targetCard.paymentDueDate,
                    paymentStatus = if (editedBal != null) {
                        if (stmtBal > 0.0) "PENDING" else "PAID"
                    } else {
                        targetCard.paymentStatus
                    },
                    pointsBalance = editedPoints ?: targetCard.pointsBalance,
                    pointsEarnedMonth = draft.pointsEarnedThisPeriod ?: targetCard.pointsEarnedMonth,
                    pointsRedeemed = draft.pointsRedeemedThisPeriod ?: targetCard.pointsRedeemed,
                    rewardProgram = if (targetCard.rewardProgram.isBlank() && !editedProgram.isNullOrBlank()) {
                        editedProgram
                    } else {
                        targetCard.rewardProgram
                    },
                    dataSource = "IMPORTED"
                )
            } else null

            if (_isDemoMode.value) {
                _demoData.update { data ->
                    data.copy(
                        transactions = newTransactions + data.transactions,
                        statementUploads = listOf(uploadRecord) + data.statementUploads,
                        cards = if (updatedCard != null) data.cards.map { if (it.id == targetCard.id) updatedCard else it } else data.cards
                    )
                }
            } else {
                newTransactions.forEach { repository.addTransaction(it) }
                repository.addStatementUpload(uploadRecord)
                if (updatedCard != null) {
                    repository.saveCard(updatedCard, isEdit = true)
                    if (updatedCard.cardImageUrl.isBlank() || updatedCard.annualFee == 0.0 || updatedCard.cardColorHex.equals("#1E3A5F", ignoreCase = true)) {
                        attemptedEnrichmentIds.add(updatedCard.id)
                        enrichCardInBackground(updatedCard, forceFeeOverride = updatedCard.annualFee == 0.0)
                    }
                }
            }

            _statementDraft.value = null
            showSnackbar("Imported ${newTransactions.size} tx (${dupSkipped} dup skipped) to ${targetCard.cardName}")
        }
    }

    fun confirmStatementImportToNewCard(newCard: CreditCard) {
        val draft = _statementDraft.value ?: return
        val selected = draft.transactions.filter { it.selected }
        val dupSkipped = draft.transactions.count { !it.selected && it.potentialDuplicate }
        val reviewNeeded = selected.count { it.needsReview || it.category == "OTHER" }
        val importId = "imp_${UUID.randomUUID().toString().take(8)}"

        viewModelScope.launch {
            val resolvedCountry = CountryCurrencyCatalog.normalizeCountryCode(
                newCard.countryCode.ifBlank { draft.countryCode ?: uiState.value.portfolio.profile.homeCountryCode }
            )
            val resolvedCurrency = CountryCurrencyCatalog.normalizeCurrencyCode(
                newCard.currency.ifBlank { draft.currency ?: CountryCurrencyCatalog.findCountry(resolvedCountry).defaultCurrencyCode }
            )
            val reconciledNewCard = RewardCalculationEngine.reconcileCardWithCatalog(
                newCard.copy(
                    countryCode = resolvedCountry,
                    currency = resolvedCurrency,
                    cardImageUrl = ""
                )
            )

            val cardId = if (_isDemoMode.value) {
                "demo_card_${UUID.randomUUID().toString().take(8)}"
            } else {
                val result = repository.saveCard(reconciledNewCard.copy(dataSource = "IMPORTED"), isEdit = false)
                result.getOrElse { err ->
                    _errorMessage.value = err.localizedMessage ?: "Failed to create card from statement"
                    return@launch
                }
            }

            val savedCard = reconciledNewCard.copy(
                id = cardId,
                userId = if (_isDemoMode.value) "demo" else currentUserId,
                dataSource = if (_isDemoMode.value) "DEMO" else "IMPORTED"
            )

            val newTransactions = selected.map { item ->
                val normType = CardTransactionTypes.normalize(item.type)
                CardTransaction(
                    id = "imp_tx_${UUID.randomUUID().toString().take(8)}",
                    userId = if (_isDemoMode.value) "demo" else currentUserId,
                    cardId = cardId,
                    cardName = savedCard.cardName,
                    bankName = savedCard.bankName,
                    lastFourDigits = savedCard.lastFourDigits,
                    merchant = item.merchant,
                    originalDescription = item.originalDescription.ifBlank { item.merchant },
                    amount = item.amount,
                    currency = savedCard.currency,
                    category = CardCategories.normalize(item.category),
                    transactionDate = item.date,
                    postingDate = item.postingDate.ifBlank { item.date },
                    transactionType = normType,
                    statementPeriod = draft.statementPeriod.orEmpty(),
                    importId = importId,
                    rewardPointsEarned = if (CardTransactionTypes.isPurchaseSpending(normType)) (item.amount * savedCard.baseRewardRate).toLong() else 0L,
                    cashbackEarned = 0.0,
                    alertStatus = "NONE",
                    alertReason = "",
                    notes = "Imported from ${draft.fileName}",
                    reviewed = !item.needsReview && item.category != "OTHER",
                    pendingStatus = if (item.pending) "PENDING" else "POSTED",
                    dataSource = if (_isDemoMode.value) "DEMO" else "IMPORTED"
                )
            }

            val uploadRecord = StatementUploadRecord(
                id = importId,
                userId = if (_isDemoMode.value) "demo" else currentUserId,
                fileName = draft.fileName,
                fileFormat = draft.fileFormat,
                fileHash = draft.fileHash,
                bankName = savedCard.bankName,
                cardId = cardId,
                cardName = savedCard.cardName,
                lastFourDigits = savedCard.lastFourDigits,
                statementPeriod = draft.statementPeriod.orEmpty(),
                openingBalance = draft.openingBalance ?: 0.0,
                closingBalance = draft.closingBalance ?: draft.statementBalance ?: 0.0,
                uploadDate = CardWiseEngine.todayIso(),
                extractedCount = draft.transactions.size,
                importedCount = newTransactions.size,
                duplicatesSkippedCount = dupSkipped,
                reviewRequiredCount = reviewNeeded,
                status = "IMPORTED",
                notes = draft.extractionNote.take(300)
            )

            if (_isDemoMode.value) {
                _demoData.update { data ->
                    data.copy(
                        cards = listOf(savedCard) + data.cards,
                        transactions = newTransactions + data.transactions,
                        statementUploads = listOf(uploadRecord) + data.statementUploads
                    )
                }
            } else {
                newTransactions.forEach { repository.addTransaction(it) }
                repository.addStatementUpload(uploadRecord)
                attemptedEnrichmentIds.add(cardId)
                enrichCardInBackground(savedCard, forceFeeOverride = savedCard.annualFee == 0.0)
            }

            _statementDraft.value = null
            showSnackbar("Created ${savedCard.cardName} and imported ${newTransactions.size} transaction(s)")
        }
    }

    // --- Smart Expense Tracker & Spending Intelligence Actions ---

    fun setExpenseSubPage(page: ExpenseSubPage) {
        val current = _expenseSubPage.value
        if (current != page) {
            _expenseSubPageIsForward.value = page.ordinal >= current.ordinal
            _expenseSubPage.value = page
        }
    }

    fun updateExpenseFilter(transform: (ExpenseFilter) -> ExpenseFilter) {
        _expenseFilter.update(transform)
    }

    fun clearExpenseFilter() {
        _expenseFilter.value = ExpenseFilter()
    }

    fun updateTransactionFull(tx: CardTransaction) {
        if (_isDemoMode.value) {
            _demoData.update { data ->
                data.copy(transactions = data.transactions.map { if (it.id == tx.id) tx else it })
            }
            showSnackbar("Transaction updated (Demo)")
            return
        }
        viewModelScope.launch {
            repository.updateTransaction(tx)
                .onSuccess { showSnackbar("Transaction updated") }
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Failed to update transaction" }
        }
    }

    fun deleteTransactionAudit(tx: CardTransaction) {
        val softDeleted = tx.copy(deletedAudit = true, excludeFromAnalytics = true, notes = "${tx.notes} [Removed]".trim())
        updateTransactionFull(softDeleted)
    }

    fun mergeDuplicatePair(pair: DuplicateTransactionPair, keepPrimary: Boolean = true) {
        val winner = if (keepPrimary) pair.primary else pair.duplicate
        val dropped = if (keepPrimary) pair.duplicate else pair.primary
        val cleanedWinner = winner.copy(pendingStatus = "POSTED", alertStatus = "LEGITIMATE", reviewed = true)
        val softDropped = dropped.copy(deletedAudit = true, excludeFromAnalytics = true, alertStatus = "DISMISSED", notes = "Merged into ${winner.id}")

        if (_isDemoMode.value) {
            _demoData.update { data ->
                data.copy(transactions = data.transactions.map {
                    when (it.id) {
                        cleanedWinner.id -> cleanedWinner
                        softDropped.id -> softDropped
                        else -> it
                    }
                })
            }
            showSnackbar("Merged duplicate charge cleanly")
            return
        }
        viewModelScope.launch {
            repository.updateTransaction(cleanedWinner)
            repository.updateTransaction(softDropped)
            showSnackbar("Duplicate charge merged")
        }
    }

    fun bulkUpdateTransactions(
        txIds: Set<String>,
        newCategory: String? = null,
        addTag: String? = null,
        markReviewed: Boolean? = null,
        excludeFromAnalytics: Boolean? = null,
        deletedAudit: Boolean? = null
    ) {
        val targets = uiState.value.portfolio.transactions.filter { it.id in txIds }
        if (targets.isEmpty()) return

        if (_isDemoMode.value) {
            _demoData.update { data ->
                data.copy(transactions = data.transactions.map { tx ->
                    if (tx.id !in txIds) tx else {
                        var next = tx
                        if (newCategory != null) next = next.copy(category = CardCategories.normalize(newCategory), splitJson = "")
                        if (!addTag.isNullOrBlank()) {
                            val tags = (next.tagsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() } + addTag.trim()).distinct()
                            next = next.copy(tagsCsv = tags.joinToString(", ").take(250))
                        }
                        if (markReviewed != null) next = next.copy(reviewed = markReviewed)
                        if (excludeFromAnalytics != null) next = next.copy(excludeFromAnalytics = excludeFromAnalytics)
                        if (deletedAudit != null) next = next.copy(deletedAudit = deletedAudit)
                        next
                    }
                })
            }
            showSnackbar("Updated ${targets.size} transaction(s)")
            return
        }

        viewModelScope.launch {
            repository.batchUpdateTransactions(targets, newCategory, addTag, markReviewed, excludeFromAnalytics, deletedAudit)
                .onSuccess { count -> showSnackbar("Updated $count transaction(s)") }
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Bulk update failed" }
        }
    }

    fun saveBudget(budget: ExpenseBudget, isEdit: Boolean) {
        val normCurrency = CountryCurrencyCatalog.normalizeCurrencyCode(
            budget.currency.ifBlank { uiState.value.portfolio.profile.effectiveDisplayCurrency }
        )
        val normalizedBudget = budget.copy(currency = normCurrency)
        if (_isDemoMode.value) {
            val id = if (isEdit && budget.id.isNotBlank()) budget.id else "demo_bud_${UUID.randomUUID().toString().take(8)}"
            val saved = normalizedBudget.copy(id = id, userId = "demo")
            _demoData.update { data ->
                val list = if (isEdit) data.budgets.map { if (it.id == id) saved else it } else listOf(saved) + data.budgets
                data.copy(budgets = list)
            }
            showSnackbar("Budget saved (Demo)")
            return
        }
        viewModelScope.launch {
            repository.saveBudget(normalizedBudget, isEdit)
                .onSuccess { showSnackbar("Budget saved") }
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Failed to save budget" }
        }
    }

    fun deleteBudget(budgetId: String) {
        if (_isDemoMode.value) {
            _demoData.update { data -> data.copy(budgets = data.budgets.filterNot { it.id == budgetId }) }
            showSnackbar("Budget deleted")
            return
        }
        viewModelScope.launch {
            repository.deleteBudget(budgetId)
                .onSuccess { showSnackbar("Budget deleted") }
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Failed to delete budget" }
        }
    }

    fun saveMerchantRule(rule: MerchantRule, isEdit: Boolean) {
        if (_isDemoMode.value) {
            val id = if (isEdit && rule.id.isNotBlank()) rule.id else "demo_rule_${UUID.randomUUID().toString().take(8)}"
            val saved = rule.copy(id = id, userId = "demo")
            _demoData.update { data ->
                val list = if (isEdit) data.merchantRules.map { if (it.id == id) saved else it } else listOf(saved) + data.merchantRules
                data.copy(merchantRules = list)
            }
            showSnackbar("Merchant rule saved (Demo)")
            return
        }
        viewModelScope.launch {
            repository.saveMerchantRule(rule, isEdit)
                .onSuccess { showSnackbar("Merchant rule saved") }
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Failed to save merchant rule" }
        }
    }

    fun deleteMerchantRule(ruleId: String) {
        if (_isDemoMode.value) {
            _demoData.update { data -> data.copy(merchantRules = data.merchantRules.filterNot { it.id == ruleId }) }
            showSnackbar("Merchant rule deleted")
            return
        }
        viewModelScope.launch {
            repository.deleteMerchantRule(ruleId)
                .onSuccess { showSnackbar("Merchant rule removed") }
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Failed to remove rule" }
        }
    }

    fun confirmRecurringCandidate(candidate: DetectedRecurringCandidate) {
        val matchedCardCurrency = uiState.value.portfolio.cards
            .firstOrNull { it.id == candidate.cardId }?.currency
            ?: uiState.value.portfolio.profile.effectiveDisplayCurrency
        addSubscription(
            SubscriptionItem(
                userId = if (_isDemoMode.value) "demo" else currentUserId,
                cardId = candidate.cardId,
                cardName = candidate.cardName,
                merchant = candidate.merchant,
                amount = candidate.typicalAmount,
                previousAmount = candidate.previousAmount,
                currency = CountryCurrencyCatalog.normalizeCurrencyCode(matchedCardCurrency),
                frequency = candidate.frequency,
                nextBillingDate = candidate.nextExpectedDate,
                active = true
            )
        )
    }

    fun generateExpenseAiReport(customQuestion: String? = null) {
        if (_isGeneratingExpenseReport.value) return
        _isGeneratingExpenseReport.value = true
        _expenseAiReport.value = ""
        viewModelScope.launch {
            try {
                val state = uiState.value
                val p = state.portfolio
                val filtered = ExpenseIntelligenceEngine.filterTransactions(p.transactions, p.cards, state.expenseFilter)
                val focusLabel = buildString {
                    append(state.expenseFilter.dateRange.label)
                    if (state.expenseFilter.selectedCardIds.isNotEmpty()) append(" • ${state.expenseFilter.selectedCardIds.size} card(s)")
                    if (state.expenseFilter.selectedBanks.isNotEmpty()) append(" • ${state.expenseFilter.selectedBanks.joinToString()}")
                }
                val result = aiService.streamExpenseIntelligenceReport(
                    focusTitle = focusLabel,
                    filteredTransactions = filtered,
                    cards = p.cards,
                    budgets = p.budgets,
                    subscriptions = p.subscriptions,
                    isDemoMode = state.isDemoMode,
                    customQuestion = customQuestion,
                    onChunk = { chunk -> _expenseAiReport.value = chunk }
                )
                if (result.isNotBlank()) _expenseAiReport.value = result
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Expense AI report failed", e)
                _expenseAiReport.value = "Unable to generate AI insight: ${e.localizedMessage ?: "Try again in a moment."}"
            } finally {
                _isGeneratingExpenseReport.value = false
            }
        }
    }

    fun exportExpenseReportToStream(
        reportType: ExpenseReportType,
        format: ExpenseExportFormat,
        outputStream: OutputStream
    ) {
        viewModelScope.launch {
            try {
                val state = uiState.value
                val p = state.portfolio
                val filtered = ExpenseIntelligenceEngine.filterTransactions(p.transactions, p.cards, state.expenseFilter)
                withContext(Dispatchers.IO) {
                    outputStream.use { out ->
                        ExpenseReportExporter.exportToStream(
                            reportType = reportType,
                            format = format,
                            outputStream = out,
                            cards = p.cards,
                            transactions = filtered,
                            budgets = p.budgets,
                            subscriptions = p.subscriptions,
                            merchantRules = p.merchantRules,
                            displayCurrency = p.profile.effectiveDisplayCurrency,
                            fxRatesFromUsd = state.fxSnapshot.ratesFromUsd,
                            usdToInrRate = p.profile.usdToInrRate
                        )
                    }
                }
                showSnackbar("Exported ${reportType.title} (${format.label})")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Expense export failed", e)
                _errorMessage.value = "Export failed: ${e.localizedMessage ?: "Could not write file"}"
            }
        }
    }

    // --- AI Financial Assistant (Firebase AI Logic Streaming) ---

    fun stopAiResponse() {
        activeAiJob?.cancel()
        activeAiJob = null
        _aiMessages.update { list ->
            list.map { msg ->
                if (msg.isStreaming) {
                    val cleaned = msg.text.ifBlank { "Stopped generating." }
                    msg.copy(text = cleaned, isStreaming = false)
                } else {
                    msg
                }
            }
        }
        _isAiResponding.value = false
    }

    fun sendAiQuestion(question: String) {
        val trimmed = question.trim()
        if (trimmed.isBlank()) return
        if (_isAiResponding.value) {
            stopAiResponse()
        }

        val tzId = uiState.value.portfolio.profile.timeZoneId
        val timeFmt = SimpleDateFormat("h:mm a", Locale.getDefault()).apply {
            if (tzId.isNotBlank() && tzId != "AUTO") timeZone = TimeZone.getTimeZone(tzId)
        }
        val timeLabel = timeFmt.format(Date())
        val userMsg = AiChatMessage(
            id = "u_${UUID.randomUUID().toString().take(8)}",
            isUser = true,
            text = trimmed,
            timestampLabel = timeLabel
        )
        val assistantMsgId = "a_${UUID.randomUUID().toString().take(8)}"
        val placeholderMsg = AiChatMessage(
            id = assistantMsgId,
            isUser = false,
            text = "",
            timestampLabel = timeLabel,
            isStreaming = true
        )

        _aiMessages.update { list ->
            list.map { if (it.isStreaming) it.copy(isStreaming = false) else it } + userMsg + placeholderMsg
        }
        _isAiResponding.value = true

        activeAiJob = viewModelScope.launch {
            var latestPartial = ""
            try {
                val portfolioSnapshot = uiState.value.portfolio
                val demoFlag = uiState.value.isDemoMode
                val fullReply = aiService.streamFinancialAnswer(
                    question = trimmed,
                    history = aiHistory.toList(),
                    portfolioData = portfolioSnapshot,
                    isDemoMode = demoFlag,
                    onChunk = { accumulated ->
                        latestPartial = accumulated
                        _aiMessages.update { list ->
                            list.map { msg ->
                                if (msg.id == assistantMsgId) msg.copy(text = accumulated, isStreaming = true) else msg
                            }
                        }
                    }
                )
                val finalReply = fullReply.ifBlank { latestPartial }.trim()
                if (finalReply.isNotBlank()) {
                    aiHistory.add(content("user") { text(trimmed) })
                    aiHistory.add(content("model") { text(finalReply) })
                    if (aiHistory.size > 16) {
                        aiHistory.removeAt(0)
                        aiHistory.removeAt(0)
                    }
                    _aiMessages.update { list ->
                        list.map { msg ->
                            if (msg.id == assistantMsgId) msg.copy(text = finalReply, isStreaming = false) else msg
                        }
                    }
                } else {
                    _aiMessages.update { list ->
                        list.map { msg ->
                            if (msg.id == assistantMsgId) msg.copy(
                                text = "I received an empty response. Please try rephrasing your question.",
                                isStreaming = false
                            ) else msg
                        }
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI assistant timed out", e)
                _aiMessages.update { list ->
                    list.map { msg ->
                        if (msg.id == assistantMsgId) msg.copy(
                            text = latestPartial.ifBlank { "The AI request timed out. Please try again in a moment." },
                            isStreaming = false
                        ) else msg
                    }
                }
            } catch (e: CancellationException) {
                _aiMessages.update { list ->
                    list.map { msg ->
                        if (msg.id == assistantMsgId && msg.isStreaming) {
                            msg.copy(
                                text = latestPartial.ifBlank { "Stopped generating." },
                                isStreaming = false
                            )
                        } else msg
                    }
                }
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI assistant failed", e)
                _aiMessages.update { list ->
                    list.map { msg ->
                        if (msg.id == assistantMsgId) msg.copy(
                            text = latestPartial.ifBlank {
                                "Unable to reach Gemini AI: ${e.localizedMessage ?: "Please check your connection and try again."}"
                            },
                            isStreaming = false
                        ) else msg
                    }
                }
            } finally {
                _aiMessages.update { list ->
                    list.map { msg ->
                        if (msg.isStreaming) msg.copy(isStreaming = false) else msg
                    }
                }
                activeAiJob = null
                _isAiResponding.value = false
            }
        }
    }

    fun clearAiChat() {
        activeAiJob?.cancel()
        activeAiJob = null
        _isAiResponding.value = false
        aiHistory.clear()
        _aiMessages.value = listOf(
            AiChatMessage(
                id = "welcome_reset",
                isUser = false,
                text = "Conversation cleared. Ask me anything about your credit cards, bills, rewards, or spending!",
                timestampLabel = "Now"
            )
        )
    }

    // --- Export & Account Deletion ---

    fun buildExportCsvContent(): String {
        val p = uiState.value.portfolio
        return CardWiseEngine.buildExportCsv(p.profile, p.cards, p.transactions)
    }

    fun buildExportJsonContent(): String {
        val p = uiState.value.portfolio
        val root = JSONObject()
        root.put("exportedAt", CardWiseEngine.todayIso(p.profile.timeZoneId))
        root.put("homeCountryCode", p.profile.homeCountryCode)
        root.put("dashboardCurrency", p.profile.effectiveDisplayCurrency)
        val cardsArr = JSONArray()
        p.cards.forEach { c ->
            cardsArr.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("countryCode", c.countryCode)
                    put("bankName", c.bankName)
                    put("cardName", c.cardName)
                    put("network", c.network)
                    put("lastFourDigits", c.lastFourDigits)
                    put("currency", c.currency)
                    put("creditLimit", c.creditLimit)
                    put("currentBalance", c.currentBalance)
                    put("statementBalance", c.statementBalance)
                    put("paymentDueDate", c.paymentDueDate)
                    put("paymentStatus", c.paymentStatus)
                    put("annualFee", c.annualFee)
                    put("foreignTransactionFeePercent", c.foreignTransactionFeePercent)
                    put("noForeignTransactionFee", c.noForeignTransactionFee)
                }
            )
        }
        root.put("cards", cardsArr)
        val txArr = JSONArray()
        p.transactions.forEach { t ->
            txArr.put(
                JSONObject().apply {
                    put("id", t.id)
                    put("cardName", t.cardName)
                    put("merchant", t.merchant)
                    put("amount", t.amount)
                    put("currency", t.currency)
                    put("originalAmount", t.originalAmount)
                    put("originalCurrency", t.originalCurrency)
                    put("foreignTransactionFeeAmount", t.foreignTransactionFeeAmount)
                    put("category", t.category)
                    put("transactionDate", t.transactionDate)
                    put("tripId", t.tripId)
                }
            )
        }
        root.put("transactions", txArr)
        val tripsArr = JSONArray()
        p.trips.forEach { trip ->
            tripsArr.put(
                JSONObject().apply {
                    put("id", trip.id)
                    put("name", trip.name)
                    put("destinationCountryCode", trip.destinationCountryCode)
                    put("destinationCurrency", trip.destinationCurrency)
                    put("budgetAmount", trip.budgetAmount)
                    put("budgetCurrency", trip.budgetCurrency)
                    put("startDate", trip.startDate)
                    put("endDate", trip.endDate)
                }
            )
        }
        root.put("trips", tripsArr)
        return root.toString(2)
    }

    fun deleteLiveAccountData(onComplete: () -> Unit) {
        viewModelScope.launch {
            repository.deleteAllUserData()
                .onSuccess {
                    appContext?.let { PaymentReminderScheduler.clearAllPaymentAlarms(it) }
                    _alarmSummary.value = AlarmScheduleSummary()
                    showSnackbar("All cloud account data deleted")
                    onComplete()
                }
                .onFailure {
                    _errorMessage.value = it.localizedMessage ?: "Failed to delete account data"
                }
        }
    }

    private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
    private data class MetaBundle(
        val isDemoMode: Boolean,
        val destination: CardWiseDestination,
        val navIsForward: Boolean,
        val navIsDeepLink: Boolean,
        val errorMessage: String?,
        val snackbarMessage: String?,
        val aiMessages: List<AiChatMessage>
    )
    private data class ExpenseUiBundle(
        val subPage: ExpenseSubPage,
        val subPageIsForward: Boolean,
        val filter: ExpenseFilter,
        val aiReport: String,
        val isGeneratingReport: Boolean
    )
    private data class AuxBundle(
        val isAiResponding: Boolean,
        val statementDraft: ExtractedStatementDraft?,
        val isExtractingStatement: Boolean,
        val statementError: String?,
        val isEnrichingCards: Boolean,
        val alarmSummary: AlarmScheduleSummary,
        val optimisticThemeMode: String?,
        val selectedCardId: String?
    )
}
