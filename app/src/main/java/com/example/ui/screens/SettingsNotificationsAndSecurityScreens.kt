package com.example.ui.screens

import android.view.WindowManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.SettingsPreferencesStore
import com.example.model.UserProfile
import com.example.security.BiometricAvailability
import com.example.security.CardWiseSecurityManager
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberBright
import com.example.ui.theme.AnimatedModalBody
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.asFinancialAmount
import com.example.ui.theme.livelyCardSurface
import com.example.viewmodel.CardWiseUiState
import kotlin.math.roundToInt

private val REMINDER_DAY_OPTIONS = listOf(
    14 to "14d",
    7 to "7d",
    5 to "5d",
    3 to "3d",
    1 to "1d",
    0 to "Due Date"
)

private val DELIVERY_TIME_OPTIONS = listOf(
    (8 to 0) to "8:00 AM",
    (9 to 0) to "9:00 AM",
    (12 to 0) to "12:00 PM",
    (18 to 0) to "6:00 PM",
    (20 to 0) to "8:00 PM"
)

internal fun parseReminderDaysCsv(csv: String): Set<Int> {
    val parsed = csv.split(",")
        .mapNotNull { it.trim().toIntOrNull() }
        .filter { it >= 0 }
        .toSet()
    return parsed.ifEmpty { setOf(7, 3, 1, 0) }
}

internal fun formatReminderDaysCsv(days: Set<Int>): String {
    val normalized = days.filter { it >= 0 }.sortedDescending()
    return if (normalized.isEmpty()) "0" else normalized.joinToString(",")
}

internal fun formatReminderDaysSummary(days: Set<Int>): String {
    if (days.isEmpty()) return "No days selected"
    val parts = days.sortedDescending().map { d ->
        if (d == 0) "due date" else "${d}d before"
    }
    return "Alerts sent: ${parts.joinToString(", ")}"
}

