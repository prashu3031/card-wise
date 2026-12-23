package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.ai.ExtractedReceiptDraft
import com.example.domain.CardWiseEngine
import com.example.domain.CountryCurrencyCatalog
import com.example.model.CardCategories
import com.example.model.CardTransaction
import com.example.model.CardTransactionTypes
import com.example.model.CreditCard
import com.example.ui.theme.AmberBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GlassMaterialTier
import com.example.ui.theme.LocalCardWiseVisualStyle
import com.example.ui.theme.asFinancialAmount
import com.example.ui.theme.livelyCardSurface
import com.example.ui.theme.livelyInnerGlassSurface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

enum class ExpenseEntryMode {
    PURCHASE,
    OTHER
}

private val QuickAddOtherTypes = listOf(
    "REFUND",
    "CASHBACK_REWARD_CREDIT",
    "ANNUAL_FEE",
    "INTEREST_CHARGE",
    "LATE_PAYMENT_FEE",
    "FOREIGN_TRANSACTION_FEE",
    "ADJUSTMENT",
    "REVERSAL",
    "BALANCE_TRANSFER",
    "CASH_ADVANCE"
)

private val QuickAddCurrencies = listOf("USD", "INR", "GBP", "EUR", "CAD", "AUD", "JPY", "SGD", "AED", "CHF")

private val QuickAddPaymentMethods = listOf(
    "Bank Transfer / ACH",
    "Auto-Pay",
    "Debit Card",
    "Check",
    "Other"
)

private val DisplayDateFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)

private fun formatDisplayIsoDate(isoDate: String): String =
    runCatching { LocalDate.parse(isoDate).format(DisplayDateFormatter) }.getOrDefault(isoDate)

private fun isoDateToUtcMillis(isoDate: String): Long? =
    runCatching { LocalDate.parse(isoDate).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() }.getOrNull()

private fun utcMillisToIsoDate(millis: Long): String =
    Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toString()

private fun createTempReceiptCameraUri(context: Context): Uri {
    val dir = File(context.cacheDir, "camera_captures").apply { mkdirs() }
    val file = File(dir, "receipt_${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}

private suspend fun decodeScaledBitmap(context: Context, uri: Uri, maxSide: Int = 1400): Bitmap? =
    withContext(Dispatchers.IO) {
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
            var sample = 1
            while ((bounds.outWidth / sample) > maxSide || (bounds.outHeight / sample) > maxSide) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        }.getOrNull()
    }

private suspend fun persistReceiptLocally(context: Context, uri: Uri): String? =
    withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = decodeScaledBitmap(context, uri, maxSide = 1600) ?: return@runCatching null
            val dir = File(context.filesDir, "receipt_attachments").apply { mkdirs() }
            val outFile = File(dir, "rcpt_${UUID.randomUUID().toString().take(8)}.jpg")
            FileOutputStream(outFile).use { stream ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 82, stream)
            }
            bitmap.recycle()
            outFile.name
        }.getOrNull()
    }

private fun friendlyCategoryLabel(raw: String): String =
    raw.split("_").joinToString(" ") { part ->
        part.lowercase(Locale.US).replaceFirstChar { it.uppercase(Locale.US) }
    }

