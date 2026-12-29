package com.example.ui.screens

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.CountryCurrencyCatalog
import com.example.model.UserProfile
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberBright
import com.example.ui.theme.AnimatedModalBody
import com.example.ui.theme.CardWiseThemeOption
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.livelyCardSurface
import com.example.ui.theme.pressableGlassScale
import com.example.viewmodel.CardWiseUiState

@Composable
internal fun SettingsLandingScreen(
    uiState: CardWiseUiState,
    userDisplayName: String,
    userEmail: String?,
    biometricEnabled: Boolean,
    listState: LazyListState,
    onOpenSection: (SettingsSection) -> Unit
) {
    val profile = uiState.portfolio.profile
    val activeCountry = remember(profile.homeCountryCode) {
        CountryCurrencyCatalog.findCountry(profile.homeCountryCode)
    }
    val themeLabel = remember(profile.themeMode) {
        if (profile.themeMode.equals("SYSTEM", ignoreCase = true)) {
            "System"
        } else {
            CardWiseThemeOption.resolve(profile.themeMode).label
        }
    }
    val interactionSource = remember { MutableInteractionSource() }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .testTag("settings_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Compact Account Profile Card (tapping opens Account Profile screen)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("settings_category_account_profile")
                    .pressableGlassScale(interactionSource = interactionSource, pressedScale = 0.985f)
                    .livelyCardSurface(shape = RoundedCornerShape(22.dp), borderWidth = 1.dp)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = LocalIndication.current,
                        onClick = { onOpenSection(SettingsSection.ACCOUNT_PROFILE) }
                    )
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = userDisplayName.trim().firstOrNull()?.uppercase() ?: "C",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = userDisplayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = userEmail ?: "Account Profile, Sync & Sign Out",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusPill(
                    label = if (uiState.isDemoMode) "DEMO" else "CLOUD",
                    color = if (uiState.isDemoMode) AmberBright else EmeraldPrimary
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Open Account Profile",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                )
            }
        }

        // General Preferences Group
        item {
            SettingsGroupedSection(header = "Preferences") {
                SettingsNavigationRow(
                    icon = Icons.Default.Public,
                    iconTint = Color(0xFF0284C7),
                    title = "Regional Preferences",
                    subtitle = "Country, currency, language, dates & timezone",
                    valueHint = "${activeCountry.isoCode} • ${profile.effectiveDisplayCurrency}",
                    testTag = "settings_category_regional",
                    onClick = { onOpenSection(SettingsSection.REGIONAL) }
                )
                SettingsRowDivider()
                SettingsNavigationRow(
                    icon = Icons.Default.Palette,
                    iconTint = Color(0xFF7C3AED),
                    title = "Appearance & Themes",
                    subtitle = "Light, Dark, Liquid Glass & system sync",
                    valueHint = themeLabel,
                    testTag = "settings_category_appearance",
                    onClick = { onOpenSection(SettingsSection.APPEARANCE) }
                )
                SettingsRowDivider()
                SettingsNavigationRow(
                    icon = Icons.Default.Tune,
                    iconTint = Color(0xFF0891B2),
                    title = "Home Dashboard",
                    subtitle = "Reorder sections, visibility & card density",
                    testTag = "settings_category_home_customization",
                    onClick = { onOpenSection(SettingsSection.HOME_CUSTOMIZATION) }
                )
                SettingsRowDivider()
                SettingsNavigationRow(
                    icon = Icons.Default.Notifications,
                    iconTint = Color(0xFFE11D48),
                    title = "Notifications & Reminders",
                    subtitle = "Due alerts, spending & rewards notifications",
                    valueHint = if (uiState.scheduledAlarmCount > 0) "${uiState.scheduledAlarmCount} armed" else null,
                    testTag = "settings_category_notifications",
                    onClick = { onOpenSection(SettingsSection.NOTIFICATIONS) }
                )
            }
        }

        // Security & Connectivity Group
        item {
            SettingsGroupedSection(header = "Security & Finance") {
                SettingsNavigationRow(
                    icon = Icons.Default.Security,
                    iconTint = Color(0xFF059669),
                    title = "Security & Privacy",
                    subtitle = "Fingerprint, Face ID, PIN & lock timeout",
                    valueHint = if (biometricEnabled) "On" else "Off",
                    testTag = "settings_category_security",
                    onClick = { onOpenSection(SettingsSection.SECURITY) }
                )
                SettingsRowDivider()
                SettingsNavigationRow(
                    icon = Icons.Default.AccountBalance,
                    iconTint = Color(0xFF2563EB),
                    title = "Bank Connections & FX",
                    subtitle = "Open banking, live rates & currency detection",
                    valueHint = if (uiState.fxSnapshot.isEstimated) "Est." else "Live",
                    testTag = "settings_category_banking_fx",
                    onClick = { onOpenSection(SettingsSection.BANKING_FX) }
                )
            }
        }

        // Data & Support Group
        item {
            SettingsGroupedSection(header = "Data & Support") {
                SettingsNavigationRow(
                    icon = Icons.Default.CloudDone,
                    iconTint = Color(0xFFD97706),
                    title = "Data & Backup",
                    subtitle = "CSV export, JSON backup, storage & danger zone",
                    testTag = "settings_category_data_backup",
                    onClick = { onOpenSection(SettingsSection.DATA_BACKUP) }
                )
                SettingsRowDivider()
                SettingsNavigationRow(
                    icon = Icons.Default.Info,
                    iconTint = Color(0xFF475569),
                    title = "About CardWise",
                    subtitle = "Version, privacy, terms & support",
                    testTag = "settings_category_about",
                    onClick = { onOpenSection(SettingsSection.ABOUT) }
                )
            }
        }
    }
}