private fun formatDeliveryTime(hour: Int, minute: Int): String {
    val amPm = if (hour < 12) "AM" else "PM"
    val displayHour = when {
        hour == 0 -> 12
        hour > 12 -> hour - 12
        else -> hour
    }
    return "$displayHour:${minute.toString().padStart(2, '0')} $amPm"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun NotificationsSettingsScreen(
    uiState: CardWiseUiState,
    hasNotificationPermission: Boolean,
    onEnableNotifications: () -> Unit,
    onSendTestNotification: () -> Unit,
    onUpdateProfile: (UserProfile) -> Unit,
    onFeedback: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val profile = uiState.portfolio.profile
    var localPrefs by remember { mutableStateOf(SettingsPreferencesStore.load(context)) }
    var selectedDays by remember(profile.reminderDaysCsv) {
        mutableStateOf(parseReminderDaysCsv(profile.reminderDaysCsv))
    }
    var utilThreshold by remember(profile.utilizationAlertThreshold) {
        mutableFloatStateOf(profile.utilizationAlertThreshold.toFloat())
    }
    var showTimePicker by remember { mutableStateOf(false) }

    fun updateLocal(transform: (com.example.data.LocalSettingsPreferences) -> com.example.data.LocalSettingsPreferences) {
        localPrefs = SettingsPreferencesStore.update(context, transform)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("settings_screen_notifications")
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp)) {
            SettingsModuleTopBar(
                title = "Notifications & Reminders",
                subtitle = "Due dates, alerts & push schedule",
                onBack = onBack
            )
        }
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Push Permission & Status
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .livelyCardSurface(shape = RoundedCornerShape(22.dp), borderWidth = 1.dp)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (hasNotificationPermission) Icons.Default.NotificationsActive else Icons.Default.Notifications,
                                contentDescription = null,
                                tint = if (hasNotificationPermission) EmeraldPrimary else AmberBright
                            )
                            Text("Push Notifications", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        StatusPill(
                            label = if (hasNotificationPermission) "ALLOWED" else "OFF",
                            color = if (hasNotificationPermission) EmeraldPrimary else AmberBright
                        )
                    }
                    Text(
                        text = if (hasNotificationPermission) {
                            if (uiState.scheduledAlarmCount > 0) {
                                "${uiState.scheduledAlarmCount} payment alert(s) armed for upcoming due dates."
                            } else {
                                "Notifications allowed and ready for upcoming card due dates."
                            }
                        } else {
                            "Enable notification permission to receive scheduled payment due reminders."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!hasNotificationPermission) {
                        Button(
                            onClick = onEnableNotifications,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("settings_enable_notifications_button")
                        ) {
                            Text("Enable Notifications")
                        }
                    } else {
                        OutlinedButton(
                            onClick = onSendTestNotification,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("settings_test_notification_button")
                        ) {
                            Text("Send Test Alert")
                        }
                    }
                }
            }

            // Payment Reminders
            item {
                SettingsGroupedSection(
                    header = "Payment Reminders",
                    footer = formatReminderDaysSummary(selectedDays)
                ) {
                    SettingsToggleRow(
                        icon = Icons.Default.NotificationsActive,
                        iconTint = Color(0xFFE11D48),
                        title = "Enable Payment Reminders",
                        subtitle = "Schedule local alerts before statement due dates",
                        checked = localPrefs.paymentRemindersEnabled,
                        testTag = "notifications_payment_enabled_switch",
                        onCheckedChange = { enabled ->
                            updateLocal { it.copy(paymentRemindersEnabled = enabled) }
                        }
                    )
                    if (localPrefs.paymentRemindersEnabled) {
                        SettingsRowDivider()
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Reminder Days Before Due Date",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                REMINDER_DAY_OPTIONS.forEach { (days, label) ->
                                    val active = selectedDays.contains(days)
                                    FilterChip(
                                        selected = active,
                                        onClick = {
                                            val next = if (active && selectedDays.size > 1) {
                                                selectedDays - days
                                            } else if (active) {
                                                selectedDays
                                            } else {
                                                selectedDays + days
                                            }
                                            selectedDays = next
                                            onUpdateProfile(profile.copy(reminderDaysCsv = formatReminderDaysCsv(next)))
                                        },
                                        label = { Text(label) },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("reminder_day_chip_$days")
                                    )
                                }
                            }
                        }
                        SettingsRowDivider()
                        SettingsNavigationRow(
                            icon = Icons.Default.Timer,
                            iconTint = Color(0xFF0284C7),
                            title = "Delivery Time",
                            subtitle = "Preferred local reminder hour",
                            valueHint = formatDeliveryTime(localPrefs.reminderHour, localPrefs.reminderMinute),
                            testTag = "notifications_delivery_time_row",
                            onClick = { showTimePicker = true }
                        )
                    }
                }
            }

            // Per-card Reminder Toggles
            if (localPrefs.paymentRemindersEnabled && uiState.portfolio.cards.isNotEmpty()) {
                item {
                    SettingsGroupedSection(
                        header = "Per-Card Reminders",
                        footer = "Mute reminders for specific cards on autopay."
                    ) {
                        uiState.portfolio.cards.forEachIndexed { index, card ->
                            if (index > 0) SettingsRowDivider()
                            val isEnabled = !localPrefs.mutedReminderCardIds.contains(card.id)
                            SettingsToggleRow(
                                icon = Icons.Default.CreditCard,
                                iconTint = Color(0xFF2563EB),
                                title = card.cardName,
                                subtitle = "${card.bankName} •••• ${card.lastFourDigits}",
                                checked = isEnabled,
                                testTag = "card_reminder_switch_${card.id}",
                                onCheckedChange = { checked ->
                                    updateLocal { current ->
                                        val nextMuted = if (checked) {
                                            current.mutedReminderCardIds - card.id
                                        } else {
                                            current.mutedReminderCardIds + card.id
                                        }
                                        current.copy(mutedReminderCardIds = nextMuted)
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // Spending Alerts
            item {
                SettingsGroupedSection(header = "Spending Alerts") {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Credit Utilization Threshold", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                "${utilThreshold.roundToInt()}%",
                                style = MaterialTheme.typography.labelLarge.asFinancialAmount(),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = utilThreshold,
                            onValueChange = { utilThreshold = it },
                            onValueChangeFinished = {
                                onUpdateProfile(profile.copy(utilizationAlertThreshold = utilThreshold.roundToInt()))
                                onFeedback("Utilization alert threshold set to ${utilThreshold.roundToInt()}%")
                            },
                            valueRange = 10f..70f,
                            steps = 11,
                            modifier = Modifier.testTag("utilization_threshold_slider")
                        )
                    }
                    SettingsRowDivider()
                    SettingsToggleRow(
                        title = "Large Transaction Alerts",
                        subtitle = "Flag unusually large single charges",
                        checked = localPrefs.largeTxAlertsEnabled,
                        testTag = "alert_large_tx_switch",
                        onCheckedChange = { on -> updateLocal { it.copy(largeTxAlertsEnabled = on) } }
                    )
                    SettingsRowDivider()
                    SettingsToggleRow(
                        title = "Unusual Spend Alerts",
                        subtitle = "Highlight atypical merchant or category spikes",
                        checked = localPrefs.unusualSpendAlertsEnabled,
                        testTag = "alert_unusual_spend_switch",
                        onCheckedChange = { on -> updateLocal { it.copy(unusualSpendAlertsEnabled = on) } }
                    )
                    SettingsRowDivider()
                    SettingsToggleRow(
                        title = "Duplicate Charge Alerts",
                        subtitle = "Detect identical charges posted close together",
                        checked = localPrefs.duplicateAlertsEnabled,
                        testTag = "alert_duplicate_switch",
                        onCheckedChange = { on -> updateLocal { it.copy(duplicateAlertsEnabled = on) } }
                    )
                    SettingsRowDivider()
                    SettingsToggleRow(
                        title = "Statement Import Alerts",
                        subtitle = "Notify when PDF/CSV parsing finishes",
                        checked = localPrefs.importNotificationsEnabled,
                        testTag = "alert_import_switch",
                        onCheckedChange = { on -> updateLocal { it.copy(importNotificationsEnabled = on) } }
                    )
                }
            }

            // Rewards Alerts
            item {
                SettingsGroupedSection(header = "Rewards Alerts") {
                    SettingsToggleRow(
                        title = "Benefit Expiration Reminders",
                        subtitle = "Warn before monthly or annual credits expire",
                        checked = localPrefs.rewardExpirationAlertsEnabled,
                        testTag = "alert_reward_expiration_switch",
                        onCheckedChange = { on -> updateLocal { it.copy(rewardExpirationAlertsEnabled = on) } }
                    )
                    SettingsRowDivider()
                    SettingsToggleRow(
                        title = "Welcome Bonus Progress",
                        subtitle = "Remind before minimum spend deadlines",
                        checked = localPrefs.welcomeBonusAlertsEnabled,
                        testTag = "alert_welcome_bonus_switch",
                        onCheckedChange = { on -> updateLocal { it.copy(welcomeBonusAlertsEnabled = on) } }
                    )
                    SettingsRowDivider()
                    SettingsToggleRow(
                        title = "Rotating Category Reminders",
                        subtitle = "Prompt to activate quarterly bonus categories",
                        checked = localPrefs.rotatingCategoryAlertsEnabled,
                        testTag = "alert_rotating_category_switch",
                        onCheckedChange = { on -> updateLocal { it.copy(rotatingCategoryAlertsEnabled = on) } }
                    )
                }
            }
        }
    }

    if (showTimePicker) {
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Reminder Delivery Time", fontWeight = FontWeight.Bold) },
            text = {
                AnimatedModalBody {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        DELIVERY_TIME_OPTIONS.forEach { (hm, label) ->
                            val active = localPrefs.reminderHour == hm.first && localPrefs.reminderMinute == hm.second
                            Surface(
                                onClick = {
                                    updateLocal { it.copy(reminderHour = hm.first, reminderMinute = hm.second) }
                                    showTimePicker = false
                                    onFeedback("Reminders scheduled for $label")
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(label, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium)
                                    if (active) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showTimePicker = false }) { Text("Close") } }
        )
    }
}

@Composable
internal fun SecurityPrivacySettingsScreen(
    uiState: CardWiseUiState,
    onUpdateProfile: (UserProfile) -> Unit,
    onSignOut: () -> Unit,
    onFeedback: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val profile = uiState.portfolio.profile

    var availability by remember { mutableStateOf(CardWiseSecurityManager.checkAvailability(context)) }
    var lockEnabled by remember(profile.biometricLockEnabled) {
        mutableStateOf(
            if (CardWiseSecurityManager.hasLocalLockSetting(context)) {
                CardWiseSecurityManager.isLockEnabledLocal(context)
            } else {
                profile.biometricLockEnabled
            }
        )
    }
    var timeoutSeconds by remember { mutableStateOf(CardWiseSecurityManager.getLockTimeoutSeconds(context)) }
    var privacyShield by remember { mutableStateOf(CardWiseSecurityManager.isPrivacyShieldEnabled(context)) }
    var showTimeoutPicker by remember { mutableStateOf(false) }

    // Refresh enrollment status whenever returning from Android Security Settings.
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                availability = CardWiseSecurityManager.checkAvailability(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val activeTimeoutLabel = remember(timeoutSeconds) {
        CardWiseSecurityManager.TIMEOUT_OPTIONS.firstOrNull { it.first == timeoutSeconds }?.second ?: "Immediately"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("settings_screen_security")
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp)) {
            SettingsModuleTopBar(
                title = "Security & Privacy",
                subtitle = "Biometrics, lock timeout & screen protection",
                onBack = onBack
            )
        }
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Hardware & Enrollment Status Card
            item {
                val isAvail = availability is BiometricAvailability.Available
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .livelyCardSurface(shape = RoundedCornerShape(22.dp), borderWidth = 1.dp)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (isAvail) Icons.Default.Fingerprint else Icons.Default.Warning,
                                contentDescription = null,
                                tint = if (isAvail) EmeraldPrimary else AmberBright
                            )
                            Text("Device Auth Status", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        StatusPill(
                            label = if (isAvail) "READY" else "SETUP",
                            color = if (isAvail) EmeraldPrimary else AmberBright
                        )
                    }
                    Text(
                        text = when (val status = availability) {
                            is BiometricAvailability.Available -> status.label
                            is BiometricAvailability.Unavailable -> status.reason
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (availability is BiometricAvailability.Unavailable && (availability as BiometricAvailability.Unavailable).canEnroll) {
                        Button(
                            onClick = { CardWiseSecurityManager.openEnrollmentSettings(context) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("security_open_device_settings_button")
                        ) {
                            Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Open Device Security Settings")
                        }
                    }
                }
            }

            // App Lock Controls
            item {
                SettingsGroupedSection(
                    header = "App Lock",
                    footer = "Enabling app lock prompts your fingerprint, face unlock, or device PIN right away to verify setup, and re-locks CardWise automatically when you reopen it."
                ) {
                    SettingsToggleRow(
                        icon = Icons.Default.Lock,
                        iconTint = Color(0xFF059669),
                        title = "Biometric App Lock",
                        subtitle = "Require fingerprint, face unlock, or PIN on open",
                        checked = lockEnabled,
                        testTag = "settings_biometric_lock_switch",
                        onCheckedChange = { enable ->
                            if (!enable) {
                                lockEnabled = false
                                CardWiseSecurityManager.setLockEnabledLocal(context, false)
                                onUpdateProfile(profile.copy(biometricLockEnabled = false))
                                onFeedback("Biometric app lock turned off")
                            } else {
                                val currentAvail = CardWiseSecurityManager.checkAvailability(context)
                                availability = currentAvail
                                if (currentAvail is BiometricAvailability.Unavailable) {
                                    onFeedback(currentAvail.reason)
                                    return@SettingsToggleRow
                                }
                                val activity = CardWiseSecurityManager.findFragmentActivity(context)
                                if (activity == null) {
                                    lockEnabled = true
                                    CardWiseSecurityManager.setLockEnabledLocal(context, true)
                                    onUpdateProfile(profile.copy(biometricLockEnabled = true))
                                    onFeedback("Biometric app lock enabled")
                                    return@SettingsToggleRow
                                }
                                CardWiseSecurityManager.promptUnlock(
                                    activity = activity,
                                    title = "Enable Biometric Lock",
                                    subtitle = "Confirm with fingerprint, face unlock, or device PIN",
                                    onAuthenticated = {
                                        lockEnabled = true
                                        CardWiseSecurityManager.setLockEnabledLocal(context, true)
                                        CardWiseSecurityManager.clearBackgroundTimestamp(context)
                                        onUpdateProfile(profile.copy(biometricLockEnabled = true))
                                        onFeedback("Biometric app lock verified & enabled")
                                    },
                                    onError = { msg -> onFeedback(msg) },
                                    onCancelled = { onFeedback("Verification cancelled — app lock not changed") },
                                    onUnavailableFallback = { reason -> onFeedback(reason) }
                                )
                            }
                        }
                    )
                    SettingsRowDivider()
                    SettingsNavigationRow(
                        icon = Icons.Default.Timer,
                        iconTint = Color(0xFF2563EB),
                        title = "Auto-Lock Timeout",
                        subtitle = "Lock when returning from background",
                        valueHint = activeTimeoutLabel,
                        testTag = "security_timeout_row",
                        onClick = { showTimeoutPicker = true }
                    )
                    SettingsRowDivider()
                    SettingsToggleRow(
                        icon = Icons.Default.VisibilityOff,
                        iconTint = Color(0xFF7C3AED),
                        title = "Hide App Previews",
                        subtitle = "Block screenshots and blur recent-apps snapshot",
                        checked = privacyShield,
                        testTag = "security_privacy_shield_switch",
                        onCheckedChange = { enabled ->
                            privacyShield = enabled
                            CardWiseSecurityManager.setPrivacyShieldEnabled(context, enabled)
                            val activity = CardWiseSecurityManager.findFragmentActivity(context)
                            if (enabled) {
                                activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                            } else {
                                activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                            }
                            onFeedback(if (enabled) "Privacy screen shield enabled" else "Privacy screen shield disabled")
                        }
                    )
                }
            }

            // Live Test Prompt
            item {
                OutlinedButton(
                    onClick = {
                        val activity = CardWiseSecurityManager.findFragmentActivity(context)
                        if (activity == null) {
                            onFeedback("Unable to launch prompt from this context.")
                            return@OutlinedButton
                        }
                        CardWiseSecurityManager.promptUnlock(
                            activity = activity,
                            title = "Test Biometric Unlock",
                            subtitle = "Verify fingerprint, face unlock, or device PIN",
                            onAuthenticated = { onFeedback("Authentication succeeded") },
                            onError = { msg -> onFeedback(msg) },
                            onCancelled = { onFeedback("Prompt cancelled") },
                            onUnavailableFallback = { reason -> onFeedback(reason) }
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("security_test_prompt_button")
                ) {
                    Icon(Icons.Default.Fingerprint, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Test Lock Prompt Now")
                }
            }

            // Session Management & Data Protection
            item {
                SettingsGroupedSection(header = "Session & Data Protection") {
                    SettingsInfoRow("Card Numbers", "Masked last 4 digits only")
                    SettingsRowDivider()
                    SettingsInfoRow("CVVs, PINs & Passwords", "Never collected or stored")
                    SettingsRowDivider()
                    SettingsInfoRow("Local Lock Storage", "Encrypted device preferences")
                    SettingsRowDivider()
                    Column(modifier = Modifier.padding(14.dp)) {
                        OutlinedButton(
                            onClick = onSignOut,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("security_sign_out_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Sign Out of This Device")
                        }
                    }
                }
            }
        }
    }

    if (showTimeoutPicker) {
        AlertDialog(
            onDismissRequest = { showTimeoutPicker = false },
            title = { Text("App Lock Timeout", fontWeight = FontWeight.Bold) },
            text = {
                AnimatedModalBody {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        CardWiseSecurityManager.TIMEOUT_OPTIONS.forEach { (seconds, label) ->
                            val active = timeoutSeconds == seconds
                            Surface(
                                onClick = {
                                    timeoutSeconds = seconds
                                    CardWiseSecurityManager.setLockTimeoutSeconds(context, seconds)
                                    showTimeoutPicker = false
                                    onFeedback("Auto-lock set to $label")
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(label, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium)
                                    if (active) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showTimeoutPicker = false }) { Text("Close") } }
        )
    }
}
