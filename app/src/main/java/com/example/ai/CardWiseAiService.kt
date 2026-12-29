package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.Log
import com.example.data.CardWisePortfolioData
import com.example.data.StatementFileParser
import com.example.domain.CardWiseEngine
import com.example.domain.ExpenseIntelligenceEngine
import com.example.model.CardCategories
import com.example.model.CardTransaction
import com.example.model.CardTransactionTypes
import com.example.model.CreditCard
import com.example.model.ExpenseBudget
import com.example.model.ExtractedStatementDraft
import com.example.model.ExtractedTransactionDraft
import com.example.model.SubscriptionItem
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

private const val TAG = "CardWiseAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded",
    "something unexpected happened"
)

class CardWiseAiService(private val appContext: Context? = null) {

    private val assistantSystemInstruction = content {
        text(
            """
            You are CardWise AI, a sharp, trustworthy personal credit card financial assistant.
            STRICT RULES:
            1. Rely ONLY on the JSON portfolio snapshot provided in the user prompt. NEVER invent balances, card numbers, offers, due dates, or transactions.
            2. If data is missing or in DEMO mode, state that clearly.
            3. Clearly label estimates, point valuations, and assumptions. Never present suggestions as guaranteed financial outcomes or official credit bureau scores.
            4. Never recommend unnecessary spending just to earn points or hit a welcome bonus.
            5. Keep answers concise, scannable, and directly actionable with exact numbers from the user's portfolio.
            6. FORMAT CLEANLY: Do NOT use raw markdown clutter like **bold** around every label or nested "* **Label:**" lists. Write plain, crisp sentences and simple short bullet lines using "• Label: value" (max 4–5 bullets unless asked for full detail).
            """.trimIndent()
        )
    }

