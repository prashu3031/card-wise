package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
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
import com.example.domain.BillsAndPaymentsEngine
import com.example.domain.CardBillSnapshot
import com.example.domain.CardWiseEngine
import com.example.domain.PaymentAuditEntry
import com.example.domain.PaymentMetadataCodec
import com.example.domain.PaymentMethods
import com.example.domain.PaymentPreferencesAndAuditStore
import com.example.domain.PaymentStatuses
import com.example.model.CreditCard
import com.example.model.PaymentRecord
import com.example.ui.theme.AmberBright
import com.example.ui.theme.AnimatedModalBody
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.asFinancialAmount
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private val BillDialogDateFmt = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)

private fun isoToUtcMillis(iso: String): Long? =
    runCatching { LocalDate.parse(iso).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() }.getOrNull()

private fun utcMillisToIso(millis: Long): String =
    Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toString()

/**
 * Production-quality Record Payment dialog with validation, duplicate detection,
 * date picker, payment method, initial status (defaults to RECORDED — never falsely POSTED),
 * reference/notes, explicit confirmation step, and bank-transfer disclaimer.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordBillPaymentDialog(
    snapshot: CardBillSnapshot,
    existingPayments: List<PaymentRecord>,
    onDismiss: () -> Unit,
    onConfirmSave: (
        card: CreditCard,
        amount: Double,
        paymentType: String,
        reference: String,
        paymentDate: String,
        paymentMethod: String,
        notes: String,
        paymentStatus: String
    ) -> Unit
) {
    val card = snapshot.card
    var paymentType by remember(card.id) { mutableStateOf("FULL") }
    var amountStr by remember(card.id) {
        val defaultAmt = if (snapshot.remainingStatementBalance > 0.0) {
            snapshot.remainingStatementBalance
        } else {
            card.currentBalance
        }
        mutableStateOf(if (defaultAmt > 0.0) String.format(Locale.US, "%.2f", defaultAmt) else "")
    }
    var paymentDate by remember { mutableStateOf(CardWiseEngine.todayIso()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var paymentMethod by remember { mutableStateOf("ACH") }
    var initialStatus by remember { mutableStateOf(PaymentStatuses.RECORDED) }
    var refStr by remember { mutableStateOf("") }
    var notesStr by remember { mutableStateOf("") }
    var allowDuplicate by remember { mutableStateOf(false) }
    var showConfirmationStep by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val parsedAmount = amountStr.toDoubleOrNull()
    val duplicateMatch = remember(existingPayments, card.id, parsedAmount, paymentDate) {
        if (parsedAmount != null && parsedAmount > 0.0) {
            BillsAndPaymentsEngine.findPotentialDuplicate(
                existingPayments = existingPayments,
                cardId = card.id,
                amount = parsedAmount,
                paymentDateIso = paymentDate
            )
        } else null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.padding(horizontal = 20.dp),
        title = {
            Text(
                text = if (showConfirmationStep) "Confirm Payment Entry" else "Record Payment",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            AnimatedModalBody {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (showConfirmationStep) {
                        Text(
                            text = "Please confirm the details below before saving this manual payment record.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ConfirmRow("Card", "${card.cardName} •••• ${card.lastFourDigits}")
                            ConfirmRow("Amount", CardWiseEngine.formatMoney(parsedAmount ?: 0.0, card.currency))
                            ConfirmRow("Date", paymentDate)
                            ConfirmRow("Type", paymentType.lowercase(Locale.US).replaceFirstChar { it.uppercase(Locale.US) })
                            ConfirmRow("Method", PaymentMethods.displayLabel(paymentMethod))
                            ConfirmRow("Status", PaymentStatuses.displayLabel(initialStatus))
                            if (refStr.isNotBlank()) ConfirmRow("Reference", refStr.trim())
                            if (notesStr.isNotBlank()) ConfirmRow("Notes", notesStr.trim())
                        }
                        Text(
                            text = "Note: CardWise records this entry for tracking only and does not initiate bank transfers.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = "${card.cardName} •••• ${card.lastFourDigits}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        // Key balance context row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Remaining Stmt", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    CardWiseEngine.formatMoney(snapshot.remainingStatementBalance, card.currency),
                                    style = MaterialTheme.typography.labelLarge.asFinancialAmount()
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Min Due", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    CardWiseEngine.formatMoney(snapshot.minimumDueRemaining, card.currency),
                                    style = MaterialTheme.typography.labelLarge.asFinancialAmount()
                                )
                            }
                        }

                        // Payment Type presets
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("FULL", "MINIMUM", "PARTIAL").forEach { type ->
                                FilterChip(
                                    selected = paymentType == type,
                                    onClick = {
                                        paymentType = type
                                        val suggested = when (type) {
                                            "FULL" -> snapshot.remainingStatementBalance.takeIf { it > 0.0 } ?: card.currentBalance
                                            "MINIMUM" -> snapshot.minimumDueRemaining.takeIf { it > 0.0 } ?: card.minimumPaymentDue
                                            else -> (snapshot.remainingStatementBalance / 2.0).takeIf { it > 0.0 } ?: 0.0
                                        }
                                        amountStr = if (suggested > 0.0) String.format(Locale.US, "%.2f", suggested) else ""
                                        errorMsg = null
                                    },
                                    label = { Text(type.lowercase(Locale.US).replaceFirstChar { it.uppercase(Locale.US) }) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                        }

                        OutlinedTextField(
                            value = amountStr,
                            onValueChange = { raw ->
                                val cleaned = raw.filter { it.isDigit() || it == '.' }
                                if (cleaned.count { it == '.' } <= 1) {
                                    amountStr = cleaned
                                    errorMsg = null
                                    allowDuplicate = false
                                }
                            },
                            label = { Text("Payment Amount (${card.currency})") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("payment_amount_input")
                        )

                        // Payment Date picker row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.50f))
                                .clickable { showDatePicker = true }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("payment_date_picker_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Text("Payment Date", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                text = runCatching { LocalDate.parse(paymentDate).format(BillDialogDateFmt) }.getOrDefault(paymentDate),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        // Payment Method selector
                        Text("Payment Method", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PaymentMethods.ALL.forEach { method ->
                                FilterChip(
                                    selected = paymentMethod == method,
                                    onClick = { paymentMethod = method },
                                    label = { Text(method, maxLines = 1) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                        }

                        // Payment Status selector (defaults to Recorded — never assumes Posted)
                        Text("Payment Status", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(PaymentStatuses.RECORDED, PaymentStatuses.PENDING, PaymentStatuses.POSTED).forEach { st ->
                                FilterChip(
                                    selected = initialStatus == st,
                                    onClick = { initialStatus = st },
                                    label = { Text(PaymentStatuses.displayLabel(st), maxLines = 1) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                        }

                        OutlinedTextField(
                            value = refStr,
                            onValueChange = { if (it.length <= 24) refStr = it },
                            label = { Text("Reference Number (optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = notesStr,
                            onValueChange = { if (it.length <= 24) notesStr = it },
                            label = { Text("Notes (optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Duplicate payment warning
                        if (duplicateMatch != null) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(AmberBright.copy(alpha = 0.14f))
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Default.WarningAmber, contentDescription = null, tint = AmberBright, modifier = Modifier.size(16.dp))
                                    Text("Possible duplicate payment detected", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                                Text(
                                    "A similar ${CardWiseEngine.formatMoney(duplicateMatch.amount, duplicateMatch.currency)} payment exists on ${duplicateMatch.paymentDate}.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.clickable { allowDuplicate = !allowDuplicate }
                                ) {
                                    Checkbox(checked = allowDuplicate, onCheckedChange = { allowDuplicate = it })
                                    Text("Confirm this is a separate payment", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }

                        if (parsedAmount != null && card.currentBalance > 0.0 && parsedAmount > card.currentBalance + 0.01) {
                            Text(
                                text = "Heads up: this exceeds the current balance (${CardWiseEngine.formatMoney(card.currentBalance, card.currency)}) and would create a credit.",
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberBright
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.Shield, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(15.dp))
                            Text(
                                "CardWise records payments only — it does not initiate bank transfers.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        errorMsg?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall, color = CrimsonError, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountStr.toDoubleOrNull()
                    if (amt == null || amt <= 0.0) {
                        errorMsg = "Enter a valid payment amount greater than zero."
                        return@Button
                    }
                    if (!showConfirmationStep) {
                        if (duplicateMatch != null && !allowDuplicate) {
                            errorMsg = "Review the duplicate warning above before continuing."
                            return@Button
                        }
                        errorMsg = null
                        showConfirmationStep = true
                    } else {
                        onConfirmSave(
                            card,
                            amt,
                            paymentType,
                            refStr.trim(),
                            paymentDate,
                            paymentMethod,
                            notesStr.trim(),
                            initialStatus
                        )
                    }
                },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("confirm_payment_button")
            ) {
                Text(if (showConfirmationStep) "Confirm & Save" else "Review Payment")
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    if (showConfirmationStep) showConfirmationStep = false else onDismiss()
                },
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text(if (showConfirmationStep) "Back" else "Cancel")
            }
        }
    )

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = isoToUtcMillis(paymentDate))
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { paymentDate = utcMillisToIso(it) }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun ConfirmRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * Dialog to edit payment status (Recorded, Pending, Posted, Reversed), method, reference,
 * or notes, and delete the entry with an explicit confirmation prompt.
 */
