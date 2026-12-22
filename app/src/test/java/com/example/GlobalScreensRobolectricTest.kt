package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.example.data.CardWisePortfolioData
import com.example.domain.FxSnapshot
import com.example.model.CreditCard
import com.example.model.TravelTrip
import com.example.model.UserProfile
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TravelWalletScreen
import com.example.ui.theme.CardWiseTheme
import com.example.viewmodel.CardWiseUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GlobalScreensRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleGlobalState(): CardWiseUiState {
        val cards = listOf(
            CreditCard(
                id = "c_us_vx",
                bankName = "Capital One",
                cardName = "Venture X",
                countryCode = "US",
                currency = "USD",
                network = "VISA",
                creditLimit = 20000.0,
                currentBalance = 1200.0,
                noForeignTransactionFee = true,
                foreignTransactionFeePercent = 0.0
            ),
            CreditCard(
                id = "c_in_inf",
                bankName = "HDFC Bank",
                cardName = "Infinia",
                countryCode = "IN",
                currency = "INR",
                network = "VISA",
                creditLimit = 1000000.0,
                currentBalance = 45000.0,
                foreignTransactionFeePercent = 2.0
            )
        )
        val trips = listOf(
            TravelTrip(
                id = "t_tokyo",
                name = "Tokyo Autumn Trip",
                destinationCountryCode = "JP",
                destinationCurrency = "JPY",
                startDate = "2026-10-01",
                endDate = "2026-10-12",
                budgetAmount = 300000.0,
                packedCardIdsCsv = "c_us_vx"
            )
        )
        return CardWiseUiState(
            isLoading = false,
            isDemoMode = true,
            fxSnapshot = FxSnapshot(
                baseCurrency = "USD",
                ratesFromUsd = mapOf("USD" to 1.0, "INR" to 84.5, "JPY" to 153.5, "EUR" to 0.92),
                dateIso = "2026-12-20",
                source = "FRANKFURTER",
                isEstimated = false
            ),
            portfolio = CardWisePortfolioData(
                profile = UserProfile(
                    homeCountryCode = "US",
                    dashboardCurrency = "USD",
                    preferredCurrency = "USD",
                    preferredLanguage = "en",
                    biometricLockEnabled = false
                ),
                cards = cards,
                trips = trips
            )
        )
    }

    @Test
    fun travelWalletScreen_rendersFxConverterTripsAndOpensAddDialog() {
        val state = sampleGlobalState()
        composeTestRule.setContent {
            CardWiseTheme(themeMode = "LIQUID_GLASS") {
                TravelWalletScreen(
                    uiState = state,
                    onSaveTrip = { _, _ -> },
                    onDeleteTrip = {},
                    onRefreshFx = {},
                    onSwitchMode = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("travel_wallet_screen").assertIsDisplayed()
        composeTestRule.onAllNodes(hasScrollToNodeAction()).onFirst().performScrollToNode(hasTestTag("add_travel_trip_button"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("add_travel_trip_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("save_travel_trip_button").assertIsDisplayed()
    }

    @Test
    fun settingsScreen_rendersGlobalRegionControls() {
        val state = sampleGlobalState()
        composeTestRule.setContent {
            CardWiseTheme(themeMode = "PREMIUM_DARK") {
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
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_category_regional").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_screen_regional").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_country_picker_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_currency_picker_button").assertIsDisplayed()
    }
}
