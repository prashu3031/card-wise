package com.example.ai

import android.util.Log
import com.example.domain.CardProductCatalog
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "CardWebMetadataService"
private const val PRIMARY_TIMEOUT_MS = 22_000L
private const val FALLBACK_TIMEOUT_MS = 30_000L

data class CardWebMetadata(
    val productId: String? = null,
    val network: String? = null,
    val annualFee: Double? = null,
    val cardImageUrl: String? = null,
    val cardColorHex: String = "#1E293B",
    val rewardProgram: String? = null,
    val baseRate: Double? = null,
    val diningRate: Double? = null,
    val groceryRate: Double? = null,
    val travelRate: Double? = null,
    val gasRate: Double? = null,
    val shoppingRate: Double? = null,
    val defaultValuationCents: Double? = null,
    val sourceNote: String? = null,
    val verified: Boolean = false
)

/**
 * Resolves card product terms strictly from the verified US CardProductCatalog first,
 * falling back to Gemini Google Search Grounding for structured terms/fees only.
 * Never scrapes random web photos (Bing, Wikimedia, og:image) onto credit card artwork.
 */
class CardWebMetadataService {

    private fun createGroundedModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            tools = listOf(Tool.googleSearch()),
            generationConfig = generationConfig {
                maxOutputTokens = 1024
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel by lazy {
        createGroundedModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createGroundedModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun isAppCheckOrAuthError(e: Throwable): Boolean {
        val msg = e.message.orEmpty().lowercase()
        return "app check" in msg || "403" in msg || "401" in msg
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (isAppCheckOrAuthError(e)) return false
        val message = e.message.orEmpty().lowercase()
        if (e is ServerException) {
            if (Regex("\\b(?:400|401|403)\\b").containsMatchIn(message)) return false
            return Regex("\\b(?:429|503|504)\\b").containsMatchIn(message) ||
                listOf("unavailable", "overloaded", "resource exhausted", "quota", "timeout", "unexpected")
                    .any { it in message }
        }
        return "unexpected" in message || "timeout" in message
    }

    suspend fun fetchMetadata(
        bankName: String,
        cardName: String,
        countryCode: String = "US",
        currencyCode: String = "USD"
    ): CardWebMetadata {
        val cleanBank = bankName.trim()
        val cleanCard = cardName.trim()
        val normCountry = countryCode.trim().uppercase().ifBlank { "US" }
        val normCurrency = currencyCode.trim().uppercase().ifBlank { "USD" }
        val fallbackColor = suggestBrandColorHex(cleanBank, cleanCard)
        if (cleanCard.isBlank()) {
            return CardWebMetadata(cardColorHex = fallbackColor, cardImageUrl = "", verified = false)
        }

        // 1. Authoritative verified global credit card catalog lookup (country-isolated)
        val catalogSpec = CardProductCatalog.findMatch(cleanBank, cleanCard, "", normCountry)
        if (catalogSpec != null) {
            return CardWebMetadata(
                productId = catalogSpec.productId,
                network = catalogSpec.network,
                annualFee = catalogSpec.annualFee,
                cardImageUrl = "",
                cardColorHex = catalogSpec.artwork.primaryHex,
                rewardProgram = catalogSpec.rewardProgram,
                baseRate = catalogSpec.baseRate,
                diningRate = catalogSpec.diningRate,
                groceryRate = catalogSpec.groceryRate,
                travelRate = catalogSpec.travelDirectRate,
                gasRate = catalogSpec.gasRate,
                shoppingRate = catalogSpec.shoppingRate,
                defaultValuationCents = catalogSpec.defaultValuationCents,
                sourceNote = "${catalogSpec.sourceName} (${catalogSpec.lastVerifiedDate})",
                verified = true
            )
        }

        // 2. For unrecognized cards, attempt grounded web lookup of official structured terms (no photos)
        val grounded = fetchWithGoogleSearchGrounding(cleanBank, cleanCard, normCountry, normCurrency, fallbackColor)
        return CardWebMetadata(
            productId = null,
            network = grounded.network,
            annualFee = grounded.annualFee,
            cardImageUrl = "",
            cardColorHex = grounded.cardColorHex ?: fallbackColor,
            rewardProgram = grounded.rewardProgram,
            baseRate = grounded.baseRate,
            diningRate = grounded.diningRate,
            groceryRate = grounded.groceryRate,
            travelRate = grounded.travelRate,
            gasRate = grounded.gasRate,
            shoppingRate = grounded.shoppingRate,
            defaultValuationCents = null,
            sourceNote = grounded.sourceNote ?: "Not verified in catalog — please confirm official terms",
            verified = false
        )
    }

    private data class GroundedLookupResult(
        val network: String? = null,
        val annualFee: Double? = null,
        val cardColorHex: String? = null,
        val rewardProgram: String? = null,
        val baseRate: Double? = null,
        val diningRate: Double? = null,
        val groceryRate: Double? = null,
        val travelRate: Double? = null,
        val gasRate: Double? = null,
        val shoppingRate: Double? = null,
        val sourceNote: String? = null
    )

    private suspend fun fetchWithGoogleSearchGrounding(
        bankName: String,
        cardName: String,
        countryCode: String,
        currencyCode: String,
        fallbackColor: String
    ): GroundedLookupResult {
        val prompt = """
            Use Google Search to inspect the official issuer terms for this card issued in country "$countryCode" (currency "$currencyCode"):
            Issuer: "$bankName"
            Card Name: "$cardName"

            CRITICAL: Do NOT invent reward rates or fees. Return null for any field not explicitly confirmed on an official issuer page for country "$countryCode".
            Return ONLY a valid JSON object (no markdown fences):
            {
              "network": "<VISA, MASTERCARD, AMEX, DISCOVER, RUPAY, JCB, UNIONPAY, or DINERS, or null>",
              "annualFee": <number in $currencyCode or null>,
              "rewardProgram": "<official reward currency/program name, or null>",
              "baseRate": <number or null>,
              "diningRate": <number or null>,
              "groceryRate": <number or null>,
              "travelRate": <number or null>,
              "gasRate": <number or null>,
              "shoppingRate": <number or null>,
              "cardColorHex": "<7-char hex matching issuer brand color, e.g. $fallbackColor>",
              "sourceNote": "<official domain source note or null>"
            }
        """.trimIndent()

        val response = try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                primaryModel.generateContent(prompt)
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary grounded lookup timed out for $bankName $cardName; trying fallback", e)
            runFallbackGrounded(prompt)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) {
                Log.w(TAG, "Grounded lookup failed cleanly for $bankName $cardName: ${e.message}")
                null
            } else {
                Log.w(TAG, "Primary grounded lookup transient error; trying fallback: ${e.message}")
                runFallbackGrounded(prompt)
            }
        } ?: return GroundedLookupResult()

        val json = extractJsonObject(response.text.orEmpty()) ?: return GroundedLookupResult()

        fun optRate(key: String): Double? {
            if (!json.has(key) || json.isNull(key)) return null
            val v = json.opt(key)
            val parsed = when (v) {
                is Number -> v.toDouble()
                is String -> v.replace(Regex("[^0-9.]"), "").toDoubleOrNull()
                else -> null
            }
            return parsed?.takeIf { it in 0.5..20.0 }
        }

        val rawFeeKey = if (json.has("annualFee") && !json.isNull("annualFee")) "annualFee" else "annualFeeUsd"
        val rawFee = if (json.has(rawFeeKey) && !json.isNull(rawFeeKey)) {
            val v = json.opt(rawFeeKey)
            when (v) {
                is Number -> v.toDouble()
                is String -> v.replace(Regex("[^0-9.]"), "").toDoubleOrNull()
                else -> null
            }?.takeIf { it in 0.0..500_000.0 }
        } else null

        val rawNetwork = json.optString("network", "").trim().uppercase()
            .takeIf { it in listOf("VISA", "MASTERCARD", "AMEX", "DISCOVER", "RUPAY", "JCB", "UNIONPAY", "DINERS") }

        val rawHex = json.optString("cardColorHex", "").trim()
            .takeIf { Regex("^#[0-9A-Fa-f]{6}$").matches(it) }

        val rewardProg = json.optString("rewardProgram", "").trim()
            .takeIf { it.isNotBlank() && !it.equals("null", true) }

        val sourceNote = json.optString("sourceNote", "").trim()
            .takeIf { it.isNotBlank() && !it.equals("null", true) }

        return GroundedLookupResult(
            network = rawNetwork,
            annualFee = rawFee,
            cardColorHex = rawHex,
            rewardProgram = rewardProg,
            baseRate = optRate("baseRate"),
            diningRate = optRate("diningRate"),
            groceryRate = optRate("groceryRate"),
            travelRate = optRate("travelRate"),
            gasRate = optRate("gasRate"),
            shoppingRate = optRate("shoppingRate"),
            sourceNote = sourceNote
        )
    }

    private suspend fun runFallbackGrounded(prompt: String) = try {
        withTimeout(FALLBACK_TIMEOUT_MS) {
            fallbackModel.generateContent(prompt)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "Fallback grounded lookup failed cleanly: ${e.message}")
        null
    }

    private fun extractJsonObject(raw: String): JSONObject? {
        val start = raw.indexOf('{')
        val end = raw.lastIndexOf('}')
        if (start < 0 || end <= start) return null
        return runCatching { JSONObject(raw.substring(start, end + 1)) }.getOrNull()
    }

    companion object {
        fun suggestBrandColorHex(bankName: String, cardName: String): String =
            CardProductCatalog.suggestIssuerColor(bankName, cardName)
    }
}
