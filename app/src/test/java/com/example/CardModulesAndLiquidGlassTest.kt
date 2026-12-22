package com.example

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.example.data.CardWisePortfolioData
import com.example.model.CardBenefit
import com.example.model.CardTransaction
import com.example.model.CreditCard
import com.example.model.UserProfile
import com.example.ui.screens.CardsScreen
import com.example.ui.theme.CardWiseTheme
import com.example.ui.theme.CardWiseThemeOption
import com.example.viewmodel.CardWiseUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CardModulesAndLiquidGlassTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun sampleState(): CardWiseUiState {
        val card = CreditCard(
            id = "c_flex",
            bankName = "Chase",
            cardName = "Freedom Flex",
            countryCode = "US",
            currency = "USD",
            network = "MASTERCARD",
            lastFourDigits = "4451",
            creditLimit = 10000.0,
            currentBalance = 2000.12,
            statementBalance = 2000.12,
            minimumPaymentDue = 49.0,
            paymentDueDate = "2026-12-26",
            paymentStatus = "PENDING",
            pointsBalance = 12500L,
            pointValueCents = 1.0,
            baseRewardRate = 1.0,
            diningRate = 3.0
        )
        val txs = listOf(
            CardTransaction(
                id = "tx_1",
                cardId = "c_flex",
                merchant = "Whole Foods Market",
                amount = 112.40,
                currency = "USD",
                category = "GROCERIES",
                transactionDate = "2026-12-19",
                rewardPointsEarned = 112L
            ),
            CardTransaction(
                id = "tx_2",
                cardId = "c_flex",
                merchant = "Blue Bottle Coffee",
                amount = 18.50,
                currency = "USD",
                category = "RESTAURANTS_DINING",
                transactionDate = "2026-12-18",
                rewardPointsEarned = 55L
            )
        )
        val benefits = listOf(
            CardBenefit(
                id = "b_1",
                cardId = "c_flex",
                benefitName = "Travel Credit",
                category = "TRAVEL",
                totalValue = 100.0,
                usedValue = 25.0,
                currency = "USD"
            )
        )
        return CardWiseUiState(
            isLoading = false,
            isDemoMode = false,
            portfolio = CardWisePortfolioData(
                profile = UserProfile(homeCountryCode = "US", dashboardCurrency = "USD"),
                cards = listOf(card),
                transactions = txs,
                benefits = benefits
            )
        )
    }

    @Test
    fun liquidGlassModalSurfacesAreHighOpacity() {
        var surfaceAlpha = 0f
        var containerHighAlpha = 0f
        var containerLowestAlpha = 0f

        composeRule.setContent {
            CardWiseTheme(themeMode = "LIQUID_GLASS") {
                surfaceAlpha = MaterialTheme.colorScheme.surface.alpha
                containerHighAlpha = MaterialTheme.colorScheme.surfaceContainerHigh.alpha
                containerLowestAlpha = MaterialTheme.colorScheme.surfaceContainerLowest.alpha
            }
        }
        composeRule.waitForIdle()
        assertTrue("Expected surface alpha >= 0.92 but was $surfaceAlpha", surfaceAlpha >= 0.92f)
        assertTrue("Expected surfaceContainerHigh alpha >= 0.92 but was $containerHighAlpha", containerHighAlpha >= 0.92f)
        assertTrue("Expected surfaceContainerLowest alpha >= 0.92 but was $containerLowestAlpha", containerLowestAlpha >= 0.92f)
    }

    @Test
    fun cardsScreenNavigatesAllSixModulesAndReturnsToOverview() {
        var recordedAmount: Double? = null
        val state = sampleState()

        composeRule.setContent {
            CardWiseTheme(themeMode = "LIQUID_GLASS") {
                CardsScreen(
                    uiState = state,
                    selectedCardId = "c_flex",
                    onSaveCard = { _, _ -> },
                    onDeleteCard = {},
                    onAnalyzeStatement = { _, _, _ -> },
                    onToggleDraftTx = {},
                    onConfirmStatementImport = { _, _, _ -> },
                    onConfirmNewCardImport = {},
                    onStatementReadError = {},
                    onDismissStatementDraft = {},
                    onSyncCardMetadata = {},
                    onLookupCardMetadata = { _, _, _ -> },
                    onRecordPayment = { _, amt, _, _ -> recordedAmount = amt },
                    onSwitchMode = {}
                )
            }
        }

        val moduleChecks = listOf(
            "card_shortcut_rewards" to "card_module_rewards_screen",
            "card_shortcut_benefits" to "card_module_benefits_screen",
            "card_shortcut_earn_rates" to "card_module_earn_rates_screen",
            "card_shortcut_transactions" to "card_module_transactions_screen",
            "card_shortcut_payments" to "card_module_payments_screen",
            "card_shortcut_card_details" to "card_module_details_screen"
        )

        moduleChecks.forEach { (shortcutTag, screenTag) ->
            composeRule.mainClock.advanceTimeBy(500L)
            composeRule.waitForIdle()
            composeRule.onAllNodes(hasScrollToNodeAction()).onFirst().performScrollToNode(hasTestTag(shortcutTag))
            composeRule.waitForIdle()
            composeRule.onNodeWithTag(shortcutTag).performClick()
            composeRule.mainClock.advanceTimeBy(600L)
            composeRule.waitForIdle()
            composeRule.onNodeWithTag(screenTag).assertExists()

            if (screenTag == "card_module_payments_screen") {
                composeRule.onAllNodes(hasScrollToNodeAction()).onFirst()
                    .performScrollToNode(hasTestTag("card_module_record_payment_button"))
                composeRule.waitForIdle()
                composeRule.onNodeWithTag("card_module_record_payment_button").performClick()
                composeRule.mainClock.advanceTimeBy(400L)
                composeRule.onNodeWithTag("record_payment_amount_input").performTextClearance()
                composeRule.onNodeWithTag("record_payment_amount_input").performTextInput("250.00")
                composeRule.onNodeWithTag("confirm_record_payment_button").performClick()
                composeRule.waitForIdle()
                assertEquals(250.0, recordedAmount ?: 0.0, 0.01)
            }

            composeRule.onNodeWithTag("card_module_back_button").performClick()
            composeRule.mainClock.advanceTimeBy(600L)
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("selected_card_details_c_flex").assertExists()
        }
    }
}
