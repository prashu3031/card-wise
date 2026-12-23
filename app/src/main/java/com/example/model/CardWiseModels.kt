package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "CardWise User",
    val email: String? = null,
    val preferredCurrency: String = "USD",
    val usdToInrRate: Double = 84.50,
    val exchangeRateDate: String = "2026-12-14",
    val utilizationAlertThreshold: Int = 30,
    val themeMode: String = "PREMIUM_LIGHT",
    val reminderDaysCsv: String = "7,3,1,0",
    val homeCountryCode: String = "US",
    val dashboardCurrency: String = "USD",
    val preferredLanguage: String = "en",
    val timeZoneId: String = "UTC",
    val dateFormatPreference: String = "AUTO",
    val numberFormatLocale: String = "AUTO",
    val autoDetectCurrency: Boolean = true,
    val preferredFxMode: String = "LIVE",
    val biometricLockEnabled: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude
    val effectiveDisplayCurrency: String
        get() = dashboardCurrency.ifBlank { preferredCurrency }.ifBlank { "USD" }

    @get:Exclude
    val countryCode: String
        get() = homeCountryCode.ifBlank { "US" }

    @get:Exclude
    val numberLocaleTag: String
        get() = numberFormatLocale.ifBlank { "AUTO" }
}

@Keep
@IgnoreExtraProperties
data class CreditCard(
    @DocumentId val id: String = "",
    val userId: String = "",
    val bankName: String = "",
    val cardName: String = "",
    val network: String = "VISA",
    val lastFourDigits: String = "0000",
    val cardholderName: String = "",
    val currency: String = "USD",
    val creditLimit: Double = 0.0,
    val currentBalance: Double = 0.0,
    val statementBalance: Double = 0.0,
    val minimumPaymentDue: Double = 0.0,
    val statementClosingDay: Int = 15,
    val paymentDueDay: Int = 5,
    val paymentDueDate: String = "",
    val paymentStatus: String = "PENDING",
    val lastPaymentAmount: Double = 0.0,
    val lastPaymentDate: String = "",
    val annualFee: Double = 0.0,
    val openingDate: String = "",
    val renewalDate: String = "",
    val activeTracking: Boolean = true,
    val rewardProgram: String = "",
    val pointsBalance: Long = 0L,
    val pointsEarnedMonth: Long = 0L,
    val pointsEarnedYear: Long = 0L,
    val pointsRedeemed: Long = 0L,
    val cashbackEarned: Double = 0.0,
    val pointValueCents: Double = 1.0,
    val pointsExpiringSoon: Long = 0L,
    val pointsExpirationDate: String = "",
    val baseRewardRate: Double = 1.0,
    val diningRate: Double = 1.0,
    val groceryRate: Double = 1.0,
    val travelRate: Double = 1.0,
    val gasRate: Double = 1.0,
    val shoppingRate: Double = 1.0,
    val cardColorHex: String = "#1E3A5F",
    val cardImageUrl: String = "",
    val dataSource: String = "MANUAL",
    val countryCode: String = "US",
    val issuerId: String = "",
    val foreignTransactionFeePercent: Double = 0.0,
    val noForeignTransactionFee: Boolean = false,
    val billingCycleDay: Int = 1,
    val artworkVariantId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    @get:Exclude val productId: String = "",
    @get:Exclude val verificationStatus: String = "NOT_VERIFIED",
    @get:Exclude val rewardCurrencyType: String = "POINTS",
    @get:Exclude val valuationBasisLabel: String = "",
    @get:Exclude val localBackgroundFile: String = "",
    @get:Exclude val localThumbnailFile: String = "",
    @get:Exclude val useCustomArtwork: Boolean = false,
    @get:Exclude val customArtworkFitMode: String = "COVER",
    @get:Exclude val customOverlayPreset: String = "AUTO",
    @get:Exclude val customOverlayInkMode: String = "AUTO",
    @get:Exclude val customArtworkHasPrintedBranding: Boolean = false,
    @get:Exclude val isUserCustomized: Boolean = false
) {
    val availableCredit: Double get() = (creditLimit - currentBalance).coerceAtLeast(0.0)
    val utilizationPercent: Double get() = if (creditLimit > 0.0) (currentBalance / creditLimit) * 100.0 else 0.0
    val estimatedPointsValue: Double get() = (pointsBalance * pointValueCents) / 100.0
}

