package com.example.domain

import java.text.SimpleDateFormat
import java.util.Currency
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class CurrencySpec(
    val code: String,
    val symbol: String,
    val name: String,
    val minorUnitDigits: Int = 2,
    val preferredLocaleTag: String = "en-US",
    val disambiguatedPrefix: String = symbol
)

data class CountryProfile(
    val isoCode: String,
    val name: String,
    val defaultCurrencyCode: String,
    val dateFormatPattern: String, // "MM/dd/yyyy", "dd/MM/yyyy", "yyyy-MM-dd", "dd.MM.yyyy"
    val numberLocaleTag: String,
    val weekStartDay: Int, // java.util.Calendar.SUNDAY / MONDAY
    val defaultTimeZoneId: String,
    val badgeText: String,
    val primaryNetworks: List<String> = listOf("VISA", "MASTERCARD", "AMEX")
)

object CountryCurrencyCatalog {

    private val zeroDecimalCurrencies = setOf(
        "JPY", "KRW", "VND", "CLP", "ISK", "PYG", "UGX", "RWF",
        "XOF", "XAF", "XPF", "BIF", "DJF", "GNF", "KMF", "MGA", "VUV"
    )

    private val threeDecimalCurrencies = setOf(
        "BHD", "KWD", "OMR", "JOD", "TND", "LYD", "IQD"
    )

    val curatedCurrencies: List<CurrencySpec> = listOf(
        CurrencySpec("USD", "$", "US Dollar", 2, "en-US", "US$"),
        CurrencySpec("INR", "₹", "Indian Rupee", 2, "en-IN", "₹"),
        CurrencySpec("GBP", "£", "British Pound", 2, "en-GB", "£"),
        CurrencySpec("EUR", "€", "Euro", 2, "de-DE", "€"),
        CurrencySpec("CAD", "C$", "Canadian Dollar", 2, "en-CA", "CA$"),
        CurrencySpec("AUD", "A$", "Australian Dollar", 2, "en-AU", "AU$"),
        CurrencySpec("JPY", "¥", "Japanese Yen", 0, "ja-JP", "¥"),
        CurrencySpec("SGD", "S$", "Singapore Dollar", 2, "en-SG", "S$"),
        CurrencySpec("AED", "AED ", "UAE Dirham", 2, "en-AE", "AED "),
        CurrencySpec("CHF", "CHF ", "Swiss Franc", 2, "de-CH", "CHF "),
        CurrencySpec("HKD", "HK$", "Hong Kong Dollar", 2, "en-HK", "HK$"),
        CurrencySpec("NZD", "NZ$", "New Zealand Dollar", 2, "en-NZ", "NZ$"),
        CurrencySpec("BRL", "R$", "Brazilian Real", 2, "pt-BR", "R$"),
        CurrencySpec("MXN", "MX$", "Mexican Peso", 2, "es-MX", "MX$"),
        CurrencySpec("KRW", "₩", "South Korean Won", 0, "ko-KR", "₩"),
        CurrencySpec("SEK", "kr ", "Swedish Krona", 2, "sv-SE", "SEK "),
        CurrencySpec("NOK", "kr ", "Norwegian Krone", 2, "nb-NO", "NOK "),
        CurrencySpec("DKK", "kr ", "Danish Krone", 2, "da-DK", "DKK "),
        CurrencySpec("SAR", "SAR ", "Saudi Riyal", 2, "ar-SA", "SAR "),
        CurrencySpec("QAR", "QAR ", "Qatari Riyal", 2, "ar-QA", "QAR "),
        CurrencySpec("KWD", "KWD ", "Kuwaiti Dinar", 3, "ar-KW", "KWD "),
        CurrencySpec("BHD", "BHD ", "Bahraini Dinar", 3, "ar-BH", "BHD "),
        CurrencySpec("OMR", "OMR ", "Omani Rial", 3, "ar-OM", "OMR "),
        CurrencySpec("MYR", "RM", "Malaysian Ringgit", 2, "ms-MY", "RM"),
        CurrencySpec("THB", "฿", "Thai Baht", 2, "th-TH", "฿"),
        CurrencySpec("IDR", "Rp", "Indonesian Rupiah", 2, "id-ID", "Rp"),
        CurrencySpec("PHP", "₱", "Philippine Peso", 2, "en-PH", "₱"),
        CurrencySpec("VND", "₫", "Vietnamese Dong", 0, "vi-VN", "₫"),
        CurrencySpec("TWD", "NT$", "New Taiwan Dollar", 2, "zh-TW", "NT$"),
        CurrencySpec("CNY", "¥", "Chinese Yuan", 2, "zh-CN", "CN¥"),
        CurrencySpec("ZAR", "R", "South African Rand", 2, "en-ZA", "ZAR "),
        CurrencySpec("ILS", "₪", "Israeli New Shekel", 2, "he-IL", "₪"),
        CurrencySpec("TRY", "₺", "Turkish Lira", 2, "tr-TR", "₺"),
        CurrencySpec("PLN", "zł ", "Polish Zloty", 2, "pl-PL", "PLN "),
        CurrencySpec("CZK", "Kč ", "Czech Koruna", 2, "cs-CZ", "CZK "),
        CurrencySpec("HUF", "Ft ", "Hungarian Forint", 2, "hu-HU", "HUF ")
    )

