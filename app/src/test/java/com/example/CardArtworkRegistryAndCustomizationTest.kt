package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.CardArtworkImageProcessor
import com.example.data.CardCustomConfig
import com.example.data.CardCustomizationStore
import com.example.domain.ArtworkInkMode
import com.example.domain.ArtworkOverlayPreset
import com.example.domain.CardArtworkLayouts
import com.example.domain.CardArtworkMode
import com.example.domain.CardArtworkRegistry
import com.example.domain.CardImageFitMode
import com.example.domain.CardProductCatalog
import com.example.domain.RewardCalculationEngine
import com.example.model.CreditCard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CardArtworkRegistryAndCustomizationTest {

    private lateinit var context: Context
    private lateinit var store: CardCustomizationStore

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        store = CardCustomizationStore(context)
        CardArtworkRegistry.clearAssetCache()
    }

    @Test
    fun registryCoversEveryCatalogProductWithRequiredMetadata() {
        val allProducts = CardProductCatalog.ALL_PRODUCTS
        assertTrue("Catalog should not be empty", allProducts.isNotEmpty())

        for (spec in allProducts) {
            val entry = CardArtworkRegistry.getByProductId(spec.productId)
            assertNotNull("Missing registry entry for ${spec.productId}", entry)
            entry!!
            assertTrue("Blank issuerId for ${spec.productId}", entry.issuerId.isNotBlank())
            assertTrue("Blank productId for ${spec.productId}", entry.productId.isNotBlank())
            assertTrue("Blank officialAssetPath for ${spec.productId}", entry.officialAssetPath.startsWith("card_artwork/"))
            assertTrue("Blank imageSourceReference for ${spec.productId}", entry.imageSourceReference.isNotBlank())
            assertTrue("Blank imageVersion for ${spec.productId}", entry.imageVersion.isNotBlank())
            assertTrue("No variants defined for ${spec.productId}", entry.variants.isNotEmpty())
        }
    }

    @Test
    fun citiStrataAndCitiStrataPremierResolveDistinctly() {
        val strataCard = CreditCard(
            id = "c1",
            bankName = "Citi",
            cardName = "Citi Strata",
            network = "MASTERCARD",
            lastFourDigits = "1395"
        )
        val premierCard = CreditCard(
            id = "c2",
            bankName = "Citi",
            cardName = "Citi Strata Premier",
            network = "MASTERCARD",
            lastFourDigits = "8821"
        )

        val strataSpec = CardProductCatalog.findMatch(strataCard)
        val premierSpec = CardProductCatalog.findMatch(premierCard)

        assertNotNull(strataSpec)
        assertNotNull(premierSpec)
        assertEquals("citi_strata", strataSpec!!.productId)
        assertEquals("citi_strata_premier", premierSpec!!.productId)

        val strataEntry = CardArtworkRegistry.resolveEntry(strataCard, strataSpec)
        val premierEntry = CardArtworkRegistry.resolveEntry(premierCard, premierSpec)
        assertEquals("citi_strata", strataEntry?.productId)
        assertEquals("citi_strata_premier", premierEntry?.productId)
    }

    @Test
    fun variantSelectionResolvesSpecificEditionAndFallsBackToDefault() {
        val goldEntry = CardArtworkRegistry.getByProductId("amex_gold")
        assertNotNull(goldEntry)
        assertTrue("Amex Gold should offer multiple variants", goldEntry!!.variants.size >= 2)

        val roseGold = goldEntry.variants.firstOrNull { it.variantId.contains("rose") }
        assertNotNull("Expected Rose Gold variant for amex_gold", roseGold)
        assertEquals(roseGold!!.variantId, CardArtworkRegistry.resolveVariant(goldEntry, roseGold.variantId)?.variantId)

        val fallback = CardArtworkRegistry.resolveVariant(goldEntry, "nonexistent_variant_id")
        assertEquals(goldEntry.defaultVariant.variantId, fallback?.variantId)
    }

    @Test
    fun customizationStoreTogglesModePreservesPhotoAndDeletesBothFilesPermanently() {
        val userId = "test_user"
        val cardId = "card_test_artwork"
        val artDir = File(context.filesDir, CardCustomizationStore.ARTWORK_DIR_NAME).apply { mkdirs() }
        val fullFile = File(artDir, "card_test_full.webp").apply { writeBytes(byteArrayOf(1, 2, 3, 4)) }
        val thumbFile = File(artDir, "card_test_thumb.webp").apply { writeBytes(byteArrayOf(5, 6, 7)) }

        store.saveConfig(
            userId = userId,
            cardId = cardId,
            config = CardCustomConfig(
                localBackgroundFileName = fullFile.name,
                localThumbnailFileName = thumbFile.name,
                artworkMode = CardArtworkMode.CUSTOM.name,
                artworkVariantId = "cff_classic_v1",
                cropZoom = 1.4f,
                cropOffsetX = 0.1f,
                cropOffsetY = -0.2f,
                cropRotationDegrees = 90,
                cropFitMode = CardImageFitMode.FIT.name,
                hideCustomBackground = false
            )
        )

        val card = CreditCard(
            id = cardId,
            bankName = "Chase",
            cardName = "Freedom Flex",
            productId = "chase_freedom_flex",
            lastFourDigits = "4451",
            currentBalance = 1951.12,
            creditLimit = 10000.0
        )

        val customReconciled = RewardCalculationEngine.reconcileCardWithCatalog(card, store.getConfig(userId, cardId))
        assertTrue(customReconciled.useCustomArtwork)
        assertEquals(fullFile.name, customReconciled.localBackgroundFile)
        assertEquals(thumbFile.name, customReconciled.localThumbnailFile)
        assertEquals("cff_classic_v1", customReconciled.artworkVariantId)
        assertEquals("FIT", customReconciled.customArtworkFitMode)
        assertEquals(1951.12, customReconciled.currentBalance, 0.001)

        // Switching to OFFICIAL preserves saved photo & financial data
        store.setArtworkMode(userId, cardId, CardArtworkMode.OFFICIAL)
        val officialReconciled = RewardCalculationEngine.reconcileCardWithCatalog(card, store.getConfig(userId, cardId))
        assertFalse(officialReconciled.useCustomArtwork)
        assertEquals(fullFile.name, officialReconciled.localBackgroundFile)
        assertTrue(fullFile.exists())
        assertTrue(thumbFile.exists())

        // Permanent deletion wipes both full & thumbnail WebPs from disk
        store.clearCustomBackground(userId, cardId)
        val clearedConfig = store.getConfig(userId, cardId)
        assertNull(clearedConfig?.localBackgroundFileName)
        assertNull(clearedConfig?.localThumbnailFileName)
        assertFalse("Full artwork file should be deleted", fullFile.exists())
        assertFalse("Thumbnail file should be deleted", thumbFile.exists())

        val clearedReconciled = RewardCalculationEngine.reconcileCardWithCatalog(card, clearedConfig)
        assertFalse(clearedReconciled.useCustomArtwork)
        assertEquals("", clearedReconciled.localBackgroundFile)
        assertEquals("", clearedReconciled.localThumbnailFile)
    }

    @Test
    fun imageProcessorValidatesSupportedMimeTypesAndComputesInSampleSize() {
        assertTrue(CardArtworkImageProcessor.isSupportedMimeType("image/jpeg"))
        assertTrue(CardArtworkImageProcessor.isSupportedMimeType("image/jpg"))
        assertTrue(CardArtworkImageProcessor.isSupportedMimeType("image/png"))
        assertTrue(CardArtworkImageProcessor.isSupportedMimeType("image/webp"))
        assertTrue(CardArtworkImageProcessor.isSupportedMimeType("IMAGE/JPEG"))

        assertFalse(CardArtworkImageProcessor.isSupportedMimeType("image/gif"))
        assertFalse(CardArtworkImageProcessor.isSupportedMimeType("application/pdf"))
        assertFalse(CardArtworkImageProcessor.isSupportedMimeType("text/plain"))
        assertFalse(CardArtworkImageProcessor.isSupportedMimeType(null))

        assertEquals(1, CardArtworkImageProcessor.calculateInSampleSize(1200, 756, 2400, 1512))
        assertEquals(2, CardArtworkImageProcessor.calculateInSampleSize(6000, 4000, 2400, 1512))
        assertEquals(4, CardArtworkImageProcessor.calculateInSampleSize(12000, 8000, 2400, 1512))
        assertEquals(1.586f, CardArtworkImageProcessor.computeTargetAspectRatio(), 0.001f)
    }

    @Test
    fun coreFourCardsHaveConsistentAspectAndOverlayMetadata() {
        val ventureX = CardArtworkRegistry.getByProductId("capital_one_venture_x")?.defaultVariant
        val citiStrata = CardArtworkRegistry.getByProductId("citi_strata")?.defaultVariant
        val freedomFlex = CardArtworkRegistry.getByProductId("chase_freedom_flex")?.defaultVariant
        val hilton = CardArtworkRegistry.getByProductId("amex_hilton_honors")?.defaultVariant

        assertNotNull(ventureX)
        assertNotNull(citiStrata)
        assertNotNull(freedomFlex)
        assertNotNull(hilton)

        listOf(ventureX!!, citiStrata!!, freedomFlex!!, hilton!!).forEach { variant ->
            assertEquals(1.586f, variant.aspectRatio, 0.001f)
        }

        // Venture X places Capital One logo in top-right; masked badge must sit top-left.
        assertTrue(ventureX.issuerLogoTopRight)
        // Citi Strata is light silver; readability scrim adapts accordingly.
        assertTrue(citiStrata.isLightArtwork)
        // Freedom Flex is dark blue with top-left Chase logo.
        assertFalse(freedomFlex.issuerLogoTopRight)
        assertFalse(freedomFlex.isLightArtwork)
        // Hilton Honors uses light neutral placeholder until official raster is supplied.
        assertTrue(hilton.isLightPlaceholder)
    }

    @Test
    fun bespokeArtworkLayoutsAvoidOverlappingPrintedLogosAndChips() {
        val freedomFlex = CardArtworkLayouts.CHASE_FREEDOM_FLEX
        assertNull("Freedom Flex must combine payment info bottom-left to clear Mastercard logo", freedomFlex.paymentSecondarySlot)
        assertTrue(
            "Freedom Flex payment zone must stay clear of bottom-right Mastercard logo",
            freedomFlex.paymentPrimarySlot.startFraction + freedomFlex.paymentPrimarySlot.widthFraction <= 0.70f
        )
        assertFalse(freedomFlex.usesDarkInk)
        assertTrue(freedomFlex.showMaskedLastFourOnly)

        val ventureX = CardArtworkLayouts.CAPITAL_ONE_VENTURE_X
        assertTrue("Venture X masked digits must sit top-left to clear Capital One logo", ventureX.maskedNumberSlot.startFraction < 0.2f)
        assertNotNull(ventureX.paymentSecondarySlot)

        val citiStrata = CardArtworkLayouts.CITI_STRATA
        assertTrue("Citi Strata silver background requires dark ink", citiStrata.usesDarkInk)
        assertNull("Citi Strata must keep bottom-right Mastercard logo unobstructed", citiStrata.paymentSecondarySlot)
        assertTrue(
            "Citi Strata payment block must stay above printed cardholder name",
            citiStrata.paymentPrimarySlot.topFraction + citiStrata.paymentPrimarySlot.heightFraction <= 0.85f
        )

        val hilton = CardArtworkLayouts.AMEX_HILTON_HONORS
        assertTrue(hilton.useAmexNumberGrouping)
        assertEquals("••••  ••••••  •1004", CardArtworkLayouts.formatMaskedCardNumber("1004", lastFourOnly = false, useAmexGrouping = true))
        assertEquals("•••• 4451", CardArtworkLayouts.formatMaskedCardNumber("4451", lastFourOnly = true, useAmexGrouping = false))
    }

    @Test
    fun customizationStorePersistsAndResetsOverlayPlacementPreferences() {
        val userId = "test_overlay_user"
        val cardId = "card_overlay_prefs"
        store.saveConfig(
            userId = userId,
            cardId = cardId,
            config = CardCustomConfig(
                localBackgroundFileName = "custom_bg.webp",
                artworkMode = CardArtworkMode.CUSTOM.name,
                overlayPreset = ArtworkOverlayPreset.MID_LEFT_OPEN.name,
                overlayInkMode = ArtworkInkMode.DARK.name,
                artworkHasPrintedBranding = true
            )
        )

        val saved = store.getConfig(userId, cardId)
        assertNotNull(saved)
        assertEquals(ArtworkOverlayPreset.MID_LEFT_OPEN.name, saved!!.overlayPreset)
        assertEquals(ArtworkInkMode.DARK.name, saved.overlayInkMode)
        assertTrue(saved.artworkHasPrintedBranding)

        val card = CreditCard(
            id = cardId,
            bankName = "Citi",
            cardName = "Citi Strata",
            productId = "citi_strata",
            lastFourDigits = "1395",
            currentBalance = 120.50
        )
        val reconciled = RewardCalculationEngine.reconcileCardWithCatalog(card, saved)
        assertEquals(ArtworkOverlayPreset.MID_LEFT_OPEN.name, reconciled.customOverlayPreset)
        assertEquals(ArtworkInkMode.DARK.name, reconciled.customOverlayInkMode)
        assertTrue(reconciled.customArtworkHasPrintedBranding)

        store.clearCustomBackground(userId, cardId)
        val reset = store.getConfig(userId, cardId)
        assertEquals(ArtworkOverlayPreset.AUTO.name, reset?.overlayPreset)
        assertEquals(ArtworkInkMode.AUTO.name, reset?.overlayInkMode)
        assertFalse(reset?.artworkHasPrintedBranding ?: true)
    }
}

