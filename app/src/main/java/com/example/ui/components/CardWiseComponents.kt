package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocalGroceryStore
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlin.math.abs
import kotlin.math.roundToInt
import com.example.R
import com.example.ai.CardWebMetadataService
import com.example.domain.CardWiseEngine
import com.example.model.CreditCard
import androidx.compose.animation.core.snap
import com.example.ui.theme.CardWiseMotion
import com.example.ui.theme.CardWiseThemeOption
import com.example.ui.theme.FinancialAnimatedText
import com.example.ui.theme.GlassMaterialTier
import com.example.ui.theme.GlassWidgetPalette
import com.example.ui.theme.LocalCardWiseVisualStyle
import com.example.ui.theme.StaggeredSectionEntrance
import com.example.ui.theme.StatusDueSoon
import com.example.ui.theme.StatusOverdue
import com.example.ui.theme.StatusPaid
import com.example.ui.theme.StatusPartial
import com.example.ui.theme.StatusPending
import com.example.ui.theme.appleLiquidGlassOptics
import com.example.ui.theme.asFinancialAmount
import com.example.ui.theme.livelyCardSurface
import com.example.ui.theme.livelyInnerGlassSurface
import com.example.ui.theme.livelyTintedGlassSurface
import com.example.ui.theme.pressableGlassScale
import com.example.ui.theme.rememberPrefersReducedMotion

fun parseCardColor(hex: String): Color {
    return try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (_: Exception) {
        Color(0xFF1E3A5F)
    }
}

fun paymentStatusColor(status: String): Color = when (status.uppercase()) {
    "PAID", "ACTIVE", "VERIFIED", "COMPLETED" -> StatusPaid
    "DUE_SOON", "DUE SOON", "EXPIRING", "WARNING" -> StatusDueSoon
    "OVERDUE", "EXPIRED", "PRICE HIKE", "ALERT" -> StatusOverdue
    "PARTIALLY_PAID", "PARTIALLY PAID" -> StatusPartial
    "INACTIVE", "OFF", "DISABLED" -> Color(0xFF64748B)
    else -> StatusPending
}

data class CategoryBadgeSpec(
    val lightBg: Color,
    val darkTint: Color,
    val lightTint: Color,
    val icon: ImageVector
)

fun resolveCategoryBadgeSpec(
    category: String,
    merchant: String = ""
): CategoryBadgeSpec {
    val normCat = com.example.model.CardCategories.normalize(category)
    val upperMerch = merchant.uppercase()
    return when {
        upperMerch.contains("UBER") || upperMerch.contains("LYFT") || normCat == "TRANSPORTATION" ->
            CategoryBadgeSpec(Color(0xFFD6EBFF), Color(0xFF60A5FA), Color(0xFF1D4ED8), Icons.Default.DirectionsCar)
        normCat == "RESTAURANTS_DINING" || upperMerch.contains("COFFEE") || upperMerch.contains("STARBUCKS") ->
            CategoryBadgeSpec(Color(0xFFFFDEC9), Color(0xFFFB923C), Color(0xFFEA580C), Icons.Default.LocalCafe)
        normCat == "GROCERIES" ->
            CategoryBadgeSpec(Color(0xFFD4F8D2), Color(0xFF34D399), Color(0xFF15803D), Icons.Default.LocalGroceryStore)
        normCat in setOf("TRAVEL", "HOTELS_ACCOMMODATION", "AIRLINES") ->
            CategoryBadgeSpec(Color(0xFFD9E8FF), Color(0xFF38BDF8), Color(0xFF2563EB), Icons.Default.Flight)
        normCat in setOf("FUEL_GAS", "AUTOMOTIVE") ->
            CategoryBadgeSpec(Color(0xFFFEF0C7), Color(0xFFFBBF24), Color(0xFFD97706), Icons.Default.LocalGasStation)
        normCat in setOf("SHOPPING", "ELECTRONICS", "CLOTHING_FASHION", "HOME_FURNITURE", "PERSONAL_CARE") ->
            CategoryBadgeSpec(Color(0xFFFBE2F4), Color(0xFFF472B6), Color(0xFFDB2777), Icons.Default.ShoppingBag)
        normCat in setOf("SUBSCRIPTIONS", "FITNESS_GYM") ->
            CategoryBadgeSpec(Color(0xFFE9E0FF), Color(0xFFA78BFA), Color(0xFF7C3AED), Icons.Default.Autorenew)
        normCat in setOf("ENTERTAINMENT", "MOVIES_EVENTS") ->
            CategoryBadgeSpec(Color(0xFFFFE4E6), Color(0xFFFB7185), Color(0xFFE11D48), Icons.Default.Movie)
        normCat in setOf("UTILITIES", "INTERNET_MOBILE") ->
            CategoryBadgeSpec(Color(0xFFCCFBF1), Color(0xFF2DD4BF), Color(0xFF0F766E), Icons.Default.Bolt)
        normCat in setOf("HEALTHCARE_MEDICAL", "PHARMACY") ->
            CategoryBadgeSpec(Color(0xFFFEE2E2), Color(0xFFF87171), Color(0xFFDC2626), Icons.Default.MedicalServices)
        normCat in setOf("INSURANCE", "GOVERNMENT_TAXES", "PROFESSIONAL_SERVICES", "EDUCATION") ->
            CategoryBadgeSpec(Color(0xFFE0E7FF), Color(0xFF818CF8), Color(0xFF4338CA), Icons.Default.Shield)
        else ->
            CategoryBadgeSpec(Color(0xFFE2E8F0), Color(0xFF94A3B8), Color(0xFF334155), Icons.Default.Receipt)
    }
}