    private val curatedCurrencyByCode = curatedCurrencies.associateBy { it.code }

    val allIsoCurrencies: List<CurrencySpec> by lazy {
        val fromJvm = runCatching {
            Currency.getAvailableCurrencies()
                .mapNotNull { curr ->
                    val code = curr.currencyCode
                    if (!code.matches(Regex("^[A-Z]{3}$"))) return@mapNotNull null
                    if (code.startsWith("X") && code !in setOf("XOF", "XAF", "XPF", "XCD")) return@mapNotNull null
                    curatedCurrencyByCode[code] ?: CurrencySpec(
                        code = code,
                        symbol = curr.getSymbol(Locale.US).let { sym ->
                            if (sym == code) "$code " else sym
                        },
                        name = curr.getDisplayName(Locale.US).ifBlank { code },
                        minorUnitDigits = when {
                            code in zeroDecimalCurrencies -> 0
                            code in threeDecimalCurrencies -> 3
                            curr.defaultFractionDigits >= 0 -> curr.defaultFractionDigits
                            else -> 2
                        },
                        preferredLocaleTag = "en-US",
                        disambiguatedPrefix = "$code "
                    )
                }
        }.getOrDefault(curatedCurrencies)

        (curatedCurrencies + fromJvm)
            .distinctBy { it.code }
            .sortedWith(compareBy<CurrencySpec> {
                val idx = curatedCurrencies.indexOfFirst { c -> c.code == it.code }
                if (idx >= 0) idx else Int.MAX_VALUE
            }.thenBy { it.code })
    }