@Keep
@IgnoreExtraProperties
data class CardTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val cardId: String = "",
    val cardName: String = "",
    val bankName: String = "",
    val lastFourDigits: String = "",
    val merchant: String = "",
    val originalDescription: String = "",
    val amount: Double = 0.0,
    val currency: String = "USD",
    val category: String = "OTHER",
    val subcategory: String = "",
    val transactionDate: String = "",
    val postingDate: String = "",
    val transactionType: String = "PURCHASE",
    val statementPeriod: String = "",
    val importId: String = "",
    val rewardPointsEarned: Long = 0L,
    val cashbackEarned: Double = 0.0,
    val alertStatus: String = "NONE",
    val alertReason: String = "",
    val notes: String = "",
    val tagsCsv: String = "",
    val businessExpense: Boolean = false,
    val excludeFromAnalytics: Boolean = false,
    val reviewed: Boolean = false,
    val pendingStatus: String = "POSTED",
    val splitJson: String = "",
    val deletedAudit: Boolean = false,
    val dataSource: String = "MANUAL",
    val originalAmount: Double = 0.0,
    val originalCurrency: String = "",
    val settlementAmount: Double = 0.0,
    val settlementCurrency: String = "",
    val merchantCountryCode: String = "",
    val cardCountryCode: String = "",
    val fxRateApplied: Double = 1.0,
    val fxRateTimestamp: String = "",
    val fxRateSource: String = "",
    val foreignTransactionFeeAmount: Double = 0.0,
    val issuerAppliedRate: Double = 0.0,
    val referenceFxRate: Double = 0.0,
    val rawStatementPayload: String = "",
    val tripId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StatementUploadRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fileName: String = "",
    val fileFormat: String = "PDF",
    val fileHash: String = "",
    val bankName: String = "",
    val cardId: String = "",
    val cardName: String = "",
    val lastFourDigits: String = "",
    val statementPeriod: String = "",
    val openingBalance: Double = 0.0,
    val closingBalance: Double = 0.0,
    val uploadDate: String = "",
    val extractedCount: Int = 0,
    val importedCount: Int = 0,
    val duplicatesSkippedCount: Int = 0,
    val reviewRequiredCount: Int = 0,
    val status: String = "IMPORTED",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExpenseBudget(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = "GROCERIES",
    val period: String = "MONTHLY",
    val limitAmount: Double = 0.0,
    val currency: String = "USD",
    val alertAt50: Boolean = true,
    val alertAt75: Boolean = true,
    val alertAt90: Boolean = true,
    val alertAt100: Boolean = true,
    val rolloverEnabled: Boolean = false,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MerchantRule(
    @DocumentId val id: String = "",
    val userId: String = "",
    val matchPattern: String = "",
    val normalizedMerchant: String = "",
    val defaultCategory: String = "OTHER",
    val defaultSubcategory: String = "",
    val businessDefault: Boolean = false,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val cardId: String = "",
    val cardName: String = "",
    val bankName: String = "",
    val amount: Double = 0.0,
    val currency: String = "USD",
    val paymentDate: String = "",
    val paymentType: String = "FULL",
    val confirmationRef: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CardOffer(
    @DocumentId val id: String = "",
    val userId: String = "",
    val cardId: String = "",
    val cardName: String = "",
    val bankName: String = "",
    val title: String = "",
    val merchant: String = "",
    val category: String = "SHOPPING",
    val discountPercent: Double = 0.0,
    val cashbackAmount: Double = 0.0,
    val bonusPoints: Long = 0L,
    val minSpend: Double = 0.0,
    val maxReward: Double = 0.0,
    val currency: String = "USD",
    val startDate: String = "",
    val expirationDate: String = "",
    val terms: String = "",
    val activated: Boolean = false,
    val favorite: Boolean = false,
    val used: Boolean = false,
    val sourceLabel: String = "MANUAL",
    val lastVerifiedDate: String = "",
    val countryCode: String = "",
    val networkRequirement: String = "",
    val officialUrl: String = "",
    val verifiedEligibilityKnown: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WelcomeBonus(
    @DocumentId val id: String = "",
    val userId: String = "",
    val cardId: String = "",
    val cardName: String = "",
    val bankName: String = "",
    val bonusAmount: Long = 0L,
    val rewardType: String = "POINTS",
    val estimatedValue: Double = 0.0,
    val currency: String = "USD",
    val minimumSpend: Double = 0.0,
    val qualifyingSpend: Double = 0.0,
    val openingDate: String = "",
    val deadlineDate: String = "",
    val expectedFulfillmentDate: String = "",
    val bonusReceived: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val progressPercent: Double
        get() = if (minimumSpend > 0.0) ((qualifyingSpend / minimumSpend) * 100.0).coerceIn(0.0, 100.0) else 0.0
    val remainingSpend: Double
        get() = (minimumSpend - qualifyingSpend).coerceAtLeast(0.0)
}

@Keep
@IgnoreExtraProperties
data class CardBenefit(
    @DocumentId val id: String = "",
    val userId: String = "",
    val cardId: String = "",
    val cardName: String = "",
    val bankName: String = "",
    val benefitName: String = "",
    val category: String = "TRAVEL",
    val totalValue: Double = 0.0,
    val usedValue: Double = 0.0,
    val currency: String = "USD",
    val expirationDate: String = "",
    val cashEquivalent: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val remainingValue: Double get() = (totalValue - usedValue).coerceAtLeast(0.0)
    val utilizationPercent: Double get() = if (totalValue > 0.0) ((usedValue / totalValue) * 100.0).coerceIn(0.0, 100.0) else 0.0
}

@Keep
@IgnoreExtraProperties
data class SubscriptionItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val cardId: String = "",
    val cardName: String = "",
    val merchant: String = "",
    val amount: Double = 0.0,
    val previousAmount: Double = 0.0,
    val currency: String = "USD",
    val frequency: String = "MONTHLY",
    val nextBillingDate: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val priceIncreased: Boolean get() = previousAmount > 0.0 && amount > previousAmount
    val monthlyEquivalent: Double
        get() = when (frequency) {
            "YEARLY" -> amount / 12.0
            "QUARTERLY" -> amount / 3.0
            else -> amount
        }
}

@Keep
@IgnoreExtraProperties
data class FamilyMember(
    @DocumentId val id: String = "",
    val userId: String = "",
    val memberName: String = "",
    val memberEmail: String = "",
    val role: String = "VIEWER",
    val inviteStatus: String = "INVITED",
    val sharedCardIdsCsv: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReminderItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val cardId: String = "",
    val title: String = "",
    val message: String = "",
    val reminderType: String = "PAYMENT_DUE",
    val dueDate: String = "",
    val read: Boolean = false,
    val snoozedUntil: String = "",
    val resolved: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TravelTrip(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val destinationCountryCode: String = "GB",
    val destinationCurrency: String = "GBP",
    val budgetCurrency: String = "USD",
    val budgetAmount: Double = 0.0,
    val startDate: String = "",
    val endDate: String = "",
    val packedCardIdsCsv: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class DashboardPortfolioFilter(
    val countryCode: String? = null,
    val cardId: String? = null,
    val transactionCurrency: String? = null,
    val showOriginalCurrencyRows: Boolean = true
)

// --- Derived & UI Domain Models ---

data class SmartWalletRecommendation(
    val rank: Int,
    val card: CreditCard,
    val appliedMultiplier: Double,
    val estimatedPoints: Long,
    val estimatedCashback: Double,
    val estimatedMonetaryValue: Double,
    val offerBonusValue: Double,
    val contributesToWelcomeBonus: Boolean,
    val welcomeBonusRemaining: Double,
    val reason: String,
    val uncertaintyNote: String? = null,
    val estimatedFxFeeAmount: Double = 0.0,
    val netEffectiveValue: Double = estimatedMonetaryValue
)

data class AnnualFeeAnalysis(
    val card: CreditCard,
    val cashCreditsUsed: Double,
    val nonCashPerksUsed: Double,
    val totalBenefitsAvailable: Double,
    val remainingCredits: Double,
    val estimatedAnnualRewardsValue: Double,
    val netAnnualValue: Double,
    val verdict: String, // KEEP, USE_BENEFITS, CONSIDER_DOWNGRADE, CONSIDER_CANCEL
    val explanation: String
)

data class TransactionAnomaly(
    val transaction: CardTransaction,
    val detectionType: String, // DUPLICATE_CHARGE, UNUSUAL_LARGE, RAPID_FREQUENCY, USER_FLAGGED, CATEGORY_SPIKE, UNFAMILIAR_MERCHANT, SUBSCRIPTION_INCREASE
    val severity: String, // HIGH, MEDIUM
    val reason: String,
    val recommendedAction: String
)

data class TransactionSplitPart(
    val category: String,
    val amount: Double
)

data class ExtractedTransactionDraft(
    val merchant: String,
    val originalDescription: String = merchant,
    val amount: Double,
    val date: String,
    val postingDate: String = date,
    val category: String,
    val type: String,
    val potentialDuplicate: Boolean = false,
    val potentialDuplicateReason: String = "",
    val pending: Boolean = false,
    val needsReview: Boolean = false,
    val selected: Boolean = true,
    val currency: String = "",
    val originalAmount: Double = 0.0,
    val originalCurrency: String = "",
    val foreignTransactionFee: Double = 0.0,
    val merchantCountryCode: String = ""
)

data class ExtractedStatementDraft(
    val fileName: String,
    val fileFormat: String = "PDF",
    val fileHash: String = "",
    val bankName: String? = null,
    val cardName: String? = null,
    val lastFourDigits: String? = null,
    val network: String? = null,
    val currency: String? = null,
    val cardholderName: String? = null,
    val statementPeriod: String? = null,
    val openingBalance: Double? = null,
    val closingBalance: Double? = null,
    val creditLimit: Double? = null,
    val availableCredit: Double? = null,
    val statementBalance: Double?,
    val minimumPaymentDue: Double?,
    val paymentDueDate: String?,
    val pointsBalance: Long? = null,
    val pointsEarnedThisPeriod: Long? = null,
    val pointsRedeemedThisPeriod: Long? = null,
    val rewardProgram: String? = null,
    val transactions: List<ExtractedTransactionDraft>,
    val extractionNote: String,
    val duplicateUploadWarning: String? = null,
    val suggestedCardId: String? = null,
    val cardMatchedConfidently: Boolean = true,
    val countryCode: String? = null
)

data class StatementSummaryEdits(
    val creditLimit: Double? = null,
    val statementBalance: Double? = null,
    val minimumPaymentDue: Double? = null,
    val paymentDueDate: String? = null,
    val pointsBalance: Long? = null,
    val rewardProgram: String? = null
)

data class AiChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val timestampLabel: String,
    val isStreaming: Boolean = false
)

enum class ExpenseSubPage(val label: String) {
    OVERVIEW("Overview"),
    TRANSACTIONS("Transactions"),
    UPLOADS("Uploads"),
    ANALYTICS("Analytics"),
    CATEGORIES("Categories"),
    BUDGETS("Budgets"),
    RECURRING("Recurring"),
    MERCHANTS("Merchants"),
    REPORTS("Reports")
}

enum class ExpenseDateRange(val label: String) {
    THIS_MONTH("This Month"),
    LAST_MONTH("Last Month"),
    LAST_3_MONTHS("3 Months"),
    LAST_6_MONTHS("6 Months"),
    THIS_YEAR("This Year"),
    ALL_TIME("All Time"),
    CUSTOM("Custom")
}

enum class ExpenseSortOrder(val label: String) {
    DATE_DESC("Newest First"),
    DATE_ASC("Oldest First"),
    AMOUNT_DESC("Highest Amount"),
    AMOUNT_ASC("Lowest Amount")
}

data class ExpenseFilter(
    val selectedCardIds: Set<String> = emptySet(),
    val selectedBanks: Set<String> = emptySet(),
    val selectedCategories: Set<String> = emptySet(),
    val selectedTypes: Set<String> = emptySet(),
    val dateRange: ExpenseDateRange = ExpenseDateRange.ALL_TIME,
    val customStartDate: String = "",
    val customEndDate: String = "",
    val searchQuery: String = "",
    val minAmount: Double? = null,
    val maxAmount: Double? = null,
    val sortOrder: ExpenseSortOrder = ExpenseSortOrder.DATE_DESC,
    val onlyNeedsReview: Boolean = false,
    val includeExcluded: Boolean = false,
    val businessOnly: Boolean = false
)

data class ExpenseKpiSummary(
    val grossPurchaseSpend: Double,
    val refundsAndReversals: Double,
    val netPurchaseSpend: Double,
    val totalPaymentsMade: Double,
    val totalFeesAndInterest: Double,
    val cashAdvancesAndTransfers: Double,
    val cashbackAndRewardCredits: Double,
    val transactionCount: Int,
    val purchaseCount: Int,
    val thisMonthNetSpend: Double,
    val thisYearNetSpend: Double,
    val largestPurchase: CardTransaction?,
    val averagePurchase: Double,
    val topCategory: String?,
    val topMerchant: String?
)

data class MonthlySpendPoint(
    val yearMonth: String, // YYYY-MM
    val label: String,     // Dec '26
    val currentAmount: Double,
    val priorYearAmount: Double
)

data class CategorySpendSlice(
    val category: String,
    val amount: Double,
    val percent: Double,
    val transactionCount: Int
)

data class CardSpendPoint(
    val cardId: String,
    val cardName: String,
    val bankName: String,
    val lastFour: String,
    val netSpend: Double,
    val transactionCount: Int,
    val refunds: Double,
    val feesAndInterest: Double,
    val colorHex: String
)

data class WeekdaySpendPoint(
    val dayIndex: Int, // 1=Mon..7=Sun
    val label: String,
    val totalSpend: Double,
    val avgSpend: Double,
    val txCount: Int
)

data class MerchantSpendBar(
    val merchant: String,
    val totalSpend: Double,
    val transactionCount: Int,
    val averageAmount: Double,
    val topCategory: String
)

data class MonthlyCategoryComparison(
    val yearMonth: String,
    val label: String,
    val categoryAmounts: Map<String, Double>
)

data class FixedVsVariableSummary(
    val fixedAmount: Double,
    val variableAmount: Double,
    val fixedPercent: Double,
    val variablePercent: Double,
    val fixedByCategory: Map<String, Double>
)

data class CalendarDaySpend(
    val isoDate: String,
    val dayOfMonth: Int,
    val totalSpend: Double,
    val txCount: Int
)

data class RefundFeeSummary(
    val grossPurchases: Double,
    val refundsAndReversals: Double,
    val netPurchases: Double,
    val feesPaid: Double,
    val interestPaid: Double,
    val paymentsMade: Double,
    val rewardCredits: Double
)

data class CumulativeSpendPoint(
    val dayLabel: String,
    val currentYearCumulative: Double,
    val priorYearCumulative: Double
)

data class DuplicateTransactionPair(
    val primary: CardTransaction,
    val duplicate: CardTransaction,
    val reason: String,
    val confidenceLabel: String
)

data class BudgetStatusItem(
    val budget: ExpenseBudget,
    val spent: Double,
    val rolloverCarryover: Double,
    val effectiveLimit: Double,
    val remaining: Double,
    val percentUsed: Double,
    val projectedEndOfPeriodSpend: Double,
    val priorPeriodSpend: Double,
    val alertLevel: Int // 0, 50, 75, 90, 100
)

data class BudgetAlertNotice(
    val category: String,
    val thresholdPercent: Int,
    val spent: Double,
    val limit: Double,
    val message: String
)

data class DetectedRecurringCandidate(
    val merchant: String,
    val typicalAmount: Double,
    val previousAmount: Double,
    val frequency: String,
    val cardId: String,
    val cardName: String,
    val lastChargedDate: String,
    val nextExpectedDate: String,
    val occurrenceCount: Int,
    val priceIncreased: Boolean,
    val alreadyTracked: Boolean
)

data class MerchantIntelSummary(
    val normalizedMerchant: String,
    val originalVariations: List<String>,
    val primaryCategory: String,
    val totalSpend: Double,
    val transactionCount: Int,
    val averageAmount: Double,
    val firstDate: String,
    val lastDate: String,
    val cardNames: List<String>,
    val trendDeltaPercent: Double
)

enum class ExpenseReportType(val title: String, val subtitle: String) {
    MONTHLY_EXPENSE("Monthly Expense Report", "Full month summary, category split & itemized purchases"),
    YEARLY_EXPENSE("Yearly Expense Report", "Annual spending trajectory & year-to-date totals"),
    CARD_WISE("Card-Wise Spending Report", "Monthly, yearly, refunds, fees & top merchants per card"),
    CATEGORY_WISE("Category-Wise Report", "Detailed breakdown across all 26 expense categories"),
    MERCHANT_WISE("Merchant-Wise Report", "Consolidated merchant totals, counts & averages"),
    SUBSCRIPTION_RECURRING("Subscription & Recurring Report", "Active subscriptions, price hikes & annual cost"),
    BUDGET_PERFORMANCE("Budget Performance Report", "Limits vs actuals, projections & threshold alerts"),
    REFUND_FEE_INTEREST("Refund, Fee & Interest Report", "Gross vs net purchases, refunds, interest & fees")
}

enum class ExpenseExportFormat(val label: String, val extension: String, val mimeType: String) {
    CSV("CSV", "csv", "text/csv"),
    EXCEL("Excel (.xlsx)", "xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
    PDF("PDF Report", "pdf", "application/pdf")
}

enum class CardWiseDestination(val title: String, val group: String) {
    OVERVIEW("Overview", "Core"),
    EXPENSE_TRACKER("Expense Tracker", "Core"),
    CARDS("My Credit Cards", "Core"),
    BILLS("Bills & Payments", "Core"),
    REWARDS("Rewards & Points", "Rewards"),
    OFFERS("Offers & Promotions", "Rewards"),
    SMART_WALLET("Smart Wallet", "Intelligence"),
    TRAVEL_WALLET("Travel Wallet", "Intelligence"),
    EXPIRATION_RADAR("Expiration Radar", "Intelligence"),
    FEE_OPTIMIZER("Annual Fee Optimizer", "Intelligence"),
    WELCOME_BONUSES("Welcome Bonus Tracker", "Intelligence"),
    TRANSACTION_ALERTS("Transaction Alerts", "Insights"),
    ANALYTICS("Spending Analytics", "Insights"),
    CREDIT_HEALTH("Credit Health", "Insights"),
    BENEFITS("Card Benefits", "Portfolio"),
    SUBSCRIPTIONS("Subscriptions", "Portfolio"),
    AI_ASSISTANT("AI Financial Assistant", "Intelligence"),
    FAMILY("Family Management", "Account"),
    NOTIFICATIONS("Notification Center", "Account"),
    SETTINGS("Settings", "Account")
}

object CardTransactionTypes {
    val ALL = listOf(
        "PURCHASE",
        "REFUND",
        "REVERSAL",
        "CREDIT_CARD_PAYMENT",
        "ANNUAL_FEE",
        "INTEREST_CHARGE",
        "LATE_PAYMENT_FEE",
        "FOREIGN_TRANSACTION_FEE",
        "CASH_ADVANCE",
        "BALANCE_TRANSFER",
        "ADJUSTMENT",
        "CASHBACK_REWARD_CREDIT"
    )

    fun normalize(raw: String?): String {
        val clean = raw.orEmpty().trim().uppercase().replace(" ", "_").replace("-", "_")
        return when (clean) {
            "PAYMENT", "CARD_PAYMENT", "BILL_PAYMENT" -> "CREDIT_CARD_PAYMENT"
            "FEE" -> "ANNUAL_FEE"
            "LATE_FEE" -> "LATE_PAYMENT_FEE"
            "INTEREST", "FINANCE_CHARGE" -> "INTEREST_CHARGE"
            "FX_FEE", "FOREIGN_FEE" -> "FOREIGN_TRANSACTION_FEE"
            "CASHBACK", "REWARD_CREDIT", "STATEMENT_CREDIT" -> "CASHBACK_REWARD_CREDIT"
            in ALL -> clean
            else -> "PURCHASE"
        }
    }

    fun isPurchaseSpending(raw: String): Boolean = normalize(raw) == "PURCHASE"

    fun isSpendReduction(raw: String): Boolean = normalize(raw) in setOf("REFUND", "REVERSAL")

    fun isPayment(raw: String): Boolean = normalize(raw) == "CREDIT_CARD_PAYMENT"

    fun isFeeOrInterest(raw: String): Boolean = normalize(raw) in setOf(
        "ANNUAL_FEE", "INTEREST_CHARGE", "LATE_PAYMENT_FEE", "FOREIGN_TRANSACTION_FEE"
    )

    fun isNonSpendingDebtMove(raw: String): Boolean = normalize(raw) in setOf(
        "CASH_ADVANCE", "BALANCE_TRANSFER"
    )

    fun displayLabel(raw: String): String = when (normalize(raw)) {
        "PURCHASE" -> "Purchase"
        "REFUND" -> "Refund"
        "REVERSAL" -> "Reversal"
        "CREDIT_CARD_PAYMENT" -> "Credit Card Payment"
        "ANNUAL_FEE" -> "Annual Fee"
        "INTEREST_CHARGE" -> "Interest Charge"
        "LATE_PAYMENT_FEE" -> "Late Payment Fee"
        "FOREIGN_TRANSACTION_FEE" -> "Foreign Tx Fee"
        "CASH_ADVANCE" -> "Cash Advance"
        "BALANCE_TRANSFER" -> "Balance Transfer"
        "ADJUSTMENT" -> "Adjustment"
        "CASHBACK_REWARD_CREDIT" -> "Cashback / Reward Credit"
        else -> raw.lowercase().replace("_", " ").replaceFirstChar { it.uppercase() }
    }
}

object CardCategories {
    val ALL = listOf(
        "GROCERIES",
        "RESTAURANTS_DINING",
        "TRAVEL",
        "HOTELS_ACCOMMODATION",
        "AIRLINES",
        "TRANSPORTATION",
        "FUEL_GAS",
        "SHOPPING",
        "ELECTRONICS",
        "CLOTHING_FASHION",
        "ENTERTAINMENT",
        "MOVIES_EVENTS",
        "HEALTHCARE_MEDICAL",
        "PHARMACY",
        "INSURANCE",
        "UTILITIES",
        "INTERNET_MOBILE",
        "EDUCATION",
        "HOME_FURNITURE",
        "AUTOMOTIVE",
        "PERSONAL_CARE",
        "FITNESS_GYM",
        "SUBSCRIPTIONS",
        "GOVERNMENT_TAXES",
        "PROFESSIONAL_SERVICES",
        "OTHER"
    )

    val FIXED_CATEGORIES = setOf(
        "INSURANCE",
        "UTILITIES",
        "INTERNET_MOBILE",
        "SUBSCRIPTIONS",
        "EDUCATION",
        "GOVERNMENT_TAXES"
    )

    val BANKS = listOf(
        "Chase", "American Express", "Capital One", "Citi",
        "Bank of America", "Discover", "Wells Fargo", "US Bank",
        "HDFC Bank", "ICICI Bank", "SBI Card", "Axis Bank", "Kotak Mahindra", "IndusInd Bank",
        "Barclays", "HSBC", "Lloyds Bank", "NatWest", "Santander",
        "Deutsche Bank", "BNP Paribas", "N26", "Bunq",
        "RBC", "TD Bank", "Scotiabank", "BMO", "CIBC",
        "CommBank", "ANZ", "Westpac", "NAB",
        "SMBC", "MUFG", "Rakuten Card", "JCB",
        "DBS", "OCBC", "UOB",
        "Emirates NBD", "ADCB", "First Abu Dhabi Bank",
        "UBS", "Swisscard", "Standard Chartered",
        "Wise", "Revolut", "Other"
    )

    val NETWORKS = listOf("VISA", "MASTERCARD", "AMEX", "DISCOVER", "RUPAY", "JCB", "UNIONPAY", "DINERS")

    val CARD_COLORS = listOf(
        "#14213D", "#0F4C5C", "#1B4332", "#3C096C",
        "#7F1D1D", "#92400E", "#1E3A8A", "#27272A"
    )

    fun normalize(raw: String?): String {
        val clean = raw.orEmpty().trim().uppercase().replace("&", "").replace(" ", "_").replace("__", "_")
        return when (clean) {
            "DINING", "RESTAURANTS", "FOOD", "RESTAURANTS_AND_DINING" -> "RESTAURANTS_DINING"
            "GAS", "FUEL", "FUEL_AND_GAS" -> "FUEL_GAS"
            "HEALTHCARE", "MEDICAL", "HEALTHCARE_AND_MEDICAL" -> "HEALTHCARE_MEDICAL"
            "HOTELS", "HOTELS_AND_ACCOMMODATION" -> "HOTELS_ACCOMMODATION"
            "CLOTHING", "FASHION", "CLOTHING_AND_FASHION" -> "CLOTHING_FASHION"
            "MOVIES", "EVENTS", "MOVIES_AND_EVENTS" -> "MOVIES_EVENTS"
            "INTERNET", "MOBILE", "INTERNET_AND_MOBILE", "TELECOM" -> "INTERNET_MOBILE"
            "HOME", "FURNITURE", "HOME_AND_FURNITURE" -> "HOME_FURNITURE"
            "FITNESS", "GYM", "FITNESS_AND_GYM" -> "FITNESS_GYM"
            "GOVERNMENT", "TAXES", "GOVERNMENT_AND_TAXES" -> "GOVERNMENT_TAXES"
            in ALL -> clean
            else -> "OTHER"
        }
    }

    fun toRewardBucket(category: String): String = when (normalize(category)) {
        "GROCERIES" -> "GROCERIES"
        "RESTAURANTS_DINING" -> "DINING"
        "TRAVEL", "HOTELS_ACCOMMODATION", "AIRLINES", "TRANSPORTATION" -> "TRAVEL"
        "FUEL_GAS" -> "GAS"
        "SHOPPING", "ELECTRONICS", "CLOTHING_FASHION", "HOME_FURNITURE" -> "SHOPPING"
        else -> "OTHER"
    }

    fun displayLabel(raw: String): String = when (normalize(raw)) {
        "GROCERIES" -> "Groceries"
        "RESTAURANTS_DINING" -> "Restaurants & Dining"
        "TRAVEL" -> "Travel"
        "HOTELS_ACCOMMODATION" -> "Hotels & Accommodation"
        "AIRLINES" -> "Airlines"
        "TRANSPORTATION" -> "Transportation"
        "FUEL_GAS" -> "Fuel & Gas"
        "SHOPPING" -> "Shopping"
        "ELECTRONICS" -> "Electronics"
        "CLOTHING_FASHION" -> "Clothing & Fashion"
        "ENTERTAINMENT" -> "Entertainment"
        "MOVIES_EVENTS" -> "Movies & Events"
        "HEALTHCARE_MEDICAL" -> "Healthcare & Medical"
        "PHARMACY" -> "Pharmacy"
        "INSURANCE" -> "Insurance"
        "UTILITIES" -> "Utilities"
        "INTERNET_MOBILE" -> "Internet & Mobile"
        "EDUCATION" -> "Education"
        "HOME_FURNITURE" -> "Home & Furniture"
        "AUTOMOTIVE" -> "Automotive"
        "PERSONAL_CARE" -> "Personal Care"
        "FITNESS_GYM" -> "Fitness & Gym"
        "SUBSCRIPTIONS" -> "Subscriptions"
        "GOVERNMENT_TAXES" -> "Government & Taxes"
        "PROFESSIONAL_SERVICES" -> "Professional Services"
        else -> "Other"
    }
}
