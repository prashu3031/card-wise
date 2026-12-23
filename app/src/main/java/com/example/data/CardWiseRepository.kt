package com.example.data

import android.content.Context
import com.example.R
import com.example.domain.CountryCurrencyCatalog
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.CardBenefit
import com.example.model.CardCategories
import com.example.model.CardOffer
import com.example.model.CardTransaction
import com.example.model.CardTransactionTypes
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
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CardWiseRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private fun <T> observeUserSubcollection(
        uid: String,
        subcollection: String,
        clazz: Class<T>
    ): Flow<List<T>> = flow {
        require(uid.isNotBlank()) { "User ID must not be blank." }
        val path = "users/$uid/$subcollection"
        emitAll(
            userDoc(uid).collection(subcollection)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
        require(uid.isNotBlank()) { "User ID must not be blank." }
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeCards(uid: String): Flow<List<CreditCard>> =
        observeUserSubcollection(uid, "creditCards", CreditCard::class.java)

    fun observeTransactions(uid: String): Flow<List<CardTransaction>> =
        observeUserSubcollection(uid, "transactions", CardTransaction::class.java)

    fun observePayments(uid: String): Flow<List<PaymentRecord>> =
        observeUserSubcollection(uid, "payments", PaymentRecord::class.java)

    fun observeOffers(uid: String): Flow<List<CardOffer>> =
        observeUserSubcollection(uid, "offers", CardOffer::class.java)

    fun observeWelcomeBonuses(uid: String): Flow<List<WelcomeBonus>> =
        observeUserSubcollection(uid, "welcomeBonuses", WelcomeBonus::class.java)

    fun observeBenefits(uid: String): Flow<List<CardBenefit>> =
        observeUserSubcollection(uid, "cardBenefits", CardBenefit::class.java)

    fun observeSubscriptions(uid: String): Flow<List<SubscriptionItem>> =
        observeUserSubcollection(uid, "subscriptions", SubscriptionItem::class.java)

    fun observeFamilyMembers(uid: String): Flow<List<FamilyMember>> =
        observeUserSubcollection(uid, "familyMembers", FamilyMember::class.java)

    fun observeReminders(uid: String): Flow<List<ReminderItem>> =
        observeUserSubcollection(uid, "reminders", ReminderItem::class.java)

    fun observeStatementUploads(uid: String): Flow<List<StatementUploadRecord>> =
        observeUserSubcollection(uid, "statementUploads", StatementUploadRecord::class.java)

    fun observeBudgets(uid: String): Flow<List<ExpenseBudget>> =
        observeUserSubcollection(uid, "budgets", ExpenseBudget::class.java)

    fun observeMerchantRules(uid: String): Flow<List<MerchantRule>> =
        observeUserSubcollection(uid, "merchantRules", MerchantRule::class.java)

    fun observeTrips(uid: String): Flow<List<TravelTrip>> =
        observeUserSubcollection(uid, "trips", TravelTrip::class.java)

    // --- Profile ---

    suspend fun ensureUserProfile(displayName: String, email: String?): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            path = ref.path
            val snap = ref.get().await()
            if (!snap.exists()) {
                val safeName = displayName.trim().ifBlank { "CardWise User" }.take(100)
                val deviceCountry = CountryCurrencyCatalog.detectDeviceCountryCode()
                val deviceProfile = CountryCurrencyCatalog.findCountry(deviceCountry)
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "preferredCurrency" to deviceProfile.defaultCurrencyCode,
                    "usdToInrRate" to 84.50,
                    "exchangeRateDate" to "2026-12-21",
                    "utilizationAlertThreshold" to 30,
                    "themeMode" to "PREMIUM_LIGHT",
                    "reminderDaysCsv" to "7,3,1,0",
                    "homeCountryCode" to deviceProfile.isoCode,
                    "dashboardCurrency" to deviceProfile.defaultCurrencyCode,
                    "preferredLanguage" to "en",
                    "timeZoneId" to CountryCurrencyCatalog.detectDeviceTimeZoneId().take(64),
                    "dateFormatPreference" to "AUTO",
                    "numberFormatLocale" to "AUTO",
                    "autoDetectCurrency" to true,
                    "preferredFxMode" to "LIVE",
                    "biometricLockEnabled" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!email.isNullOrBlank()) {
                    payload["email"] = email.take(150)
                }
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfile(profile: UserProfile): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            path = ref.path
            val validThemes = listOf(
                "PREMIUM_LIGHT", "PREMIUM_DARK",
                "MINTDAY", "LIQUID_GLASS", "SUNSET_CORAL", "OCEAN_SKY", "MIDNIGHT",
                "SYSTEM", "LIGHT", "DARK"
            )
            val safeTheme = if (profile.themeMode in validThemes) profile.themeMode else "PREMIUM_LIGHT"
            if (!ref.get().await().exists()) {
                ensureUserProfile(profile.displayName, profile.email)
            }
            val safeDashboardCurrency = CountryCurrencyCatalog.normalizeCurrencyCode(
                profile.dashboardCurrency.ifBlank { profile.preferredCurrency }
            )
            val safeCountry = CountryCurrencyCatalog.normalizeCountryCode(profile.homeCountryCode)
            val safeDatePref = profile.dateFormatPreference.uppercase().takeIf {
                it in listOf("AUTO", "ISO", "US", "INTL", "EU", "UK", "IN", "DOT", "LONG")
            } ?: "AUTO"
            val safeFxMode = profile.preferredFxMode.uppercase().takeIf {
                it in listOf("LIVE", "HISTORICAL_TX_DATE", "MANUAL")
            } ?: "LIVE"
            val updates = mutableMapOf<String, Any>(
                "displayName" to profile.displayName.trim().ifBlank { "CardWise User" }.take(100),
                "preferredCurrency" to safeDashboardCurrency,
                "usdToInrRate" to profile.usdToInrRate.coerceIn(1.0, 1000.0),
                "exchangeRateDate" to profile.exchangeRateDate.take(20),
                "utilizationAlertThreshold" to profile.utilizationAlertThreshold.coerceIn(1, 100),
                "themeMode" to safeTheme,
                "reminderDaysCsv" to profile.reminderDaysCsv.take(40),
                "homeCountryCode" to safeCountry,
                "dashboardCurrency" to safeDashboardCurrency,
                "preferredLanguage" to profile.preferredLanguage.ifBlank { "en" }.take(16),
                "timeZoneId" to profile.timeZoneId.ifBlank { "UTC" }.take(64),
                "dateFormatPreference" to safeDatePref,
                "numberFormatLocale" to profile.numberFormatLocale.ifBlank { "AUTO" }.take(20),
                "autoDetectCurrency" to profile.autoDetectCurrency,
                "preferredFxMode" to safeFxMode,
                "biometricLockEnabled" to profile.biometricLockEnabled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!profile.email.isNullOrBlank()) {
                updates["email"] = profile.email.take(150)
            }
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Credit Cards ---

    suspend fun saveCard(card: CreditCard, isEdit: Boolean): Result<String> {
        var path = "users/unknown/creditCards"
        return try {
            val uid = requireUserId()
            val col = userDoc(uid).collection("creditCards")
            val docRef = if (isEdit && card.id.isNotBlank()) col.document(card.id) else col.document()
            path = docRef.path

            val safeLast4 = card.lastFourDigits.filter { it.isDigit() }.takeLast(4).padStart(4, '0')
            val safeImageUrl = card.cardImageUrl.trim().take(500)
            val safeNetwork = if (card.network in CardCategories.NETWORKS) card.network else "VISA"
            val safeCurrency = CountryCurrencyCatalog.normalizeCurrencyCode(card.currency)
            val safeCountry = CountryCurrencyCatalog.normalizeCountryCode(card.countryCode)
            val common = mapOf<String, Any>(
                "bankName" to card.bankName.trim().ifBlank { "Other" }.take(80),
                "cardName" to card.cardName.trim().ifBlank { "Credit Card" }.take(100),
                "network" to safeNetwork,
                "lastFourDigits" to safeLast4,
                "cardholderName" to card.cardholderName.trim().ifBlank { "Cardholder" }.take(100),
                "currency" to safeCurrency,
                "creditLimit" to card.creditLimit.coerceIn(0.0, 100_000_000.0),
                "currentBalance" to card.currentBalance.coerceIn(0.0, 100_000_000.0),
                "statementBalance" to card.statementBalance.coerceIn(0.0, 100_000_000.0),
                "minimumPaymentDue" to card.minimumPaymentDue.coerceIn(0.0, 100_000_000.0),
                "statementClosingDay" to card.statementClosingDay.coerceIn(1, 31),
                "paymentDueDay" to card.paymentDueDay.coerceIn(1, 31),
                "paymentDueDate" to card.paymentDueDate.take(20),
                "paymentStatus" to if (card.paymentStatus in listOf("PAID", "PENDING", "DUE_SOON", "OVERDUE", "PARTIALLY_PAID")) card.paymentStatus else "PENDING",
                "lastPaymentAmount" to card.lastPaymentAmount.coerceIn(0.0, 100_000_000.0),
                "lastPaymentDate" to card.lastPaymentDate.take(20),
                "annualFee" to card.annualFee.coerceIn(0.0, 1_000_000.0),
                "openingDate" to card.openingDate.take(20),
                "renewalDate" to card.renewalDate.take(20),
                "activeTracking" to card.activeTracking,
                "rewardProgram" to card.rewardProgram.take(100),
                "pointsBalance" to card.pointsBalance.coerceIn(0L, 100_000_000L),
                "pointsEarnedMonth" to card.pointsEarnedMonth.coerceIn(0L, 100_000_000L),
                "pointsEarnedYear" to card.pointsEarnedYear.coerceIn(0L, 100_000_000L),
                "pointsRedeemed" to card.pointsRedeemed.coerceIn(0L, 100_000_000L),
                "cashbackEarned" to card.cashbackEarned.coerceIn(0.0, 10_000_000.0),
                "pointValueCents" to card.pointValueCents.coerceIn(0.0, 25.0),
                "pointsExpiringSoon" to card.pointsExpiringSoon.coerceIn(0L, 100_000_000L),
                "pointsExpirationDate" to card.pointsExpirationDate.take(20),
                "baseRewardRate" to card.baseRewardRate.coerceIn(0.0, 25.0),
                "diningRate" to card.diningRate.coerceIn(0.0, 25.0),
                "groceryRate" to card.groceryRate.coerceIn(0.0, 25.0),
                "travelRate" to card.travelRate.coerceIn(0.0, 25.0),
                "gasRate" to card.gasRate.coerceIn(0.0, 25.0),
                "shoppingRate" to card.shoppingRate.coerceIn(0.0, 25.0),
                "cardColorHex" to card.cardColorHex.ifBlank { "#1E3A5F" }.take(9),
                "cardImageUrl" to safeImageUrl,
                "dataSource" to if (card.dataSource in listOf("MANUAL", "IMPORTED", "DEMO")) card.dataSource else "MANUAL",
                "countryCode" to safeCountry,
                "issuerId" to card.issuerId.trim().take(80),
                "foreignTransactionFeePercent" to card.foreignTransactionFeePercent.coerceIn(0.0, 15.0),
                "noForeignTransactionFee" to card.noForeignTransactionFee,
                "billingCycleDay" to card.billingCycleDay.coerceIn(1, 31),
                "artworkVariantId" to card.artworkVariantId.trim().take(80),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            if (isEdit && card.id.isNotBlank()) {
                docRef.update(common).await()
            } else {
                val createPayload = common + mapOf(
                    "userId" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createPayload).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isEdit) OperationType.UPDATE else OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCardWebMetadata(
        cardId: String,
        annualFee: Double?,
        cardImageUrl: String?,
        cardColorHex: String?
    ): Result<Unit> {
        var path = "users/unknown/creditCards/$cardId"
        return try {
            val uid = requireUserId()
            require(cardId.isNotBlank()) { "Card ID must not be blank." }
            val ref = userDoc(uid).collection("creditCards").document(cardId)
            path = ref.path
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (annualFee != null) {
                updates["annualFee"] = annualFee.coerceIn(0.0, 1_000_000.0)
            }
            if (cardImageUrl != null) {
                val safeImg = if (cardImageUrl.startsWith("local_bg:")) cardImageUrl.trim().take(500) else ""
                updates["cardImageUrl"] = safeImg
            }
            if (!cardColorHex.isNullOrBlank()) {
                updates["cardColorHex"] = cardColorHex.trim().take(9)
            }
            if (updates.size > 1) {
                ref.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun reconcileCardMetadata(card: CreditCard): Result<Unit> {
        var path = "users/unknown/creditCards/${card.id}"
        return try {
            val uid = requireUserId()
            require(card.id.isNotBlank()) { "Card ID must not be blank." }
            val ref = userDoc(uid).collection("creditCards").document(card.id)
            path = ref.path
            val safeImg = if (card.cardImageUrl.startsWith("local_bg:")) card.cardImageUrl.trim().take(500) else ""
            val updates = mapOf<String, Any>(
                "network" to if (card.network in CardCategories.NETWORKS) card.network else "VISA",
                "annualFee" to card.annualFee.coerceIn(0.0, 1_000_000.0),
                "rewardProgram" to card.rewardProgram.trim().take(100),
                "pointValueCents" to card.pointValueCents.coerceIn(0.0, 25.0),
                "baseRewardRate" to card.baseRewardRate.coerceIn(0.0, 25.0),
                "diningRate" to card.diningRate.coerceIn(0.0, 25.0),
                "groceryRate" to card.groceryRate.coerceIn(0.0, 25.0),
                "travelRate" to card.travelRate.coerceIn(0.0, 25.0),
                "gasRate" to card.gasRate.coerceIn(0.0, 25.0),
                "shoppingRate" to card.shoppingRate.coerceIn(0.0, 25.0),
                "cardColorHex" to card.cardColorHex.ifBlank { "#1E293B" }.take(9),
                "cardImageUrl" to safeImg,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCard(cardId: String): Result<Unit> =
        deleteSubdoc("creditCards", cardId)

    // --- Payments ---

    suspend fun recordPayment(payment: PaymentRecord, updatedCard: CreditCard): Result<Unit> {
        var path = "users/unknown/payments"
        return try {
            val uid = requireUserId()
            val payRef = userDoc(uid).collection("payments").document()
            path = payRef.path
            val payPayload = mapOf<String, Any>(
                "userId" to uid,
                "cardId" to payment.cardId.take(128),
                "cardName" to payment.cardName.take(100),
                "bankName" to payment.bankName.take(80),
                "amount" to payment.amount.coerceIn(0.01, 100_000_000.0),
                "currency" to CountryCurrencyCatalog.normalizeCurrencyCode(payment.currency.ifBlank { updatedCard.currency }),
                "paymentDate" to payment.paymentDate.take(20),
                "paymentType" to if (payment.paymentType in listOf("FULL", "MINIMUM", "PARTIAL", "CUSTOM")) payment.paymentType else "CUSTOM",
                "confirmationRef" to payment.confirmationRef.take(80),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            payRef.set(payPayload).await()

            if (updatedCard.id.isNotBlank()) {
                val cardRef = userDoc(uid).collection("creditCards").document(updatedCard.id)
                path = cardRef.path
                cardRef.update(
                    mapOf(
                        "currentBalance" to updatedCard.currentBalance.coerceAtLeast(0.0),
                        "statementBalance" to updatedCard.statementBalance.coerceAtLeast(0.0),
                        "paymentStatus" to updatedCard.paymentStatus,
                        "lastPaymentAmount" to updatedCard.lastPaymentAmount.coerceAtLeast(0.0),
                        "lastPaymentDate" to updatedCard.lastPaymentDate.take(20),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePayment(
        paymentId: String,
        paymentType: String,
        confirmationRef: String,
        updatedCard: CreditCard?
    ): Result<Unit> {
        var path = "users/unknown/payments/$paymentId"
        return try {
            val uid = requireUserId()
            val payRef = userDoc(uid).collection("payments").document(paymentId)
            path = payRef.path
            payRef.update(
                mapOf(
                    "paymentType" to if (paymentType in listOf("FULL", "MINIMUM", "PARTIAL", "CUSTOM")) paymentType else "CUSTOM",
                    "confirmationRef" to confirmationRef.take(80),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (updatedCard != null && updatedCard.id.isNotBlank()) {
                val cardRef = userDoc(uid).collection("creditCards").document(updatedCard.id)
                path = cardRef.path
                cardRef.update(
                    mapOf(
                        "currentBalance" to updatedCard.currentBalance.coerceAtLeast(0.0),
                        "statementBalance" to updatedCard.statementBalance.coerceAtLeast(0.0),
                        "paymentStatus" to updatedCard.paymentStatus,
                        "lastPaymentAmount" to updatedCard.lastPaymentAmount.coerceAtLeast(0.0),
                        "lastPaymentDate" to updatedCard.lastPaymentDate.take(20),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePayment(
        paymentId: String,
        updatedCard: CreditCard?
    ): Result<Unit> {
        var path = "users/unknown/payments/$paymentId"
        return try {
            val uid = requireUserId()
            val payRef = userDoc(uid).collection("payments").document(paymentId)
            path = payRef.path
            payRef.delete().await()

            if (updatedCard != null && updatedCard.id.isNotBlank()) {
                val cardRef = userDoc(uid).collection("creditCards").document(updatedCard.id)
                path = cardRef.path
                cardRef.update(
                    mapOf(
                        "currentBalance" to updatedCard.currentBalance.coerceAtLeast(0.0),
                        "statementBalance" to updatedCard.statementBalance.coerceAtLeast(0.0),
                        "paymentStatus" to updatedCard.paymentStatus,
                        "lastPaymentAmount" to updatedCard.lastPaymentAmount.coerceAtLeast(0.0),
                        "lastPaymentDate" to updatedCard.lastPaymentDate.take(20),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Transactions ---

    suspend fun addTransaction(tx: CardTransaction): Result<String> {
        var path = "users/unknown/transactions"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("transactions").document()
            path = ref.path
            val normCat = CardCategories.normalize(tx.category)
            val normType = CardTransactionTypes.normalize(tx.transactionType)
            val safeCurrency = CountryCurrencyCatalog.normalizeCurrencyCode(tx.currency)
            val safeOrigCurr = tx.originalCurrency.trim().uppercase().takeIf { it.matches(Regex("^[A-Z]{3}$")) } ?: ""
            val safeSettleCurr = tx.settlementCurrency.trim().uppercase().takeIf { it.matches(Regex("^[A-Z]{3}$")) } ?: ""
            val safeMerchantCountry = tx.merchantCountryCode.trim().uppercase().let { if (it.matches(Regex("^[A-Z]{2}$")) || it == "GLOBAL") it else "" }
            val safeCardCountry = tx.cardCountryCode.trim().uppercase().let { if (it.matches(Regex("^[A-Z]{2}$")) || it == "GLOBAL") it else "" }
            val payload = mapOf<String, Any>(
                "userId" to uid,
                "cardId" to tx.cardId.ifBlank { "manual" }.take(128),
                "cardName" to tx.cardName.ifBlank { "Card" }.take(100),
                "bankName" to tx.bankName.trim().take(80),
                "lastFourDigits" to tx.lastFourDigits.trim().take(10),
                "merchant" to tx.merchant.trim().ifBlank { "Merchant" }.take(120),
                "originalDescription" to tx.originalDescription.ifBlank { tx.merchant }.trim().take(240),
                "amount" to tx.amount.coerceIn(0.0, 100_000_000.0),
                "currency" to safeCurrency,
                "category" to normCat,
                "subcategory" to tx.subcategory.trim().take(80),
                "transactionDate" to tx.transactionDate.ifBlank { "2026-12-01" }.take(20),
                "postingDate" to tx.postingDate.take(20),
                "transactionType" to normType,
                "statementPeriod" to tx.statementPeriod.trim().take(50),
                "importId" to tx.importId.trim().take(128),
                "rewardPointsEarned" to tx.rewardPointsEarned.coerceIn(0L, 10_000_000L),
                "cashbackEarned" to tx.cashbackEarned.coerceIn(0.0, 10_000_000.0),
                "alertStatus" to if (tx.alertStatus in listOf("NONE", "FLAGGED", "LEGITIMATE", "DISMISSED")) tx.alertStatus else "NONE",
                "alertReason" to tx.alertReason.take(250),
                "notes" to tx.notes.take(500),
                "tagsCsv" to tx.tagsCsv.take(250),
                "businessExpense" to tx.businessExpense,
                "excludeFromAnalytics" to tx.excludeFromAnalytics,
                "reviewed" to tx.reviewed,
                "pendingStatus" to if (tx.pendingStatus == "PENDING") "PENDING" else "POSTED",
                "splitJson" to tx.splitJson.take(2000),
                "deletedAudit" to tx.deletedAudit,
                "dataSource" to if (tx.dataSource in listOf("MANUAL", "IMPORTED", "DEMO")) tx.dataSource else "MANUAL",
                "originalAmount" to tx.originalAmount.coerceIn(0.0, 100_000_000.0),
                "originalCurrency" to safeOrigCurr,
                "settlementAmount" to tx.settlementAmount.coerceIn(0.0, 100_000_000.0),
                "settlementCurrency" to safeSettleCurr,
                "merchantCountryCode" to safeMerchantCountry,
                "cardCountryCode" to safeCardCountry,
                "fxRateApplied" to tx.fxRateApplied.coerceIn(0.0, 100_000.0),
                "fxRateTimestamp" to tx.fxRateTimestamp.take(40),
                "fxRateSource" to tx.fxRateSource.take(80),
                "foreignTransactionFeeAmount" to tx.foreignTransactionFeeAmount.coerceIn(0.0, 10_000_000.0),
                "issuerAppliedRate" to tx.issuerAppliedRate.coerceIn(0.0, 100_000.0),
                "referenceFxRate" to tx.referenceFxRate.coerceIn(0.0, 100_000.0),
                "rawStatementPayload" to tx.rawStatementPayload.take(1000),
                "tripId" to tx.tripId.trim().take(128),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTransaction(tx: CardTransaction): Result<Unit> {
        var path = "users/unknown/transactions/${tx.id}"
        return try {
            val uid = requireUserId()
            require(tx.id.isNotBlank()) { "Transaction ID must not be blank." }
            val ref = userDoc(uid).collection("transactions").document(tx.id)
            path = ref.path
            val safeCurrency = CountryCurrencyCatalog.normalizeCurrencyCode(tx.currency)
            val safeOrigCurr = tx.originalCurrency.trim().uppercase().takeIf { it.matches(Regex("^[A-Z]{3}$")) } ?: ""
            val safeSettleCurr = tx.settlementCurrency.trim().uppercase().takeIf { it.matches(Regex("^[A-Z]{3}$")) } ?: ""
            val safeMerchantCountry = tx.merchantCountryCode.trim().uppercase().let { if (it.matches(Regex("^[A-Z]{2}$")) || it == "GLOBAL") it else "" }
            val safeCardCountry = tx.cardCountryCode.trim().uppercase().let { if (it.matches(Regex("^[A-Z]{2}$")) || it == "GLOBAL") it else "" }
            val updates = mapOf<String, Any>(
                "cardId" to tx.cardId.ifBlank { "manual" }.take(128),
                "cardName" to tx.cardName.ifBlank { "Card" }.take(100),
                "bankName" to tx.bankName.trim().take(80),
                "lastFourDigits" to tx.lastFourDigits.trim().take(10),
                "merchant" to tx.merchant.trim().ifBlank { "Merchant" }.take(120),
                "originalDescription" to tx.originalDescription.ifBlank { tx.merchant }.trim().take(240),
                "amount" to tx.amount.coerceIn(0.0, 100_000_000.0),
                "currency" to safeCurrency,
                "category" to CardCategories.normalize(tx.category),
                "subcategory" to tx.subcategory.trim().take(80),
                "transactionDate" to tx.transactionDate.ifBlank { "2026-12-01" }.take(20),
                "postingDate" to tx.postingDate.take(20),
                "transactionType" to CardTransactionTypes.normalize(tx.transactionType),
                "statementPeriod" to tx.statementPeriod.trim().take(50),
                "rewardPointsEarned" to tx.rewardPointsEarned.coerceIn(0L, 10_000_000L),
                "cashbackEarned" to tx.cashbackEarned.coerceIn(0.0, 10_000_000.0),
                "alertStatus" to if (tx.alertStatus in listOf("NONE", "FLAGGED", "LEGITIMATE", "DISMISSED")) tx.alertStatus else "NONE",
                "alertReason" to tx.alertReason.take(250),
                "notes" to tx.notes.take(500),
                "tagsCsv" to tx.tagsCsv.take(250),
                "businessExpense" to tx.businessExpense,
                "excludeFromAnalytics" to tx.excludeFromAnalytics,
                "reviewed" to tx.reviewed,
                "pendingStatus" to if (tx.pendingStatus == "PENDING") "PENDING" else "POSTED",
                "splitJson" to tx.splitJson.take(2000),
                "deletedAudit" to tx.deletedAudit,
                "originalAmount" to tx.originalAmount.coerceIn(0.0, 100_000_000.0),
                "originalCurrency" to safeOrigCurr,
                "settlementAmount" to tx.settlementAmount.coerceIn(0.0, 100_000_000.0),
                "settlementCurrency" to safeSettleCurr,
                "merchantCountryCode" to safeMerchantCountry,
                "cardCountryCode" to safeCardCountry,
                "fxRateApplied" to tx.fxRateApplied.coerceIn(0.0, 100_000.0),
                "fxRateTimestamp" to tx.fxRateTimestamp.take(40),
                "fxRateSource" to tx.fxRateSource.take(80),
                "foreignTransactionFeeAmount" to tx.foreignTransactionFeeAmount.coerceIn(0.0, 10_000_000.0),
                "issuerAppliedRate" to tx.issuerAppliedRate.coerceIn(0.0, 100_000.0),
                "referenceFxRate" to tx.referenceFxRate.coerceIn(0.0, 100_000.0),
                "rawStatementPayload" to tx.rawStatementPayload.take(1000),
                "tripId" to tx.tripId.trim().take(128),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun batchUpdateTransactions(
        txList: List<CardTransaction>,
        newCategory: String? = null,
        addTag: String? = null,
        markReviewed: Boolean? = null,
        excludeFromAnalytics: Boolean? = null,
        deletedAudit: Boolean? = null
    ): Result<Int> {
        var path = "users/unknown/transactions"
        return try {
            val uid = requireUserId()
            if (txList.isEmpty()) return Result.success(0)
            val col = userDoc(uid).collection("transactions")
            path = col.path
            var updated = 0
            txList.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { tx ->
                    if (tx.id.isNotBlank()) {
                        val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
                        if (newCategory != null) {
                            updates["category"] = CardCategories.normalize(newCategory)
                            updates["splitJson"] = ""
                        }
                        if (!addTag.isNullOrBlank()) {
                            val tags = (tx.tagsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() } + addTag.trim()).distinct()
                            updates["tagsCsv"] = tags.joinToString(", ").take(250)
                        }
                        if (markReviewed != null) updates["reviewed"] = markReviewed
                        if (excludeFromAnalytics != null) updates["excludeFromAnalytics"] = excludeFromAnalytics
                        if (deletedAudit != null) updates["deletedAudit"] = deletedAudit
                        batch.update(col.document(tx.id), updates)
                        updated++
                    }
                }
                batch.commit().await()
            }
            Result.success(updated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTransactionAlert(txId: String, alertStatus: String, notes: String): Result<Unit> {
        var path = "users/unknown/transactions/$txId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("transactions").document(txId)
            path = ref.path
            ref.update(
                mapOf(
                    "alertStatus" to alertStatus,
                    "notes" to notes.take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Statement Uploads ---

    suspend fun addStatementUpload(record: StatementUploadRecord): Result<String> {
        var path = "users/unknown/statementUploads"
        return try {
            val uid = requireUserId()
            val col = userDoc(uid).collection("statementUploads")
            val ref = if (record.id.isNotBlank() && !record.id.startsWith("demo")) col.document(record.id) else col.document()
            path = ref.path
            val safeFormat = if (record.fileFormat in listOf("PDF", "CSV", "EXCEL", "OFX", "TEXT")) record.fileFormat else "PDF"
            val safeStatus = if (record.status in listOf("IMPORTED", "PARTIAL", "DUPLICATE_FILE", "FAILED")) record.status else "IMPORTED"
            ref.set(
                mapOf<String, Any>(
                    "userId" to uid,
                    "fileName" to record.fileName.ifBlank { "statement" }.take(200),
                    "fileFormat" to safeFormat,
                    "fileHash" to record.fileHash.take(128),
                    "bankName" to record.bankName.take(80),
                    "cardId" to record.cardId.take(128),
                    "cardName" to record.cardName.take(100),
                    "lastFourDigits" to record.lastFourDigits.take(10),
                    "statementPeriod" to record.statementPeriod.take(60),
                    "openingBalance" to record.openingBalance.coerceIn(-100_000_000.0, 100_000_000.0),
                    "closingBalance" to record.closingBalance.coerceIn(-100_000_000.0, 100_000_000.0),
                    "uploadDate" to record.uploadDate.ifBlank { "2026-12-01" }.take(20),
                    "extractedCount" to record.extractedCount.coerceIn(0, 50000),
                    "importedCount" to record.importedCount.coerceIn(0, 50000),
                    "duplicatesSkippedCount" to record.duplicatesSkippedCount.coerceIn(0, 50000),
                    "reviewRequiredCount" to record.reviewRequiredCount.coerceIn(0, 50000),
                    "status" to safeStatus,
                    "notes" to record.notes.take(500),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Expense Budgets ---

    suspend fun saveBudget(budget: ExpenseBudget, isEdit: Boolean): Result<String> {
        var path = "users/unknown/budgets"
        return try {
            val uid = requireUserId()
            val col = userDoc(uid).collection("budgets")
            val ref = if (isEdit && budget.id.isNotBlank()) col.document(budget.id) else col.document()
            path = ref.path
            val safeCat = if (budget.category == "ALL") "ALL" else CardCategories.normalize(budget.category)
            val safePeriod = if (budget.period == "YEARLY") "YEARLY" else "MONTHLY"
            val safeCurrency = CountryCurrencyCatalog.normalizeCurrencyCode(budget.currency)
            val common = mapOf<String, Any>(
                "category" to safeCat,
                "period" to safePeriod,
                "limitAmount" to budget.limitAmount.coerceIn(1.0, 100_000_000.0),
                "currency" to safeCurrency,
                "alertAt50" to budget.alertAt50,
                "alertAt75" to budget.alertAt75,
                "alertAt90" to budget.alertAt90,
                "alertAt100" to budget.alertAt100,
                "rolloverEnabled" to budget.rolloverEnabled,
                "active" to budget.active,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isEdit && budget.id.isNotBlank()) {
                ref.update(common).await()
            } else {
                ref.set(
                    common + mapOf(
                        "userId" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isEdit) OperationType.UPDATE else OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteBudget(budgetId: String): Result<Unit> =
        deleteSubdoc("budgets", budgetId)

    // --- Custom Merchant Rules ---

    suspend fun saveMerchantRule(rule: MerchantRule, isEdit: Boolean): Result<String> {
        var path = "users/unknown/merchantRules"
        return try {
            val uid = requireUserId()
            val col = userDoc(uid).collection("merchantRules")
            val ref = if (isEdit && rule.id.isNotBlank()) col.document(rule.id) else col.document()
            path = ref.path
            val common = mapOf<String, Any>(
                "matchPattern" to rule.matchPattern.trim().ifBlank { "merchant" }.take(120),
                "normalizedMerchant" to rule.normalizedMerchant.trim().ifBlank { "Merchant" }.take(120),
                "defaultCategory" to CardCategories.normalize(rule.defaultCategory),
                "defaultSubcategory" to rule.defaultSubcategory.trim().take(80),
                "businessDefault" to rule.businessDefault,
                "active" to rule.active,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isEdit && rule.id.isNotBlank()) {
                ref.update(common).await()
            } else {
                ref.set(
                    common + mapOf(
                        "userId" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isEdit) OperationType.UPDATE else OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMerchantRule(ruleId: String): Result<Unit> =
        deleteSubdoc("merchantRules", ruleId)

    // --- Offers ---

    suspend fun addOffer(offer: CardOffer): Result<Unit> {
        var path = "users/unknown/offers"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("offers").document()
            path = ref.path
            ref.set(
                mapOf<String, Any>(
                    "userId" to uid,
                    "cardId" to offer.cardId.take(128),
                    "cardName" to offer.cardName.ifBlank { "Card" }.take(100),
                    "bankName" to offer.bankName.ifBlank { "Bank" }.take(80),
                    "title" to offer.title.trim().ifBlank { "Card Offer" }.take(140),
                    "merchant" to offer.merchant.trim().ifBlank { "Merchant" }.take(100),
                    "category" to offer.category.take(40),
                    "discountPercent" to offer.discountPercent.coerceIn(0.0, 100.0),
                    "cashbackAmount" to offer.cashbackAmount.coerceIn(0.0, 1_000_000.0),
                    "bonusPoints" to offer.bonusPoints.coerceIn(0L, 10_000_000L),
                    "minSpend" to offer.minSpend.coerceIn(0.0, 10_000_000.0),
                    "maxReward" to offer.maxReward.coerceIn(0.0, 10_000_000.0),
                    "currency" to CountryCurrencyCatalog.normalizeCurrencyCode(offer.currency),
                    "startDate" to offer.startDate.take(20),
                    "expirationDate" to offer.expirationDate.ifBlank { "2027-01-31" }.take(20),
                    "terms" to offer.terms.take(500),
                    "activated" to offer.activated,
                    "favorite" to offer.favorite,
                    "used" to offer.used,
                    "sourceLabel" to offer.sourceLabel,
                    "lastVerifiedDate" to offer.lastVerifiedDate.take(20),
                    "countryCode" to offer.countryCode.trim().uppercase().let { if (it.matches(Regex("^[A-Z]{2}$")) || it == "GLOBAL") it else "" },
                    "networkRequirement" to offer.networkRequirement.trim().take(40),
                    "officialUrl" to offer.officialUrl.trim().take(500),
                    "verifiedEligibilityKnown" to offer.verifiedEligibilityKnown,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOfferFlags(offerId: String, activated: Boolean, favorite: Boolean, used: Boolean): Result<Unit> {
        var path = "users/unknown/offers/$offerId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("offers").document(offerId)
            path = ref.path
            ref.update(
                mapOf(
                    "activated" to activated,
                    "favorite" to favorite,
                    "used" to used,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Welcome Bonuses ---

    suspend fun addWelcomeBonus(wb: WelcomeBonus): Result<Unit> {
        var path = "users/unknown/welcomeBonuses"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("welcomeBonuses").document()
            path = ref.path
            ref.set(
                mapOf<String, Any>(
                    "userId" to uid,
                    "cardId" to wb.cardId.take(128),
                    "cardName" to wb.cardName.ifBlank { "Card" }.take(100),
                    "bankName" to wb.bankName.ifBlank { "Bank" }.take(80),
                    "bonusAmount" to wb.bonusAmount.coerceAtLeast(1L),
                    "rewardType" to wb.rewardType,
                    "estimatedValue" to wb.estimatedValue.coerceAtLeast(0.0),
                    "currency" to CountryCurrencyCatalog.normalizeCurrencyCode(wb.currency),
                    "minimumSpend" to wb.minimumSpend.coerceAtLeast(1.0),
                    "qualifyingSpend" to wb.qualifyingSpend.coerceAtLeast(0.0),
                    "openingDate" to wb.openingDate.take(20),
                    "deadlineDate" to wb.deadlineDate.ifBlank { "2027-03-31" }.take(20),
                    "expectedFulfillmentDate" to wb.expectedFulfillmentDate.take(20),
                    "bonusReceived" to wb.bonusReceived,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateWelcomeBonusProgress(bonusId: String, qualifyingSpend: Double, bonusReceived: Boolean): Result<Unit> {
        var path = "users/unknown/welcomeBonuses/$bonusId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("welcomeBonuses").document(bonusId)
            path = ref.path
            ref.update(
                mapOf(
                    "qualifyingSpend" to qualifyingSpend.coerceAtLeast(0.0),
                    "bonusReceived" to bonusReceived,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Benefits ---

    suspend fun addBenefit(benefit: CardBenefit): Result<Unit> {
        var path = "users/unknown/cardBenefits"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("cardBenefits").document()
            path = ref.path
            ref.set(
                mapOf<String, Any>(
                    "userId" to uid,
                    "cardId" to benefit.cardId.take(128),
                    "cardName" to benefit.cardName.ifBlank { "Card" }.take(100),
                    "bankName" to benefit.bankName.ifBlank { "Bank" }.take(80),
                    "benefitName" to benefit.benefitName.trim().ifBlank { "Card Benefit" }.take(120),
                    "category" to benefit.category.take(40),
                    "totalValue" to benefit.totalValue.coerceAtLeast(0.0),
                    "usedValue" to benefit.usedValue.coerceAtLeast(0.0),
                    "currency" to CountryCurrencyCatalog.normalizeCurrencyCode(benefit.currency),
                    "expirationDate" to benefit.expirationDate.take(20),
                    "cashEquivalent" to benefit.cashEquivalent,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateBenefitUsage(benefitId: String, usedValue: Double): Result<Unit> {
        var path = "users/unknown/cardBenefits/$benefitId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("cardBenefits").document(benefitId)
            path = ref.path
            ref.update(
                mapOf(
                    "usedValue" to usedValue.coerceAtLeast(0.0),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Subscriptions ---

    suspend fun addSubscription(sub: SubscriptionItem): Result<Unit> {
        var path = "users/unknown/subscriptions"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("subscriptions").document()
            path = ref.path
            ref.set(
                mapOf<String, Any>(
                    "userId" to uid,
                    "cardId" to sub.cardId.take(128),
                    "cardName" to sub.cardName.ifBlank { "Card" }.take(100),
                    "merchant" to sub.merchant.trim().ifBlank { "Subscription" }.take(100),
                    "amount" to sub.amount.coerceAtLeast(0.01),
                    "previousAmount" to sub.previousAmount.coerceAtLeast(0.0),
                    "currency" to CountryCurrencyCatalog.normalizeCurrencyCode(sub.currency),
                    "frequency" to sub.frequency,
                    "nextBillingDate" to sub.nextBillingDate.ifBlank { "2027-01-01" }.take(20),
                    "active" to sub.active,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleSubscriptionActive(subId: String, active: Boolean): Result<Unit> {
        var path = "users/unknown/subscriptions/$subId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("subscriptions").document(subId)
            path = ref.path
            ref.update(
                mapOf(
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Family Members ---

    suspend fun addFamilyMember(member: FamilyMember): Result<Unit> {
        var path = "users/unknown/familyMembers"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("familyMembers").document()
            path = ref.path
            ref.set(
                mapOf<String, Any>(
                    "userId" to uid,
                    "memberName" to member.memberName.trim().ifBlank { "Family Member" }.take(100),
                    "memberEmail" to member.memberEmail.trim().take(150),
                    "role" to member.role,
                    "inviteStatus" to member.inviteStatus,
                    "sharedCardIdsCsv" to member.sharedCardIdsCsv.take(500),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateFamilyMemberRole(memberId: String, role: String, inviteStatus: String): Result<Unit> {
        var path = "users/unknown/familyMembers/$memberId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("familyMembers").document(memberId)
            path = ref.path
            ref.update(
                mapOf(
                    "role" to role,
                    "inviteStatus" to inviteStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Reminders ---

    suspend fun addReminder(reminder: ReminderItem): Result<Unit> {
        var path = "users/unknown/reminders"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("reminders").document()
            path = ref.path
            ref.set(
                mapOf<String, Any>(
                    "userId" to uid,
                    "cardId" to reminder.cardId.take(128),
                    "title" to reminder.title.trim().take(140),
                    "message" to reminder.message.trim().take(350),
                    "reminderType" to reminder.reminderType,
                    "dueDate" to reminder.dueDate.take(20),
                    "read" to reminder.read,
                    "snoozedUntil" to reminder.snoozedUntil.take(20),
                    "resolved" to reminder.resolved,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateReminderState(
        reminderId: String,
        read: Boolean,
        snoozedUntil: String,
        resolved: Boolean
    ): Result<Unit> {
        var path = "users/unknown/reminders/$reminderId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("reminders").document(reminderId)
            path = ref.path
            ref.update(
                mapOf(
                    "read" to read,
                    "snoozedUntil" to snoozedUntil.take(20),
                    "resolved" to resolved,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Travel Trips ---

    suspend fun saveTrip(trip: TravelTrip, isEdit: Boolean): Result<String> {
        var path = "users/unknown/trips"
        return try {
            val uid = requireUserId()
            val col = userDoc(uid).collection("trips")
            val ref = if (isEdit && trip.id.isNotBlank()) col.document(trip.id) else col.document()
            path = ref.path
            val common = mapOf<String, Any>(
                "name" to trip.name.trim().ifBlank { "International Trip" }.take(120),
                "destinationCountryCode" to CountryCurrencyCatalog.normalizeCountryCode(trip.destinationCountryCode),
                "destinationCurrency" to CountryCurrencyCatalog.normalizeCurrencyCode(trip.destinationCurrency),
                "budgetCurrency" to CountryCurrencyCatalog.normalizeCurrencyCode(trip.budgetCurrency),
                "budgetAmount" to trip.budgetAmount.coerceIn(0.0, 100_000_000.0),
                "startDate" to trip.startDate.take(20),
                "endDate" to trip.endDate.take(20),
                "packedCardIdsCsv" to trip.packedCardIdsCsv.take(1000),
                "notes" to trip.notes.take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isEdit && trip.id.isNotBlank()) {
                ref.update(common).await()
            } else {
                ref.set(
                    common + mapOf(
                        "userId" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isEdit) OperationType.UPDATE else OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTrip(tripId: String): Result<Unit> =
        deleteSubdoc("trips", tripId)

    suspend fun deleteSubdoc(subcollection: String, docId: String): Result<Unit> {
        var path = "users/unknown/$subcollection/$docId"
        return try {
            val uid = requireUserId()
            require(docId.isNotBlank()) { "Document ID must not be blank." }
            val ref = userDoc(uid).collection(subcollection).document(docId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAllUserData(): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val subcollections = listOf(
                "creditCards", "transactions", "payments", "offers",
                "welcomeBonuses", "cardBenefits", "subscriptions",
                "familyMembers", "reminders",
                "statementUploads", "budgets", "merchantRules", "trips"
            )
            for (sub in subcollections) {
                val snap = userDoc(uid).collection(sub).get().await()
                for (doc in snap.documents) {
                    doc.reference.delete().await()
                }
            }
            userDoc(uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
