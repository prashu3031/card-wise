package com.example.ui.screens

import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.data.SettingsPreferencesStore
import com.example.domain.CardWiseEngine
import com.example.domain.CountryCurrencyCatalog
import com.example.domain.OpenBankingConnectivityCatalog
import com.example.model.UserProfile
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberBright
import com.example.ui.theme.AnimatedModalBody
import com.example.ui.theme.CobaltSecondary
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.livelyCardSurface
import com.example.viewmodel.CardWiseUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BankConnectionsFxSettingsScreen(
    uiState: CardWiseUiState,
    onUpdateProfile: (UserProfile) -> Unit,
    onRefreshFx: () -> Unit,
    onSetManualFx: (String, Double) -> Unit,
    onClearManualFx: (String) -> Unit,
    onBack: () -> Unit
) {
    val profile = uiState.portfolio.profile
    val homeCountryCode = CountryCurrencyCatalog.normalizeCountryCode(profile.homeCountryCode)
    val dashboardCurrency = profile.effectiveDisplayCurrency
    var preferredFxMode by remember(profile.preferredFxMode) {
        mutableStateOf(profile.preferredFxMode.ifBlank { "LIVE" })
    }
    var autoDetectCurrency by remember(profile.autoDetectCurrency) {
        mutableStateOf(profile.autoDetectCurrency)
    }
    var showOpenBankingDialog by remember { mutableStateOf(false) }
    var showManualFxDialog by remember { mutableStateOf(false) }

    val openBankingSpec = remember(homeCountryCode) {
        OpenBankingConnectivityCatalog.forCountry(homeCountryCode)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("settings_screen_banking_fx")
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp)) {
            SettingsModuleTopBar(
                title = "Bank Connections & FX",
                subtitle = "Open banking readiness & currency rates",
                onBack = onBack
            )
        }
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Open Banking Regional Readiness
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
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.AccountBalance, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Regional Connectivity", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        StatusPill(label = openBankingSpec.regionCode, color = CobaltSecondary)
                    }
                    Text(
                        text = "${openBankingSpec.regionName} • ${openBankingSpec.standardName}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${openBankingSpec.statusLabel}. ${openBankingSpec.capabilitiesNote}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusPill(label = "CSV/PDF READY", color = EmeraldPrimary)
                        StatusPill(label = "OPEN BANKING PLANNED", color = AmberBright)
                    }
                    OutlinedButton(
                        onClick = { showOpenBankingDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("settings_open_banking_button")
                    ) {
                        Text("View Global Open Banking Matrix")
                    }
                }
            }

            // Foreign Exchange Controls
            item {
                SettingsGroupedSection(
                    header = "Foreign Exchange (FX)",
                    footer = "Original transaction currencies are always preserved; FX rates convert display totals only."
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.CurrencyExchange, contentDescription = null, tint = Color(0xFF0284C7), modifier = Modifier.size(19.dp))
                                Text("FX Mode", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            }
                            StatusPill(
                                label = if (uiState.fxSnapshot.isEstimated) "ESTIMATED" else "LIVE ECB",
                                color = if (uiState.fxSnapshot.isEstimated) AmberBright else EmeraldPrimary
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                "LIVE" to "Live Reference",
                                "HISTORICAL_TX_DATE" to "Historical Tx Date",
                                "MANUAL" to "Manual Override"
                            ).forEach { (mode, label) ->
                                FilterChip(
                                    selected = preferredFxMode.equals(mode, ignoreCase = true),
                                    onClick = {
                                        preferredFxMode = mode
                                        onUpdateProfile(profile.copy(preferredFxMode = mode))
                                    },
                                    label = { Text(label) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                        }
                        val fxInfo = buildString {
                            append("Source: ${uiState.fxSnapshot.source}")
                            if (uiState.fxSnapshot.dateIso.isNotBlank()) append(" • ${uiState.fxSnapshot.dateIso}")
                            if (uiState.fxSnapshot.manualOverrides.isNotEmpty()) {
                                append(" • ${uiState.fxSnapshot.manualOverrides.size} override(s)")
                            }
                        }
                        Text(fxInfo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onRefreshFx,
                                enabled = !uiState.isRefreshingFx,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("settings_refresh_fx_button")
                            ) {
                                if (uiState.isRefreshingFx) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Spacer(Modifier.width(6.dp))
                                } else {
                                    Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                }
                                Text("Refresh FX", maxLines = 1, softWrap = false)
                            }
                            OutlinedButton(
                                onClick = { showManualFxDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("settings_manual_fx_button")
                            ) {
                                Text("FX Overrides", maxLines = 1, softWrap = false)
                            }
                        }
                    }
                    SettingsRowDivider()
                    SettingsToggleRow(
                        title = "Auto-Detect Statement Currency",
                        subtitle = "Infer ISO currency from bank country during import",
                        checked = autoDetectCurrency,
                        testTag = "banking_auto_detect_currency_switch",
                        onCheckedChange = {
                            autoDetectCurrency = it
                            onUpdateProfile(profile.copy(autoDetectCurrency = it))
                        }
                    )
                }
            }
        }
    }

    if (showManualFxDialog) {
        SettingsManualFxOverrideDialog(
            currentCurrency = dashboardCurrency,
            snapshotRates = uiState.effectiveFxRates,
            manualOverrides = uiState.fxSnapshot.manualOverrides,
            onSave = { code, rate ->
                onSetManualFx(code, rate)
                showManualFxDialog = false
            },
            onClear = onClearManualFx,
            onDismiss = { showManualFxDialog = false }
        )
    }

    if (showOpenBankingDialog) {
        SettingsOpenBankingMatrixDialog(onDismiss = { showOpenBankingDialog = false })
    }
}