fun resolveCategoryAccentColor(
    category: String,
    isDark: Boolean,
    merchant: String = ""
): Color {
    val spec = resolveCategoryBadgeSpec(category, merchant)
    return if (isDark) spec.darkTint else spec.lightTint
}

@Composable
fun CategoryIconBadge(
    category: String,
    merchant: String = "",
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val isDark = LocalCardWiseVisualStyle.current.isDark
    val (lightBg, darkTint, lightTint, icon) = resolveCategoryBadgeSpec(category, merchant)

    val style = LocalCardWiseVisualStyle.current
    val resolvedTint = if (isDark) darkTint else lightTint
    val resolvedBg = if (isDark) darkTint.copy(alpha = 0.16f) else lightBg.copy(alpha = 0.85f)
    val badgeShape = RoundedCornerShape(13.dp)

    val badgeModifier = if (style.isAppleLiquidGlass) {
        modifier.livelyInnerGlassSurface(
            shape = badgeShape,
            tintColor = if (isDark) darkTint.copy(alpha = 0.22f) else lightBg.copy(alpha = 0.56f),
            accentColor = resolvedTint,
            tier = GlassMaterialTier.CLEAR_GLASS
        )
    } else {
        modifier
            .size(size)
            .clip(badgeShape)
            .background(resolvedBg)
            .border(1.dp, resolvedTint.copy(alpha = if (isDark) 0.28f else 0.18f), badgeShape)
    }

    Box(
        modifier = badgeModifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = category,
            tint = resolvedTint,
            modifier = Modifier.size(size * 0.50f)
        )
    }
}

@Composable
fun ThemeOptionCard(
    option: CardWiseThemeOption,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerBg = if (selected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerLowest
    }
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(containerBg)
            .border(if (selected) 2.dp else 1.dp, borderColor, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("theme_option_${option.key.lowercase()}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Mini 3-dot swatch preview
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.linearGradient(
                        listOf(option.swatchPrimary, option.swatchSecondary, option.swatchTertiary)
                    )
                )
                .border(1.2.dp, Color.White.copy(alpha = 0.82f), RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (option == CardWiseThemeOption.LIQUID_GLASS) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .shadow(4.dp, CircleShape)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(Color.White.copy(alpha = 0.80f), Color(0x887DD3FC))
                            )
                        )
                        .border(1.2.dp, Color.White, CircleShape)
                        .appleLiquidGlassOptics(
                            shape = CircleShape,
                            accent = Color(0xFF0284C7),
                            isInnerLayer = true,
                            tier = GlassMaterialTier.CLEAR_GLASS
                        )
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = option.label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = option.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (selected) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = "${option.label} selected",
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
fun DemoModeBanner(
    isDemoMode: Boolean,
    onSwitchMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!isDemoMode) return
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.Science,
                    contentDescription = "Demo mode active",
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "DEMO PORTFOLIO ACTIVE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                    Text(
                        text = "Sample cards & balances — isolated from your live account.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                    )
                }
            }
            TextButton(
                onClick = onSwitchMode,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("switch_to_live_button")
            ) {
                Text(
                    text = "My Account",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
        }
    }
}

