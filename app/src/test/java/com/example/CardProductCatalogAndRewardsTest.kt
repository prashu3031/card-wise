package com.example

import com.example.data.CardCustomConfig
import com.example.domain.BookingChannel
import com.example.domain.CardProductCatalog
import com.example.domain.CardVerificationStatus
import com.example.domain.CardWiseEngine
import com.example.domain.RewardCalculationEngine
import com.example.domain.RewardCurrency
import com.example.model.CardBenefit
import com.example.model.CreditCard
import com.example.ui.theme.CardWiseThemeOption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CardProductCatalogAndRewardsTest {

    @Test
    fun catalogMatch_capitalOneVentureX_hasAccurateTermsAndMilesCurrency() {
        val card = CreditCard(id = "vx1", bankName = "Capital One", cardName = "Venture X")
        val spec = CardProductCatalog.findMatch(card)
        assertNotNull(spec)
        spec!!
        assertEquals("capital_one_venture_x", spec.productId)
        assertEquals("VISA", spec.network)
        assertEquals(RewardCurrency.MILES, spec.rewardCurrency)
        assertEquals(395.0, spec.annualFee, 0.01)
        assertEquals(2.0, spec.baseRate, 0.01)
        assertEquals(10.0, spec.travelPortalMaxRate, 0.01)
        assertTrue(spec.benefits.any { it.annualValueUsd == 300.0 && it.isTrackableCredit })
    }

    @Test
    fun catalogMatch_chaseFreedomFlex_usesCashbackPercentAndCorrectCategories() {
        val card = CreditCard(id = "cff1", bankName = "Chase", cardName = "Freedom Flex")
        val spec = CardProductCatalog.findMatch(card)
        assertNotNull(spec)
        spec!!
        assertEquals("chase_freedom_flex", spec.productId)
        assertEquals("MASTERCARD", spec.network)
        assertEquals(RewardCurrency.CASHBACK, spec.rewardCurrency)
        assertEquals(0.0, spec.annualFee, 0.01)
        assertEquals(3.0, spec.diningRate, 0.01)
        assertEquals(1.0, spec.baseRate, 0.01)
    }

    @Test
    fun catalogMatch_amexHiltonHonors_hasCorrectMultipliersAndValuation() {
        val card = CreditCard(id = "hh1", bankName = "American Express", cardName = "Hilton Honors Card")
        val spec = CardProductCatalog.findMatch(card)
        assertNotNull(spec)
        spec!!
        assertEquals("amex_hilton_honors", spec.productId)
        assertEquals("AMEX", spec.network)
        assertEquals(RewardCurrency.POINTS, spec.rewardCurrency)
        assertEquals(0.0, spec.annualFee, 0.01)
        assertEquals(5.0, spec.diningRate, 0.01)
        assertEquals(5.0, spec.groceryRate, 0.01)
        assertEquals(5.0, spec.gasRate, 0.01)
        assertEquals(3.0, spec.baseRate, 0.01)
        assertEquals(0.5, spec.defaultValuationCents, 0.01)
    }

    @Test
    fun unrecognizedCard_returnsNullSpecAndNotVerifiedStatus() {
        val unknown = CreditCard(id = "unk1", bankName = "Local Credit Union", cardName = "Platinum Member Card")
        assertNull(CardProductCatalog.findMatch(unknown))
        val status = RewardCalculationEngine.resolveVerificationStatus(unknown)
        assertEquals(CardVerificationStatus.NOT_VERIFIED, status)
    }

    @Test
    fun calculateExpectedRewards_distinguishesPortalVsDirectTravelOnVentureX() {
        val vx = RewardCalculationEngine.reconcileCardWithCatalog(
            CreditCard(id = "vx1", bankName = "Capital One", cardName = "Venture X")
        )
        val directHotel = RewardCalculationEngine.calculateExpectedRewards(
            card = vx,
            amount = 500.0,
            category = "HOTELS_ACCOMMODATION",
            channel = BookingChannel.DIRECT
        )
        assertEquals(2.0, directHotel.appliedRate, 0.01)
        assertEquals("2X", directHotel.rateDisplay)
        assertEquals(1000.0, directHotel.expectedUnitsEarned, 0.1)

        val portalHotel = RewardCalculationEngine.calculateExpectedRewards(
            card = vx,
            amount = 500.0,
            category = "HOTELS_ACCOMMODATION",
            channel = BookingChannel.ISSUER_PORTAL
        )
        assertEquals(10.0, portalHotel.appliedRate, 0.01)
        assertEquals("10X", portalHotel.rateDisplay)
        assertEquals(5000.0, portalHotel.expectedUnitsEarned, 0.1)
    }

    @Test
    fun calculateExpectedRewards_enforcesSpendCapAndCashbackFormatting() {
        val cff = RewardCalculationEngine.reconcileCardWithCatalog(
            CreditCard(id = "cff1", bankName = "Chase", cardName = "Freedom Flex")
        )
        val diningCashback = RewardCalculationEngine.calculateExpectedRewards(
            card = cff,
            amount = 100.0,
            category = "RESTAURANTS_DINING"
        )
        assertTrue(diningCashback.isCashbackPercent)
        assertEquals("3%", diningCashback.rateDisplay)
        assertEquals(3.0, diningCashback.expectedUnitsEarned, 0.01)

        val cvsCashback = RewardCalculationEngine.calculateExpectedRewards(
            card = cff,
            amount = 100.0,
            category = "PHARMACY",
            merchant = "CVS Pharmacy"
        )
        assertEquals(3.0, cvsCashback.appliedRate, 0.01)

        val customCash = RewardCalculationEngine.reconcileCardWithCatalog(
            CreditCard(id = "ccc1", bankName = "Citi", cardName = "Custom Cash")
        )
        val capTest = RewardCalculationEngine.calculateExpectedRewards(
            card = customCash,
            amount = 700.0,
            category = "GROCERIES"
        )
        // $500 at 5% ($25) + $200 overflow at 1% ($2) = $27.00
        assertEquals(27.0, capTest.expectedUnitsEarned, 0.01)
        assertNotNull(capTest.eligibilityNote)
    }

    @Test
    fun reconcileCardWithCatalog_scrubsScrapedUrlsAndFixesFlatOneRates() {
        val staleVx = CreditCard(
            id = "vx_live",
            bankName = "Capital One",
            cardName = "Venture X",
            lastFourDigits = "0716",
            annualFee = 0.0,
            baseRewardRate = 1.0,
            diningRate = 1.0,
            groceryRate = 1.0,
            travelRate = 1.0,
            gasRate = 1.0,
            shoppingRate = 1.0,
            cardImageUrl = "https://upload.wikimedia.org/random_person.jpg",
            currentBalance = 264.60,
            pointsBalance = 114504
        )
        assertTrue(RewardCalculationEngine.needsCatalogReconciliation(staleVx))
        val fixed = RewardCalculationEngine.reconcileCardWithCatalog(staleVx)
        assertEquals("", fixed.cardImageUrl)
        assertEquals(395.0, fixed.annualFee, 0.01)
        assertEquals(2.0, fixed.baseRewardRate, 0.01)
        assertEquals(264.60, fixed.currentBalance, 0.01)
        assertEquals(114504L, fixed.pointsBalance)
        assertEquals("capital_one_venture_x", fixed.productId)
        assertEquals(CardVerificationStatus.VERIFIED.name, fixed.verificationStatus)
    }

    @Test
    fun reconcileCardWithCatalog_respectsUserCustomOverrides() {
        val vx = CreditCard(id = "vx_custom", bankName = "Capital One", cardName = "Venture X", pointsBalance = 50000)
        val cfg = CardCustomConfig(
            customValuationCents = 1.85,
            customValuationLabel = "Custom Transfer Benchmark",
            customAnnualFee = 395.0,
            customDiningRate = 4.0
        )
        val reconciled = RewardCalculationEngine.reconcileCardWithCatalog(vx, cfg)
        assertTrue(reconciled.isUserCustomized)
        assertEquals(CardVerificationStatus.USER_CUSTOMIZED.name, reconciled.verificationStatus)
        assertEquals(1.85, reconciled.pointValueCents, 0.001)
        assertEquals(4.0, reconciled.diningRate, 0.01)
        assertEquals(925.0, RewardCalculationEngine.estimatedRewardsValueUsd(reconciled), 0.01)
    }

    @Test
    fun missingVerifiedBenefitsForCard_isStrictlyScopedAndIdempotent() {
        val vx = RewardCalculationEngine.reconcileCardWithCatalog(
            CreditCard(id = "vx_ben", userId = "u1", bankName = "Capital One", cardName = "Venture X")
        )
        val firstPass = RewardCalculationEngine.missingVerifiedBenefitsForCard(vx, emptyList())
        assertTrue(firstPass.isNotEmpty())
        assertTrue(firstPass.all { it.cardId == "vx_ben" })

        val otherCardExisting = listOf(
            CardBenefit(id = "b_other", cardId = "other_card", benefitName = "$300 Annual Capital One Travel Credit", totalValue = 300.0)
        )
        // Other card's benefit must NOT prevent vx_ben from receiving its own benefit
        val stillMissingForVx = RewardCalculationEngine.missingVerifiedBenefitsForCard(vx, otherCardExisting)
        assertTrue(stillMissingForVx.any { it.benefitName.contains("300") })

        // Passing firstPass as existing for vx_ben prevents duplicates
        val secondPass = RewardCalculationEngine.missingVerifiedBenefitsForCard(vx, firstPass)
        assertTrue(secondPass.isEmpty())
    }

    @Test
    fun smartWallet_recommendsProductWithHighestActualValue() {
        val vx = RewardCalculationEngine.reconcileCardWithCatalog(
            CreditCard(id = "vx", bankName = "Capital One", cardName = "Venture X")
        )
        val amexGold = RewardCalculationEngine.reconcileCardWithCatalog(
            CreditCard(id = "gold", bankName = "American Express", cardName = "Gold Card")
        )
        val recs = CardWiseEngine.recommendBestCards(
            merchant = "Local Bistro",
            amount = 100.0,
            category = "DINING",
            currency = "USD",
            cards = listOf(vx, amexGold),
            offers = emptyList(),
            welcomeBonuses = emptyList(),
            usdToInrRate = 85.0
        )
        assertEquals("gold", recs.first().card.id)
        assertEquals(4.0, recs.first().appliedMultiplier, 0.01)
    }

    @Test
    fun groupEarnRulesForDisplay_groupsSharedBaseRatesWithoutDuplication() {
        val vx = RewardCalculationEngine.reconcileCardWithCatalog(
            CreditCard(id = "vx_grp", bankName = "Capital One", cardName = "Venture X")
        )
        val grouped = RewardCalculationEngine.groupEarnRulesForDisplay(vx)
        assertEquals("2X", grouped.baseRateDisplay)
        // Bonus list should only hold portal-elevated rules (10X and 5X), not duplicate 2X category rows
        assertTrue(grouped.bonusRules.all { it.rate > 2.0 })
        assertTrue(grouped.bonusRules.any { it.rateDisplay == "10X" })
        assertTrue(grouped.bonusRules.any { it.rateDisplay == "5X" })
        assertTrue(grouped.baseCategoriesIncluded.contains("Dining"))
        assertTrue(grouped.baseCategoriesIncluded.contains("Groceries"))
    }

    @Test
    fun groupEarnRulesForDisplay_customCardSeparatesBonusFromBaseCategories() {
        val custom = CreditCard(
            id = "cust1",
            bankName = "Local CU",
            cardName = "Custom Rewards",
            baseRewardRate = 1.0,
            diningRate = 3.0,
            groceryRate = 1.0,
            travelRate = 2.0,
            gasRate = 1.0,
            shoppingRate = 1.0,
            isUserCustomized = true
        )
        val grouped = RewardCalculationEngine.groupEarnRulesForDisplay(custom, null)
        assertEquals("1X", grouped.baseRateDisplay)
        assertEquals(2, grouped.bonusRules.size)
        assertTrue(grouped.baseCategoriesIncluded.contains("Groceries & Supermarkets"))
        assertTrue(grouped.baseCategoriesIncluded.contains("Gas & EV Charging"))
        assertFalse(grouped.baseCategoriesIncluded.contains("Dining"))
    }

    @Test
    fun formatStatementClosingDate_formatsOrdinalsCorrectly() {
        assertEquals("1st of each month", RewardCalculationEngine.formatStatementClosingDate(1))
        assertEquals("2nd of each month", RewardCalculationEngine.formatStatementClosingDate(2))
        assertEquals("3rd of each month", RewardCalculationEngine.formatStatementClosingDate(3))
        assertEquals("11th of each month", RewardCalculationEngine.formatStatementClosingDate(11))
        assertEquals("15th of each month", RewardCalculationEngine.formatStatementClosingDate(15))
        assertEquals("22nd of each month", RewardCalculationEngine.formatStatementClosingDate(22))
    }

    @Test
    fun themeOptionResolve_defaultsToPremiumLightAndHonorsSystemDark() {
        assertEquals(CardWiseThemeOption.PREMIUM_LIGHT, CardWiseThemeOption.resolve(null, systemDark = false))
        assertEquals(CardWiseThemeOption.PREMIUM_LIGHT, CardWiseThemeOption.resolve("", systemDark = true))
        assertEquals(CardWiseThemeOption.PREMIUM_LIGHT, CardWiseThemeOption.resolve("PREMIUM_LIGHT", systemDark = true))
        assertEquals(CardWiseThemeOption.PREMIUM_DARK, CardWiseThemeOption.resolve("PREMIUM_DARK", systemDark = false))
        assertEquals(CardWiseThemeOption.PREMIUM_LIGHT, CardWiseThemeOption.resolve("SYSTEM", systemDark = false))
        assertEquals(CardWiseThemeOption.PREMIUM_DARK, CardWiseThemeOption.resolve("SYSTEM", systemDark = true))
        assertEquals(CardWiseThemeOption.LIQUID_GLASS, CardWiseThemeOption.resolve("LIQUID_GLASS", systemDark = false))
        assertEquals(CardWiseThemeOption.PREMIUM_LIGHT, CardWiseThemeOption.resolve("MATERIAL_YOU", systemDark = false))
        assertEquals(CardWiseThemeOption.PREMIUM_LIGHT, CardWiseThemeOption.resolve("DYNAMIC", systemDark = true))
    }
}
