package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.domain.CardWiseEngine
import com.example.domain.CountryCurrencyCatalog
import com.example.domain.ForeignExchangeEngine
import com.example.domain.OpenBankingConnectivityCatalog
import com.example.model.CreditCard
import com.example.model.FamilyMember
import com.example.model.ReminderItem
import com.example.model.UserProfile
import com.example.ui.components.CardWiseFilterPill
import com.example.ui.components.DemoModeBanner
import com.example.ui.components.EmptyPortfolioCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.SecurityNoticeFooter
import com.example.ui.components.StatusPill
import com.example.ui.components.ThemeOptionCard
import com.example.ui.theme.AmberBright
import com.example.ui.theme.CobaltSecondary
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.CardWiseThemeOption
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.asFinancialAmount
import com.example.ui.theme.livelyCardSurface
import com.example.viewmodel.CardWiseUiState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

// ============================================================================
// 1. FAMILY MANAGEMENT SCREEN
// ============================================================================

@Composable
fun FamilyManagementScreen(
    uiState: CardWiseUiState,
    onInviteMember: (FamilyMember) -> Unit,
    onUpdateRole: (String, String, String) -> Unit,
    onSwitchMode: (Boolean) -> Unit
) {
    val portfolio = uiState.portfolio
    var showInviteDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize().testTag("family_management_screen")) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                DemoModeBanner(
                    isDemoMode = uiState.isDemoMode,
                    onSwitchMode = { onSwitchMode(!uiState.isDemoMode) }
                )
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Default.FamilyRestroom, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Household & Shared Access", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = "Assign clear Admin, Editor, or Viewer permissions for household credit card coordination. Only cards you select are marked for sharing.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (portfolio.familyMembers.isEmpty()) {
                item {
                    EmptyPortfolioCard(
                        title = "No Household Members Yet",
                        message = "Invite a spouse, partner, or family member to coordinate payment reminders and shared cards.",
                        actionText = "Invite Member",
                        onAction = { showInviteDialog = true }
                    )
                }
            } else {
                items(portfolio.familyMembers, key = { it.id }) { member ->
                    val statusColor = when (member.inviteStatus) {
                        "ACTIVE" -> EmeraldPrimary
                        "INVITED" -> AmberBright
                        else -> CrimsonError
                    }
                    val sharedNames = member.sharedCardIdsCsv.split(",")
                        .map { it.trim() }
                        .filter { it.isNotBlank() }
                        .mapNotNull { id -> portfolio.cards.firstOrNull { it.id == id }?.cardName }

                    Card(
                        modifier = Modifier.fillMaxWidth().testTag("family_member_${member.id}"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        member.memberName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        member.memberEmail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                StatusPill(label = member.inviteStatus, color = statusColor)
                            }
                            Text(
                                text = if (sharedNames.isNotEmpty()) "Shared cards: ${sharedNames.joinToString(", ")}" else "No specific cards selected",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("ADMIN", "EDITOR", "VIEWER").forEach { role ->
                                    FilterChip(
                                        selected = member.role == role,
                                        onClick = { onUpdateRole(member.id, role, member.inviteStatus) },
                                        label = { Text(role.lowercase().replaceFirstChar { it.uppercase() }) }
                                    )
                                }
                                if (member.inviteStatus != "REVOKED") {
                                    TextButton(onClick = { onUpdateRole(member.id, member.role, "REVOKED") }) {
                                        Text("Revoke", color = CrimsonError)
                                    }
                                } else {
                                    TextButton(onClick = { onUpdateRole(member.id, member.role, "ACTIVE") }) {
                                        Text("Restore", color = EmeraldPrimary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showInviteDialog = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp).testTag("invite_family_fab")
        ) {
            Icon(Icons.Default.Add, contentDescription = "Invite family member")
        }
    }

    if (showInviteDialog) {
        InviteFamilyDialog(
            cards = portfolio.cards,
            onDismiss = { showInviteDialog = false },
            onInvite = {
                onInviteMember(it)
                showInviteDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InviteFamilyDialog(
    cards: List<CreditCard>,
    onDismiss: () -> Unit,
    onInvite: (FamilyMember) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("VIEWER") }
    val selectedCardIds = remember { mutableStateListOf<String>() }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        title = { Text("Invite Household Member") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Member Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Member Email") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Permission Role", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("ADMIN", "EDITOR", "VIEWER").forEach { r ->
                        FilterChip(
                            selected = role == r,
                            onClick = { role = r },
                            label = { Text(r.lowercase().replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }
                if (cards.isNotEmpty()) {
                    Text("Cards to Share", style = MaterialTheme.typography.labelMedium)
                    cards.forEach { card ->
                        val checked = card.id in selectedCardIds
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    if (it) selectedCardIds.add(card.id) else selectedCardIds.remove(card.id)
                                }
                            )
                            Text("${card.cardName} (•••• ${card.lastFourDigits})", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (name.isBlank() || email.isBlank()) return@Button
                onInvite(
                    FamilyMember(
                        memberName = name.trim(),
                        memberEmail = email.trim(),
                        role = role,
                        inviteStatus = "INVITED",
                        sharedCardIdsCsv = selectedCardIds.joinToString(",")
                    )
                )
            }) { Text("Send Invite") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

// ============================================================================
// 2. NOTIFICATION CENTER SCREEN
// ============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NotificationCenterScreen(
    uiState: CardWiseUiState,
    hasNotificationPermission: Boolean,
    onEnableNotifications: () -> Unit,
    onSendTestNotification: () -> Unit,
    onGenerateReminders: () -> Unit,
    onUpdateReminder: (ReminderItem, Boolean, String, Boolean) -> Unit,
    onSwitchMode: (Boolean) -> Unit
) {
    val reminders = uiState.portfolio.reminders
    val profile = uiState.portfolio.profile
    var showOnlyActive by remember { mutableStateOf(true) }

    val displayed = remember(reminders, showOnlyActive) {
        if (showOnlyActive) reminders.filter { !it.resolved } else reminders
    }

    val snoozeTargetDate = remember(profile.timeZoneId) {
        val tz = if (profile.timeZoneId.isBlank() || profile.timeZoneId == "AUTO") {
            TimeZone.getDefault()
        } else {
            TimeZone.getTimeZone(profile.timeZoneId)
        }
        val cal = Calendar.getInstance(tz)
        cal.add(Calendar.DAY_OF_YEAR, 3)
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = tz }.format(cal.time)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("notification_center_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            DemoModeBanner(
                isDemoMode = uiState.isDemoMode,
                onSwitchMode = { onSwitchMode(!uiState.isDemoMode) }
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            if (hasNotificationPermission) EmeraldPrimary.copy(alpha = 0.45f) else AmberBright.copy(alpha = 0.55f),
                            RoundedCornerShape(16.dp)
                        )
                        .padding(14.dp)
                ) {
                    val stackAction = maxWidth < 400.dp
                    val sub = when {
                        !hasNotificationPermission -> "Grant notification permission so due-date alerts appear on your phone."
                        uiState.scheduledAlarmCount > 0 ->
                            "${uiState.scheduledAlarmCount} scheduled • Next: ${uiState.nextScheduledAlarmLabel ?: "Upcoming due date"}"
                        else -> "Schedule: ${uiState.portfolio.profile.reminderDaysCsv} days before due at 9:00 AM."
                    }

                    val headerContent: @Composable (Modifier) -> Unit = { colMod ->
                        Row(
                            modifier = colMod,
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = null,
                                tint = if (hasNotificationPermission) EmeraldPrimary else AmberBright
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Phone Push Alerts",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    StatusPill(
                                        label = if (hasNotificationPermission) "ACTIVE" else "DISABLED",
                                        color = if (hasNotificationPermission) EmeraldPrimary else AmberBright
                                    )
                                }
                                Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    val actionButton: @Composable (Modifier) -> Unit = { btnMod ->
                        if (!hasNotificationPermission) {
                            Button(
                                onClick = onEnableNotifications,
                                modifier = btnMod.minimumInteractiveComponentSize().testTag("notifications_enable_button")
                            ) {
                                Text("Enable Alerts", maxLines = 1, softWrap = false)
                            }
                        } else {
                            OutlinedButton(
                                onClick = onSendTestNotification,
                                modifier = btnMod.minimumInteractiveComponentSize().testTag("notifications_test_alert_button")
                            ) {
                                Text("Test Alert", maxLines = 1, softWrap = false)
                            }
                        }
                    }

                    if (stackAction) {
                        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            headerContent(Modifier.fillMaxWidth())
                            actionButton(Modifier.fillMaxWidth())
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            headerContent(Modifier.weight(1f))
                            actionButton(Modifier)
                        }
                    }
                }
            }
        }

        item {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CardWiseFilterPill(
                        label = "Active (${reminders.count { !it.resolved }})",
                        selected = showOnlyActive,
                        onClick = { showOnlyActive = true }
                    )
                    CardWiseFilterPill(
                        label = "All (${reminders.size})",
                        selected = !showOnlyActive,
                        onClick = { showOnlyActive = false }
                    )
                }
                OutlinedButton(
                    onClick = onGenerateReminders,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("sync_reminders_button")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Sync reminders", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Sync", maxLines = 1, softWrap = false)
                }
            }
        }

        if (displayed.isEmpty()) {
            item {
                EmptyPortfolioCard(
                    title = "You're All Caught Up",
                    message = "No active reminders right now. Tap Sync to scan upcoming card due dates.",
                    actionText = "Scan Due Dates",
                    onAction = onGenerateReminders
                )
            }
        } else {
            items(displayed, key = { it.id }) { rem ->
                val accent = when (rem.reminderType) {
                    "PAYMENT_DUE" -> CrimsonError
                    "REWARD_EXPIRING" -> AmberBright
                    "UNUSUAL_SPEND" -> CrimsonError
                    else -> CobaltSecondary
                }
                Card(
                    modifier = Modifier.fillMaxWidth().testTag("reminder_card_${rem.id}"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (!rem.read && !rem.resolved) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        }
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(
                                label = rem.reminderType.replace("_", " "),
                                color = accent
                            )
                            Text(
                                text = if (rem.dueDate.isBlank()) "—" else CountryCurrencyCatalog.formatDateForUser(
                                    rem.dueDate,
                                    profile.dateFormatPreference,
                                    profile.homeCountryCode
                                ),
                                fontFamily = MonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = rem.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = rem.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (rem.snoozedUntil.isNotBlank() && !rem.resolved) {
                            Text(
                                text = "Snoozed until ${
                                    CountryCurrencyCatalog.formatDateForUser(
                                        rem.snoozedUntil,
                                        profile.dateFormatPreference,
                                        profile.homeCountryCode
                                    )
                                }",
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberBright
                            )
                        }
                        if (!rem.resolved) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (!rem.read) {
                                    TextButton(onClick = { onUpdateReminder(rem, true, rem.snoozedUntil, false) }) {
                                        Text("Mark Read")
                                    }
                                }
                                TextButton(onClick = { onUpdateReminder(rem, true, snoozeTargetDate, false) }) {
                                    Icon(Icons.Default.Snooze, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Snooze 3d")
                                }
                                TextButton(onClick = { onUpdateReminder(rem, true, "", true) }) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Resolve")
                                }
                            }
                        } else {
                            StatusPill(label = "RESOLVED", color = EmeraldPrimary)
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// 3. SETTINGS & ACCOUNT SCREEN
// ============================================================================

@Composable
fun SettingsScreen(
    uiState: CardWiseUiState,
    userDisplayName: String,
    userEmail: String?,
    hasNotificationPermission: Boolean,
    onEnableNotifications: () -> Unit,
    onSendTestNotification: () -> Unit,
    onUpdateProfile: (UserProfile) -> Unit,
    onSwitchMode: (Boolean) -> Unit,
    onExportCsv: () -> String,
    onFeedback: (String) -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccountData: () -> Unit,
    onRefreshFx: () -> Unit = {},
    onSetManualFx: (String, Double) -> Unit = { _, _ -> },
    onClearManualFx: (String) -> Unit = {},
    onExportJson: () -> String = { "{}" }
) {
    val context = LocalContext.current
    val landingListState = rememberLazyListState()
    var activeSection by remember { mutableStateOf(SettingsSection.LANDING) }

    val effectiveBiometricEnabled = remember(uiState.portfolio.profile.biometricLockEnabled) {
        if (com.example.security.CardWiseSecurityManager.hasLocalLockSetting(context)) {
            com.example.security.CardWiseSecurityManager.isLockEnabledLocal(context)
        } else {
            uiState.portfolio.profile.biometricLockEnabled
        }
    }

    BackHandler(enabled = activeSection != SettingsSection.LANDING) {
        activeSection = SettingsSection.LANDING
    }

    AnimatedContent(
        targetState = activeSection,
        transitionSpec = {
            if (targetState == SettingsSection.LANDING) {
                (slideInHorizontally(tween(240)) { -it / 5 } + fadeIn(tween(220))) togetherWith
                    (slideOutHorizontally(tween(220)) { it / 4 } + fadeOut(tween(180)))
            } else {
                (slideInHorizontally(tween(260)) { it / 4 } + fadeIn(tween(220))) togetherWith
                    (slideOutHorizontally(tween(220)) { -it / 5 } + fadeOut(tween(180)))
            }
        },
        label = "settings_section_transition",
        modifier = Modifier.fillMaxSize()
    ) { section ->
        when (section) {
            SettingsSection.LANDING -> SettingsLandingScreen(
                uiState = uiState,
                userDisplayName = userDisplayName,
                userEmail = userEmail,
                biometricEnabled = effectiveBiometricEnabled,
                listState = landingListState,
                onOpenSection = { activeSection = it }
            )

            SettingsSection.ACCOUNT_PROFILE -> AccountProfileSettingsScreen(
                uiState = uiState,
                userDisplayName = userDisplayName,
                userEmail = userEmail,
                onUpdateProfile = onUpdateProfile,
                onSignOut = onSignOut,
                onFeedback = onFeedback,
                onBack = { activeSection = SettingsSection.LANDING }
            )

            SettingsSection.REGIONAL -> RegionalPreferencesScreen(
                uiState = uiState,
                onUpdateProfile = onUpdateProfile,
                onFeedback = onFeedback,
                onBack = { activeSection = SettingsSection.LANDING }
            )

            SettingsSection.APPEARANCE -> AppearanceSettingsScreen(
                uiState = uiState,
                onUpdateProfile = onUpdateProfile,
                onFeedback = onFeedback,
                onBack = { activeSection = SettingsSection.LANDING }
            )

            SettingsSection.HOME_CUSTOMIZATION -> HomeCustomizationSettingsScreen(
                onFeedback = onFeedback,
                onBack = { activeSection = SettingsSection.LANDING }
            )

            SettingsSection.NOTIFICATIONS -> NotificationsSettingsScreen(
                uiState = uiState,
                hasNotificationPermission = hasNotificationPermission,
                onEnableNotifications = onEnableNotifications,
                onSendTestNotification = onSendTestNotification,
                onUpdateProfile = onUpdateProfile,
                onFeedback = onFeedback,
                onBack = { activeSection = SettingsSection.LANDING }
            )

            SettingsSection.SECURITY -> SecurityPrivacySettingsScreen(
                uiState = uiState,
                onUpdateProfile = onUpdateProfile,
                onSignOut = onSignOut,
                onFeedback = onFeedback,
                onBack = { activeSection = SettingsSection.LANDING }
            )

            SettingsSection.BANKING_FX -> BankConnectionsFxSettingsScreen(
                uiState = uiState,
                onUpdateProfile = onUpdateProfile,
                onRefreshFx = onRefreshFx,
                onSetManualFx = onSetManualFx,
                onClearManualFx = onClearManualFx,
                onBack = { activeSection = SettingsSection.LANDING }
            )

            SettingsSection.DATA_BACKUP -> DataBackupSettingsScreen(
                uiState = uiState,
                onExportCsv = onExportCsv,
                onExportJson = onExportJson,
                onFeedback = onFeedback,
                onDeleteAccountData = onDeleteAccountData,
                onBack = { activeSection = SettingsSection.LANDING }
            )

            SettingsSection.ABOUT -> AboutCardWiseScreen(
                onFeedback = onFeedback,
                onBack = { activeSection = SettingsSection.LANDING }
            )
        }
    }
}

