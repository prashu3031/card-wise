package com.example.data

import com.example.model.CardBenefit
import com.example.model.CardOffer
import com.example.model.CardTransaction
import com.example.model.CreditCard
import com.example.model.ExpenseBudget
import com.example.model.FamilyMember
import com.example.model.MerchantRule
import com.example.model.PaymentRecord
import com.example.model.ReminderItem
import com.example.model.StatementUploadRecord
import com.example.model.SubscriptionItem
import com.example.model.TravelTrip
import com.example.model.UserProfile
import com.example.model.WelcomeBonus

data class CardWisePortfolioData(
    val profile: UserProfile = UserProfile(),
    val cards: List<CreditCard> = emptyList(),
    val transactions: List<CardTransaction> = emptyList(),
    val payments: List<PaymentRecord> = emptyList(),
    val offers: List<CardOffer> = emptyList(),
    val welcomeBonuses: List<WelcomeBonus> = emptyList(),
    val benefits: List<CardBenefit> = emptyList(),
    val subscriptions: List<SubscriptionItem> = emptyList(),
    val familyMembers: List<FamilyMember> = emptyList(),
    val reminders: List<ReminderItem> = emptyList(),
    val statementUploads: List<StatementUploadRecord> = emptyList(),
    val budgets: List<ExpenseBudget> = emptyList(),
    val merchantRules: List<MerchantRule> = emptyList(),
    val trips: List<TravelTrip> = emptyList()
)

/**
 * Isolated realistic Demo Portfolio (explicitly labeled DEMO — never written to live user Firestore).
 */
object DemoPortfolioFactory {

