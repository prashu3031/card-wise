package com.example.ui.components

import android.net.Uri
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.CardCustomizationStore
import com.example.domain.ArtworkInkMode
import com.example.domain.ArtworkOverlayPreset
import com.example.domain.CardArtworkCropConfig
import com.example.domain.CardArtworkLayouts
import com.example.domain.CardArtworkRegistry
import com.example.domain.CardImageFitMode
import com.example.domain.CardProductCatalog
import com.example.domain.CardProductSpec
import com.example.domain.CardWiseEngine
import com.example.model.CreditCard
import com.example.ui.theme.CardWiseMotion
import com.example.ui.theme.FinancialAnimatedText
import com.example.ui.theme.LocalCardWiseVisualStyle
import com.example.ui.theme.asFinancialAmount
import com.example.ui.theme.livelyCardSurface
import com.example.ui.theme.pressableGlassScale
import com.example.ui.theme.rememberPrefersReducedMotion
import com.example.domain.GlobalCurrencyFormatter
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val PhysicalCardCornerRadius = 14.dp

/**
 * Clean credit card renderer backed by [CardArtworkRegistry].
 *
 * Displays pure, unobstructed authentic physical card artwork (`1.586:1` ISO/IEC 7810 ID-1)
 * with zero overlaid card numbers, balances, due dates, or scrim washes over bank-issued art.
 * When [showBalancesOnFace] is true, dynamic account details (last 4 digits, balance, due date,
 * and payment status pill) render in a sleek frosted glass summary strip directly below the card.
 *
 * Placeholders without official raster artwork and custom photos without printed branding still
 * display crisp issuer/product/chip/network marks on the card face so they remain recognizable.
 */
