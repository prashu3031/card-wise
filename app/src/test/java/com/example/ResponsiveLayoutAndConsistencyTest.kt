package com.example

import androidx.activity.ComponentActivity
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.example.data.DemoPortfolioFactory
import com.example.model.CardWiseDestination
import com.example.model.ExpenseFilter
import com.example.model.ExpenseSubPage
import com.example.ui.screens.ExpenseTrackerCallbacks
import com.example.viewmodel.CardWiseUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class ResponsiveLayoutAndConsistencyTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun setupResponsiveShell(themeMode: String): MutableStateFlow<CardWiseUiState> {
        val basePortfolio = DemoPortfolioFactory.create(displayName = "Alex Morgan", email = "alex@example.com")
        val portfolio = basePortfolio.copy(
            profile = basePortfolio.profile.copy(themeMode = themeMode)
        )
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
                isLoading = false,
                isDemoMode = true,
                liveHasCards = true,
                currentDestination = CardWiseDestination.OVERVIEW,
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
                    cur.copy(portfolio = cur.portfolio.copy(profile = cur.portfolio.profile.copy(themeMode = next)))
                }
            },
            onUpdateProfile = { updated ->
                stateFlow.update { cur -> cur.copy(portfolio = cur.portfolio.copy(profile = updated)) }
            },
            onSelectCard = { cardId ->
                stateFlow.update { it.copy(selectedCardId = cardId) }
            }
        )

        val expenseCallbacks = ExpenseTrackerCallbacks(
            onSelectSubPage = { subPage ->
                stateFlow.update { cur ->
                    val forward = ExpenseSubPage.entries.indexOf(subPage) >=
                        ExpenseSubPage.entries.indexOf(cur.expenseSubPage)
                    cur.copy(expenseSubPage = subPage, expenseSubPageIsForward = forward)
                }
            },
            onUpdateExpenseFilter = { transform ->
                stateFlow.update { cur -> cur.copy(expenseFilter = transform(cur.expenseFilter)) }
            },
            onClearExpenseFilter = {
                stateFlow.update { cur -> cur.copy(expenseFilter = ExpenseFilter()) }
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

    private fun boundsOverlap(a: DpRect, b: DpRect): Boolean {
        val eps = 0.5.dp
        return a.left < b.right - eps &&
            a.right > b.left + eps &&
            a.top < b.bottom - eps &&
            a.bottom > b.top + eps
    }

    private fun assertWithinHorizontalBounds(bounds: DpRect, rootBounds: DpRect, label: String) {
        assertTrue(
            "$label clipped on left: ${bounds.left} < ${rootBounds.left}",
            bounds.left >= rootBounds.left - 1.dp
        )
        assertTrue(
            "$label clipped on right: ${bounds.right} > ${rootBounds.right}",
            bounds.right <= rootBounds.right + 1.dp
        )
    }

    private fun verifyCoreResponsiveFlows(themeMode: String, expectedWidthDp: Float) {
        val state = setupResponsiveShell(themeMode)
        val rootBounds = composeRule.onRoot().getUnclippedBoundsInRoot()
        assertTrue(
            "Expected root width ~$expectedWidthDp dp, was ${rootBounds.width}",
            kotlin.math.abs(rootBounds.width.value - expectedWidthDp) <= 4f
        )

        // 1. Floating bottom navigation dock fits cleanly within viewport width
        listOf(
            "bottom_nav_overview",
            "bottom_nav_expenses",
            "quick_add_dock_button",
            "bottom_nav_cards",
            "bottom_nav_bills"
        ).forEach { tag ->
            val node = composeRule.onNodeWithTag(tag)
            node.assertIsDisplayed()
            assertWithinHorizontalBounds(node.getUnclippedBoundsInRoot(), rootBounds, tag)
        }

        // 2. Side Navigation Drawer opens with constrained frosted width and closes on navigation
        composeRule.onNodeWithTag("open_drawer_button").performClick()
        composeRule.waitForIdle()
        val drawerNode = composeRule.onNodeWithTag("navigation_drawer_sheet")
        drawerNode.assertIsDisplayed()
        val drawerBounds = drawerNode.getUnclippedBoundsInRoot()
        assertTrue(
            "Drawer width ${drawerBounds.width} should be >= 272.dp",
            drawerBounds.width >= 271.dp
        )
        assertTrue(
            "Drawer width ${drawerBounds.width} should be <= 360.dp",
            drawerBounds.width <= 361.dp
        )
        assertTrue(
            "Drawer width ${drawerBounds.width} should leave scrim room on ${rootBounds.width}",
            drawerBounds.width < rootBounds.width
        )

        composeRule.onNodeWithTag("drawer_item_bills").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertEquals(CardWiseDestination.BILLS, state.value.currentDestination)
        composeRule.onNodeWithTag("bills_screen").assertIsDisplayed()

        // 3. Bills & Payments: horizontal single-line badges + no clipped Last Paid or Record Payment button
        val alertsBadge = composeRule.onNodeWithTag("bills_alerts_status_badge")
        alertsBadge.assertIsDisplayed()
        val alertsBadgeBounds = alertsBadge.getUnclippedBoundsInRoot()
        assertTrue(
            "Alerts status badge should be horizontal pill (height=${alertsBadgeBounds.height})",
            alertsBadgeBounds.height <= 42.dp
        )
        assertTrue(
            "Alerts status badge should not squash vertically (width=${alertsBadgeBounds.width})",
            alertsBadgeBounds.width >= 48.dp
        )
        assertWithinHorizontalBounds(alertsBadgeBounds, rootBounds, "bills_alerts_status_badge")

        val firstCard = state.value.portfolio.cards.first()
        composeRule.onNodeWithTag("bills_screen")
            .performScrollToNode(hasTestTag("record_payment_${firstCard.id}"))
        composeRule.waitForIdle()

        val cardStatusBadge = composeRule.onNodeWithTag("bill_status_badge_${firstCard.id}")
        cardStatusBadge.assertIsDisplayed()
        val cardStatusBounds = cardStatusBadge.getUnclippedBoundsInRoot()
        assertTrue(
            "Card bill status badge height ${cardStatusBounds.height} must stay single-line",
            cardStatusBounds.height <= 42.dp
        )
        assertWithinHorizontalBounds(cardStatusBounds, rootBounds, "bill_status_badge_${firstCard.id}")

        listOf(
            "bill_statement_bal_${firstCard.id}",
            "bill_min_due_${firstCard.id}",
            "bill_last_paid_${firstCard.id}",
            "record_payment_${firstCard.id}"
        ).forEach { tag ->
            val node = composeRule.onNodeWithTag(tag)
            node.assertIsDisplayed()
            assertWithinHorizontalBounds(node.getUnclippedBoundsInRoot(), rootBounds, tag)
        }

        // 4. Expense Tracker: horizontal tabs, aligned filter controls, non-overlapping AI header & button
        composeRule.onNodeWithTag("bottom_nav_expenses").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("expense_tracker_root").assertIsDisplayed()
        composeRule.onNodeWithTag("expense_subpage_bar").assertIsDisplayed()

        listOf(
            "expense_scope_dropdown",
            "expense_date_dropdown",
            "expense_open_filters_button"
        ).forEach { tag ->
            val node = composeRule.onNodeWithTag(tag)
            node.assertIsDisplayed()
            assertWithinHorizontalBounds(node.getUnclippedBoundsInRoot(), rootBounds, tag)
        }

        // Filter by first card in dropdown and verify long card labels stay bounded inside scope pill
        composeRule.onNodeWithTag("expense_scope_dropdown").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("${firstCard.cardName} ••${firstCard.lastFourDigits}").performClick()
        composeRule.waitForIdle()
        assertEquals(setOf(firstCard.id), state.value.expenseFilter.selectedCardIds)
        composeRule.onNodeWithText("All Cards").performClick()
        composeRule.waitForIdle()

        // Re-apply single-card filter directly so the closed pill displays the card name
        state.update { cur ->
            cur.copy(expenseFilter = cur.expenseFilter.copy(selectedCardIds = setOf(firstCard.id)))
        }
        composeRule.waitForIdle()
        assertWithinHorizontalBounds(
            composeRule.onNodeWithTag("expense_scope_dropdown").getUnclippedBoundsInRoot(),
            rootBounds,
            "expense_scope_dropdown_selected_card"
        )
        assertWithinHorizontalBounds(
            composeRule.onNodeWithTag("expense_open_filters_button").getUnclippedBoundsInRoot(),
            rootBounds,
            "expense_open_filters_button_with_card"
        )

        // Scroll to AI Spending Intelligence card and verify header & Generate Report never overlap
        composeRule.onNodeWithTag("expense_overview_tab")
            .performScrollToNode(hasTestTag("generate_expense_ai_report_btn"))
        composeRule.waitForIdle()

        val aiHeading = composeRule.onNodeWithTag("ai_intelligence_heading")
        val aiButton = composeRule.onNodeWithTag("generate_expense_ai_report_btn")
        aiHeading.assertIsDisplayed()
        aiButton.assertIsDisplayed()
        val headingBounds = aiHeading.getUnclippedBoundsInRoot()
        val buttonBounds = aiButton.getUnclippedBoundsInRoot()
        assertFalse(
            "AI Spending Intelligence heading ($headingBounds) and Generate Report ($buttonBounds) must not overlap",
            boundsOverlap(headingBounds, buttonBounds)
        )
        assertWithinHorizontalBounds(headingBounds, rootBounds, "ai_intelligence_heading")
        assertWithinHorizontalBounds(buttonBounds, rootBounds, "generate_expense_ai_report_btn")

        // Switch to Analytics tab and confirm chart renders cleanly
        composeRule.onNodeWithTag("expense_tab_analytics").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("expense_analytics_tab").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w360dp-h780dp-xxhdpi")
    fun compactMobile360dp_liquidGlass_layoutConsistency() {
        verifyCoreResponsiveFlows(themeMode = "LIQUID_GLASS", expectedWidthDp = 360f)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w360dp-h780dp-xxhdpi")
    fun compactMobile360dp_premiumDark_layoutConsistency() {
        verifyCoreResponsiveFlows(themeMode = "PREMIUM_DARK", expectedWidthDp = 360f)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
    fun standardMobile390dp_premiumLight_layoutConsistency() {
        verifyCoreResponsiveFlows(themeMode = "PREMIUM_LIGHT", expectedWidthDp = 390f)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
    fun standardMobile390dp_premiumDark_layoutConsistency() {
        verifyCoreResponsiveFlows(themeMode = "PREMIUM_DARK", expectedWidthDp = 390f)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w430dp-h932dp-xxhdpi")
    fun largeMobile430dp_liquidGlass_layoutConsistency() {
        verifyCoreResponsiveFlows(themeMode = "LIQUID_GLASS", expectedWidthDp = 430f)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w430dp-h932dp-xxhdpi")
    fun largeMobile430dp_premiumDark_layoutConsistency() {
        verifyCoreResponsiveFlows(themeMode = "PREMIUM_DARK", expectedWidthDp = 430f)
    }
}