    val curatedCountries: List<CountryProfile> = listOf(
        CountryProfile("US", "United States", "USD", "MM/dd/yyyy", "en-US", java.util.Calendar.SUNDAY, "America/New_York", "US", listOf("VISA", "MASTERCARD", "AMEX", "DISCOVER")),
        CountryProfile("IN", "India", "INR", "dd/MM/yyyy", "en-IN", java.util.Calendar.MONDAY, "Asia/Kolkata", "IN", listOf("VISA", "MASTERCARD", "AMEX", "RUPAY", "DINERS")),
        CountryProfile("GB", "United Kingdom", "GBP", "dd/MM/yyyy", "en-GB", java.util.Calendar.MONDAY, "Europe/London", "UK", listOf("VISA", "MASTERCARD", "AMEX")),
        CountryProfile("DE", "Germany", "EUR", "dd.MM.yyyy", "de-DE", java.util.Calendar.MONDAY, "Europe/Berlin", "DE", listOf("VISA", "MASTERCARD", "AMEX")),
        CountryProfile("FR", "France", "EUR", "dd/MM/yyyy", "fr-FR", java.util.Calendar.MONDAY, "Europe/Paris", "FR", listOf("VISA", "MASTERCARD", "AMEX")),
        CountryProfile("ES", "Spain", "EUR", "dd/MM/yyyy", "es-ES", java.util.Calendar.MONDAY, "Europe/Madrid", "ES", listOf("VISA", "MASTERCARD", "AMEX")),
        CountryProfile("IT", "Italy", "EUR", "dd/MM/yyyy", "it-IT", java.util.Calendar.MONDAY, "Europe/Rome", "IT", listOf("VISA", "MASTERCARD", "AMEX")),
        CountryProfile("NL", "Netherlands", "EUR", "dd/MM/yyyy", "nl-NL", java.util.Calendar.MONDAY, "Europe/Amsterdam", "NL", listOf("VISA", "MASTERCARD", "AMEX")),
        CountryProfile("IE", "Ireland", "EUR", "dd/MM/yyyy", "en-IE", java.util.Calendar.MONDAY, "Europe/Dublin", "IE", listOf("VISA", "MASTERCARD")),
        CountryProfile("CA", "Canada", "CAD", "yyyy-MM-dd", "en-CA", java.util.Calendar.SUNDAY, "America/Toronto", "CA", listOf("VISA", "MASTERCARD", "AMEX")),
        CountryProfile("AU", "Australia", "AUD", "dd/MM/yyyy", "en-AU", java.util.Calendar.MONDAY, "Australia/Sydney", "AU", listOf("VISA", "MASTERCARD", "AMEX")),
        CountryProfile("JP", "Japan", "JPY", "yyyy/MM/dd", "ja-JP", java.util.Calendar.SUNDAY, "Asia/Tokyo", "JP", listOf("VISA", "MASTERCARD", "JCB", "AMEX", "DINERS")),
        CountryProfile("SG", "Singapore", "SGD", "dd/MM/yyyy", "en-SG", java.util.Calendar.MONDAY, "Asia/Singapore", "SG", listOf("VISA", "MASTERCARD", "AMEX", "UNIONPAY")),
        CountryProfile("AE", "United Arab Emirates", "AED", "dd/MM/yyyy", "en-AE", java.util.Calendar.MONDAY, "Asia/Dubai", "AE", listOf("VISA", "MASTERCARD", "AMEX")),
        CountryProfile("CH", "Switzerland", "CHF", "dd.MM.yyyy", "de-CH", java.util.Calendar.MONDAY, "Europe/Zurich", "CH", listOf("VISA", "MASTERCARD", "AMEX")),
        CountryProfile("HK", "Hong Kong", "HKD", "dd/MM/yyyy", "en-HK", java.util.Calendar.SUNDAY, "Asia/Hong_Kong", "HK", listOf("VISA", "MASTERCARD", "AMEX", "UNIONPAY")),
        CountryProfile("BR", "Brazil", "BRL", "dd/MM/yyyy", "pt-BR", java.util.Calendar.SUNDAY, "America/Sao_Paulo", "BR", listOf("VISA", "MASTERCARD", "AMEX")),
        CountryProfile("MX", "Mexico", "MXN", "dd/MM/yyyy", "es-MX", java.util.Calendar.SUNDAY, "America/Mexico_City", "MX", listOf("VISA", "MASTERCARD", "AMEX")),
        CountryProfile("KR", "South Korea", "KRW", "yyyy-MM-dd", "ko-KR", java.util.Calendar.SUNDAY, "Asia/Seoul", "KR", listOf("VISA", "MASTERCARD", "AMEX", "JCB", "UNIONPAY")),
        CountryProfile("SE", "Sweden", "SEK", "yyyy-MM-dd", "sv-SE", java.util.Calendar.MONDAY, "Europe/Stockholm", "SE", listOf("VISA", "MASTERCARD", "AMEX")),
        CountryProfile("NO", "Norway", "NOK", "dd.MM.yyyy", "nb-NO", java.util.Calendar.MONDAY, "Europe/Oslo", "NO", listOf("VISA", "MASTERCARD", "AMEX")),
        CountryProfile("DK", "Denmark", "DKK", "dd/MM/yyyy", "da-DK", java.util.Calendar.MONDAY, "Europe/Copenhagen", "DK", listOf("VISA", "MASTERCARD")),
        CountryProfile("NZ", "New Zealand", "NZD", "dd/MM/yyyy", "en-NZ", java.util.Calendar.MONDAY, "Pacific/Auckland", "NZ", listOf("VISA", "MASTERCARD", "AMEX")),
        CountryProfile("SA", "Saudi Arabia", "SAR", "dd/MM/yyyy", "ar-SA", java.util.Calendar.SUNDAY, "Asia/Riyadh", "SA", listOf("VISA", "MASTERCARD", "AMEX")),
        CountryProfile("QA", "Qatar", "QAR", "dd/MM/yyyy", "ar-QA", java.util.Calendar.SUNDAY, "Asia/Qatar", "QA", listOf("VISA", "MASTERCARD", "AMEX")),
        CountryProfile("MY", "Malaysia", "MYR", "dd/MM/yyyy", "ms-MY", java.util.Calendar.MONDAY, "Asia/Kuala_Lumpur", "MY", listOf("VISA", "MASTERCARD", "AMEX")),
        CountryProfile("TH", "Thailand", "THB", "dd/MM/yyyy", "th-TH", java.util.Calendar.SUNDAY, "Asia/Bangkok", "TH", listOf("VISA", "MASTERCARD", "JCB", "UNIONPAY")),
        CountryProfile("ID", "Indonesia", "IDR", "dd/MM/yyyy", "id-ID", java.util.Calendar.MONDAY, "Asia/Jakarta", "ID", listOf("VISA", "MASTERCARD", "JCB")),
        CountryProfile("PH", "Philippines", "PHP", "MM/dd/yyyy", "en-PH", java.util.Calendar.SUNDAY, "Asia/Manila", "PH", listOf("VISA", "MASTERCARD", "JCB")),
        CountryProfile("TW", "Taiwan", "TWD", "yyyy/MM/dd", "zh-TW", java.util.Calendar.SUNDAY, "Asia/Taipei", "TW", listOf("VISA", "MASTERCARD", "JCB")),
        CountryProfile("CN", "China", "CNY", "yyyy-MM-dd", "zh-CN", java.util.Calendar.MONDAY, "Asia/Shanghai", "CN", listOf("UNIONPAY", "VISA", "MASTERCARD")),
        CountryProfile("ZA", "South Africa", "ZAR", "yyyy/MM/dd", "en-ZA", java.util.Calendar.SUNDAY, "Africa/Johannesburg", "ZA", listOf("VISA", "MASTERCARD", "AMEX")),
        CountryProfile("IL", "Israel", "ILS", "dd/MM/yyyy", "he-IL", java.util.Calendar.SUNDAY, "Asia/Jerusalem", "IL", listOf("VISA", "MASTERCARD", "AMEX")),
        CountryProfile("TR", "Turkey", "TRY", "dd.MM.yyyy", "tr-TR", java.util.Calendar.MONDAY, "Europe/Istanbul", "TR", listOf("VISA", "MASTERCARD", "AMEX")),
        CountryProfile("PL", "Poland", "PLN", "dd.MM.yyyy", "pl-PL", java.util.Calendar.MONDAY, "Europe/Warsaw", "PL", listOf("VISA", "MASTERCARD")),
        CountryProfile("GLOBAL", "Global / Multi-Region", "USD", "yyyy-MM-dd", "en-US", java.util.Calendar.MONDAY, "UTC", "GLB", listOf("VISA", "MASTERCARD", "AMEX"))
    )

