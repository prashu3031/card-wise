package com.example.domain

data class OpenBankingRegionSpec(
    val regionCode: String,
    val regionName: String,
    val standardName: String,
    val representativeProviders: List<String>,
    val statusLabel: String,
    val capabilitiesNote: String,
    val securityModel: String
)

object OpenBankingConnectivityCatalog {

    val REGIONS: List<OpenBankingRegionSpec> = listOf(
        OpenBankingRegionSpec(
            regionCode = "US",
            regionName = "United States & Canada",
            standardName = "FDX / Plaid / Finicity",
            representativeProviders = listOf("Plaid", "Mastercard Finicity", "MX"),
            statusLabel = "Statement & Manual Ready • API Adapter Planned",
            capabilitiesNote = "Supports CSV/PDF statement import, manual card config, and OAuth-tokenized balance/transaction sync architecture.",
            securityModel = "Read-only OAuth 2.0 tokens; CardWise never stores banking passwords."
        ),
        OpenBankingRegionSpec(
            regionCode = "GB",
            regionName = "United Kingdom",
            standardName = "UK Open Banking (OBIE)",
            representativeProviders = listOf("TrueLayer", "Yapily", "Tink"),
            statusLabel = "Statement & Manual Ready • AIS Architecture Compatible",
            capabilitiesNote = "Designed for Account Information Service (AIS) consent flows with 90-day SCA re-authentication.",
            securityModel = "FCA-regulated OBIE consent flow; zero credential storage."
        ),
        OpenBankingRegionSpec(
            regionCode = "EU",
            regionName = "European Union & EEA",
            standardName = "PSD2 / Berlin Group / SEPA AIS",
            representativeProviders = listOf("Tink", "GoCardless Bank Account Data", "Salt Edge"),
            statusLabel = "Statement & Manual Ready • PSD2 AIS Compatible",
            capabilitiesNote = "Supports Euro & local currency IBAN/card statement imports with ISO-compliant date/decimal parsing.",
            securityModel = "Strong Customer Authentication (SCA) delegated to issuing bank."
        ),
        OpenBankingRegionSpec(
            regionCode = "IN",
            regionName = "India",
            standardName = "RBI Account Aggregator (AA) / ReBIT",
            representativeProviders = listOf("Finvu", "OneMoney", "CAMSfinserv"),
            statusLabel = "Statement & Manual Ready • RBI AA Spec Aligned",
            capabilitiesNote = "Supports Indian lakh/crore grouping, RuPay/HDFC/ICICI/SBI/Axis cards, and CSV/PDF statement parsing.",
            securityModel = "Encrypted consent artefact model under RBI AA guidelines."
        ),
        OpenBankingRegionSpec(
            regionCode = "AU",
            regionName = "Australia",
            standardName = "Consumer Data Right (CDR)",
            representativeProviders = listOf("Basiq", "Frollo", "Adatree"),
            statusLabel = "Statement & Manual Ready • CDR Consent Ready",
            capabilitiesNote = "Supports AUD card balances, Qantas/Velocity points tracking, and Australian date formatting.",
            securityModel = "ACCC-accredited CDR OAuth consent with granular revocation."
        ),
        OpenBankingRegionSpec(
            regionCode = "SG",
            regionName = "Singapore & APAC",
            standardName = "SGFinDex / MAS APIX",
            representativeProviders = listOf("SGFinDex", "Brankas"),
            statusLabel = "Statement & Manual Ready • Multi-Currency Supported",
            capabilitiesNote = "Tracks SGD/JPY/HKD miles cards and foreign transaction fees across Asian issuers.",
            securityModel = "Singpass / institutional OAuth token boundary."
        )
    )

    fun forCountry(countryCode: String): OpenBankingRegionSpec {
        val norm = CountryCurrencyCatalog.normalizeCountryCode(countryCode)
        return when (norm) {
            "US", "CA" -> REGIONS[0]
            "GB" -> REGIONS[1]
            "DE", "FR", "ES", "IT", "NL", "IE", "AT", "BE", "PT", "FI", "SE", "NO", "DK", "PL", "CH" -> REGIONS[2]
            "IN" -> REGIONS[3]
            "AU", "NZ" -> REGIONS[4]
            else -> REGIONS[5]
        }
    }
}