/**
 * Dedicated Quick Add Expense / Other Transaction entry bottom sheet.
 * Supports prominent amount entry, currency, active-card auto-selection, category picker,
 * Material date picker, notes, optional receipt photo attachment (with optional AI autofill),
 * strict validation, and duplicate submission protection.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickAddExpenseSheet(
    mode: ExpenseEntryMode,
    cards: List<CreditCard>,
    activeCardId: String?,
    defaultCurrency: String,
    isDemoMode: Boolean,
    initialDraft: ExtractedReceiptDraft? = null,
    initialReceiptUri: Uri? = null,
    onScanReceiptBitmap: suspend (Bitmap) -> Result<ExtractedReceiptDraft>,
    onSaveTransaction: (CardTransaction) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val style = LocalCardWiseVisualStyle.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val matchedDraftCard = remember(cards, activeCardId, initialDraft?.cardLastFour) {
        val lastFour = initialDraft?.cardLastFour
        when {
            !lastFour.isNullOrBlank() -> cards.firstOrNull { it.lastFourDigits == lastFour }
            !activeCardId.isNullOrBlank() -> cards.firstOrNull { it.id == activeCardId }
            else -> null
        } ?: cards.firstOrNull()
    }

    var selectedCardId by remember(matchedDraftCard?.id) { mutableStateOf(matchedDraftCard?.id.orEmpty()) }
    val selectedCard = remember(cards, selectedCardId) { cards.firstOrNull { it.id == selectedCardId } }

    var transactionType by remember(mode) {
        mutableStateOf(if (mode == ExpenseEntryMode.PURCHASE) "PURCHASE" else "REFUND")
    }
    var amountStr by remember(initialDraft) {
        mutableStateOf(initialDraft?.amount?.let { String.format(Locale.US, "%.2f", it) }.orEmpty())
    }
    var currency by remember(selectedCard?.currency, defaultCurrency, initialDraft?.currency) {
        mutableStateOf(
            initialDraft?.currency?.takeIf { it.length == 3 }
                ?: selectedCard?.currency?.takeIf { it.length == 3 }
                ?: defaultCurrency.ifBlank { "USD" }
        )
    }
    var showCurrencyMenu by remember { mutableStateOf(false) }

    var merchant by remember(initialDraft) { mutableStateOf(initialDraft?.merchant.orEmpty()) }
    var category by remember(initialDraft) {
        val defaultCategory = if ("RESTAURANTS_DINING" in CardCategories.ALL) "RESTAURANTS_DINING" else "OTHER"
        mutableStateOf(initialDraft?.category?.takeIf { it in CardCategories.ALL } ?: defaultCategory)
    }
    var showCategoryMenu by remember { mutableStateOf(false) }

    var txDate by remember(initialDraft) {
        mutableStateOf(
            initialDraft?.transactionDate?.takeIf { it.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$")) }
                ?: CardWiseEngine.todayIso()
        )
    }
    var showDatePicker by remember { mutableStateOf(false) }

    var notes by remember(initialDraft) { mutableStateOf(initialDraft?.notes.orEmpty()) }
    var isBusinessExpense by remember { mutableStateOf(false) }
    var receiptUri by remember(initialReceiptUri) { mutableStateOf(initialReceiptUri) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    var isScanningReceipt by remember { mutableStateOf(false) }
    var scanNotice by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    val receiptPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            receiptUri = uri
            scanNotice = null
        }
    }

    val receiptCameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { captured ->
        if (captured && pendingCameraUri != null) {
            receiptUri = pendingCameraUri
            scanNotice = null
        }
        pendingCameraUri = null
    }

    val sheetContainerColor = when {
        style.isDark -> Color(0xFF141B26).copy(alpha = 0.98f)
        style.isLiquidGlass -> Color(0xFFF3F8FF).copy(alpha = 0.98f)
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }

    val runAiScanOnAttachedReceipt: () -> Unit = {
        val currentUri = receiptUri
        if (currentUri != null && !isScanningReceipt) {
            isScanningReceipt = true
            scanNotice = null
            scope.launch {
                val bmp = decodeScaledBitmap(context, currentUri)
                if (bmp == null) {
                    isScanningReceipt = false
                    scanNotice = "Could not read receipt photo."
                    return@launch
                }
                val result = onScanReceiptBitmap(bmp)
                bmp.recycle()
                isScanningReceipt = false
                result.onSuccess { draft ->
                    if (draft.merchant.isNotBlank()) merchant = draft.merchant
                    if (draft.amount != null && draft.amount > 0.0) {
                        amountStr = String.format(Locale.US, "%.2f", draft.amount)
                    }
                    if (draft.currency.length == 3) currency = draft.currency
                    if (draft.transactionDate.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$"))) {
                        txDate = draft.transactionDate
                    }
                    if (draft.category in CardCategories.ALL) category = draft.category
                    if (draft.notes.isNotBlank() && notes.isBlank()) notes = draft.notes
                    draft.cardLastFour?.let { digits ->
                        cards.firstOrNull { it.lastFourDigits == digits }?.let { selectedCardId = it.id }
                    }
                    scanNotice = "Receipt details extracted — review before saving."
                }.onFailure { err ->
                    scanNotice = err.localizedMessage ?: "Couldn't extract receipt details. Please enter manually."
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = sheetContainerColor,
        contentColor = MaterialTheme.colorScheme.onSurface,
        scrimColor = Color(0xFF0A192F).copy(alpha = if (style.isDark) 0.62f else 0.44f),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 4.dp)
                    .size(width = 40.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 6.dp, bottom = 24.dp)
                .testTag(if (mode == ExpenseEntryMode.PURCHASE) "add_expense_sheet" else "other_transaction_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (mode == ExpenseEntryMode.PURCHASE) "Add Expense" else "Other Transaction",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (mode == ExpenseEntryMode.PURCHASE) {
                            "Record a new credit card purchase"
                        } else {
                            "Record refunds, credits, fees or adjustments"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    enabled = !isSubmitting,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("close_expense_sheet_button")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }

            // Transaction Type Selector (only for Other Transaction mode)
            if (mode == ExpenseEntryMode.OTHER) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Transaction Type",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickAddOtherTypes.forEach { type ->
                            FilterChip(
                                selected = transactionType == type,
                                onClick = { transactionType = type },
                                label = { Text(CardTransactionTypes.displayLabel(type), maxLines = 1) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }
                }
            }

            // Prominent Amount & Currency Input Card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .livelyCardSurface(shape = RoundedCornerShape(20.dp), borderWidth = 1.dp)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box {
                    val currencySymbol = remember(currency) { CountryCurrencyCatalog.findCurrency(currency).symbol }
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                            .clickable { showCurrencyMenu = true }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "$currencySymbol $currency",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "Choose currency",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = showCurrencyMenu,
                        onDismissRequest = { showCurrencyMenu = false }
                    ) {
                        QuickAddCurrencies.forEach { code ->
                            val sym = CountryCurrencyCatalog.findCurrency(code).symbol
                            DropdownMenuItem(
                                text = { Text("$sym  $code") },
                                onClick = {
                                    currency = code
                                    showCurrencyMenu = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = amountStr,
                    onValueChange = { raw ->
                        val cleaned = raw.filter { it.isDigit() || it == '.' }
                        if (cleaned.count { it == '.' } <= 1) {
                            amountStr = cleaned
                            errorMessage = null
                        }
                    },
                    placeholder = {
                        Text(
                            text = "0.00",
                            style = MaterialTheme.typography.headlineSmall.asFinancialAmount(fontSize = 26.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                        )
                    },
                    textStyle = MaterialTheme.typography.headlineSmall.asFinancialAmount(fontSize = 26.sp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("expense_amount_input")
                )
            }

            // Merchant Name
            OutlinedTextField(
                value = merchant,
                onValueChange = { merchant = it; errorMessage = null },
                label = {
                    Text(
                        if (mode == ExpenseEntryMode.PURCHASE) "Merchant Name *" else "Merchant / Description *"
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expense_merchant_input")
            )

            // Credit Card Selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Credit Card",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (cards.isEmpty()) {
                    Text(
                        text = "No cards added yet — transaction will be saved as unlinked.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        cards.forEach { card ->
                            val isSel = card.id == selectedCardId
                            FilterChip(
                                selected = isSel,
                                onClick = {
                                    selectedCardId = card.id
                                    if (initialDraft?.currency.isNullOrBlank()) {
                                        currency = card.currency.ifBlank { currency }
                                    }
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.CreditCard,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = {
                                    val digits = card.lastFourDigits.takeLast(4).ifBlank { "CARD" }
                                    Text("${card.cardName} ••$digits", maxLines = 1)
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("expense_card_chip_${card.id}")
                            )
                        }
                    }
                }
            }

            // Category & Date Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Category picker
                Box(modifier = Modifier.weight(1f)) {
                    val catInteraction = remember { MutableInteractionSource() }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (style.isDark) 0.45f else 0.55f))
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                                RoundedCornerShape(14.dp)
                            )
                            .clickable(
                                interactionSource = catInteraction,
                                indication = LocalIndication.current,
                                onClick = { showCategoryMenu = true }
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("expense_category_picker"),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "Category",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CategoryIconBadge(category = category, size = 24.dp)
                            Text(
                                text = friendlyCategoryLabel(category),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = showCategoryMenu,
                        onDismissRequest = { showCategoryMenu = false }
                    ) {
                        CardCategories.ALL.forEach { cat ->
                            DropdownMenuItem(
                                leadingIcon = { CategoryIconBadge(category = cat, size = 28.dp) },
                                text = { Text(friendlyCategoryLabel(cat)) },
                                onClick = {
                                    category = cat
                                    showCategoryMenu = false
                                }
                            )
                        }
                    }
                }

                // Date picker
                val dateInteraction = remember { MutableInteractionSource() }
                Column(
                    modifier = Modifier
                        .weight(0.85f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (style.isDark) 0.45f else 0.55f))
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                            RoundedCornerShape(14.dp)
                        )
                        .clickable(
                            interactionSource = dateInteraction,
                            indication = LocalIndication.current,
                            onClick = { showDatePicker = true }
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("expense_date_picker"),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "Date",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = "Select transaction date",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = formatDisplayIsoDate(txDate),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Optional Notes
            OutlinedTextField(
                value = notes,
                onValueChange = { if (it.length <= 500) notes = it },
                label = { Text("Description / Notes (Optional)") },
                minLines = 1,
                maxLines = 3,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expense_notes_input")
            )

            // Optional Receipt Attachment + On-Demand AI Autofill
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (style.isDark) 0.35f else 0.45f))
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                        RoundedCornerShape(16.dp)
                    )
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Receipt Attachment (Optional)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (receiptUri != null) {
                        TextButton(
                            onClick = { receiptUri = null; scanNotice = null },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text("Remove")
                        }
                    }
                }

                if (receiptUri == null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val camUri = createTempReceiptCameraUri(context)
                                pendingCameraUri = camUri
                                receiptCameraLauncher.launch(camUri)
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Camera", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                receiptPhotoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Photo", maxLines = 1)
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AsyncImage(
                            model = receiptUri,
                            contentDescription = "Attached receipt preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Receipt attached privately on device",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                            OutlinedButton(
                                onClick = runAiScanOnAttachedReceipt,
                                enabled = !isScanningReceipt,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                if (isScanningReceipt) {
                                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Scanning…", maxLines = 1)
                                } else {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Scan Details", maxLines = 1)
                                }
                            }
                        }
                    }
                }

                scanNotice?.let { notice ->
                    Text(
                        text = notice,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (notice.startsWith("Receipt details")) EmeraldPrimary else AmberBright
                    )
                }
            }

            // Business Expense toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { isBusinessExpense = !isBusinessExpense }
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Mark as Business Expense",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Switch(
                    checked = isBusinessExpense,
                    onCheckedChange = { isBusinessExpense = it }
                )
            }

            // Validation error
            errorMessage?.let { err ->
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.testTag("expense_validation_error")
                )
            }

            // Primary Save Button
            Button(
                onClick = {
                    if (isSubmitting) return@Button
                    val amount = amountStr.toDoubleOrNull()
                    when {
                        amount == null || amount <= 0.0 -> {
                            errorMessage = "Enter a valid amount greater than zero."
                            return@Button
                        }
                        merchant.trim().isEmpty() -> {
                            errorMessage = "Enter a merchant name or description."
                            return@Button
                        }
                        !txDate.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$")) -> {
                            errorMessage = "Select a valid transaction date."
                            return@Button
                        }
                    }
                    isSubmitting = true
                    errorMessage = null
                    scope.launch {
                        val attachedFileName = receiptUri?.let { persistReceiptLocally(context, it) }
                        val finalNotes = buildString {
                            append(notes.trim())
                            if (attachedFileName != null) {
                                if (isNotEmpty()) append(" ")
                                append("[Receipt: $attachedFileName]")
                            }
                        }.take(500)
                        val cleanMerchant = merchant.trim().take(120)
                        val card = selectedCard
                        val tx = CardTransaction(
                            cardId = card?.id ?: "manual",
                            cardName = card?.cardName ?: "Unlinked Card",
                            bankName = card?.bankName.orEmpty(),
                            lastFourDigits = card?.lastFourDigits.orEmpty(),
                            merchant = cleanMerchant,
                            originalDescription = cleanMerchant,
                            amount = amount,
                            currency = currency,
                            category = category,
                            transactionDate = txDate,
                            postingDate = txDate,
                            transactionType = if (mode == ExpenseEntryMode.PURCHASE) "PURCHASE" else transactionType,
                            notes = finalNotes,
                            businessExpense = isBusinessExpense,
                            reviewed = true,
                            pendingStatus = "POSTED",
                            dataSource = if (isDemoMode) "DEMO" else "MANUAL"
                        )
                        onSaveTransaction(tx)
                        onDismiss()
                    }
                },
                enabled = !isSubmitting,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_expense_button")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Saving…")
                } else {
                    Text(
                        text = if (mode == ExpenseEntryMode.PURCHASE) "Save Expense" else "Save Transaction",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = isoDateToUtcMillis(txDate)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { txDate = utcMillisToIsoDate(it) }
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

/**
 * Dedicated Quick Add Payment bottom sheet.
 * Updates payment history and card balance without treating payments as purchase expenses.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickAddPaymentSheet(
    cards: List<CreditCard>,
    activeCardId: String?,
    onRecordPayment: (
        card: CreditCard,
        amount: Double,
        paymentType: String,
        confirmationRef: String,
        paymentDate: String,
        paymentMethod: String,
        notes: String
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val style = LocalCardWiseVisualStyle.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val initialCard = remember(cards, activeCardId) {
        cards.firstOrNull { it.id == activeCardId } ?: cards.firstOrNull()
    }
    var selectedCardId by remember(initialCard?.id) { mutableStateOf(initialCard?.id.orEmpty()) }
    val selectedCard = remember(cards, selectedCardId) { cards.firstOrNull { it.id == selectedCardId } }

    var paymentType by remember { mutableStateOf("FULL") }
    var amountStr by remember(selectedCard?.id) {
        val defaultAmt = selectedCard?.let {
            if (it.statementBalance > 0.0) it.statementBalance else it.currentBalance
        } ?: 0.0
        mutableStateOf(if (defaultAmt > 0.0) String.format(Locale.US, "%.2f", defaultAmt) else "")
    }
    var paymentDate by remember { mutableStateOf(CardWiseEngine.todayIso()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var paymentMethod by remember { mutableStateOf(QuickAddPaymentMethods.first()) }
    var notes by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    val sheetContainerColor = when {
        style.isDark -> Color(0xFF141B26).copy(alpha = 0.98f)
        style.isLiquidGlass -> Color(0xFFF3F8FF).copy(alpha = 0.98f)
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }

    ModalBottomSheet(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = sheetContainerColor,
        contentColor = MaterialTheme.colorScheme.onSurface,
        scrimColor = Color(0xFF0A192F).copy(alpha = if (style.isDark) 0.62f else 0.44f),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 4.dp)
                    .size(width = 40.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 6.dp, bottom = 24.dp)
                .testTag("add_payment_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Add Payment", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Record a payment made toward a credit card",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    enabled = !isSubmitting,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("close_payment_sheet_button")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }

            if (cards.isEmpty()) {
                Text(
                    text = "Add a credit card first before recording a payment.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Done")
                }
            } else {
                // Card selector
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Credit Card",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        cards.forEach { card ->
                            FilterChip(
                                selected = card.id == selectedCardId,
                                onClick = {
                                    selectedCardId = card.id
                                    val defaultAmt = when (paymentType) {
                                        "MINIMUM" -> card.minimumPaymentDue
                                        "PARTIAL" -> (card.statementBalance.takeIf { it > 0.0 } ?: card.currentBalance) / 2.0
                                        else -> card.statementBalance.takeIf { it > 0.0 } ?: card.currentBalance
                                    }
                                    amountStr = if (defaultAmt > 0.0) String.format(Locale.US, "%.2f", defaultAmt) else ""
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.CreditCard, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text("${card.cardName} ••${card.lastFourDigits.takeLast(4)}", maxLines = 1) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }
                    selectedCard?.let { card ->
                        Text(
                            text = "Current balance: ${CardWiseEngine.formatMoney(card.currentBalance, card.currency)}  •  Statement: ${CardWiseEngine.formatMoney(card.statementBalance, card.currency)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Quick Payment Type Pills
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("FULL" to "Full Statement", "MINIMUM" to "Minimum Due", "PARTIAL" to "Partial").forEach { (type, label) ->
                        FilterChip(
                            selected = paymentType == type,
                            onClick = {
                                paymentType = type
                                selectedCard?.let { card ->
                                    val nextAmt = when (type) {
                                        "MINIMUM" -> card.minimumPaymentDue
                                        "PARTIAL" -> (card.statementBalance.takeIf { it > 0.0 } ?: card.currentBalance) / 2.0
                                        else -> card.statementBalance.takeIf { it > 0.0 } ?: card.currentBalance
                                    }
                                    amountStr = if (nextAmt > 0.0) String.format(Locale.US, "%.2f", nextAmt) else ""
                                }
                            },
                            label = { Text(label, maxLines = 1) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }

                // Amount Input
                val cardCurrency = selectedCard?.currency ?: "USD"
                val symbol = remember(cardCurrency) { CountryCurrencyCatalog.findCurrency(cardCurrency).symbol }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .livelyCardSurface(shape = RoundedCornerShape(20.dp), borderWidth = 1.dp)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "$symbol $cardCurrency",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldPrimary
                    )
                    OutlinedTextField(
                        value = amountStr,
                        onValueChange = { raw ->
                            val cleaned = raw.filter { it.isDigit() || it == '.' }
                            if (cleaned.count { it == '.' } <= 1) {
                                amountStr = cleaned
                                errorMessage = null
                            }
                        },
                        placeholder = {
                            Text(
                                "0.00",
                                style = MaterialTheme.typography.headlineSmall.asFinancialAmount(fontSize = 26.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                            )
                        },
                        textStyle = MaterialTheme.typography.headlineSmall.asFinancialAmount(fontSize = 26.sp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("quick_payment_amount_input")
                    )
                }

                // Payment Date
                val dateInteraction = remember { MutableInteractionSource() }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (style.isDark) 0.45f else 0.55f))
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                            RoundedCornerShape(14.dp)
                        )
                        .clickable(
                            interactionSource = dateInteraction,
                            indication = LocalIndication.current,
                            onClick = { showDatePicker = true }
                        )
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                        .testTag("quick_payment_date_picker"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarMonth,
                        contentDescription = "Select payment date",
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Payment Date", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(formatDisplayIsoDate(paymentDate), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    }
                }

                // Payment Method
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Payment Method",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickAddPaymentMethods.forEach { method ->
                            FilterChip(
                                selected = paymentMethod == method,
                                onClick = { paymentMethod = method },
                                label = { Text(method, maxLines = 1) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }
                }

                // Optional notes / confirmation ref
                OutlinedTextField(
                    value = notes,
                    onValueChange = { if (it.length <= 120) notes = it },
                    label = { Text("Notes or Confirmation Ref (Optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("quick_payment_notes_input")
                )

                // Reassurance notice
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(EmeraldPrimary.copy(alpha = 0.10f))
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Updates payment history and card balance only — never counted as spending.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                errorMessage?.let { err ->
                    Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
                }

                Button(
                    onClick = {
                        if (isSubmitting) return@Button
                        val card = selectedCard
                        val amt = amountStr.toDoubleOrNull()
                        if (card == null) {
                            errorMessage = "Select a credit card."
                            return@Button
                        }
                        if (amt == null || amt <= 0.0) {
                            errorMessage = "Enter a valid positive payment amount."
                            return@Button
                        }
                        isSubmitting = true
                        onRecordPayment(card, amt, paymentType, "", paymentDate, paymentMethod, notes.trim())
                        onDismiss()
                    },
                    enabled = !isSubmitting,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("quick_save_payment_button")
                ) {
                    Text("Save Payment", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = isoDateToUtcMillis(paymentDate))
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { paymentDate = utcMillisToIsoDate(it) }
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

/**
 * Receipt capture/upload sheet powered by Gemini multimodal AI via CardWiseViewModel.
 * Extracts merchant, total, date, currency, category, and last 4 card digits, then forwards
 * directly into [QuickAddExpenseSheet] so the user reviews & edits before saving.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanReceiptChooserSheet(
    onScanReceiptBitmap: suspend (Bitmap) -> Result<ExtractedReceiptDraft>,
    onExtracted: (ExtractedReceiptDraft?, Uri) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val style = LocalCardWiseVisualStyle.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var isScanning by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val startScan: (Uri) -> Unit = { uri ->
        selectedUri = uri
        isScanning = true
        errorText = null
        scope.launch {
            val bmp = decodeScaledBitmap(context, uri)
            if (bmp == null) {
                isScanning = false
                errorText = "Unable to read the selected image. Try another photo or enter details manually."
                return@launch
            }
            val result = onScanReceiptBitmap(bmp)
            bmp.recycle()
            isScanning = false
            result.onSuccess { draft ->
                onExtracted(draft, uri)
            }.onFailure { err ->
                errorText = err.localizedMessage ?: "Couldn't extract receipt details right now."
            }
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) startScan(uri)
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { captured ->
        val uri = pendingCameraUri
        pendingCameraUri = null
        if (captured && uri != null) startScan(uri)
    }

    val sheetContainerColor = when {
        style.isDark -> Color(0xFF141B26).copy(alpha = 0.98f)
        style.isLiquidGlass -> Color(0xFFF3F8FF).copy(alpha = 0.98f)
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }

    ModalBottomSheet(
        onDismissRequest = { if (!isScanning) onDismiss() },
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = sheetContainerColor,
        contentColor = MaterialTheme.colorScheme.onSurface,
        scrimColor = Color(0xFF0A192F).copy(alpha = if (style.isDark) 0.62f else 0.44f),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 4.dp)
                    .size(width = 40.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 6.dp, bottom = 26.dp)
                .testTag("scan_receipt_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Scan Receipt", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Capture or choose a receipt photo to extract details automatically",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    enabled = !isScanning,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }

            if (isScanning && selectedUri != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .livelyCardSurface(shape = RoundedCornerShape(20.dp), borderWidth = 1.dp)
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AsyncImage(
                        model = selectedUri,
                        contentDescription = "Scanning receipt",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(width = 140.dp, height = 160.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
                    Text(
                        text = "Extracting merchant, amount & date…",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(116.dp)
                            .livelyCardSurface(shape = RoundedCornerShape(20.dp), borderWidth = 1.dp)
                            .clickable {
                                val camUri = createTempReceiptCameraUri(context)
                                pendingCameraUri = camUri
                                cameraLauncher.launch(camUri)
                            }
                            .padding(14.dp)
                            .testTag("scan_receipt_camera_button"),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .livelyInnerGlassSurface(
                                    shape = RoundedCornerShape(14.dp),
                                    tintColor = AmberBright.copy(alpha = 0.20f),
                                    accentColor = AmberBright,
                                    tier = GlassMaterialTier.CLEAR_GLASS
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.CameraAlt, contentDescription = null, tint = AmberBright)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("Take Photo", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(116.dp)
                            .livelyCardSurface(shape = RoundedCornerShape(20.dp), borderWidth = 1.dp)
                            .clickable {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                            .padding(14.dp)
                            .testTag("scan_receipt_gallery_button"),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .livelyInnerGlassSurface(
                                    shape = RoundedCornerShape(14.dp),
                                    tintColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    tier = GlassMaterialTier.CLEAR_GLASS
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("Choose Photo", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }

            errorText?.let { err ->
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    selectedUri?.let { uri ->
                        Button(
                            onClick = { onExtracted(null, uri) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Enter Details Manually with Receipt")
                        }
                    }
                }
            }
        }
    }
}
