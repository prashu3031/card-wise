package com.example.domain

data class BankIssuerSpec(
    val issuerId: String,
    val displayName: String,
    val countryCode: String,
    val defaultCurrencyCode: String,
    val supportedNetworks: List<String>,
    val aliases: List<String> = emptyList(),
    val isGlobalFintech: Boolean = false
)

object GlobalBankCatalog {

    val ALL_BANKS: List<BankIssuerSpec> = listOf(
        // United States
        BankIssuerSpec("chase_us", "Chase", "US", "USD", listOf("VISA", "MASTERCARD"), listOf("jpmorgan chase", "jp morgan")),
        BankIssuerSpec("amex_us", "American Express", "US", "USD", listOf("AMEX"), listOf("amex")),
        BankIssuerSpec("capital_one_us", "Capital One", "US", "USD", listOf("VISA", "MASTERCARD")),
        BankIssuerSpec("citi_us", "Citi", "US", "USD", listOf("MASTERCARD", "VISA"), listOf("citibank")),
        BankIssuerSpec("discover_us", "Discover", "US", "USD", listOf("DISCOVER")),
        BankIssuerSpec("boa_us", "Bank of America", "US", "USD", listOf("VISA", "MASTERCARD"), listOf("bofa", "boa")),
        BankIssuerSpec("wells_fargo_us", "Wells Fargo", "US", "USD", listOf("VISA", "MASTERCARD")),
        BankIssuerSpec("us_bank_us", "U.S. Bank", "US", "USD", listOf("VISA", "MASTERCARD"), listOf("us bank")),
        BankIssuerSpec("barclays_us", "Barclays US", "US", "USD", listOf("MASTERCARD", "VISA")),
        BankIssuerSpec("apple_gs_us", "Apple / Goldman Sachs", "US", "USD", listOf("MASTERCARD")),

        // India
        BankIssuerSpec("hdfc_in", "HDFC Bank", "IN", "INR", listOf("VISA", "MASTERCARD", "DINERS", "RUPAY"), listOf("hdfc")),
        BankIssuerSpec("icici_in", "ICICI Bank", "IN", "INR", listOf("VISA", "MASTERCARD", "AMEX", "RUPAY"), listOf("icici")),
        BankIssuerSpec("sbi_in", "SBI Card", "IN", "INR", listOf("VISA", "MASTERCARD", "RUPAY", "AMEX"), listOf("state bank of india", "sbi")),
        BankIssuerSpec("axis_in", "Axis Bank", "IN", "INR", listOf("VISA", "MASTERCARD", "RUPAY"), listOf("axis")),
        BankIssuerSpec("kotak_in", "Kotak Mahindra Bank", "IN", "INR", listOf("VISA", "MASTERCARD", "RUPAY"), listOf("kotak")),
        BankIssuerSpec("indusind_in", "IndusInd Bank", "IN", "INR", listOf("VISA", "MASTERCARD", "AMEX", "RUPAY"), listOf("indusind")),
        BankIssuerSpec("amex_in", "American Express India", "IN", "INR", listOf("AMEX")),
        BankIssuerSpec("idfc_in", "IDFC FIRST Bank", "IN", "INR", listOf("VISA", "MASTERCARD", "RUPAY")),
        BankIssuerSpec("au_in", "AU Small Finance Bank", "IN", "INR", listOf("VISA", "RUPAY")),
        BankIssuerSpec("onecard_in", "OneCard", "IN", "INR", listOf("VISA")),

        // United Kingdom
        BankIssuerSpec("barclaycard_gb", "Barclaycard", "GB", "GBP", listOf("MASTERCARD", "VISA"), listOf("barclays")),
        BankIssuerSpec("amex_gb", "American Express UK", "GB", "GBP", listOf("AMEX")),
        BankIssuerSpec("hsbc_gb", "HSBC UK", "GB", "GBP", listOf("MASTERCARD", "VISA"), listOf("hsbc")),
        BankIssuerSpec("lloyds_gb", "Lloyds Bank", "GB", "GBP", listOf("MASTERCARD", "VISA")),
        BankIssuerSpec("natwest_gb", "NatWest", "GB", "GBP", listOf("MASTERCARD", "VISA")),
        BankIssuerSpec("santander_gb", "Santander UK", "GB", "GBP", listOf("MASTERCARD", "VISA")),
        BankIssuerSpec("virgin_money_gb", "Virgin Money", "GB", "GBP", listOf("MASTERCARD")),
        BankIssuerSpec("monzo_gb", "Monzo", "GB", "GBP", listOf("MASTERCARD")),

        // Europe (Germany / France / Spain / Netherlands / Ireland)
        BankIssuerSpec("deutsche_bank_de", "Deutsche Bank", "DE", "EUR", listOf("MASTERCARD", "VISA")),
        BankIssuerSpec("dkb_de", "DKB / Miles & More", "DE", "EUR", listOf("MASTERCARD", "VISA")),
        BankIssuerSpec("n26_eu", "N26", "DE", "EUR", listOf("MASTERCARD"), isGlobalFintech = true),
        BankIssuerSpec("amex_de", "American Express Europe", "DE", "EUR", listOf("AMEX")),
        BankIssuerSpec("commerzbank_de", "Commerzbank", "DE", "EUR", listOf("MASTERCARD", "VISA")),
        BankIssuerSpec("bnp_fr", "BNP Paribas", "FR", "EUR", listOf("VISA", "MASTERCARD")),
        BankIssuerSpec("societe_generale_fr", "Société Générale", "FR", "EUR", listOf("VISA", "MASTERCARD")),
        BankIssuerSpec("credit_agricole_fr", "Crédit Agricole", "FR", "EUR", listOf("VISA", "MASTERCARD")),
        BankIssuerSpec("bbva_es", "BBVA", "ES", "EUR", listOf("VISA", "MASTERCARD")),
        BankIssuerSpec("santander_es", "Banco Santander", "ES", "EUR", listOf("VISA", "MASTERCARD")),
        BankIssuerSpec("ing_nl", "ING", "NL", "EUR", listOf("MASTERCARD", "VISA")),
        BankIssuerSpec("intesa_it", "Intesa Sanpaolo", "IT", "EUR", listOf("VISA", "MASTERCARD")),

        // Canada
        BankIssuerSpec("rbc_ca", "RBC Royal Bank", "CA", "CAD", listOf("VISA", "MASTERCARD"), listOf("rbc")),
        BankIssuerSpec("td_ca", "TD Canada Trust", "CA", "CAD", listOf("VISA"), listOf("td bank", "td")),
        BankIssuerSpec("amex_ca", "American Express Canada", "CA", "CAD", listOf("AMEX")),
        BankIssuerSpec("scotiabank_ca", "Scotiabank", "CA", "CAD", listOf("VISA", "AMEX")),
        BankIssuerSpec("bmo_ca", "BMO", "CA", "CAD", listOf("MASTERCARD")),
        BankIssuerSpec("cibc_ca", "CIBC", "CA", "CAD", listOf("VISA", "MASTERCARD")),
        BankIssuerSpec("rogers_ca", "Rogers Bank", "CA", "CAD", listOf("MASTERCARD")),

        // Australia
        BankIssuerSpec("commbank_au", "CommBank", "AU", "AUD", listOf("MASTERCARD", "VISA"), listOf("commonwealth bank", "cba")),
        BankIssuerSpec("anz_au", "ANZ", "AU", "AUD", listOf("VISA", "MASTERCARD")),
        BankIssuerSpec("westpac_au", "Westpac", "AU", "AUD", listOf("MASTERCARD", "VISA")),
        BankIssuerSpec("nab_au", "NAB", "AU", "AUD", listOf("VISA")),
        BankIssuerSpec("amex_au", "American Express Australia", "AU", "AUD", listOf("AMEX")),
        BankIssuerSpec("macquarie_au", "Macquarie Bank", "AU", "AUD", listOf("MASTERCARD", "VISA")),

        // Japan
        BankIssuerSpec("smbc_jp", "SMBC (Sumitomo Mitsui)", "JP", "JPY", listOf("VISA", "MASTERCARD"), listOf("smbc", "sumitomo mitsui")),
        BankIssuerSpec("rakuten_jp", "Rakuten Card", "JP", "JPY", listOf("VISA", "MASTERCARD", "JCB", "AMEX")),
        BankIssuerSpec("jcb_jp", "JCB", "JP", "JPY", listOf("JCB")),
        BankIssuerSpec("mufg_jp", "MUFG Card", "JP", "JPY", listOf("VISA", "MASTERCARD", "JCB")),
        BankIssuerSpec("amex_jp", "American Express Japan", "JP", "JPY", listOf("AMEX")),
        BankIssuerSpec("epos_jp", "EPOS Card", "JP", "JPY", listOf("VISA")),

        // Singapore
        BankIssuerSpec("dbs_sg", "DBS Bank", "SG", "SGD", listOf("VISA", "MASTERCARD", "AMEX"), listOf("dbs")),
        BankIssuerSpec("ocbc_sg", "OCBC Bank", "SG", "SGD", listOf("VISA", "MASTERCARD"), listOf("ocbc")),
        BankIssuerSpec("uob_sg", "UOB", "SG", "SGD", listOf("VISA", "MASTERCARD")),
        BankIssuerSpec("citibank_sg", "Citibank Singapore", "SG", "SGD", listOf("VISA", "MASTERCARD")),
        BankIssuerSpec("hsbc_sg", "HSBC Singapore", "SG", "SGD", listOf("VISA", "MASTERCARD")),

        // UAE
        BankIssuerSpec("emirates_nbd_ae", "Emirates NBD", "AE", "AED", listOf("VISA", "MASTERCARD"), listOf("enbd")),
        BankIssuerSpec("adcb_ae", "ADCB", "AE", "AED", listOf("VISA", "MASTERCARD")),
        BankIssuerSpec("fab_ae", "First Abu Dhabi Bank (FAB)", "AE", "AED", listOf("VISA", "MASTERCARD"), listOf("fab")),
        BankIssuerSpec("hsbc_ae", "HSBC UAE", "AE", "AED", listOf("VISA", "MASTERCARD")),

        // Switzerland & Hong Kong & LatAm
        BankIssuerSpec("ubs_ch", "UBS Switzerland", "CH", "CHF", listOf("VISA", "MASTERCARD")),
        BankIssuerSpec("swisscard_ch", "Swisscard", "CH", "CHF", listOf("AMEX", "MASTERCARD", "VISA")),
        BankIssuerSpec("hsbc_hk", "HSBC Hong Kong", "HK", "HKD", listOf("VISA", "MASTERCARD", "UNIONPAY")),
        BankIssuerSpec("cathay_hk", "Standard Chartered HK", "HK", "HKD", listOf("VISA", "MASTERCARD")),
        BankIssuerSpec("nubank_br", "Nubank", "BR", "BRL", listOf("MASTERCARD")),
        BankIssuerSpec("itau_br", "Itaú Unibanco", "BR", "BRL", listOf("VISA", "MASTERCARD")),
        BankIssuerSpec("bbva_mx", "BBVA México", "MX", "MXN", listOf("VISA", "MASTERCARD")),

        // Global Fintech / Multi-Currency
        BankIssuerSpec("wise_global", "Wise", "GLOBAL", "USD", listOf("VISA", "MASTERCARD"), listOf("transferwise"), isGlobalFintech = true),
        BankIssuerSpec("revolut_global", "Revolut", "GLOBAL", "USD", listOf("VISA", "MASTERCARD"), isGlobalFintech = true),
        BankIssuerSpec("hsbc_global", "HSBC Global", "GLOBAL", "USD", listOf("MASTERCARD", "VISA"), isGlobalFintech = true)
    )

