package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.ai.CardWebMetadata
import com.example.domain.CardProductCatalog
import com.example.domain.CardWiseEngine
import com.example.domain.CountryCurrencyCatalog
import com.example.domain.GlobalBankCatalog
import com.example.domain.RewardCalculationEngine
import com.example.model.CardCategories
import com.example.model.CreditCard
import com.example.model.ExtractedStatementDraft
import com.example.model.StatementSummaryEdits
import com.example.ui.theme.AnimatedModalBody
import com.example.ui.theme.asFinancialAmount
import java.util.Locale

@Composable
internal fun AddEditCardDialog(
    initial: CreditCard?,
    defaultHolder: String,
    defaultCountryCode: String = "US",
    defaultCurrency: String = "USD",
    onLookupMetadata: (String, String, (CardWebMetadata) -> Unit) -> Unit,
    onDismiss: () -> Unit,
    onSave: (CreditCard, Boolean) -> Unit
) {
    val isEdit = initial != null
    val initialCountry = remember(initial, defaultCountryCode) {
        CountryCurrencyCatalog.normalizeCountryCode(initial?.countryCode?.takeIf { it.isNotBlank() } ?: defaultCountryCode)
    }
    val initialCurr = remember(initial, initialCountry, defaultCurrency) {
        CountryCurrencyCatalog.normalizeCurrencyCode(
            initial?.currency?.takeIf { it.isNotBlank() }
                ?: CountryCurrencyCatalog.findCountry(initialCountry).defaultCurrencyCode.ifBlank { defaultCurrency }
        )
    }
    val initialBanksForCountry = remember(initialCountry) {
        GlobalBankCatalog.banksForCountry(initialCountry)
    }

    var countryCode by remember { mutableStateOf(initialCountry) }
    var currency by remember { mutableStateOf(initialCurr) }
    var currencyQuery by remember { mutableStateOf("") }
    var showAllIsoCurrencies by remember { mutableStateOf(false) }

    var bankName by remember {
        mutableStateOf(
            initial?.bankName?.takeIf { it.isNotBlank() }
                ?: initialBanksForCountry.firstOrNull()?.displayName
                ?: "Chase"
        )
    }
    var issuerId by remember { mutableStateOf(initial?.issuerId ?: "") }
    var cardName by remember { mutableStateOf(initial?.cardName ?: "") }
    var network by remember {
        mutableStateOf(
            initial?.network?.takeIf { it.isNotBlank() }
                ?: CountryCurrencyCatalog.findCountry(initialCountry).primaryNetworks.firstOrNull()
                ?: "VISA"
        )
    }
    var lastFour by remember { mutableStateOf(initial?.lastFourDigits ?: "") }
    var holder by remember { mutableStateOf(initial?.cardholderName ?: defaultHolder) }
    var creditLimit by remember { mutableStateOf(initial?.creditLimit?.toString() ?: "10000") }
    var currentBalance by remember { mutableStateOf(initial?.currentBalance?.toString() ?: "0") }
    var statementBalance by remember { mutableStateOf(initial?.statementBalance?.toString() ?: "0") }
    var minDue by remember { mutableStateOf(initial?.minimumPaymentDue?.toString() ?: "35") }
    var dueDate by remember { mutableStateOf(initial?.paymentDueDate?.ifBlank { "2027-01-15" } ?: "2027-01-15") }
    var annualFee by remember { mutableStateOf(initial?.annualFee?.toString() ?: "0") }
    var billingCycleDay by remember { mutableStateOf((initial?.billingCycleDay ?: 1).toString()) }
    var foreignTxFeePercent by remember { mutableStateOf(formatEditableNumber(initial?.foreignTransactionFeePercent ?: 0.0)) }
    var noForeignTxFee by remember { mutableStateOf(initial?.noForeignTransactionFee ?: false) }
    var openingDate by remember { mutableStateOf(initial?.openingDate ?: "") }
    var renewalDate by remember { mutableStateOf(initial?.renewalDate?.ifBlank { "2027-12-01" } ?: "2027-12-01") }
    var rewardProgram by remember { mutableStateOf(initial?.rewardProgram ?: "Rewards") }
    var pointsBalance by remember { mutableStateOf(initial?.pointsBalance?.toString() ?: "0") }
    var pointCents by remember { mutableStateOf(initial?.pointValueCents?.toString() ?: "1.0") }
    var diningRate by remember { mutableStateOf(initial?.diningRate?.toString() ?: "1.0") }
    var groceryRate by remember { mutableStateOf(initial?.groceryRate?.toString() ?: "1.0") }
    var travelRate by remember { mutableStateOf(initial?.travelRate?.toString() ?: "1.0") }
    var gasRate by remember { mutableStateOf(initial?.gasRate?.toString() ?: "1.0") }
    var shoppingRate by remember { mutableStateOf(initial?.shoppingRate?.toString() ?: "1.0") }
    var baseRate by remember { mutableStateOf(initial?.baseRewardRate?.toString() ?: "1.0") }
    var activeTracking by remember { mutableStateOf(initial?.activeTracking ?: true) }
    var colorHex by remember { mutableStateOf(initial?.cardColorHex ?: CardCategories.CARD_COLORS.first()) }
    var cardImageUrl by remember { mutableStateOf(RewardCalculationEngine.sanitizeCardImageUrl(initial?.cardImageUrl.orEmpty())) }
    var isLookingUpWeb by remember { mutableStateOf(false) }
    var webLookupNote by remember { mutableStateOf<String?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val countryOptions = remember { CountryCurrencyCatalog.curatedCountries.take(18) }
    val bankSuggestions = remember(countryCode) { GlobalBankCatalog.banksForCountry(countryCode) }
    val productSuggestions = remember(countryCode, bankName) {
        CardProductCatalog.productsForCountry(countryCode, bankName).take(8)
    }
    val currencyOptions = remember(showAllIsoCurrencies, currencyQuery) {
        val base = if (showAllIsoCurrencies || currencyQuery.isNotBlank()) {
            CountryCurrencyCatalog.allIsoCurrencies
        } else {
            CountryCurrencyCatalog.curatedCurrencies.take(16)
        }
        val q = currencyQuery.trim().lowercase()
        if (q.isBlank()) base else base.filter {
            it.code.lowercase().contains(q) || it.name.lowercase().contains(q) || it.symbol.lowercase().contains(q)
        }.take(24)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        title = { Text(if (isEdit) "Edit Credit Card" else "Add Global Credit Card") },
        text = {
            AnimatedModalBody {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Only last 4 digits are stored — never enter full card numbers or CVV.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )

                    // Step 1: Issuing Country
                    Text("1. Issuing Country / Region", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(countryOptions, key = { it.isoCode }) { cp ->
                            FilterChip(
                                selected = countryCode.equals(cp.isoCode, ignoreCase = true),
                                onClick = {
                                    countryCode = cp.isoCode
                                    currency = cp.defaultCurrencyCode
                                    val firstBank = GlobalBankCatalog.banksForCountry(cp.isoCode).firstOrNull()
                                    if (!isEdit && firstBank != null) {
                                        bankName = firstBank.displayName
                                        issuerId = firstBank.issuerId
                                        network = firstBank.supportedNetworks.firstOrNull() ?: network
                                    }
                                },
                                label = { Text("${cp.badgeText} • ${cp.name}") },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }

                    // Step 2: Bank / Issuer
                    Text("2. Bank / Financial Institution", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(bankSuggestions, key = { it.issuerId }) { b ->
                            FilterChip(
                                selected = bankName.equals(b.displayName, ignoreCase = true) || issuerId == b.issuerId,
                                onClick = {
                                    bankName = b.displayName
                                    issuerId = b.issuerId
                                    if (!isEdit && b.defaultCurrencyCode.isNotBlank() && b.countryCode != "GLOBAL") {
                                        currency = b.defaultCurrencyCode
                                    }
                                    if (b.supportedNetworks.isNotEmpty() && network !in b.supportedNetworks) {
                                        network = b.supportedNetworks.first()
                                    }
                                },
                                label = { Text(b.displayName) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }

                    OutlinedTextField(
                        value = bankName,
                        onValueChange = {
                            bankName = it
                            issuerId = GlobalBankCatalog.resolveByName(it, countryCode)?.issuerId.orEmpty()
                        },
                        label = { Text("Bank / Issuer") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("input_bank_name")
                    )

                    // Quick product suggestions for selected country & bank
                    if (productSuggestions.isNotEmpty()) {
                        Text("3. Verified Cards (${CountryCurrencyCatalog.findCountry(countryCode).name})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(productSuggestions, key = { it.productId }) { spec ->
                                FilterChip(
                                    selected = cardName.equals(spec.productName, ignoreCase = true),
                                    onClick = {
                                        bankName = spec.issuer
                                        issuerId = spec.issuerId
                                        cardName = spec.productName
                                        network = spec.network
                                        currency = spec.billingCurrency
                                        countryCode = if (spec.countryCode == "GLOBAL") countryCode else spec.countryCode
                                        annualFee = formatEditableNumber(spec.annualFee)
                                        foreignTxFeePercent = formatEditableNumber(spec.foreignTransactionFeePercent)
                                        noForeignTxFee = spec.foreignTransactionFeePercent == 0.0
                                        rewardProgram = spec.rewardProgram
                                        baseRate = formatEditableNumber(spec.baseRate)
                                        diningRate = formatEditableNumber(spec.diningRate)
                                        groceryRate = formatEditableNumber(spec.groceryRate)
                                        travelRate = formatEditableNumber(spec.travelDirectRate)
                                        gasRate = formatEditableNumber(spec.gasRate)
                                        shoppingRate = formatEditableNumber(spec.shoppingRate)
                                        pointCents = formatEditableNumber(spec.defaultValuationCents)
                                        colorHex = spec.artwork.primaryHex
                                        webLookupNote = "Verified ${spec.countryCode} terms (${spec.billingCurrency}) • Fee ${CardWiseEngine.formatMoney(spec.annualFee, spec.billingCurrency)}"
                                    },
                                    label = { Text("${spec.productName} (${spec.billingCurrency})") },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = cardName,
                        onValueChange = { cardName = it },
                        label = { Text("Card Name (e.g. Infinia, Avios Plus, Sapphire)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("input_card_name")
                    )

                    OutlinedButton(
                        onClick = {
                            isLookingUpWeb = true
                            webLookupNote = null
                            val matchedLocal = CardProductCatalog.findMatch(bankName, cardName, rewardProgram, countryCode)
                            if (matchedLocal != null) {
                                isLookingUpWeb = false
                                network = matchedLocal.network
                                annualFee = formatEditableNumber(matchedLocal.annualFee)
                                currency = matchedLocal.billingCurrency
                                foreignTxFeePercent = formatEditableNumber(matchedLocal.foreignTransactionFeePercent)
                                noForeignTxFee = matchedLocal.foreignTransactionFeePercent == 0.0
                                colorHex = matchedLocal.artwork.primaryHex
                                rewardProgram = matchedLocal.rewardProgram
                                baseRate = formatEditableNumber(matchedLocal.baseRate)
                                diningRate = formatEditableNumber(matchedLocal.diningRate)
                                groceryRate = formatEditableNumber(matchedLocal.groceryRate)
                                travelRate = formatEditableNumber(matchedLocal.travelDirectRate)
                                gasRate = formatEditableNumber(matchedLocal.gasRate)
                                shoppingRate = formatEditableNumber(matchedLocal.shoppingRate)
                                pointCents = formatEditableNumber(matchedLocal.defaultValuationCents)
                                webLookupNote = "Verified ${matchedLocal.countryCode} terms (${matchedLocal.billingCurrency}) • Fee ${CardWiseEngine.formatMoney(matchedLocal.annualFee, matchedLocal.billingCurrency)}"
                            } else {
                                onLookupMetadata(bankName, cardName) { meta ->
                                    isLookingUpWeb = false
                                    meta.network?.takeIf { it.isNotBlank() }?.let { network = it }
                                    meta.annualFee?.let { annualFee = formatEditableNumber(it) }
                                    colorHex = meta.cardColorHex
                                    meta.rewardProgram?.takeIf { it.isNotBlank() }?.let { rewardProgram = it }
                                    meta.baseRate?.let { baseRate = formatEditableNumber(it) }
                                    meta.diningRate?.let { diningRate = formatEditableNumber(it) }
                                    meta.groceryRate?.let { groceryRate = formatEditableNumber(it) }
                                    meta.travelRate?.let { travelRate = formatEditableNumber(it) }
                                    meta.gasRate?.let { gasRate = formatEditableNumber(it) }
                                    meta.shoppingRate?.let { shoppingRate = formatEditableNumber(it) }
                                    meta.defaultValuationCents?.let { pointCents = formatEditableNumber(it) }
                                    cardImageUrl = RewardCalculationEngine.sanitizeCardImageUrl(cardImageUrl)
                                    webLookupNote = buildString {
                                        append(if (meta.verified) "Verified terms loaded" else "Not in catalog — review rates & currency manually")
                                        meta.annualFee?.let { append(" • Fee ${CardWiseEngine.formatMoney(it, currency)}") }
                                        meta.sourceNote?.takeIf { it.isNotBlank() }?.let { append(" • $it") }
                                    }
                                }
                            }
                        },
                        enabled = !isLookingUpWeb && cardName.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("fetch_card_web_metadata_button")
                    ) {
                        if (isLookingUpWeb) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("Loading verified card terms...")
                        } else {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Auto-Fill Verified Card Terms")
                        }
                    }
                    if (webLookupNote != null) {
                        Text(
                            text = webLookupNote!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    // Step 4: Card Billing Currency
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("4. Billing Currency ($currency)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        TextButton(onClick = { showAllIsoCurrencies = !showAllIsoCurrencies }) {
                            Text(if (showAllIsoCurrencies) "Popular" else "All ISO")
                        }
                    }
                    if (showAllIsoCurrencies) {
                        OutlinedTextField(
                            value = currencyQuery,
                            onValueChange = { currencyQuery = it },
                            label = { Text("Search ISO currency (e.g. INR, EUR, JPY)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(currencyOptions, key = { it.code }) { cur ->
                            FilterChip(
                                selected = currency.equals(cur.code, ignoreCase = true),
                                onClick = { currency = cur.code },
                                label = { Text("${cur.code} (${cur.symbol.trim()})") },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = lastFour,
                            onValueChange = { lastFour = it.filter { ch -> ch.isDigit() }.take(4) },
                            label = { Text("Last 4 Digits") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("input_last_four")
                        )
                        OutlinedTextField(
                            value = holder,
                            onValueChange = { holder = it },
                            label = { Text("Cardholder") },
                            singleLine = true,
                            modifier = Modifier.weight(1.4f)
                        )
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(CardCategories.NETWORKS) { net ->
                            FilterChip(
                                selected = network == net,
                                onClick = { network = net },
                                label = { Text(net) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = creditLimit,
                            onValueChange = { creditLimit = it },
                            label = { Text("Limit ($currency)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("input_credit_limit")
                        )
                        OutlinedTextField(
                            value = currentBalance,
                            onValueChange = { currentBalance = it },
                            label = { Text("Balance ($currency)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("input_current_balance")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = statementBalance,
                            onValueChange = { statementBalance = it },
                            label = { Text("Statement ($currency)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = minDue,
                            onValueChange = { minDue = it },
                            label = { Text("Min Due ($currency)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = dueDate,
                            onValueChange = { dueDate = it },
                            label = { Text("Due Date (YYYY-MM-DD)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = annualFee,
                            onValueChange = { annualFee = it },
                            label = { Text("Annual Fee ($currency)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Foreign Transaction Fee & Billing Cycle Day
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("No Foreign Transaction Fee (0% FX)", style = MaterialTheme.typography.bodyMedium)
                            Text("Great for travel & international spend", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = noForeignTxFee,
                            onCheckedChange = { checked ->
                                noForeignTxFee = checked
                                if (checked) foreignTxFeePercent = "0"
                            }
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = foreignTxFeePercent,
                            onValueChange = {
                                foreignTxFeePercent = it
                                val num = it.toDoubleOrNull()
                                if (num != null && num > 0.0) noForeignTxFee = false
                            },
                            label = { Text("FX Fee (%)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = billingCycleDay,
                            onValueChange = { billingCycleDay = it.filter { ch -> ch.isDigit() }.take(2) },
                            label = { Text("Cycle Day (1-31)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = openingDate,
                            onValueChange = { openingDate = it },
                            label = { Text("Opening Date") },
                            placeholder = { Text("YYYY-MM-DD") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = renewalDate,
                            onValueChange = { renewalDate = it },
                            label = { Text("Renewal Date") },
                            placeholder = { Text("YYYY-MM-DD") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = rewardProgram,
                        onValueChange = { rewardProgram = it },
                        label = { Text("Reward Program Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = pointsBalance,
                            onValueChange = { pointsBalance = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Points Balance") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = pointCents,
                            onValueChange = { pointCents = it },
                            label = { Text("Minor Unit / Pt ($currency)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = diningRate,
                            onValueChange = { diningRate = it },
                            label = { Text("Dining x") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = groceryRate,
                            onValueChange = { groceryRate = it },
                            label = { Text("Grocery x") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = travelRate,
                            onValueChange = { travelRate = it },
                            label = { Text("Travel x") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = baseRate,
                        onValueChange = { baseRate = it },
                        label = { Text("Base Reward Rate (x or %)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Active Card Tracking", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = activeTracking, onCheckedChange = { activeTracking = it })
                    }

                    if (validationError != null) {
                        Text(validationError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (cardName.isBlank()) {
                        validationError = "Please enter a card name."
                        return@Button
                    }
                    if (lastFour.length != 4) {
                        validationError = "Enter exactly the last 4 digits."
                        return@Button
                    }
                    val cleanCountry = CountryCurrencyCatalog.normalizeCountryCode(countryCode)
                    val cleanCurrency = CountryCurrencyCatalog.normalizeCurrencyCode(currency)
                    val parsedFxFee = if (noForeignTxFee) 0.0 else (foreignTxFeePercent.toDoubleOrNull()?.coerceIn(0.0, 10.0) ?: 0.0)
                    val resolvedIssuerId = issuerId.ifBlank {
                        GlobalBankCatalog.resolveByName(bankName, cleanCountry)?.issuerId.orEmpty()
                    }
                    val parsedCycleDay = billingCycleDay.toIntOrNull()?.coerceIn(1, 31) ?: 1
                    val card = (initial ?: CreditCard()).copy(
                        bankName = bankName.trim().ifBlank { "Other" },
                        cardName = cardName.trim(),
                        network = network,
                        lastFourDigits = lastFour,
                        cardholderName = holder.trim().ifBlank { defaultHolder },
                        currency = cleanCurrency,
                        countryCode = cleanCountry,
                        issuerId = resolvedIssuerId,
                        foreignTransactionFeePercent = parsedFxFee,
                        noForeignTransactionFee = noForeignTxFee || parsedFxFee == 0.0,
                        billingCycleDay = parsedCycleDay,
                        creditLimit = creditLimit.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                        currentBalance = currentBalance.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                        statementBalance = statementBalance.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                        minimumPaymentDue = minDue.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                        paymentDueDate = dueDate.trim(),
                        annualFee = annualFee.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                        openingDate = openingDate.trim(),
                        renewalDate = renewalDate.trim(),
                        activeTracking = activeTracking,
                        rewardProgram = rewardProgram.trim(),
                        pointsBalance = pointsBalance.toLongOrNull()?.coerceAtLeast(0L) ?: 0L,
                        pointValueCents = pointCents.toDoubleOrNull()?.coerceIn(0.0, 25.0) ?: 1.0,
                        diningRate = diningRate.toDoubleOrNull()?.coerceIn(0.0, 25.0) ?: 1.0,
                        groceryRate = groceryRate.toDoubleOrNull()?.coerceIn(0.0, 25.0) ?: 1.0,
                        travelRate = travelRate.toDoubleOrNull()?.coerceIn(0.0, 25.0) ?: 1.0,
                        gasRate = gasRate.toDoubleOrNull()?.coerceIn(0.0, 25.0) ?: 1.0,
                        shoppingRate = shoppingRate.toDoubleOrNull()?.coerceIn(0.0, 25.0) ?: 1.0,
                        baseRewardRate = baseRate.toDoubleOrNull()?.coerceIn(0.0, 25.0) ?: 1.0,
                        cardColorHex = colorHex,
                        cardImageUrl = RewardCalculationEngine.sanitizeCardImageUrl(cardImageUrl)
                    )
                    onSave(card, isEdit)
                },
                modifier = Modifier.testTag("save_card_button")
            ) {
                Text(if (isEdit) "Update" else "Save Card")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

private fun formatEditableNumber(value: Double?): String {
    if (value == null) return ""
    return if (value % 1.0 == 0.0) value.toLong().toString() else "%.2f".format(Locale.US, value)
}

@Composable
internal fun StatementReviewDialog(
    draft: ExtractedStatementDraft,
    cards: List<CreditCard>,
    initialCard: CreditCard?,
    defaultHolder: String,
    defaultCurrency: String,
    defaultCountryCode: String = "US",
    onToggleItem: (Int) -> Unit,
    onUpdateItemCategory: ((Int, String) -> Unit)? = null,
    onConfirmExisting: (CreditCard, Boolean, StatementSummaryEdits) -> Unit,
    onConfirmNewCard: (CreditCard) -> Unit,
    onDismiss: () -> Unit
) {
    val matchedCard = remember(draft, cards, initialCard) {
        initialCard
            ?: cards.firstOrNull { !draft.lastFourDigits.isNullOrBlank() && it.lastFourDigits == draft.lastFourDigits }
            ?: cards.firstOrNull {
                !draft.cardName.isNullOrBlank() &&
                    (it.cardName.contains(draft.cardName, ignoreCase = true) ||
                        draft.cardName.contains(it.cardName, ignoreCase = true))
            }
    }

    val defaultNewMode = remember(draft, cards, initialCard, matchedCard) {
        cards.isEmpty() ||
            (initialCard == null && matchedCard == null && (!draft.lastFourDigits.isNullOrBlank() || !draft.cardName.isNullOrBlank()))
    }

    var createNewCardMode by remember(draft, defaultNewMode) { mutableStateOf(defaultNewMode) }
    var selectedCard by remember(draft, matchedCard, cards) { mutableStateOf(matchedCard ?: cards.firstOrNull()) }
    var applyBalanceUpdate by remember(draft) { mutableStateOf(true) }

    val extractedLimit = remember(draft) {
        draft.creditLimit
            ?: if (draft.availableCredit != null && draft.statementBalance != null) {
                draft.availableCredit + draft.statementBalance
            } else null
    }

    var editLimit by remember(draft) { mutableStateOf(formatEditableNumber(extractedLimit)) }
    var editStatementBal by remember(draft) { mutableStateOf(formatEditableNumber(draft.statementBalance)) }
    var editMinDue by remember(draft) { mutableStateOf(formatEditableNumber(draft.minimumPaymentDue)) }
    var editDueDate by remember(draft) { mutableStateOf(draft.paymentDueDate ?: "") }
    var editPoints by remember(draft) { mutableStateOf(draft.pointsBalance?.toString() ?: "") }

    var newBankName by remember(draft) { mutableStateOf(draft.bankName ?: "Chase") }
    var newCardName by remember(draft) { mutableStateOf(draft.cardName ?: draft.fileName.substringBeforeLast(".").take(40)) }
    var newLastFour by remember(draft) { mutableStateOf(draft.lastFourDigits ?: "0000") }
    var newNetwork by remember(draft) { mutableStateOf(draft.network ?: "VISA") }
    var newCountryCode by remember(draft, defaultCountryCode) {
        mutableStateOf(
            CountryCurrencyCatalog.normalizeCountryCode(
                draft.countryCode?.takeIf { it.isNotBlank() } ?: defaultCountryCode
            )
        )
    }
    var newCurrency by remember(draft, defaultCurrency) {
        mutableStateOf(
            CountryCurrencyCatalog.normalizeCurrencyCode(
                draft.currency?.takeIf { it.isNotBlank() } ?: defaultCurrency
            )
        )
    }
    var newRewardProgram by remember(draft) { mutableStateOf(draft.rewardProgram ?: "") }
    var validationError by remember(draft) { mutableStateOf<String?>(null) }

    val effectiveCurrency = remember(draft, createNewCardMode, selectedCard, newCurrency, defaultCurrency) {
        CountryCurrencyCatalog.normalizeCurrencyCode(
            draft.currency?.takeIf { it.isNotBlank() }
                ?: if (createNewCardMode) newCurrency else selectedCard?.currency?.takeIf { it.isNotBlank() }
                ?: defaultCurrency
        )
    }
    val previewLimit = editLimit.toDoubleOrNull() ?: if (!createNewCardMode) selectedCard?.creditLimit ?: 0.0 else 0.0
    val previewBal = editStatementBal.toDoubleOrNull() ?: if (!createNewCardMode) selectedCard?.statementBalance ?: 0.0 else 0.0
    val previewAvail = if (previewLimit > 0.0) (previewLimit - previewBal).coerceAtLeast(0.0) else (draft.availableCredit ?: 0.0)

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        title = { Text("Review Extracted Statement (${draft.fileFormat})") },
        text = {
            AnimatedModalBody {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "File: ${draft.fileName} • Currency: $effectiveCurrency",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (!draft.statementPeriod.isNullOrBlank() || draft.openingBalance != null || draft.closingBalance != null) {
                        Text(
                            text = buildString {
                                if (!draft.statementPeriod.isNullOrBlank()) append("Period: ${draft.statementPeriod}  ")
                                if (draft.openingBalance != null) append("Open: ${CardWiseEngine.formatMoney(draft.openingBalance, effectiveCurrency)}  ")
                                if (draft.closingBalance != null) append("Close: ${CardWiseEngine.formatMoney(draft.closingBalance, effectiveCurrency)}")
                            }.trim(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = draft.extractionNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (!draft.duplicateUploadWarning.isNullOrBlank()) {
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                            Text(
                                text = draft.duplicateUploadWarning,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    if (!draft.cardMatchedConfidently && cards.isNotEmpty() && !createNewCardMode) {
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
                            Text(
                                text = "Card auto-match is uncertain — please verify the target card below or switch to New Card.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (cards.isNotEmpty()) {
                            FilterChip(
                                selected = !createNewCardMode,
                                onClick = { createNewCardMode = false },
                                label = { Text("Existing Card") }
                            )
                        }
                        FilterChip(
                            selected = createNewCardMode,
                            onClick = { createNewCardMode = true },
                            label = { Text("New Card") }
                        )
                    }

                    if (!createNewCardMode && cards.isNotEmpty()) {
                        Text("Assign to Card:", style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(cards) { c ->
                                FilterChip(
                                    selected = selectedCard?.id == c.id,
                                    onClick = { selectedCard = c },
                                    label = { Text("${c.cardName} (${c.lastFourDigits} • ${c.currency})") }
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = applyBalanceUpdate, onCheckedChange = { applyBalanceUpdate = it })
                            Text(
                                text = "Update card limit, balance, due date & rewards",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    } else {
                        Text("New Card Details (from statement):", style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(CountryCurrencyCatalog.curatedCountries.take(12), key = { it.isoCode }) { cp ->
                                FilterChip(
                                    selected = newCountryCode == cp.isoCode,
                                    onClick = {
                                        newCountryCode = cp.isoCode
                                        if (draft.currency.isNullOrBlank()) {
                                            newCurrency = cp.defaultCurrencyCode
                                        }
                                    },
                                    label = { Text("${cp.badgeText} (${cp.defaultCurrencyCode})") },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(CountryCurrencyCatalog.curatedCurrencies.take(12), key = { it.code }) { cur ->
                                FilterChip(
                                    selected = newCurrency == cur.code,
                                    onClick = { newCurrency = cur.code },
                                    label = { Text(cur.code) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                        }
                        OutlinedTextField(
                            value = newBankName,
                            onValueChange = { newBankName = it },
                            label = { Text("Bank / Issuer") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = newCardName,
                            onValueChange = { newCardName = it },
                            label = { Text("Card Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = newLastFour,
                                onValueChange = { newLastFour = it.filter { ch -> ch.isDigit() }.take(4) },
                                label = { Text("Last 4 Digits") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = newRewardProgram,
                                onValueChange = { newRewardProgram = it },
                                label = { Text("Reward Program") },
                                singleLine = true,
                                modifier = Modifier.weight(1.4f)
                            )
                        }
                    }

                    if (createNewCardMode || applyBalanceUpdate) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = editLimit,
                                onValueChange = { editLimit = it },
                                label = { Text("Credit Limit ($effectiveCurrency)") },
                                placeholder = { Text(selectedCard?.creditLimit?.let { formatEditableNumber(it) } ?: "e.g. 7200") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("review_credit_limit_input")
                            )
                            OutlinedTextField(
                                value = editStatementBal,
                                onValueChange = { editStatementBal = it },
                                label = { Text("Statement Bal ($effectiveCurrency)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("review_statement_balance_input")
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = editPoints,
                                onValueChange = { editPoints = it.filter { ch -> ch.isDigit() } },
                                label = { Text("Rewards Points") },
                                placeholder = { Text(selectedCard?.pointsBalance?.toString() ?: "0") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("review_points_balance_input")
                            )
                            OutlinedTextField(
                                value = editMinDue,
                                onValueChange = { editMinDue = it },
                                label = { Text("Min Due ($effectiveCurrency)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            value = editDueDate,
                            onValueChange = { editDueDate = it },
                            label = { Text("Payment Due Date (YYYY-MM-DD)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "Avail Credit: ${CardWiseEngine.formatMoney(previewAvail, effectiveCurrency)}" +
                                if (draft.pointsEarnedThisPeriod != null || draft.pointsRedeemedThisPeriod != null) {
                                    " • Cycle pts: +${draft.pointsEarnedThisPeriod ?: 0} / -${draft.pointsRedeemedThisPeriod ?: 0}"
                                } else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    if (validationError != null) {
                        Text(
                            text = validationError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    val dupCount = draft.transactions.count { it.potentialDuplicate }
                    val reviewCount = draft.transactions.count { it.needsReview }
                    Text(
                        text = "Import Summary: ${draft.transactions.count { it.selected }} selected • $dupCount dup • $reviewCount review",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    draft.transactions.forEachIndexed { idx, item ->
                        val displayCurrency = item.currency.ifBlank { effectiveCurrency }
                        val hasOriginalCurrency = item.originalCurrency.isNotBlank() &&
                            item.originalAmount > 0.0 &&
                            !item.originalCurrency.equals(displayCurrency, ignoreCase = true)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
                                .clickable { onToggleItem(idx) }
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = item.selected, onCheckedChange = { onToggleItem(idx) })
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.merchant, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                    if (item.originalDescription.isNotBlank() && !item.originalDescription.equals(item.merchant, ignoreCase = true)) {
                                        Text(
                                            item.originalDescription,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        "${item.date} • ${CardCategories.displayLabel(item.category)} • ${com.example.model.CardTransactionTypes.displayLabel(item.type)}" +
                                            if (item.potentialDuplicate) " • ${item.potentialDuplicateReason.ifBlank { "Possible duplicate" }}" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (item.potentialDuplicate) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (hasOriginalCurrency) {
                                        Text(
                                            text = "Orig: ${CardWiseEngine.formatMoney(item.originalAmount, item.originalCurrency)}" +
                                                if (item.foreignTransactionFee > 0.0) " • FX fee ${CardWiseEngine.formatMoney(item.foreignTransactionFee, displayCurrency)}" else "",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                Text(
                                    CardWiseEngine.formatMoney(item.amount, displayCurrency),
                                    style = MaterialTheme.typography.bodySmall.asFinancialAmount()
                                )
                            }
                            if (onUpdateItemCategory != null && item.needsReview) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    items(listOf("GROCERIES", "RESTAURANTS_DINING", "SHOPPING", "FUEL_GAS", "SUBSCRIPTIONS", "HEALTHCARE_MEDICAL", "TRAVEL", "OTHER")) { quickCat ->
                                        FilterChip(
                                            selected = CardCategories.normalize(item.category) == quickCat,
                                            onClick = { onUpdateItemCategory(idx, quickCat) },
                                            label = { Text(CardCategories.displayLabel(quickCat), style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsedLimit = editLimit.toDoubleOrNull()?.coerceAtLeast(0.0)
                    val parsedBal = editStatementBal.toDoubleOrNull()?.coerceAtLeast(0.0)
                    val parsedMinDue = editMinDue.toDoubleOrNull()?.coerceAtLeast(0.0)
                    val parsedDueDate = editDueDate.trim().takeIf { it.isNotBlank() }
                    val parsedPoints = editPoints.toLongOrNull()?.coerceAtLeast(0L)

                    if (!createNewCardMode) {
                        selectedCard?.let { card ->
                            onConfirmExisting(
                                card,
                                applyBalanceUpdate,
                                StatementSummaryEdits(
                                    creditLimit = parsedLimit,
                                    statementBalance = parsedBal,
                                    minimumPaymentDue = parsedMinDue,
                                    paymentDueDate = parsedDueDate,
                                    pointsBalance = parsedPoints,
                                    rewardProgram = draft.rewardProgram
                                )
                            )
                        }
                    } else {
                        if (newCardName.isBlank()) {
                            validationError = "Enter a card name."
                            return@Button
                        }
                        val safeLast4 = newLastFour.filter { it.isDigit() }.takeLast(4).padStart(4, '0')
                        val stmtBal = parsedBal ?: draft.statementBalance?.coerceAtLeast(0.0) ?: 0.0
                        val resolvedCountry = CountryCurrencyCatalog.normalizeCountryCode(newCountryCode)
                        val resolvedCurrency = CountryCurrencyCatalog.normalizeCurrencyCode(newCurrency)
                        val resolvedIssuerId = GlobalBankCatalog.resolveByName(newBankName, resolvedCountry)?.issuerId.orEmpty()
                        val card = CreditCard(
                            bankName = newBankName.trim().ifBlank { "Other" },
                            cardName = newCardName.trim(),
                            network = newNetwork,
                            lastFourDigits = safeLast4,
                            cardholderName = draft.cardholderName?.takeIf { it.isNotBlank() } ?: defaultHolder.ifBlank { "Cardholder" },
                            currency = resolvedCurrency,
                            countryCode = resolvedCountry,
                            issuerId = resolvedIssuerId,
                            creditLimit = parsedLimit ?: 0.0,
                            currentBalance = stmtBal,
                            statementBalance = stmtBal,
                            minimumPaymentDue = parsedMinDue ?: draft.minimumPaymentDue?.coerceAtLeast(0.0) ?: 0.0,
                            paymentDueDate = parsedDueDate ?: draft.paymentDueDate ?: "",
                            paymentStatus = if (stmtBal > 0.0) "PENDING" else "PAID",
                            rewardProgram = newRewardProgram.trim().ifBlank {
                                when {
                                    newBankName.contains("Capital One", ignoreCase = true) -> "Capital One Miles"
                                    newBankName.contains("Chase", ignoreCase = true) -> "Ultimate Rewards"
                                    newBankName.contains("Citi", ignoreCase = true) -> "ThankYou Points"
                                    newBankName.contains("HDFC", ignoreCase = true) -> "HDFC Reward Points"
                                    newBankName.contains("Barclay", ignoreCase = true) -> "Avios"
                                    else -> "Rewards"
                                }
                            },
                            pointsBalance = parsedPoints ?: 0L,
                            pointsEarnedMonth = draft.pointsEarnedThisPeriod?.coerceAtLeast(0L) ?: 0L,
                            pointsRedeemed = draft.pointsRedeemedThisPeriod?.coerceAtLeast(0L) ?: 0L,
                            dataSource = "IMPORTED"
                        )
                        onConfirmNewCard(card)
                    }
                },
                enabled = createNewCardMode || selectedCard != null,
                modifier = Modifier.testTag("confirm_statement_import_button")
            ) {
                Text(if (createNewCardMode) "Create Card & Import" else "Confirm Import")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