@Composable
fun EditPaymentDialog(
    payment: PaymentRecord,
    onDismiss: () -> Unit,
    onSave: (newStatus: String, newType: String, newMethod: String, newRef: String, newNotes: String) -> Unit,
    onDelete: () -> Unit
) {
    val meta = remember(payment.confirmationRef) { PaymentMetadataCodec.decode(payment.confirmationRef) }
    var status by remember(payment.id) { mutableStateOf(meta.status) }
    var type by remember(payment.id) { mutableStateOf(payment.paymentType) }
    var method by remember(payment.id) { mutableStateOf(PaymentMethods.compactCode(meta.method)) }
    var ref by remember(payment.id) { mutableStateOf(meta.reference) }
    var notes by remember(payment.id) { mutableStateOf(meta.notes) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Payment Record?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Remove the ${CardWiseEngine.formatMoney(payment.amount, payment.currency)} payment on ${payment.paymentDate} for ${payment.cardName}? Posted amounts will be restored to the card balance and logged in the audit trail.",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonError),
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("confirm_delete_payment_button")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.padding(horizontal = 20.dp),
        title = { Text("Edit Payment • ${payment.cardName}", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        text = {
            AnimatedModalBody {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "${CardWiseEngine.formatMoney(payment.amount, payment.currency)} • ${payment.paymentDate}",
                        style = MaterialTheme.typography.titleSmall.asFinancialAmount()
                    )
                    Text("Status", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PaymentStatuses.ALL.forEach { st ->
                            FilterChip(
                                selected = status == st,
                                onClick = { status = st },
                                label = { Text(PaymentStatuses.displayLabel(st)) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }
                    Text("Type", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("FULL", "MINIMUM", "PARTIAL", "CUSTOM").forEach { t ->
                            FilterChip(
                                selected = type == t,
                                onClick = { type = t },
                                label = { Text(t.lowercase(Locale.US).replaceFirstChar { it.uppercase(Locale.US) }) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }
                    Text("Method", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PaymentMethods.ALL.forEach { m ->
                            FilterChip(
                                selected = method.equals(m, ignoreCase = true),
                                onClick = { method = m },
                                label = { Text(m) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }
                    OutlinedTextField(
                        value = ref,
                        onValueChange = { if (it.length <= 24) ref = it },
                        label = { Text("Reference Number") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { if (it.length <= 24) notes = it },
                        label = { Text("Notes") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = { showDeleteConfirm = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonError),
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("delete_payment_button")
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Delete Payment Record")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(status, type, method, ref.trim(), notes.trim()) },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("save_edited_payment_button")
            ) {
                Text("Save Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

/**
 * Shows the local audit trail for payment creations, edits, reversals, and deletions.
 */
@Composable
fun PaymentAuditTrailDialog(
    entries: List<PaymentAuditEntry>,
    onDismiss: () -> Unit
) {
    val formatter = remember {
        DateTimeFormatter.ofPattern("MMM d, h:mm a", Locale.getDefault())
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Payment Audit Trail", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            if (entries.isEmpty()) {
                Text(
                    "No payment changes recorded on this device yet. Recording, editing, reversing, or deleting a payment will be logged here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(
                    modifier = Modifier
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    entries.forEachIndexed { idx, entry ->
                        val timeText = remember(entry.timestampMillis) {
                            Instant.ofEpochMilli(entry.timestampMillis)
                                .atZone(ZoneId.systemDefault())
                                .format(formatter)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(entry.action.replace("_", " "), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                Text(timeText, style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(entry.cardName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            Text(entry.details, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (idx < entries.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Done") }
        }
    )
}

/**
 * Configure reminder time and individual per-card notification toggles.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderSettingsDialog(
    cards: List<CreditCard>,
    initialHour: Int,
    initialMinute: Int,
    initialDisabledCardIds: Set<String>,
    initialCustomAlertDates: Map<String, String> = emptyMap(),
    onDismiss: () -> Unit,
    onApply: (
        hour: Int,
        minute: Int,
        disabledCardIds: Set<String>,
        customAlertDates: Map<String, String>
    ) -> Unit
) {
    var selectedHour by remember { mutableStateOf(initialHour) }
    var selectedMinute by remember { mutableStateOf(initialMinute) }
    var disabledIds by remember { mutableStateOf(initialDisabledCardIds) }
    var customAlertDates by remember { mutableStateOf(initialCustomAlertDates) }
    var pickingDateForCard by remember { mutableStateOf<CreditCard?>(null) }

    val presets = remember {
        listOf(
            8 to 0,
            9 to 0,
            12 to 0,
            18 to 0,
            20 to 0
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.padding(horizontal = 20.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Payment Alert Settings", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Reminder Time (${ZoneId.systemDefault().id})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.forEach { (h, m) ->
                        val active = selectedHour == h && selectedMinute == m
                        FilterChip(
                            selected = active,
                            onClick = {
                                selectedHour = h
                                selectedMinute = m
                            },
                            label = { Text(PaymentPreferencesAndAuditStore.formatReminderTime(h, m)) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                Text(
                    "Card Alert Dates",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    "Pick a custom alert date for each card, or leave blank to alert automatically before its due date.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (cards.isEmpty()) {
                    Text("No cards added yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    cards.forEachIndexed { idx, card ->
                        val enabled = card.id !in disabledIds
                        val customIso = customAlertDates[card.id]
                        val customLabel = customIso?.let { iso ->
                            runCatching { LocalDate.parse(iso).format(BillDialogDateFmt) }.getOrDefault(iso)
                        }
                        val dueLabel = remember(card.paymentDueDate, card.paymentDueDay) {
                            BillsAndPaymentsEngine.resolveEffectiveDueDateLabel(card)
                        }

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        disabledIds = if (enabled) disabledIds + card.id else disabledIds - card.id
                                    },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = card.cardName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = dueLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = enabled,
                                    onCheckedChange = { checked ->
                                        disabledIds = if (checked) disabledIds - card.id else disabledIds + card.id
                                    }
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (customLabel != null) {
                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                            } else {
                                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                            }
                                        )
                                        .clickable(enabled = enabled) { pickingDateForCard = card }
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                        .testTag("custom_alert_date_${card.id}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        Icons.Default.CalendarMonth,
                                        contentDescription = "Choose alert date for ${card.cardName}",
                                        tint = if (customLabel != null && enabled) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (customLabel != null) "Alert: $customLabel" else "Set custom alert date",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (customLabel != null) FontWeight.SemiBold else FontWeight.Medium,
                                        color = when {
                                            !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                            customLabel != null -> MaterialTheme.colorScheme.onPrimaryContainer
                                            else -> MaterialTheme.colorScheme.onSurface
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (customLabel != null) {
                                    IconButton(
                                        onClick = { customAlertDates = customAlertDates - card.id },
                                        modifier = Modifier.minimumInteractiveComponentSize().testTag("clear_alert_date_${card.id}")
                                    ) {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = "Clear custom alert date for ${card.cardName}",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (idx < cards.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f))
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onApply(selectedHour, selectedMinute, disabledIds, customAlertDates) },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("save_reminder_settings_button")
            ) {
                Text("Save Alerts")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )

    pickingDateForCard?.let { card ->
        val seedIso = customAlertDates[card.id]
            ?: card.paymentDueDate.takeIf { BillsAndPaymentsEngine.parseLocalDate(it) != null }
            ?: CardWiseEngine.todayIso()
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = isoToUtcMillis(seedIso))
        DatePickerDialog(
            onDismissRequest = { pickingDateForCard = null },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        val chosenIso = utcMillisToIso(millis)
                        customAlertDates = customAlertDates + (card.id to chosenIso)
                        disabledIds = disabledIds - card.id
                    }
                    pickingDateForCard = null
                }) {
                    Text("Set Date")
                }
            },
            dismissButton = {
                TextButton(onClick = { pickingDateForCard = null }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}