    fun banksForCountry(countryCode: String): List<BankIssuerSpec> {
        val norm = CountryCurrencyCatalog.normalizeCountryCode(countryCode)
        val countrySpecific = ALL_BANKS.filter { it.countryCode.equals(norm, ignoreCase = true) }
        val globalFintech = ALL_BANKS.filter { it.countryCode == "GLOBAL" || it.isGlobalFintech }
        val eurozoneFallback = if (norm in setOf("DE", "FR", "ES", "IT", "NL", "IE", "AT", "BE", "PT")) {
            ALL_BANKS.filter { it.defaultCurrencyCode == "EUR" }
        } else emptyList()
        return (countrySpecific + eurozoneFallback + globalFintech).distinctBy { it.issuerId }
    }

    fun search(query: String, countryCode: String? = null): List<BankIssuerSpec> {
        val q = query.trim().lowercase()
        val base = if (!countryCode.isNullOrBlank()) banksForCountry(countryCode) + ALL_BANKS else ALL_BANKS
        val deduped = base.distinctBy { it.issuerId }
        if (q.isBlank()) return deduped
        return deduped.filter { bank ->
            bank.displayName.lowercase().contains(q) ||
                bank.countryCode.lowercase().contains(q) ||
                bank.aliases.any { it.contains(q) }
        }
    }

    fun resolveByName(bankName: String, countryCode: String? = null): BankIssuerSpec? {
        val clean = bankName.trim().lowercase()
        if (clean.isBlank()) return null
        val candidates = if (!countryCode.isNullOrBlank()) {
            banksForCountry(countryCode) + ALL_BANKS
        } else ALL_BANKS
        return candidates.firstOrNull { bank ->
            bank.displayName.equals(clean, ignoreCase = true) ||
                clean in bank.displayName.lowercase() ||
                bank.aliases.any { it.equals(clean, ignoreCase = true) || it in clean }
        }
    }
}
