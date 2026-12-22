package com.example.data

import com.example.domain.CardWiseEngine
import com.example.domain.CountryCurrencyCatalog
import com.example.domain.ExpenseIntelligenceEngine
import com.example.domain.GlobalBankCatalog
import com.example.model.CardTransaction
import com.example.model.CardTransactionTypes
import com.example.model.ExtractedStatementDraft
import com.example.model.ExtractedTransactionDraft
import com.example.model.MerchantRule
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.ByteArrayInputStream
import java.io.StringReader
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.zip.ZipInputStream
import kotlin.math.abs

object StatementFileParser {

    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun detectFileFormat(fileName: String, mimeType: String, bytes: ByteArray): String {
        val lowerName = fileName.lowercase(Locale.US)
        val lowerMime = mimeType.lowercase(Locale.US)
        return when {
            lowerMime.contains("pdf") || lowerName.endsWith(".pdf") ||
                (bytes.size >= 4 && bytes.copyOfRange(0, 4).decodeToString() == "%PDF") -> "PDF"
            lowerName.endsWith(".xlsx") || lowerName.endsWith(".xlsm") ||
                lowerMime.contains("spreadsheetml") ||
                (bytes.size >= 2 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte()) -> "EXCEL"
            lowerName.endsWith(".xls") || lowerMime.contains("ms-excel") -> "EXCEL"
            lowerName.endsWith(".ofx") || lowerName.endsWith(".qfx") ||
                lowerMime.contains("ofx") -> "OFX"
            lowerName.endsWith(".csv") || lowerName.endsWith(".tsv") ||
                lowerMime.contains("csv") || lowerMime.contains("comma-separated") -> "CSV"
            else -> "TEXT"
        }
    }