    private fun createAssistantModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = assistantSystemInstruction,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryAssistantModel by lazy {
        createAssistantModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackAssistantModel by lazy {
        createAssistantModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val summaryProperties = mapOf(
        "bankName" to Schema.string(description = "Issuing bank name if shown on statement (e.g. Chase, Capital One, Citi, American Express, HDFC Bank, ICICI, HSBC, Barclays, Amex UK, TD, RBC, Commonwealth Bank, SMBC, Rakuten)", nullable = true),
        "cardName" to Schema.string(description = "Credit card product name if shown", nullable = true),
        "lastFourDigits" to Schema.string(description = "Last 4 digits of account/card number only (never full card number)", nullable = true),
        "network" to Schema.string(description = "Card network if shown or identifiable: VISA, MASTERCARD, AMEX, DISCOVER, RUPAY, JCB, UNIONPAY, or DINERS", nullable = true),
        "currency" to Schema.string(description = "Three-letter ISO 4217 currency code (e.g. USD, INR, GBP, EUR, CAD, AUD, JPY, SGD, AED, CHF)", nullable = true),
        "cardholderName" to Schema.string(description = "Primary cardholder full name if shown on statement", nullable = true),
        "statementPeriod" to Schema.string(description = "Billing or statement period range (e.g. 11/06/26-12/04/26 or 01/11/2026-30/11/2026)", nullable = true),
        "openingBalance" to Schema.double(description = "Previous Balance / Opening Balance if shown", nullable = true),
        "closingBalance" to Schema.double(description = "New Balance / Closing Balance / Total Amount Due if shown", nullable = true),
        "creditLimit" to Schema.double(description = "Main Account Credit Limit or Revolving Credit limit (NEVER Cash Advance Limit or Cash Access Line)", nullable = true),
        "availableCredit" to Schema.double(description = "Main Available Credit or Available Revolving credit (NEVER Available for Cash)", nullable = true),
        "statementBalance" to Schema.double(description = "Total New Balance / Statement Balance / Total Amount Due", nullable = true),
        "minimumPaymentDue" to Schema.double(description = "Minimum payment due / Minimum Amount Due", nullable = true),
        "paymentDueDate" to Schema.string(description = "Payment due date normalized to YYYY-MM-DD", nullable = true),
        "pointsBalance" to Schema.integer(description = "Current total rewards/miles/points available for redemption", nullable = true),
        "pointsEarnedThisPeriod" to Schema.integer(description = "Rewards points or miles earned this billing period", nullable = true),
        "pointsRedeemedThisPeriod" to Schema.integer(description = "Rewards points or miles redeemed this billing period", nullable = true),
        "rewardProgram" to Schema.string(description = "Reward program name (e.g. Ultimate Rewards, Capital One Miles, Membership Rewards, Avios, HDFC Reward Points, Scene+, Qantas Points)", nullable = true)
    )

    private val statementSchema = Schema.obj(
        properties = summaryProperties + mapOf(
            "extractionNote" to Schema.string(description = "Short note describing extraction confidence or missing fields"),
            "transactions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "originalDescription" to Schema.string(description = "Exact unmodified transaction description from statement"),
                        "merchant" to Schema.string(description = "Normalized clean merchant name"),
                        "amount" to Schema.double(description = "Positive numeric transaction amount"),
                        "date" to Schema.string(description = "Transaction date YYYY-MM-DD"),
                        "postingDate" to Schema.string(description = "Posting date YYYY-MM-DD if shown", nullable = true),
                        "pending" to Schema.boolean(description = "True only if explicitly marked pending"),
                        "category" to Schema.enumeration(values = CardCategories.ALL),
                        "type" to Schema.enumeration(values = CardTransactionTypes.ALL)
                    )
                ),
                description = "Extracted credit card transactions, payments, credits, refunds, fees, and interest"
            )
        )
    )

    private val summarySchema = Schema.obj(properties = summaryProperties)

    private fun createStatementModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = statementSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private fun createSummaryModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = summarySchema
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryStatementModel by lazy {
        createStatementModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackStatementModel by lazy {
        createStatementModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val primarySummaryModel by lazy {
        createSummaryModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackSummaryModel by lazy {
        createSummaryModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val receiptSchema = Schema.obj(
        properties = mapOf(
            "merchant" to Schema.string(description = "Clean merchant or store name from the receipt", nullable = true),
            "amount" to Schema.double(description = "Final grand total paid on the receipt (positive number)", nullable = true),
            "currency" to Schema.string(description = "3-letter ISO 4217 currency code (e.g. USD, INR, GBP, EUR, CAD)", nullable = true),
            "transactionDate" to Schema.string(description = "Receipt date converted to YYYY-MM-DD", nullable = true),
            "category" to Schema.enumeration(values = CardCategories.ALL),
            "cardLastFour" to Schema.string(description = "Last 4 digits of card shown on receipt, if visible", nullable = true),
            "notes" to Schema.string(description = "Concise summary of key items purchased or receipt note", nullable = true)
        )
    )

    private fun createReceiptModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = receiptSchema
                maxOutputTokens = 1024
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryReceiptModel by lazy {
        createReceiptModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackReceiptModel by lazy {
        createReceiptModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun isAppCheckOrAuthError(e: Throwable): Boolean {
        val msg = e.message.orEmpty().lowercase()
        return "app check" in msg || "403" in msg || "401" in msg
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        val message = e.message.orEmpty().lowercase()
        if (isAppCheckOrAuthError(e)) return false
        if (e is ServerException) {
            if (NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return "something unexpected happened" in message ||
            "unexpected" in message ||
            "thinking level" in message ||
            "not supported for this model" in message
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        primaryTimeoutMs: Long = PRIMARY_TIMEOUT_MS,
        fallbackTimeoutMs: Long = FALLBACK_TIMEOUT_MS,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(primaryTimeoutMs) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${primaryTimeoutMs}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(fallbackTimeoutMs) { block(fallback) }
    }

    fun buildPortfolioContextJson(data: CardWisePortfolioData, isDemoMode: Boolean): String {
        val root = JSONObject()
        root.put("mode", if (isDemoMode) "DEMO_PORTFOLIO" else "LIVE_USER_ACCOUNT")
        root.put("asOfDate", CardWiseEngine.todayIso())
        root.put("preferredCurrency", data.profile.effectiveDisplayCurrency)
        root.put("homeCountryCode", data.profile.homeCountryCode)
        root.put("timeZoneId", data.profile.timeZoneId)
        root.put("utilizationThresholdPct", data.profile.utilizationAlertThreshold)
        root.put("activeTripsCount", data.trips.size)

        val cardsArr = JSONArray()
        data.cards.forEach { c ->
            val spec = com.example.domain.RewardCalculationEngine.resolveProductSpec(c)
            val effCents = com.example.domain.RewardCalculationEngine.effectiveValuationCents(c, spec)
            val currencyType = com.example.domain.RewardCalculationEngine.resolveRewardCurrency(c, spec)
            val valBasis = com.example.domain.RewardCalculationEngine.effectiveValuationLabel(c, spec)
            val status = com.example.domain.RewardCalculationEngine.resolveVerificationStatus(c, spec)
            cardsArr.put(JSONObject().apply {
                put("bank", c.bankName)
                put("cardName", c.cardName)
                put("countryCode", c.countryCode)
                put("productId", spec?.productId ?: c.productId)
                put("verificationStatus", status.label)
                put("network", c.network)
                put("last4", c.lastFourDigits)
                put("currency", c.currency)
                put("creditLimit", c.creditLimit)
                put("currentBalance", c.currentBalance)
                put("statementBalance", c.statementBalance)
                put("minDue", c.minimumPaymentDue)
                put("dueDate", c.paymentDueDate)
                put("status", c.paymentStatus)
                put("utilizationPct", "%.1f".format(c.utilizationPercent))
                put("annualFee", c.annualFee)
                put("noForeignTransactionFee", c.noForeignTransactionFee)
                put("foreignTransactionFeePercent", c.foreignTransactionFeePercent)
                put("renewalDate", c.renewalDate)
                put("rewardProgram", c.rewardProgram)
                put("rewardCurrency", currencyType.name)
                put("pointsBalance", c.pointsBalance)
                put("pointValueCents", effCents)
                put("valuationBasis", valBasis)
                put("cashbackEarned", c.cashbackEarned)
                put("pointsExpiringSoon", c.pointsExpiringSoon)
                put("pointsExpirationDate", c.pointsExpirationDate)
                put("rates", spec?.earnRules?.joinToString("; ") { "${it.shortLabel}: ${it.formattedRate()}" }
                    ?: "base:${c.baseRewardRate}, dining:${c.diningRate}, grocery:${c.groceryRate}, travel:${c.travelRate}, gas:${c.gasRate}, shopping:${c.shoppingRate}")
            })
        }
        root.put("cards", cardsArr)

        val wbArr = JSONArray()
        data.welcomeBonuses.forEach { wb ->
            wbArr.put(JSONObject().apply {
                put("card", wb.cardName)
                put("bonus", "${wb.bonusAmount} ${wb.rewardType}")
                put("spendProgress", "${wb.qualifyingSpend}/${wb.minimumSpend} ${wb.currency}")
                put("deadline", wb.deadlineDate)
                put("received", wb.bonusReceived)
            })
        }
        root.put("welcomeBonuses", wbArr)

        val offersArr = JSONArray()
        data.offers.take(15).forEach { o ->
            offersArr.put(JSONObject().apply {
                put("card", o.cardName)
                put("merchant", o.merchant)
                put("title", o.title)
                put("expires", o.expirationDate)
                put("activated", o.activated)
                put("source", o.sourceLabel)
            })
        }
        root.put("offers", offersArr)

        val feeAnalyses = CardWiseEngine.analyzeAnnualFees(data.cards, data.benefits)
        val feeArr = JSONArray()
        feeAnalyses.filter { it.card.annualFee > 0 }.forEach { f ->
            feeArr.put(JSONObject().apply {
                put("card", f.card.cardName)
                put("annualFee", f.card.annualFee)
                put("netAnnualValue", "%.2f".format(f.netAnnualValue))
                put("remainingCredits", f.remainingCredits)
                put("verdict", f.verdict)
            })
        }
        root.put("annualFeeAnalysis", feeArr)

        val subsArr = JSONArray()
        data.subscriptions.forEach { s ->
            subsArr.put(JSONObject().apply {
                put("merchant", s.merchant)
                put("card", s.cardName)
                put("amount", "${s.amount} ${s.currency}/${s.frequency}")
                put("priceIncreased", s.priceIncreased)
            })
        }
        root.put("subscriptions", subsArr)

        val anomalies = CardWiseEngine.detectAnomalies(data.transactions)
        root.put("detectedAlertsCount", anomalies.size)

        // Compact monthly totals by merchant so questions like "what did I spend at HEB last month?" are exact.
        val monthlyMerchantTotals = JSONObject()
        data.transactions
            .filter { !it.deletedAudit && !it.excludeFromAnalytics && CardTransactionTypes.isPurchaseSpending(it.transactionType) }
            .groupBy { it.transactionDate.take(7) }
            .entries
            .sortedByDescending { it.key }
            .take(6)
            .forEach { (ym, txs) ->
                val byMerchant = JSONObject()
                txs.groupBy { ExpenseIntelligenceEngine.normalizeMerchantName(it.merchant, data.merchantRules) }
                    .entries
                    .sortedByDescending { e -> e.value.sumOf { it.amount } }
                    .take(25)
                    .forEach { (merch, mTxs) ->
                        val curr = mTxs.firstOrNull()?.currency ?: data.profile.effectiveDisplayCurrency
                        val sum = "%.2f".format(mTxs.sumOf { it.amount })
                        byMerchant.put(merch, "$sum $curr")
                    }
                monthlyMerchantTotals.put(ym, byMerchant)
            }
        root.put("monthlyMerchantSpending", monthlyMerchantTotals)

        val txArr = JSONArray()
        data.transactions.sortedByDescending { it.transactionDate }.take(60).forEach { t ->
            txArr.put(JSONObject().apply {
                put("date", t.transactionDate)
                put("card", t.cardName)
                put("merchant", t.merchant)
                put("category", t.category)
                put("type", t.transactionType)
                put("amount", "${t.amount} ${t.currency}")
            })
        }
        root.put("recentTransactions", txArr)

        return root.toString()
    }

    suspend fun streamFinancialAnswer(
        question: String,
        history: List<Content>,
        portfolioData: CardWisePortfolioData,
        isDemoMode: Boolean,
        onChunk: (String) -> Unit
    ): String {
        val contextJson = buildPortfolioContextJson(portfolioData, isDemoMode)
        val augmentedPrompt = """
            [USER PORTFOLIO DATA SNAPSHOT]
            $contextJson
            
            [USER QUESTION]
            $question
        """.trimIndent()

        val accumulated = StringBuilder()
        return try {
            runWithFallback(
                primary = primaryAssistantModel,
                fallback = fallbackAssistantModel,
                primaryTimeoutMs = 20_000L,
                fallbackTimeoutMs = 20_000L
            ) { model ->
                val chat = model.startChat(history = history)
                accumulated.clear()
                chat.sendMessageStream(augmentedPrompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        onChunk(accumulated.toString())
                    }
                }
                accumulated.toString()
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            if (accumulated.isNotBlank()) accumulated.toString() else throw e
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (accumulated.isNotBlank()) accumulated.toString() else throw e
        }
    }

    suspend fun streamExpenseIntelligenceReport(
        focusTitle: String,
        filteredTransactions: List<CardTransaction>,
        cards: List<CreditCard>,
        budgets: List<ExpenseBudget>,
        subscriptions: List<SubscriptionItem>,
        isDemoMode: Boolean,
        customQuestion: String? = null,
        onChunk: (String) -> Unit
    ): String {
        val kpi = ExpenseIntelligenceEngine.computeKpiSummary(filteredTransactions)
        val cats = ExpenseIntelligenceEngine.computeCategoryBreakdown(filteredTransactions).take(8)
        val merchants = ExpenseIntelligenceEngine.computeTopMerchants(filteredTransactions, limit = 8)
        val anomalies = ExpenseIntelligenceEngine.detectExpandedAnomalies(filteredTransactions, subscriptions).take(6)
        val budgetStatus = ExpenseIntelligenceEngine.evaluateBudgets(budgets, filteredTransactions).first

        val snapshot = JSONObject().apply {
            put("mode", if (isDemoMode) "DEMO_DATA" else "LIVE_USER_DATA")
            put("focus", focusTitle)
            put("grossPurchases", kpi.grossPurchaseSpend)
            put("refundsAndReversals", kpi.refundsAndReversals)
            put("netPurchaseSpend", kpi.netPurchaseSpend)
            put("cardPaymentsExcludedFromSpend", kpi.totalPaymentsMade)
            put("feesAndInterest", kpi.totalFeesAndInterest)
            put("transactionCount", kpi.transactionCount)
            put("cardsCount", cards.size)
            put("topCategories", JSONArray().apply {
                cats.forEach { c ->
                    put(JSONObject().apply {
                        put("category", CardCategories.displayLabel(c.category))
                        put("amount", c.amount)
                        put("percent", "%.1f".format(c.percent))
                    })
                }
            })
            put("topMerchants", JSONArray().apply {
                merchants.forEach { m ->
                    put(JSONObject().apply {
                        put("merchant", m.merchant)
                        put("total", m.totalSpend)
                        put("count", m.transactionCount)
                    })
                }
            })
            put("budgets", JSONArray().apply {
                budgetStatus.forEach { b ->
                    put(JSONObject().apply {
                        put("category", CardCategories.displayLabel(b.budget.category))
                        put("spent", b.spent)
                        put("limit", b.effectiveLimit)
                        put("projected", b.projectedEndOfPeriodSpend)
                    })
                }
            })
            put("anomalies", JSONArray().apply {
                anomalies.forEach { a -> put("${a.detectionType}: ${a.reason}") }
            })
        }.toString()

        val promptText = if (customQuestion.isNullOrBlank()) {
            """
            [EXPENSE TRACKER SNAPSHOT]
            $snapshot

            Generate a sharp, structured monthly Expense Intelligence summary for the user using ONLY the numbers above:
            1. Key Spending Drivers & Top Categories
            2. Merchant Concentration & Recurring Observations
            3. Budget Pace & Alert Highlights (or note if no budgets set)
            4. Fees, Refunds & Practical Ways to Optimize Without Unnecessary Spending
            """.trimIndent()
        } else {
            """
            [EXPENSE TRACKER SNAPSHOT]
            $snapshot

            [USER QUESTION]
            $customQuestion
            """.trimIndent()
        }

        return runWithFallback(primaryAssistantModel, fallbackAssistantModel) { model ->
            val accumulated = StringBuilder()
            model.generateContentStream(promptText).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }

    /**
     * Extracts statement summary & transactions from PDF bytes, scanned PDFs, or text/CSV/Excel using Gemini structured JSON.
     * For PDFs, includes an automatic visual summary recovery pass on Page 1 / Last Page whenever
     * Credit Limit, Available Credit, Rewards Points, or Balance fields are missing from the full pass.
     * Caller MUST display the draft for user review before saving to Firestore.
     */
    suspend fun extractStatement(
        fileName: String,
        mimeType: String,
        fileBytes: ByteArray,
        existingCardNames: List<String>
    ): ExtractedStatementDraft {
        require(fileBytes.size <= 18 * 1024 * 1024) { "File exceeds 18MB limit for statement analysis." }

        val format = StatementFileParser.detectFileFormat(fileName, mimeType, fileBytes)
        val fileHash = StatementFileParser.sha256Hex(fileBytes)
        val isPdf = format == "PDF"

        val summaryHints = """
            Look carefully in BOTH the top/side Account Summary AND Rewards Summary boxes (on Page 1 and any Rewards page):
            - creditLimit: 'Credit Limit', 'Revolving Credit limit', 'Total Credit Line', 'Credit Line' (STRICTLY ignore 'Cash Access Line', 'Cash Advance Credit Limit', 'Available for Cash').
            - availableCredit: 'Available Credit', 'Available Revolving credit', 'Credit Available' (STRICTLY ignore cash advance available).
            - statementBalance: 'New Balance', 'Statement Balance', 'Closing Balance', 'Total Amount Due'.
            - minimumPaymentDue: 'Minimum Payment Due', 'Minimum Payment', 'Min Amount Due'.
            - paymentDueDate: 'Payment Due Date', convert to YYYY-MM-DD (e.g. 12/26/26 -> 2026-12-26).
            - pointsBalance: 'Total points available for redemption', 'Rewards Balance', 'Total ThankYou Member Available Point Balance', 'Membership Rewards Points', 'Cashback Bonus Balance', 'Reward Points Balance' as an integer.
            - pointsEarnedThisPeriod: points/miles earned this period as integer; pointsRedeemedThisPeriod as integer.
            - lastFourDigits: ONLY last 4 digits of account/card number.
        """.trimIndent()

        val extractionInstruction =
            "Carefully read ALL pages of this credit card statement ($fileName), which may be from ANY country and in ANY currency.\n" +
                "$summaryHints\n" +
                "Also extract bankName, cardName, network (VISA, MASTERCARD, AMEX, DISCOVER, RUPAY, JCB, UNIONPAY, or DINERS), " +
                "ISO 4217 currency code (e.g. USD, INR, GBP, EUR, CAD, AUD, JPY, SGD), cardholderName, rewardProgram, " +
                "and ALL transactions/payments/credits/fees (merchant, positive numeric amount, full date YYYY-MM-DD using the billing cycle year, category, type). " +
                "Never skip creditLimit or pointsBalance if shown anywhere on the statement. If unreadable, explain in extractionNote."

        val primaryJsonString = if (isPdf) {
            extractPdfWithFailover(fileBytes, extractionInstruction)
        } else {
            val snippet = fileBytes.decodeToString().take(40_000)
            val textPrompt = content {
                text(
                    "Extract credit card statement metadata ($summaryHints) and all transactions from this statement text/CSV ($fileName). " +
                        "Existing cards context: ${existingCardNames.joinToString(", ")}.\n\nDATA:\n$snippet"
                )
            }
            executeStructuredPrompt(textPrompt, primaryStatementModel, fallbackStatementModel)
        }

        if (primaryJsonString.isBlank()) {
            throw IllegalStateException("Statement extraction returned an empty response.")
        }

        var json = JSONObject(primaryJsonString)
        var bankName = optCleanString(json, "bankName")
        var cardName = optCleanString(json, "cardName")
        var lastFour = optCleanString(json, "lastFourDigits")?.filter { it.isDigit() }?.takeLast(4)?.takeIf { it.length == 4 }
        val supportedNetworks = listOf("VISA", "MASTERCARD", "AMEX", "DISCOVER", "RUPAY", "JCB", "UNIONPAY", "DINERS")
        var network = optCleanString(json, "network")?.uppercase()?.takeIf { it in supportedNetworks }
        var currency = optCleanString(json, "currency")?.uppercase()?.takeIf { it.length == 3 } ?: "USD"
        var cardholderName = optCleanString(json, "cardholderName")
        var statementBal = optCleanDouble(json, "statementBalance")
        var availCredit = optCleanDouble(json, "availableCredit")
        var rawCreditLimit = optCleanDouble(json, "creditLimit")?.takeIf { limit ->
            limit > 0.0 &&
                (statementBal == null || limit >= statementBal * 0.9) &&
                (availCredit == null || limit >= availCredit * 0.9)
        }
        var minPay = optCleanDouble(json, "minimumPaymentDue")
        var dueDate = normalizeDateToIso(optCleanString(json, "paymentDueDate"))
        var pointsBalance = optCleanLong(json, "pointsBalance")
        var pointsEarned = optCleanLong(json, "pointsEarnedThisPeriod")
        var pointsRedeemed = optCleanLong(json, "pointsRedeemedThisPeriod")
        var rewardProgram = optCleanString(json, "rewardProgram")

        val needsSummaryRecovery = isPdf && (
            rawCreditLimit == null ||
                pointsBalance == null ||
                statementBal == null ||
                availCredit == null ||
                lastFour == null ||
                cardName == null
            )

        if (needsSummaryRecovery) {
            val recoveryJson = runCatching {
                extractSummaryFromRenderedPages(fileBytes, fileName, summaryHints)
            }.onFailure { err ->
                if (err is CancellationException) throw err
                Log.w(TAG, "Summary recovery pass failed cleanly: ${err.message}")
            }.getOrNull()

            if (recoveryJson != null) {
                bankName = bankName ?: optCleanString(recoveryJson, "bankName")
                cardName = cardName ?: optCleanString(recoveryJson, "cardName")
                lastFour = lastFour ?: optCleanString(recoveryJson, "lastFourDigits")?.filter { it.isDigit() }?.takeLast(4)?.takeIf { it.length == 4 }
                network = network ?: optCleanString(recoveryJson, "network")?.uppercase()?.takeIf { it in supportedNetworks }
                if (currency == "USD") {
                    optCleanString(recoveryJson, "currency")?.uppercase()?.takeIf { it.length == 3 }?.let { currency = it }
                }
                cardholderName = cardholderName ?: optCleanString(recoveryJson, "cardholderName")
                statementBal = statementBal ?: optCleanDouble(recoveryJson, "statementBalance")
                availCredit = availCredit ?: optCleanDouble(recoveryJson, "availableCredit")
                rawCreditLimit = rawCreditLimit ?: optCleanDouble(recoveryJson, "creditLimit")
                minPay = minPay ?: optCleanDouble(recoveryJson, "minimumPaymentDue")
                dueDate = dueDate ?: normalizeDateToIso(optCleanString(recoveryJson, "paymentDueDate"))
                pointsBalance = pointsBalance ?: optCleanLong(recoveryJson, "pointsBalance")
                pointsEarned = pointsEarned ?: optCleanLong(recoveryJson, "pointsEarnedThisPeriod")
                pointsRedeemed = pointsRedeemed ?: optCleanLong(recoveryJson, "pointsRedeemedThisPeriod")
                rewardProgram = rewardProgram ?: optCleanString(recoveryJson, "rewardProgram")
            }
        }

        // Derive missing creditLimit or availableCredit mathematically if the counterpart & balance are present
        val statementPeriod = optCleanString(json, "statementPeriod")
        val openingBalance = optCleanDouble(json, "openingBalance")
        val closingBalance = optCleanDouble(json, "closingBalance") ?: statementBal

        val resolvedCreditLimit = rawCreditLimit?.takeIf { it > 0.0 }
            ?: if (availCredit != null && statementBal != null && availCredit >= 0.0) {
                availCredit + statementBal
            } else null

        val resolvedAvailCredit = availCredit
            ?: if (resolvedCreditLimit != null && statementBal != null) {
                (resolvedCreditLimit - statementBal).coerceAtLeast(0.0)
            } else null

        // Smart issuer / program / network inference when partial fields extracted
        val inferredBank = bankName ?: inferBankName(cardName, rewardProgram)
        val inferredRewardProgram = rewardProgram ?: inferRewardProgram(inferredBank, cardName)
        val inferredNetwork = network ?: inferNetwork(inferredBank, cardName)

        val note = optCleanString(json, "extractionNote") ?: "Review extracted entries before importing."

        val txArray = json.optJSONArray("transactions") ?: JSONArray()
        val drafts = (0 until txArray.length()).mapNotNull { idx ->
            val item = txArray.optJSONObject(idx) ?: return@mapNotNull null
            val rawDesc = optCleanString(item, "originalDescription") ?: item.optString("merchant", "").trim()
            val cleanMerchant = optCleanString(item, "merchant") ?: rawDesc
            val amount = optCleanDouble(item, "amount") ?: -1.0
            if (cleanMerchant.isBlank() || amount <= 0.0) return@mapNotNull null
            val rawDate = optCleanString(item, "date")
            val rawPost = optCleanString(item, "postingDate")
            val normDate = (normalizeDateToIso(rawDate) ?: rawDate ?: CardWiseEngine.todayIso()).take(20)
            val normPost = (normalizeDateToIso(rawPost) ?: normDate).take(20)
            val normCat = CardCategories.normalize(item.optString("category", "OTHER"))
            val normType = CardTransactionTypes.normalize(item.optString("type", "PURCHASE"))
            val pending = item.optBoolean("pending", false)
            val normalizedName = ExpenseIntelligenceEngine.normalizeMerchantName(cleanMerchant)

            ExtractedTransactionDraft(
                merchant = normalizedName.take(100),
                originalDescription = rawDesc.take(220),
                amount = amount,
                date = normDate,
                postingDate = normPost,
                category = normCat,
                type = normType,
                pending = pending,
                needsReview = normCat == "OTHER",
                selected = true
            )
        }

        return ExtractedStatementDraft(
            fileName = fileName,
            fileFormat = format,
            fileHash = fileHash,
            bankName = inferredBank,
            cardName = cardName,
            lastFourDigits = lastFour,
            network = inferredNetwork,
            currency = currency,
            cardholderName = cardholderName,
            statementPeriod = statementPeriod,
            openingBalance = openingBalance,
            closingBalance = closingBalance,
            creditLimit = resolvedCreditLimit,
            availableCredit = resolvedAvailCredit,
            statementBalance = statementBal,
            minimumPaymentDue = minPay,
            paymentDueDate = dueDate,
            pointsBalance = pointsBalance,
            pointsEarnedThisPeriod = pointsEarned,
            pointsRedeemedThisPeriod = pointsRedeemed,
            rewardProgram = inferredRewardProgram,
            transactions = drafts,
            extractionNote = note
        )
    }

    private suspend fun extractSummaryFromRenderedPages(
        fileBytes: ByteArray,
        fileName: String,
        summaryHints: String
    ): JSONObject? {
        val summaryBitmaps = renderSummaryPageBitmaps(fileBytes)
        if (summaryBitmaps.isEmpty()) return null
        return try {
            val prompt = content {
                summaryBitmaps.forEach { bmp -> image(bmp) }
                text(
                    "Extract ONLY the card metadata, Account Summary, and Rewards Summary from these statement summary page images ($fileName).\n" +
                        "$summaryHints\n" +
                        "Pay special attention to boxes titled 'ACCOUNT SUMMARY', 'Credit Limit', 'Revolving Credit limit', 'REWARDS SUMMARY', 'Total points available for redemption', 'Rewards Balance', and 'ThankYou Member Available Point Balance'."
                )
            }
            val jsonText = executeStructuredPrompt(prompt, primarySummaryModel, fallbackSummaryModel)
            if (jsonText.isBlank()) null else JSONObject(jsonText)
        } finally {
            summaryBitmaps.forEach { bmp ->
                if (!bmp.isRecycled) bmp.recycle()
            }
        }
    }

    private suspend fun executeStructuredPrompt(
        prompt: Content,
        primary: GenerativeModel,
        fallback: GenerativeModel
    ): String {
        return try {
            runWithFallback(primary, fallback) { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    sb.append(chunk.text.orEmpty())
                }
                sb.toString()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (isAppCheckOrAuthError(e)) throw e
            Log.w(TAG, "Streaming structured prompt failed (${e.javaClass.simpleName}: ${e.message}); trying unary fallback", e)
            withTimeout(FALLBACK_TIMEOUT_MS) {
                fallback.generateContent(prompt).text.orEmpty()
            }
        }
    }

    private suspend fun extractPdfWithFailover(fileBytes: ByteArray, instruction: String): String {
        val directPrompt = content {
            inlineData(fileBytes, "application/pdf")
            text(instruction)
        }
        val directResult = try {
            executeStructuredPrompt(directPrompt, primaryStatementModel, fallbackStatementModel)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (isAppCheckOrAuthError(e)) throw e
            Log.w(TAG, "Direct PDF ingestion failed (${e.javaClass.simpleName}: ${e.message}); falling back to rendered page images", e)
            null
        }

        if (!directResult.isNullOrBlank()) {
            val parsedDirect = runCatching { JSONObject(directResult) }.getOrNull()
            val txCount = parsedDirect?.optJSONArray("transactions")?.length() ?: 0
            val hasBalance = parsedDirect?.let { optCleanDouble(it, "statementBalance") != null } ?: false
            if (txCount > 0 || hasBalance) {
                return directResult
            }
            Log.w(TAG, "Direct PDF extraction returned sparse JSON (tx=$txCount, hasBalance=$hasBalance); retrying via rendered page images")
        }

        val pageBitmaps = renderPdfPagesToBitmaps(fileBytes, maxPages = 8, targetWidth = 1400)
        if (pageBitmaps.isEmpty()) {
            return directResult ?: throw IllegalStateException("Unable to read PDF pages.")
        }
        return try {
            val imagePrompt = content {
                pageBitmaps.forEach { bmp -> image(bmp) }
                text(instruction)
            }
            executeStructuredPrompt(imagePrompt, primaryStatementModel, fallbackStatementModel)
        } finally {
            pageBitmaps.forEach { bmp ->
                if (!bmp.isRecycled) bmp.recycle()
            }
        }
    }

    private suspend fun renderSummaryPageBitmaps(fileBytes: ByteArray): List<Bitmap> = withContext(Dispatchers.IO) {
        val cacheDir = appContext?.cacheDir ?: return@withContext emptyList()
        var tempFile: File? = null
        var pfd: ParcelFileDescriptor? = null
        var renderer: PdfRenderer? = null
        val bitmaps = mutableListOf<Bitmap>()
        try {
            tempFile = File.createTempFile("cardwise_sum_", ".pdf", cacheDir)
            tempFile.writeBytes(fileBytes)
            pfd = ParcelFileDescriptor.open(tempFile, ParcelFileDescriptor.MODE_READ_ONLY)
            renderer = PdfRenderer(pfd)
            val total = renderer.pageCount
            if (total <= 0) return@withContext emptyList()
            val pageIndices = linkedSetOf(0).apply {
                if (total > 1) add(1)
                if (total > 2) add(total - 1)
            }
            for (idx in pageIndices) {
                renderer.openPage(idx).use { page ->
                    val targetWidth = 1550
                    val scale = targetWidth.toFloat() / page.width.coerceAtLeast(1)
                    val targetHeight = (page.height * scale).toInt().coerceIn(500, 2600)
                    val bitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bitmap)
                    canvas.drawColor(Color.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bitmaps.add(bitmap)
                }
            }
            bitmaps
        } catch (e: Exception) {
            Log.e(TAG, "Summary page rendering failed", e)
            bitmaps.forEach { if (!it.isRecycled) it.recycle() }
            emptyList()
        } finally {
            try { renderer?.close() } catch (_: Exception) {}
            try { pfd?.close() } catch (_: Exception) {}
            try { tempFile?.delete() } catch (_: Exception) {}
        }
    }

    private suspend fun renderPdfPagesToBitmaps(
        fileBytes: ByteArray,
        maxPages: Int = 8,
        targetWidth: Int = 1400
    ): List<Bitmap> = withContext(Dispatchers.IO) {
        val cacheDir = appContext?.cacheDir ?: return@withContext emptyList()
        var tempFile: File? = null
        var pfd: ParcelFileDescriptor? = null
        var renderer: PdfRenderer? = null
        val bitmaps = mutableListOf<Bitmap>()
        try {
            tempFile = File.createTempFile("cardwise_stmt_", ".pdf", cacheDir)
            tempFile.writeBytes(fileBytes)
            pfd = ParcelFileDescriptor.open(tempFile, ParcelFileDescriptor.MODE_READ_ONLY)
            renderer = PdfRenderer(pfd)
            val count = renderer.pageCount.coerceAtMost(maxPages)
            for (i in 0 until count) {
                renderer.openPage(i).use { page ->
                    val scale = targetWidth.toFloat() / page.width.coerceAtLeast(1)
                    val targetHeight = (page.height * scale).toInt().coerceIn(400, 2400)
                    val bitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bitmap)
                    canvas.drawColor(Color.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bitmaps.add(bitmap)
                }
            }
            bitmaps
        } catch (e: Exception) {
            Log.e(TAG, "PdfRenderer page rendering failed", e)
            bitmaps.forEach { if (!it.isRecycled) it.recycle() }
            emptyList()
        } finally {
            try { renderer?.close() } catch (_: Exception) {}
            try { pfd?.close() } catch (_: Exception) {}
            try { tempFile?.delete() } catch (_: Exception) {}
        }
    }

    private fun optCleanString(json: JSONObject, key: String): String? {
        if (!json.has(key) || json.isNull(key)) return null
        val v = json.optString(key, "").trim()
        return if (v.isBlank() || v.equals("null", ignoreCase = true) || v.equals("nan", ignoreCase = true)) null else v
    }

    private fun optCleanDouble(json: JSONObject, key: String): Double? {
        if (!json.has(key) || json.isNull(key)) return null
        val raw = json.opt(key) ?: return null
        val num = when (raw) {
            is Number -> raw.toDouble()
            is String -> raw.replace(Regex("[^0-9.-]"), "").toDoubleOrNull()
            else -> null
        } ?: return null
        return if (num.isNaN() || num.isInfinite()) null else num
    }

    private fun optCleanLong(json: JSONObject, key: String): Long? {
        if (!json.has(key) || json.isNull(key)) return null
        val raw = json.opt(key) ?: return null
        return when (raw) {
            is Number -> {
                val d = raw.toDouble()
                if (d.isNaN() || d.isInfinite()) null else d.toLong()
            }
            is String -> {
                val cleaned = raw.replace(Regex("[^0-9.-]"), "")
                cleaned.toLongOrNull() ?: cleaned.toDoubleOrNull()?.takeIf { !it.isNaN() }?.toLong()
            }
            else -> null
        }
    }

    private fun normalizeDateToIso(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val trimmed = raw.trim()
        if (Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(trimmed)) return trimmed
        val formats = listOf(
            "MM/dd/yy", "MM/dd/yyyy", "M/d/yy", "M/d/yyyy",
            "dd/MM/yyyy", "dd/MM/yy", "dd.MM.yyyy", "dd-MM-yyyy",
            "MMM dd, yyyy", "MMM d, yyyy", "dd MMM yyyy", "MMMM dd, yyyy", "yyyy/MM/dd"
        )
        for (pattern in formats) {
            try {
                val parser = java.text.SimpleDateFormat(pattern, java.util.Locale.US).apply {
                    isLenient = false
                }
                val date = parser.parse(trimmed)
                if (date != null) {
                    return java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(date)
                }
            } catch (_: Exception) {
            }
        }
        return null
    }

    private fun inferBankName(cardName: String?, rewardProgram: String?): String? {
        val text = "${cardName.orEmpty()} ${rewardProgram.orEmpty()}".lowercase()
        return when {
            "chase" in text || "freedom" in text || "sapphire" in text || "ink" in text || "ultimate rewards" in text -> "Chase"
            "capital one" in text || "venture" in text || "savor" in text || "quicksilver" in text -> "Capital One"
            "citi" in text || "strata" in text || "thankyou" in text || "double cash" in text -> "Citi"
            "american express" in text || "amex" in text || "membership rewards" in text || "hilton" in text -> "American Express"
            "discover" in text || "cashback bonus" in text -> "Discover"
            "bank of america" in text || "bofa" in text -> "Bank of America"
            "wells fargo" in text || "autograph" in text -> "Wells Fargo"
            "hdfc" in text || "infinia" in text || "regalia" in text || "millennia" in text -> "HDFC Bank"
            "icici" in text || "amazon pay icici" in text -> "ICICI Bank"
            "sbi card" in text || "simplyclick" in text -> "SBI Card"
            "axis" in text || "magnus" in text || "atlas" in text -> "Axis Bank"
            "hsbc" in text -> "HSBC"
            "barclays" in text || "barclaycard" in text -> "Barclays"
            "monzo" in text -> "Monzo"
            "td " in text || "aeroplan" in text -> "TD Bank"
            "rbc" in text || "avion" in text -> "RBC"
            "commonwealth" in text || "commbank" in text -> "Commonwealth Bank"
            "rakuten" in text -> "Rakuten Card"
            "smbc" in text -> "SMBC"
            else -> null
        }
    }

    private fun inferRewardProgram(bankName: String?, cardName: String?): String? {
        val text = "${bankName.orEmpty()} ${cardName.orEmpty()}".lowercase()
        return when {
            "hilton" in text -> "Hilton Honors Points"
            "avios" in text -> "Avios"
            "aeroplan" in text -> "Aeroplan Points"
            "qantas" in text -> "Qantas Points"
            "hdfc" in text || "infinia" in text || "regalia" in text -> "HDFC Reward Points"
            "rakuten" in text -> "Rakuten Points"
            "chase" in text || "freedom" in text || "sapphire" in text -> "Ultimate Rewards"
            "capital one" in text || "venture" in text -> "Capital One Miles"
            "citi" in text || "strata" in text -> "ThankYou Points"
            "american express" in text || "amex" in text -> "Membership Rewards"
            "discover" in text -> "Cashback Bonus"
            else -> null
        }
    }

    private fun inferNetwork(bankName: String?, cardName: String?): String? {
        val text = "${bankName.orEmpty()} ${cardName.orEmpty()}".lowercase()
        return when {
            "rupay" in text -> "RUPAY"
            "jcb" in text -> "JCB"
            "unionpay" in text -> "UNIONPAY"
            "diners" in text -> "DINERS"
            "freedom flex" in text || "strata" in text || "savor" in text || "double cash" in text -> "MASTERCARD"
            "venture" in text || "sapphire" in text || "freedom unlimited" in text -> "VISA"
            "amex" in text || "american express" in text || "hilton" in text -> "AMEX"
            "discover" in text -> "DISCOVER"
            else -> null
        }
    }

    /**
     * Extracts structured purchase details from a receipt photo using Gemini multimodal AI.
     * Caller MUST let the user review and confirm details before saving the transaction.
     */
    suspend fun extractReceipt(
        bitmap: Bitmap,
        existingCardNames: List<String>,
        defaultCurrency: String = "USD"
    ): ExtractedReceiptDraft {
        val prompt = content {
            image(bitmap)
            text(
                "Extract purchase details from this receipt photo. " +
                    "Return merchant name, final grand total amount (positive number), ISO 4217 currency code " +
                    "(default $defaultCurrency if unclear), receipt date normalized to YYYY-MM-DD, " +
                    "best category from the allowed enum, cardLastFour ONLY if the last 4 card digits are visible, " +
                    "and a short 1-line summary of items in notes. " +
                    "Existing user cards for context: ${existingCardNames.joinToString(", ")}."
            )
        }
        val rawJson = executeStructuredPrompt(prompt, primaryReceiptModel, fallbackReceiptModel)
        if (rawJson.isBlank()) {
            throw IllegalStateException("Receipt scan returned an empty response.")
        }
        val json = JSONObject(rawJson)
        val merchant = optCleanString(json, "merchant").orEmpty()
        val amount = optCleanDouble(json, "amount")?.takeIf { it > 0.0 }
        val currency = optCleanString(json, "currency")?.uppercase()?.takeIf { it.length == 3 } ?: defaultCurrency
        val date = normalizeDateToIso(optCleanString(json, "transactionDate")) ?: CardWiseEngine.todayIso()
        val rawCat = optCleanString(json, "category") ?: "OTHER"
        val category = CardCategories.normalize(rawCat)
        val lastFour = optCleanString(json, "cardLastFour")?.filter { it.isDigit() }?.takeLast(4)?.takeIf { it.length == 4 }
        val notes = optCleanString(json, "notes").orEmpty().take(240)
        return ExtractedReceiptDraft(
            merchant = merchant,
            amount = amount,
            currency = currency,
            transactionDate = date,
            category = category,
            cardLastFour = lastFour,
            notes = notes
        )
    }
}

data class ExtractedReceiptDraft(
    val merchant: String = "",
    val amount: Double? = null,
    val currency: String = "USD",
    val transactionDate: String = "",
    val category: String = "OTHER",
    val cardLastFour: String? = null,
    val notes: String = ""
)