@Composable
fun DigitalCreditCardVisual(
    card: CreditCard,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    VerifiedCardArtwork(
        card = card,
        showBalancesOnFace = true,
        onClick = onClick,
        modifier = modifier
    )
}

@Composable
fun StatusPill(
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
    showDot: Boolean = true
) {
    val style = LocalCardWiseVisualStyle.current
    val pillShape = RoundedCornerShape(10.dp)
    Surface(
        modifier = modifier
            .widthIn(min = 52.dp)
            .then(
                if (style.isAppleLiquidGlass) {
                    Modifier.border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            listOf(
                                Color.White.copy(alpha = if (style.isDark) 0.28f else 0.92f),
                                color.copy(alpha = 0.35f)
                            )
                        ),
                        shape = pillShape
                    )
                } else {
                    Modifier.border(
                        width = 0.8.dp,
                        color = color.copy(alpha = if (style.isDark) 0.32f else 0.22f),
                        shape = pillShape
                    )
                }
            ),
        shape = pillShape,
        color = color.copy(alpha = if (style.isAppleLiquidGlass) 0.14f else 0.16f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
        ) {
            if (showDot) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(color)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = color,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun CardWiseStatusBadge(
    label: String,
    modifier: Modifier = Modifier,
    color: Color = paymentStatusColor(label),
    showDot: Boolean = true
) {
    StatusPill(
        label = label,
        color = color,
        modifier = modifier,
        showDot = showDot
    )
}

@Composable
fun CardWiseFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    badgeCount: Int = 0,
    compact: Boolean = false,
    chipHeight: Dp? = null,
    horizontalPadding: Dp? = null,
    minVisualWidth: Dp? = null,
    useGradientGlass: Boolean = false
) {
    val style = LocalCardWiseVisualStyle.current
    val resolvedHeight = chipHeight ?: if (compact) 34.dp else null
    val resolvedHPad = horizontalPadding ?: if (compact) 8.dp else 14.dp
    val isSlimChip = resolvedHeight != null && resolvedHeight <= 36.dp
    val pillShape = RoundedCornerShape(
        when {
            isSlimChip -> 11.dp
            useGradientGlass -> 14.dp
            compact -> 11.dp
            else -> 14.dp
        }
    )

    val defaultBg = when {
        useGradientGlass && style.isDark -> Color(0x991E293B)
        useGradientGlass -> Color.White.copy(alpha = 0.68f)
        style.isLiquidGlass && style.isDark -> Color(0xBF1E2633)
        style.isLiquidGlass -> Color.White.copy(alpha = 0.68f)
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
    }
    val defaultBorder = when {
        useGradientGlass && style.isDark -> Color.White.copy(alpha = 0.18f)
        useGradientGlass -> Color.White.copy(alpha = 0.88f)
        style.isLiquidGlass && style.isDark -> Color.White.copy(alpha = 0.16f)
        style.isLiquidGlass -> Color.White.copy(alpha = 0.82f)
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.60f)
    }
    val selectedGradient = if (style.isDark) {
        Brush.linearGradient(listOf(Color(0xFF3B82F6), Color(0xFF0284C7)))
    } else {
        Brush.linearGradient(listOf(Color(0xFF2563EB), Color(0xFF0EA5E9)))
    }
    val bgColor = if (selected) MaterialTheme.colorScheme.primaryContainer else defaultBg
    val borderColor = when {
        useGradientGlass && selected -> Color.White.copy(alpha = if (style.isDark) 0.36f else 0.56f)
        selected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
        else -> defaultBorder
    }
    val inkColor = when {
        useGradientGlass && selected -> Color.White
        selected -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }
    val iconTint = when {
        useGradientGlass && selected -> Color.White
        selected -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.primary
    }

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .wrapContentWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        val baseSizeMod = Modifier
            .then(if (resolvedHeight != null) Modifier.height(resolvedHeight) else Modifier)
            .then(if (minVisualWidth != null) Modifier.widthIn(min = minVisualWidth) else Modifier)
        val pillSurfaceMod = when {
            useGradientGlass && selected -> {
                baseSizeMod
                    .shadow(
                        elevation = if (isSlimChip) 4.dp else 6.dp,
                        shape = pillShape,
                        ambientColor = Color(0xFF2563EB).copy(alpha = 0.24f),
                        spotColor = Color(0xFF0EA5E9).copy(alpha = 0.34f)
                    )
                    .clip(pillShape)
                    .background(selectedGradient)
                    .border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = if (style.isDark) 0.42f else 0.64f),
                                Color.White.copy(alpha = 0.14f)
                            )
                        ),
                        shape = pillShape
                    )
            }
            useGradientGlass -> {
                baseSizeMod
                    .shadow(
                        elevation = if (style.isDark) 1.dp else 2.dp,
                        shape = pillShape,
                        ambientColor = Color(0xFF0F172A).copy(alpha = 0.05f),
                        spotColor = Color(0xFF0F172A).copy(alpha = 0.08f)
                    )
                    .clip(pillShape)
                    .background(defaultBg)
                    .border(1.dp, defaultBorder, pillShape)
            }
            style.isAppleLiquidGlass -> {
                baseSizeMod
                    .livelyInnerGlassSurface(
                        shape = pillShape,
                        tintColor = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (style.isDark) 0.72f else 0.78f) else null,
                        accentColor = if (selected) MaterialTheme.colorScheme.primary else style.availableCreditWidget.accent,
                        tier = if (selected) GlassMaterialTier.FROSTED_GLASS else GlassMaterialTier.CLEAR_GLASS
                    )
            }
            else -> {
                baseSizeMod
                    .border(1.dp, borderColor, pillShape)
                    .clip(pillShape)
                    .background(bgColor)
            }
        }
        Box(
            modifier = pillSurfaceMod,
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier.padding(
                    horizontal = resolvedHPad,
                    vertical = if (resolvedHeight != null) 0.dp else 10.dp
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (isSlimChip || (compact && !useGradientGlass)) 4.dp else 6.dp, Alignment.CenterHorizontally)
            ) {
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(if (isSlimChip || (compact && !useGradientGlass)) 14.dp else 16.dp)
                    )
                }
                Text(
                    text = if (badgeCount > 0 && !compact) "$label ($badgeCount)" else label,
                    style = if (isSlimChip || (compact && !useGradientGlass)) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    color = inkColor,
                    maxLines = 1,
                    softWrap = false,
                    overflow = if (useGradientGlass) TextOverflow.Visible else TextOverflow.Ellipsis
                )
                if (badgeCount > 0 && compact) {
                    Box(
                        modifier = Modifier
                            .size(15.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = badgeCount.coerceAtMost(9).toString(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = androidx.compose.ui.unit.TextUnit(9.5f, androidx.compose.ui.unit.TextUnitType.Sp),
                                lineHeight = androidx.compose.ui.unit.TextUnit(10f, androidx.compose.ui.unit.TextUnitType.Sp)
                            ),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary,
                            maxLines = 1
                        )
                    }
                }
                if (trailingIcon != null) {
                    Icon(
                        imageVector = trailingIcon,
                        contentDescription = null,
                        tint = if (useGradientGlass && selected) Color.White else if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(if (compact && !useGradientGlass) 14.dp else 16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun CardWiseFilterDropdownPill(
    label: String,
    active: Boolean,
    leadingIcon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val style = LocalCardWiseVisualStyle.current
    val pillShape = RoundedCornerShape(if (compact) 11.dp else 14.dp)
    val defaultBg = when {
        style.isLiquidGlass && style.isDark -> Color(0xBF1E2633)
        style.isLiquidGlass -> Color.White.copy(alpha = 0.68f)
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
    }
    val defaultBorder = when {
        style.isLiquidGlass && style.isDark -> Color.White.copy(alpha = 0.16f)
        style.isLiquidGlass -> Color.White.copy(alpha = 0.82f)
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.60f)
    }
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        val dropdownMod = if (style.isAppleLiquidGlass) {
            Modifier
                .fillMaxWidth()
                .then(if (compact) Modifier.height(34.dp) else Modifier)
                .livelyInnerGlassSurface(
                    shape = pillShape,
                    tintColor = if (active) MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (style.isDark) 0.72f else 0.78f) else null,
                    accentColor = if (active) MaterialTheme.colorScheme.primary else style.availableCreditWidget.accent,
                    tier = if (active) GlassMaterialTier.FROSTED_GLASS else GlassMaterialTier.CLEAR_GLASS
                )
        } else {
            Modifier
                .fillMaxWidth()
                .then(if (compact) Modifier.height(34.dp) else Modifier)
                .border(
                    1.dp,
                    if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else defaultBorder,
                    pillShape
                )
                .clip(pillShape)
                .background(if (active) MaterialTheme.colorScheme.primaryContainer else defaultBg)
        }
        Box(
            modifier = dropdownMod,
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (compact) 8.dp else 12.dp,
                        vertical = if (compact) 0.dp else 10.dp
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 6.dp)
            ) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(if (compact) 14.dp else 16.dp)
                )
                Text(
                    text = label,
                    style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = contentDescription,
                    tint = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(if (compact) 14.dp else 16.dp)
                )
            }
        }
    }
}

