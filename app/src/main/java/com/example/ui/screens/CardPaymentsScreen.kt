package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.CardProductSpec
import com.example.domain.CardWiseEngine
import com.example.domain.RewardCalculationEngine
import com.example.model.CardTransaction
import com.example.model.CreditCard
import com.example.model.PaymentRecord
import com.example.ui.components.StatusPill
import com.example.ui.components.paymentStatusColor
import com.example.ui.theme.AnimatedModalBody
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.asFinancialAmount
import com.example.ui.theme.livelyCardSurface
import java.util.Locale
import kotlin.math.abs

@Composable
internal fun CardPaymentsScreen(
    card: CreditCard,
    spec: CardProductSpec?,
    payments: List<PaymentRecord>,
    paymentTransactions: List<CardTransaction>,
    onUploadStatement: () -> Unit,
    onRecordPayment: (Double, String, String) -> Unit,
    onOpenBills: () -> Unit,
    onBack: () -> Unit
) {
    val daysToDue = remember(card.paymentDueDate) { CardWiseEngine.daysUntil(card.paymentDueDate) }
    val isUrgent = card.paymentStatus != "PAID" && (card.paymentStatus == "OVERDUE" || (daysToDue != null && daysToDue <= 5L))
    val statusColor = paymentStatusColor(card.paymentStatus)
    val dueNote = when {
        card.paymentStatus == "PAID" -> "Paid in full"
        daysToDue == null -> card.paymentStatus.replace("_", " ")
        daysToDue < 0 -> "${abs(daysToDue)}d overdue"
        daysToDue == 0L -> "Due today"
        daysToDue == 1L -> "Due tomorrow"
        else -> "Due in $daysToDue days"
    }
    val closingLabel = RewardCalculationEngine.formatStatementClosingDate(card.statementClosingDay)
    var showRecordPaymentDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("card_module_payments_screen")
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp)) {
            CardModuleTopBar(
                card = card,
                spec = spec,
                section = CardModuleSection.PAYMENTS,
                onBack = onBack
            )
        }
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

        // Statement & Due Summary Card
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .livelyCardSurface(shape = RoundedCornerShape(20.dp), borderWidth = 1.dp)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.CalendarToday, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text("Statement & Payment", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    StatusPill(label = card.paymentStatus.replace("_", " "), color = statusColor)
                }

                if (isUrgent && card.statementBalance > 0.0) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = statusColor.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.WarningAmber, contentDescription = null, tint = statusColor, modifier = Modifier.size(16.dp))
                            Text(
                                text = if (card.paymentStatus == "OVERDUE" || (daysToDue != null && daysToDue < 0)) {
                                    "Payment overdue ($dueNote) • Pay at least ${CardWiseEngine.formatMoney(card.minimumPaymentDue.coerceAtLeast(0.0), card.currency)}"
                                } else {
                                    "$dueNote • Statement balance ${CardWiseEngine.formatMoney(card.statementBalance, card.currency)}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                // 2x2 Key Payment Figures
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CardModuleMetricCell(
                            label = "Statement Balance",
                            value = CardWiseEngine.formatMoney(card.statementBalance, card.currency),
                            subtext = "Due this cycle",
                            accentColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                        CardModuleMetricCell(
                            label = "Minimum Payment",
                            value = CardWiseEngine.formatMoney(card.minimumPaymentDue, card.currency),
                            subtext = "Required minimum",
                            accentColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CardModuleMetricCell(
                            label = "Current Balance",
                            value = CardWiseEngine.formatMoney(card.currentBalance, card.currency),
                            subtext = "Includes unbilled",
                            accentColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                        CardModuleMetricCell(
                            label = "Payment Due Date",
                            value = card.paymentDueDate.ifBlank { "—" },
                            subtext = dueNote,
                            accentColor = if (isUrgent) statusColor else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                    }
                }

                // Secondary Cycle & Last Payment Details
                Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CardModuleInfoTile(
                        label = "Last Payment",
                        value = if (card.lastPaymentAmount > 0.0) {
                            "${CardWiseEngine.formatMoney(card.lastPaymentAmount, card.currency)}\n${card.lastPaymentDate.ifBlank { "Recent" }}"
                        } else {
                            "None recorded"
                        },
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    CardModuleInfoTile(
                        label = "Billing Cycle",
                        value = "Close day ${card.statementClosingDay}\nDue day ${card.paymentDueDay}",
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
                CardModuleInfoTile(
                    label = "Next Statement Closing",
                    value = closingLabel,
                    modifier = Modifier.fillMaxWidth(),
                    isMono = true
                )

                // Primary Actions
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { showRecordPaymentDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("card_module_record_payment_button")
                    ) {
                        Icon(Icons.Default.Payment, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Record Payment", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    FilledTonalButton(
                        onClick = onUploadStatement,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("inline_import_statement_button")
                    ) {
                        Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Import", maxLines = 1)
                    }
                }

                OutlinedButton(
                    onClick = onOpenBills,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Manage Bill Reminders")
                }
            }
        }

        // Payment History Header
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 2.dp)
            ) {
                Icon(Icons.Default.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text(
                    text = "Payment History (${payments.size + paymentTransactions.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (payments.isEmpty() && paymentTransactions.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .livelyCardSurface(shape = RoundedCornerShape(18.dp), borderWidth = 1.dp)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("No Payments Logged Yet", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Record a payment above or import a statement containing payment credits.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(payments, key = { "pay_${it.id}" }) { p ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .livelyCardSurface(shape = RoundedCornerShape(14.dp), borderWidth = 1.dp)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "${p.paymentType.replace("_", " ")} Payment",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = p.paymentDate,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (p.confirmationRef.isNotBlank()) {
                            Text("Ref: ${p.confirmationRef}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Text(
                        text = CardWiseEngine.formatMoney(p.amount, p.currency.ifBlank { card.currency }),
                        style = MaterialTheme.typography.labelLarge.asFinancialAmount(),
                        color = EmeraldPrimary
                    )
                }
            }
            items(paymentTransactions, key = { "ptx_${it.id}" }) { tx ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(tx.merchant.ifBlank { "Statement Payment" }, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Text(tx.transactionDate, style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(
                        text = CardWiseEngine.formatMoney(tx.amount, tx.currency.ifBlank { card.currency }),
                        style = MaterialTheme.typography.labelLarge.asFinancialAmount(),
                        color = EmeraldPrimary
                    )
                }
            }
        }
        }
    }

    if (showRecordPaymentDialog) {
        var amountStr by remember(card.id) {
            val defaultAmt = if (card.statementBalance > 0.0) card.statementBalance else card.currentBalance
            mutableStateOf(if (defaultAmt > 0.0) String.format(Locale.US, "%.2f", defaultAmt) else "")
        }
        var paymentType by remember(card.id) { mutableStateOf("FULL") }
        var refNote by remember(card.id) { mutableStateOf("") }
        var errorMsg by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showRecordPaymentDialog = false },
            title = { Text("Record Payment", fontWeight = FontWeight.Bold) },
            text = {
                AnimatedModalBody {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "${card.cardName} •••• ${card.lastFourDigits}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = amountStr,
                            onValueChange = { amountStr = it; errorMsg = null },
                            label = { Text("Payment Amount (${card.currency})") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("record_payment_amount_input")
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("FULL", "PARTIAL", "MINIMUM").forEach { type ->
                                FilterChip(
                                    selected = paymentType == type,
                                    onClick = { paymentType = type },
                                    label = { Text(type.lowercase().replaceFirstChar { it.uppercase() }) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                        }
                        OutlinedTextField(
                            value = refNote,
                            onValueChange = { refNote = it },
                            label = { Text("Confirmation Ref (Optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        errorMsg?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amountStr.toDoubleOrNull()
                        if (amt == null || amt <= 0.0) {
                            errorMsg = "Enter a valid positive payment amount."
                            return@Button
                        }
                        onRecordPayment(amt, paymentType, refNote.trim())
                        showRecordPaymentDialog = false
                    },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("confirm_record_payment_button")
                ) {
                    Text("Save Payment")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRecordPaymentDialog = false }) { Text("Cancel") }
            }
        )
    }
}