@Composable
fun VerifiedCardArtwork(
    card: CreditCard,
    spec: CardProductSpec? = remember(card.bankName, card.cardName, card.rewardProgram, card.productId) {
        if (card.productId.isNotBlank()) CardProductCatalog.getById(card.productId) else CardProductCatalog.findMatch(card)
    },
    showBalancesOnFace: Boolean = true,
    hideBalances: Boolean = false,
    isSelected: Boolean = false,
    walletAspectMode: Boolean = true,
    specularShiftFraction: Float = 0f,
    lightXProvider: (() -> Float)? = null,
    lightYProvider: (() -> Float)? = null,
    activeTiltProvider: (() -> Float)? = null,
    previewImageUri: Uri? = null,
    previewCropConfig: CardArtworkCropConfig? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val registryEntry = remember(card.productId, spec?.productId, card.bankName, card.cardName) {
        CardArtworkRegistry.resolveEntry(card, spec)
    }
    val selectedVariant = remember(registryEntry, card.artworkVariantId) {
        CardArtworkRegistry.resolveVariant(registryEntry, card.artworkVariantId)
    }
    val isOfficialBundled = remember(selectedVariant?.officialAssetPath) {
        selectedVariant?.officialAssetPath?.let {
            CardArtworkRegistry.isOfficialAssetBundled(context, it)
        } == true
    }

    val customPhotoFile = remember(
        card.useCustomArtwork,
        card.localThumbnailFile,
        card.localBackgroundFile,
        walletAspectMode,
        previewImageUri
    ) {
        if (previewImageUri != null || !card.useCustomArtwork) {
            null
        } else if (walletAspectMode) {
            CardCustomizationStore.resolveThumbnailFile(context, card.localThumbnailFile, card.localBackgroundFile)
        } else {
            CardCustomizationStore.resolveBackgroundFile(context, card.localBackgroundFile)
        }
    }
    val hasPreviewPhoto = previewImageUri != null
    val hasCustomPhoto = hasPreviewPhoto || customPhotoFile != null
    val hasOfficialRaster = !hasCustomPhoto && isOfficialBundled && selectedVariant != null

    val resolvedProductId = registryEntry?.productId ?: spec?.productId ?: card.productId
    val resolvedIssuer = registryEntry?.issuerName ?: spec?.issuer ?: card.bankName
    val resolvedProduct = registryEntry?.productName ?: spec?.productName ?: card.cardName
    val resolvedNetwork = registryEntry?.network ?: spec?.network ?: card.network

    val fallbackOfficialLayout = remember(
        resolvedProductId,
        selectedVariant?.isLightArtwork,
        selectedVariant?.issuerLogoTopRight,
        resolvedNetwork
    ) {
        CardArtworkLayouts.resolveOfficialLayout(
            productId = resolvedProductId,
            isLightArtwork = selectedVariant?.isLightArtwork == true,
            issuerLogoTopRight = selectedVariant?.issuerLogoTopRight == true,
            network = resolvedNetwork
        )
    }

    val layout = remember(
        hasCustomPhoto,
        hasOfficialRaster,
        fallbackOfficialLayout,
        resolvedProductId,
        selectedVariant?.isLightPlaceholder,
        resolvedNetwork,
        previewCropConfig,
        card.customOverlayPreset,
        card.customOverlayInkMode,
        card.customArtworkHasPrintedBranding
    ) {
        when {
            hasCustomPhoto -> {
                val preset = previewCropConfig?.overlayPreset
                    ?: ArtworkOverlayPreset.fromStored(card.customOverlayPreset)
                val inkMode = previewCropConfig?.overlayInkMode
                    ?: ArtworkInkMode.fromStored(card.customOverlayInkMode)
                val hasPrinted = previewCropConfig?.artworkHasPrintedBranding
                    ?: card.customArtworkHasPrintedBranding
                CardArtworkLayouts.resolveCustomLayout(
                    preset = preset,
                    inkMode = inkMode,
                    artworkHasPrintedBranding = hasPrinted,
                    network = resolvedNetwork,
                    fallbackOfficial = fallbackOfficialLayout
                )
            }
            hasOfficialRaster -> fallbackOfficialLayout
            else -> CardArtworkLayouts.resolvePlaceholderLayout(
                productId = resolvedProductId,
                isLightPlaceholder = selectedVariant?.isLightPlaceholder == true,
                network = resolvedNetwork
            )
        }
    }

    val usesDarkInk = layout.usesDarkInk
    val primaryInk = if (usesDarkInk) Color(0xFF0F172A) else Color.White
    val subtleInk = if (usesDarkInk) Color(0xFF334155) else Color.White.copy(alpha = 0.82f)
    val textShadow = if (usesDarkInk) {
        Shadow(color = Color.White.copy(alpha = 0.65f), offset = Offset(0f, 0.8f), blurRadius = 1.5f)
    } else {
        Shadow(color = Color.Black.copy(alpha = 0.56f), offset = Offset(0f, 1.2f), blurRadius = 2.8f)
    }

    val cardShape = RoundedCornerShape(PhysicalCardCornerRadius)
    val selectionBorderColor = MaterialTheme.colorScheme.primary
    val visualStyle = LocalCardWiseVisualStyle.current
    val isAppleGlass = visualStyle.isAppleLiquidGlass
    val reducedMotion = rememberPrefersReducedMotion()
    val interactionSource = remember { MutableInteractionSource() }

    val targetShadowElevation = when {
        isAppleGlass && isSelected -> 18.dp
        isAppleGlass -> 10.dp
        isSelected -> 15.dp
        else -> 8.dp
    }
    val animatedShadowElevation by animateDpAsState(
        targetValue = targetShadowElevation,
        animationSpec = if (reducedMotion) snap() else CardWiseMotion.CardDpSpring,
        label = "card_shadow_elevation"
    )
    val animatedBorderWidth by animateDpAsState(
        targetValue = if (isSelected) 1.2.dp else 0.85.dp,
        animationSpec = if (reducedMotion) snap() else CardWiseMotion.CardDpSpring,
        label = "card_border_width"
    )

    val cardFrameModifier = Modifier
        .fillMaxWidth()
        .aspectRatio(CardArtworkRegistry.STANDARD_CARD_ASPECT_RATIO)
        .then(if (onClick != null) Modifier.pressableGlassScale(interactionSource, pressedScale = 0.986f) else Modifier)
        .shadow(
            elevation = animatedShadowElevation,
            shape = cardShape,
            ambientColor = Color.Black.copy(alpha = if (isSelected) 0.30f else 0.22f),
            spotColor = if (isSelected) selectionBorderColor.copy(alpha = 0.26f) else Color.Black.copy(alpha = 0.28f)
        )
        .clip(cardShape)
        .background(
            when {
                hasOfficialRaster && selectedVariant?.isLightArtwork == true ->
                    Brush.verticalGradient(listOf(Color(0xFFE5EAF0), Color(0xFFDDE3EA)))
                hasOfficialRaster || hasCustomPhoto ->
                    Brush.verticalGradient(listOf(Color(0xFF141B24), Color(0xFF141B24)))
                usesDarkInk ->
                    Brush.linearGradient(
                        colors = listOf(Color(0xFFF8FAFC), Color(0xFFE7EDF4)),
                        start = Offset(0f, 0f),
                        end = Offset(860f, 540f)
                    )
                else ->
                    Brush.linearGradient(
                        colors = listOf(Color(0xFF232A35), Color(0xFF141922)),
                        start = Offset(0f, 0f),
                        end = Offset(860f, 540f)
                    )
            }
        )
        .then(
            if (onClick != null) {
                Modifier.clickable(
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                    onClick = onClick
                )
            } else {
                Modifier
            }
        )
        .testTag("credit_card_${card.id}")

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        BoxWithConstraints(modifier = cardFrameModifier) {
            val cardW = maxWidth
            val cardH = maxHeight

            // =========================================================================
            // LAYER 1: Pure, Unobstructed Card Artwork (Zero Text/Scrim Overlays)
            // =========================================================================
            when {
                hasCustomPhoto -> {
                    val liveCrop = previewCropConfig
                    val customScale = when {
                        liveCrop != null -> if (liveCrop.fitMode == CardImageFitMode.FIT) ContentScale.Fit else ContentScale.Crop
                        card.customArtworkFitMode.equals("FIT", ignoreCase = true) -> ContentScale.Fit
                        else -> ContentScale.Crop
                    }
                    val imageModelData: Any = previewImageUri ?: customPhotoFile!!
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(imageModelData)
                            .crossfade(false)
                            .build(),
                        contentDescription = "$resolvedIssuer $resolvedProduct custom card artwork",
                        contentScale = customScale,
                        alpha = 1f,
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (liveCrop != null) {
                                    Modifier.graphicsLayer {
                                        scaleX = liveCrop.zoom.coerceIn(1f, 3.5f)
                                        scaleY = liveCrop.zoom.coerceIn(1f, 3.5f)
                                        rotationZ = liveCrop.rotationDegrees.toFloat()
                                        translationX = liveCrop.offsetXFraction.coerceIn(-1f, 1f) * size.width * 0.5f
                                        translationY = liveCrop.offsetYFraction.coerceIn(-1f, 1f) * size.height * 0.5f
                                    }
                                } else {
                                    Modifier
                                }
                            )
                            .testTag("card_image_${card.id}")
                    )
                }

                hasOfficialRaster -> {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(CardArtworkRegistry.officialAssetUri(selectedVariant.officialAssetPath))
                            .crossfade(false)
                            .build(),
                        contentDescription = "$resolvedIssuer $resolvedProduct official card artwork",
                        contentScale = ContentScale.Crop,
                        alpha = 1f,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("card_image_${card.id}")
                    )
                }

                else -> {
                    val sheenShiftPx = specularShiftFraction.coerceIn(-1f, 1f) * 160f
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = if (usesDarkInk) 0.45f else 0.08f),
                                        Color.Transparent,
                                        Color.Black.copy(alpha = if (usesDarkInk) 0.04f else 0.14f)
                                    ),
                                    start = Offset(sheenShiftPx, 0f),
                                    end = Offset(820f + sheenShiftPx, 560f)
                                )
                            )
                    )
                }
            }

            // 3D physical laminated edge bevel + subtle angle-responsive specular sheen
            // Reads tilt/light providers strictly inside drawWithContent -> zero recompositions at 120Hz.
            val skipOuterBorder = hasOfficialRaster && selectedVariant?.isLightArtwork == true && !isSelected
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        drawContent()
                        val lx = (lightXProvider?.invoke() ?: (0.5f + specularShiftFraction * 0.35f)).coerceIn(0f, 1f)
                        val ly = (lightYProvider?.invoke() ?: 0.22f).coerceIn(0f, 1f)
                        val tiltAmt = (activeTiltProvider?.invoke() ?: kotlin.math.abs(specularShiftFraction).coerceIn(0f, 1f))
                            .coerceIn(0f, 1f)

                        val reflectionAlpha = if (usesDarkInk) 0.04f + tiltAmt * 0.10f else 0.03f + tiltAmt * 0.10f
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(Color.White.copy(alpha = reflectionAlpha), Color.Transparent),
                                center = Offset(size.width * lx, size.height * ly),
                                radius = size.maxDimension * 0.72f
                            )
                        )

                        if (tiltAmt > 0.02f) {
                            val bandX = size.width * (lx * 1.4f - 0.2f)
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = 0.075f * tiltAmt),
                                        Color.Transparent
                                    ),
                                    start = Offset(bandX - size.width * 0.28f, 0f),
                                    end = Offset(bandX + size.width * 0.28f, size.height)
                                )
                            )
                        }

                        if (!skipOuterBorder) {
                            val r = CornerRadius(PhysicalCardCornerRadius.toPx(), PhysicalCardCornerRadius.toPx())
                            val strokeW = animatedBorderWidth.toPx()
                            drawRoundRect(
                                brush = Brush.linearGradient(
                                    colors = when {
                                        isSelected -> listOf(
                                            Color.White.copy(alpha = 0.52f),
                                            selectionBorderColor.copy(alpha = 0.42f),
                                            Color.Black.copy(alpha = 0.20f)
                                        )
                                        usesDarkInk -> listOf(
                                            Color.White.copy(alpha = 0.70f),
                                            Color(0xFF0F172A).copy(alpha = 0.10f),
                                            Color(0xFF0F172A).copy(alpha = 0.16f)
                                        )
                                        else -> listOf(
                                            Color.White.copy(alpha = 0.28f),
                                            Color.White.copy(alpha = 0.08f),
                                            Color.Black.copy(alpha = 0.26f)
                                        )
                                    },
                                    start = Offset(0f, 0f),
                                    end = Offset(size.width, size.height)
                                ),
                                cornerRadius = r,
                                style = Stroke(width = strokeW)
                            )
                        }
                    }
            )

            // =========================================================================
            // LAYER 2: Branding Only for Unbranded Placeholders & Unbranded Custom Photos
            // Official card artwork (Freedom Flex, Venture X, Citi Strata) stays 100% pure.
            // =========================================================================
            if (!layout.printsIssuerAndName) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = cardW * 0.065f, vertical = cardH * 0.08f),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = resolvedIssuer.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                letterSpacing = 1.25.sp,
                                fontWeight = FontWeight.Bold,
                                shadow = textShadow
                            ),
                            color = subtleInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = resolvedProduct,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                shadow = textShadow
                            ),
                            color = if (resolvedProductId == "amex_hilton_honors" && usesDarkInk) Color(0xFF0B3B73) else primaryInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (!layout.printsNetworkMark) {
                        NetworkBrandMark(
                            network = resolvedNetwork,
                            onLightSurface = usesDarkInk
                        )
                    }
                }
            }

            if (!layout.printsChipAndContactless) {
                Row(
                    modifier = Modifier
                        .offset(x = cardW * 0.068f, y = cardH * 0.37f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    EmvChipArtwork(isPlatinumTone = usesDarkInk)
                    ContactlessWavesIcon(tint = primaryInk.copy(alpha = 0.72f))
                }
            }
        }

        // =========================================================================
        // SEPARATE GLASS SUMMARY STRIP DIRECTLY BELOW THE CARD ARTWORK
        // =========================================================================
        if (showBalancesOnFace) {
            CardDetailsFooterStrip(
                card = card,
                hideBalances = hideBalances,
                onClick = onClick,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/**
 * Frosted liquid-glass summary strip rendered cleanly below the physical card artwork.
 * Displays masked last 4 digits, balance label & amount, due date, and payment status pill.
 */
@Composable
fun CardDetailsFooterStrip(
    card: CreditCard,
    hideBalances: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val compactDue = remember(card.paymentDueDate) { formatCompactDueDate(card.paymentDueDate) }
    val maskedLastFour = remember(card.lastFourDigits) {
        CardArtworkLayouts.formatMaskedCardNumber(
            lastFourRaw = card.lastFourDigits,
            lastFourOnly = true,
            useAmexGrouping = false
        )
    }
    val statusLabel = remember(card.paymentStatus) { card.paymentStatus.replace("_", " ").uppercase(Locale.US) }
    val statusColor = paymentStatusColor(card.paymentStatus)
    val style = LocalCardWiseVisualStyle.current
    val stripShape = RoundedCornerShape(14.dp)
    val interactionSource = remember { MutableInteractionSource() }

    Row(
        modifier = modifier
            .then(if (onClick != null) Modifier.pressableGlassScale(interactionSource, pressedScale = 0.99f) else Modifier)
            .livelyCardSurface(shape = stripShape, borderWidth = 1.dp)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = LocalIndication.current,
                        onClick = onClick
                    )
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 12.dp, vertical = 7.dp)
            .testTag("card_details_strip_${card.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            Text(
                text = "$maskedLastFour  •  BALANCE",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.5.sp,
                    letterSpacing = 0.55.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            FinancialAnimatedText(
                text = if (hideBalances) {
                    GlobalCurrencyFormatter.maskedAmount(card.currency)
                } else {
                    CardWiseEngine.formatMoney(card.currentBalance, card.currency)
                },
                style = MaterialTheme.typography.titleMedium.asFinancialAmount(fontSize = 17.5.sp),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = "DUE $compactDue",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.5.sp,
                    letterSpacing = 0.5.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false
            )
            FooterStatusPill(
                label = statusLabel,
                color = statusColor,
                isDark = style.isDark
            )
        }
    }
}

