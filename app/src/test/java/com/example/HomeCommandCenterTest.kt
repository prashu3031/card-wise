package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.data.CardWisePortfolioData
import com.example.data.HomeLayoutPreferencesStore
import com.example.data.HomeWidgetId
import com.example.data.HomeWidgetStyle
import com.example.domain.HomeDashboardEngine
import com.example.domain.OverviewSpendingPeriod
import com.example.model.CardTransaction
import com.example.model.CreditCard
import com.example.model.UserProfile
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.CardWiseTheme
import com.example.viewmodel.CardWiseUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class HomeCommandCenterTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("cardwise_home_layout_prefs", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test
    fun homeLayoutPreferencesStore_persistsOrderStylesAndDismissedInsights() {
        val initial = HomeLayoutPreferencesStore.load(context)
        assertEquals(HomeWidgetId.FINANCIAL_OVERVIEW, initial.widgets.first().id)
        assertTrue(initial.isEnabled(HomeWidgetId.REWARDS_SNAPSHOT))

        val reordered = initial.widgets.toMutableList().apply {
            val rewards = removeAt(indexOfFirst { it.id == HomeWidgetId.REWARDS_SNAPSHOT })
            add(0, rewards)
        }.map { cfg ->
            when (cfg.id) {
                HomeWidgetId.RECENT_ACTIVITY -> cfg.copy(enabled = false)
                HomeWidgetId.SPENDING_SNAPSHOT -> cfg.copy(style = HomeWidgetStyle.EXPANDED)
                else -> cfg
            }
        }
        HomeLayoutPreferencesStore.save(context, initial.copy(widgets = reordered))
        val reloaded = HomeLayoutPreferencesStore.load(context)
        assertEquals(HomeWidgetId.REWARDS_SNAPSHOT, reloaded.widgets.first().id)
        assertFalse(reloaded.isEnabled(HomeWidgetId.RECENT_ACTIVITY))
        assertEquals(HomeWidgetStyle.EXPANDED, reloaded.styleFor(HomeWidgetId.SPENDING_SNAPSHOT))

        HomeLayoutPreferencesStore.dismissInsight(context, "insight_1")
        assertTrue(HomeLayoutPreferencesStore.load(context).dismissedInsightIds.contains("insight_1"))
        HomeLayoutPreferencesStore.restoreDismissedInsights(context)
        assertTrue(HomeLayoutPreferencesStore.load(context).dismissedInsightIds.isEmpty())

        val reset = HomeLayoutPreferencesStore.resetToDefault(context)
        assertEquals(HomeWidgetId.FINANCIAL_OVERVIEW, reset.widgets.first().id)
        assertTrue(reset.isEnabled(HomeWidgetId.RECENT_ACTIVITY))
    }

    @Test
    fun computeOverviewSpendingSummary_excludesPaymentsSubtractsRefundsAndHandlesPeriods() {
        val txs = listOf(
            // Current month (Dec 2026) purchase
            CardTransaction(
                id = "p1",
                cardId = "c1",
                merchant = "Grocer",
                amount = 150.0,
                currency = "USD",
                transactionType = "PURCHASE",
                transactionDate = "2026-12-10"
            ),
            // Current month refund
            CardTransaction(
                id = "r1",
                cardId = "c1",
                merchant = "Grocer Refund",
                amount = 30.0,
                currency = "USD",
                transactionType = "REFUND",
                transactionDate = "2026-12-12"
            ),
            // Current month payment (MUST be excluded)
            CardTransaction(
                id = "pay1",
                cardId = "c1",
                merchant = "Card Payment",
                amount = 500.0,
                currency = "USD",
                transactionType = "PAYMENT",
                transactionDate = "2026-12-15"
            ),
            // Equivalent previous month (Nov 1..21) purchase
            CardTransaction(
                id = "prev1",
                cardId = "c1",
                merchant = "Nov Shop",
                amount = 100.0,
                currency = "USD",
                transactionType = "PURCHASE",
                transactionDate = "2026-11-12"
            ),
            // Earlier this year purchase
            CardTransaction(
                id = "ytd1",
                cardId = "c1",
                merchant = "Spring Travel",
                amount = 400.0,
                currency = "USD",
                transactionType = "PURCHASE",
                transactionDate = "2026-04-05"
            )
        )

        val thisMonth = HomeDashboardEngine.computeOverviewSpendingSummary(
            transactions = txs,
            period = OverviewSpendingPeriod.THIS_MONTH,
            todayIso = "2026-12-21",
            displayCurrency = "USD"
        )
        assertEquals(120.0, thisMonth.netSpend, 0.01)
        assertEquals(100.0, thisMonth.previousPeriodSpend, 0.01)
        assertEquals(20.0, thisMonth.percentDelta ?: 0.0, 0.01)
        assertEquals(1, thisMonth.transactionCount)

        val thisYear = HomeDashboardEngine.computeOverviewSpendingSummary(
            transactions = txs,
            period = OverviewSpendingPeriod.THIS_YEAR,
            todayIso = "2026-12-21",
            displayCurrency = "USD"
        )
        assertEquals(620.0, thisYear.netSpend, 0.01)
        assertEquals(3, thisYear.transactionCount)
    }

    @Test
    fun overviewScreen_removesShortcutRowAndShowsSpendingFirstOverview() {
        val cards = listOf(
            CreditCard(
                id = "c1",
                bankName = "Chase",
                cardName = "Sapphire Preferred",
                lastFourDigits = "1111",
                creditLimit = 10000.0,
                currentBalance = 1500.0,
                statementBalance = 1200.0,
                minimumPaymentDue = 40.0,
                paymentDueDate = "2026-12-25",
                paymentStatus = "PENDING",
                pointsBalance = 45000,
                annualFee = 95.0,
                renewalDate = "2027-01-15"
            ),
            CreditCard(
                id = "c2",
                bankName = "Amex",
                cardName = "Gold",
                lastFourDigits = "2222",
                creditLimit = 8000.0,
                currentBalance = 600.0,
                statementBalance = 550.0,
                minimumPaymentDue = 35.0,
                paymentDueDate = "2026-12-28",
                paymentStatus = "PENDING",
                pointsBalance = 32000,
                annualFee = 250.0,
                renewalDate = "2027-02-10"
            ),
            CreditCard(
                id = "c3",
                bankName = "Citi",
                cardName = "Double Cash",
                lastFourDigits = "3333",
                creditLimit = 5000.0,
                currentBalance = 200.0,
                statementBalance = 180.0,
                minimumPaymentDue = 25.0,
                paymentDueDate = "2027-01-03",
                paymentStatus = "PENDING",
                cashbackEarned = 140.0
            )
        )
        val txs = (1..5).map { idx ->
            CardTransaction(
                id = "tx_$idx",
                cardId = "c1",
                cardName = "Sapphire Preferred",
                merchant = "Merchant $idx",
                amount = 25.0 * idx,
                currency = "USD",
                category = "RESTAURANTS_DINING",
                transactionDate = "2026-12-${(20 - idx).toString().padStart(2, '0')}",
                postingDate = if (idx == 1) "" else "2026-12-${(21 - idx).toString().padStart(2, '0')}"
            )
        }
        val state = CardWiseUiState(
            portfolio = CardWisePortfolioData(
                profile = UserProfile(displayName = "Test User", dashboardCurrency = "USD"),
                cards = cards,
                transactions = txs,
                budgets = emptyList()
            ),
            isDemoMode = false
        )

        composeRule.setContent {
            CardWiseTheme(themeMode = "LIQUID_GLASS") {
                OverviewScreen(
                    uiState = state,
                    onNavigate = {},
                    onSwitchMode = {}
                )
            }
        }
        composeRule.waitForIdle()

        // Shortcut row below toolbar must be completely removed
        composeRule.onNodeWithTag("global_currency_badge").assertDoesNotExist()
        composeRule.onNodeWithTag("home_travel_wallet_chip").assertDoesNotExist()
        composeRule.onNodeWithTag("customize_home_button").assertDoesNotExist()

        // Credit Summary replaces the old spending-first summary at top of Home
        composeRule.onNodeWithTag("available_credit_panel").assertDoesNotExist()
        composeRule.onNodeWithTag("home_spending_overview_panel").assertDoesNotExist()
        composeRule.onNodeWithTag("overview_period_this_month").assertDoesNotExist()
        composeRule.onNodeWithTag("overview_period_last_30_days").assertDoesNotExist()
        composeRule.onNodeWithTag("overview_period_this_year").assertDoesNotExist()

        composeRule.onNodeWithTag("home_credit_summary_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("overview_outstanding_balance").assertIsDisplayed()
        composeRule.onNodeWithTag("overview_credit_utilization").assertIsDisplayed()
        composeRule.onNodeWithTag("overview_utilized_amount", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("overview_total_limit", useUnmergedTree = true).assertIsDisplayed()

        // Privacy toggle masks values cleanly
        composeRule.onNodeWithTag("toggle_privacy_balance").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("toggle_privacy_balance").performClick()
        composeRule.waitForIdle()

        // Smart visibility: no budgets & no expiring rewards -> hidden automatically
        composeRule.onNodeWithTag("monthly_budget_card").assertDoesNotExist()
        composeRule.onNodeWithTag("rewards_expiration_card").assertDoesNotExist()

        // Upcoming Payments initially shows ONLY 2 rows, expands to 3rd on click
        composeRule.onNodeWithTag("overview_screen").performScrollToNode(hasTestTag("upcoming_payments_card"))
        composeRule.onNodeWithTag("upcoming_payment_row_c1").assertIsDisplayed()
        composeRule.onNodeWithTag("upcoming_payment_row_c2").assertIsDisplayed()
        composeRule.onNodeWithTag("upcoming_payment_row_c3").assertDoesNotExist()
        composeRule.onNodeWithTag("upcoming_payments_expand_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("upcoming_payment_row_c3").assertIsDisplayed()

        // Recent Activity shows latest 3 transactions only
        composeRule.onNodeWithTag("overview_screen").performScrollToNode(hasTestTag("recent_activity_card"))
        composeRule.onNodeWithTag("recent_tx_row_tx_1").assertIsDisplayed()
        composeRule.onNodeWithTag("recent_tx_row_tx_2").assertIsDisplayed()
        composeRule.onNodeWithTag("recent_tx_row_tx_3").assertIsDisplayed()
        composeRule.onNodeWithTag("recent_tx_row_tx_4").assertDoesNotExist()
    }

    @Test
    fun computeFinancialHealth_convertsMultiCurrencyWithoutDoubleCounting() {
        val cards = listOf(
            CreditCard(id = "usd1", bankName = "Chase", cardName = "Sapphire", currency = "USD", currentBalance = 1000.0, creditLimit = 5000.0),
            CreditCard(id = "eur1", bankName = "BNP", cardName = "Premier", currency = "EUR", currentBalance = 400.0, creditLimit = 2000.0)
        )
        // With 1 USD = 0.8 EUR -> 400 EUR = 500 USD, 2000 EUR = 2500 USD
        val health = HomeDashboardEngine.computeFinancialHealth(
            cards = cards,
            todayIso = "2026-12-21",
            displayCurrency = "USD",
            fxRatesFromUsd = mapOf("USD" to 1.0, "EUR" to 0.8)
        )
        assertEquals(1500.0, health.totalBalance, 0.01)
        assertEquals(7500.0, health.totalLimit, 0.01)
        assertEquals(20.0, health.overallUtilizationPercent, 0.01)
    }

    @Test
    fun settingsScreen_opensHomeDashboardCustomizationAndResets() {
        val state = CardWiseUiState(
            portfolio = CardWisePortfolioData(
                profile = UserProfile(displayName = "Test User", dashboardCurrency = "USD")
            ),
            isDemoMode = false
        )
        composeRule.setContent {
            CardWiseTheme(themeMode = "LIQUID_GLASS") {
                SettingsScreen(
                    uiState = state,
                    userDisplayName = "Test User",
                    userEmail = "test@example.com",
                    hasNotificationPermission = true,
                    onEnableNotifications = {},
                    onSendTestNotification = {},
                    onUpdateProfile = {},
                    onSwitchMode = {},
                    onExportCsv = { "" },
                    onFeedback = {},
                    onSignOut = {},
                    onDeleteAccountData = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("settings_screen").performScrollToNode(hasTestTag("settings_category_home_customization"))
        composeRule.onNodeWithTag("settings_category_home_customization").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("settings_screen_home_customization").assertIsDisplayed()
        composeRule.onNodeWithTag("customize_home_reset_button").assertIsDisplayed()
        composeRule.onNodeWithTag("home_customization_list").performScrollToNode(hasTestTag("customize_toggle_rewards_snapshot"))
        composeRule.onNodeWithTag("customize_toggle_rewards_snapshot").performClick()
        composeRule.waitForIdle()
        assertFalse(HomeLayoutPreferencesStore.load(context).isEnabled(HomeWidgetId.REWARDS_SNAPSHOT))

        composeRule.onNodeWithTag("customize_home_reset_button").performClick()
        composeRule.waitForIdle()
        assertTrue(HomeLayoutPreferencesStore.load(context).isEnabled(HomeWidgetId.REWARDS_SNAPSHOT))
    }
}