@Composable
internal fun AccountProfileSettingsScreen(
    uiState: CardWiseUiState,
    userDisplayName: String,
    userEmail: String?,
    onUpdateProfile: (UserProfile) -> Unit,
    onSignOut: () -> Unit,
    onFeedback: (String) -> Unit,
    onBack: () -> Unit
) {
    val profile = uiState.portfolio.profile
    var displayName by remember(profile.displayName, userDisplayName) {
        mutableStateOf(profile.displayName.ifBlank { userDisplayName })
    }
    var showSignOutConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("settings_screen_account_profile")
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp)) {
            SettingsModuleTopBar(
                title = "Account Profile",
                subtitle = "Identity, sync status & session",
                onBack = onBack
            )
        }
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .livelyCardSurface(shape = RoundedCornerShape(22.dp), borderWidth = 1.dp)
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = displayName.trim().firstOrNull()?.uppercase() ?: "C",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Text(displayName.ifBlank { userDisplayName }, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        text = userEmail ?: "Signed in with Google",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    StatusPill(
                        label = if (uiState.isDemoMode) "DEMO WORKSPACE" else "CLOUD SYNCED",
                        color = if (uiState.isDemoMode) AmberBright else EmeraldPrimary
                    )
                }
            }

            item {
                SettingsGroupedSection(header = "Profile Details") {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { displayName = it },
                            label = { Text("Display Name") },
                            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("profile_display_name_input")
                        )
                        Button(
                            onClick = {
                                val trimmed = displayName.trim()
                                if (trimmed.isNotBlank()) {
                                    onUpdateProfile(profile.copy(displayName = trimmed))
                                    onFeedback("Profile name updated")
                                }
                            },
                            enabled = displayName.trim().isNotBlank() && displayName.trim() != profile.displayName,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("save_profile_name_button")
                        ) {
                            Text("Save Name")
                        }
                    }
                }
            }

            item {
                SettingsGroupedSection(header = "Account Status") {
                    SettingsInfoRow("Email Address", userEmail ?: "Google Sign-In")
                    SettingsRowDivider()
                    SettingsInfoRow(
                        label = "Account Mode",
                        value = if (uiState.isDemoMode) "Demo Mode" else "Live Personal",
                        valueColor = if (uiState.isDemoMode) AmberBright else EmeraldPrimary
                    )
                    SettingsRowDivider()
                    SettingsInfoRow(
                        label = "Cloud Sync",
                        value = if (uiState.isDemoMode) "Local preview only" else "Firebase Firestore active",
                        valueColor = if (uiState.isDemoMode) AmberBright else EmeraldPrimary
                    )
                    SettingsRowDivider()
                    SettingsInfoRow("Authentication", "Google Identity (OAuth)")
                }
            }

            item {
                OutlinedButton(
                    onClick = { showSignOutConfirm = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Sign Out")
                }
            }
        }
    }

    if (showSignOutConfirm) {
        AlertDialog(
            onDismissRequest = { showSignOutConfirm = false },
            title = { Text("Sign Out of CardWise?", fontWeight = FontWeight.Bold) },
            text = {
                AnimatedModalBody {
                    Text("Your cloud-synced data remains safely saved in your account and will reload when you sign back in.")
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSignOutConfirm = false
                        onSignOut()
                    }
                ) { Text("Sign Out") }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutConfirm = false }) { Text("Cancel") }
            }
        )
    }
}