@Composable
private fun FooterStatusPill(
    label: String,
    color: Color,
    isDark: Boolean
) {
    val pillShape = RoundedCornerShape(100.dp)
    Row(
        modifier = Modifier
            .clip(pillShape)
            .background(color.copy(alpha = if (isDark) 0.20f else 0.14f))
            .border(
                width = 0.9.dp,
                color = color.copy(alpha = if (isDark) 0.48f else 0.34f),
                shape = pillShape
            )
            .padding(horizontal = 8.dp, vertical = 2.5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.sp,
                letterSpacing = 0.3.sp,
                fontWeight = FontWeight.Bold
            ),
            color = color,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private val CompactDueDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.US)

private fun formatCompactDueDate(rawDate: String): String {
    if (rawDate.isBlank()) return "—"
    return runCatching {
        LocalDate.parse(rawDate).format(CompactDueDateFormatter).uppercase(Locale.US)
    }.getOrDefault(rawDate.uppercase(Locale.US))
}

@Composable
private fun EmvChipArtwork(isPlatinumTone: Boolean) {
    Canvas(modifier = Modifier.size(width = 38.dp, height = 27.dp)) {
        val corner = CornerRadius(5.5.dp.toPx(), 5.5.dp.toPx())
        drawRoundRect(
            color = Color.Black.copy(alpha = if (isPlatinumTone) 0.14f else 0.30f),
            topLeft = Offset(0f, 1.5.dp.toPx()),
            size = Size(size.width, size.height - 1.dp.toPx()),
            cornerRadius = corner
        )
        val chipSize = Size(size.width, size.height - 1.5.dp.toPx())
        val chipColors = if (isPlatinumTone) {
            listOf(Color(0xFFF8FAFC), Color(0xFFCBD5E1), Color(0xFF94A3B8), Color(0xFFE2E8F0))
        } else {
            listOf(Color(0xFFFDE68A), Color(0xFFE5BA4D), Color(0xFFB4821A), Color(0xFFF4D372))
        }
        val lineColor = if (isPlatinumTone) Color(0xFF475569) else Color(0xFF6B4D0F)
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = chipColors,
                start = Offset(0f, 0f),
                end = Offset(chipSize.width, chipSize.height)
            ),
            cornerRadius = corner,
            size = chipSize
        )
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.White.copy(alpha = 0.40f), Color.Transparent)
            ),
            cornerRadius = corner,
            size = Size(chipSize.width, chipSize.height * 0.48f)
        )
        drawRoundRect(
            color = lineColor.copy(alpha = 0.62f),
            cornerRadius = corner,
            size = chipSize,
            style = Stroke(width = 0.9.dp.toPx())
        )
        drawLine(lineColor.copy(alpha = 0.72f), Offset(0f, chipSize.height * 0.50f), Offset(chipSize.width, chipSize.height * 0.50f), strokeWidth = 1.dp.toPx())
        drawLine(lineColor.copy(alpha = 0.72f), Offset(chipSize.width * 0.34f, 0f), Offset(chipSize.width * 0.34f, chipSize.height), strokeWidth = 1.dp.toPx())
        drawLine(lineColor.copy(alpha = 0.72f), Offset(chipSize.width * 0.66f, 0f), Offset(chipSize.width * 0.66f, chipSize.height), strokeWidth = 1.dp.toPx())
        drawRoundRect(
            color = lineColor.copy(alpha = 0.72f),
            topLeft = Offset(chipSize.width * 0.24f, chipSize.height * 0.24f),
            size = Size(chipSize.width * 0.52f, chipSize.height * 0.52f),
            cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx()),
            style = Stroke(width = 0.9.dp.toPx())
        )
    }
}

