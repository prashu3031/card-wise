package com.example.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.example.domain.CardArtworkSpec
import com.example.domain.CardFinishStyle
import com.example.domain.CardPatternStyle
import com.example.domain.CardProductCatalog
import com.example.domain.CardProductSpec
import com.example.domain.CardWiseEngine
import com.example.domain.CountryCurrencyCatalog
import com.example.model.CreditCard
import com.example.ui.theme.CardWiseMotion
import com.example.ui.theme.FinancialAnimatedText
import com.example.ui.theme.LocalCardWiseVisualStyle
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.asFinancialAmount
import com.example.ui.theme.pressableGlassScale
import com.example.ui.theme.rememberPrefersReducedMotion
import kotlin.math.roundToInt

/**
 * Bespoke, issuer-authentic physical credit card artwork renderer.
 * Never renders arbitrary scraped web URLs. Supports optional user-picked local background images
 * stored privately inside app storage, or renders crisp metallic/satin vector card artwork.
 */
@Composable
fun VerifiedCardArtwork(
    card: CreditCard,
    spec: CardProductSpec? = remember(card.bankName, card.cardName, card.rewardProgram, card.productId) {
        if (card.productId.isNotBlank()) CardProductCatalog.getById(card.productId) else CardProductCatalog.findMatch(card)
    },
    showBalancesOnFace: Boolean = true,
    isSelected: Boolean = false,
    walletAspectMode: Boolean = false,
    specularShiftFraction: Float = 0f,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val artwork: CardArtworkSpec = remember(card, spec) {
        spec?.artwork ?: CardProductCatalog.resolveArtwork(card)
    }

    val customPhotoFile = remember(card.cardImageUrl, card.localBackgroundFile) {
        val candidate = card.localBackgroundFile.takeIf { it.isNotBlank() } ?: card.cardImageUrl
        CardCustomizationStore.resolveBackgroundFile(context, candidate)
    }
    val hasCustomPhoto = customPhotoFile != null

    val primaryColor = parseCardColor(artwork.primaryHex)
    val secondaryColor = parseCardColor(artwork.secondaryHex)
    val accentColor = parseCardColor(artwork.accentHex)

    // Custom photo always uses dark protective overlay & bright white ink for legibility
    val useDarkText = !hasCustomPhoto && artwork.isLightSurface
    val primaryInk = if (useDarkText) Color(0xFF0F172A) else Color.White
    val subtleInk = if (useDarkText) Color(0xFF334155) else Color.White.copy(alpha = 0.80f)
    val cardShape = RoundedCornerShape(22.dp)
    val selectionBorderColor = MaterialTheme.colorScheme.primary

    val visualStyle = LocalCardWiseVisualStyle.current
    val isAppleGlass = visualStyle.isAppleLiquidGlass
    val reducedMotion = rememberPrefersReducedMotion()
    val interactionSource = remember { MutableInteractionSource() }
    val sizedModifier = if (walletAspectMode) {
        modifier.aspectRatio(1.586f)
    } else {
        modifier
    }

    val targetShadowElevation = when {
        isAppleGlass && isSelected -> 28.dp
        isAppleGlass -> 14.dp
        isSelected -> 20.dp
        else -> 9.dp
    }
    val animatedShadowElevation by animateDpAsState(
        targetValue = targetShadowElevation,
        animationSpec = if (reducedMotion) snap() else CardWiseMotion.CardDpSpring,
        label = "card_shadow_elevation"
    )
    val animatedBorderWidth by animateDpAsState(
        targetValue = if (isSelected) {
            if (isAppleGlass) 2.2.dp else 2.dp
        } else {
            if (isAppleGlass) 1.25.dp else 1.dp
        },
        animationSpec = if (reducedMotion) snap() else CardWiseMotion.CardDpSpring,
        label = "card_border_width"
    )

    val baseModifier = sizedModifier
        .then(if (onClick != null) Modifier.pressableGlassScale(interactionSource, pressedScale = 0.982f) else Modifier)
        .shadow(
            elevation = animatedShadowElevation,
            shape = cardShape,
            ambientColor = if (isSelected) selectionBorderColor.copy(alpha = 0.44f) else Color.Black.copy(alpha = 0.34f),
            spotColor = if (isSelected) selectionBorderColor.copy(alpha = 0.52f) else primaryColor.copy(alpha = 0.46f)
        )
        .clip(cardShape)
        .background(
            Brush.linearGradient(
                colors = listOf(primaryColor, secondaryColor, primaryColor.copy(alpha = 0.94f)),
                start = Offset(0f, 0f),
                end = Offset(860f, 540f)
            )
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

    Box(modifier = baseModifier) {
        if (hasCustomPhoto) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(customPhotoFile)
                    .crossfade(true)
                    .build(),
                contentDescription = "${card.bankName} ${card.cardName} custom card background",
                contentScale = ContentScale.Crop,
                alpha = 0.58f,
                modifier = Modifier
                    .matchParentSize()
                    .testTag("card_image_${card.id}")
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.34f),
                                Color.Black.copy(alpha = 0.48f),
                                Color.Black.copy(alpha = 0.76f)
                            )
                        )
                    )
            )
        } else {
            // Signature issuer vector texture + metallic foil highlight
            Canvas(modifier = Modifier.matchParentSize()) {
                drawCardFinishOverlay(artwork.finish, accentColor)
                drawCardPattern(artwork.pattern, accentColor, useDarkText)
            }
        }

        // Subtle reflective 3D glass sheen + dynamic angle sweep (never washes out issuer branding)
        val sheenShiftPx = specularShiftFraction.coerceIn(-1.2f, 1.2f) * 260f
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = when {
                                isAppleGlass && useDarkText -> 0.34f
                                isAppleGlass -> 0.22f
                                useDarkText -> 0.20f
                                else -> 0.14f
                            }),
                            Color.Transparent,
                            Color.White.copy(alpha = if (isAppleGlass) 0.16f else if (isSelected) 0.10f else 0.04f),
                            Color.Black.copy(alpha = if (useDarkText) 0.04f else 0.12f)
                        ),
                        start = Offset(sheenShiftPx, 0f),
                        end = Offset(820f + sheenShiftPx, 560f)
                    )
                )
        )

        // Specular glass edge highlight & precision hairline bevel (plus subtle selection ring when active)
        Box(
            modifier = Modifier
                .matchParentSize()
                .then(
                    if (isSelected) {
                        Modifier.border(
                            width = animatedBorderWidth,
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.92f),
                                    selectionBorderColor,
                                    accentColor.copy(alpha = 0.80f),
                                    Color.White.copy(alpha = 0.68f)
                                )
                            ),
                            shape = cardShape
                        )
                    } else {
                        Modifier.border(
                            width = animatedBorderWidth,
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = if (useDarkText || isAppleGlass) 0.72f else 0.42f),
                                    Color.White.copy(alpha = 0.14f),
                                    accentColor.copy(alpha = 0.34f)
                                )
                            ),
                            shape = cardShape
                        )
                    }
                )
        )

        Column(
            modifier = if (walletAspectMode) {
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 16.dp)
            } else {
                Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
            },
            verticalArrangement = if (walletAspectMode) {
                Arrangement.SpaceBetween
            } else {
                Arrangement.spacedBy(if (showBalancesOnFace) 12.dp else 16.dp)
            }
        ) {
            // Top Row: Issuer + Product Name + Tier / Network Mark
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = (spec?.issuer ?: card.bankName).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        letterSpacing = 1.1.sp,
                        fontWeight = FontWeight.Bold,
                        color = subtleInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = spec?.productName ?: card.cardName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = primaryInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!showBalancesOnFace && artwork.tierLabel.isNotBlank()) {
                        Text(
                            text = artwork.tierLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = subtleInk,
                            maxLines = 1
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val countryBadge = CountryCurrencyCatalog.findCountry(card.countryCode).badgeText
                    val currCode = CountryCurrencyCatalog.normalizeCurrencyCode(card.currency)
                    Surface(
                        color = if (useDarkText) Color(0xFF0F172A).copy(alpha = 0.08f) else Color.White.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(7.dp)
                    ) {
                        Text(
                            text = "$countryBadge • $currCode",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryInk,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    if (card.dataSource == "DEMO") {
                        Surface(
                            color = Color.Black.copy(alpha = 0.42f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "DEMO",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFCD34D),
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    NetworkBrandMark(
                        network = spec?.network ?: card.network,
                        onLightSurface = useDarkText
                    )
                }
            }

            // Middle Row: EMV Chip + Contactless NFC + Masked Last 4 Digits
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    EmvChipArtwork(isPlatinumTone = artwork.finish == CardFinishStyle.PLATINUM_SILVER || artwork.finish == CardFinishStyle.BRUSHED_TITANIUM)
                    ContactlessWavesIcon(tint = primaryInk.copy(alpha = 0.80f))
                }
                Text(
                    text = "••••  ••••  ••••  ${card.lastFourDigits.ifBlank { "0000" }}",
                    fontFamily = MonoFontFamily,
                    fontSize = 14.sp,
                    letterSpacing = 0.8.sp,
                    fontWeight = FontWeight.Medium,
                    color = primaryInk.copy(alpha = 0.94f),
                    maxLines = 1,
                    softWrap = false
                )
            }

            if (showBalancesOnFace) {
                // Bottom Metrics (used on Home carousel & Cards horizontal wallet)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        Text(
                            text = "OUTSTANDING BALANCE",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 11.sp,
                            letterSpacing = 0.6.sp,
                            color = subtleInk
                        )
                        FinancialAnimatedText(
                            text = CardWiseEngine.formatMoney(card.currentBalance, card.currency),
                            style = MaterialTheme.typography.titleLarge.asFinancialAmount(
                                fontSize = if (walletAspectMode) 19.sp else 20.sp
                            ),
                            color = primaryInk
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "DUE ${card.paymentDueDate.ifBlank { "—" }}",
                            style = MaterialTheme.typography.labelSmall,
                            color = subtleInk
                        )
                        Spacer(Modifier.height(3.dp))
                        StatusPill(
                            label = card.paymentStatus.replace("_", " "),
                            color = paymentStatusColor(card.paymentStatus)
                        )
                    }
                }

                if (!walletAspectMode) {
                    val utilFraction = (card.utilizationPercent / 100.0).toFloat().coerceIn(0f, 1f)
                    val animatedUtilFraction by animateFloatAsState(
                        targetValue = utilFraction,
                        animationSpec = tween(
                            durationMillis = CardWiseMotion.duration(CardWiseMotion.ChartMs, reducedMotion),
                            easing = CardWiseMotion.GentleDecelEasing
                        ),
                        label = "card_face_util_progress"
                    )
                    val roundedUtil = card.utilizationPercent.coerceIn(0.0, 100.0).roundToInt()
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Limit ${CardWiseEngine.formatMoney(card.creditLimit, card.currency)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = subtleInk
                            )
                            Text(
                                text = "$roundedUtil% used",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = when {
                                    card.utilizationPercent > 30.0 -> if (useDarkText) Color(0xFFB45309) else Color(0xFFFDE68A)
                                    else -> if (useDarkText) Color(0xFF047857) else Color(0xFFA7F3D0)
                                }
                            )
                        }
                        LinearProgressIndicator(
                            progress = { animatedUtilFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = if (card.utilizationPercent > 30.0) Color(0xFFF59E0B) else Color(0xFF10B981),
                            trackColor = primaryInk.copy(alpha = 0.20f)
                        )
                    }
                }
            } else {
                // Clean Luxury Hero Footer on Card Detail Sheet
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "CARDHOLDER",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 11.sp,
                            letterSpacing = 0.9.sp,
                            color = subtleInk
                        )
                        Text(
                            text = card.cardholderName.ifBlank { "Primary Member" }.uppercase(),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = primaryInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (spec != null) {
                        Surface(
                            color = primaryInk.copy(alpha = if (useDarkText) 0.10f else 0.16f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = spec.rewardProgram,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = primaryInk,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmvChipArtwork(isPlatinumTone: Boolean) {
    Canvas(modifier = Modifier.size(width = 38.dp, height = 27.dp)) {
        val chipColors = if (isPlatinumTone) {
            listOf(Color(0xFFF1F5F9), Color(0xFFCBD5E1), Color(0xFF94A3B8))
        } else {
            listOf(Color(0xFFFCE694), Color(0xFFD9AA3D), Color(0xFFB0801B))
        }
        val lineColor = if (isPlatinumTone) Color(0xFF64748B) else Color(0xFF785712)
        drawRoundRect(
            brush = Brush.linearGradient(chipColors),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
            size = size
        )
        drawRoundRect(
            color = lineColor.copy(alpha = 0.55f),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
            size = size,
            style = Stroke(width = 1.dp.toPx())
        )
        drawLine(lineColor, Offset(0f, size.height * 0.50f), Offset(size.width, size.height * 0.50f), strokeWidth = 1.2.dp.toPx())
        drawLine(lineColor, Offset(size.width * 0.36f, 0f), Offset(size.width * 0.36f, size.height), strokeWidth = 1.2.dp.toPx())
        drawLine(lineColor, Offset(size.width * 0.66f, 0f), Offset(size.width * 0.66f, size.height), strokeWidth = 1.2.dp.toPx())
        drawRoundRect(
            color = lineColor.copy(alpha = 0.65f),
            topLeft = Offset(size.width * 0.24f, size.height * 0.24f),
            size = Size(size.width * 0.52f, size.height * 0.52f),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
            style = Stroke(width = 1.dp.toPx())
        )
    }
}

@Composable
private fun ContactlessWavesIcon(tint: Color) {
    Canvas(modifier = Modifier.size(18.dp)) {
        val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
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
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (onLightSurface) Color(0xFF0F172A).copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.28f))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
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
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF006FCF))
                    .border(1.dp, Color.White.copy(alpha = 0.75f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "AMEX",
                    fontSize = 11.sp,
                    letterSpacing = 0.8.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
            }
        }
        "DISCOVER" -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (onLightSurface) Color(0xFF0F172A).copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.30f))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "DISC",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (onLightSurface) Color(0xFF0F172A) else Color.White
                )
                Canvas(modifier = Modifier.size(10.dp)) {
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
            Surface(
                color = Color(0xFF1D4ED8),
                shape = RoundedCornerShape(7.dp)
            ) {
                Text(
                    text = "RuPay",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontStyle = FontStyle.Italic,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                )
            }
        }
        "JCB" -> {
            Surface(
                color = Color(0xFF0F766E),
                shape = RoundedCornerShape(7.dp)
            ) {
                Text(
                    text = "JCB",
                    fontSize = 11.sp,
                    letterSpacing = 0.8.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                )
            }
        }
        "UNIONPAY" -> {
            Surface(
                color = Color(0xFFB91C1C),
                shape = RoundedCornerShape(7.dp)
            ) {
                Text(
                    text = "UnionPay",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
        "DINERS" -> {
            Surface(
                color = if (onLightSurface) Color(0xFF0F172A).copy(alpha = 0.08f) else Color.White.copy(alpha = 0.16f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = "DINERS",
                    fontSize = 10.sp,
                    letterSpacing = 0.7.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = primaryNetworkColor(onLightSurface),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
        else -> {
            Surface(
                color = if (onLightSurface) Color(0xFF0F172A).copy(alpha = 0.08f) else Color.White.copy(alpha = 0.16f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = "VISA",
                    fontSize = 13.sp,
                    letterSpacing = 1.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontStyle = FontStyle.Italic,
                    color = if (onLightSurface) Color(0xFF1A1F71) else Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                )
            }
        }
    }
}

private fun primaryNetworkColor(onLightSurface: Boolean): Color =
    if (onLightSurface) Color(0xFF0F172A) else Color.White

private fun DrawScope.drawCardFinishOverlay(finish: CardFinishStyle, accent: Color) {
    when (finish) {
        CardFinishStyle.BRUSHED_TITANIUM, CardFinishStyle.PLATINUM_SILVER -> {
            val bands = 14
            for (i in 0 until bands) {
                val y = (size.height / bands) * i
                drawLine(
                    color = Color.White.copy(alpha = if (i % 2 == 0) 0.06f else 0.02f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y + size.height * 0.08f),
                    strokeWidth = 2.dp.toPx()
                )
            }
        }
        CardFinishStyle.GOLD_FOIL -> {
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.28f),
                        Color.Transparent,
                        accent.copy(alpha = 0.18f),
                        Color.White.copy(alpha = 0.16f)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, size.height)
                )
            )
        }
        CardFinishStyle.METALLIC_SAPPHIRE, CardFinishStyle.DEEP_TEAL -> {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.18f),
                    radius = size.width * 0.55f
                ),
                radius = size.width * 0.55f,
                center = Offset(size.width * 0.85f, size.height * 0.18f)
            )
        }
        else -> {
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(Color.White.copy(alpha = 0.12f), Color.Transparent, Color.White.copy(alpha = 0.05f)),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, size.height)
                )
            )
        }
    }
}