    fun parseStructuredTabularStatement(
        fileName: String,
        mimeType: String,
        fileBytes: ByteArray,
        existingTransactions: List<CardTransaction>,
        merchantRules: List<MerchantRule>,
        defaultCountryCode: String = "US",
        defaultCurrency: String = "USD"
    ): ExtractedStatementDraft? {
        val format = detectFileFormat(fileName, mimeType, fileBytes)
        val fileHash = sha256Hex(fileBytes)
        val rows: List<List<String>> = when (format) {
            "EXCEL" -> parseXlsxRows(fileBytes)
            "CSV" -> parseDelimitedRows(fileBytes.decodeToString())
            "OFX" -> return parseOfxStatement(
                fileName = fileName,
                fileHash = fileHash,
                content = fileBytes.decodeToString(),
                existingTransactions = existingTransactions,
                merchantRules = merchantRules,
                defaultCountryCode = defaultCountryCode,
                defaultCurrency = defaultCurrency
            )
            "TEXT" -> parseDelimitedRows(fileBytes.decodeToString())
            else -> return null
        }

        if (rows.isEmpty()) return null

        val headerIndex = rows.indexOfFirst { row ->
            val joined = row.joinToString(" ").lowercase(Locale.US)
            ("date" in joined || "datum" in joined || "fecha" in joined) && (
                "description" in joined ||
                    "merchant" in joined ||
                    "payee" in joined ||
                    "narration" in joined ||
                    "particulars" in joined ||
                    "amount" in joined ||
                    "debit" in joined ||
                    "credit" in joined
                )
        }

        val dataRows = if (headerIndex >= 0) rows.drop(headerIndex + 1) else rows
        val headers = if (headerIndex >= 0) rows[headerIndex].map { it.trim().lowercase(Locale.US) } else emptyList()

        val txDateIdx = findColumn(headers, listOf("transaction date", "trans. date", "trans date", "txn date", "date", "datum", "fecha")) ?: 0
        val postDateIdx = findColumn(headers, listOf("post date", "posting date", "posted date", "value date"))
        val descIdx = findColumn(headers, listOf("description", "merchant", "payee", "narration", "particulars", "details", "name")) ?: 1
        val amountIdx = findColumn(headers, listOf("amount", "transaction amount", "billing amount", "amt"))
        val debitIdx = findColumn(headers, listOf("debit", "charge", "withdrawal", "dr"))
        val creditIdx = findColumn(headers, listOf("credit", "payment", "deposit", "cr"))
        val catIdx = findColumn(headers, listOf("category", "expense category"))
        val typeIdx = findColumn(headers, listOf("type", "transaction type", "dr/cr"))
        val currencyIdx = findColumn(headers, listOf("currency", "curr", "billing currency", "ccy"))
        val origAmountIdx = findColumn(headers, listOf("original amount", "foreign amount", "orig amount", "orig amt"))
        val origCurrIdx = findColumn(headers, listOf("original currency", "foreign currency", "orig currency", "orig ccy"))
        val fxFeeIdx = findColumn(headers, listOf("fx fee", "foreign fee", "foreign transaction fee", "markup"))
        val countryIdx = findColumn(headers, listOf("country", "merchant country"))

        val headerBlob = rows.take(6).flatten().joinToString(" ")
        val inferredBank = inferBankFromContent(fileName, headerBlob)
        val bankSpec = inferredBank?.let { GlobalBankCatalog.resolveByName(it) }
        val inferredCountry = bankSpec?.countryCode?.takeIf { it != "GLOBAL" }
            ?: inferCountryFromContent(fileName, headerBlob)
            ?: CountryCurrencyCatalog.normalizeCountryCode(defaultCountryCode)
        val inferredStatementCurrency = inferCurrencyFromText(
            text = "$fileName $headerBlob",
            fallback = bankSpec?.defaultCurrencyCode ?: CountryCurrencyCatalog.findCountry(inferredCountry).defaultCurrencyCode.ifBlank { defaultCurrency }
        )

        val preferDayFirst = detectDayFirstDateOrder(
            samples = dataRows.mapNotNull { it.getOrNull(txDateIdx) },
            countryCode = inferredCountry
        )

        val drafts = mutableListOf<ExtractedTransactionDraft>()

        for (cols in dataRows) {
            if (cols.all { it.isBlank() }) continue
            val rawDate = cols.getOrNull(txDateIdx).orEmpty().trim()
            val normalizedDate = normalizeDateToIso(rawDate, preferDayFirst = preferDayFirst) ?: continue
            val rawPostDate = postDateIdx?.let { cols.getOrNull(it)?.trim() }
            val postingDate = normalizeDateToIso(rawPostDate, preferDayFirst = preferDayFirst) ?: normalizedDate

            val rawDesc = cols.getOrNull(descIdx).orEmpty().trim()
            if (rawDesc.isBlank()) continue

            val rawAmountCell = amountIdx?.let { cols.getOrNull(it) }
            val rawDebitCell = debitIdx?.let { cols.getOrNull(it) }
            val rawCreditCell = creditIdx?.let { cols.getOrNull(it) }

            var signedAmount: Double? = null
            var isExplicitCredit = false
            var isExplicitDebit = false

            if (amountIdx != null) {
                val parsed = parseMoneyValue(rawAmountCell)
                if (parsed != null) signedAmount = parsed
            }
            if (signedAmount == null && (debitIdx != null || creditIdx != null)) {
                val d = parseMoneyValue(rawDebitCell)
                val c = parseMoneyValue(rawCreditCell)
                when {
                    d != null && abs(d) > 0.0 -> {
                        signedAmount = abs(d)
                        isExplicitDebit = true
                    }
                    c != null && abs(c) > 0.0 -> {
                        signedAmount = -abs(c)
                        isExplicitCredit = true
                    }
                }
            }
            if (signedAmount == null && amountIdx == null && cols.size >= 3) {
                signedAmount = parseMoneyValue(cols.getOrNull(2))
            }

            val rawAmt = signedAmount ?: continue
            val amount = abs(rawAmt)
            if (amount <= 0.0) continue

            val rawTypeCol = typeIdx?.let { cols.getOrNull(it)?.trim() }
            val crDrSuffix = (rawAmountCell.orEmpty() + " " + rawTypeCol.orEmpty()).trim().lowercase(Locale.US)
            if (crDrSuffix.endsWith(" cr") || crDrSuffix == "cr" || "credit" == crDrSuffix) {
                isExplicitCredit = true
            } else if (crDrSuffix.endsWith(" dr") || crDrSuffix == "dr" || "debit" == crDrSuffix) {
                isExplicitDebit = true
            }

            val rowCurrencyCol = currencyIdx?.let { cols.getOrNull(it)?.trim() }
            val rowCurrency = inferCurrencyFromText(
                text = listOfNotNull(rowCurrencyCol, rawAmountCell, rawDebitCell, rawCreditCell).joinToString(" "),
                fallback = inferredStatementCurrency
            )
            val origAmount = origAmountIdx?.let { parseMoneyValue(cols.getOrNull(it)) }?.let { abs(it) } ?: 0.0
            val origCurr = origCurrIdx?.let { cols.getOrNull(it)?.trim()?.uppercase(Locale.US) }
                ?.takeIf { it.matches(Regex("^[A-Z]{3}$")) }
                ?: ""
            val fxFee = fxFeeIdx?.let { parseMoneyValue(cols.getOrNull(it)) }?.let { abs(it) } ?: 0.0
            val merchCountry = countryIdx?.let { cols.getOrNull(it)?.trim()?.uppercase(Locale.US) }
                ?.takeIf { it.matches(Regex("^[A-Z]{2}$")) }
                ?: ""

            val classifiedType = classifyTabularType(
                rawTypeCol = rawTypeCol,
                description = rawDesc,
                signedAmount = rawAmt,
                bankHint = inferredBank,
                isCreditCol = isExplicitCredit,
                isDebitCol = isExplicitDebit
            )

            val rawCatCol = catIdx?.let { cols.getOrNull(it)?.trim() }
            val classification = ExpenseIntelligenceEngine.classifyAndNormalize(
                rawDescription = rawDesc,
                explicitCategory = rawCatCol,
                explicitType = classifiedType,
                customRules = merchantRules
            )

            val pending = "pending" in rawDesc.lowercase(Locale.US) ||
                "pending" in rawTypeCol.orEmpty().lowercase(Locale.US)

            val dupMatch = ExpenseIntelligenceEngine.findDuplicateForDraft(
                merchant = classification.normalizedMerchant,
                originalDescription = rawDesc,
                amount = amount,
                date = normalizedDate,
                pending = pending,
                existingTransactions = existingTransactions
            )

            drafts.add(
                ExtractedTransactionDraft(
                    merchant = classification.normalizedMerchant,
                    originalDescription = rawDesc.take(220),
                    amount = amount,
                    date = normalizedDate,
                    postingDate = postingDate,
                    category = classification.category,
                    type = classification.transactionType,
                    potentialDuplicate = dupMatch != null,
                    potentialDuplicateReason = dupMatch ?: "",
                    pending = pending,
                    needsReview = classification.category == "OTHER" || dupMatch != null,
                    selected = dupMatch == null,
                    currency = rowCurrency,
                    originalAmount = origAmount,
                    originalCurrency = origCurr,
                    foreignTransactionFee = fxFee,
                    merchantCountryCode = merchCountry
                )
            )
        }

        if (drafts.isEmpty()) return null

        val minDate = drafts.minOfOrNull { it.date }
        val maxDate = drafts.maxOfOrNull { it.date }
        val period = if (minDate != null && maxDate != null) "$minDate to $maxDate" else null
        val statementCurrency = drafts.groupingBy { it.currency }.eachCount().maxByOrNull { it.value }?.key ?: inferredStatementCurrency

        return ExtractedStatementDraft(
            fileName = fileName,
            fileFormat = format,
            fileHash = fileHash,
            bankName = inferredBank,
            cardName = null,
            lastFourDigits = inferLast4FromText(fileName),
            currency = statementCurrency,
            countryCode = inferredCountry,
            statementPeriod = period,
            statementBalance = null,
            minimumPaymentDue = null,
            paymentDueDate = null,
            transactions = drafts,
            extractionNote = "Parsed ${drafts.size} transactions ($statementCurrency) from $format file. Review categories and select the matching card before saving."
        )
    }

