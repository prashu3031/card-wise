package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.PriceCheck
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.unit.sp
import com.example.domain.BookingChannel
import com.example.domain.CardWiseEngine
import com.example.domain.CountryCurrencyCatalog
import com.example.domain.GlobalCurrencyFormatter
import com.example.model.CardCategories
import com.example.model.CardWiseDestination
import com.example.model.SmartWalletRecommendation
import com.example.ui.components.DemoModeBanner
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberBright
import com.example.ui.theme.CobaltSecondary
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.LocalCardWiseVisualStyle
import com.example.ui.theme.asFinancialAmount
import com.example.ui.theme.livelyCardSurface
import com.example.ui.theme.livelyTintedGlassSurface
import com.example.viewmodel.CardWiseUiState

@Composable
fun SmartWalletScreen(
    uiState: CardWiseUiState,
    onNavigate: (CardWiseDestination) -> Unit,
    onSwitchMode: (Boolean) -> Unit
) {
    val portfolio = uiState.portfolio
    val profile = portfolio.profile
    val fxRates = uiState.fxSnapshot.ratesFromUsd
    var merchant by remember { mutableStateOf("Costco") }
    var amountStr by remember { mutableStateOf("150") }
    var category by remember { mutableStateOf("GROCERIES") }
    var location by remember { mutableStateOf("") }
    var merchantCountryCode by remember(profile.countryCode) { mutableStateOf(profile.countryCode.ifBlank { "US" }) }
    var currency by remember(profile.effectiveDisplayCurrency) { mutableStateOf(profile.effectiveDisplayCurrency) }
    var channel by remember { mutableStateOf(BookingChannel.DIRECT) }
    val savedFavorites = remember { mutableStateListOf<String>() }

    val amount = amountStr.toDoubleOrNull() ?: 0.0
    val recommendations = remember(merchant, amount, category, currency, merchantCountryCode, channel, portfolio.cards, portfolio.offers, portfolio.welcomeBonuses, fxRates, profile.usdToInrRate) {
        CardWiseEngine.recommendBestCards(
            merchant = merchant,
            amount = amount,
            category = category,
            currency = currency,
            cards = portfolio.cards,
            offers = portfolio.offers,
            welcomeBonuses = portfolio.welcomeBonuses,
            usdToInrRate = profile.usdToInrRate,
            fxRatesFromUsd = fxRates,
            merchantCountryCode = merchantCountryCode,
            channel = channel
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("smart_wallet_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (uiState.isDemoMode) {
            item { DemoModeBanner(isDemoMode = true, onSwitchMode = { onSwitchMode(false) }) }
        }

        // Quick Module Strip for Smart Wallet Suite
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    QuickToolChip("Offers", Icons.Default.LocalOffer) { onNavigate(CardWiseDestination.OFFERS) }
                }
                item {
                    QuickToolChip("Expiration Radar", Icons.Default.Schedule) { onNavigate(CardWiseDestination.EXPIRATION_RADAR) }
                }
                item {
                    QuickToolChip("Fee Optimizer", Icons.Default.PriceCheck) { onNavigate(CardWiseDestination.FEE_OPTIMIZER) }
                }
                item {
                    QuickToolChip("Welcome Bonus", Icons.Default.CardGiftcard) { onNavigate(CardWiseDestination.WELCOME_BONUSES) }
                }
            }
        }

        // Purchase Input Card
        item {
            val aiPalette = LocalCardWiseVisualStyle.current.aiInsightsWidget
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .livelyTintedGlassSurface(palette = aiPalette, shape = RoundedCornerShape(24.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = aiPalette.accent)
                    Column {
                        Text("Best Card to Use Engine", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = aiPalette.ink)
                        Text("Enter a planned purchase to compare rewards, offers & bonus progress.", style = MaterialTheme.typography.bodySmall, color = aiPalette.subtleInk)
                    }
                }

                    // 1-Tap Realistic Scenarios
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val presets = listOf(
                            Triple("Costco", "150", "GROCERIES"),
                            Triple("Whole Foods Market", "120", "GROCERIES"),
                            Triple("Starbucks", "25", "DINING"),
                            Triple("Delta Air Lines", "450", "TRAVEL"),
                            Triple("Shell Gas", "60", "GAS")
                        )
                        items(presets) { (m, a, c) ->
                            FilterChip(
                                selected = merchant == m && category == c,
                                onClick = {
                                    merchant = m
                                    amountStr = a
                                    category = c
                                },
                                label = { Text("$m ($$a)") }
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = merchant,
                            onValueChange = { merchant = it },
                            label = { Text("Merchant Name") },
                            singleLine = true,
                            modifier = Modifier.weight(1.4f).testTag("smart_wallet_merchant_input")
                        )
                        OutlinedTextField(
                            value = amountStr,
                            onValueChange = { amountStr = it },
                            label = { Text("Amount") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("smart_wallet_amount_input")
                        )
                    }

                    OutlinedTextField(
                        value = location,
                        onValueChange = { location = it },
                        label = { Text("Merchant city / note (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Merchant Country", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = aiPalette.subtleInk)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(CountryCurrencyCatalog.curatedCountries) { country ->
                            FilterChip(
                                selected = merchantCountryCode == country.isoCode,
                                onClick = {
                                    merchantCountryCode = country.isoCode
                                    currency = country.defaultCurrencyCode
                                },
                                label = { Text("${country.badgeText} ${country.isoCode}") }
                            )
                        }
                    }

                    Text("Purchase Currency", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = aiPalette.subtleInk)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("USD", "INR", "GBP", "EUR", "CAD", "AUD", "JPY", "SGD", "AED", "CHF")) { code ->
                            FilterChip(
                                selected = currency == code,
                                onClick = { currency = code },
                                label = { Text(code) }
                            )
                        }
                    }

                    Text("Booking Channel", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = aiPalette.subtleInk)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf(BookingChannel.DIRECT, BookingChannel.ISSUER_PORTAL)) { ch ->
                            FilterChip(
                                selected = channel == ch,
                                onClick = { channel = ch },
                                label = { Text(ch.label) }
                            )
                        }
                    }

                    Text("Category", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = aiPalette.subtleInk)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(CardCategories.ALL) { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(CardCategories.displayLabel(cat)) }
                            )
                        }
                    }
            }
        }

        // Top 3 Ranked Recommendations
        if (recommendations.isEmpty()) {
            item {
                Text(
                    "Enter a positive purchase amount and ensure at least one active card is in your portfolio.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            item {
                val formattedTopAmt = GlobalCurrencyFormatter.format(amount, currency, profile.numberLocaleTag, profile.countryCode)
                Text(
                    text = "Top Recommendations for ${merchant.ifBlank { CardCategories.displayLabel(category) }} ($formattedTopAmt • $merchantCountryCode)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            items(recommendations.take(3), key = { it.card.id }) { rec ->
                val formattedVal = GlobalCurrencyFormatter.format(rec.netEffectiveValue, currency, profile.numberLocaleTag, profile.countryCode)
                val favKey = "${merchant.ifBlank { category }} ($currency) -> ${rec.card.cardName} (net $formattedVal)"
                val isFav = favKey in savedFavorites
                RecommendationCard(
                    rec = rec,
                    currency = currency,
                    isSaved = isFav,
                    onToggleSave = {
                        if (isFav) savedFavorites.remove(favKey) else savedFavorites.add(0, favKey)
                    }
                )
            }
        }

        if (savedFavorites.isNotEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .livelyCardSurface(shape = RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Saved Favorite Recommendations", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    savedFavorites.forEach { entry ->
                        Text("• $entry", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Text(
                        "Rewards are estimates based on your configured multipliers and point valuations. Only spend what fits your budget — never overspend solely for rewards.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun QuickToolChip(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(16.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSecondaryContainer)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecommendationCard(
    rec: SmartWalletRecommendation,
    currency: String,
    isSaved: Boolean,
    onToggleSave: () -> Unit
) {
    val style = LocalCardWiseVisualStyle.current
    val isBest = rec.rank == 1
    val badgeColor = when (rec.rank) {
        1 -> EmeraldPrimary
        2 -> CobaltSecondary
        else -> AmberBright
    }
    val rankLabel = when (rec.rank) {
        1 -> "#1 BEST PICK"
        2 -> "#2 ALTERNATIVE"
        else -> "#3 ALTERNATIVE"
    }

    val cardModifier = if (isBest) {
        Modifier
            .fillMaxWidth()
            .livelyTintedGlassSurface(
                palette = style.totalLimitWidget,
                shape = RoundedCornerShape(22.dp),
                borderWidth = 1.5.dp
            )
    } else {
        Modifier
            .fillMaxWidth()
            .livelyCardSurface(shape = RoundedCornerShape(20.dp))
    }

    Column(
        modifier = cardModifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FlowRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StatusPill(label = rankLabel, color = badgeColor)
                if (rec.contributesToWelcomeBonus) {
                    StatusPill(label = "WELCOME BONUS", color = AmberBright)
                }
            }
            IconButton(
                onClick = onToggleSave,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                    contentDescription = "Save recommendation",
                    tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "${rec.card.bankName} ${rec.card.cardName}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "${rec.card.network} •••• ${rec.card.lastFourDigits}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        if (rec.estimatedFxFeeAmount > 0.0) "NET VALUE (AFTER FX)" else "EST. REWARD VALUE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        GlobalCurrencyFormatter.format(rec.netEffectiveValue, currency),
                        style = MaterialTheme.typography.titleLarge.asFinancialAmount(fontSize = 20.sp),
                        color = if (rec.netEffectiveValue >= 0.0) EmeraldPrimary else MaterialTheme.colorScheme.error
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (rec.estimatedPoints > 0) {
                    Text(
                        "Points: +${CardWiseEngine.formatCompactNumber(rec.estimatedPoints)}",
                        style = MaterialTheme.typography.labelMedium.asFinancialAmount(fontWeight = FontWeight.SemiBold)
                    )
                }
                if (rec.estimatedCashback > 0) {
                    Text(
                        "Cashback: ${GlobalCurrencyFormatter.format(rec.estimatedCashback, currency)}",
                        style = MaterialTheme.typography.labelMedium.asFinancialAmount(fontWeight = FontWeight.SemiBold)
                    )
                }
                if (rec.estimatedFxFeeAmount > 0.0) {
                    Text(
                        "FX Fee: -${GlobalCurrencyFormatter.format(rec.estimatedFxFeeAmount, currency)}",
                        style = MaterialTheme.typography.labelMedium.asFinancialAmount(fontWeight = FontWeight.SemiBold),
                        color = AmberBright
                    )
                }
            }

            Text(
                text = rec.reason,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (rec.uncertaintyNote != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
                ) {
                    Text(
                        text = "Note: ${rec.uncertaintyNote}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
    }
}