@Composable
fun CardWiseFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null
) {
    CardWiseFilterPill(
        label = label,
        selected = selected,
        onClick = onClick,
        leadingIcon = leadingIcon,
        modifier = modifier
    )
}

@Composable
fun KpiMetricTile(
    title: String,
    value: String,
    subtitle: String? = null,
    icon: ImageVector,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    onClick: (() -> Unit)? = null,
    widgetPalette: GlassWidgetPalette? = null,
    modifier: Modifier = Modifier
) {
    val style = LocalCardWiseVisualStyle.current
    val resolvedAccent = widgetPalette?.accent ?: accentColor
    val titleInk = widgetPalette?.subtleInk ?: MaterialTheme.colorScheme.onSurfaceVariant
    val valueInk = widgetPalette?.ink ?: MaterialTheme.colorScheme.onSurface
    val interactionSource = remember { MutableInteractionSource() }
    val tileShape = RoundedCornerShape(20.dp)
    val surfaceMod = if (widgetPalette != null) {
        modifier.livelyTintedGlassSurface(
            palette = widgetPalette,
            shape = tileShape,
            borderWidth = 1.1.dp,
            tier = GlassMaterialTier.FROSTED_GLASS
        )
    } else {
        modifier.livelyCardSurface(
            shape = tileShape,
            borderWidth = if (style.isLiquidGlass) 1.2.dp else 1.1.dp,
            tier = GlassMaterialTier.FROSTED_GLASS
        )
    }

    val amountFontSize = when {
        value.length >= 13 -> 15.sp
        value.length >= 10 -> 17.5.sp
        else -> 20.sp
    }

    Column(
        modifier = surfaceMod
            .then(
                if (onClick != null) {
                    Modifier
                        .pressableGlassScale(interactionSource)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = LocalIndication.current,
                            onClick = onClick
                        )
                } else {
                    Modifier
                }
            )
            .padding(14.dp),
        verticalArrangement = Arrangement.Top
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 32.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(lineHeight = 16.sp),
                fontWeight = FontWeight.Medium,
                color = titleInk,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = if (style.isAppleLiquidGlass) {
                    Modifier
                        .size(32.dp)
                        .livelyInnerGlassSurface(
                            shape = RoundedCornerShape(10.dp),
                            tintColor = resolvedAccent.copy(alpha = if (style.isDark) 0.20f else 0.12f),
                            accentColor = resolvedAccent,
                            tier = GlassMaterialTier.CLEAR_GLASS
                        )
                } else {
                    Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(resolvedAccent.copy(alpha = if (style.isDark) 0.20f else 0.13f))
                },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = resolvedAccent,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        FinancialAnimatedText(
            text = value,
            style = MaterialTheme.typography.titleLarge
                .asFinancialAmount(fontSize = amountFontSize)
                .copy(lineHeight = (amountFontSize.value * 1.32f).sp),
            color = valueInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (subtitle != null) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 16.sp),
                color = titleInk,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun CreditCard3DCarousel(
    cards: List<CreditCard>,
    activeCardId: String?,
    onCardClick: (Int, CreditCard) -> Unit,
    carouselState: LazyListState = rememberLazyListState(),
    showIndicators: Boolean = true,
    hideBalances: Boolean = false,
    onSelectIndex: ((Int) -> Unit)? = null,
    carouselTag: String = "credit_card_3d_carousel",
    trailingContent: (LazyListScope.(Dp) -> Unit)? = null
) {
    if (cards.isEmpty()) return
    val reducedMotion = rememberPrefersReducedMotion()
    val snapFlingBehavior = rememberSnapFlingBehavior(
        lazyListState = carouselState,
        snapPosition = SnapPosition.Center
    )
    val fallbackIndex = cards.indexOfFirst { it.id == activeCardId }.let { if (it >= 0) it else 0 }

    // Track the live visually centered index during swipes for instant pagination updates
    val liveCenteredIndex by remember(carouselState, cards.size, fallbackIndex) {
        derivedStateOf {
            val layoutInfo = carouselState.layoutInfo
            if (!carouselState.isScrollInProgress || layoutInfo.visibleItemsInfo.isEmpty()) {
                fallbackIndex
            } else {
                val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2f
                layoutInfo.visibleItemsInfo
                    .filter { it.index in cards.indices }
                    .minByOrNull { abs((it.offset + it.size / 2f) - viewportCenter) }
                    ?.index ?: fallbackIndex
            }
        }
    }
    val activeIndex = liveCenteredIndex.coerceIn(0, cards.lastIndex)

    val style = LocalCardWiseVisualStyle.current
    val settleSpring = remember {
        spring<Float>(
            dampingRatio = 0.78f,
            stiffness = Spring.StiffnessLow
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val cardWidth = if (maxWidth < 520.dp) {
            (maxWidth - 76.dp).coerceIn(252.dp, 316.dp)
        } else {
            308.dp
        }
        val horizontalCenterPadding = ((maxWidth - cardWidth) / 2f).coerceAtLeast(16.dp)

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                // Cached subtle ambient backdrop glow centered beneath the active physical card
                Spacer(
                    modifier = Modifier
                        .matchParentSize()
                        .drawWithCache {
                            val haloColor = if (style.isDark) {
                                Color(0x1E3B82F6)
                            } else {
                                Color(0x207DD3FC)
                            }
                            val center = Offset(size.width * 0.50f, size.height * 0.54f)
                            val radius = size.width * 0.50f
                            val haloBrush = Brush.radialGradient(
                                colors = listOf(haloColor, Color.Transparent),
                                center = center,
                                radius = radius
                            )
                            onDrawBehind {
                                drawCircle(brush = haloBrush, radius = radius, center = center)
                            }
                        }
                )

                LazyRow(
                    state = carouselState,
                    flingBehavior = snapFlingBehavior,
                    contentPadding = PaddingValues(
                        start = horizontalCenterPadding,
                        end = horizontalCenterPadding,
                        top = 8.dp,
                        bottom = 6.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(carouselTag)
                ) {
                itemsIndexed(cards, key = { _, card -> card.id }) { idx, card ->
                    val isSelected = activeCardId == card.id || (activeCardId == null && idx == 0)
                    val scope = rememberCoroutineScope()

                    // Per-card hardware-accelerated interactive tilt state (EXACTLY 0 when idle)
                    val touchTiltX = remember(card.id) { Animatable(0f) }
                    val touchTiltY = remember(card.id) { Animatable(0f) }
                    val touchPressScale = remember(card.id) { Animatable(1f) }
                    val lightX = remember(card.id) { Animatable(0.5f) }
                    val lightY = remember(card.id) { Animatable(0.22f) }

                    // Release touch tilt smoothly whenever a carousel fling/scroll takes over
                    LaunchedEffect(carouselState.isScrollInProgress) {
                        if (carouselState.isScrollInProgress && (touchTiltX.value != 0f || touchTiltY.value != 0f || touchPressScale.value != 1f)) {
                            launch { touchTiltX.animateTo(0f, settleSpring) }
                            launch { touchTiltY.animateTo(0f, settleSpring) }
                            launch { touchPressScale.animateTo(1f, settleSpring) }
                            launch { lightX.animateTo(0.5f, settleSpring) }
                            launch { lightY.animateTo(0.22f, settleSpring) }
                        }
                    }

                    val scrollOffsetState = remember(carouselState, idx, isSelected) {
                        derivedStateOf {
                            val layoutInfo = carouselState.layoutInfo
                            val itemInfo = layoutInfo.visibleItemsInfo.firstOrNull { it.index == idx }
                            if (itemInfo == null || itemInfo.size <= 0) {
                                if (isSelected) 0f else 1f
                            } else {
                                val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2f
                                val itemCenter = itemInfo.offset + itemInfo.size / 2f
                                ((itemCenter - viewportCenter) / itemInfo.size.toFloat()).coerceIn(-1.5f, 1.5f)
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .width(cardWidth)
                            .zIndex(if (isSelected) 2f else 1f)
                            // Non-consuming PointerEventPass.Initial observer so both LazyRow swipes and clicks work natively
                            .pointerInput(card.id, reducedMotion) {
                                if (reducedMotion) return@pointerInput
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                    val w = size.width.toFloat().coerceAtLeast(1f)
                                    val h = size.height.toFloat().coerceAtLeast(1f)

                                    fun updateTilt(pos: Offset) {
                                        val nx = ((pos.x / w) * 2f - 1f).coerceIn(-1f, 1f)
                                        val ny = ((pos.y / h) * 2f - 1f).coerceIn(-1f, 1f)
                                        scope.launch { touchTiltX.snapTo((-ny * 5.0f).coerceIn(-5.5f, 5.5f)) }
                                        scope.launch { touchTiltY.snapTo((nx * 6.0f).coerceIn(-6.5f, 6.5f)) }
                                        scope.launch { touchPressScale.snapTo(1.012f) }
                                        scope.launch { lightX.snapTo((pos.x / w).coerceIn(0f, 1f)) }
                                        scope.launch { lightY.snapTo((pos.y / h).coerceIn(0f, 1f)) }
                                    }

                                    if (!carouselState.isScrollInProgress) {
                                        updateTilt(down.position)
                                    }

                                    try {
                                        while (true) {
                                            val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                            if (!change.pressed) break
                                            if (!carouselState.isScrollInProgress) {
                                                updateTilt(change.position)
                                            }
                                        }
                                    } finally {
                                        scope.launch { touchTiltX.animateTo(0f, settleSpring) }
                                        scope.launch { touchTiltY.animateTo(0f, settleSpring) }
                                        scope.launch { touchPressScale.animateTo(1f, settleSpring) }
                                        scope.launch { lightX.animateTo(0.5f, settleSpring) }
                                        scope.launch { lightY.animateTo(0.22f, settleSpring) }
                                    }
                                }
                            }
                            .graphicsLayer {
                                // Pure GPU-side read: zero Compose recompositions per frame at 120Hz
                                val frac = scrollOffsetState.value
                                val absDist = abs(frac).coerceIn(0f, 1f)
                                val settleDeadzone = if (absDist < 0.008f) 0f else absDist
                                val swipeRotY = if (reducedMotion || settleDeadzone == 0f) {
                                    0f
                                } else {
                                    (-frac * 12f).coerceIn(-14f, 14f)
                                }
                                val swipeRotX = if (reducedMotion || settleDeadzone == 0f) {
                                    0f
                                } else {
                                    settleDeadzone * -1.8f
                                }
                                val baseScale = if (reducedMotion) {
                                    if (isSelected) 1.0f else 0.94f
                                } else {
                                    1.0f - (settleDeadzone * 0.085f)
                                }
                                val combinedScale = baseScale * touchPressScale.value

                                cameraDistance = 14f * density
                                scaleX = combinedScale
                                scaleY = combinedScale
                                rotationY = (swipeRotY + touchTiltY.value).coerceIn(-15f, 15f)
                                rotationX = (swipeRotX + touchTiltX.value).coerceIn(-7.5f, 7.5f)
                                rotationZ = 0f
                                // Perfectly level (0f) when idle; subtle recessed depth only while swiping
                                translationY = if (reducedMotion) 0f else (settleDeadzone * 6f * density)
                                alpha = if (reducedMotion) 1f else (1.0f - settleDeadzone * 0.14f)
                            }
                    ) {
                        VerifiedCardArtwork(
                            card = card,
                            showBalancesOnFace = true,
                            hideBalances = hideBalances,
                            isSelected = isSelected,
                            walletAspectMode = true,
                            specularShiftFraction = 0f,
                            lightXProvider = {
                                val frac = scrollOffsetState.value
                                val swipeOffset = if (abs(frac) < 0.008f) 0f else -frac * 0.35f
                                (lightX.value + swipeOffset).coerceIn(0f, 1f)
                            },
                            lightYProvider = { lightY.value },
                            activeTiltProvider = {
                                val frac = scrollOffsetState.value
                                val swipeAmt = if (abs(frac) < 0.008f) 0f else abs(frac).coerceIn(0f, 1f)
                                (maxOf(abs(touchTiltX.value) / 5.5f, abs(touchTiltY.value) / 6.5f) * 0.85f + swipeAmt * 0.65f)
                                    .coerceIn(0f, 1f)
                            },
                            onClick = { onCardClick(idx, card) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                if (trailingContent != null) {
                    trailingContent(cardWidth)
                }
            }
        }

            if (showIndicators && cards.size > 1) {
                CarouselNavControlBar(
                    cardCount = cards.size,
                    activeIndex = activeIndex,
                    reducedMotion = reducedMotion,
                    onSelectIndex = onSelectIndex,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun CarouselNavControlBar(
    cardCount: Int,
    activeIndex: Int,
    reducedMotion: Boolean,
    onSelectIndex: ((Int) -> Unit)?,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .testTag("carousel_indicator_row")
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .testTag("carousel_dots_section"),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(cardCount) { idx ->
                val active = idx == activeIndex
                val pillWidth by animateDpAsState(
                    targetValue = if (active) 22.dp else 6.dp,
                    animationSpec = if (reducedMotion) snap() else CardWiseMotion.CardDpSpring,
                    label = "carousel_pill_w"
                )
                Box(
                    modifier = Modifier
                        .height(6.dp)
                        .width(pillWidth)
                        .clip(CircleShape)
                        .background(
                            if (active) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f)
                        )
                        .then(
                            if (onSelectIndex != null) {
                                Modifier.clickable { onSelectIndex(idx) }
                            } else {
                                Modifier
                            }
                        )
                        .testTag("carousel_dot_$idx")
                )
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = "${activeIndex + 1} of $cardCount",
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                letterSpacing = 0.2.sp
            ),
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.80f),
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.testTag("carousel_counter_section")
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        if (actionLabel != null && onActionClick != null) {
            TextButton(
                onClick = onActionClick,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text(text = actionLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = actionLabel,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
fun EmptyPortfolioCard(
    title: String,
    message: String,
    actionText: String,
    onAction: () -> Unit,
    secondaryActionText: String? = null,
    onSecondaryAction: (() -> Unit)? = null
) {
    StaggeredSectionEntrance(index = 0) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .livelyCardSurface(shape = RoundedCornerShape(24.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_wallet_cards_1797569329616),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(92.dp)
                    .clip(RoundedCornerShape(24.dp))
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onAction,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(actionText)
                }
                if (secondaryActionText != null && onSecondaryAction != null) {
                    OutlinedButton(
                        onClick = onSecondaryAction,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text(secondaryActionText)
                    }
                }
            }
        }
    }
}

@Composable
fun SecurityNoticeFooter(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .livelyCardSurface(shape = RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Shield,
            contentDescription = "Privacy notice",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = "CardWise never asks for or stores full card numbers, CVVs, PINs, or banking passwords.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
