package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.domain.CardWiseEngine
import com.example.domain.CountryCurrencyCatalog
import com.example.domain.ForeignExchangeEngine
import com.example.domain.GlobalCurrencyFormatter
import com.example.domain.RewardCalculationEngine
import com.example.model.CardTransaction
import com.example.model.CardTransactionTypes
import com.example.model.CreditCard
import com.example.model.TravelTrip
import com.example.ui.components.DemoModeBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberBright
import com.example.ui.theme.AnimatedModalBody
import com.example.ui.theme.CobaltSecondary
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GlassMaterialTier
import com.example.ui.theme.LocalCardWiseVisualStyle
import com.example.ui.theme.asFinancialAmount
import com.example.ui.theme.livelyCardSurface
import com.example.ui.theme.livelyTintedGlassSurface
import com.example.viewmodel.CardWiseUiState
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TravelWalletScreen(
    uiState: CardWiseUiState,
    onSaveTrip: (TravelTrip, Boolean) -> Unit,
    onDeleteTrip: (String) -> Unit,
    onRefreshFx: () -> Unit,
    onSwitchMode: (Boolean) -> Unit
) {
    val style = LocalCardWiseVisualStyle.current
    val portfolio = uiState.portfolio
    val profile = portfolio.profile
    val snapshot = uiState.fxSnapshot
    val dispCurr = profile.effectiveDisplayCurrency
    val cards = portfolio.cards
    val activeCards = remember(cards) { cards.filter { it.activeTracking } }

    var showTripDialog by remember { mutableStateOf(false) }
    var editingTrip by remember { mutableStateOf<TravelTrip?>(null) }

    // Currency Converter & Spread Analyzer state
    var convAmountStr by remember { mutableStateOf("100") }
    var fromCurr by remember { mutableStateOf("GBP") }
    var toCurr by remember { mutableStateOf(dispCurr) }
    var selectedFxCard by remember(activeCards) { mutableStateOf(activeCards.firstOrNull()) }
    var billedAmountStr by remember { mutableStateOf("") }

    val convAmount = convAmountStr.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val appliedFxFeePct = selectedFxCard?.let {
        if (it.noForeignTransactionFee) 0.0 else it.foreignTransactionFeePercent
    } ?: 0.0
    val breakdown = remember(convAmount, fromCurr, toCurr, snapshot, profile.usdToInrRate, appliedFxFeePct) {
        ForeignExchangeEngine.convertWithBreakdown(
            amount = convAmount,
            fromCurrency = fromCurr,
            toCurrency = toCurr,
            snapshot = snapshot,
            usdToInrRate = profile.usdToInrRate,
            fxFeePercent = appliedFxFeePct
        )
    }
    val spreadAnalysis = remember(convAmount, billedAmountStr, breakdown.effectiveCrossRate) {
        val billed = billedAmountStr.toDoubleOrNull() ?: return@remember null
        ForeignExchangeEngine.analyzeIssuerFxSpread(
            originalAmount = convAmount,
            settlementAmount = billed,
            referenceRate = breakdown.effectiveCrossRate
        )
    }

    // 0%-FX card pack ranker
    val packedRanking = remember(activeCards) {
        activeCards.sortedWith(
            compareBy<CreditCard> {
                if (it.noForeignTransactionFee) 0.0 else it.foreignTransactionFeePercent.coerceAtLeast(0.0)
            }.thenByDescending {
                it.network in setOf("VISA", "MASTERCARD")
            }
        )
    }

    // Transfer partners from verified catalog specs
    val partnerEntries = remember(cards) {
        cards.mapNotNull { card ->
            val spec = RewardCalculationEngine.resolveProductSpec(card)
            val partners = spec?.partnerAirlinesHotels?.trim().orEmpty()
            if (partners.isNotBlank()) {
                Triple(card, spec?.rewardProgram?.ifBlank { card.rewardProgram } ?: card.rewardProgram, partners)
            } else null
        }.distinctBy { it.second }
    }

    Box(modifier = Modifier.fillMaxSize().testTag("travel_wallet_screen")) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (uiState.isDemoMode) {
                item { DemoModeBanner(isDemoMode = true, onSwitchMode = { onSwitchMode(false) }) }
            }

            // 1. Live Currency Converter & Spread Analyzer Hero
            item {
                val heroPalette = style.availableCreditWidget
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .livelyTintedGlassSurface(
                            palette = heroPalette,
                            shape = RoundedCornerShape(24.dp),
                            tier = GlassMaterialTier.ELEVATED_GLASS
                        )
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CurrencyExchange,
                                contentDescription = "Currency converter",
                                tint = heroPalette.accent
                            )
                            Column {
                                Text(
                                    text = "Global FX Converter",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = heroPalette.ink
                                )
                                Text(
                                    text = if (breakdown.isEstimated) {
                                        "Estimated offline rate • ${breakdown.source}"
                                    } else {
                                        "${breakdown.source} • ${breakdown.rateTimestamp.take(16)}"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (breakdown.isEstimated) AmberBright else heroPalette.subtleInk
                                )
                            }
                        }
                        IconButton(
                            onClick = onRefreshFx,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("travel_refresh_fx_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Refresh FX rates",
                                tint = heroPalette.accent
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = convAmountStr,
                            onValueChange = { convAmountStr = it },
                            label = { Text("Amount ($fromCurr)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("travel_conv_amount_input")
                        )
                        IconButton(
                            onClick = {
                                val tmp = fromCurr
                                fromCurr = toCurr
                                toCurr = tmp
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("travel_swap_currencies_button")
                        ) {
                            Icon(Icons.Default.SwapHoriz, contentDescription = "Swap currencies", tint = heroPalette.accent)
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("USD", "INR", "GBP", "EUR", "JPY", "CAD", "AUD", "SGD", "AED", "CHF")) { code ->
                            FilterChip(
                                selected = fromCurr == code,
                                onClick = { fromCurr = code },
                                label = { Text("From $code") },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("USD", "INR", "GBP", "EUR", "JPY", "CAD", "AUD", "SGD", "AED", "CHF")) { code ->
                            FilterChip(
                                selected = toCurr == code,
                                onClick = { toCurr = code },
                                label = { Text("To $code") },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }

                    if (activeCards.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(activeCards, key = { it.id }) { card ->
                                val feeLabel = if (card.noForeignTransactionFee) "0% FX" else "${"%.1f".format(Locale.US, card.foreignTransactionFeePercent)}% FX"
                                FilterChip(
                                    selected = selectedFxCard?.id == card.id,
                                    onClick = { selectedFxCard = card },
                                    label = { Text("${card.cardName.take(14)} ($feeLabel)") },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = heroPalette.innerSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Text(
                                    text = "Estimated Total",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = heroPalette.subtleInk
                                )
                                StatusPill(
                                    label = if (breakdown.isEstimated) "ESTIMATED" else "LIVE REF",
                                    color = if (breakdown.isEstimated) AmberBright else EmeraldPrimary
                                )
                            }
                            Text(
                                text = GlobalCurrencyFormatter.format(
                                    breakdown.totalWithFeeInTarget,
                                    toCurr,
                                    profile.numberLocaleTag,
                                    profile.countryCode
                                ),
                                style = MaterialTheme.typography.headlineMedium.asFinancialAmount(fontSize = 26.sp),
                                color = heroPalette.ink
                            )
                            Text(
                                text = "1 $fromCurr = ${"%.4f".format(Locale.US, breakdown.effectiveCrossRate)} $toCurr" +
                                    if (breakdown.fxFeeAmountInTarget > 0.0) {
                                        " • Incl. ${"%.2f".format(Locale.US, breakdown.fxFeePercent)}% fee (${GlobalCurrencyFormatter.format(breakdown.fxFeeAmountInTarget, toCurr, profile.numberLocaleTag, profile.countryCode)})"
                                    } else " • 0% FX fee applied",
                                style = MaterialTheme.typography.labelSmall,
                                color = heroPalette.subtleInk
                            )
                        }
                    }

                    // Spread Analyzer
                    OutlinedTextField(
                        value = billedAmountStr,
                        onValueChange = { billedAmountStr = it },
                        label = { Text("Compare statement billed amount ($toCurr, optional)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    spreadAnalysis?.let { spread ->
                        val spreadColor = when {
                            spread.spreadPercent > 2.0 -> CrimsonError
                            spread.spreadPercent > 0.75 -> AmberBright
                            else -> EmeraldPrimary
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = spreadColor.copy(alpha = 0.12f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Issuer rate ${"%.4f".format(Locale.US, spread.issuerAppliedRate)} vs ref ${"%.4f".format(Locale.US, spread.referenceRate)} " +
                                    "(${if (spread.spreadPercent >= 0) "+" else ""}${"%.2f".format(Locale.US, spread.spreadPercent)}% spread, " +
                                    "${GlobalCurrencyFormatter.format(spread.extraMarkupCost, toCurr, profile.numberLocaleTag, profile.countryCode)} markup).",
                                style = MaterialTheme.typography.labelSmall,
                                color = spreadColor,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }

            // 2. Travel Trips & Budgets
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionHeader(title = "Travel Trips (${portfolio.trips.size})", modifier = Modifier.weight(1f))
                    Button(
                        onClick = {
                            editingTrip = null
                            showTripDialog = true
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("add_travel_trip_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New Trip")
                    }
                }
            }

            if (portfolio.trips.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .livelyCardSurface(shape = RoundedCornerShape(20.dp))
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FlightTakeoff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Text("No trips planned yet", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            "Create a trip to track destination currency budgets, pack 0%-FX cards, and monitor cross-border expenses.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(portfolio.trips, key = { it.id }) { trip ->
                    TravelTripCard(
                        trip = trip,
                        cards = cards,
                        transactions = portfolio.transactions,
                        fxRates = snapshot.ratesFromUsd,
                        usdToInrRate = profile.usdToInrRate,
                        dateFormatPref = profile.dateFormatPreference,
                        userCountryCode = profile.countryCode,
                        numberLocaleTag = profile.numberLocaleTag,
                        onEdit = {
                            editingTrip = trip
                            showTripDialog = true
                        },
                        onDelete = { onDeleteTrip(trip.id) }
                    )
                }
            }

            // 3. Best Cards to Pack (0%-FX Ranker & Network Advisory)
            item {
                SectionHeader(title = "Best Cards to Pack (FX Fee Ranker)")
            }
            items(packedRanking, key = { "pack_${it.id}" }) { card ->
                val isZeroFx = card.noForeignTransactionFee || card.foreignTransactionFeePercent <= 0.0
                val networkAdvice = when (card.network.uppercase(Locale.US)) {
                    "VISA", "MASTERCARD" -> "High global acceptance across ATMs, transit & merchants."
                    "AMEX" -> "Moderate acceptance outside North America; pair with Visa/Mastercard backup."
                    "DISCOVER" -> "Works on Diners/UnionPay partners abroad; carry Visa/Mastercard backup."
                    "RUPAY" -> "Accepted outside India only on JCB/Diners/Discover international co-badged rails."
                    "JCB" -> "Strong in Japan & Asia-Pacific; verify coverage in Europe/Americas."
                    else -> "Verify regional acceptance before traveling."
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .livelyCardSurface(shape = RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.CreditCard, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Text(
                                text = "${card.bankName} ${card.cardName}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "${card.network} • Issued ${CountryCurrencyCatalog.findCountry(card.countryCode).name} (${card.currency})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = networkAdvice,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    StatusPill(
                        label = if (isZeroFx) "0% FX" else "${"%.1f".format(Locale.US, card.foreignTransactionFeePercent)}% FX",
                        color = if (isZeroFx) EmeraldPrimary else AmberBright
                    )
                }
            }

            // 4. Transfer Partners Directory
            if (partnerEntries.isNotEmpty()) {
                item {
                    SectionHeader(title = "Verified Transfer Partners Directory")
                }
                items(partnerEntries, key = { "tp_${it.second}" }) { (_, programName, partners) ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .livelyCardSurface(shape = RoundedCornerShape(18.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(programName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(partners, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text(
                            "Always choose to pay in local currency when offered Dynamic Currency Conversion (DCC) at foreign terminals to avoid inflated merchant FX markups.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (showTripDialog) {
        AddEditTravelTripDialog(
            initial = editingTrip,
            cards = cards,
            defaultBudgetCurrency = dispCurr,
            onSave = { trip ->
                onSaveTrip(trip, editingTrip != null)
                showTripDialog = false
            },
            onDismiss = { showTripDialog = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TravelTripCard(
    trip: TravelTrip,
    cards: List<CreditCard>,
    transactions: List<CardTransaction>,
    fxRates: Map<String, Double>,
    usdToInrRate: Double,
    dateFormatPref: String,
    userCountryCode: String,
    numberLocaleTag: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val destCountry = CountryCurrencyCatalog.findCountry(trip.destinationCountryCode)
    val budgetCurr = CountryCurrencyCatalog.normalizeCurrencyCode(trip.budgetCurrency.ifBlank { "USD" })
    val packedIds = remember(trip.packedCardIdsCsv) {
        trip.packedCardIdsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }.toSet()
    }
    val packedCards = remember(cards, packedIds) { cards.filter { it.id in packedIds } }

    val matchingTxs = remember(transactions, trip) {
        transactions.filter { tx ->
            !tx.deletedAudit && !tx.excludeFromAnalytics &&
                CardTransactionTypes.isPurchaseSpending(tx.transactionType) && (
                (trip.id.isNotBlank() && tx.tripId == trip.id) || (
                    trip.startDate.isNotBlank() && trip.endDate.isNotBlank() &&
                        tx.transactionDate in trip.startDate..trip.endDate &&
                        (tx.currency.equals(trip.destinationCurrency, ignoreCase = true) ||
                            tx.originalCurrency.equals(trip.destinationCurrency, ignoreCase = true) ||
                            tx.merchantCountryCode.equals(trip.destinationCountryCode, ignoreCase = true))
                    )
                )
        }
    }
    val spentInBudgetCurr = remember(matchingTxs, budgetCurr, fxRates, usdToInrRate) {
        matchingTxs.sumOf { tx ->
            GlobalCurrencyFormatter.convert(tx.amount, tx.currency.ifBlank { budgetCurr }, budgetCurr, fxRates, usdToInrRate)
        }
    }
    val pct = if (trip.budgetAmount > 0.0) (spentInBudgetCurr / trip.budgetAmount) * 100.0 else 0.0
    val barColor = when {
        pct >= 100.0 -> CrimsonError
        pct >= 75.0 -> AmberBright
        else -> EmeraldPrimary
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .livelyCardSurface(shape = RoundedCornerShape(20.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = trip.name.ifBlank { destCountry.name },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val dateLabel = if (trip.startDate.isNotBlank() || trip.endDate.isNotBlank()) {
                    "${CountryCurrencyCatalog.formatDateForUser(trip.startDate, dateFormatPref, userCountryCode)} – ${CountryCurrencyCatalog.formatDateForUser(trip.endDate, dateFormatPref, userCountryCode)}"
                } else "Dates flexible"
                Text(
                    text = "${destCountry.badgeText} ${destCountry.name} (${trip.destinationCurrency}) • $dateLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row {
                IconButton(onClick = onEdit, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit trip", modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDelete, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete trip", tint = CrimsonError, modifier = Modifier.size(18.dp))
                }
            }
        }

        if (trip.budgetAmount > 0.0) {
            LinearProgressIndicator(
                progress = { (pct / 100.0).toFloat().coerceIn(0f, 1f) },
                color = barColor,
                modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp))
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = "Spent ${GlobalCurrencyFormatter.format(spentInBudgetCurr, budgetCurr, numberLocaleTag, userCountryCode)} (${"%.0f".format(pct)}%)",
                    style = MaterialTheme.typography.labelSmall.asFinancialAmount(),
                    color = barColor
                )
                Text(
                    text = "Budget ${GlobalCurrencyFormatter.format(trip.budgetAmount, budgetCurr, numberLocaleTag, userCountryCode)}",
                    style = MaterialTheme.typography.labelSmall.asFinancialAmount(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (packedCards.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                packedCards.forEach { card ->
                    StatusPill(
                        label = "${card.cardName} (${if (card.noForeignTransactionFee) "0% FX" else "${card.foreignTransactionFeePercent}%"})",
                        color = if (card.noForeignTransactionFee) EmeraldPrimary else CobaltSecondary
                    )
                }
            }
        }
        if (trip.notes.isNotBlank()) {
            Text(trip.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddEditTravelTripDialog(
    initial: TravelTrip?,
    cards: List<CreditCard>,
    defaultBudgetCurrency: String,
    onSave: (TravelTrip) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember(initial) { mutableStateOf(initial?.name ?: "") }
    var destCountryCode by remember(initial) { mutableStateOf(initial?.destinationCountryCode ?: "GB") }
    var destCurrency by remember(initial) { mutableStateOf(initial?.destinationCurrency ?: CountryCurrencyCatalog.findCountry("GB").defaultCurrencyCode) }
    var budgetCurrency by remember(initial) { mutableStateOf(initial?.budgetCurrency ?: defaultBudgetCurrency) }
    var budgetAmountStr by remember(initial) { mutableStateOf(if ((initial?.budgetAmount ?: 0.0) > 0.0) initial!!.budgetAmount.toString() else "2000") }
    var startDate by remember(initial) { mutableStateOf(initial?.startDate ?: CardWiseEngine.todayIso()) }
    var endDate by remember(initial) { mutableStateOf(initial?.endDate ?: "") }
    var notes by remember(initial) { mutableStateOf(initial?.notes ?: "") }
    var packedIds by remember(initial) {
        mutableStateOf(
            initial?.packedCardIdsCsv?.split(",")?.map { it.trim() }?.filter { it.isNotBlank() }?.toSet()
                ?: cards.filter { it.noForeignTransactionFee }.map { it.id }.toSet()
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        title = { Text(if (initial != null) "Edit Travel Trip" else "Plan Travel Trip", fontWeight = FontWeight.Bold) },
        text = {
            AnimatedModalBody {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Trip Name (e.g. London Autumn)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Destination Country", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(CountryCurrencyCatalog.curatedCountries) { country ->
                            FilterChip(
                                selected = destCountryCode == country.isoCode,
                                onClick = {
                                    destCountryCode = country.isoCode
                                    destCurrency = country.defaultCurrencyCode
                                },
                                label = { Text("${country.badgeText} ${country.name}") }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = budgetAmountStr,
                            onValueChange = { budgetAmountStr = it },
                            label = { Text("Budget ($budgetCurrency)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = destCurrency,
                            onValueChange = { destCurrency = it.uppercase(Locale.US).take(3) },
                            label = { Text("Local FX") },
                            singleLine = true,
                            modifier = Modifier.weight(0.6f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = startDate,
                            onValueChange = { startDate = it },
                            label = { Text("Start (YYYY-MM-DD)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = endDate,
                            onValueChange = { endDate = it },
                            label = { Text("End (YYYY-MM-DD)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (cards.isNotEmpty()) {
                        Text("Cards to Pack", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            cards.forEach { card ->
                                val isPacked = card.id in packedIds
                                FilterChip(
                                    selected = isPacked,
                                    onClick = { packedIds = if (isPacked) packedIds - card.id else packedIds + card.id },
                                    label = { Text("${card.cardName} (${if (card.noForeignTransactionFee) "0% FX" else "${card.foreignTransactionFeePercent}%"})") }
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Travel notes (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        (initial ?: TravelTrip()).copy(
                            name = name.trim().ifBlank { CountryCurrencyCatalog.findCountry(destCountryCode).name },
                            destinationCountryCode = destCountryCode,
                            destinationCurrency = CountryCurrencyCatalog.normalizeCurrencyCode(destCurrency),
                            budgetCurrency = CountryCurrencyCatalog.normalizeCurrencyCode(budgetCurrency),
                            budgetAmount = budgetAmountStr.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                            startDate = startDate.trim(),
                            endDate = endDate.trim(),
                            packedCardIdsCsv = packedIds.joinToString(","),
                            notes = notes.trim()
                        )
                    )
                },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("save_travel_trip_button")
            ) {
                Text("Save Trip")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) { Text("Cancel") }
        }
    )
}