@Composable
private fun ContactlessWavesIcon(tint: Color) {
    Canvas(modifier = Modifier.size(16.dp)) {
        val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
        drawArc(
            color = tint,
            startAngle = -42f,
            sweepAngle = 84f,
            useCenter = false,
            topLeft = Offset(-size.width * 0.2f, size.height * 0.28f),
            size = Size(size.width * 0.6f, size.height * 0.44f),
            style = stroke
        )
        drawArc(
            color = tint,
            startAngle = -45f,
            sweepAngle = 90f,
            useCenter = false,
            topLeft = Offset(-size.width * 0.35f, size.height * 0.14f),
            size = Size(size.width * 0.95f, size.height * 0.72f),
            style = stroke
        )
        drawArc(
            color = tint,
            startAngle = -48f,
            sweepAngle = 96f,
            useCenter = false,
            topLeft = Offset(-size.width * 0.5f, 0f),
            size = Size(size.width * 1.3f, size.height),
            style = stroke
        )
    }
}

@Composable
private fun NetworkBrandMark(
    network: String,
    onLightSurface: Boolean
) {
    when (network.uppercase()) {
        "MASTERCARD" -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            ) {
                Canvas(modifier = Modifier.size(width = 28.dp, height = 18.dp)) {
                    val r = size.height * 0.48f
                    drawCircle(
                        color = Color(0xFFEB001B),
                        radius = r,
                        center = Offset(size.width * 0.34f, size.height * 0.5f)
                    )
                    drawCircle(
                        color = Color(0xFFF79E1B).copy(alpha = 0.90f),
                        radius = r,
                        center = Offset(size.width * 0.66f, size.height * 0.5f)
                    )
                }
                Text(
                    text = "mastercard",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (onLightSurface) Color(0xFF0F172A) else Color.White
                )
            }
        }
        "AMEX" -> {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color(0xFF006FCF))
                    .border(0.8.dp, Color.White.copy(alpha = 0.72f), RoundedCornerShape(5.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "AMEX",
                    fontSize = 10.5.sp,
                    letterSpacing = 0.9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
            }
        }
        "DISCOVER" -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = "DISC",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (onLightSurface) Color(0xFF0F172A) else Color.White
                )
                Canvas(modifier = Modifier.size(9.dp)) {
                    drawCircle(color = Color(0xFFF97316))
                }
                Text(
                    text = "VER",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (onLightSurface) Color(0xFF0F172A) else Color.White
                )
            }
        }
        "RUPAY" -> {
            Surface(color = Color(0xFF1D4ED8), shape = RoundedCornerShape(6.dp)) {
                Text(
                    text = "RuPay",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontStyle = FontStyle.Italic,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
        "JCB" -> {
            Surface(color = Color(0xFF0F766E), shape = RoundedCornerShape(6.dp)) {
                Text(
                    text = "JCB",
                    fontSize = 11.sp,
                    letterSpacing = 0.8.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
        "UNIONPAY" -> {
            Surface(color = Color(0xFFB91C1C), shape = RoundedCornerShape(6.dp)) {
                Text(
                    text = "UnionPay",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                )
            }
        }
        "DINERS" -> {
            Text(
                text = "DINERS",
                fontSize = 10.sp,
                letterSpacing = 0.7.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (onLightSurface) Color(0xFF0F172A) else Color.White
            )
        }
        else -> {
            Text(
                text = "VISA",
                fontSize = 15.sp,
                letterSpacing = 0.8.sp,
                fontWeight = FontWeight.ExtraBold,
                fontStyle = FontStyle.Italic,
                color = if (onLightSurface) Color(0xFF1A1F71) else Color.White
            )
        }
    }
}
