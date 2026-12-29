package com.example.domain

import com.example.model.BudgetAlertNotice
import com.example.model.BudgetStatusItem
import com.example.model.CardCategories
import com.example.model.CardSpendPoint
import com.example.model.CardTransaction
import com.example.model.CardTransactionTypes
import com.example.model.CalendarDaySpend
import com.example.model.CategorySpendSlice
import com.example.model.CreditCard
import com.example.model.CumulativeSpendPoint
import com.example.model.DetectedRecurringCandidate
import com.example.model.DuplicateTransactionPair
import com.example.model.ExpenseBudget
import com.example.model.ExpenseDateRange
import com.example.model.ExpenseFilter
import com.example.model.ExpenseKpiSummary
import com.example.model.ExpenseSortOrder
import com.example.model.FixedVsVariableSummary
import com.example.model.MerchantIntelSummary
import com.example.model.MerchantRule
import com.example.model.MerchantSpendBar
import com.example.model.MonthlyCategoryComparison
import com.example.model.MonthlySpendPoint
import com.example.model.RefundFeeSummary
import com.example.model.SubscriptionItem
import com.example.model.TransactionAnomaly
import com.example.model.TransactionSplitPart
import com.example.model.WeekdaySpendPoint
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs

data class MerchantClassificationResult(
    val normalizedMerchant: String,
    val category: String,
    val subcategory: String,
    val transactionType: String,
    val businessDefault: Boolean
)

object ExpenseIntelligenceEngine {

