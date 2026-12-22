package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.domain.CardWiseEngine
import com.example.domain.CountryCurrencyCatalog
import com.example.model.UserProfile
import com.example.ui.components.ThemeOptionCard
import com.example.ui.theme.AnimatedModalBody
import com.example.ui.theme.CardWiseThemeOption
import com.example.ui.theme.livelyCardSurface
import com.example.viewmodel.CardWiseUiState
import java.util.Locale
import java.util.TimeZone

@Composable
internal fun RegionalPreferencesScreen(
    uiState: CardWiseUiState,
    onUpdateProfile: (UserProfile) -> Unit,
    onFeedback: (String) -> Unit,
    onBack: () -> Unit
) {
    val profile = uiState.portfolio.profile
    var homeCountryCode by remember(profile.homeCountryCode) {
        mutableStateOf(CountryCurrencyCatalog.normalizeCountryCode(profile.homeCountryCode))
    }
    var dashboardCurrency by remember(profile.dashboardCurrency, profile.preferredCurrency) {
        mutableStateOf(profile.effectiveDisplayCurrency)
    }
    var preferredLanguage by remember(profile.preferredLanguage) {
        mutableStateOf(profile.preferredLanguage.ifBlank { "en" })
    }
    var dateFormatPreference by remember(profile.dateFormatPreference) {
        mutableStateOf(profile.dateFormatPreference.ifBlank { "AUTO" })
    }
    var numberFormatLocale by remember(profile.numberFormatLocale) {
        mutableStateOf(profile.numberFormatLocale.ifBlank { "AUTO" })
    }
    val deviceTz = remember { CountryCurrencyCatalog.detectDeviceTimeZoneId() }
    var autoTimezone by remember(profile.timeZoneId) {
        mutableStateOf(profile.timeZoneId.isBlank() || profile.timeZoneId == deviceTz)
    }
    var timeZoneId by remember(profile.timeZoneId) {
        mutableStateOf(profile.timeZoneId.ifBlank { deviceTz })
    }
    var autoDetectCurrency by remember(profile.autoDetectCurrency) {
        mutableStateOf(profile.autoDetectCurrency)
    }

    var showCountryPicker by remember { mutableStateOf(false) }
    var showCurrencyPicker by remember { mutableStateOf(false) }
    var showLanguagePicker by remember { mutableStateOf(false) }
    var showDateFormatPicker by remember { mutableStateOf(false) }
    var showNumberFormatPicker by remember { mutableStateOf(false) }
    var showTimezonePicker by remember { mutableStateOf(false) }

    val activeCountry = remember(homeCountryCode) { CountryCurrencyCatalog.findCountry(homeCountryCode) }
    val activeCurrency = remember(dashboardCurrency) { CountryCurrencyCatalog.findCurrency(dashboardCurrency) }
    val languages = remember { CountryCurrencyCatalog.supportedLanguages() }
    val activeLanguageLabel = languages.firstOrNull { it.first.equals(preferredLanguage, ignoreCase = true) }?.second ?: preferredLanguage
    val dateOptions = remember {
        listOf(
            "AUTO" to "Country Default",
            "ISO" to "YYYY-MM-DD",
            "US" to "MM/DD/YYYY",
            "INTL" to "DD/MM/YYYY",
            "DOT" to "DD.MM.YYYY"
        )
    }
    val numberOptions = remember {
        listOf(
            "AUTO" to "Automatic",
            "en-US" to "1,000,000.00",
            "en-IN" to "10,00,000.00 (Lakh)",
            "de-DE" to "1.000.000,00 (EU)"
        )
    }

    fun persistRegional(
        newCountry: String = homeCountryCode,
        newCurrency: String = dashboardCurrency,
        newLang: String = preferredLanguage,
        newDate: String = dateFormatPreference,
        newNum: String = numberFormatLocale,
        newTz: String = timeZoneId,
        newAutoDetect: Boolean = autoDetectCurrency
    ) {
        val normCountry = CountryCurrencyCatalog.normalizeCountryCode(newCountry)
        val normCurrency = CountryCurrencyCatalog.normalizeCurrencyCode(newCurrency)
        val effectiveInr = uiState.effectiveFxRates["INR"] ?: profile.usdToInrRate
        onUpdateProfile(
            profile.copy(
                homeCountryCode = normCountry,
                dashboardCurrency = normCurrency,
                preferredCurrency = normCurrency,
                preferredLanguage = newLang,
                dateFormatPreference = newDate,
                numberFormatLocale = newNum,
                timeZoneId = newTz,
                autoDetectCurrency = newAutoDetect,
                usdToInrRate = effectiveInr,
                exchangeRateDate = CardWiseEngine.todayIso(newTz)
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("settings_screen_regional")
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp)) {
            SettingsModuleTopBar(
                title = "Regional Preferences",
                subtitle = "Country, currency, language & timezone",
                onBack = onBack
            )
        }
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                SettingsGroupedSection(
                    header = "Country & Currency",
                    footer = "Your Home Country guides regional defaults, Display Currency controls dashboard totals, each card keeps its own billing currency, and original transaction currencies are never overwritten."
                ) {
                    SettingsNavigationRow(
                        icon = Icons.Default.Public,
                        iconTint = Color(0xFF0284C7),
                        title = "Home Country",
                        valueHint = "${activeCountry.badgeText} ${activeCountry.isoCode}",
                        testTag = "settings_country_picker_button",
                        onClick = { showCountryPicker = true }
                    )
                    SettingsRowDivider()
                    SettingsNavigationRow(
                        icon = Icons.Default.Public,
                        iconTint = Color(0xFF059669),
                        title = "Display Currency",
                        valueHint = "${activeCurrency.code} (${activeCurrency.symbol.trim()})",
                        testTag = "settings_currency_picker_button",
                        onClick = { showCurrencyPicker = true }
                    )
                    SettingsRowDivider()
                    SettingsToggleRow(
                        title = "Auto-Detect Card Currency",
                        subtitle = "Infer currency from bank country on import",
                        checked = autoDetectCurrency,
                        testTag = "regional_auto_detect_currency_switch",
                        onCheckedChange = {
                            autoDetectCurrency = it
                            persistRegional(newAutoDetect = it)
                        }
                    )
                }
            }

            item {
                SettingsGroupedSection(header = "Language & Formatting") {
                    SettingsNavigationRow(
                        icon = Icons.Default.Language,
                        iconTint = Color(0xFF7C3AED),
                        title = "Language",
                        valueHint = activeLanguageLabel,
                        testTag = "settings_language_picker_button",
                        onClick = { showLanguagePicker = true }
                    )
                    SettingsRowDivider()
                    SettingsNavigationRow(
                        icon = Icons.Default.Schedule,
                        iconTint = Color(0xFF2563EB),
                        title = "Date Format",
                        valueHint = dateOptions.firstOrNull { it.first == dateFormatPreference }?.second ?: dateFormatPreference,
                        testTag = "settings_date_format_picker_button",
                        onClick = { showDateFormatPicker = true }
                    )
                    SettingsRowDivider()
                    SettingsNavigationRow(
                        icon = Icons.Default.Public,
                        iconTint = Color(0xFFD97706),
                        title = "Number Grouping",
                        valueHint = numberOptions.firstOrNull { it.first == numberFormatLocale }?.second ?: numberFormatLocale,
                        testTag = "settings_number_format_picker_button",
                        onClick = { showNumberFormatPicker = true }
                    )
                }
            }

            item {
                SettingsGroupedSection(
                    header = "Timezone",
                    footer = "Used for statement closing windows, due dates, and daily reminder schedules."
                ) {
                    SettingsToggleRow(
                        icon = Icons.Default.Schedule,
                        iconTint = Color(0xFF0284C7),
                        title = "Automatic Timezone",
                        subtitle = "Use device timezone ($deviceTz)",
                        checked = autoTimezone,
                        testTag = "settings_auto_timezone_switch",
                        onCheckedChange = { auto ->
                            autoTimezone = auto
                            if (auto) {
                                timeZoneId = deviceTz
                                persistRegional(newTz = deviceTz)
                                onFeedback("Timezone set to $deviceTz")
                            }
                        }
                    )
                    if (!autoTimezone) {
                        SettingsRowDivider()
                        SettingsNavigationRow(
                            icon = Icons.Default.Search,
                            iconTint = Color(0xFF475569),
                            title = "Select Timezone",
                            valueHint = timeZoneId.substringAfterLast('/'),
                            testTag = "settings_timezone_picker_button",
                            onClick = { showTimezonePicker = true }
                        )
                    }
                }
            }
        }
    }

    if (showCountryPicker) {
        SettingsSearchableCountryDialog(
            selectedCountryCode = homeCountryCode,
            onSelect = { selected, syncCurrency ->
                homeCountryCode = selected.isoCode
                val nextCur = if (syncCurrency) selected.defaultCurrencyCode else dashboardCurrency
                dashboardCurrency = nextCur
                persistRegional(newCountry = selected.isoCode, newCurrency = nextCur)
                showCountryPicker = false
            },
            onDismiss = { showCountryPicker = false }
        )
    }

    if (showCurrencyPicker) {
        SettingsSearchableCurrencyDialog(
            selectedCurrencyCode = dashboardCurrency,
            onSelect = { spec ->
                dashboardCurrency = spec.code
                persistRegional(newCurrency = spec.code)
                showCurrencyPicker = false
            },
            onDismiss = { showCurrencyPicker = false }
        )
    }

    if (showLanguagePicker) {
        SimpleOptionPickerDialog(
            title = "Select Language",
            options = languages,
            selectedKey = preferredLanguage,
            onSelect = { code ->
                preferredLanguage = code
                persistRegional(newLang = code)
                showLanguagePicker = false
            },
            onDismiss = { showLanguagePicker = false }
        )
    }

    if (showDateFormatPicker) {
        SimpleOptionPickerDialog(
            title = "Date Format",
            options = dateOptions,
            selectedKey = dateFormatPreference,
            onSelect = { key ->
                dateFormatPreference = key
                persistRegional(newDate = key)
                showDateFormatPicker = false
            },
            onDismiss = { showDateFormatPicker = false }
        )
    }

    if (showNumberFormatPicker) {
        SimpleOptionPickerDialog(
            title = "Number Grouping",
            options = numberOptions,
            selectedKey = numberFormatLocale,
            onSelect = { key ->
                numberFormatLocale = key
                persistRegional(newNum = key)
                showNumberFormatPicker = false
            },
            onDismiss = { showNumberFormatPicker = false }
        )
    }

    if (showTimezonePicker) {
        SearchableTimezonePickerDialog(
            selectedTimezoneId = timeZoneId,
            onSelect = { tz ->
                timeZoneId = tz
                autoTimezone = tz == deviceTz
                persistRegional(newTz = tz)
                showTimezonePicker = false
            },
            onDismiss = { showTimezonePicker = false }
        )
    }
}