    fun create(displayName: String = "Demo User", email: String? = null): CardWisePortfolioData {
        val cards = listOf(
            CreditCard(
                id = "demo_chase_sapphire",
                userId = "demo",
                bankName = "Chase",
                cardName = "Sapphire Preferred",
                network = "VISA",
                lastFourDigits = "4821",
                cardholderName = displayName,
                currency = "USD",
                creditLimit = 18000.0,
                currentBalance = 2460.50,
                statementBalance = 1890.00,
                minimumPaymentDue = 45.00,
                statementClosingDay = 22,
                paymentDueDay = 18,
                paymentDueDate = "2026-12-18",
                paymentStatus = "DUE_SOON",
                lastPaymentAmount = 1620.00,
                lastPaymentDate = "2026-11-16",
                annualFee = 95.0,
                openingDate = "2024-03-10",
                renewalDate = "2027-03-10",
                activeTracking = true,
                rewardProgram = "Chase Ultimate Rewards",
                pointsBalance = 78450L,
                pointsEarnedMonth = 4820L,
                pointsEarnedYear = 46200L,
                pointsRedeemed = 25000L,
                cashbackEarned = 50.0,
                pointValueCents = 2.0,
                pointsExpiringSoon = 0L,
                pointsExpirationDate = "",
                baseRewardRate = 1.0,
                diningRate = 3.0,
                groceryRate = 3.0,
                travelRate = 2.0,
                gasRate = 1.0,
                shoppingRate = 1.0,
                cardColorHex = "#1E3A8A",
                dataSource = "DEMO"
            ),
            CreditCard(
                id = "demo_amex_gold",
                userId = "demo",
                bankName = "American Express",
                cardName = "Amex Gold Card",
                network = "AMEX",
                lastFourDigits = "9014",
                cardholderName = displayName,
                currency = "USD",
                creditLimit = 25000.0,
                currentBalance = 3920.80,
                statementBalance = 3150.00,
                minimumPaymentDue = 95.00,
                statementClosingDay = 26,
                paymentDueDay = 21,
                paymentDueDate = "2026-12-21",
                paymentStatus = "PENDING",
                lastPaymentAmount = 2940.00,
                lastPaymentDate = "2026-11-20",
                annualFee = 325.0,
                openingDate = "2026-10-05",
                renewalDate = "2027-10-05",
                activeTracking = true,
                rewardProgram = "Amex Membership Rewards",
                pointsBalance = 64200L,
                pointsEarnedMonth = 6150L,
                pointsEarnedYear = 31800L,
                pointsRedeemed = 0L,
                cashbackEarned = 0.0,
                pointValueCents = 2.0,
                pointsExpiringSoon = 0L,
                pointsExpirationDate = "",
                baseRewardRate = 1.0,
                diningRate = 4.0,
                groceryRate = 4.0,
                travelRate = 3.0,
                gasRate = 1.0,
                shoppingRate = 1.0,
                cardColorHex = "#92400E",
                dataSource = "DEMO"
            ),
            CreditCard(
                id = "demo_capone_vx",
                userId = "demo",
                bankName = "Capital One",
                cardName = "Venture X",
                network = "VISA",
                lastFourDigits = "7732",
                cardholderName = displayName,
                currency = "USD",
                creditLimit = 30000.0,
                currentBalance = 1480.00,
                statementBalance = 1480.00,
                minimumPaymentDue = 35.00,
                statementClosingDay = 10,
                paymentDueDay = 5,
                paymentDueDate = "2027-01-05",
                paymentStatus = "PAID",
                lastPaymentAmount = 2110.00,
                lastPaymentDate = "2026-12-03",
                annualFee = 395.0,
                openingDate = "2025-01-15",
                renewalDate = "2027-01-15",
                activeTracking = true,
                rewardProgram = "Capital One Miles",
                pointsBalance = 92500L,
                pointsEarnedMonth = 3200L,
                pointsEarnedYear = 54000L,
                pointsRedeemed = 40000L,
                cashbackEarned = 0.0,
                pointValueCents = 1.85,
                pointsExpiringSoon = 12500L,
                pointsExpirationDate = "2027-01-10",
                baseRewardRate = 2.0,
                diningRate = 2.0,
                groceryRate = 2.0,
                travelRate = 5.0,
                gasRate = 2.0,
                shoppingRate = 2.0,
                cardColorHex = "#14213D",
                dataSource = "DEMO"
            ),
            CreditCard(
                id = "demo_citi_custom",
                userId = "demo",
                bankName = "Citi",
                cardName = "Custom Cash",
                network = "MASTERCARD",
                lastFourDigits = "3356",
                cardholderName = displayName,
                currency = "USD",
                creditLimit = 8500.0,
                currentBalance = 3120.00,
                statementBalance = 2640.00,
                minimumPaymentDue = 68.00,
                statementClosingDay = 14,
                paymentDueDay = 12,
                paymentDueDate = "2026-12-12",
                paymentStatus = "OVERDUE",
                lastPaymentAmount = 450.00,
                lastPaymentDate = "2026-11-11",
                annualFee = 0.0,
                openingDate = "2023-06-20",
                renewalDate = "2027-06-20",
                activeTracking = true,
                rewardProgram = "Citi ThankYou Points",
                pointsBalance = 28900L,
                pointsEarnedMonth = 2400L,
                pointsEarnedYear = 24500L,
                pointsRedeemed = 10000L,
                cashbackEarned = 185.0,
                pointValueCents = 1.4,
                pointsExpiringSoon = 8400L,
                pointsExpirationDate = "2027-02-02",
                baseRewardRate = 1.0,
                diningRate = 1.0,
                groceryRate = 1.0,
                travelRate = 1.0,
                gasRate = 5.0,
                shoppingRate = 1.0,
                cardColorHex = "#0F4C5C",
                dataSource = "DEMO"
            ),
            CreditCard(
                id = "demo_discover_it",
                userId = "demo",
                bankName = "Discover",
                cardName = "Discover it Cash Back",
                network = "DISCOVER",
                lastFourDigits = "6108",
                cardholderName = displayName,
                currency = "USD",
                creditLimit = 10000.0,
                currentBalance = 640.00,
                statementBalance = 980.00,
                minimumPaymentDue = 35.00,
                statementClosingDay = 28,
                paymentDueDay = 24,
                paymentDueDate = "2026-12-24",
                paymentStatus = "PARTIALLY_PAID",
                lastPaymentAmount = 340.00,
                lastPaymentDate = "2026-12-10",
                annualFee = 0.0,
                openingDate = "2022-09-01",
                renewalDate = "2027-09-01",
                activeTracking = true,
                rewardProgram = "Discover Cashback Bonus",
                pointsBalance = 0L,
                pointsEarnedMonth = 0L,
                pointsEarnedYear = 0L,
                pointsRedeemed = 0L,
                cashbackEarned = 312.40,
                pointValueCents = 1.0,
                pointsExpiringSoon = 0L,
                pointsExpirationDate = "",
                baseRewardRate = 1.0,
                diningRate = 1.0,
                groceryRate = 1.0,
                travelRate = 1.0,
                gasRate = 1.0,
                shoppingRate = 5.0,
                cardColorHex = "#7F1D1D",
                dataSource = "DEMO",
                countryCode = "US",
                noForeignTransactionFee = true
            ),
            CreditCard(
                id = "demo_hdfc_infinia",
                userId = "demo",
                bankName = "HDFC Bank",
                cardName = "Infinia Metal",
                network = "VISA",
                lastFourDigits = "2094",
                cardholderName = displayName,
                currency = "INR",
                creditLimit = 1200000.0,
                currentBalance = 84500.0,
                statementBalance = 62000.0,
                minimumPaymentDue = 3100.0,
                statementClosingDay = 18,
                paymentDueDay = 7,
                paymentDueDate = "2027-01-07",
                paymentStatus = "PENDING",
                lastPaymentAmount = 54000.0,
                lastPaymentDate = "2026-12-05",
                annualFee = 12500.0,
                openingDate = "2024-08-12",
                renewalDate = "2027-08-12",
                activeTracking = true,
                rewardProgram = "HDFC Reward Points",
                pointsBalance = 42800L,
                pointsEarnedMonth = 4200L,
                pointsEarnedYear = 38500L,
                pointsRedeemed = 12000L,
                cashbackEarned = 0.0,
                pointValueCents = 100.0,
                pointsExpiringSoon = 0L,
                pointsExpirationDate = "",
                baseRewardRate = 3.3,
                diningRate = 3.3,
                groceryRate = 3.3,
                travelRate = 16.5,
                gasRate = 3.3,
                shoppingRate = 3.3,
                cardColorHex = "#111827",
                dataSource = "DEMO",
                countryCode = "IN",
                issuerId = "hdfc_in",
                foreignTransactionFeePercent = 2.0,
                noForeignTransactionFee = false,
                billingCycleDay = 18
            ),
            CreditCard(
                id = "demo_barclays_avios",
                userId = "demo",
                bankName = "Barclays",
                cardName = "Barclaycard Avios Plus",
                network = "MASTERCARD",
                lastFourDigits = "8841",
                cardholderName = displayName,
                currency = "GBP",
                creditLimit = 10000.0,
                currentBalance = 940.0,
                statementBalance = 940.0,
                minimumPaymentDue = 45.0,
                statementClosingDay = 20,
                paymentDueDay = 14,
                paymentDueDate = "2027-01-14",
                paymentStatus = "PENDING",
                lastPaymentAmount = 780.0,
                lastPaymentDate = "2026-12-10",
                annualFee = 240.0,
                openingDate = "2025-04-01",
                renewalDate = "2027-04-01",
                activeTracking = true,
                rewardProgram = "British Airways Avios",
                pointsBalance = 36500L,
                pointsEarnedMonth = 1900L,
                pointsEarnedYear = 29400L,
                pointsRedeemed = 0L,
                cashbackEarned = 0.0,
                pointValueCents = 1.5,
                pointsExpiringSoon = 0L,
                pointsExpirationDate = "",
                baseRewardRate = 1.5,
                diningRate = 1.5,
                groceryRate = 1.5,
                travelRate = 1.5,
                gasRate = 1.5,
                shoppingRate = 1.5,
                cardColorHex = "#0369A1",
                dataSource = "DEMO",
                countryCode = "GB",
                issuerId = "barclays_gb",
                foreignTransactionFeePercent = 2.99,
                noForeignTransactionFee = false,
                billingCycleDay = 20
            )
        )

        val transactions = listOf(
            CardTransaction(
                id = "demo_tx_1", userId = "demo", cardId = "demo_amex_gold", cardName = "Amex Gold Card",
                bankName = "American Express", lastFourDigits = "9014",
                merchant = "Whole Foods Market", originalDescription = "WHOLEFDS FRISCO TX #104",
                amount = 184.60, currency = "USD", category = "GROCERIES",
                transactionDate = "2026-12-13", postingDate = "2026-12-14",
                transactionType = "PURCHASE", statementPeriod = "Nov 27 – Dec 26, 2026",
                importId = "demo_imp_1", rewardPointsEarned = 738L,
                cashbackEarned = 0.0, alertStatus = "NONE", alertReason = "", notes = "Weekly groceries",
                reviewed = true, dataSource = "DEMO"
            ),
            CardTransaction(
                id = "demo_tx_2", userId = "demo", cardId = "demo_chase_sapphire", cardName = "Sapphire Preferred",
                bankName = "Chase", lastFourDigits = "4821",
                merchant = "Uber", originalDescription = "UBER *TRIP HELP.UBER.COM CA",
                amount = 42.80, currency = "USD", category = "TRANSPORTATION",
                transactionDate = "2026-12-12", postingDate = "2026-12-13",
                transactionType = "PURCHASE", statementPeriod = "Nov 23 – Dec 22, 2026",
                importId = "demo_imp_2", rewardPointsEarned = 86L,
                cashbackEarned = 0.0, alertStatus = "NONE", alertReason = "", notes = "Airport ride",
                reviewed = false, dataSource = "DEMO"
            ),
            CardTransaction(
                id = "demo_tx_3", userId = "demo", cardId = "demo_chase_sapphire", cardName = "Sapphire Preferred",
                bankName = "Chase", lastFourDigits = "4821",
                merchant = "Uber", originalDescription = "UBER *TRIP PENDING CA",
                amount = 42.80, currency = "USD", category = "TRANSPORTATION",
                transactionDate = "2026-12-12", postingDate = "2026-12-12",
                transactionType = "PURCHASE", statementPeriod = "Nov 23 – Dec 22, 2026",
                importId = "demo_imp_2", rewardPointsEarned = 86L,
                cashbackEarned = 0.0, alertStatus = "NONE", alertReason = "", notes = "Possible double post",
                pendingStatus = "PENDING", reviewed = false, dataSource = "DEMO"
            ),
            CardTransaction(
                id = "demo_tx_4", userId = "demo", cardId = "demo_capone_vx", cardName = "Venture X",
                bankName = "Capital One", lastFourDigits = "7732",
                merchant = "Apple Store", originalDescription = "APPLE STORE ONLINE CUPERTINO CA",
                amount = 1299.00, currency = "USD", category = "ELECTRONICS",
                transactionDate = "2026-12-10", postingDate = "2026-12-11",
                transactionType = "PURCHASE", statementPeriod = "Nov 11 – Dec 10, 2026",
                rewardPointsEarned = 2598L,
                cashbackEarned = 0.0, alertStatus = "NONE", alertReason = "", notes = "MacBook upgrade",
                businessExpense = true, reviewed = true, dataSource = "DEMO"
            ),
            CardTransaction(
                id = "demo_tx_5", userId = "demo", cardId = "demo_amex_gold", cardName = "Amex Gold Card",
                bankName = "American Express", lastFourDigits = "9014",
                merchant = "Osteria Mozza Dining", originalDescription = "TST*OSTERIA MOZZA LOS ANGELES CA",
                amount = 168.40, currency = "USD", category = "RESTAURANTS_DINING",
                transactionDate = "2026-12-09", postingDate = "2026-12-10",
                transactionType = "PURCHASE", statementPeriod = "Nov 27 – Dec 26, 2026",
                importId = "demo_imp_1", rewardPointsEarned = 674L,
                cashbackEarned = 0.0, alertStatus = "NONE", alertReason = "", notes = "Team dinner",
                reviewed = true, dataSource = "DEMO"
            ),
            CardTransaction(
                id = "demo_tx_6", userId = "demo", cardId = "demo_citi_custom", cardName = "Custom Cash",
                bankName = "Citi", lastFourDigits = "3356",
                merchant = "Shell", originalDescription = "SHELL OIL 5754421 FRISCO TX",
                amount = 64.50, currency = "USD", category = "FUEL_GAS",
                transactionDate = "2026-12-08", postingDate = "2026-12-08",
                transactionType = "PURCHASE", statementPeriod = "Nov 15 – Dec 14, 2026",
                rewardPointsEarned = 323L,
                cashbackEarned = 3.23, alertStatus = "NONE", alertReason = "", notes = "",
                reviewed = true, dataSource = "DEMO"
            ),
            CardTransaction(
                id = "demo_tx_7", userId = "demo", cardId = "demo_discover_it", cardName = "Discover it Cash Back",
                bankName = "Discover", lastFourDigits = "6108",
                merchant = "Amazon", originalDescription = "AMZN MKTP US*2R8K1 SEATTLE WA",
                amount = 219.99, currency = "USD", category = "SHOPPING",
                transactionDate = "2026-12-07", postingDate = "2026-12-08",
                transactionType = "PURCHASE", statementPeriod = "Nov 29 – Dec 28, 2026",
                rewardPointsEarned = 0L,
                cashbackEarned = 11.00, alertStatus = "NONE", alertReason = "", notes = "Q4 5% category",
                reviewed = true, dataSource = "DEMO"
            ),
            CardTransaction(
                id = "demo_tx_8", userId = "demo", cardId = "demo_capone_vx", cardName = "Venture X",
                bankName = "Capital One", lastFourDigits = "7732",
                merchant = "Costco Wholesale", originalDescription = "COSTCO WHSE #1094 PLANO TX",
                amount = 248.20, currency = "USD", category = "GROCERIES",
                transactionDate = "2026-12-05", postingDate = "2026-12-06",
                transactionType = "PURCHASE", statementPeriod = "Nov 11 – Dec 10, 2026",
                rewardPointsEarned = 496L,
                cashbackEarned = 0.0, alertStatus = "NONE", alertReason = "", notes = "Household & groceries",
                reviewed = true, dataSource = "DEMO"
            ),
            CardTransaction(
                id = "demo_tx_9", userId = "demo", cardId = "demo_chase_sapphire", cardName = "Sapphire Preferred",
                bankName = "Chase", lastFourDigits = "4821",
                merchant = "Netflix", originalDescription = "NETFLIX.COM 866-579-7172 CA",
                amount = 22.99, currency = "USD", category = "SUBSCRIPTIONS",
                transactionDate = "2026-12-04", postingDate = "2026-12-04",
                transactionType = "PURCHASE", statementPeriod = "Nov 23 – Dec 22, 2026",
                importId = "demo_imp_2", rewardPointsEarned = 23L,
                cashbackEarned = 0.0, alertStatus = "NONE", alertReason = "", notes = "Monthly streaming",
                reviewed = true, dataSource = "DEMO"
            ),
            CardTransaction(
                id = "demo_tx_10", userId = "demo", cardId = "demo_capone_vx", cardName = "Venture X",
                bankName = "Capital One", lastFourDigits = "7732",
                merchant = "Costco Wholesale", originalDescription = "COSTCO WHSE #1094 RETURN CREDIT",
                amount = 48.20, currency = "USD", category = "GROCERIES",
                transactionDate = "2026-12-07", postingDate = "2026-12-08",
                transactionType = "REFUND", statementPeriod = "Nov 11 – Dec 10, 2026",
                rewardPointsEarned = 0L, cashbackEarned = 0.0, alertStatus = "NONE",
                notes = "Item return refund", reviewed = true, dataSource = "DEMO"
            ),
            CardTransaction(
                id = "demo_tx_11", userId = "demo", cardId = "demo_capone_vx", cardName = "Venture X",
                bankName = "Capital One", lastFourDigits = "7732",
                merchant = "Credit Card Payment", originalDescription = "CAPITAL ONE AUTOPAY PAYMENT",
                amount = 2110.00, currency = "USD", category = "OTHER",
                transactionDate = "2026-12-03", postingDate = "2026-12-03",
                transactionType = "CREDIT_CARD_PAYMENT", statementPeriod = "Nov 11 – Dec 10, 2026",
                rewardPointsEarned = 0L, cashbackEarned = 0.0, alertStatus = "NONE",
                notes = "Statement autopay (excluded from spending)", reviewed = true, dataSource = "DEMO"
            ),
            CardTransaction(
                id = "demo_tx_12", userId = "demo", cardId = "demo_citi_custom", cardName = "Custom Cash",
                bankName = "Citi", lastFourDigits = "3356",
                merchant = "Citi Late Payment Fee", originalDescription = "LATE FEE",
                amount = 29.00, currency = "USD", category = "OTHER",
                transactionDate = "2026-12-13", postingDate = "2026-12-13",
                transactionType = "LATE_PAYMENT_FEE", statementPeriod = "Nov 15 – Dec 14, 2026",
                rewardPointsEarned = 0L, cashbackEarned = 0.0, alertStatus = "NONE",
                notes = "Fee tracked separately", reviewed = false, dataSource = "DEMO"
            ),
            CardTransaction(
                id = "demo_tx_13", userId = "demo", cardId = "demo_chase_sapphire", cardName = "Sapphire Preferred",
                bankName = "Chase", lastFourDigits = "4821",
                merchant = "Netflix", originalDescription = "NETFLIX.COM 866-579-7172 CA",
                amount = 19.99, currency = "USD", category = "SUBSCRIPTIONS",
                transactionDate = "2026-11-04", postingDate = "2026-11-04",
                transactionType = "PURCHASE", statementPeriod = "Oct 23 – Nov 22, 2026",
                importId = "demo_imp_2", rewardPointsEarned = 20L,
                cashbackEarned = 0.0, alertStatus = "NONE", notes = "Prior month streaming",
                reviewed = true, dataSource = "DEMO"
            ),
            CardTransaction(
                id = "demo_tx_14", userId = "demo", cardId = "demo_capone_vx", cardName = "Venture X",
                bankName = "Capital One", lastFourDigits = "7732",
                merchant = "Delta Air Lines", originalDescription = "DELTA AIR 0062348192 ATLANTA GA",
                amount = 486.00, currency = "USD", category = "AIRLINES",
                transactionDate = "2026-11-18", postingDate = "2026-11-19",
                transactionType = "PURCHASE", statementPeriod = "Nov 11 – Dec 10, 2026",
                rewardPointsEarned = 2430L,
                cashbackEarned = 0.0, alertStatus = "NONE", notes = "Holiday flight booking",
                reviewed = true, dataSource = "DEMO"
            ),
            CardTransaction(
                id = "demo_tx_15", userId = "demo", cardId = "demo_amex_gold", cardName = "Amex Gold Card",
                bankName = "American Express", lastFourDigits = "9014",
                merchant = "Whole Foods Market", originalDescription = "WHOLEFDS FRISCO TX #104",
                amount = 152.40, currency = "USD", category = "GROCERIES",
                transactionDate = "2026-11-15", postingDate = "2026-11-16",
                transactionType = "PURCHASE", statementPeriod = "Oct 27 – Nov 26, 2026",
                importId = "demo_imp_1", rewardPointsEarned = 610L,
                cashbackEarned = 0.0, alertStatus = "NONE", notes = "",
                reviewed = true, dataSource = "DEMO"
            ),
            CardTransaction(
                id = "demo_tx_16", userId = "demo", cardId = "demo_amex_gold", cardName = "Amex Gold Card",
                bankName = "American Express", lastFourDigits = "9014",
                merchant = "UnitedHealthcare", originalDescription = "UNITEDHEALTHONE INDIANAPOLIS IN",
                amount = 345.00, currency = "USD", category = "INSURANCE",
                transactionDate = "2026-11-02", postingDate = "2026-11-02",
                transactionType = "PURCHASE", statementPeriod = "Oct 27 – Nov 26, 2026",
                rewardPointsEarned = 345L,
                cashbackEarned = 0.0, alertStatus = "NONE", notes = "Monthly health insurance",
                reviewed = true, dataSource = "DEMO"
            ),
            CardTransaction(
                id = "demo_tx_17", userId = "demo", cardId = "demo_discover_it", cardName = "Discover it Cash Back",
                bankName = "Discover", lastFourDigits = "6108",
                merchant = "Amazon", originalDescription = "AMAZON.COM*91K7L SEATTLE WA",
                amount = 89.50, currency = "USD", category = "SHOPPING",
                transactionDate = "2026-10-22", postingDate = "2026-10-23",
                transactionType = "PURCHASE", statementPeriod = "Sep 29 – Oct 28, 2026",
                rewardPointsEarned = 0L, cashbackEarned = 4.48, alertStatus = "NONE",
                notes = "", reviewed = true, dataSource = "DEMO"
            ),
            CardTransaction(
                id = "demo_tx_18", userId = "demo", cardId = "demo_chase_sapphire", cardName = "Sapphire Preferred",
                bankName = "Chase", lastFourDigits = "4821",
                merchant = "Netflix", originalDescription = "NETFLIX.COM 866-579-7172 CA",
                amount = 19.99, currency = "USD", category = "SUBSCRIPTIONS",
                transactionDate = "2026-10-04", postingDate = "2026-10-04",
                transactionType = "PURCHASE", statementPeriod = "Sep 23 – Oct 22, 2026",
                rewardPointsEarned = 20L, cashbackEarned = 0.0, alertStatus = "NONE",
                notes = "", reviewed = true, dataSource = "DEMO"
            ),
            CardTransaction(
                id = "demo_tx_19", userId = "demo", cardId = "demo_capone_vx", cardName = "Venture X",
                bankName = "Capital One", lastFourDigits = "7732",
                merchant = "Google One", originalDescription = "GOOGLE *ONE 650-253-0000 CA",
                amount = 9.99, currency = "USD", category = "SUBSCRIPTIONS",
                transactionDate = "2026-12-01", postingDate = "2026-12-01",
                transactionType = "PURCHASE", statementPeriod = "Nov 11 – Dec 10, 2026",
                rewardPointsEarned = 20L, cashbackEarned = 0.0, alertStatus = "NONE",
                notes = "", reviewed = true, dataSource = "DEMO"
            ),
            CardTransaction(
                id = "demo_tx_20", userId = "demo", cardId = "demo_capone_vx", cardName = "Venture X",
                bankName = "Capital One", lastFourDigits = "7732",
                merchant = "Google One", originalDescription = "GOOGLE *ONE 650-253-0000 CA",
                amount = 9.99, currency = "USD", category = "SUBSCRIPTIONS",
                transactionDate = "2026-11-01", postingDate = "2026-11-01",
                transactionType = "PURCHASE", statementPeriod = "Oct 11 – Nov 10, 2026",
                rewardPointsEarned = 20L, cashbackEarned = 0.0, alertStatus = "NONE",
                notes = "", reviewed = true, dataSource = "DEMO"
            ),
            CardTransaction(
                id = "demo_tx_21", userId = "demo", cardId = "demo_chase_sapphire", cardName = "Sapphire Preferred",
                bankName = "Chase", lastFourDigits = "4821",
                merchant = "Shinkansen / JR East", originalDescription = "JR EAST TICKET TOKYO JP",
                amount = 112.40, currency = "USD",
                originalAmount = 17250.0, originalCurrency = "JPY",
                settlementAmount = 112.40, settlementCurrency = "USD",
                merchantCountryCode = "JP", cardCountryCode = "US",
                fxRateApplied = 153.47, fxRateTimestamp = "2026-12-11", fxRateSource = "Visa Reference",
                foreignTransactionFeeAmount = 0.0, referenceFxRate = 153.50,
                tripId = "demo_trip_1",
                category = "TRANSPORTATION", transactionDate = "2026-12-11", postingDate = "2026-12-12",
                transactionType = "PURCHASE", statementPeriod = "Nov 23 – Dec 22, 2026",
                rewardPointsEarned = 225L, cashbackEarned = 0.0, alertStatus = "NONE",
                notes = "0% FX fee Tokyo rail pass", reviewed = true, dataSource = "DEMO"
            ),
            CardTransaction(
                id = "demo_tx_22", userId = "demo", cardId = "demo_barclays_avios", cardName = "Barclaycard Avios Plus",
                bankName = "Barclays", lastFourDigits = "8841",
                merchant = "Dishoom Covent Garden", originalDescription = "DISHOOM LONDON GB",
                amount = 86.50, currency = "GBP",
                originalAmount = 86.50, originalCurrency = "GBP",
                settlementAmount = 86.50, settlementCurrency = "GBP",
                merchantCountryCode = "GB", cardCountryCode = "GB",
                tripId = "demo_trip_1",
                category = "RESTAURANTS_DINING", transactionDate = "2026-12-06", postingDate = "2026-12-07",
                transactionType = "PURCHASE", statementPeriod = "Nov 21 – Dec 20, 2026",
                rewardPointsEarned = 130L, cashbackEarned = 0.0, alertStatus = "NONE",
                notes = "London dinner", reviewed = true, dataSource = "DEMO"
            ),
            CardTransaction(
                id = "demo_tx_23", userId = "demo", cardId = "demo_hdfc_infinia", cardName = "Infinia Metal",
                bankName = "HDFC Bank", lastFourDigits = "2094",
                merchant = "Taj Mahal Palace", originalDescription = "THE TAJ MAHAL PALACE MUMBAI IN",
                amount = 18400.0, currency = "INR",
                originalAmount = 18400.0, originalCurrency = "INR",
                settlementAmount = 18400.0, settlementCurrency = "INR",
                merchantCountryCode = "IN", cardCountryCode = "IN",
                category = "HOTELS_ACCOMMODATION", transactionDate = "2026-12-02", postingDate = "2026-12-03",
                transactionType = "PURCHASE", statementPeriod = "Nov 19 – Dec 18, 2026",
                rewardPointsEarned = 613L, cashbackEarned = 0.0, alertStatus = "NONE",
                notes = "Mumbai hotel stay", reviewed = true, dataSource = "DEMO"
            )
        )

        val payments = listOf(
            PaymentRecord(
                id = "demo_pay_1", userId = "demo", cardId = "demo_capone_vx", cardName = "Venture X",
                bankName = "Capital One", amount = 2110.00, currency = "USD", paymentDate = "2026-12-03",
                paymentType = "FULL", confirmationRef = "CAP1-88412"
            ),
            PaymentRecord(
                id = "demo_pay_2", userId = "demo", cardId = "demo_discover_it", cardName = "Discover it Cash Back",
                bankName = "Discover", amount = 340.00, currency = "USD", paymentDate = "2026-12-10",
                paymentType = "PARTIAL", confirmationRef = "DISC-55209"
            ),
            PaymentRecord(
                id = "demo_pay_3", userId = "demo", cardId = "demo_amex_gold", cardName = "Amex Gold Card",
                bankName = "American Express", amount = 2940.00, currency = "USD", paymentDate = "2026-11-20",
                paymentType = "FULL", confirmationRef = "AMEX-71904"
            )
        )

        val offers = listOf(
            CardOffer(
                id = "demo_offer_1", userId = "demo", cardId = "demo_amex_gold", cardName = "Amex Gold Card",
                bankName = "American Express", title = "10% Back at Whole Foods & Local Grocers",
                merchant = "Whole Foods Market", category = "GROCERIES", discountPercent = 10.0,
                cashbackAmount = 0.0, bonusPoints = 0L, minSpend = 75.0, maxReward = 25.0,
                currency = "USD", startDate = "2026-12-01", expirationDate = "2026-12-31",
                terms = "Enroll card before purchase. Max $25 statement credit.", activated = true,
                favorite = true, used = false, sourceLabel = "DEMO", lastVerifiedDate = "2026-12-12"
            ),
            CardOffer(
                id = "demo_offer_2", userId = "demo", cardId = "demo_chase_sapphire", cardName = "Sapphire Preferred",
                bankName = "Chase", title = "15% Back at Starbucks (up to $8)",
                merchant = "Starbucks", category = "DINING", discountPercent = 15.0,
                cashbackAmount = 0.0, bonusPoints = 0L, minSpend = 10.0, maxReward = 8.0,
                currency = "USD", startDate = "2026-12-01", expirationDate = "2026-12-22",
                terms = "Single or multiple transactions via Chase Offers.", activated = false,
                favorite = false, used = false, sourceLabel = "DEMO", lastVerifiedDate = "2026-12-10"
            ),
            CardOffer(
                id = "demo_offer_3", userId = "demo", cardId = "demo_capone_vx", cardName = "Venture X",
                bankName = "Capital One", title = "5,000 Bonus Miles on Delta Flights $400+",
                merchant = "Delta Air Lines", category = "TRAVEL", discountPercent = 0.0,
                cashbackAmount = 0.0, bonusPoints = 5000L, minSpend = 400.0, maxReward = 100.0,
                currency = "USD", startDate = "2026-11-15", expirationDate = "2027-01-15",
                terms = "Book directly with Delta or via portal.", activated = true,
                favorite = true, used = false, sourceLabel = "DEMO", lastVerifiedDate = "2026-12-14"
            )
        )

        val bonuses = listOf(
            WelcomeBonus(
                id = "demo_wb_1", userId = "demo", cardId = "demo_amex_gold", cardName = "Amex Gold Card",
                bankName = "American Express", bonusAmount = 90000L, rewardType = "POINTS",
                estimatedValue = 1800.0, currency = "USD", minimumSpend = 6000.0,
                qualifyingSpend = 4680.0, openingDate = "2026-10-05", deadlineDate = "2027-04-05",
                expectedFulfillmentDate = "2027-04-20", bonusReceived = false
            ),
            WelcomeBonus(
                id = "demo_wb_2", userId = "demo", cardId = "demo_chase_sapphire", cardName = "Sapphire Preferred",
                bankName = "Chase", bonusAmount = 60000L, rewardType = "POINTS",
                estimatedValue = 1200.0, currency = "USD", minimumSpend = 4000.0,
                qualifyingSpend = 4000.0, openingDate = "2024-03-10", deadlineDate = "2024-06-10",
                expectedFulfillmentDate = "2024-06-25", bonusReceived = true
            )
        )

        val benefits = listOf(
            CardBenefit(
                id = "demo_ben_1", userId = "demo", cardId = "demo_capone_vx", cardName = "Venture X",
                bankName = "Capital One", benefitName = "Annual Travel Portal Credit",
                category = "TRAVEL", totalValue = 300.0, usedValue = 300.0, currency = "USD",
                expirationDate = "2027-01-15", cashEquivalent = true
            ),
            CardBenefit(
                id = "demo_ben_2", userId = "demo", cardId = "demo_capone_vx", cardName = "Venture X",
                bankName = "Capital One", benefitName = "10,000 Anniversary Bonus Miles",
                category = "TRAVEL", totalValue = 185.0, usedValue = 185.0, currency = "USD",
                expirationDate = "2027-01-15", cashEquivalent = true
            ),
            CardBenefit(
                id = "demo_ben_3", userId = "demo", cardId = "demo_amex_gold", cardName = "Amex Gold Card",
                bankName = "American Express", benefitName = "Annual Dining Credit ($10/mo)",
                category = "DINING", totalValue = 120.0, usedValue = 80.0, currency = "USD",
                expirationDate = "2026-12-31", cashEquivalent = true
            ),
            CardBenefit(
                id = "demo_ben_4", userId = "demo", cardId = "demo_amex_gold", cardName = "Amex Gold Card",
                bankName = "American Express", benefitName = "Uber Cash Annual Credit ($10/mo)",
                category = "TRAVEL", totalValue = 120.0, usedValue = 100.0, currency = "USD",
                expirationDate = "2026-12-31", cashEquivalent = true
            ),
            CardBenefit(
                id = "demo_ben_5", userId = "demo", cardId = "demo_amex_gold", cardName = "Amex Gold Card",
                bankName = "American Express", benefitName = "Resy Restaurant Credit ($50 semi-annual)",
                category = "DINING", totalValue = 100.0, usedValue = 50.0, currency = "USD",
                expirationDate = "2026-12-31", cashEquivalent = false
            ),
            CardBenefit(
                id = "demo_ben_6", userId = "demo", cardId = "demo_chase_sapphire", cardName = "Sapphire Preferred",
                bankName = "Chase", benefitName = "Annual Chase Travel Hotel Credit",
                category = "TRAVEL", totalValue = 50.0, usedValue = 50.0, currency = "USD",
                expirationDate = "2027-03-10", cashEquivalent = true
            )
        )

        val subscriptions = listOf(
            SubscriptionItem(
                id = "demo_sub_1", userId = "demo", cardId = "demo_chase_sapphire", cardName = "Sapphire Preferred",
                merchant = "Netflix Premium", amount = 22.99, previousAmount = 19.99, currency = "USD",
                frequency = "MONTHLY", nextBillingDate = "2027-01-04", active = true
            ),
            SubscriptionItem(
                id = "demo_sub_2", userId = "demo", cardId = "demo_capone_vx", cardName = "Venture X",
                merchant = "Spotify Duo", amount = 16.99, previousAmount = 14.99, currency = "USD",
                frequency = "MONTHLY", nextBillingDate = "2026-12-27", active = true
            ),
            SubscriptionItem(
                id = "demo_sub_3", userId = "demo", cardId = "demo_discover_it", cardName = "Discover it Cash Back",
                merchant = "Amazon Prime", amount = 139.00, previousAmount = 139.00, currency = "USD",
                frequency = "YEARLY", nextBillingDate = "2027-05-14", active = true
            ),
            SubscriptionItem(
                id = "demo_sub_4", userId = "demo", cardId = "demo_capone_vx", cardName = "Venture X",
                merchant = "Google One 2TB Cloud", amount = 9.99, previousAmount = 9.99, currency = "USD",
                frequency = "MONTHLY", nextBillingDate = "2026-12-20", active = true
            )
        )

        val family = listOf(
            FamilyMember(
                id = "demo_fam_1", userId = "demo", memberName = "Priya Sharma",
                memberEmail = "priya.household@example.com", role = "EDITOR",
                inviteStatus = "ACTIVE", sharedCardIdsCsv = "demo_chase_sapphire,demo_amex_gold"
            ),
            FamilyMember(
                id = "demo_fam_2", userId = "demo", memberName = "Rohan Sharma",
                memberEmail = "rohan.family@example.com", role = "VIEWER",
                inviteStatus = "INVITED", sharedCardIdsCsv = "demo_capone_vx"
            )
        )

        val reminders = listOf(
            ReminderItem(
                id = "demo_rem_1", userId = "demo", cardId = "demo_citi_custom",
                title = "Overdue Payment: Citi Custom Cash",
                message = "Statement balance $2,640.00 (min $68.00) was due on 2026-12-12. Record payment once paid.",
                reminderType = "PAYMENT_DUE", dueDate = "2026-12-12", read = false, snoozedUntil = "", resolved = false
            ),
            ReminderItem(
                id = "demo_rem_2", userId = "demo", cardId = "demo_chase_sapphire",
                title = "Due in 4 Days: Chase Sapphire Preferred",
                message = "Statement balance $1,890.00 due on 2026-12-18.",
                reminderType = "PAYMENT_DUE", dueDate = "2026-12-18", read = false, snoozedUntil = "", resolved = false
            ),
            ReminderItem(
                id = "demo_rem_3", userId = "demo", cardId = "demo_capone_vx",
                title = "12,500 Miles Expiring in 27 Days",
                message = "Promotional Venture X miles worth ~$231 expire on 2027-01-10.",
                reminderType = "REWARD_EXPIRING", dueDate = "2027-01-10", read = false, snoozedUntil = "", resolved = false
            ),
            ReminderItem(
                id = "demo_rem_4", userId = "demo", cardId = "demo_amex_gold",
                title = "Welcome Bonus 78% Complete!",
                message = "$1,320 remaining to unlock 90,000 Membership Rewards points before 2027-04-05.",
                reminderType = "WELCOME_BONUS", dueDate = "2027-04-05", read = true, snoozedUntil = "", resolved = false
            ),
            ReminderItem(
                id = "demo_rem_5", userId = "demo", cardId = "demo_chase_sapphire",
                title = "Potential Duplicate Charge Detected",
                message = "Two $42.80 Uber Trip charges on Sapphire Preferred on 2026-12-12.",
                reminderType = "UNUSUAL_SPEND", dueDate = "2026-12-14", read = false, snoozedUntil = "", resolved = false
            )
        )

        val statementUploads = listOf(
            StatementUploadRecord(
                id = "demo_imp_1",
                userId = "demo",
                fileName = "AmexGold_Dec2026_Demo.pdf",
                fileFormat = "PDF",
                fileHash = "demo_hash_amex_dec26",
                bankName = "American Express",
                cardId = "demo_amex_gold",
                cardName = "Amex Gold Card",
                lastFourDigits = "9014",
                statementPeriod = "Nov 27 – Dec 26, 2026",
                openingBalance = 2940.00,
                closingBalance = 3150.00,
                uploadDate = "2026-12-14",
                extractedCount = 3,
                importedCount = 3,
                duplicatesSkippedCount = 0,
                reviewRequiredCount = 0,
                status = "IMPORTED",
                notes = "DEMO statement upload record"
            ),
            StatementUploadRecord(
                id = "demo_imp_2",
                userId = "demo",
                fileName = "ChaseSapphire_Dec2026_Demo.csv",
                fileFormat = "CSV",
                fileHash = "demo_hash_chase_dec26",
                bankName = "Chase",
                cardId = "demo_chase_sapphire",
                cardName = "Sapphire Preferred",
                lastFourDigits = "4821",
                statementPeriod = "Nov 23 – Dec 22, 2026",
                openingBalance = 1620.00,
                closingBalance = 1890.00,
                uploadDate = "2026-12-13",
                extractedCount = 4,
                importedCount = 3,
                duplicatesSkippedCount = 1,
                reviewRequiredCount = 2,
                status = "PARTIAL",
                notes = "DEMO upload with pending Uber review"
            )
        )

        val budgets = listOf(
            ExpenseBudget(
                id = "demo_bud_1", userId = "demo", category = "ALL", period = "MONTHLY",
                limitAmount = 2500.0, alertAt50 = true, alertAt75 = true, alertAt90 = true,
                alertAt100 = true, rolloverEnabled = true, active = true
            ),
            ExpenseBudget(
                id = "demo_bud_2", userId = "demo", category = "GROCERIES", period = "MONTHLY",
                limitAmount = 500.0, alertAt50 = true, alertAt75 = true, alertAt90 = true,
                alertAt100 = true, rolloverEnabled = true, active = true
            ),
            ExpenseBudget(
                id = "demo_bud_3", userId = "demo", category = "RESTAURANTS_DINING", period = "MONTHLY",
                limitAmount = 300.0, alertAt50 = true, alertAt75 = true, alertAt90 = true,
                alertAt100 = true, rolloverEnabled = false, active = true
            ),
            ExpenseBudget(
                id = "demo_bud_4", userId = "demo", category = "SHOPPING", period = "MONTHLY",
                limitAmount = 250.0, alertAt50 = true, alertAt75 = true, alertAt90 = true,
                alertAt100 = true, rolloverEnabled = false, active = true
            )
        )

        val merchantRules = listOf(
            MerchantRule(
                id = "demo_rule_1", userId = "demo", matchPattern = "amzn mktp",
                normalizedMerchant = "Amazon", defaultCategory = "SHOPPING",
                defaultSubcategory = "Online Marketplace", businessDefault = false, active = true
            ),
            MerchantRule(
                id = "demo_rule_2", userId = "demo", matchPattern = "wholefds",
                normalizedMerchant = "Whole Foods Market", defaultCategory = "GROCERIES",
                defaultSubcategory = "Organic Grocer", businessDefault = false, active = true
            ),
            MerchantRule(
                id = "demo_rule_3", userId = "demo", matchPattern = "apple store",
                normalizedMerchant = "Apple Store", defaultCategory = "ELECTRONICS",
                defaultSubcategory = "Hardware", businessDefault = true, active = true
            ),
            MerchantRule(
                id = "demo_rule_4", userId = "demo", matchPattern = "uber *trip",
                normalizedMerchant = "Uber", defaultCategory = "TRANSPORTATION",
                defaultSubcategory = "Rideshare", businessDefault = false, active = true
            )
        )

        val trips = listOf(
            TravelTrip(
                id = "demo_trip_1",
                userId = "demo",
                name = "London & Tokyo Winter Trip",
                destinationCountryCode = "GB",
                destinationCurrency = "GBP",
                budgetCurrency = "USD",
                budgetAmount = 2400.0,
                startDate = "2026-12-01",
                endDate = "2026-12-16",
                packedCardIdsCsv = "demo_chase_sapphire,demo_capone_vx,demo_barclays_avios",
                notes = "Zero-FX Visa + UK Avios card for domestic GBP spend"
            )
        )

        return CardWisePortfolioData(
            profile = UserProfile(
                id = "demo",
                userId = "demo",
                displayName = displayName,
                email = email,
                preferredCurrency = "USD",
                usdToInrRate = 84.50,
                exchangeRateDate = "2026-12-14",
                utilizationAlertThreshold = 30,
                themeMode = "PREMIUM_LIGHT",
                reminderDaysCsv = "7,3,1,0",
                homeCountryCode = "US",
                dashboardCurrency = "USD"
            ),
            cards = cards,
            transactions = transactions,
            payments = payments,
            offers = offers,
            welcomeBonuses = bonuses,
            benefits = benefits,
            subscriptions = subscriptions,
            familyMembers = family,
            reminders = reminders,
            statementUploads = statementUploads,
            budgets = budgets,
            merchantRules = merchantRules,
            trips = trips
        )
    }
}