    private val curatedCountryByCode = curatedCountries.associateBy { it.isoCode }

    val allIsoCountries: List<CountryProfile> by lazy {
        val jvmCountries = Locale.getISOCountries().mapNotNull { code ->
            curatedCountryByCode[code] ?: run {
                val loc = Locale("", code)
                val name = loc.getDisplayCountry(Locale.ENGLISH).takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val defaultCurr = runCatching { Currency.getInstance(loc).currencyCode }.getOrDefault("USD")
                CountryProfile(
                    isoCode = code,
                    name = name,
                    defaultCurrencyCode = defaultCurr,
                    dateFormatPattern = "dd/MM/yyyy",
                    numberLocaleTag = "en-$code",
                    weekStartDay = java.util.Calendar.MONDAY,
                    defaultTimeZoneId = "UTC",
                    badgeText = code
                )
            }
        }
        (curatedCountries + jvmCountries)
            .distinctBy { it.isoCode }
            .sortedWith(compareBy<CountryProfile> {
                val idx = curatedCountries.indexOfFirst { c -> c.isoCode == it.isoCode }
                if (idx >= 0) idx else Int.MAX_VALUE
            }.thenBy { it.name })
    }

    fun normalizeCurrencyCode(raw: String?): String {
        val upper = raw.orEmpty().trim().uppercase(Locale.US)
        return if (upper.matches(Regex("^[A-Z]{3}$"))) upper else "USD"
    }

