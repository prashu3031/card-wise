package com.example.ui.screens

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.domain.CardWiseEngine
import com.example.domain.CountryCurrencyCatalog
import com.example.domain.GlobalCurrencyFormatter
import com.example.model.CardBenefit
import com.example.model.CardCategories
import com.example.model.CardOffer
import com.example.model.CreditCard
import com.example.ui.components.DemoModeBanner
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberBright
import com.example.ui.theme.CobaltSecondary
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldPrimary
import com.example.viewmodel.CardWiseUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OffersScreen(
    uiState: CardWiseUiState,
    onAddOffer: (CardOffer) -> Unit,
    onUpdateOfferFlags: (CardOffer, Boolean, Boolean, Boolean) -> Unit,
    onSwitchMode: (Boolean) -> Unit
) {
    val portfolio = uiState.portfolio
    val profile = portfolio.profile
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("ALL") }
    var selectedCountry by remember { mutableStateOf("ALL") }
    var onlyFavorites by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }

    val cardCountryMap = remember(portfolio.cards) {
        portfolio.cards.associate { it.id to it.countryCode.ifBlank { profile.countryCode } }
    }
    val offerCountries = remember(portfolio.offers, cardCountryMap) {
        portfolio.offers.map { cardCountryMap[it.cardId] ?: profile.countryCode }.distinct().sorted()
    }

    val filtered = remember(portfolio.offers, query, selectedCategory, selectedCountry, onlyFavorites, cardCountryMap) {
        portfolio.offers.filter { offer ->
            val offerCountry = cardCountryMap[offer.cardId] ?: profile.countryCode
            (query.isBlank() || offer.title.contains(query, true) || offer.merchant.contains(query, true) || offer.cardName.contains(query, true)) &&
                (selectedCategory == "ALL" || offer.category.equals(selectedCategory, true)) &&
                (selectedCountry == "ALL" || offerCountry.equals(selectedCountry, true)) &&
                (!onlyFavorites || offer.favorite)
        }
    }

    Box(modifier = Modifier.fillMaxSize().testTag("offers_screen")) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (uiState.isDemoMode) {
                item { DemoModeBanner(isDemoMode = true, onSwitchMode = { onSwitchMode(false) }) }
            }

            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    label = { Text("Search merchant, offer, or card") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("offers_search_input")
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = onlyFavorites,
                            onClick = { onlyFavorites = !onlyFavorites },
                            label = { Text("Favorites") }
                        )
                    }
                    if (offerCountries.size > 1) {
                        item {
                            FilterChip(
                                selected = selectedCountry == "ALL",
                                onClick = { selectedCountry = "ALL" },
                                label = { Text("All Regions") }
                            )
                        }
                        items(offerCountries) { cc ->
                            FilterChip(
                                selected = selectedCountry == cc,
                                onClick = { selectedCountry = cc },
                                label = { Text("${CountryCurrencyCatalog.findCountry(cc).badgeText} $cc") }
                            )
                        }
                    }
                    items(listOf("ALL", "GROCERIES", "DINING", "TRAVEL", "SHOPPING", "GAS", "ENTERTAINMENT")) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(if (cat == "ALL") "All" else CardCategories.displayLabel(cat)) }
                        )
                    }
                }
            }

            items(filtered, key = { it.id }) { offer ->
                val daysLeft = CardWiseEngine.daysUntil(offer.expirationDate)
                val expired = daysLeft != null && daysLeft < 0
                Card(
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
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FlowRow(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                StatusPill(
                                    label = offer.sourceLabel,
                                    color = when (offer.sourceLabel) {
                                        "VERIFIED" -> EmeraldPrimary
                                        "MANUAL" -> CobaltSecondary
                                        else -> AmberBright
                                    }
                                )
                                if (expired) {
                                    StatusPill(label = "EXPIRED", color = CrimsonError)
                                } else if (daysLeft != null && daysLeft <= 10) {
                                    StatusPill(label = "EXPIRES IN ${daysLeft}d", color = AmberBright)
                                }
                            }
                            IconButton(
                                onClick = {
                                    onUpdateOfferFlags(offer, offer.activated, !offer.favorite, offer.used)
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = if (offer.favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                    contentDescription = "Favorite offer",
                                    tint = if (offer.favorite) CrimsonError else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Text(offer.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            "${offer.bankName} ${offer.cardName} • ${offer.merchant} • ${CardCategories.displayLabel(offer.category)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (offer.terms.isNotBlank()) {
                            Text(offer.terms, style = MaterialTheme.typography.bodySmall)
                        }
                        val formattedEnd = CountryCurrencyCatalog.formatDateForUser(offer.expirationDate, profile.dateFormatPreference, profile.countryCode)
                        Text(
                            "Min Spend: ${GlobalCurrencyFormatter.format(offer.minSpend, offer.currency, profile.numberLocaleTag, profile.countryCode)} • Max Reward: ${GlobalCurrencyFormatter.format(offer.maxReward, offer.currency, profile.numberLocaleTag, profile.countryCode)} • Ends $formattedEnd",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = offer.activated,
                                onClick = { onUpdateOfferFlags(offer, !offer.activated, offer.favorite, offer.used) },
                                label = { Text(if (offer.activated) "Activated" else "Activate") }
                            )
                            FilterChip(
                                selected = offer.used,
                                onClick = { onUpdateOfferFlags(offer, offer.activated, offer.favorite, !offer.used) },
                                label = { Text(if (offer.used) "Used" else "Mark Used") }
                            )
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(76.dp)) }
        }

        FloatingActionButton(
            onClick = { showAddDialog = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(18.dp).testTag("add_offer_fab"),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ) {
            Icon(Icons.Default.Add, contentDescription = "Add Manual Offer")
        }
    }

    if (showAddDialog) {
        AddOfferDialog(
            cards = portfolio.cards,
            defaultCurrency = portfolio.profile.preferredCurrency,
            onDismiss = { showAddDialog = false },
            onSave = {
                onAddOffer(it)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun AddOfferDialog(
    cards: List<CreditCard>,
    defaultCurrency: String,
    onDismiss: () -> Unit,
    onSave: (CardOffer) -> Unit
) {
    var selectedCard by remember { mutableStateOf(cards.firstOrNull()) }
    var title by remember { mutableStateOf("") }
    var merchant by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("SHOPPING") }
    var discountPct by remember { mutableStateOf("10") }
    var minSpend by remember { mutableStateOf("50") }
    var maxReward by remember { mutableStateOf("20") }
    var expiration by remember { mutableStateOf("2027-01-31") }
    var terms by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        title = { Text("Add Card Offer") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (cards.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(cards) { c ->
                            FilterChip(selected = selectedCard?.id == c.id, onClick = { selectedCard = c }, label = { Text(c.cardName) })
                        }
                    }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Offer Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = merchant, onValueChange = { merchant = it }, label = { Text("Merchant") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = discountPct,
                        onValueChange = { discountPct = it },
                        label = { Text("Discount %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minSpend,
                        onValueChange = { minSpend = it },
                        label = { Text("Min Spend") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = maxReward,
                        onValueChange = { maxReward = it },
                        label = { Text("Max Reward") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = expiration,
                        onValueChange = { expiration = it },
                        label = { Text("Expires") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(value = terms, onValueChange = { terms = it }, label = { Text("Terms (optional)") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val c = selectedCard
                    onSave(
                        CardOffer(
                            cardId = c?.id.orEmpty(),
                            cardName = c?.cardName ?: "Card",
                            bankName = c?.bankName ?: "Bank",
                            title = title.trim().ifBlank { "$discountPct% Back at $merchant" },
                            merchant = merchant.trim().ifBlank { "Merchant" },
                            category = category,
                            discountPercent = discountPct.toDoubleOrNull()?.coerceIn(0.0, 100.0) ?: 0.0,
                            minSpend = minSpend.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                            maxReward = maxReward.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                            currency = c?.currency ?: defaultCurrency,
                            startDate = CardWiseEngine.todayIso(),
                            expirationDate = expiration.trim().ifBlank { "2027-01-31" },
                            terms = terms.trim(),
                            activated = true,
                            sourceLabel = "MANUAL",
                            lastVerifiedDate = CardWiseEngine.todayIso()
                        )
                    )
                },
                enabled = merchant.isNotBlank() || title.isNotBlank()
            ) { Text("Save Offer") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun BenefitsScreen(
    uiState: CardWiseUiState,
    onAddBenefit: (CardBenefit) -> Unit,
    onUpdateBenefitUsage: (String, Double) -> Unit,
    onSwitchMode: (Boolean) -> Unit
) {
    val portfolio = uiState.portfolio
    var showAddDialog by remember { mutableStateOf(false) }
    var editingBenefit by remember { mutableStateOf<CardBenefit?>(null) }

    val groupedByCard = remember(portfolio.benefits) {
        portfolio.benefits.groupBy { "${it.bankName} ${it.cardName}" }
    }

    Box(modifier = Modifier.fillMaxSize().testTag("benefits_screen")) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (uiState.isDemoMode) {
                item { DemoModeBanner(isDemoMode = true, onSwitchMode = { onSwitchMode(false) }) }
            }

            groupedByCard.forEach { (cardTitle, list) ->
                val totalVal = list.sumOf { it.totalValue }.coerceAtLeast(1.0)
                val usedVal = list.sumOf { it.usedValue }
                val pct = (usedVal / totalVal) * 100.0
                val curr = list.firstOrNull()?.currency ?: portfolio.profile.preferredCurrency

                item(key = "header_$cardTitle") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            cardTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        StatusPill(
                            label = "${"%.0f".format(pct)}% USED (${CardWiseEngine.formatMoney(usedVal, curr)})",
                            color = if (pct >= 75.0) EmeraldPrimary else AmberBright
                        )
                    }
                }

                items(list, key = { it.id }) { ben ->
                    Card(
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
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    ben.benefitName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                StatusPill(
                                    label = if (ben.cashEquivalent) "CASH CREDIT" else "PERK",
                                    color = if (ben.cashEquivalent) EmeraldPrimary else CobaltSecondary
                                )
                            }
                            LinearProgressIndicator(
                                progress = { (ben.utilizationPercent / 100.0).toFloat() },
                                modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                                color = EmeraldPrimary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val expLabel = if (ben.expirationDate.isBlank()) "Annual" else CountryCurrencyCatalog.formatDateForUser(ben.expirationDate, portfolio.profile.dateFormatPreference, portfolio.profile.countryCode)
                                Text(
                                    "Used ${GlobalCurrencyFormatter.format(ben.usedValue, ben.currency, portfolio.profile.numberLocaleTag, portfolio.profile.countryCode)} of ${GlobalCurrencyFormatter.format(ben.totalValue, ben.currency, portfolio.profile.numberLocaleTag, portfolio.profile.countryCode)} • Exp $expLabel",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = { editingBenefit = ben }) { Text("Log Usage") }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(76.dp)) }
        }

        FloatingActionButton(
            onClick = { showAddDialog = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(18.dp).testTag("add_benefit_fab"),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ) {
            Icon(Icons.Default.Add, contentDescription = "Add Card Benefit")
        }
    }

    editingBenefit?.let { ben ->
        var usedStr by remember { mutableStateOf(ben.usedValue.toString()) }
        AlertDialog(
            onDismissRequest = { editingBenefit = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            title = { Text("Log Benefit Usage") },
            text = {
                OutlinedTextField(
                    value = usedStr,
                    onValueChange = { usedStr = it },
                    label = { Text("Amount Used (Max ${ben.totalValue} ${ben.currency})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateBenefitUsage(ben.id, (usedStr.toDoubleOrNull() ?: ben.usedValue).coerceIn(0.0, ben.totalValue))
                    editingBenefit = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingBenefit = null }) { Text("Cancel") } }
        )
    }

    if (showAddDialog) {
        var selectedCard by remember { mutableStateOf(portfolio.cards.firstOrNull()) }
        var name by remember { mutableStateOf("") }
        var totalVal by remember { mutableStateOf("100") }
        var expDate by remember { mutableStateOf("2027-12-31") }
        var isCash by remember { mutableStateOf(true) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            title = { Text("Add Card Benefit / Perk") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(portfolio.cards) { c ->
                            FilterChip(selected = selectedCard?.id == c.id, onClick = { selectedCard = c }, label = { Text(c.cardName) })
                        }
                    }
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Benefit Name (e.g. Dining Credit)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = totalVal,
                        onValueChange = { totalVal = it },
                        label = { Text("Annual Value") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(value = expDate, onValueChange = { expDate = it }, label = { Text("Expiration Date") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Cash-Equivalent Credit?")
                        Switch(checked = isCash, onCheckedChange = { isCash = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val c = selectedCard
                        onAddBenefit(
                            CardBenefit(
                                cardId = c?.id.orEmpty(),
                                cardName = c?.cardName ?: "Card",
                                bankName = c?.bankName ?: "Issuer",
                                benefitName = name.trim(),
                                category = "TRAVEL",
                                totalValue = totalVal.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 100.0,
                                usedValue = 0.0,
                                currency = c?.currency ?: portfolio.profile.preferredCurrency,
                                expirationDate = expDate.trim(),
                                cashEquivalent = isCash
                            )
                        )
                        showAddDialog = false
                    },
                    enabled = name.isNotBlank()
                ) { Text("Save") }
            },
            dismissButton = { OutlinedButton(onClick = { showAddDialog = false }) { Text("Cancel") } }
        )
    }
}