private fun DrawScope.drawCardPattern(
    pattern: CardPatternStyle,
    accent: Color,
    useDarkText: Boolean
) {
    val lineTint = (if (useDarkText) Color(0xFF0F172A) else accent).copy(alpha = 0.14f)
    when (pattern) {
        CardPatternStyle.CONCENTRIC_ARCS -> {
            val center = Offset(size.width * 0.88f, size.height * 0.88f)
            listOf(0.28f, 0.44f, 0.60f, 0.76f).forEach { mult ->
                drawCircle(
                    color = lineTint,
                    radius = size.width * mult,
                    center = center,
                    style = Stroke(width = 1.2.dp.toPx())
                )
            }
        }
        CardPatternStyle.DIAGONAL_WEAVE -> {
            val step = 26.dp.toPx()
            var x = -size.height
            while (x < size.width + size.height) {
                drawLine(
                    color = lineTint,
                    start = Offset(x, 0f),
                    end = Offset(x + size.height * 0.75f, size.height),
                    strokeWidth = 1.dp.toPx()
                )
                x += step
            }
        }
        CardPatternStyle.PRISM_SHARD -> {
            val path = Path().apply {
                moveTo(size.width * 0.45f, 0f)
                lineTo(size.width, 0f)
                lineTo(size.width, size.height * 0.72f)
                lineTo(size.width * 0.62f, size.height * 0.42f)
                close()
            }
            drawPath(path = path, color = lineTint.copy(alpha = 0.16f))
            val path2 = Path().apply {
                moveTo(size.width * 0.72f, 0f)
                lineTo(size.width, size.height * 0.36f)
                lineTo(size.width * 0.56f, size.height)
                lineTo(size.width * 0.42f, size.height)
                close()
            }
            drawPath(path = path2, color = lineTint.copy(alpha = 0.10f))
        }
        CardPatternStyle.MICRO_GRID -> {
            val step = 22.dp.toPx()
            var gx = 0f
            while (gx <= size.width) {
                var gy = 0f
                while (gy <= size.height) {
                    drawCircle(
                        color = lineTint.copy(alpha = 0.20f),
                        radius = 1.1.dp.toPx(),
                        center = Offset(gx, gy)
                    )
                    gy += step
                }
                gx += step
            }
        }
        CardPatternStyle.MINIMAL_HAIRLINE -> {
            drawLine(
                color = lineTint.copy(alpha = 0.24f),
                start = Offset(0f, size.height * 0.26f),
                end = Offset(size.width, size.height * 0.26f),
                strokeWidth = 0.8.dp.toPx()
            )
        }
    }
}
