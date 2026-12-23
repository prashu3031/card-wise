package com.example

import androidx.activity.ComponentActivity
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.example.data.DemoPortfolioFactory
import com.example.model.CardWiseDestination
import com.example.model.ExpenseSubPage
import com.example.ui.screens.ExpenseTrackerCallbacks
import com.example.viewmodel.CardWiseUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class MotionAndNavigationWorkflowTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun setupShell(
        initialLoading: Boolean = false,
        initialDestination: CardWiseDestination = CardWiseDestination.OVERVIEW
    ): MutableStateFlow<CardWiseUiState> {
        val portfolio = DemoPortfolioFactory.create(displayName = "Alex Morgan", email = "alex@example.com")
        val backStack = mutableListOf<CardWiseDestination>()

        fun destOrder(dest: CardWiseDestination): Int = when (dest) {
            CardWiseDestination.OVERVIEW -> 0
            CardWiseDestination.EXPENSE_TRACKER -> 1
            CardWiseDestination.CARDS -> 2
            CardWiseDestination.BILLS -> 3
            else -> 4 + CardWiseDestination.entries.indexOf(dest)
        }

        val stateFlow = MutableStateFlow(
            CardWiseUiState(
                isLoading = initialLoading,
                isDemoMode = true,
                liveHasCards = true,
                currentDestination = initialDestination,
                portfolio = portfolio,
                selectedCardId = portfolio.cards.firstOrNull()?.id
            )
        )

        val actions = CardWiseShellActions(
            onNavigate = { target ->
                stateFlow.update { cur ->
                    if (cur.currentDestination == target) {
                        cur
                    } else {
                        backStack.add(cur.currentDestination)
                        cur.copy(
                            currentDestination = target,
                            navIsForward = destOrder(target) >= destOrder(cur.currentDestination),
                            navIsDeepLink = false
                        )
                    }
                }
            },
            onNavigateBack = {
                stateFlow.update { cur ->
                    val prev = if (backStack.isNotEmpty()) {
                        backStack.removeAt(backStack.lastIndex)
                    } else {
                        CardWiseDestination.OVERVIEW
                    }
                    cur.copy(
                        currentDestination = prev,
                        navIsForward = false,
                        navIsDeepLink = false
                    )
                }
            },
            onToggleLightDarkTheme = { currentlyDark ->
                val next = if (currentlyDark) "PREMIUM_LIGHT" else "PREMIUM_DARK"
                stateFlow.update { cur ->
                    cur.copy(
                        portfolio = cur.portfolio.copy(
                            profile = cur.portfolio.profile.copy(themeMode = next)
                        )
                    )
                }
            },
            onUpdateProfile = { updated ->
                stateFlow.update { cur ->
                    cur.copy(portfolio = cur.portfolio.copy(profile = updated))
                }
            },
            onSelectCard = { cardId ->
                stateFlow.update { it.copy(selectedCardId = cardId) }
            },
            onAddTransaction = { tx ->
                stateFlow.update { cur ->
                    cur.copy(
                        portfolio = cur.portfolio.copy(
                            transactions = listOf(tx) + cur.portfolio.transactions
                        )
                    )
                }
            }
        )

        val expenseCallbacks = ExpenseTrackerCallbacks(
            onSelectSubPage = { subPage ->
                stateFlow.update { cur ->
                    val forward = ExpenseSubPage.entries.indexOf(subPage) >=
                        ExpenseSubPage.entries.indexOf(cur.expenseSubPage)
                    cur.copy(
                        expenseSubPage = subPage,
                        expenseSubPageIsForward = forward
                    )
                }
            },
            onUpdateExpenseFilter = { transform ->
                stateFlow.update { cur ->
                    cur.copy(expenseFilter = transform(cur.expenseFilter))
                }
            },
            onClearExpenseFilter = {
                stateFlow.update { cur ->
                    cur.copy(expenseFilter = com.example.model.ExpenseFilter())
                }
            }
        )

        composeRule.setContent {
            val uiState by stateFlow.collectAsState()
            CardWiseAppShell(
                uiState = uiState,
                userDisplayName = "Alex Morgan",
                userEmail = "alex@example.com",
                hasNotificationPermission = true,
                actions = actions,
                expenseCallbacks = expenseCallbacks,
                snackbarHostState = SnackbarHostState(),
                drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
            )
        }
        composeRule.waitForIdle()
        return stateFlow
    }

    @Test
    fun loadingSkeletonTransitionsToOverviewContent() {
        val state = setupShell(initialLoading = true)
        composeRule.onNodeWithTag("loading_skeleton_screen").assertIsDisplayed()

        state.update { it.copy(isLoading = false) }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("overview_screen").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("loading_skeleton_screen").fetchSemanticsNodes().size)
    }

    @Test
    fun homeToExpensesToAnalyticsAndModalFilters() {
        val state = setupShell()
        composeRule.onNodeWithTag("overview_screen").assertIsDisplayed()

        // Home -> Expenses
        composeRule.onNodeWithTag("bottom_nav_expenses").performClick()
        composeRule.waitForIdle()
        assertEquals(CardWiseDestination.EXPENSE_TRACKER, state.value.currentDestination)
        composeRule.onNodeWithTag("expense_tracker_root").assertIsDisplayed()
        composeRule.onNodeWithTag("expense_overview_tab").assertIsDisplayed()

        // Open & dismiss Expenses filter modal
        composeRule.onNodeWithTag("expense_open_filters_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("apply_expense_filters_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // Expenses -> Analytics
        composeRule.onNodeWithTag("expense_tab_analytics").performClick()
        composeRule.waitForIdle()
        assertEquals(ExpenseSubPage.ANALYTICS, state.value.expenseSubPage)
        composeRule.onNodeWithTag("expense_analytics_tab").assertIsDisplayed()
    }

    @Test
    fun homeToCardsAndCarouselCardSelectionAndBackNavigation() {
        val state = setupShell()
        val cards = state.value.portfolio.cards
        assertTrue("Demo portfolio should contain at least 2 cards", cards.size >= 2)
        val firstCard = cards[0]
        val secondCard = cards[1]

        // Home -> Cards by tapping active card on Home wallet carousel (connected selection)
        composeRule.onNodeWithTag("overview_screen")
            .performScrollToNode(hasTestTag("home_card_carousel"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("credit_card_${firstCard.id}").performClick()
        composeRule.waitForIdle()

        assertEquals(CardWiseDestination.CARDS, state.value.currentDestination)
        assertEquals(firstCard.id, state.value.selectedCardId)
        composeRule.onNodeWithTag("cards_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("selected_card_details_${firstCard.id}").assertExists()

        // Verify minimal centered pagination dots & counter without arrow buttons or extra container
        val cardBounds = composeRule.onNodeWithTag("credit_card_${firstCard.id}").fetchSemanticsNode().boundsInRoot
        val barBounds = composeRule.onNodeWithTag("carousel_indicator_row").fetchSemanticsNode().boundsInRoot
        val dotsBounds = composeRule.onNodeWithTag("carousel_dots_section").fetchSemanticsNode().boundsInRoot
        val counterBounds = composeRule.onNodeWithTag("carousel_counter_section").fetchSemanticsNode().boundsInRoot

        assertTrue(
            "Pagination row center X (${barBounds.center.x}) should match card center X (${cardBounds.center.x})",
            kotlin.math.abs(barBounds.center.x - cardBounds.center.x) < 3f
        )
        assertTrue(
            "Dots Y (${dotsBounds.center.y}) and counter Y (${counterBounds.center.y}) share vertical axis",
            kotlin.math.abs(dotsBounds.center.y - counterBounds.center.y) < 3f
        )
        assertEquals(0, composeRule.onAllNodesWithTag("carousel_prev_button").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("carousel_next_button").fetchSemanticsNodes().size)
        composeRule.onNodeWithText("1 of ${cards.size}").assertIsDisplayed()

        // Switch card via pagination dot & verify detail panel + counter switch cleanly
        composeRule.onNodeWithTag("carousel_dot_1").performClick()
        composeRule.waitForIdle()
        assertEquals(secondCard.id, state.value.selectedCardId)
        composeRule.onNodeWithTag("selected_card_details_${secondCard.id}").assertExists()
        composeRule.onNodeWithText("2 of ${cards.size}").assertIsDisplayed()

        // Back from Card Details -> Overview via Activity back dispatcher
        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitForIdle()
        assertEquals(CardWiseDestination.OVERVIEW, state.value.currentDestination)
        composeRule.onNodeWithTag("overview_screen").assertIsDisplayed()
    }

    @Test
    fun billsToPaymentDialogAndDismissal() {
        val state = setupShell()
        val firstCard = state.value.portfolio.cards.first()

        composeRule.onNodeWithTag("bottom_nav_bills").performClick()
        composeRule.waitForIdle()
        assertEquals(CardWiseDestination.BILLS, state.value.currentDestination)
        composeRule.onNodeWithTag("bills_screen")
            .performScrollToNode(hasTestTag("record_payment_${firstCard.id}"))
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("record_payment_${firstCard.id}").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("payment_amount_input").assertIsDisplayed()
        composeRule.onNodeWithTag("confirm_payment_button").assertIsDisplayed()

        composeRule.onNodeWithText("Cancel").performClick()
        composeRule.waitForIdle()
        assertEquals(0, composeRule.onAllNodesWithTag("payment_amount_input").fetchSemanticsNodes().size)
    }

    @Test
    fun drawerAndQuickModalsAndThemeSwitching() {
        val state = setupShell()

        // Open Liquid Glass Quick Add bottom sheet and verify all 5 actions
        composeRule.onNodeWithTag("quick_add_dock_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quick_add_bottom_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_add_action_expense").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_add_action_payment").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_add_action_import").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_add_action_scan_receipt").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_add_action_other").assertIsDisplayed()

        // Open Add Expense, fill required fields, save, and verify transaction was recorded
        val initialTxCount = state.value.portfolio.transactions.size
        composeRule.onNodeWithTag("quick_add_action_expense").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("add_expense_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("expense_amount_input").performTextInput("42.50")
        composeRule.onNodeWithTag("expense_merchant_input").performTextInput("Whole Foods")
        composeRule.onNodeWithTag("save_expense_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(initialTxCount + 1, state.value.portfolio.transactions.size)
        assertEquals("Whole Foods", state.value.portfolio.transactions.first().merchant)
        assertEquals(42.5, state.value.portfolio.transactions.first().amount, 0.001)

        // Re-open Quick Add, open Add Payment, and dismiss cleanly
        composeRule.onNodeWithTag("quick_add_dock_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quick_add_action_payment").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("add_payment_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("close_payment_sheet_button").performClick()
        composeRule.waitForIdle()
        assertEquals(0, composeRule.onAllNodesWithTag("add_payment_sheet").fetchSemanticsNodes().size)

        // Open side navigation drawer and navigate to Smart Wallet (auto-closes drawer)
        composeRule.onNodeWithTag("open_drawer_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("drawer_item_smart_wallet").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertEquals(CardWiseDestination.SMART_WALLET, state.value.currentDestination)

        // Toggle Light/Dark via top bar quick button
        val initialTheme = state.value.portfolio.profile.themeMode
        composeRule.onNodeWithTag("toggle_theme_light_dark_button").performClick()
        composeRule.waitForIdle()
        val toggledTheme = state.value.portfolio.profile.themeMode
        assertTrue(toggledTheme != initialTheme)

        // Switch through Premium Dark, Liquid Glass, and Premium Light via Theme Picker modal
        composeRule.onNodeWithTag("open_theme_picker_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("theme_option_premium_dark").performClick()
        composeRule.waitForIdle()
        assertEquals("PREMIUM_DARK", state.value.portfolio.profile.themeMode)

        composeRule.onNodeWithTag("open_theme_picker_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("theme_option_liquid_glass").performClick()
        composeRule.waitForIdle()
        assertEquals("LIQUID_GLASS", state.value.portfolio.profile.themeMode)

        composeRule.onNodeWithTag("open_theme_picker_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("theme_option_premium_light").performClick()
        composeRule.waitForIdle()
        assertEquals("PREMIUM_LIGHT", state.value.portfolio.profile.themeMode)

        // Rapid multi-tab switching stability check
        composeRule.onNodeWithTag("bottom_nav_expenses").performClick()
        composeRule.onNodeWithTag("bottom_nav_cards").performClick()
        composeRule.onNodeWithTag("bottom_nav_bills").performClick()
        composeRule.onNodeWithTag("bottom_nav_overview").performClick()
        composeRule.waitForIdle()
        assertEquals(CardWiseDestination.OVERVIEW, state.value.currentDestination)
        composeRule.onNodeWithTag("overview_screen").assertIsDisplayed()
    }
}
