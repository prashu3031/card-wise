package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.CardWisePortfolioData
import com.example.data.SettingsPreferencesStore
import com.example.model.UserProfile
import com.example.security.CardWiseSecurityManager
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.formatReminderDaysCsv
import com.example.ui.screens.formatReminderDaysSummary
import com.example.ui.screens.parseReminderDaysCsv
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
class SettingsAndBiometricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("cardwise_security_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("cardwise_settings_prefs", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test
    fun securityManager_persistsLockAndEnforcesTimeoutRelock() {
        assertFalse(CardWiseSecurityManager.hasLocalLockSetting(context))
        assertFalse(CardWiseSecurityManager.isLockEnabledLocal(context))

        CardWiseSecurityManager.setLockEnabledLocal(context, true)
        assertTrue(CardWiseSecurityManager.hasLocalLockSetting(context))
        assertTrue(CardWiseSecurityManager.isLockEnabledLocal(context))

        // Immediate timeout (0s) relocks right away after backgrounding
        CardWiseSecurityManager.setLockTimeoutSeconds(context, 0)
        CardWiseSecurityManager.recordAppBackgrounded(context, nowMs = 1_000L)
        assertTrue(CardWiseSecurityManager.shouldRelockOnResume(context, nowMs = 1_000L))

        // 60s timeout respects grace period
        CardWiseSecurityManager.setLockTimeoutSeconds(context, 60)
        CardWiseSecurityManager.recordAppBackgrounded(context, nowMs = 10_000L)
        assertFalse(CardWiseSecurityManager.shouldRelockOnResume(context, nowMs = 45_000L))
        assertTrue(CardWiseSecurityManager.shouldRelockOnResume(context, nowMs = 70_000L))

        // Clearing timestamp suppresses duplicate relock until next ON_STOP
        CardWiseSecurityManager.clearBackgroundTimestamp(context)
        assertFalse(CardWiseSecurityManager.shouldRelockOnResume(context, nowMs = 200_000L))

        // Privacy shield preference persists
        CardWiseSecurityManager.setPrivacyShieldEnabled(context, true)
        assertTrue(CardWiseSecurityManager.isPrivacyShieldEnabled(context))
    }

    @Test
    fun reminderDaysHelpers_parseFormatAndSummarizeCleanly() {
        val parsed = parseReminderDaysCsv("14, 7, 1, 0")
        assertEquals(setOf(14, 7, 1, 0), parsed)
        assertEquals("14,7,1,0", formatReminderDaysCsv(parsed))
        assertTrue(formatReminderDaysSummary(parsed).contains("14d before"))
        assertTrue(formatReminderDaysSummary(parsed).contains("due date"))
        assertEquals(setOf(7, 3, 1, 0), parseReminderDaysCsv("invalid"))
    }

    @Test
    fun settingsPreferencesStore_updatesAndPersistsFields() {
        val updated = SettingsPreferencesStore.update(context) {
            it.copy(
                reminderHour = 18,
                reminderMinute = 0,
                largeTxAlertsEnabled = false,
                lastBackupTimestamp = "Dec 21, 2026"
            )
        }
        assertEquals(18, updated.reminderHour)
        assertFalse(updated.largeTxAlertsEnabled)
        assertEquals("Dec 21, 2026", SettingsPreferencesStore.load(context).lastBackupTimestamp)
    }

    @Test
    fun settingsScreen_landingShowsAllCategoriesAndNavigatesWithBack() {
        var latestProfile = UserProfile(
            displayName = "Alex Rivera",
            reminderDaysCsv = "7,3,1,0",
            timeZoneId = com.example.domain.CountryCurrencyCatalog.detectDeviceTimeZoneId()
        )
        val state = CardWiseUiState(
            portfolio = CardWisePortfolioData(profile = latestProfile),
            isDemoMode = false
        )

        composeTestRule.setContent {
            CardWiseTheme(themeMode = "LIQUID_GLASS") {
                SettingsScreen(
                    uiState = state,
                    userDisplayName = "Alex Rivera",
                    userEmail = "alex@example.com",
                    hasNotificationPermission = true,
                    onEnableNotifications = {},
                    onSendTestNotification = {},
                    onUpdateProfile = { latestProfile = it },
                    onSwitchMode = {},
                    onExportCsv = { "card,balance" },
                    onFeedback = {},
                    onSignOut = {},
                    onDeleteAccountData = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_category_account_profile").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_category_regional").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_category_appearance").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_category_notifications").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_screen").performScrollToNode(hasTestTag("settings_category_security"))
        composeTestRule.onNodeWithTag("settings_category_security").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_screen").performScrollToNode(hasTestTag("settings_category_banking_fx"))
        composeTestRule.onNodeWithTag("settings_category_banking_fx").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_screen").performScrollToNode(hasTestTag("settings_category_data_backup"))
        composeTestRule.onNodeWithTag("settings_category_data_backup").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_screen").performScrollToNode(hasTestTag("settings_category_about"))
        composeTestRule.onNodeWithTag("settings_category_about").assertIsDisplayed()

        // Navigate into Security & Privacy and return cleanly
        composeTestRule.onNodeWithTag("settings_screen").performScrollToNode(hasTestTag("settings_category_security"))
        composeTestRule.onNodeWithTag("settings_category_security").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_screen_security").assertIsDisplayed()
        composeTestRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("settings_biometric_lock_switch"))
        composeTestRule.onNodeWithTag("settings_biometric_lock_switch").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_module_back_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_screen").assertIsDisplayed()

        // Navigate into Notifications & toggle 14d chip
        composeTestRule.onNodeWithTag("settings_screen").performScrollToNode(hasTestTag("settings_category_notifications"))
        composeTestRule.onNodeWithTag("settings_category_notifications").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_screen_notifications").assertIsDisplayed()
        composeTestRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("reminder_day_chip_14"))
        composeTestRule.onNodeWithTag("reminder_day_chip_14").performClick()
        composeTestRule.waitForIdle()
        assertEquals("14,7,3,1,0", latestProfile.reminderDaysCsv)
        composeTestRule.onNodeWithTag("settings_module_back_button").performClick()
        composeTestRule.waitForIdle()

        // Navigate into Regional -> switch off Auto Timezone -> filter searchable timezone picker
        composeTestRule.onNodeWithTag("settings_screen").performScrollToNode(hasTestTag("settings_category_regional"))
        composeTestRule.onNodeWithTag("settings_category_regional").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("settings_auto_timezone_switch"))
        composeTestRule.onNodeWithTag("settings_auto_timezone_switch").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("settings_timezone_picker_button"))
        composeTestRule.onNodeWithTag("settings_timezone_picker_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("timezone_search_input").performTextInput("Tokyo")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("timezone_search_input").assertIsDisplayed()
    }
}