    private fun parseOfxStatement(
        fileName: String,
        fileHash: String,
        content: String,
        existingTransactions: List<CardTransaction>,
        merchantRules: List<MerchantRule>,
        defaultCountryCode: String = "US",
        defaultCurrency: String = "USD"
    ): ExtractedStatementDraft? {
        val blocks = Regex("<STMTTRN>(.*?)</STMTTRN>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
            .findAll(content)
            .map { it.groupValues[1] }
            .toList()
        if (blocks.isEmpty()) return null

        val ofxCurr = extractOfxTag(content, "CURDEF")
            ?.trim()?.uppercase(Locale.US)
            ?.takeIf { it.matches(Regex("^[A-Z]{3}$")) }
            ?: inferCurrencyFromText(content.take(500), defaultCurrency)
        val inferredBank = inferBankFromContent(fileName, content.take(500))
        val bankSpec = inferredBank?.let { GlobalBankCatalog.resolveByName(it) }
        val inferredCountry = bankSpec?.countryCode?.takeIf { it != "GLOBAL" } ?: defaultCountryCode

        val drafts = blocks.mapNotNull { block ->
            val rawDate = extractOfxTag(block, "DTPOSTED")?.take(8)
            val isoDate = if (rawDate != null && rawDate.length == 8) {
                "${rawDate.substring(0, 4)}-${rawDate.substring(4, 6)}-${rawDate.substring(6, 8)}"
            } else CardWiseEngine.todayIso()
            val trnAmt = extractOfxTag(block, "TRNAMT")?.let { parseMoneyValue(it) } ?: return@mapNotNull null
            val name = extractOfxTag(block, "NAME").orEmpty()
            val memo = extractOfxTag(block, "MEMO").orEmpty()
            val rawDesc = listOf(name, memo).filter { it.isNotBlank() }.joinToString(" ").ifBlank { "OFX Merchant" }
            val trnType = extractOfxTag(block, "TRNTYPE")
            val rowCurr = extractOfxTag(block, "CURRENCY")?.trim()?.uppercase(Locale.US)
                ?.takeIf { it.matches(Regex("^[A-Z]{3}$")) } ?: ofxCurr
            val signed = if (trnType.equals("DEBIT", ignoreCase = true) && trnAmt > 0) trnAmt else trnAmt
            val type = classifyTabularType(trnType, rawDesc, signed, inferredBank, isCreditCol = trnAmt < 0, isDebitCol = trnAmt > 0)
            val classified = ExpenseIntelligenceEngine.classifyAndNormalize(rawDesc, null, type, merchantRules)
            val dupReason = ExpenseIntelligenceEngine.findDuplicateForDraft(
                classified.normalizedMerchant, rawDesc, abs(trnAmt), isoDate, false, existingTransactions
            )
            ExtractedTransactionDraft(
                merchant = classified.normalizedMerchant,
                originalDescription = rawDesc.take(220),
                amount = abs(trnAmt),
                date = isoDate,
                postingDate = isoDate,
                category = classified.category,
                type = classified.transactionType,
                potentialDuplicate = dupReason != null,
                potentialDuplicateReason = dupReason.orEmpty(),
                needsReview = classified.category == "OTHER" || dupReason != null,
                selected = dupReason == null,
                currency = rowCurr
            )
        }
        if (drafts.isEmpty()) return null
        return ExtractedStatementDraft(
            fileName = fileName,
            fileFormat = "OFX",
            fileHash = fileHash,
            bankName = inferredBank,
            currency = ofxCurr,
            countryCode = inferredCountry,
            statementBalance = null,
            minimumPaymentDue = null,
            paymentDueDate = null,
            transactions = drafts,
            extractionNote = "Parsed ${drafts.size} transactions ($ofxCurr) from OFX/QFX statement."
        )
    }

    private fun extractOfxTag(block: String, tag: String): String? {
        val m = Regex("<$tag>([^<\\r\\n]+)", RegexOption.IGNORE_CASE).find(block) ?: return null
        return m.groupValues[1].trim()
    }

    fun parseDelimitedRows(text: String): List<List<String>> {
        val lines = text.lines().filter { it.isNotBlank() }
        if (lines.isEmpty()) return emptyList()
        val firstLine = lines.first()
        val delimiter = when {
            firstLine.count { it == '\t' } >= 2 -> '\t'
            firstLine.count { it == ';' } >= 2 && firstLine.count { it == ',' } == 0 -> ';'
            else -> ','
        }
        return lines.map { splitCsvLine(it, delimiter) }
    }

    private fun splitCsvLine(line: String, delimiter: Char): List<String> {
        val out = mutableListOf<String>()
        val cur = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        cur.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == delimiter && !inQuotes -> {
                    out.add(cur.toString().trim())
                    cur.clear()
                }
                else -> cur.append(ch)
            }
            i++
        }
        out.add(cur.toString().trim())
        return out
    }

    /**
     * Pure-Kotlin OpenXML (.xlsx) reader via Android built-in ZipInputStream + XmlPullParser.
     */
    fun parseXlsxRows(bytes: ByteArray): List<List<String>> {
        var sharedStringsXml: String? = null
        val sheetXmls = linkedMapOf<String, String>()
        try {
            ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) {
                        val name = entry.name.lowercase(Locale.US)
                        if (name == "xl/sharedstrings.xml") {
                            sharedStringsXml = zis.readBytes().decodeToString()
                        } else if (name.startsWith("xl/worksheets/sheet") && name.endsWith(".xml")) {
                            sheetXmls[name] = zis.readBytes().decodeToString()
                        }
                    }
                    entry = zis.nextEntry
                }
            }
        } catch (_: Exception) {
            return emptyList()
        }

        val firstSheet = sheetXmls.entries.minByOrNull { it.key }?.value ?: return emptyList()
        val sharedStrings = sharedStringsXml?.let { parseSharedStringsXml(it) } ?: emptyList()
        return parseWorksheetXml(firstSheet, sharedStrings)
    }

    private fun parseSharedStringsXml(xml: String): List<String> {
        val list = mutableListOf<String>()
        val parser = XmlPullParserFactory.newInstance().newPullParser()
        parser.setInput(StringReader(xml))
        var event = parser.eventType
        var inSi = false
        var inT = false
        val current = StringBuilder()
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "si" -> {
                        inSi = true
                        current.clear()
                    }
                    "t" -> if (inSi) inT = true
                }
                XmlPullParser.TEXT -> if (inSi && inT) current.append(parser.text)
                XmlPullParser.END_TAG -> when (parser.name) {
                    "t" -> inT = false
                    "si" -> {
                        list.add(current.toString())
                        inSi = false
                    }
                }
            }
            event = parser.next()
        }
        return list
    }

    private fun parseWorksheetXml(xml: String, sharedStrings: List<String>): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val parser = XmlPullParserFactory.newInstance().newPullParser()
        parser.setInput(StringReader(xml))
        var event = parser.eventType
        var currentRow = mutableListOf<String>()
        var currentType = ""
        var currentColIdx = -1
        var inValue = false
        var inInlineStr = false
        val valueBuffer = StringBuilder()

        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "row" -> currentRow = mutableListOf()
                    "c" -> {
                        val ref = parser.getAttributeValue(null, "r").orEmpty()
                        currentColIdx = columnRefToIndex(ref)
                        currentType = parser.getAttributeValue(null, "t").orEmpty()
                    }
                    "v" -> {
                        inValue = true
                        valueBuffer.clear()
                    }
                    "is" -> {
                        inInlineStr = true
                        valueBuffer.clear()
                    }
                    "t" -> if (inInlineStr) inValue = true
                }
                XmlPullParser.TEXT -> if (inValue) valueBuffer.append(parser.text)
                XmlPullParser.END_TAG -> when (parser.name) {
                    "v" -> inValue = false
                    "t" -> if (inInlineStr) inValue = false
                    "is" -> inInlineStr = false
                    "c" -> {
                        val raw = valueBuffer.toString().trim()
                        val resolved = when (currentType) {
                            "s" -> raw.toIntOrNull()?.let { sharedStrings.getOrNull(it) }.orEmpty()
                            else -> raw
                        }
                        if (currentColIdx >= 0) {
                            while (currentRow.size <= currentColIdx) currentRow.add("")
                            currentRow[currentColIdx] = resolved
                        } else {
                            currentRow.add(resolved)
                        }
                        valueBuffer.clear()
                    }
                    "row" -> {
                        if (currentRow.any { it.isNotBlank() }) rows.add(currentRow)
                    }
                }
            }
            event = parser.next()
        }
        return rows
    }

    private fun columnRefToIndex(cellRef: String): Int {
        val letters = cellRef.takeWhile { it.isLetter() }.uppercase(Locale.US)
        if (letters.isEmpty()) return -1
        var col = 0
        for (ch in letters) {
            col = col * 26 + (ch - 'A' + 1)
        }
        return col - 1
    }

    private fun findColumn(headers: List<String>, candidates: List<String>): Int? {
        for (cand in candidates) {
            val exact = headers.indexOfFirst { it == cand }
            if (exact >= 0) return exact
        }
        for (cand in candidates) {
            val partial = headers.indexOfFirst { cand in it }
            if (partial >= 0) return partial
        }
        return null
    }

    /**
     * Parses amounts across US/UK/IN/EU conventions:
     * - "$1,234.56", "₹1,23,456.78", "€1.234,56", "1234,56", "(45.20)", "250.00 Cr", "¥5,000"
     */
    fun parseMoneyValue(raw: String?): Double? {
        if (raw.isNullOrBlank()) return null
        val trimmed = raw.trim()
        val isParenNeg = trimmed.startsWith("(") && trimmed.endsWith(")")
        val lower = trimmed.lowercase(Locale.US)
        val isCr = lower.endsWith(" cr") || lower.endsWith("cr") && lower.any { it.isDigit() }
        val isTrailingMinus = trimmed.endsWith("-")

        var cleaned = trimmed
            .replace(Regex("(?i)\\b(usd|inr|gbp|eur|cad|aud|jpy|sgd|aed|chf|hkd|krw|brl|mxn|nzd|sek|nok|dkk|zar|rs\\.?|cr|dr)\\b"), "")
            .replace(Regex("[$₹£€¥₩₱₺₪฿₫,\\s()]"), { match ->
                if (match.value == ",") "," else ""
            })
            .trim()
            .trimEnd('-')

        if (cleaned.isBlank()) return null

        // Detect European decimal comma: e.g. "1.234,56" or "1234,56"
        val euroComma = Regex("^-?\\d{1,3}(\\.\\d{3})*,\\d{1,3}$").matches(cleaned) ||
            Regex("^-?\\d+,\\d{1,3}$").matches(cleaned)
        cleaned = if (euroComma) {
            cleaned.replace(".", "").replace(",", ".")
        } else {
            cleaned.replace(",", "")
        }

        val num = cleaned.toDoubleOrNull() ?: return null
        val signed = when {
            isParenNeg || isTrailingMinus -> -abs(num)
            isCr && num > 0 -> -abs(num)
            else -> num
        }
        return signed
    }

    private fun classifyTabularType(
        rawTypeCol: String?,
        description: String,
        signedAmount: Double,
        bankHint: String?,
        isCreditCol: Boolean,
        isDebitCol: Boolean
    ): String {
        val dLower = description.lowercase(Locale.US)
        val tLower = rawTypeCol.orEmpty().lowercase(Locale.US)

        if ("payment thank you" in dLower || "online payment" in dLower || "autopay" in dLower ||
            "mobile payment" in dLower || tLower == "payment" || "credit card payment" in dLower ||
            "bbps payment" in dLower || "neft" in dLower && "card" in dLower ||
            "direct debit" in dLower
        ) {
            return CardTransactionTypes.normalize("CREDIT_CARD_PAYMENT")
        }
        if ("annual fee" in dLower || "membership fee" in dLower || "renewal fee" in dLower) return "ANNUAL_FEE"
        if ("late fee" in dLower) return "LATE_PAYMENT_FEE"
        if ("foreign transaction fee" in dLower || "fx fee" in dLower || "forex markup" in dLower || "cross currency" in dLower) return "FOREIGN_TRANSACTION_FEE"
        if ("interest charge" in dLower || "finance charge" in dLower || "purchase interest" in dLower) return "INTEREST_CHARGE"
        if ("cash advance" in dLower) return "CASH_ADVANCE"
        if ("balance transfer" in dLower) return "BALANCE_TRANSFER"
        if ("cashback" in dLower || "reward credit" in dLower || "statement credit" in dLower || "membership rewards credit" in dLower) {
            return "CASHBACK_REWARD_CREDIT"
        }
        if ("reversal" in dLower || "reversal" in tLower) return "REVERSAL"
        if ("refund" in dLower || "return" in tLower || "refund" in tLower) return "REFUND"
        if ("adjustment" in tLower || "adjustment" in dLower) return "ADJUSTMENT"

        if (isCreditCol) return "REFUND"
        if (isDebitCol) return "PURCHASE"

        // Bank sign convention: Chase/Citi/Discover export purchases as negative, Amex/Capital One/most international banks export purchases as positive
        return when {
            tLower.contains("sale") || tLower.contains("debit") -> "PURCHASE"
            tLower.contains("return") || tLower.contains("credit") -> "REFUND"
            bankHint in listOf("Chase", "Discover", "Bank of America") -> {
                if (signedAmount < 0) "PURCHASE" else "REFUND"
            }
            else -> {
                if (signedAmount < 0) "REFUND" else "PURCHASE"
            }
        }
    }

    private fun inferBankFromContent(fileName: String, headerText: String): String? {
        val text = "$fileName $headerText".lowercase(Locale.US)
        GlobalBankCatalog.ALL_BANKS.firstOrNull { bank ->
            bank.displayName.lowercase(Locale.US) in text ||
                bank.aliases.any { alias -> alias.length >= 3 && alias in text }
        }?.let { return it.displayName }

        return when {
            "chase" in text || "jpmorgan" in text || "sapphire" in text || "freedom" in text -> "Chase"
            "amex" in text || "american express" in text -> "American Express"
            "capital one" in text || "capone" in text || "venture" in text || "savor" in text -> "Capital One"
            "citi" in text || "strata" in text || "thankyou" in text -> "Citi"
            "bank of america" in text || "bofa" in text -> "Bank of America"
            "discover" in text -> "Discover"
            "wells fargo" in text -> "Wells Fargo"
            "hdfc" in text || "infinia" in text || "regalia" in text -> "HDFC Bank"
            "icici" in text -> "ICICI Bank"
            "sbi card" in text || "sbi " in text -> "SBI Card"
            "axis bank" in text || "atlas" in text -> "Axis Bank"
            "barclay" in text || "avios" in text -> "Barclaycard"
            "hsbc" in text -> "HSBC UK"
            "n26" in text -> "N26"
            "revolut" in text -> "Revolut"
            "wise" in text -> "Wise"
            "dbs" in text -> "DBS Bank"
            "smbc" in text -> "SMBC (Sumitomo Mitsui)"
            else -> null
        }
    }

    private fun inferCountryFromContent(fileName: String, headerText: String): String? {
        val text = "$fileName $headerText".lowercase(Locale.US)
        return when {
            "₹" in text || "inr" in text || "hdfc" in text || "icici" in text || "sbi" in text || "rupay" in text -> "IN"
            "£" in text || "gbp" in text || "barclaycard" in text || "natwest" in text || "monzo" in text -> "GB"
            "€" in text || "eur" in text || "n26" in text || "deutsche bank" in text || "miles & more" in text -> "DE"
            "cad" in text || "rbc" in text || "scotiabank" in text || "td canada" in text -> "CA"
            "aud" in text || "commbank" in text || "westpac" in text || "anz" in text -> "AU"
            "¥" in text || "jpy" in text || "smbc" in text || "rakuten" in text || "jcb" in text -> "JP"
            "sgd" in text || "dbs" in text || "ocbc" in text || "uob" in text -> "SG"
            "aed" in text || "emirates nbd" in text || "adcb" in text -> "AE"
            else -> null
        }
    }

    private fun inferCurrencyFromText(text: String, fallback: String): String {
        val t = text.uppercase(Locale.US)
        return when {
            "₹" in text || Regex("\\bINR\\b").containsMatchIn(t) || Regex("\\bRS\\.?\\b").containsMatchIn(t) -> "INR"
            "£" in text || Regex("\\bGBP\\b").containsMatchIn(t) -> "GBP"
            "€" in text || Regex("\\bEUR\\b").containsMatchIn(t) -> "EUR"
            "C$" in text || Regex("\\bCAD\\b").containsMatchIn(t) -> "CAD"
            "A$" in text || Regex("\\bAUD\\b").containsMatchIn(t) -> "AUD"
            "S$" in text || Regex("\\bSGD\\b").containsMatchIn(t) -> "SGD"
            "HK$" in text || Regex("\\bHKD\\b").containsMatchIn(t) -> "HKD"
            Regex("\\bAED\\b").containsMatchIn(t) -> "AED"
            Regex("\\bCHF\\b").containsMatchIn(t) -> "CHF"
            "¥" in text || Regex("\\bJPY\\b").containsMatchIn(t) -> "JPY"
            "₩" in text || Regex("\\bKRW\\b").containsMatchIn(t) -> "KRW"
            Regex("\\bUSD\\b").containsMatchIn(t) || "$" in text -> CountryCurrencyCatalog.normalizeCurrencyCode(fallback.ifBlank { "USD" })
            else -> CountryCurrencyCatalog.normalizeCurrencyCode(fallback)
        }
    }

    private fun inferLast4FromText(text: String): String? {
        val match = Regex("(?:^|\\D)(\\d{4})(?:\\D|$)").find(text)
        return match?.groupValues?.getOrNull(1)
    }

    fun detectDayFirstDateOrder(samples: List<String>, countryCode: String = "US"): Boolean {
        var sawDayFirstEvidence = false
        var sawMonthFirstEvidence = false
        for (s in samples) {
            val parts = s.trim().split('/', '-', '.')
            if (parts.size == 3 && parts[0].length <= 2 && parts[1].length <= 2) {
                val p0 = parts[0].toIntOrNull() ?: continue
                val p1 = parts[1].toIntOrNull() ?: continue
                if (p0 > 12) sawDayFirstEvidence = true
                if (p1 > 12) sawMonthFirstEvidence = true
            }
        }
        return when {
            sawDayFirstEvidence && !sawMonthFirstEvidence -> true
            sawMonthFirstEvidence && !sawDayFirstEvidence -> false
            else -> CountryCurrencyCatalog.normalizeCountryCode(countryCode) != "US"
        }
    }

    fun normalizeDateToIso(raw: String?, preferDayFirst: Boolean = false): String? {
        if (raw.isNullOrBlank()) return null
        val trimmed = raw.trim()
        if (Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(trimmed)) return trimmed

        val slashDashDayFirst = listOf(
            "dd/MM/yyyy", "d/M/yyyy", "dd/MM/yy", "d/M/yy",
            "dd.MM.yyyy", "d.M.yyyy", "dd-MM-yyyy", "d-M-yyyy"
        )
        val slashDashMonthFirst = listOf(
            "MM/dd/yyyy", "M/d/yyyy", "MM/dd/yy", "M/d/yy",
            "MM-dd-yyyy", "M-d-yyyy"
        )
        val unambiguousFormats = listOf(
            "yyyy/MM/dd", "yyyy.MM.dd",
            "dd-MMM-yyyy", "d-MMM-yyyy", "dd MMM yyyy", "d MMM yyyy",
            "dd-MMM-yy", "MMM dd, yyyy", "MMM d, yyyy"
        )
        val formats = if (preferDayFirst) {
            unambiguousFormats + slashDashDayFirst + slashDashMonthFirst
        } else {
            unambiguousFormats + slashDashMonthFirst + slashDashDayFirst
        }
        for (pattern in formats) {
            try {
                val parser = SimpleDateFormat(pattern, Locale.US).apply { isLenient = false }
                val date = parser.parse(trimmed)
                if (date != null) {
                    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(date)
                }
            } catch (_: Exception) {
            }
        }
        return null
    }
}