    private val isoFormatThreadLocal = ThreadLocal.withInitial { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    private val isoFormat: SimpleDateFormat get() = isoFormatThreadLocal.get()!!
    private val monthLabelFormat = SimpleDateFormat("MMM ''yy", Locale.US)
    private val ymParseFormat = SimpleDateFormat("yyyy-MM", Locale.US)

    // --- 1. Merchant Normalization & Smart 26-Category / 12-Type Classification ---

    fun normalizeMerchantName(rawDescription: String, customRules: List<MerchantRule> = emptyList()): String {
        val trimmed = rawDescription.trim()
        if (trimmed.isBlank()) return "Unknown Merchant"
        val lower = trimmed.lowercase(Locale.US)

        customRules.firstOrNull {
            it.active && it.matchPattern.isNotBlank() && it.matchPattern.lowercase(Locale.US) in lower
        }?.let { return it.normalizedMerchant }

        return when {
            "amazon prime" in lower || "amzn prime" in lower -> "Amazon Prime"
            "amzn digital" in lower || "prime video" in lower -> "Amazon Digital"
            "amazon" in lower || "amzn mktp" in lower || "amazon.com" in lower -> "Amazon"
            "whole foods" in lower || "wholefds" in lower -> "Whole Foods Market"
            "trader joe" in lower -> "Trader Joe's"
            "h-e-b" in lower || "heb #" in lower -> "H-E-B"
            "wal-mart" in lower || "walmart" in lower || "wm supercenter" in lower -> "Walmart"
            "costco whse" in lower || "costco gas" in lower || "costco" in lower ->
                if ("gas" in lower) "Costco Gas" else "Costco Wholesale"
            "target" in lower -> "Target"
            "kroger" in lower -> "Kroger"
            "safeway" in lower -> "Safeway"
            "india bazaar" in lower -> "India Bazaar"
            "starbucks" in lower -> "Starbucks"
            "chipotle" in lower -> "Chipotle"
            "chick-fil-a" in lower -> "Chick-fil-A"
            "uber eats" in lower || "ubereats" in lower -> "Uber Eats"
            "uber trip" in lower || "uber *trip" in lower || lower.startsWith("uber ") -> "Uber"
            "lyft" in lower -> "Lyft"
            "doordash" in lower -> "DoorDash"
            "shell" in lower -> "Shell"
            "chevron" in lower -> "Chevron"
            "exxon" in lower -> "ExxonMobil"
            "netflix" in lower -> "Netflix"
            "spotify" in lower -> "Spotify"
            "apple.com/bill" in lower || "icloud" in lower -> "Apple Services"
            "apple store" in lower -> "Apple Store"
            "best buy" in lower -> "Best Buy"
            "home depot" in lower -> "The Home Depot"
            "lowe's" in lower || "lowes" in lower -> "Lowe's"
            "ikea" in lower -> "IKEA"
            "marriott" in lower || "courtyard" in lower || "westin" in lower || "sheraton" in lower -> "Marriott"
            "hilton" in lower || "hampton inn" in lower || "doubletree" in lower -> "Hilton"
            "airbnb" in lower -> "Airbnb"
            "delta air" in lower || "delta.com" in lower -> "Delta Air Lines"
            "united air" in lower || "united.com" in lower -> "United Airlines"
            "american air" in lower || "aa.com" in lower -> "American Airlines"
            "southwest" in lower -> "Southwest Airlines"
            "cvs" in lower -> "CVS Pharmacy"
            "walgreens" in lower -> "Walgreens"
            "unitedhealth" in lower -> "UnitedHealthcare"
            "geico" in lower -> "GEICO"
            "progressive" in lower -> "Progressive"
            "state farm" in lower -> "State Farm"
            "verizon" in lower -> "Verizon"
            "at&t" in lower || "att*" in lower -> "AT&T"
            "t-mobile" in lower -> "T-Mobile"
            "comcast" in lower || "xfinity" in lower -> "Xfinity"
            "amc " in lower || "amc theatres" in lower -> "AMC Theatres"
            "ticketmaster" in lower -> "Ticketmaster"
            "equinox" in lower -> "Equinox"
            "planet fitness" in lower -> "Planet Fitness"
            "la fitness" in lower -> "LA Fitness"
            "google one" in lower || "google *one" in lower -> "Google One"
            "openai" in lower || "chatgpt" in lower -> "OpenAI ChatGPT"
            "adobe" in lower -> "Adobe Creative Cloud"
            "swiggy" in lower -> "Swiggy"
            "zomato" in lower -> "Zomato"
            "blinkit" in lower -> "Blinkit"
            "zepto" in lower -> "Zepto"
            "bigbasket" in lower -> "BigBasket"
            "flipkart" in lower -> "Flipkart"
            "tesco" in lower -> "Tesco"
            "sainsbury" in lower -> "Sainsbury's"
            "pret a manger" in lower || "pret " in lower -> "Pret A Manger"
            "deliveroo" in lower -> "Deliveroo"
            "tfl " in lower || "transport for london" in lower -> "TfL London"
            "grab" in lower -> "Grab"
            "careem" in lower -> "Careem"
            "talabat" in lower -> "Talabat"
            "revolut" in lower -> "Revolut"
            "wise " in lower -> "Wise"
            "online payment" in lower || "payment thank you" in lower -> "Credit Card Payment"
            else -> cleanupMerchantTokens(trimmed)
        }
    }

    private fun cleanupMerchantTokens(raw: String): String {
        val noCode = raw
            .replace(Regex("\\*[A-Z0-9]{4,}"), " ")
            .replace(Regex("#\\d+"), "")
            .replace(Regex("\\b(?:TX|CA|NY|WA|FL|IL|CO|IN|MA|NJ|VA|GA|NC|AZ|OH)\\b$"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (noCode.isBlank()) return raw.take(60)
        return noCode.split(" ")
            .filter { it.isNotBlank() }
            .take(5)
            .joinToString(" ") { word ->
                if (word.length <= 3 && word.all { it.isUpperCase() }) word
                else word.lowercase(Locale.US).replaceFirstChar { it.uppercase() }
            }.take(80)
    }

    fun classifyAndNormalize(
        rawDescription: String,
        explicitCategory: String? = null,
        explicitType: String? = null,
        customRules: List<MerchantRule> = emptyList()
    ): MerchantClassificationResult {
        val lower = rawDescription.lowercase(Locale.US)

        // Check custom rules first
        val matchingRule = customRules.firstOrNull {
            it.active && it.matchPattern.isNotBlank() && it.matchPattern.lowercase(Locale.US) in lower
        }

        val normalizedType = explicitType?.let { CardTransactionTypes.normalize(it) } ?: inferTransactionType(lower)
        val normalizedMerchant = normalizeMerchantName(rawDescription, customRules)

        if (matchingRule != null) {
            return MerchantClassificationResult(
                normalizedMerchant = matchingRule.normalizedMerchant,
                category = CardCategories.normalize(matchingRule.defaultCategory),
                subcategory = matchingRule.defaultSubcategory,
                transactionType = normalizedType,
                businessDefault = matchingRule.businessDefault
            )
        }

        val normalizedExplicitCat = explicitCategory?.takeIf { it.isNotBlank() }?.let {
            val norm = CardCategories.normalize(it)
            if (norm != "OTHER" || it.equals("OTHER", ignoreCase = true)) norm else null
        }

        val smartCategory = normalizedExplicitCat ?: inferCategory26(lower, normalizedMerchant)

        return MerchantClassificationResult(
            normalizedMerchant = normalizedMerchant,
            category = smartCategory,
            subcategory = inferSubcategory(lower, smartCategory),
            transactionType = normalizedType,
            businessDefault = "aws" in lower || "adobe" in lower || "linkedin" in lower || "wework" in lower
        )
    }

    fun inferTransactionType(lowerDesc: String): String = when {
        "payment thank you" in lowerDesc || "online payment" in lowerDesc || "autopay" in lowerDesc ||
            "credit card payment" in lowerDesc || "payment - web" in lowerDesc -> "CREDIT_CARD_PAYMENT"
        "annual fee" in lowerDesc || "membership fee" in lowerDesc -> "ANNUAL_FEE"
        "late fee" in lowerDesc || "late payment fee" in lowerDesc -> "LATE_PAYMENT_FEE"
        "foreign transaction fee" in lowerDesc || "fx fee" in lowerDesc -> "FOREIGN_TRANSACTION_FEE"
        "interest charge" in lowerDesc || "finance charge" in lowerDesc -> "INTEREST_CHARGE"
        "cash advance" in lowerDesc -> "CASH_ADVANCE"
        "balance transfer" in lowerDesc -> "BALANCE_TRANSFER"
        "cashback" in lowerDesc || "reward credit" in lowerDesc || "statement credit" in lowerDesc -> "CASHBACK_REWARD_CREDIT"
        "reversal" in lowerDesc -> "REVERSAL"
        "refund" in lowerDesc || "return credit" in lowerDesc -> "REFUND"
        "adjustment" in lowerDesc -> "ADJUSTMENT"
        else -> "PURCHASE"
    }

    fun inferCategory26(lowerDesc: String, normalizedMerchant: String = ""): String {
        val text = "$lowerDesc ${normalizedMerchant.lowercase(Locale.US)}"
        return when {
            // Walmart & Costco transaction-aware split
            ("walmart" in text || "wm supercenter" in text) && ("grocery" in text || "market" in text) -> "GROCERIES"
            ("walmart" in text || "wm supercenter" in text) -> "SHOPPING"
            ("costco" in text) && ("gas" in text) -> "FUEL_GAS"
            ("costco" in text) -> "GROCERIES"

            // Groceries
            listOf("whole foods", "trader joe", "kroger", "safeway", "h-e-b", "heb", "aldi", "lidl", "publix", "sprouts", "wegmans", "india bazaar", "fresh market", "supermarket", "grocery", "tesco", "sainsbury", "waitrose", "carrefour", "rewe", "bigbasket", "blinkit", "zepto", "fairprice", "woolworths", "coles", "loblaws").any { it in text } -> "GROCERIES"
            // Fuel & Gas
            listOf("shell", "chevron", "exxon", "mobil", "bp ", "sunoco", "gas", "fuel", "ev charging", "supercharger", "petrol", "indian oil", "bharat petroleum").any { it in text } -> "FUEL_GAS"
            // Airlines
            listOf("delta", "united air", "american air", "southwest", "jetblue", "alaska air", "lufthansa", "emirates", "british airways", "air france", "singapore airlines", "air india", "indigo", "jal ", "ana ", "qantas", "air canada", "airlines", "flight").any { it in text } -> "AIRLINES"
            // Hotels & Accommodation
            listOf("marriott", "hilton", "hyatt", "ihg", "airbnb", "vrbo", "hotel", "inn", "resort", "lodging", "taj ", "oberoi", "accor").any { it in text } -> "HOTELS_ACCOMMODATION"
            // Transportation
            listOf("uber trip", "uber", "lyft", "taxi", "metro", "transit", "mta", "bart", "toll", "parking", "amtrak", "tfl", "oyster", "suica", "pasmo", "grab", "ola ", "careem", "eurostar", "shinkansen").any { it in text } -> "TRANSPORTATION"
            // Travel (general booking / cruises / car rental)
            listOf("expedia", "booking.com", "hertz", "enterprise", "avis", "tsa precheck", "global entry", "travel", "makemytrip", "cleartrip").any { it in text } -> "TRAVEL"
            // Restaurants & Dining
            listOf("starbucks", "chipotle", "restaurant", "cafe", "coffee", "dining", "doordash", "ubereats", "grubhub", "swiggy", "zomato", "deliveroo", "pret", "tim hortons", "bistro", "pizza", "taco", "braums", "chowrastha", "snack", "bakery", "grill", "sushi").any { it in text } -> "RESTAURANTS_DINING"
            // Subscriptions
            listOf("netflix", "spotify", "hulu", "disney+", "icloud", "apple.com/bill", "google one", "adobe", "chatgpt", "openai", "youtube", "patreon", "subscription", "amazon prime").any { it in text } -> "SUBSCRIPTIONS"
            // Electronics
            listOf("apple store", "best buy", "micro center", "newegg", "b&h photo", "samsung", "electronics", "croma", "bic camera", "yodobashi", "currys").any { it in text } -> "ELECTRONICS"
            // Clothing & Fashion
            listOf("nike", "nordstrom", "zara", "uniqlo", "lululemon", "gap", "old navy", "h&m", "sephora", "macys", "apparel", "clothing", "marks & spencer", "selfridges").any { it in text } -> "CLOTHING_FASHION"
            // Home & Furniture
            listOf("home depot", "lowe's", "lowes", "ikea", "wayfair", "crate & barrel", "pottery barn", "bed bath", "furniture", "hardware", "b&q", "bunnings").any { it in text } -> "HOME_FURNITURE"
            // Shopping
            listOf("amazon", "amzn", "target", "etsy", "ebay", "shop", "store", "flipkart", "myntra", "rakuten", "argos", "john lewis").any { it in text } -> "SHOPPING"
            // Movies & Events
            listOf("amc ", "regal", "cinemark", "cinema", "ticketmaster", "stubhub", "live nation", "concert", "theater", "movie").any { it in text } -> "MOVIES_EVENTS"
            // Entertainment
            listOf("playstation", "xbox", "nintendo", "steam", "bowling", "arcade", "golf", "andretti").any { it in text } -> "ENTERTAINMENT"
            // Pharmacy
            listOf("cvs", "walgreens", "rite aid", "pharmacy").any { it in text } -> "PHARMACY"
            // Healthcare & Medical
            listOf("hospital", "clinic", "dental", "dentist", "optometry", "medical", "quest diag", "doctor", "urgent care").any { it in text } -> "HEALTHCARE_MEDICAL"
            // Insurance
            listOf("geico", "progressive", "state farm", "allstate", "liberty mutual", "unitedhealth", "aetna", "cigna", "blue cross", "insurance").any { it in text } -> "INSURANCE"
            // Internet & Mobile
            listOf("verizon", "at&t", "t-mobile", "comcast", "xfinity", "spectrum", "fiber", "wireless", "mobile").any { it in text } -> "INTERNET_MOBILE"
            // Utilities
            listOf("electric", "power", "water", "txu", "coned", "pg&e", "sewer", "utility", "energy").any { it in text } -> "UTILITIES"
            // Education
            listOf("university", "college", "tuition", "coursera", "udemy", "school", "books", "pearson").any { it in text } -> "EDUCATION"
            // Automotive
            listOf("autozone", "jiffy lube", "discount tire", "firestone", "car wash", "auto service", "toyota", "honda", "tesla service").any { it in text } -> "AUTOMOTIVE"
            // Fitness & Gym
            listOf("equinox", "planet fitness", "la fitness", "orangetheory", "peloton", "ymca", "gym", "crossfit").any { it in text } -> "FITNESS_GYM"
            // Personal Care
            listOf("salon", "barber", "spa", "ulta", "massage", "nails", "grooming").any { it in text } -> "PERSONAL_CARE"
            // Government & Taxes
            listOf("irs", "dmv", "tax", "passport", "city of", "county", "court", "treasury", "usps").any { it in text } -> "GOVERNMENT_TAXES"
            // Professional Services
            listOf("turbotax", "cpa", "attorney", "legal", "consulting", "accounting", "notary").any { it in text } -> "PROFESSIONAL_SERVICES"
            else -> "OTHER"
        }
    }

    private fun inferSubcategory(lowerDesc: String, category: String): String = when {
        category == "SHOPPING" && "amazon" in lowerDesc -> "Online Marketplace"
        category == "GROCERIES" && "costco" in lowerDesc -> "Warehouse Club"
        category == "RESTAURANTS_DINING" && ("starbucks" in lowerDesc || "coffee" in lowerDesc) -> "Coffee & Cafe"
        category == "RESTAURANTS_DINING" && ("doordash" in lowerDesc || "ubereats" in lowerDesc) -> "Food Delivery"
        else -> ""
    }

    // --- 2. Split Transaction Helpers ---

    fun parseSplits(tx: CardTransaction): List<TransactionSplitPart> {
        if (tx.splitJson.isBlank()) {
            return listOf(TransactionSplitPart(CardCategories.normalize(tx.category), tx.amount))
        }
        return runCatching {
            val regex = Regex("""\{\s*"category"\s*:\s*"([^"]+)"\s*,\s*"amount"\s*:\s*([0-9.]+)\s*\}""")
            val parsed = regex.findAll(tx.splitJson).mapNotNull { m ->
                val cat = CardCategories.normalize(m.groupValues[1])
                val amt = m.groupValues[2].toDoubleOrNull() ?: 0.0
                if (amt > 0.0) TransactionSplitPart(cat, amt) else null
            }.toList()
            if (parsed.isEmpty()) listOf(TransactionSplitPart(CardCategories.normalize(tx.category), tx.amount))
            else parsed
        }.getOrElse {
            listOf(TransactionSplitPart(CardCategories.normalize(tx.category), tx.amount))
        }
    }

    fun encodeSplits(parts: List<TransactionSplitPart>): String {
        val clean = parts.filter { it.amount > 0.0 }
        if (clean.size <= 1) return ""
        return clean.joinToString(prefix = "[", postfix = "]", separator = ",") { p ->
            """{"category":"${CardCategories.normalize(p.category)}","amount":${"%.2f".format(Locale.US, p.amount)}}"""
        }
    }

    // --- 3. Strict Financial Calculation Rules & Filtering ---

    fun findDuplicateForDraft(
        merchant: String,
        originalDescription: String,
        amount: Double,
        date: String,
        pending: Boolean,
        existingTransactions: List<CardTransaction>
    ): String? {
        for (tx in existingTransactions) {
            if (tx.deletedAudit) continue
            val sameAmount = abs(tx.amount - amount) < 0.01
            if (!sameAmount) continue
            val days = daysBetween(tx.transactionDate, date)
            val sameMerch = tx.merchant.equals(merchant, ignoreCase = true) ||
                (originalDescription.isNotBlank() && tx.originalDescription.equals(originalDescription, ignoreCase = true)) ||
                merchantTokenOverlap(tx.merchant, merchant)
            if (!sameMerch) continue

            if (days == 0L) return "Matches existing ${tx.transactionDate} transaction at ${tx.merchant}"
            if (days <= 3L && (pending || tx.pendingStatus == "PENDING")) {
                return "Matches pending/posted charge on ${tx.transactionDate} (${days}d apart)"
            }
            if (days <= 2L) return "Potential duplicate within 48h (${tx.transactionDate})"
        }
        return null
    }

    fun detectDuplicatePairs(transactions: List<CardTransaction>): List<DuplicateTransactionPair> {
        val active = transactions.filter { !it.deletedAudit && it.alertStatus != "DISMISSED" && it.alertStatus != "LEGITIMATE" }
            .sortedByDescending { it.transactionDate }
        val fmt = isoFormat
        val epochMs = LongArray(active.size) { idx ->
            runCatching { fmt.parse(active[idx].transactionDate)?.time ?: Long.MIN_VALUE }.getOrDefault(Long.MIN_VALUE)
        }
        val maxWindowMs = TimeUnit.DAYS.toMillis(4L)
        val pairs = mutableListOf<DuplicateTransactionPair>()
        val used = mutableSetOf<String>()
        for (i in active.indices) {
            val a = active[i]
            val tA = epochMs[i]
            if (tA == Long.MIN_VALUE) continue
            for (j in i + 1 until active.size) {
                val tB = epochMs[j]
                if (tB == Long.MIN_VALUE) continue
                // active is sorted descending by ISO date; stop inner scan once outside the 3-day window.
                if (tA - tB > maxWindowMs) break
                val b = active[j]
                if (a.cardId != b.cardId) continue
                if (abs(a.amount - b.amount) >= 0.01) continue
                val days = TimeUnit.MILLISECONDS.toDays(abs(tA - tB))
                if (days > 3L) continue
                val merchMatch = a.merchant.equals(b.merchant, ignoreCase = true) ||
                    merchantTokenOverlap(a.merchant, b.merchant)
                if (!merchMatch) continue
                val pairKey = if (a.id <= b.id) "${a.id}|${b.id}" else "${b.id}|${a.id}"
                if (!used.add(pairKey)) continue

                val isPendingPosted = a.pendingStatus != b.pendingStatus
                val reason = when {
                    isPendingPosted -> "Pending vs posted charge (${a.transactionDate} vs ${b.transactionDate}) for ${CardWiseEngine.formatMoney(a.amount, a.currency)}"
                    days == 0L -> "Identical amount ${CardWiseEngine.formatMoney(a.amount, a.currency)} at ${a.merchant} on ${a.transactionDate}"
                    else -> "Repeated ${CardWiseEngine.formatMoney(a.amount, a.currency)} at ${a.merchant} within ${days}d"
                }
                pairs.add(
                    DuplicateTransactionPair(
                        primary = a,
                        duplicate = b,
                        reason = reason,
                        confidenceLabel = if (days == 0L || isPendingPosted) "HIGH" else "MEDIUM"
                    )
                )
            }
        }
        return pairs
    }

    private fun merchantTokenOverlap(a: String, b: String): Boolean {
        val tA = a.lowercase(Locale.US).split(Regex("[^a-z0-9]+")).filter { it.length >= 3 }.toSet()
        val tB = b.lowercase(Locale.US).split(Regex("[^a-z0-9]+")).filter { it.length >= 3 }.toSet()
        if (tA.isEmpty() || tB.isEmpty()) return false
        return tA.intersect(tB).isNotEmpty()
    }

    fun filterTransactions(
        transactions: List<CardTransaction>,
        cards: List<CreditCard>,
        filter: ExpenseFilter
    ): List<CardTransaction> {
        val cardMap = cards.associateBy { it.id }
        val (startDate, endDate) = resolveDateBounds(filter)
        val q = filter.searchQuery.trim().lowercase(Locale.US)

        val filtered = transactions.filter { tx ->
            if (tx.deletedAudit) return@filter false
            if (!filter.includeExcluded && tx.excludeFromAnalytics) return@filter false
            if (filter.onlyNeedsReview && tx.reviewed && tx.category != "OTHER") return@filter false
            if (filter.businessOnly && !tx.businessExpense) return@filter false

            if (filter.selectedCardIds.isNotEmpty() && tx.cardId !in filter.selectedCardIds) return@filter false

            val bank = tx.bankName.ifBlank { cardMap[tx.cardId]?.bankName.orEmpty() }
            if (filter.selectedBanks.isNotEmpty() && bank !in filter.selectedBanks) return@filter false

            val normCat = CardCategories.normalize(tx.category)
            if (filter.selectedCategories.isNotEmpty()) {
                val splitCats = parseSplits(tx).map { it.category }.toSet()
                if (normCat !in filter.selectedCategories && splitCats.intersect(filter.selectedCategories).isEmpty()) {
                    return@filter false
                }
            }

            val normType = CardTransactionTypes.normalize(tx.transactionType)
            if (filter.selectedTypes.isNotEmpty() && normType !in filter.selectedTypes) return@filter false

            if (startDate != null && tx.transactionDate.isNotBlank() && tx.transactionDate < startDate) return@filter false
            if (endDate != null && tx.transactionDate.isNotBlank() && tx.transactionDate > endDate) return@filter false

            if (filter.minAmount != null && tx.amount < filter.minAmount) return@filter false
            if (filter.maxAmount != null && tx.amount > filter.maxAmount) return@filter false

            if (q.isNotBlank()) {
                val hay = "${tx.merchant} ${tx.originalDescription} ${tx.cardName} ${tx.notes} ${tx.tagsCsv} ${CardCategories.displayLabel(tx.category)}".lowercase(Locale.US)
                if (q !in hay) return@filter false
            }
            true
        }

        return when (filter.sortOrder) {
            ExpenseSortOrder.DATE_DESC -> filtered.sortedByDescending { it.transactionDate }
            ExpenseSortOrder.DATE_ASC -> filtered.sortedBy { it.transactionDate }
            ExpenseSortOrder.AMOUNT_DESC -> filtered.sortedByDescending { it.amount }
            ExpenseSortOrder.AMOUNT_ASC -> filtered.sortedBy { it.amount }
        }
    }

    private fun resolveDateBounds(filter: ExpenseFilter): Pair<String?, String?> {
        val today = CardWiseEngine.todayIso()
        val cal = Calendar.getInstance()
        return when (filter.dateRange) {
            ExpenseDateRange.ALL_TIME -> null to null
            ExpenseDateRange.THIS_MONTH -> {
                val ym = today.take(7)
                "$ym-01" to "$ym-31"
            }
            ExpenseDateRange.LAST_MONTH -> {
                cal.add(Calendar.MONTH, -1)
                val ym = SimpleDateFormat("yyyy-MM", Locale.US).format(cal.time)
                "$ym-01" to "$ym-31"
            }
            ExpenseDateRange.LAST_3_MONTHS -> {
                cal.add(Calendar.MONTH, -3)
                isoFormat.format(cal.time) to today
            }
            ExpenseDateRange.LAST_6_MONTHS -> {
                cal.add(Calendar.MONTH, -6)
                isoFormat.format(cal.time) to today
            }
            ExpenseDateRange.THIS_YEAR -> {
                val y = today.take(4)
                "$y-01-01" to "$y-12-31"
            }
            ExpenseDateRange.CUSTOM -> {
                filter.customStartDate.takeIf { it.isNotBlank() } to filter.customEndDate.takeIf { it.isNotBlank() }
            }
        }
    }

    /**
     * Enforces Financial Rules #1–#12:
     * - Only PURCHASE counts as gross spend.
     * - REFUND & REVERSAL reduce net spend cleanly without hiding refunds.
     * - CREDIT_CARD_PAYMENT never counts as spending.
     * - Fees & Interest tracked separately.
     * - Cash Advance & Balance Transfer excluded from ordinary spending.
     */
    fun txAmountIn(
        tx: CardTransaction,
        displayCurrency: String = "USD",
        fxRatesFromUsd: Map<String, Double> = emptyMap(),
        usdToInrRate: Double = 84.50
    ): Double = GlobalCurrencyFormatter.convert(
        amount = tx.amount,
        fromCurrency = tx.currency.ifBlank { "USD" },
        toCurrency = displayCurrency,
        ratesFromUsd = fxRatesFromUsd,
        usdToInrRate = usdToInrRate
    )

    fun computeKpiSummary(
        transactions: List<CardTransaction>,
        customRules: List<MerchantRule> = emptyList(),
        displayCurrency: String = "USD",
        fxRatesFromUsd: Map<String, Double> = emptyMap(),
        usdToInrRate: Double = 84.50
    ): ExpenseKpiSummary {
        val conv = { tx: CardTransaction -> txAmountIn(tx, displayCurrency, fxRatesFromUsd, usdToInrRate) }
        val active = transactions.filter { !it.deletedAudit && !it.excludeFromAnalytics }
        val purchases = active.filter { CardTransactionTypes.isPurchaseSpending(it.transactionType) }
        val reductions = active.filter { CardTransactionTypes.isSpendReduction(it.transactionType) }
        val payments = active.filter { CardTransactionTypes.isPayment(it.transactionType) }
        val fees = active.filter { CardTransactionTypes.isFeeOrInterest(it.transactionType) }
        val debtMoves = active.filter { CardTransactionTypes.isNonSpendingDebtMove(it.transactionType) }
        val rewards = active.filter { CardTransactionTypes.normalize(it.transactionType) == "CASHBACK_REWARD_CREDIT" }

        val gross = purchases.sumOf(conv)
        val refunds = reductions.sumOf(conv)
        val net = (gross - refunds).coerceAtLeast(0.0)

        val today = CardWiseEngine.todayIso()
        val thisYm = today.take(7)
        val thisYear = today.take(4)

        val monthGross = purchases.filter { it.transactionDate.startsWith(thisYm) }.sumOf(conv)
        val monthRef = reductions.filter { it.transactionDate.startsWith(thisYm) }.sumOf(conv)
        val yearGross = purchases.filter { it.transactionDate.startsWith(thisYear) }.sumOf(conv)
        val yearRef = reductions.filter { it.transactionDate.startsWith(thisYear) }.sumOf(conv)

        val topCat = computeCategoryBreakdown(active, displayCurrency, fxRatesFromUsd, usdToInrRate).firstOrNull()?.category
        val topMerch = computeTopMerchants(active, customRules, limit = 1, displayCurrency, fxRatesFromUsd, usdToInrRate).firstOrNull()?.merchant

        return ExpenseKpiSummary(
            grossPurchaseSpend = gross,
            refundsAndReversals = refunds,
            netPurchaseSpend = net,
            totalPaymentsMade = payments.sumOf(conv),
            totalFeesAndInterest = fees.sumOf(conv),
            cashAdvancesAndTransfers = debtMoves.sumOf(conv),
            cashbackAndRewardCredits = rewards.sumOf(conv),
            transactionCount = active.size,
            purchaseCount = purchases.size,
            thisMonthNetSpend = (monthGross - monthRef).coerceAtLeast(0.0),
            thisYearNetSpend = (yearGross - yearRef).coerceAtLeast(0.0),
            largestPurchase = purchases.maxByOrNull(conv),
            averagePurchase = if (purchases.isNotEmpty()) gross / purchases.size else 0.0,
            topCategory = topCat,
            topMerchant = topMerch
        )
    }

    // --- 4. All 10 Analytics Chart Data Builders ---

    // Chart 1: Monthly Spending Trend (Current vs Prior Year)
    fun buildMonthlySpendingTrend(
        transactions: List<CardTransaction>,
        monthsBack: Int = 6,
        displayCurrency: String = "USD",
        fxRatesFromUsd: Map<String, Double> = emptyMap(),
        usdToInrRate: Double = 84.50
    ): List<MonthlySpendPoint> {
        val active = transactions.filter { !it.deletedAudit && !it.excludeFromAnalytics }
        val byYm = mutableMapOf<String, Double>()
        active.forEach { tx ->
            val ym = tx.transactionDate.take(7)
            if (ym.length != 7) return@forEach
            val amt = txAmountIn(tx, displayCurrency, fxRatesFromUsd, usdToInrRate)
            val signed = when {
                CardTransactionTypes.isPurchaseSpending(tx.transactionType) -> amt
                CardTransactionTypes.isSpendReduction(tx.transactionType) -> -amt
                else -> 0.0
            }
            if (signed != 0.0) byYm[ym] = (byYm[ym] ?: 0.0) + signed
        }

        val anchorYm = byYm.keys.maxOrNull() ?: CardWiseEngine.todayIso().take(7)
        val anchorDate = runCatching { ymParseFormat.parse(anchorYm) }.getOrNull() ?: Calendar.getInstance().time
        val points = mutableListOf<MonthlySpendPoint>()
        for (offset in (monthsBack - 1) downTo 0) {
            val c = Calendar.getInstance().apply {
                time = anchorDate
                add(Calendar.MONTH, -offset)
            }
            val ym = ymParseFormat.format(c.time)
            val prevYearCal = Calendar.getInstance().apply {
                time = c.time
                add(Calendar.YEAR, -1)
            }
            val prevYm = ymParseFormat.format(prevYearCal.time)
            points.add(
                MonthlySpendPoint(
                    yearMonth = ym,
                    label = monthLabelFormat.format(c.time),
                    currentAmount = (byYm[ym] ?: 0.0).coerceAtLeast(0.0),
                    priorYearAmount = (byYm[prevYm] ?: 0.0).coerceAtLeast(0.0)
                )
            )
        }
        return points
    }

    // Chart 2: Expense Category Breakdown (Split-aware, Purchases minus Refunds)
    fun computeCategoryBreakdown(
        transactions: List<CardTransaction>,
        displayCurrency: String = "USD",
        fxRatesFromUsd: Map<String, Double> = emptyMap(),
        usdToInrRate: Double = 84.50
    ): List<CategorySpendSlice> {
        val totals = mutableMapOf<String, Double>()
        val counts = mutableMapOf<String, Int>()
        transactions.filter { !it.deletedAudit && !it.excludeFromAnalytics }.forEach { tx ->
            val mult = when {
                CardTransactionTypes.isPurchaseSpending(tx.transactionType) -> 1.0
                CardTransactionTypes.isSpendReduction(tx.transactionType) -> -1.0
                else -> 0.0
            }
            if (mult == 0.0) return@forEach
            val scale = if (tx.amount > 0.0) txAmountIn(tx, displayCurrency, fxRatesFromUsd, usdToInrRate) / tx.amount else 1.0
            parseSplits(tx).forEach { part ->
                val cat = CardCategories.normalize(part.category)
                totals[cat] = (totals[cat] ?: 0.0) + (part.amount * scale * mult)
                if (mult > 0) counts[cat] = (counts[cat] ?: 0) + 1
            }
        }
        val positive = totals.mapValues { it.value.coerceAtLeast(0.0) }.filterValues { it > 0.0 }
        val grand = positive.values.sum().coerceAtLeast(0.01)
        return positive.entries
            .sortedByDescending { it.value }
            .map { (cat, amt) ->
                CategorySpendSlice(
                    category = cat,
                    amount = amt,
                    percent = (amt / grand) * 100.0,
                    transactionCount = counts[cat] ?: 0
                )
            }
    }

    fun formatCardDisplayName(bankName: String, cardName: String): String {
        val bank = bankName.trim()
        val card = cardName.trim()
        if (bank.isEmpty()) return card.ifEmpty { "Card" }
        if (card.isEmpty()) return bank
        val bankLow = bank.lowercase(Locale.US)
        val cardLow = card.lowercase(Locale.US)
        if (cardLow.startsWith(bankLow) || cardLow.contains(bankLow)) {
            return card
        }
        return "$bank $card"
    }

    private fun normalizeCardMatchToken(raw: String): String =
        raw.lowercase(Locale.US)
            .replace(Regex("\\bcredit\\s+card\\b"), "")
            .replace(Regex("\\bcard\\b"), "")
            .replace(Regex("[^a-z0-9]+"), "")

    private fun resolveCanonicalCardId(
        tx: CardTransaction,
        cards: List<CreditCard>,
        cardIdSet: Set<String>
    ): String {
        if (tx.cardId.isNotBlank() && tx.cardId in cardIdSet) {
            return tx.cardId
        }
        val txLast4 = tx.lastFourDigits.filter { it.isDigit() }.takeLast(4)
        val txProductNorm = normalizeCardMatchToken(tx.cardName)
        val txFullNorm = normalizeCardMatchToken("${tx.bankName} ${tx.cardName}")

        if (txLast4.length == 4) {
            val sameLast4 = cards.filter { it.lastFourDigits.filter { ch -> ch.isDigit() }.takeLast(4) == txLast4 }
            if (sameLast4.size == 1) return sameLast4.first().id
            val namedMatch = sameLast4.firstOrNull { c ->
                val cNorm = normalizeCardMatchToken(c.cardName)
                val cFull = normalizeCardMatchToken("${c.bankName} ${c.cardName}")
                (txProductNorm.length >= 4 && (cFull.contains(txProductNorm) || txProductNorm.contains(cNorm))) ||
                    (txFullNorm.length >= 4 && (cFull.contains(txFullNorm) || txFullNorm.contains(cFull)))
            }
            if (namedMatch != null) return namedMatch.id
        }

        if (txProductNorm.length >= 4 || txFullNorm.length >= 4) {
            val bestMatch = cards
                .mapNotNull { c ->
                    val cProductNorm = normalizeCardMatchToken(c.cardName)
                    val cFullNorm = normalizeCardMatchToken("${c.bankName} ${c.cardName}")
                    val score = when {
                        txFullNorm.length >= 4 && txFullNorm == cFullNorm -> 100 + cFullNorm.length
                        txProductNorm.length >= 4 && txProductNorm == cProductNorm -> 90 + cProductNorm.length
                        txProductNorm.length >= 4 && cFullNorm.contains(txProductNorm) -> 70 + txProductNorm.length
                        cProductNorm.length >= 4 && txFullNorm.contains(cProductNorm) -> 60 + cProductNorm.length
                        cProductNorm.length >= 4 && txProductNorm.contains(cProductNorm) -> 50 + cProductNorm.length
                        else -> 0
                    }
                    if (score > 0) c.id to score else null
                }
                .maxByOrNull { it.second }
            if (bestMatch != null) return bestMatch.first
        }

        return tx.cardId
    }

    // Chart 3: Credit Card Spending Comparison
    fun buildCardComparison(
        transactions: List<CardTransaction>,
        cards: List<CreditCard>,
        displayCurrency: String = "USD",
        fxRatesFromUsd: Map<String, Double> = emptyMap(),
        usdToInrRate: Double = 84.50
    ): List<CardSpendPoint> {
        val conv = { tx: CardTransaction -> txAmountIn(tx, displayCurrency, fxRatesFromUsd, usdToInrRate) }
        val active = transactions.filter { !it.deletedAudit && !it.excludeFromAnalytics }

        // Deduplicate portfolio cards that represent the same physical card (same normalized name + last4).
        val canonicalCardsByKey = linkedMapOf<String, CreditCard>()
        val idToCanonicalId = mutableMapOf<String, String>()
        cards.forEach { card ->
            val nameKey = normalizeCardMatchToken(formatCardDisplayName(card.bankName, card.cardName))
            val last4Key = card.lastFourDigits.filter { it.isDigit() }.takeLast(4)
            val key = if (last4Key.length == 4) "$nameKey#$last4Key" else "$nameKey#${card.bankName.lowercase(Locale.US)}"
            val existing = canonicalCardsByKey[key]
            if (existing == null) {
                canonicalCardsByKey[key] = card
                idToCanonicalId[card.id] = card.id
            } else {
                idToCanonicalId[card.id] = existing.id
            }
        }
        val canonicalCards = canonicalCardsByKey.values.toList()
        val canonicalIdSet = canonicalCards.map { it.id }.toSet()
        val cardMap = canonicalCards.associateBy { it.id }

        fun txDedupKey(tx: CardTransaction): String {
            val cents = kotlin.math.round(tx.amount * 100.0).toLong()
            val merch = tx.merchant.trim().lowercase(Locale.US)
            val type = CardTransactionTypes.normalize(tx.transactionType)
            return "${tx.transactionDate}|$cents|$merch|$type"
        }

        // First assign transactions belonging directly to a canonical card ID, then merge orphaned IDs without double-counting duplicates.
        val grouped = linkedMapOf<String, MutableList<CardTransaction>>()
        val primarySigs = mutableMapOf<String, MutableSet<String>>()
        val orphanTxs = mutableListOf<Pair<String, CardTransaction>>()

        active.forEach { tx ->
            val directMapped = idToCanonicalId[tx.cardId]
            if (directMapped != null && directMapped in canonicalIdSet) {
                grouped.getOrPut(directMapped) { mutableListOf() }.add(tx)
                if (tx.cardId == directMapped) {
                    primarySigs.getOrPut(directMapped) { mutableSetOf() }.add(txDedupKey(tx))
                }
            } else {
                val resolvedId = resolveCanonicalCardId(tx, canonicalCards, canonicalIdSet)
                orphanTxs.add(resolvedId to tx)
            }
        }

        val seenOrphanSigs = mutableMapOf<String, MutableSet<String>>()
        orphanTxs.forEach { (resolvedId, tx) ->
            val sig = txDedupKey(tx)
            val existingPrimary = primarySigs[resolvedId].orEmpty()
            val alreadySeenOrphan = seenOrphanSigs.getOrPut(resolvedId) { mutableSetOf() }
            if (sig !in existingPrimary && alreadySeenOrphan.add(sig)) {
                grouped.getOrPut(resolvedId) { mutableListOf() }.add(tx)
            }
        }

        val allCardIds = (canonicalCards.map { it.id } + grouped.keys).distinct()
        return allCardIds.mapNotNull { cid ->
            val txs = grouped[cid].orEmpty()
            val card = cardMap[cid]
            if (card == null && txs.isEmpty()) return@mapNotNull null
            val gross = txs.filter { CardTransactionTypes.isPurchaseSpending(it.transactionType) }.sumOf(conv)
            val refunds = txs.filter { CardTransactionTypes.isSpendReduction(it.transactionType) }.sumOf(conv)
            val fees = txs.filter { CardTransactionTypes.isFeeOrInterest(it.transactionType) }.sumOf(conv)
            CardSpendPoint(
                cardId = cid,
                cardName = card?.cardName ?: txs.firstOrNull()?.cardName ?: "Card",
                bankName = card?.bankName ?: txs.firstOrNull()?.bankName.orEmpty(),
                lastFour = card?.lastFourDigits ?: txs.firstOrNull()?.lastFourDigits.orEmpty(),
                netSpend = (gross - refunds).coerceAtLeast(0.0),
                transactionCount = txs.count { CardTransactionTypes.isPurchaseSpending(it.transactionType) },
                refunds = refunds,
                feesAndInterest = fees,
                colorHex = card?.cardColorHex ?: "#1E3A5F"
            )
        }.sortedByDescending { it.netSpend }
    }

    // Chart 4: Weekly Spending Pattern (Mon-Sun)
    fun buildWeeklyPattern(
        transactions: List<CardTransaction>,
        displayCurrency: String = "USD",
        fxRatesFromUsd: Map<String, Double> = emptyMap(),
        usdToInrRate: Double = 84.50
    ): List<WeekdaySpendPoint> {
        val labels = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        val totals = DoubleArray(7)
        val counts = IntArray(7)
        val distinctDays = Array(7) { mutableSetOf<String>() }

        transactions.filter {
            !it.deletedAudit && !it.excludeFromAnalytics && CardTransactionTypes.isPurchaseSpending(it.transactionType)
        }.forEach { tx ->
            val d = runCatching { isoFormat.parse(tx.transactionDate) }.getOrNull() ?: return@forEach
            val cal = Calendar.getInstance().apply { time = d }
            val idx = when (cal.get(Calendar.DAY_OF_WEEK)) {
                Calendar.MONDAY -> 0
                Calendar.TUESDAY -> 1
                Calendar.WEDNESDAY -> 2
                Calendar.THURSDAY -> 3
                Calendar.FRIDAY -> 4
                Calendar.SATURDAY -> 5
                else -> 6
            }
            totals[idx] += txAmountIn(tx, displayCurrency, fxRatesFromUsd, usdToInrRate)
            counts[idx]++
            distinctDays[idx].add(tx.transactionDate)
        }

        return (0..6).map { i ->
            val days = distinctDays[i].size.coerceAtLeast(1)
            WeekdaySpendPoint(
                dayIndex = i + 1,
                label = labels[i],
                totalSpend = totals[i],
                avgSpend = totals[i] / days,
                txCount = counts[i]
            )
        }
    }

    // Chart 5: Merchant Spending Analysis
    fun computeTopMerchants(
        transactions: List<CardTransaction>,
        customRules: List<MerchantRule> = emptyList(),
        limit: Int = 10,
        displayCurrency: String = "USD",
        fxRatesFromUsd: Map<String, Double> = emptyMap(),
        usdToInrRate: Double = 84.50
    ): List<MerchantSpendBar> {
        val purchases = transactions.filter {
            !it.deletedAudit && !it.excludeFromAnalytics && CardTransactionTypes.isPurchaseSpending(it.transactionType)
        }
        return purchases.groupBy { normalizeMerchantName(it.merchant, customRules) }
            .map { (merch, list) ->
                val sum = list.sumOf { txAmountIn(it, displayCurrency, fxRatesFromUsd, usdToInrRate) }
                val topCat = list.groupingBy { CardCategories.normalize(it.category) }.eachCount().maxByOrNull { it.value }?.key ?: "OTHER"
                MerchantSpendBar(
                    merchant = merch,
                    totalSpend = sum,
                    transactionCount = list.size,
                    averageAmount = sum / list.size.coerceAtLeast(1),
                    topCategory = topCat
                )
            }
            .sortedByDescending { it.totalSpend }
            .take(limit)
    }

    // Chart 6: Monthly Category Comparison
    fun buildMonthlyCategoryComparison(
        transactions: List<CardTransaction>,
        monthsBack: Int = 4,
        topCategoryCount: Int = 4,
        displayCurrency: String = "USD",
        fxRatesFromUsd: Map<String, Double> = emptyMap(),
        usdToInrRate: Double = 84.50
    ): Pair<List<String>, List<MonthlyCategoryComparison>> {
        val topCats = computeCategoryBreakdown(transactions, displayCurrency, fxRatesFromUsd, usdToInrRate).take(topCategoryCount).map { it.category }
        val trendMonths = buildMonthlySpendingTrend(transactions, monthsBack, displayCurrency, fxRatesFromUsd, usdToInrRate)
        val activePurchases = transactions.filter {
            !it.deletedAudit && !it.excludeFromAnalytics && CardTransactionTypes.isPurchaseSpending(it.transactionType)
        }
        val rows = trendMonths.map { mp ->
            val catMap = mutableMapOf<String, Double>()
            activePurchases.filter { it.transactionDate.startsWith(mp.yearMonth) }.forEach { tx ->
                val scale = if (tx.amount > 0.0) txAmountIn(tx, displayCurrency, fxRatesFromUsd, usdToInrRate) / tx.amount else 1.0
                parseSplits(tx).forEach { part ->
                    val cat = if (part.category in topCats) part.category else "OTHER"
                    catMap[cat] = (catMap[cat] ?: 0.0) + (part.amount * scale)
                }
            }
            MonthlyCategoryComparison(mp.yearMonth, mp.label, catMap)
        }
        return topCats to rows
    }

    // Chart 7: Fixed vs Variable Expenses
    fun buildFixedVsVariable(
        transactions: List<CardTransaction>,
        displayCurrency: String = "USD",
        fxRatesFromUsd: Map<String, Double> = emptyMap(),
        usdToInrRate: Double = 84.50
    ): FixedVsVariableSummary {
        val purchases = transactions.filter {
            !it.deletedAudit && !it.excludeFromAnalytics && CardTransactionTypes.isPurchaseSpending(it.transactionType)
        }
        var fixed = 0.0
        var variable = 0.0
        val fixedMap = mutableMapOf<String, Double>()

        purchases.forEach { tx ->
            val isHousingRent = "rent" in tx.merchant.lowercase(Locale.US) || "mortgage" in tx.merchant.lowercase(Locale.US)
            val scale = if (tx.amount > 0.0) txAmountIn(tx, displayCurrency, fxRatesFromUsd, usdToInrRate) / tx.amount else 1.0
            parseSplits(tx).forEach { part ->
                val converted = part.amount * scale
                if (part.category in CardCategories.FIXED_CATEGORIES || isHousingRent) {
                    fixed += converted
                    fixedMap[part.category] = (fixedMap[part.category] ?: 0.0) + converted
                } else {
                    variable += converted
                }
            }
        }
        val total = (fixed + variable).coerceAtLeast(0.01)
        return FixedVsVariableSummary(
            fixedAmount = fixed,
            variableAmount = variable,
            fixedPercent = (fixed / total) * 100.0,
            variablePercent = (variable / total) * 100.0,
            fixedByCategory = fixedMap
        )
    }

    // Chart 8: Spending Heatmap (Calendar Month)
    fun buildSpendingHeatmap(
        transactions: List<CardTransaction>,
        yearMonth: String,
        displayCurrency: String = "USD",
        fxRatesFromUsd: Map<String, Double> = emptyMap(),
        usdToInrRate: Double = 84.50
    ): List<CalendarDaySpend> {
        val parsedYm = runCatching { ymParseFormat.parse(yearMonth) }.getOrNull() ?: return emptyList()
        val cal = Calendar.getInstance().apply { time = parsedYm }
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val purchases = transactions.filter {
            !it.deletedAudit && !it.excludeFromAnalytics &&
                CardTransactionTypes.isPurchaseSpending(it.transactionType) &&
                it.transactionDate.startsWith(yearMonth)
        }
        val byDate = purchases.groupBy { it.transactionDate }
        return (1..maxDay).map { day ->
            val iso = "$yearMonth-${day.toString().padStart(2, '0')}"
            val list = byDate[iso].orEmpty()
            CalendarDaySpend(
                isoDate = iso,
                dayOfMonth = day,
                totalSpend = list.sumOf { txAmountIn(it, displayCurrency, fxRatesFromUsd, usdToInrRate) },
                txCount = list.size
            )
        }
    }

    // Chart 9: Refund & Credit Analysis
    fun buildRefundFeeSummary(
        transactions: List<CardTransaction>,
        displayCurrency: String = "USD",
        fxRatesFromUsd: Map<String, Double> = emptyMap(),
        usdToInrRate: Double = 84.50
    ): RefundFeeSummary {
        val conv = { tx: CardTransaction -> txAmountIn(tx, displayCurrency, fxRatesFromUsd, usdToInrRate) }
        val active = transactions.filter { !it.deletedAudit && !it.excludeFromAnalytics }
        val gross = active.filter { CardTransactionTypes.isPurchaseSpending(it.transactionType) }.sumOf(conv)
        val refunds = active.filter { CardTransactionTypes.isSpendReduction(it.transactionType) }.sumOf(conv)
        val interest = active.filter { CardTransactionTypes.normalize(it.transactionType) == "INTEREST_CHARGE" }.sumOf(conv)
        val fees = active.filter {
            val t = CardTransactionTypes.normalize(it.transactionType)
            t in setOf("ANNUAL_FEE", "LATE_PAYMENT_FEE", "FOREIGN_TRANSACTION_FEE")
        }.sumOf(conv)
        val payments = active.filter { CardTransactionTypes.isPayment(it.transactionType) }.sumOf(conv)
        val rewards = active.filter { CardTransactionTypes.normalize(it.transactionType) == "CASHBACK_REWARD_CREDIT" }.sumOf(conv)

        return RefundFeeSummary(
            grossPurchases = gross,
            refundsAndReversals = refunds,
            netPurchases = (gross - refunds).coerceAtLeast(0.0),
            feesPaid = fees,
            interestPaid = interest,
            paymentsMade = payments,
            rewardCredits = rewards
        )
    }

    // Chart 10: Cumulative Spending (Current Year vs Prior Year by month)
    fun buildCumulativeSpending(
        transactions: List<CardTransaction>,
        displayCurrency: String = "USD",
        fxRatesFromUsd: Map<String, Double> = emptyMap(),
        usdToInrRate: Double = 84.50
    ): List<CumulativeSpendPoint> {
        val active = transactions.filter { !it.deletedAudit && !it.excludeFromAnalytics }
        val latestYear = active.mapNotNull { it.transactionDate.take(4).toIntOrNull() }.maxOrNull()
            ?: CardWiseEngine.todayIso().take(4).toIntOrNull() ?: 2026
        val priorYear = latestYear - 1
        val monthNames = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

        var curRun = 0.0
        var prevRun = 0.0
        return (1..12).map { m ->
            val mm = m.toString().padStart(2, '0')
            val curYm = "$latestYear-$mm"
            val prevYm = "$priorYear-$mm"
            val curDelta = active.filter { it.transactionDate.startsWith(curYm) }.sumOf {
                val amt = txAmountIn(it, displayCurrency, fxRatesFromUsd, usdToInrRate)
                when {
                    CardTransactionTypes.isPurchaseSpending(it.transactionType) -> amt
                    CardTransactionTypes.isSpendReduction(it.transactionType) -> -amt
                    else -> 0.0
                }
            }.coerceAtLeast(0.0)
            val prevDelta = active.filter { it.transactionDate.startsWith(prevYm) }.sumOf {
                val amt = txAmountIn(it, displayCurrency, fxRatesFromUsd, usdToInrRate)
                when {
                    CardTransactionTypes.isPurchaseSpending(it.transactionType) -> amt
                    CardTransactionTypes.isSpendReduction(it.transactionType) -> -amt
                    else -> 0.0
                }
            }.coerceAtLeast(0.0)
            curRun += curDelta
            prevRun += prevDelta
            CumulativeSpendPoint(
                dayLabel = monthNames[m - 1],
                currentYearCumulative = curRun,
                priorYearCumulative = prevRun
            )
        }
    }

    // --- 5. Budgets & Alert Evaluation ---

    fun evaluateBudgets(
        budgets: List<ExpenseBudget>,
        transactions: List<CardTransaction>,
        displayCurrency: String = "USD",
        fxRatesFromUsd: Map<String, Double> = emptyMap(),
        usdToInrRate: Double = 84.50
    ): Pair<List<BudgetStatusItem>, List<BudgetAlertNotice>> {
        val activeTxs = transactions.filter { !it.deletedAudit && !it.excludeFromAnalytics }
        val anchorDate = activeTxs.maxOfOrNull { it.transactionDate }?.takeIf { it.length == 10 } ?: CardWiseEngine.todayIso()
        val anchorYm = anchorDate.take(7)
        val anchorYear = anchorDate.take(4)
        val cal = Calendar.getInstance()
        val parsedYm = runCatching { ymParseFormat.parse(anchorYm) }.getOrNull()
        val prevYm = if (parsedYm != null) {
            cal.time = parsedYm
            cal.add(Calendar.MONTH, -1)
            ymParseFormat.format(cal.time)
        } else anchorYm
        val dayOfMonth = anchorDate.takeLast(2).toIntOrNull()?.coerceIn(1, 31) ?: 15
        val daysInMonth = if (parsedYm != null) {
            Calendar.getInstance().apply { time = parsedYm }.getActualMaximum(Calendar.DAY_OF_MONTH)
        } else 30

        val items = mutableListOf<BudgetStatusItem>()
        val alerts = mutableListOf<BudgetAlertNotice>()

        budgets.filter { it.active }.forEach { budget ->
            val cat = budget.category
            val isAll = cat == "ALL"
            val targetCurrency = budget.currency.ifBlank { displayCurrency }

            fun netSpendForPrefix(prefix: String): Double {
                var sum = 0.0
                activeTxs.filter { it.transactionDate.startsWith(prefix) }.forEach { tx ->
                    val sign = when {
                        CardTransactionTypes.isPurchaseSpending(tx.transactionType) -> 1.0
                        CardTransactionTypes.isSpendReduction(tx.transactionType) -> -1.0
                        else -> 0.0
                    }
                    if (sign != 0.0) {
                        val scale = if (tx.amount > 0.0) txAmountIn(tx, targetCurrency, fxRatesFromUsd, usdToInrRate) / tx.amount else 1.0
                        parseSplits(tx).forEach { part ->
                            if (isAll || part.category == cat) sum += part.amount * scale * sign
                        }
                    }
                }
                return sum.coerceAtLeast(0.0)
            }

            val prefix = if (budget.period == "YEARLY") anchorYear else anchorYm
            val prevPrefix = if (budget.period == "YEARLY") ((anchorYear.toIntOrNull() ?: 2026) - 1).toString() else prevYm

            val spent = netSpendForPrefix(prefix)
            val priorSpend = netSpendForPrefix(prevPrefix)
            val rollover = if (budget.rolloverEnabled) (budget.limitAmount - priorSpend).coerceAtLeast(0.0) else 0.0
            val effectiveLimit = (budget.limitAmount + rollover).coerceAtLeast(0.01)
            val remaining = effectiveLimit - spent
            val pct = (spent / effectiveLimit) * 100.0
            val projected = if (budget.period == "MONTHLY") {
                (spent / dayOfMonth.coerceAtLeast(1)) * daysInMonth
            } else {
                val monthIdx = anchorDate.substring(5, 7).toIntOrNull()?.coerceIn(1, 12) ?: 6
                (spent / monthIdx) * 12.0
            }

            val level = when {
                pct >= 100.0 && budget.alertAt100 -> 100
                pct >= 90.0 && budget.alertAt90 -> 90
                pct >= 75.0 && budget.alertAt75 -> 75
                pct >= 50.0 && budget.alertAt50 -> 50
                else -> 0
            }

            val catLabel = if (isAll) "All Spending" else CardCategories.displayLabel(cat)
            if (level > 0) {
                alerts.add(
                    BudgetAlertNotice(
                        category = catLabel,
                        thresholdPercent = level,
                        spent = spent,
                        limit = effectiveLimit,
                        message = if (level >= 100) {
                            "$catLabel exceeded 100% (${CardWiseEngine.formatMoney(spent, targetCurrency)} of ${CardWiseEngine.formatMoney(effectiveLimit, targetCurrency)})"
                        } else {
                            "$catLabel reached ${pct.toInt()}% of ${budget.period.lowercase()} budget"
                        }
                    )
                )
            }

            items.add(
                BudgetStatusItem(
                    budget = budget,
                    spent = spent,
                    rolloverCarryover = rollover,
                    effectiveLimit = effectiveLimit,
                    remaining = remaining,
                    percentUsed = pct,
                    projectedEndOfPeriodSpend = projected,
                    priorPeriodSpend = priorSpend,
                    alertLevel = level
                )
            )
        }

        return items.sortedByDescending { it.percentUsed } to alerts.sortedByDescending { it.thresholdPercent }
    }

    // --- 6. Automatic Recurring Expense & Subscription Detector ---

    fun detectRecurringCandidates(
        transactions: List<CardTransaction>,
        existingSubscriptions: List<SubscriptionItem>,
        customRules: List<MerchantRule> = emptyList()
    ): List<DetectedRecurringCandidate> {
        val purchases = transactions.filter {
            !it.deletedAudit && !it.excludeFromAnalytics && CardTransactionTypes.isPurchaseSpending(it.transactionType)
        }
        val existingSet = existingSubscriptions.map { it.merchant.lowercase(Locale.US) }.toSet()
        val candidates = mutableListOf<DetectedRecurringCandidate>()

        purchases.groupBy { normalizeMerchantName(it.merchant, customRules) }.forEach { (merch, list) ->
            val sorted = list.sortedBy { it.transactionDate }
            val isSubCat = sorted.any { CardCategories.normalize(it.category) in setOf("SUBSCRIPTIONS", "INTERNET_MOBILE", "INSURANCE", "FITNESS_GYM", "UTILITIES") }
            if (sorted.size < 2 && !isSubCat) return@forEach

            val latest = sorted.last()
            val prev = sorted.getOrNull(sorted.size - 2)
            val freq = if (sorted.size >= 2 && prev != null) {
                val gap = daysBetween(latest.transactionDate, prev.transactionDate)
                when {
                    gap in 75..110 -> "QUARTERLY"
                    gap >= 300 -> "YEARLY"
                    else -> "MONTHLY"
                }
            } else "MONTHLY"

            val avgAmount = sorted.map { it.amount }.average()
            val consistentAmount = sorted.size == 1 || sorted.all { abs(it.amount - avgAmount) <= avgAmount * 0.35 }
            if (!consistentAmount && !isSubCat) return@forEach

            val nextDate = addFrequencyToDate(latest.transactionDate, freq)
            val tracked = existingSet.any { merch.lowercase(Locale.US) in it || it in merch.lowercase(Locale.US) }
            val increased = prev != null && latest.amount > prev.amount + 0.01

            candidates.add(
                DetectedRecurringCandidate(
                    merchant = merch,
                    typicalAmount = latest.amount,
                    previousAmount = prev?.amount ?: latest.amount,
                    frequency = freq,
                    cardId = latest.cardId,
                    cardName = latest.cardName,
                    lastChargedDate = latest.transactionDate,
                    nextExpectedDate = nextDate,
                    occurrenceCount = sorted.size,
                    priceIncreased = increased,
                    alreadyTracked = tracked
                )
            )
        }
        return candidates.sortedByDescending { it.priceIncreased || !it.alreadyTracked }
    }

    private fun addFrequencyToDate(isoDate: String, frequency: String): String {
        val d = runCatching { isoFormat.parse(isoDate) }.getOrNull() ?: return isoDate
        val cal = Calendar.getInstance().apply {
            time = d
            when (frequency) {
                "YEARLY" -> add(Calendar.YEAR, 1)
                "QUARTERLY" -> add(Calendar.MONTH, 3)
                else -> add(Calendar.MONTH, 1)
            }
        }
        return isoFormat.format(cal.time)
    }

    // --- 7. Consolidated Merchant Intelligence ---

    fun buildMerchantIntelligence(
        transactions: List<CardTransaction>,
        customRules: List<MerchantRule> = emptyList(),
        displayCurrency: String = "USD",
        fxRatesFromUsd: Map<String, Double> = emptyMap(),
        usdToInrRate: Double = 84.50
    ): List<MerchantIntelSummary> {
        val conv = { tx: CardTransaction -> txAmountIn(tx, displayCurrency, fxRatesFromUsd, usdToInrRate) }
        val purchases = transactions.filter {
            !it.deletedAudit && !it.excludeFromAnalytics && CardTransactionTypes.isPurchaseSpending(it.transactionType)
        }
        val latestYm = purchases.maxOfOrNull { it.transactionDate.take(7) }.orEmpty()
        return purchases.groupBy { normalizeMerchantName(it.merchant, customRules) }
            .map { (norm, list) ->
                val sorted = list.sortedBy { it.transactionDate }
                val total = sorted.sumOf(conv)
                val topCat = sorted.groupingBy { CardCategories.normalize(it.category) }.eachCount().maxByOrNull { it.value }?.key ?: "OTHER"
                val curMonthSum = sorted.filter { it.transactionDate.startsWith(latestYm) }.sumOf(conv)
                val avgMonthly = if (sorted.size > 1) (total - curMonthSum).coerceAtLeast(0.0) else curMonthSum
                val deltaPct = if (avgMonthly > 0.0 && curMonthSum > 0.0 && sorted.size > 1) {
                    ((curMonthSum - avgMonthly) / avgMonthly) * 100.0
                } else 0.0

                MerchantIntelSummary(
                    normalizedMerchant = norm,
                    originalVariations = sorted.map { it.originalDescription.ifBlank { it.merchant } }.distinct(),
                    primaryCategory = topCat,
                    totalSpend = total,
                    transactionCount = sorted.size,
                    averageAmount = total / sorted.size.coerceAtLeast(1),
                    firstDate = sorted.first().transactionDate,
                    lastDate = sorted.last().transactionDate,
                    cardNames = sorted.map { it.cardName }.distinct(),
                    trendDeltaPercent = deltaPct
                )
            }
            .sortedByDescending { it.totalSpend }
    }

    // --- 8. Expanded Spending Anomaly Detector ---

    fun detectExpandedAnomalies(
        transactions: List<CardTransaction>,
        subscriptions: List<SubscriptionItem> = emptyList(),
        fxRatesFromUsd: Map<String, Double> = emptyMap(),
        usdToInrRate: Double = 84.50
    ): List<TransactionAnomaly> {
        val base = CardWiseEngine.detectAnomalies(transactions).toMutableList()
        val seenIds = base.map { it.transaction.id }.toMutableSet()
        val purchases = transactions.filter {
            !it.deletedAudit && !it.excludeFromAnalytics &&
                CardTransactionTypes.isPurchaseSpending(it.transactionType) &&
                it.alertStatus != "DISMISSED" && it.alertStatus != "LEGITIMATE"
        }

        // Category spike detection (> 1.8x historical average in that category when category has >= 2 tx)
        purchases.groupBy { CardCategories.normalize(it.category) }.forEach { (cat, list) ->
            if (list.size >= 2) {
                val avgUsd = list.map { txAmountIn(it, "USD", fxRatesFromUsd, usdToInrRate) }.average()
                list.filter {
                    val amtUsd = txAmountIn(it, "USD", fxRatesFromUsd, usdToInrRate)
                    amtUsd >= avgUsd * 1.8 && amtUsd >= 150.0
                }.forEach { tx ->
                    if (seenIds.add(tx.id)) {
                        val ratio = txAmountIn(tx, "USD", fxRatesFromUsd, usdToInrRate) / avgUsd.coerceAtLeast(1.0)
                        base.add(
                            TransactionAnomaly(
                                transaction = tx,
                                detectionType = "CATEGORY_SPIKE",
                                severity = "MEDIUM",
                                reason = "${CardCategories.displayLabel(cat)} spike: ${CardWiseEngine.formatMoney(tx.amount, tx.currency)} is ${"%.1f".format(ratio)}x your category average.",
                                recommendedAction = "Confirm or mark legitimate if expected."
                            )
                        )
                    }
                }
            }
        }

        // Unfamiliar single large merchant (appears only once & >= $350 USD eq)
        val merchCounts = purchases.groupingBy { normalizeMerchantName(it.merchant) }.eachCount()
        purchases.filter {
            (merchCounts[normalizeMerchantName(it.merchant)] ?: 0) == 1 &&
                txAmountIn(it, "USD", fxRatesFromUsd, usdToInrRate) >= 350.0
        }.forEach { tx ->
            if (seenIds.add(tx.id)) {
                base.add(
                    TransactionAnomaly(
                        transaction = tx,
                        detectionType = "UNFAMILIAR_MERCHANT",
                        severity = "MEDIUM",
                        reason = "First-time merchant '${tx.merchant}' for ${CardWiseEngine.formatMoney(tx.amount, tx.currency)}.",
                        recommendedAction = "Verify merchant name on receipt."
                    )
                )
            }
        }

        // Subscription price hike alert
        subscriptions.filter { it.active && it.priceIncreased }.forEach { sub ->
            val matchTx = purchases.firstOrNull { sub.merchant.lowercase(Locale.US) in it.merchant.lowercase(Locale.US) }
            if (matchTx != null && seenIds.add(matchTx.id)) {
                base.add(
                    TransactionAnomaly(
                        transaction = matchTx,
                        detectionType = "SUBSCRIPTION_INCREASE",
                        severity = "MEDIUM",
                        reason = "${sub.merchant} increased from ${CardWiseEngine.formatMoney(sub.previousAmount, sub.currency)} to ${CardWiseEngine.formatMoney(sub.amount, sub.currency)}.",
                        recommendedAction = "Review recurring subscription pricing."
                    )
                )
            }
        }

        return base.sortedByDescending { it.severity == "HIGH" }
    }

    private fun daysBetween(d1: String, d2: String): Long {
        return try {
            val t1 = isoFormat.parse(d1)?.time ?: return 999L
            val t2 = isoFormat.parse(d2)?.time ?: return 999L
            TimeUnit.MILLISECONDS.toDays(abs(t1 - t2))
        } catch (_: Exception) {
            999L
        }
    }
}
