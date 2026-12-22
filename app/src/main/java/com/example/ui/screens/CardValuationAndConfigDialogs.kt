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
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.domain.CardProductSpec
import com.example.domain.CardWiseEngine
import com.example.domain.GlobalCurrencyFormatter
import com.example.domain.RewardCalculationEngine
import com.example.domain.RewardCurrency
import com.example.model.CreditCard
import com.example.ui.theme.AnimatedModalBody
import com.example.ui.theme.asFinancialAmount
import java.util.Locale

@Composable
internal fun CardValuationEditorDialog(
    card: CreditCard,
    spec: CardProductSpec?,
    onDismiss: () -> Unit,
    onSaveValuation: (centsPerPoint: Double, basisLabel: String) -> Unit
) {
    val currentCents = RewardCalculationEngine.effectiveValuationCents(card, spec)
    val currentLabel = RewardCalculationEngine.effectiveValuationLabel(card, spec)

    var centsStr by remember(card.id, currentCents) {
        mutableStateOf(RewardCalculationEngine.formatCents(currentCents))
    }
    var basisLabel by remember(card.id, currentLabel) {
        mutableStateOf(currentLabel)
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val parsedCents = centsStr.toDoubleOrNull()
    val previewValue = if (parsedCents != null) (card.pointsBalance * parsedCents) / 100.0 + card.cashbackEarned else null

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 0.dp,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        title = { Text("Point & Mile Valuation") },
        text = {
            AnimatedModalBody {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                Text(
                    text = "Reward currencies vary by redemption path. Pick a verified redemption benchmark or enter your own minor-unit (${card.currency}) per point estimate.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (spec != null && spec.valuationOptions.isNotEmpty()) {
                    Text(
                        text = "${spec.rewardProgram} Redemption Options",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    spec.valuationOptions.forEach { opt ->
                        val isSelected = parsedCents != null && kotlin.math.abs(parsedCents - opt.centsPerPoint) < 0.02
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .border(
                                    width = if (isSelected) 1.4.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .minimumInteractiveComponentSize()
                                .clickable {
                                    centsStr = RewardCalculationEngine.formatCents(opt.centsPerPoint)
                                    basisLabel = opt.label
                                    errorMsg = null
                                }
                                .testTag("valuation_preset_${opt.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = opt.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = GlobalCurrencyFormatter.formatMinorUnitValuation(opt.centsPerPoint, card.currency),
                                        style = MaterialTheme.typography.labelLarge.asFinancialAmount(),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    text = "${opt.redemptionType}: ${opt.methodologyNote}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (opt.transferPartners.isNotBlank()) {
                                    Text(
                                        text = "Partners: ${opt.transferPartners}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = centsStr,
                    onValueChange = { centsStr = it; errorMsg = null },
                    label = { Text("Valuation (minor units per pt/mile in ${card.currency})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("valuation_cents_input")
                )

                OutlinedTextField(
                    value = basisLabel,
                    onValueChange = { basisLabel = it },
                    label = { Text("Valuation Basis Label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (previewValue != null) {
                    Text(
                        text = "Updated Estimated Value: ${CardWiseEngine.formatMoney(previewValue, card.currency)}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                errorMsg?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val value = centsStr.toDoubleOrNull()
                    if (value == null || value < 0.0 || value > 25.0) {
                        errorMsg = "Enter a valid valuation between 0.0 and 25.0."
                        return@Button
                    }
                    onSaveValuation(
                        value,
                        basisLabel.trim().ifBlank { "Custom Valuation (${GlobalCurrencyFormatter.formatMinorUnitValuation(value, card.currency)})" }
                    )
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("save_valuation_button")
            ) {
                Text("Save Valuation")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
internal fun CardProductConfigDialog(
    card: CreditCard,
    spec: CardProductSpec?,
    initialCustomRulesSummary: String?,
    onDismiss: () -> Unit,
    onSaveConfig: (
        annualFee: Double,
        rewardProgram: String,
        rewardCurrency: RewardCurrency,
        baseRate: Double,
        diningRate: Double,
        groceryRate: Double,
        travelRate: Double,
        gasRate: Double,
        shoppingRate: Double,
        valuationCents: Double,
        valuationLabel: String,
        customRulesSummary: String
    ) -> Unit,
    onResetToVerifiedDefaults: () -> Unit
) {
    val initialCurrency = RewardCalculationEngine.resolveRewardCurrency(card, spec)
    val initialVal = RewardCalculationEngine.effectiveValuationCents(card, spec)
    val initialValLabel = RewardCalculationEngine.effectiveValuationLabel(card, spec)

    var annualFeeStr by remember(card.id) { mutableStateOf(formatNum(card.annualFee)) }
    var rewardProgram by remember(card.id) { mutableStateOf(card.rewardProgram.ifBlank { spec?.rewardProgram.orEmpty() }) }
    var rewardCurrency by remember(card.id) { mutableStateOf(initialCurrency) }
    var baseRateStr by remember(card.id) { mutableStateOf(formatNum(card.baseRewardRate)) }
    var diningRateStr by remember(card.id) { mutableStateOf(formatNum(card.diningRate)) }
    var groceryRateStr by remember(card.id) { mutableStateOf(formatNum(card.groceryRate)) }
    var travelRateStr by remember(card.id) { mutableStateOf(formatNum(card.travelRate)) }
    var gasRateStr by remember(card.id) { mutableStateOf(formatNum(card.gasRate)) }
    var shoppingRateStr by remember(card.id) { mutableStateOf(formatNum(card.shoppingRate)) }
    var valuationStr by remember(card.id) { mutableStateOf(RewardCalculationEngine.formatCents(initialVal)) }
    var valuationLabel by remember(card.id) { mutableStateOf(initialValLabel) }
    var customRulesNote by remember(card.id) { mutableStateOf(initialCustomRulesSummary.orEmpty()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val unitSuffix = if (rewardCurrency.isCashback) "%" else "x"

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 0.dp,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        title = { Text("Product & Reward Rules") },
        text = {
            AnimatedModalBody {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                Text(
                    text = if (spec != null) {
                        "Verified product: ${spec.issuer} ${spec.productName} (verified ${spec.lastVerifiedDate}). Any edits below save as your custom card rules."
                    } else {
                        "This card is not in the verified product catalog. Configure its official fee, currency, and earn rates manually."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = annualFeeStr,
                        onValueChange = { annualFeeStr = it },
                        label = { Text("Annual Fee (${card.currency})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("config_annual_fee_input")
                    )
                    OutlinedTextField(
                        value = valuationStr,
                        onValueChange = { valuationStr = it },
                        label = { Text("Minor Unit / Pt (${card.currency})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("config_valuation_input")
                    )
                }

                OutlinedTextField(
                    value = rewardProgram,
                    onValueChange = { rewardProgram = it },
                    label = { Text("Reward Program Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Reward Currency", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(RewardCurrency.entries) { cur ->
                        FilterChip(
                            selected = rewardCurrency == cur,
                            onClick = { rewardCurrency = cur },
                            label = { Text(cur.name.lowercase().replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = baseRateStr,
                        onValueChange = { baseRateStr = it },
                        label = { Text("Base ($unitSuffix)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("config_base_rate_input")
                    )
                    OutlinedTextField(
                        value = diningRateStr,
                        onValueChange = { diningRateStr = it },
                        label = { Text("Dining ($unitSuffix)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = groceryRateStr,
                        onValueChange = { groceryRateStr = it },
                        label = { Text("Grocery ($unitSuffix)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = travelRateStr,
                        onValueChange = { travelRateStr = it },
                        label = { Text("Travel ($unitSuffix)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = gasRateStr,
                        onValueChange = { gasRateStr = it },
                        label = { Text("Gas ($unitSuffix)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = shoppingRateStr,
                        onValueChange = { shoppingRateStr = it },
                        label = { Text("Shop ($unitSuffix)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = valuationLabel,
                    onValueChange = { valuationLabel = it },
                    label = { Text("Valuation Basis Note") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = customRulesNote,
                    onValueChange = { customRulesNote = it },
                    label = { Text("Portal / Spend Cap / Custom Notes") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                if (spec != null) {
                    OutlinedButton(
                        onClick = onResetToVerifiedDefaults,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("reset_verified_defaults_button")
                    ) {
                        Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Restore Verified Official Terms")
                    }
                }

                validationError?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val fee = annualFeeStr.toDoubleOrNull()?.coerceAtLeast(0.0)
                    val base = baseRateStr.toDoubleOrNull()?.coerceIn(0.0, 25.0)
                    val dining = diningRateStr.toDoubleOrNull()?.coerceIn(0.0, 25.0)
                    val grocery = groceryRateStr.toDoubleOrNull()?.coerceIn(0.0, 25.0)
                    val travel = travelRateStr.toDoubleOrNull()?.coerceIn(0.0, 25.0)
                    val gas = gasRateStr.toDoubleOrNull()?.coerceIn(0.0, 25.0)
                    val shopping = shoppingRateStr.toDoubleOrNull()?.coerceIn(0.0, 25.0)
                    val valCents = valuationStr.toDoubleOrNull()?.coerceIn(0.0, 25.0)

                    if (fee == null || base == null || dining == null || grocery == null || travel == null || gas == null || shopping == null || valCents == null) {
                        validationError = "Please enter valid numbers for fee, rates, and valuation."
                        return@Button
                    }
                    onSaveConfig(
                        fee,
                        rewardProgram.trim().ifBlank { "Rewards" },
                        rewardCurrency,
                        base,
                        dining,
                        grocery,
                        travel,
                        gas,
                        shopping,
                        valCents,
                        valuationLabel.trim().ifBlank { "Custom Valuation (${GlobalCurrencyFormatter.formatMinorUnitValuation(valCents, card.currency)})" },
                        customRulesNote.trim()
                    )
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("save_product_config_button")
            ) {
                Text("Save Config")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

private fun formatNum(value: Double): String =
    if (value % 1.0 == 0.0) value.toLong().toString() else "%.2f".format(Locale.US, value)