@Composable
internal fun AppearanceSettingsScreen(
    uiState: CardWiseUiState,
    onUpdateProfile: (UserProfile) -> Unit,
    onFeedback: (String) -> Unit,
    onBack: () -> Unit
) {
    val profile = uiState.portfolio.profile
    val systemDark = isSystemInDarkTheme()
    var previewThemeKey by remember(profile.themeMode) {
        mutableStateOf(CardWiseThemeOption.resolve(profile.themeMode, systemDark).key)
    }
    var followSystem by remember(profile.themeMode) {
        mutableStateOf(profile.themeMode.equals("SYSTEM", ignoreCase = true))
    }
    val previewOption = remember(previewThemeKey, followSystem, systemDark) {
        CardWiseThemeOption.resolve(if (followSystem) "SYSTEM" else previewThemeKey, systemDark)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("settings_screen_appearance")
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp)) {
            SettingsModuleTopBar(
                title = "Appearance & Themes",
                subtitle = "Preview & apply CardWise visual styles",
                onBack = onBack
            )
        }
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Live Theme Preview Tile
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .livelyCardSurface(shape = RoundedCornerShape(22.dp), borderWidth = 1.dp)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text("Theme Preview • ${previewOption.label}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(78.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(previewOption.swatchPrimary, previewOption.swatchSecondary, previewOption.swatchTertiary)
                                )
                            )
                            .border(1.dp, Color.White.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
                            .padding(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val isPreviewDark = previewOption == CardWiseThemeOption.PREMIUM_DARK || previewOption == CardWiseThemeOption.MIDNIGHT
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = previewOption.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isPreviewDark) Color.White else Color(0xFF0F172A)
                                )
                                Text(
                                    text = previewOption.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isPreviewDark) Color.White.copy(alpha = 0.8f) else Color(0xFF334155)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = if (isPreviewDark) 0.18f else 0.72f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = if (isPreviewDark) Color.White else MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }

            item {
                SettingsGroupedSection(header = "System Sync") {
                    SettingsToggleRow(
                        title = "Follow Device Appearance",
                        subtitle = "Automatically switch between Premium Light and Dark",
                        checked = followSystem,
                        testTag = "appearance_follow_system_switch",
                        onCheckedChange = { enabled ->
                            followSystem = enabled
                            val next = if (enabled) "SYSTEM" else previewThemeKey
                            onUpdateProfile(profile.copy(themeMode = next))
                        }
                    )
                }
            }

            item {
                SettingsGroupedSection(
                    header = "Themes",
                    footer = "Tap any theme tile to preview and apply it immediately across CardWise."
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CardWiseThemeOption.entries.forEach { option ->
                            ThemeOptionCard(
                                option = option,
                                selected = !followSystem && previewThemeKey == option.key,
                                onClick = {
                                    followSystem = false
                                    previewThemeKey = option.key
                                    onUpdateProfile(profile.copy(themeMode = option.key))
                                    onFeedback("${option.label} applied")
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SimpleOptionPickerDialog(
    title: String,
    options: List<Pair<String, String>>,
    selectedKey: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            AnimatedModalBody {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    options.forEach { (key, label) ->
                        val active = selectedKey.equals(key, ignoreCase = true)
                        Surface(
                            onClick = { onSelect(key) },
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
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
private fun SearchableTimezonePickerDialog(
    selectedTimezoneId: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val allZones = remember {
        TimeZone.getAvailableIDs()
            .filter { it.contains("/") || it == "UTC" }
            .sorted()
    }
    val filtered = remember(query, allZones) {
        val q = query.trim().lowercase(Locale.US)
        if (q.isBlank()) allZones.take(80)
        else allZones.filter { it.lowercase(Locale.US).contains(q) }.take(80)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        title = { Text("Select Timezone", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    label = { Text("Search city or region (e.g. Tokyo)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("timezone_search_input")
                )
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(300.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filtered, key = { it }) { tz ->
                        val active = tz == selectedTimezoneId
                        Surface(
                            onClick = { onSelect(tz) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(tz, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                if (active) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
private fun SettingsSearchableCountryDialog(
    selectedCountryCode: String,
    onSelect: (com.example.domain.CountryProfile, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var syncDisplayCurrency by remember { mutableStateOf(true) }
    val filtered = remember(query) {
        val q = query.trim().lowercase(Locale.US)
        if (q.isBlank()) CountryCurrencyCatalog.allIsoCountries
        else CountryCurrencyCatalog.allIsoCountries.filter {
            it.name.lowercase(Locale.US).contains(q) ||
                it.isoCode.lowercase(Locale.US).contains(q) ||
                it.defaultCurrencyCode.lowercase(Locale.US).contains(q)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        title = { Text("Select Home Country", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    label = { Text("Search country or currency code") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = syncDisplayCurrency, onCheckedChange = { syncDisplayCurrency = it })
                    Text("Also switch dashboard currency to default", style = MaterialTheme.typography.bodySmall)
                }
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(290.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filtered, key = { it.isoCode }) { country ->
                        val active = country.isoCode.equals(selectedCountryCode, ignoreCase = true)
                        Surface(
                            onClick = { onSelect(country, syncDisplayCurrency) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${country.badgeText} • ${country.name}", fontWeight = FontWeight.SemiBold)
                                    Text("${country.defaultCurrencyCode} • ${country.dateFormatPattern}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (active) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
private fun SettingsSearchableCurrencyDialog(
    selectedCurrencyCode: String,
    onSelect: (com.example.domain.CurrencySpec) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(query) {
        val q = query.trim().lowercase(Locale.US)
        if (q.isBlank()) CountryCurrencyCatalog.allIsoCurrencies
        else CountryCurrencyCatalog.allIsoCurrencies.filter {
            it.code.lowercase(Locale.US).contains(q) ||
                it.name.lowercase(Locale.US).contains(q) ||
                it.symbol.lowercase(Locale.US).contains(q)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        title = { Text("Select Display Currency (ISO 4217)", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    label = { Text("Search ISO code, name, or symbol") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(300.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filtered, key = { it.code }) { spec ->
                        val active = spec.code.equals(selectedCurrencyCode, ignoreCase = true)
                        Surface(
                            onClick = { onSelect(spec) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${spec.code} (${spec.symbol.trim()}) — ${spec.name}", fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${spec.minorUnitDigits} decimal places", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (active) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}
