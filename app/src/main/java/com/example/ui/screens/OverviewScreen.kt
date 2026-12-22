package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.HomeLayoutPreferencesStore
import com.example.data.HomeWidgetId
import com.example.data.HomeWidgetStyle
import com.example.domain.CardWiseEngine
import com.example.domain.CountryCurrencyCatalog
import com.example.domain.GlobalCurrencyFormatter
import com.example.domain.HomeDashboardEngine
import com.example.domain.SpendingPeriodFilter
import com.example.model.CardWiseDestination
import com.example.model.DashboardPortfolioFilter
import com.example.ui.components.CreditCard3DCarousel
import com.example.ui.components.DemoModeBanner
import com.example.ui.components.EmptyPortfolioCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CardWiseMotion
import com.example.ui.theme.rememberPrefersReducedMotion
import com.example.viewmodel.CardWiseUiState
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun OverviewScreen(
    uiState: CardWiseUiState,
    onNavigate: (CardWiseDestination) -> Unit,
    onSwitchMode: (Boolean) -> Unit,
    onSelectCard: (String) -> Unit = {},
    onUpdateDashboardFilter: (DashboardPortfolioFilter) -> Unit = {},
    onRefreshFx: () -> Unit = {},
    listState: LazyListState = rememberLazyListState()
) {
    val context = LocalContext.current
    val reducedMotion = rememberPrefersReducedMotion()
    val portfolio = uiState.portfolio
    val profile = portfolio.profile
    val prefCurrency = profile.effectiveDisplayCurrency
    val fxRates = uiState.effectiveFxRates
    val fxRate = profile.usdToInrRate
    val allCards = portfolio.cards
    val dashFilter = uiState.dashboardFilter
    val scope = rememberCoroutineScope()

    val lifecycleOwner = LocalLifecycleOwner.current
    var layoutState by remember { mutableStateOf(HomeLayoutPreferencesStore.load(context)) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                layoutState = HomeLayoutPreferencesStore.load(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val availableCountries = remember(allCards) {
        allCards.map { CountryCurrencyCatalog.normalizeCountryCode(it.countryCode) }.distinct()
    }
    val cards = remember(allCards, dashFilter.countryCode) {
        if (dashFilter.countryCode.isNullOrBlank()) allCards
        else allCards.filter { it.countryCode.equals(dashFilter.countryCode, ignoreCase = true) }
    }
    val scopedCardIds = remember(cards) { cards.map { it.id }.toSet() }
    val scopedTransactions = remember(portfolio.transactions, dashFilter.countryCode, scopedCardIds) {
        if (dashFilter.countryCode.isNullOrBlank()) portfolio.transactions
        else portfolio.transactions.filter { it.cardId in scopedCardIds }
    }

    var hideBalances by remember { mutableStateOf(false) }
    var spendingPeriod by remember { mutableStateOf(SpendingPeriodFilter.MONTH) }
    var recentFilter by remember { mutableStateOf(HomeActivityFilter.ALL) }
    var bestCardCategory by remember { mutableStateOf("RESTAURANTS_DINING") }
    var activeHomeCardId by remember(cards) {
        mutableStateOf(cards.firstOrNull()?.id)
    }

    val homeCarouselState = rememberLazyListState()
    var programmaticHomeTarget by remember { mutableStateOf<String?>(null) }
    val currentCards by rememberUpdatedState(cards)
    val currentActiveCardId by rememberUpdatedState(activeHomeCardId)

    suspend fun scrollHomeCard(idx: Int, cardId: String) {
        if (idx !in currentCards.indices) return
        programmaticHomeTarget = cardId
        try {
            homeCarouselState.animateScrollToItem(idx)
        } finally {
            if (programmaticHomeTarget == cardId) {
                programmaticHomeTarget = null
            }
        }
    }

    LaunchedEffect(homeCarouselState) {
        snapshotFlow {
            val layoutInfo = homeCarouselState.layoutInfo
            val cardsList = currentCards
            if (cardsList.isEmpty()) null else {
                val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
                val closest = layoutInfo.visibleItemsInfo
                    .filter { it.index in cardsList.indices }
                    .minByOrNull { abs((it.offset + it.size / 2) - viewportCenter) }
                Triple(homeCarouselState.isScrollInProgress, closest?.index, cardsList)
            }
        }
            .distinctUntilChanged()
            .filter { info -> info != null && !info.first && programmaticHomeTarget == null }
            .collect { info ->
                val idx = info?.second ?: return@collect
                val cardsList = info.third
                val targetCard = cardsList.getOrNull(idx) ?: return@collect
                if (targetCard.id != currentActiveCardId) {
                    activeHomeCardId = targetCard.id
                }
            }
    }

    val bestCardCategories = remember {
        listOf(
            "RESTAURANTS_DINING" to "Dining",
            "GROCERIES" to "Groceries",
            "TRAVEL" to "Travel",
            "FUEL_GAS" to "Fuel",
            "SHOPPING" to "Shopping",
            "PHARMACY" to "Other"
        )
    }

    val todayInUserZone = remember(profile.timeZoneId) {
        CardWiseEngine.todayIso(profile.timeZoneId)
    }

    val financialHealth = remember(cards, todayInUserZone, prefCurrency, fxRates, fxRate) {
        HomeDashboardEngine.computeFinancialHealth(
            cards = cards,
            todayIso = todayInUserZone,
            displayCurrency = prefCurrency,
            fxRatesFromUsd = fxRates,
            usdToInrRate = fxRate
        )
    }
    val spendingTrend = remember(scopedTransactions, spendingPeriod, todayInUserZone, prefCurrency, fxRates, fxRate) {
        HomeDashboardEngine.computeSpendingTrend(
            transactions = scopedTransactions,
            period = spendingPeriod,
            todayIso = todayInUserZone,
            displayCurrency = prefCurrency,
            fxRatesFromUsd = fxRates,
            usdToInrRate = fxRate
        )
    }
    val separatedRewards = remember(cards, prefCurrency, fxRates, fxRate) {
        HomeDashboardEngine.computeSeparatedRewards(
            cards = cards,
            displayCurrency = prefCurrency,
            fxRatesFromUsd = fxRates,
            usdToInrRate = fxRate
        )
    }
    val monthlyBudgetSummary = remember(portfolio.budgets, scopedTransactions, prefCurrency, fxRates, fxRate) {
        HomeDashboardEngine.computeMonthlyBudgetRollup(
            budgets = portfolio.budgets,
            transactions = scopedTransactions,
            displayCurrency = prefCurrency,
            fxRatesFromUsd = fxRates,
            usdToInrRate = fxRate
        )
    }
    val expiringRewards = remember(cards, todayInUserZone, prefCurrency, fxRates, fxRate) {
        HomeDashboardEngine.computeExpiringRewards(
            cards = cards,
            todayIso = todayInUserZone,
            displayCurrency = prefCurrency,
            fxRatesFromUsd = fxRates,
            usdToInrRate = fxRate
        )
    }
    val aiInsights = remember(
        scopedTransactions,
        cards,
        portfolio.budgets,
        portfolio.subscriptions,
        spendingPeriod,
        todayInUserZone,
        prefCurrency,
        fxRates,
        fxRate,
        layoutState.dismissedInsightIds
    ) {
        HomeDashboardEngine.computeAiSpendingInsights(
            transactions = scopedTransactions,
            cards = cards,
            budgets = portfolio.budgets,
            subscriptions = portfolio.subscriptions,
            period = spendingPeriod,
            todayIso = todayInUserZone,
            displayCurrency = prefCurrency,
            fxRatesFromUsd = fxRates,
            usdToInrRate = fxRate
        ).filterNot { it.id in layoutState.dismissedInsightIds }
    }
    val topCardPick = remember(cards, portfolio.offers, portfolio.welcomeBonuses, bestCardCategory, prefCurrency, fxRate, fxRates, profile.homeCountryCode) {
        CardWiseEngine.recommendBestCards(
            merchant = bestCardCategories.firstOrNull { it.first == bestCardCategory }?.second ?: "Purchase",
            amount = 100.0,
            category = bestCardCategory,
            currency = prefCurrency,
            cards = cards,
            offers = portfolio.offers,
            welcomeBonuses = portfolio.welcomeBonuses,
            usdToInrRate = fxRate,
            fxRatesFromUsd = fxRates,
            merchantCountryCode = dashFilter.countryCode ?: profile.homeCountryCode
        ).firstOrNull()
    }

    fun maskableMoney(amount: Double): String =
        if (hideBalances) GlobalCurrencyFormatter.maskedAmount(prefCurrency)
        else CardWiseEngine.formatMoney(
            amount = amount,
            currency = prefCurrency,
            numberLocaleTag = profile.numberFormatLocale,
            countryCode = profile.homeCountryCode
        )

    // Determine visible widgets in user-defined order with smart visibility rules
    val visibleWidgetConfigs = remember(
        layoutState,
        financialHealth.upcomingPayments.size,
        expiringRewards.size,
        monthlyBudgetSummary.hasBudgets,
        aiInsights.size,
        scopedTransactions.size
    ) {
        layoutState.widgets.filter { cfg ->
            if (!cfg.enabled) return@filter false
            when (cfg.id) {
                HomeWidgetId.UPCOMING_PAYMENTS -> financialHealth.upcomingPayments.isNotEmpty()
                HomeWidgetId.EXPIRING_REWARDS -> expiringRewards.isNotEmpty()
                HomeWidgetId.MONTHLY_BUDGET -> monthlyBudgetSummary.hasBudgets || layoutState.forceShowEmptyBudget
                HomeWidgetId.AI_INSIGHTS -> aiInsights.isNotEmpty()
                HomeWidgetId.RECENT_ACTIVITY -> scopedTransactions.isNotEmpty()
                else -> true
            }
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .testTag("overview_screen"),
        contentPadding = PaddingValues(top = 8.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (uiState.isDemoMode) {
            item(key = "demo_banner") {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    DemoModeBanner(
                        isDemoMode = true,
                        onSwitchMode = { onSwitchMode(false) }
                    )
                }
            }
        }

        if (allCards.isEmpty()) {
            item(key = "empty_portfolio") {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    EmptyPortfolioCard(
                        title = "Welcome to CardWise Global",
                        message = "Add credit cards from any country and currency, or upload a PDF/CSV statement to track balances, FX fees, due dates, and rewards worldwide.",
                        actionText = "Add Credit Card",
                        onAction = { onNavigate(CardWiseDestination.CARDS) }
                    )
                }
            }
            return@LazyColumn
        }

        // Show region scope filter ONLY when cards span multiple countries (no shortcut row)
        if (availableCountries.size > 1) {
            item(key = "home_region_filter") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = dashFilter.countryCode.isNullOrBlank(),
                        onClick = { onUpdateDashboardFilter(dashFilter.copy(countryCode = null)) },
                        leadingIcon = { Icon(Icons.Default.Public, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("All Regions (${allCards.size})") },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("region_filter_all")
                    )
                    availableCountries.forEach { code ->
                        val cProfile = CountryCurrencyCatalog.findCountry(code)
                        val count = allCards.count { it.countryCode.equals(code, ignoreCase = true) }
                        FilterChip(
                            selected = dashFilter.countryCode.equals(code, ignoreCase = true),
                            onClick = { onUpdateDashboardFilter(dashFilter.copy(countryCode = code)) },
                            label = { Text("${cProfile.badgeText} • ${cProfile.defaultCurrencyCode} ($count)") },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("region_filter_${code.lowercase()}")
                        )
                    }
                }
            }
        }

        // Dynamic, User-Ordered Command Center Widgets
        items(visibleWidgetConfigs, key = { it.id.name }) { cfg ->
            val isExpanded = cfg.style == HomeWidgetStyle.EXPANDED
            AnimatedVisibility(
                visible = true,
                enter = if (reducedMotion) fadeIn(tween(0))
                else fadeIn(tween(CardWiseMotion.StandardMs)) + slideInVertically(tween(CardWiseMotion.StandardMs)) { it / 12 }
            ) {
                when (cfg.id) {
                    HomeWidgetId.FINANCIAL_OVERVIEW -> {
                        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                            HomeCompactFinancialOverview(
                                health = financialHealth,
                                hideBalances = hideBalances,
                                expanded = isExpanded,
                                onTogglePrivacy = { hideBalances = !hideBalances },
                                onOpenCards = {
                                    activeHomeCardId?.let(onSelectCard)
                                    onNavigate(CardWiseDestination.CARDS)
                                },
                                onOpenCreditHealth = { onNavigate(CardWiseDestination.CREDIT_HEALTH) },
                                maskableMoney = ::maskableMoney
                            )
                        }
                    }

                    HomeWidgetId.CARD_WALLET -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SectionHeader(
                                title = "My Credit Card Wallet",
                                actionLabel = "Manage Cards",
                                onActionClick = {
                                    activeHomeCardId?.let(onSelectCard)
                                    onNavigate(CardWiseDestination.CARDS)
                                },
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                            CreditCard3DCarousel(
                                cards = cards,
                                activeCardId = activeHomeCardId,
                                carouselState = homeCarouselState,
                                carouselTag = "home_card_carousel",
                                onCardClick = { idx, card ->
                                    if (activeHomeCardId == card.id) {
                                        onSelectCard(card.id)
                                        onNavigate(CardWiseDestination.CARDS)
                                    } else {
                                        activeHomeCardId = card.id
                                        scope.launch { scrollHomeCard(idx, card.id) }
                                    }
                                },
                                onSelectIndex = { targetIdx ->
                                    if (targetIdx in cards.indices) {
                                        val target = cards[targetIdx]
                                        activeHomeCardId = target.id
                                        scope.launch { scrollHomeCard(targetIdx, target.id) }
                                    }
                                }
                            )
                        }
                    }

                    HomeWidgetId.UPCOMING_PAYMENTS -> {
                        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                            HomeUpcomingPaymentsCompact(
                                health = financialHealth,
                                todayIso = todayInUserZone,
                                expandedByDefault = isExpanded,
                                hideBalances = hideBalances,
                                dateFormatPreference = profile.dateFormatPreference,
                                homeCountryCode = profile.homeCountryCode,
                                numberLocaleTag = profile.numberFormatLocale,
                                onOpenBills = { onNavigate(CardWiseDestination.BILLS) }
                            )
                        }
                    }

                    HomeWidgetId.SPENDING_SNAPSHOT -> {
                        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                            HomeSpendingCard(
                                trend = spendingTrend,
                                selectedPeriod = spendingPeriod,
                                onSelectPeriod = { spendingPeriod = it },
                                onOpenDetails = { onNavigate(CardWiseDestination.EXPENSE_TRACKER) },
                                maskableMoney = ::maskableMoney,
                                compact = !isExpanded,
                                actionLabel = "View Details"
                            )
                        }
                    }

                    HomeWidgetId.BEST_CARD -> {
                        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                            HomeSmartWalletCompact(
                                categories = bestCardCategories,
                                selectedCategoryKey = bestCardCategory,
                                offers = portfolio.offers,
                                onSelectCategory = { bestCardCategory = it },
                                topRecommendation = topCardPick,
                                onOpenSmartWallet = { onNavigate(CardWiseDestination.SMART_WALLET) }
                            )
                        }
                    }

                    HomeWidgetId.REWARDS_SNAPSHOT -> {
                        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                            HomeRewardsSnapshotCompact(
                                rewards = separatedRewards,
                                expiringCount = expiringRewards.size,
                                expanded = isExpanded,
                                onOpenRewards = { onNavigate(CardWiseDestination.REWARDS) },
                                maskableMoney = ::maskableMoney
                            )
                        }
                    }

                    HomeWidgetId.EXPIRING_REWARDS -> {
                        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                            HomeExpiringRewardsAlertCompact(
                                expiringItems = expiringRewards,
                                onOpenRadar = { onNavigate(CardWiseDestination.EXPIRATION_RADAR) },
                                maskableMoney = ::maskableMoney
                            )
                        }
                    }

                    HomeWidgetId.MONTHLY_BUDGET -> {
                        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                            HomeMonthlyBudgetCompact(
                                budgetSummary = monthlyBudgetSummary,
                                forceShowEmpty = layoutState.forceShowEmptyBudget,
                                onOpenBudgets = { onNavigate(CardWiseDestination.EXPENSE_TRACKER) },
                                maskableMoney = ::maskableMoney
                            )
                        }
                    }

                    HomeWidgetId.AI_INSIGHTS -> {
                        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                            HomeAiInsightsCompact(
                                insights = aiInsights,
                                onDismissInsight = { id ->
                                    layoutState = HomeLayoutPreferencesStore.dismissInsight(context, id)
                                },
                                onNavigate = onNavigate
                            )
                        }
                    }

                    HomeWidgetId.RECENT_ACTIVITY -> {
                        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                            HomeRecentActivityCompact(
                                transactions = scopedTransactions,
                                filter = recentFilter,
                                onSelectFilter = { recentFilter = it },
                                onSeeAll = { onNavigate(CardWiseDestination.EXPENSE_TRACKER) },
                                dateFormatPreference = profile.dateFormatPreference,
                                homeCountryCode = profile.homeCountryCode,
                                numberLocaleTag = profile.numberFormatLocale
                            )
                        }
                    }
                }
            }
        }
    }
}