    fun normalizeCountryCode(raw: String?): String {
        val upper = raw.orEmpty().trim().uppercase(Locale.US)
        return when {
            upper == "GLOBAL" -> "GLOBAL"
            upper == "UK" -> "GB"
            upper.matches(Regex("^[A-Z]{2}$")) -> upper
            else -> "US"
        }
    }

    fun findCurrency(code: String?): CurrencySpec {
        val norm = normalizeCurrencyCode(code)
        curatedCurrencyByCode[norm]?.let { return it }
        return runCatching {
            val curr = Currency.getInstance(norm)
            CurrencySpec(
                code = norm,
                symbol = curr.getSymbol(Locale.US).let { if (it == norm) "$norm " else it },
                name = curr.getDisplayName(Locale.US).ifBlank { norm },
                minorUnitDigits = when {
                    norm in zeroDecimalCurrencies -> 0
                    norm in threeDecimalCurrencies -> 3
                    curr.defaultFractionDigits >= 0 -> curr.defaultFractionDigits
                    else -> 2
                },
                preferredLocaleTag = "en-US",
                disambiguatedPrefix = "$norm "
            )
        }.getOrElse {
            CurrencySpec(norm, "$norm ", norm, 2, "en-US", "$norm ")
        }
    }

    fun findCountry(code: String?): CountryProfile {
        val norm = normalizeCountryCode(code)
        curatedCountryByCode[norm]?.let { return it }
        return allIsoCountries.firstOrNull { it.isoCode == norm } ?: curatedCountries.first()
    }

    fun detectDeviceCountryCode(): String {
        val country = Locale.getDefault().country.uppercase(Locale.US)
        return if (country.matches(Regex("^[A-Z]{2}$"))) country else "US"
    }

    fun detectDeviceTimeZoneId(): String =
        TimeZone.getDefault().id.takeIf { it.isNotBlank() } ?: "UTC"

    fun todayIsoInZone(timeZoneId: String = detectDeviceTimeZoneId()): String {
        val tz = if (timeZoneId.isBlank() || timeZoneId == "AUTO") {
            TimeZone.getDefault()
        } else {
            TimeZone.getTimeZone(timeZoneId)
        }
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = tz
        }
        return fmt.format(Date())
    }

    fun resolveDatePattern(dateFormatPreference: String, countryCode: String): String {
        return when (dateFormatPreference.uppercase(Locale.US)) {
            "ISO" -> "yyyy-MM-dd"
            "US" -> "MM/dd/yyyy"
            "INTL", "EU", "UK", "IN" -> "dd/MM/yyyy"
            "DOT" -> "dd.MM.yyyy"
            "LONG" -> "d MMM yyyy"
            else -> findCountry(countryCode).dateFormatPattern
        }
    }

    fun formatDateForUser(
        isoDate: String,
        dateFormatPreference: String = "AUTO",
        countryCode: String = "US"
    ): String {
        val clean = isoDate.trim()
        if (clean.isBlank()) return "—"
        val pattern = resolveDatePattern(dateFormatPreference, countryCode)
        if (pattern == "yyyy-MM-dd" && clean.length == 10) return clean
        return try {
            val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val parsed = parser.parse(clean.take(10)) ?: return clean
            SimpleDateFormat(pattern, Locale.ENGLISH).format(parsed)
        } catch (_: Exception) {
            clean
        }
    }

    fun supportedLanguages(): List<Pair<String, String>> = listOf(
        "en" to "English (US / International)",
        "en-GB" to "English (UK)",
        "en-IN" to "English (India)",
        "es" to "Español",
        "fr" to "Français",
        "de" to "Deutsch",
        "ja" to "日本語"
    )
}