@Composable
internal fun DataBackupSettingsScreen(
    uiState: CardWiseUiState,
    onExportCsv: () -> String,
    onExportJson: () -> String,
    onFeedback: (String) -> Unit,
    onDeleteAccountData: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val timeZoneId = uiState.portfolio.profile.timeZoneId.ifBlank { CountryCurrencyCatalog.detectDeviceTimeZoneId() }
    var localPrefs by remember { mutableStateOf(SettingsPreferencesStore.load(context)) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    fun markExported() {
        val stamp = SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.US).format(Date())
        localPrefs = SettingsPreferencesStore.update(context) { it.copy(lastBackupTimestamp = stamp) }
    }

    val csvExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val csv = onExportCsv()
                context.contentResolver.openOutputStream(uri)?.use { it.write(csv.toByteArray(Charsets.UTF_8)) }
                markExported()
                onFeedback("All portfolio data exported to CSV")
            } catch (e: Exception) {
                onFeedback("Export failed: ${e.localizedMessage ?: "Unable to write file"}")
            }
        }
    }

    val jsonExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val json = onExportJson()
                context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                markExported()
                onFeedback("Portfolio snapshot exported to JSON")
            } catch (e: Exception) {
                onFeedback("JSON export failed: ${e.localizedMessage ?: "Unable to write file"}")
            }
        }
    }

    val data = uiState.portfolio

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("settings_screen_data_backup")
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp)) {
            SettingsModuleTopBar(
                title = "Data & Backup",
                subtitle = "Exports, stored records & cloud reset",
                onBack = onBack
            )
        }
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SettingsGroupedSection(header = "Export Portfolio") {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                csvExportLauncher.launch("cardwise_full_export_${CardWiseEngine.todayIso(timeZoneId)}.csv")
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("export_all_csv_button")
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Export Financial Data (CSV)")
                        }
                        OutlinedButton(
                            onClick = {
                                jsonExportLauncher.launch("cardwise_portfolio_${CardWiseEngine.todayIso(timeZoneId)}.json")
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("export_all_json_button")
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Export Structured Backup (JSON)")
                        }
                    }
                }
            }

            item {
                SettingsGroupedSection(header = "Backup & Sync Summary") {
                    SettingsInfoRow(
                        label = "Sync Status",
                        value = if (uiState.isDemoMode) "Demo (local only)" else "Cloud Sync Active",
                        valueColor = if (uiState.isDemoMode) AmberBright else EmeraldPrimary
                    )
                    SettingsRowDivider()
                    SettingsInfoRow(
                        label = "Last Local Export",
                        value = localPrefs.lastBackupTimestamp.ifBlank { "Never exported" }
                    )
                    SettingsRowDivider()
                    SettingsInfoRow("Credit Cards", "${data.cards.size}")
                    SettingsRowDivider()
                    SettingsInfoRow("Transactions", "${data.transactions.size}")
                    SettingsRowDivider()
                    SettingsInfoRow("Statements", "${data.statementUploads.size}")
                    SettingsRowDivider()
                    SettingsInfoRow("Benefits & Credits", "${data.benefits.size}")
                    SettingsRowDivider()
                    SettingsInfoRow("Reminders", "${data.reminders.size}")
                }
            }

            // Distinct Danger Zone
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(CrimsonError.copy(alpha = 0.08f))
                        .border(1.dp, CrimsonError.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "DANGER ZONE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = CrimsonError
                    )
                    Text(
                        text = "Deleting your cloud data permanently removes all cards, transactions, statements, offers, bonuses, benefits, subscriptions, trips, and reminders stored in Firebase. This cannot be undone.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = { showDeleteConfirm = true },
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonError),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("delete_account_data_button")
                    ) {
                        Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Delete All Cloud Data")
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            title = { Text("Delete All Cloud Account Data?", fontWeight = FontWeight.Bold) },
            text = {
                AnimatedModalBody {
                    Text("This permanently deletes all cards, transactions, payments, offers, bonuses, benefits, subscriptions, trips, family invites, and reminders stored in your Firebase cloud account. Demo data is unaffected. This action is irreversible.")
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAccountData()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonError)
                ) { Text("Delete Permanently") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
internal fun AboutCardWiseScreen(
    onFeedback: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val versionInfo = remember(context) {
        runCatching {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.longVersionCode else @Suppress("DEPRECATION") info.versionCode.toLong()
            (info.versionName ?: "1.0") to code.toString()
        }.getOrDefault("1.0" to "1")
    }
    var activeInfoDialog by remember { mutableStateOf<Pair<String, String>?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("settings_screen_about")
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp)) {
            SettingsModuleTopBar(
                title = "About CardWise",
                subtitle = "Version, policies & support",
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
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CreditCard,
                            contentDescription = "CardWise logo",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    Text("CardWise", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        "Global Credit Card & Rewards Intelligence",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    StatusPill(label = "v${versionInfo.first} (${versionInfo.second})", color = CobaltSecondary)
                }
            }

            item {
                SettingsGroupedSection(header = "Legal & Support") {
                    SettingsNavigationRow(
                        icon = Icons.Default.Policy,
                        iconTint = Color(0xFF059669),
                        title = "Privacy Policy",
                        testTag = "about_privacy_policy_row",
                        onClick = {
                            activeInfoDialog = "Privacy Policy" to "CardWise only stores your credit card labels, last 4 digits, budgets, rewards, and parsed statement summaries. Full card numbers, CVVs, PINs, and banking passwords are never requested or stored."
                        }
                    )
                    SettingsRowDivider()
                    SettingsNavigationRow(
                        icon = Icons.Default.Description,
                        iconTint = Color(0xFF2563EB),
                        title = "Terms of Service",
                        testTag = "about_terms_row",
                        onClick = {
                            activeInfoDialog = "Terms of Service" to "CardWise provides personal financial analytics, reward tracking, and payment reminder scheduling for informational purposes. Always verify official statement balances, APRs, and due dates directly with your card issuer."
                        }
                    )
                    SettingsRowDivider()
                    SettingsNavigationRow(
                        icon = Icons.AutoMirrored.Filled.HelpOutline,
                        iconTint = Color(0xFFD97706),
                        title = "Help & Support",
                        testTag = "about_help_row",
                        onClick = {
                            activeInfoDialog = "Help & Support" to "Import PDF or CSV statements from My Credit Cards to sync balances automatically. Use Travel Wallet and Regional Preferences to manage international currencies and FX rates."
                        }
                    )
                    SettingsRowDivider()
                    SettingsNavigationRow(
                        icon = Icons.Default.Info,
                        iconTint = Color(0xFF475569),
                        title = "Open-Source Licenses",
                        testTag = "about_licenses_row",
                        onClick = {
                            activeInfoDialog = "Open-Source Licenses" to "CardWise is built with Jetpack Compose, Material 3, AndroidX Biometric, Kotlin Coroutines, Kotlinx Serialization, and Firebase Android SDKs under the Apache 2.0 License."
                        }
                    )
                    SettingsRowDivider()
                    SettingsNavigationRow(
                        icon = Icons.Default.Feedback,
                        iconTint = Color(0xFF7C3AED),
                        title = "Send Feedback",
                        testTag = "about_feedback_row",
                        onClick = { onFeedback("Thanks for using CardWise! Share ideas anytime.") }
                    )
                }
            }

            item {
                SettingsGroupedSection(header = "Build Details") {
                    SettingsInfoRow("App Version", versionInfo.first)
                    SettingsRowDivider()
                    SettingsInfoRow("Build Number", versionInfo.second)
                    SettingsRowDivider()
                    SettingsInfoRow("Android SDK", "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
                }
            }
        }
    }

    activeInfoDialog?.let { (title, body) ->
        AlertDialog(
            onDismissRequest = { activeInfoDialog = null },
            title = { Text(title, fontWeight = FontWeight.Bold) },
            text = { AnimatedModalBody { Text(body, style = MaterialTheme.typography.bodyMedium) } },
            confirmButton = { TextButton(onClick = { activeInfoDialog = null }) { Text("Close") } }
        )
    }
}

@Composable
internal fun SettingsOpenBankingMatrixDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        title = { Text("Global Open Banking Readiness", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "CardWise prepares clean regional integration boundaries without requesting banking passwords. Today, all regions support CSV/PDF statement import and manual tracking.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OpenBankingConnectivityCatalog.REGIONS.forEach { region ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("${region.regionName} (${region.standardName})", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                            Text(region.statusLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Text("Providers: ${region.representativeProviders.joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
                            Text(region.securityModel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SettingsManualFxOverrideDialog(
    currentCurrency: String,
    snapshotRates: Map<String, Double>,
    manualOverrides: Map<String, Double>,
    onSave: (String, Double) -> Unit,
    onClear: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var targetCode by remember { mutableStateOf(if (currentCurrency == "USD") "INR" else currentCurrency) }
    var rateText by remember(targetCode, snapshotRates) {
        mutableStateOf((snapshotRates[targetCode] ?: 1.0).toString())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        title = { Text("Manual FX Rate Overrides", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Set an exact USD-anchored reference rate when you want custom conversions for planning or local settlement checks.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("INR", "EUR", "GBP", "CAD", "AUD", "JPY", "SGD", "AED", "CHF").forEach { code ->
                        FilterChip(
                            selected = targetCode == code,
                            onClick = { targetCode = code },
                            label = { Text(code) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }
                OutlinedTextField(
                    value = rateText,
                    onValueChange = { rateText = it },
                    label = { Text("Units of $targetCode per 1 USD") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (manualOverrides.isNotEmpty()) {
                    Text("Active Overrides", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    manualOverrides.forEach { (code, value) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("1 USD = $value $code", style = MaterialTheme.typography.bodySmall, fontFamily = MonoFontFamily)
                            TextButton(onClick = { onClear(code) }) { Text("Clear") }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val parsed = rateText.toDoubleOrNull()
                if (parsed != null && parsed > 0.0) {
                    onSave(targetCode, parsed)
                }
            }) { Text("Save Rate") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
