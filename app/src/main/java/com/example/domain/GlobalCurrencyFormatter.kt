package com.example.domain

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

object GlobalCurrencyFormatter {

    private val mathCtx = MathContext.DECIMAL64

    fun minorUnitDigits(currencyCode: String): Int =
        CountryCurrencyCatalog.findCurrency(currencyCode).minorUnitDigits

    fun roundBigDecimal(amount: Double, currencyCode: String): BigDecimal {
        if (!amount.isFinite()) return BigDecimal.ZERO
        val digits = minorUnitDigits(currencyCode)
        return BigDecimal.valueOf(amount).setScale(digits, RoundingMode.HALF_UP)
    }

    /**
     * Exact BigDecimal multi-currency conversion via USD pivot table.
     * `ratesFromUsd` maps ISO code -> units of that currency per 1 USD (e.g. INR -> 84.50, GBP -> 0.79, EUR -> 0.92).
     */
    fun convert(
        amount: Double,
        fromCurrency: String,
        toCurrency: String,
        ratesFromUsd: Map<String, Double> = emptyMap(),
        usdToInrRate: Double = 84.50
    ): Double {
        if (!amount.isFinite()) return 0.0
        val from = CountryCurrencyCatalog.normalizeCurrencyCode(fromCurrency)
        val to = CountryCurrencyCatalog.normalizeCurrencyCode(toCurrency)
        if (from == to) return amount

        val effectiveRates = buildEffectiveUsdRateTable(ratesFromUsd, usdToInrRate)
        val fromRate = effectiveRates[from] ?: return amount
        val toRate = effectiveRates[to] ?: return amount
        if (fromRate <= 0.0 || toRate <= 0.0) return amount

        val bdAmount = BigDecimal.valueOf(amount)
        val bdFrom = BigDecimal.valueOf(fromRate)
        val bdTo = BigDecimal.valueOf(toRate)
        return bdAmount
            .multiply(bdTo, mathCtx)
            .divide(bdFrom, mathCtx)
            .toDouble()
    }

    fun buildEffectiveUsdRateTable(
        ratesFromUsd: Map<String, Double>,
        usdToInrRate: Double
    ): Map<String, Double> {
        val merged = LinkedHashMap<String, Double>()
        merged["USD"] = 1.0
        ratesFromUsd.forEach { (k, v) ->
            if (v.isFinite() && v > 0.0) {
                merged[CountryCurrencyCatalog.normalizeCurrencyCode(k)] = v
            }
        }
        if ("INR" !in merged && usdToInrRate.isFinite() && usdToInrRate > 0.0) {
            merged["INR"] = usdToInrRate
        } else if (usdToInrRate.isFinite() && usdToInrRate > 0.0 && ratesFromUsd.isEmpty()) {
            merged["INR"] = usdToInrRate
        }
        return merged
    }

    fun format(
        amount: Double,
        currencyCode: String = "USD",
        numberLocaleTag: String = "AUTO",
        countryCode: String = "US",
        disambiguateSymbol: Boolean = false
    ): String {
        val spec = CountryCurrencyCatalog.findCurrency(currencyCode)
        val isNeg = amount < 0.0
        val absBd = roundBigDecimal(abs(amount), spec.code)
        val useIndianGrouping = when {
            numberLocaleTag.equals("en-IN", ignoreCase = true) -> true
            numberLocaleTag.equals("AUTO", ignoreCase = true) &&
                (spec.code == "INR" || countryCode.equals("IN", ignoreCase = true) && spec.code == "INR") -> true
            else -> false
        }

        val numberStr = if (useIndianGrouping) {
            formatIndianGrouping(absBd, spec.minorUnitDigits)
        } else {
            val locale = when {
                numberLocaleTag.isNotBlank() && !numberLocaleTag.equals("AUTO", ignoreCase = true) ->
                    Locale.forLanguageTag(numberLocaleTag)
                else -> Locale.forLanguageTag(spec.preferredLocaleTag)
            }
            val symbols = DecimalFormatSymbols(locale).apply {
                zeroDigit = '0'
                // Keep ASCII minus/grouping clarity consistent unless European comma format desired
                if (locale.language !in setOf("de", "fr", "es", "it", "nl", "pt")) {
                    groupingSeparator = ','
                    decimalSeparator = '.'
                }
            }
            val pattern = if (spec.minorUnitDigits == 0) {
                "#,##0"
            } else {
                "#,##0." + "0".repeat(spec.minorUnitDigits)
            }
            DecimalFormat(pattern, symbols).format(absBd)
        }

        val prefix = if (disambiguateSymbol) spec.disambiguatedPrefix else spec.symbol
        return if (isNeg) "-$prefix$numberStr" else "$prefix$numberStr"
    }

    fun formatIndianGrouping(value: BigDecimal, fractionDigits: Int): String {
        val scaled = value.setScale(fractionDigits, RoundingMode.HALF_UP)
        val plain = scaled.toPlainString()
        val parts = plain.split(".")
        val intPart = parts[0]
        val decPart = parts.getOrNull(1)

        val groupedInt = if (intPart.length <= 3) {
            intPart
        } else {
            val last3 = intPart.takeLast(3)
            val rest = intPart.dropLast(3)
            val pairs = mutableListOf<String>()
            var idx = rest.length
            while (idx > 0) {
                val start = (idx - 2).coerceAtLeast(0)
                pairs.add(0, rest.substring(start, idx))
                idx = start
            }
            pairs.joinToString(",") + "," + last3
        }

        return if (fractionDigits > 0 && decPart != null) {
            "$groupedInt.$decPart"
        } else {
            groupedInt
        }
    }

    fun formatMinorUnitValuation(
        centsOrMinorUnitsPerPoint: Double,
        currencyCode: String
    ): String {
        val spec = CountryCurrencyCatalog.findCurrency(currencyCode)
        val rounded = "%.2f".format(Locale.US, centsOrMinorUnitsPerPoint).trimEnd('0').trimEnd('.')
        return when (spec.code) {
            "USD", "CAD", "AUD", "SGD", "NZD", "HKD" -> "${rounded}¢/pt"
            "GBP" -> "${rounded}p/pt"
            "EUR" -> "${rounded}c/pt"
            "INR" -> {
                val rupees = centsOrMinorUnitsPerPoint / 100.0
                "₹${"%.2f".format(Locale.US, rupees)}/pt"
            }
            "JPY" -> {
                val yen = centsOrMinorUnitsPerPoint / 100.0
                "¥${"%.2f".format(Locale.US, yen)}/pt"
            }
            else -> "${spec.symbol}${"%.3f".format(Locale.US, centsOrMinorUnitsPerPoint / 100.0)}/pt"
        }
    }

    fun maskedAmount(currencyCode: String): String {
        val spec = CountryCurrencyCatalog.findCurrency(currencyCode)
        return "${spec.symbol.trim()}•••••"
    }
}
