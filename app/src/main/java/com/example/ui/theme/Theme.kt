package com.example.ui.theme

import android.animation.ValueAnimator
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

enum class GlassMaterialTier {
    /** Higher transparency, light specular edge — bottom dock, header orbs, compact pills */
    CLEAR_GLASS,
    /** Moderate transparency + soft frosted neutral tint — summary, spending, rewards, activity cards */
    FROSTED_GLASS,
    /** Higher Z-depth, dual shadow feel, sharper specular bevel — hero credit panel, KPI tiles, spotlight states */
    ELEVATED_GLASS
}

enum class CardWiseBreakpoint {
    SMALL_MOBILE,    // 320dp - 359dp
    STANDARD_MOBILE, // 360dp - 399dp
    LARGE_MOBILE,    // 400dp - 480dp
    TABLET,          // 481dp - 768dp
    DESKTOP;         // > 768dp

    val isCompactMobile: Boolean get() = this == SMALL_MOBILE || this == STANDARD_MOBILE
    val isMobile: Boolean get() = this == SMALL_MOBILE || this == STANDARD_MOBILE || this == LARGE_MOBILE
}

fun resolveCardWiseBreakpoint(maxWidth: Dp): CardWiseBreakpoint = when {
    maxWidth < 360.dp -> CardWiseBreakpoint.SMALL_MOBILE
    maxWidth < 400.dp -> CardWiseBreakpoint.STANDARD_MOBILE
    maxWidth <= 480.dp -> CardWiseBreakpoint.LARGE_MOBILE
    maxWidth <= 768.dp -> CardWiseBreakpoint.TABLET
    else -> CardWiseBreakpoint.DESKTOP
}

enum class CardWiseThemeOption(
    val key: String,
    val label: String,
    val subtitle: String,
    val swatchPrimary: Color,
    val swatchSecondary: Color,
    val swatchTertiary: Color
) {
    PREMIUM_LIGHT(
        key = "PREMIUM_LIGHT",
        label = "Premium Light",
        subtitle = "Clean pearl white & crisp cards",
        swatchPrimary = Color(0xFFF8FAFC),
        swatchSecondary = Color(0xFF2563EB),
        swatchTertiary = Color(0xFFE2E8F0)
    ),
    PREMIUM_DARK(
        key = "PREMIUM_DARK",
        label = "Premium Dark",
        subtitle = "Midnight graphite, silver & blue glass",
        swatchPrimary = Color(0xFF101318),
        swatchSecondary = Color(0xFF222A35),
        swatchTertiary = Color(0xFF4F8FF7)
    ),
    LIQUID_GLASS(
        key = "LIQUID_GLASS",
        label = "Liquid Glass",
        subtitle = "3D optical glass & sapphire depth",
        swatchPrimary = Color(0xFF60A5FA),
        swatchSecondary = Color(0xFF818CF8),
        swatchTertiary = Color(0xFFE0F2FE)
    ),
    MINT_FRESH(
        key = "MINTDAY",
        label = "Mint Fresh",
        subtitle = "Lively pastel bento",
        swatchPrimary = Color(0xFFA7EA9A),
        swatchSecondary = Color(0xFFC2E4FF),
        swatchTertiary = Color(0xFFFFD8C4)
    ),
    SUNSET_CORAL(
        key = "SUNSET_CORAL",
        label = "Sunset Coral",
        subtitle = "Warm peach & berry",
        swatchPrimary = Color(0xFFFFC8A8),
        swatchSecondary = Color(0xFFFECDD3),
        swatchTertiary = Color(0xFFFDE68A)
    ),
    OCEAN_SKY(
        key = "OCEAN_SKY",
        label = "Ocean Breeze",
        subtitle = "Crisp sky & periwinkle",
        swatchPrimary = Color(0xFFBAE6FD),
        swatchSecondary = Color(0xFFC7D2FE),
        swatchTertiary = Color(0xFFA7F3D0)
    ),
    MIDNIGHT(
        key = "MIDNIGHT",
        label = "Midnight Emerald",
        subtitle = "Deep obsidian & emerald glow",
        swatchPrimary = Color(0xFF10B981),
        swatchSecondary = Color(0xFF3B82F6),
        swatchTertiary = Color(0xFF0F172A)
    );

    companion object {
        fun resolve(raw: String?, systemDark: Boolean = false): CardWiseThemeOption {
            return when (raw?.uppercase()) {
                "PREMIUM_DARK", "DARK" -> PREMIUM_DARK
                "MIDNIGHT" -> MIDNIGHT
                "LIQUID_GLASS", "GLASS" -> LIQUID_GLASS
                "MATERIAL_YOU", "DYNAMIC", "M3" -> PREMIUM_LIGHT
                "MINTDAY", "MINT_FRESH" -> MINT_FRESH
                "SUNSET_CORAL", "SUNSET" -> SUNSET_CORAL
                "OCEAN_SKY", "OCEAN" -> OCEAN_SKY
                "SYSTEM" -> if (systemDark) PREMIUM_DARK else PREMIUM_LIGHT
                "PREMIUM_LIGHT", "LIGHT", "", null -> PREMIUM_LIGHT
                else -> if (systemDark) PREMIUM_DARK else PREMIUM_LIGHT
            }
        }
    }
}

data class GlassWidgetPalette(
    val gradient: List<Color>,
    val borderColors: List<Color>,
    val accent: Color,
    val secondaryAccent: Color,
    val ink: Color,
    val subtleInk: Color,
    val innerSurface: Color,
    val shadowColor: Color
)

data class CardWiseVisualStyle(
    val option: CardWiseThemeOption,
    val isDark: Boolean,
    val isLiquidGlass: Boolean,
    val heroGradient: List<Color>,
    val heroBorder: Color,
    val heroInk: Color,
    val heroSubtleInk: Color,
    val heroInnerPillBg: Color,
    val spendingBentoBg: Color,
    val spendingBentoAccent: Color,
    val spendingBentoInk: Color,
    val rewardsBentoBg: Color,
    val rewardsBentoAccent: Color,
    val rewardsBentoInk: Color,
    val lavenderBentoBg: Color,
    val lavenderBentoAccent: Color,
    val goldAccent: Color,
    val availableCreditWidget: GlassWidgetPalette,
    val spendingWidget: GlassWidgetPalette,
    val rewardsWidget: GlassWidgetPalette,
    val totalLimitWidget: GlassWidgetPalette,
    val annualFeesWidget: GlassWidgetPalette,
    val upcomingPaymentsWidget: GlassWidgetPalette,
    val aiInsightsWidget: GlassWidgetPalette,
    val cardFillBrush: Brush,
    val cardBorderBrush: Brush,
    val cardHighlightBrush: Brush,
    val cardShadowColor: Color,
    val cardElevation: Dp,
    val navDockFillBrush: Brush,
    val navDockBorderBrush: Brush,
    val centerActionBg: Color,
    val centerActionContent: Color,
    val backdropGradient: List<Color>,
    val backdropBase: Color,
    val orbTopLeft: Color,
    val orbTopRight: Color,
    val orbCarouselHalo: Color,
    val orbBottom: Color
) {
    val isAppleLiquidGlass: Boolean
        get() = isLiquidGlass
}

private val PremiumLightColorScheme = lightColorScheme(
    primary = PremiumBluePrimary,
    onPrimary = Color.White,
    primaryContainer = PremiumBlueSoft,
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = PremiumSlateSecondary,
    onSecondary = Color.White,
    secondaryContainer = PremiumLightSurfaceVariant,
    onSecondaryContainer = PremiumLightInk,
    tertiary = Color(0xFF0891B2),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE0F7FA),
    onTertiaryContainer = Color(0xFF0E7490),
    error = CrimsonError,
    onError = Color.White,
    errorContainer = CrimsonSoftLight,
    onErrorContainer = Color(0xFF7F1D1D),
    background = PremiumLightBg,
    onBackground = PremiumLightInk,
    surface = PremiumLightSurface,
    onSurface = PremiumLightInk,
    surfaceVariant = PremiumLightSurfaceVariant,
    onSurfaceVariant = PremiumLightInkSubtle,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF7FAFF),
    surfaceContainer = Color(0xFFF0F5FF),
    surfaceContainerHigh = Color(0xFFE7EFFD),
    surfaceContainerHighest = Color(0xFFDCE7FA),
    outline = Color(0xFFBFD1EC),
    outlineVariant = PremiumLightBorder
)

private val PremiumDarkColorScheme = darkColorScheme(
    primary = PremiumDarkBluePrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF222A35),
    onPrimaryContainer = Color(0xFFE8EEF7),
    secondary = Color(0xFF9D8DF1),
    onSecondary = Color(0xFF141126),
    secondaryContainer = Color(0xFF1E232E),
    onSecondaryContainer = Color(0xFFE3DFFB),
    tertiary = Color(0xFF38BDF8),
    onTertiary = Color(0xFF061B29),
    tertiaryContainer = Color(0xFF1B232E),
    onTertiaryContainer = Color(0xFFD6F0FF),
    error = CrimsonBright,
    onError = Color(0xFF450A0A),
    errorContainer = CrimsonSoftDark,
    onErrorContainer = CrimsonSoftLight,
    background = PremiumDarkBg,
    onBackground = PremiumDarkInk,
    surface = PremiumDarkSurface,
    onSurface = PremiumDarkInk,
    surfaceVariant = PremiumDarkSurfaceVariant,
    onSurfaceVariant = PremiumDarkInkSubtle,
    surfaceContainerLowest = Color(0xFF101318),
    surfaceContainerLow = Color(0xFF141820),
    surfaceContainer = Color(0xFF171C24),
    surfaceContainerHigh = Color(0xFF1C232D),
    surfaceContainerHighest = Color(0xFF222A35),
    outline = Color(0xFF3A4454),
    outlineVariant = PremiumDarkBorder
)

private val MintFreshColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldSoftLight,
    onPrimaryContainer = Color(0xFF0A3622),
    secondary = CobaltSecondary,
    onSecondary = Color.White,
    secondaryContainer = SkyBentoBg,
    onSecondaryContainer = Color(0xFF0C356A),
    tertiary = AmberTertiary,
    onTertiary = Color.White,
    tertiaryContainer = PeachBentoBg,
    onTertiaryContainer = Color(0xFF7C2D12),
    error = CrimsonError,
    onError = Color.White,
    errorContainer = CrimsonSoftLight,
    onErrorContainer = Color(0xFF7F1D1D),
    background = MintCreamBg,
    onBackground = InkPrimary,
    surface = PureSurface,
    onSurface = InkPrimary,
    surfaceVariant = SlateSurfaceVariant,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF6FBF6),
    surfaceContainer = Color(0xFFEFF8F0),
    surfaceContainerHigh = Color(0xFFE8F4EA),
    surfaceContainerHighest = Color(0xFFDFEFE2),
    outline = SlateOutline,
    outlineVariant = Color(0xFFE3EBE4)
)

private val LiquidGlassColorScheme = lightColorScheme(
    primary = Color(0xFF1D4ED8),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF0F2557),
    secondary = Color(0xFF0284C7),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF0A3454),
    tertiary = Color(0xFF6366F1),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE0E7FF),
    onTertiaryContainer = Color(0xFF312E81),
    error = CrimsonError,
    onError = Color.White,
    errorContainer = CrimsonSoftLight,
    onErrorContainer = Color(0xFF7F1D1D),
    background = LiquidGlassBg,
    onBackground = LiquidGlassInk,
    surface = Color(0xFFF8FBFF),
    onSurface = LiquidGlassInk,
    surfaceVariant = Color(0xFFF0F6FD),
    onSurfaceVariant = LiquidGlassSubtle,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF5F9FF),
    surfaceContainer = Color(0xFFEDF4FD),
    surfaceContainerHigh = Color(0xFFEAF1FC),
    surfaceContainerHighest = Color(0xFFE1ECFA),
    outline = Color(0xFF9EBBE6),
    outlineVariant = Color(0xFFD5E3F7)
)

private val SunsetCoralColorScheme = lightColorScheme(
    primary = SunsetPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFD6BF),
    onPrimaryContainer = Color(0xFF7C2D12),
    secondary = SunsetSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFDCE5),
    onSecondaryContainer = Color(0xFF881337),
    tertiary = Color(0xFFD97706),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFEF0B8),
    onTertiaryContainer = Color(0xFF78350F),
    error = CrimsonError,
    onError = Color.White,
    errorContainer = CrimsonSoftLight,
    onErrorContainer = Color(0xFF7F1D1D),
    background = SunsetBg,
    onBackground = Color(0xFF26150E),
    surface = PureSurface,
    onSurface = Color(0xFF26150E),
    surfaceVariant = SunsetSurfaceVariant,
    onSurfaceVariant = Color(0xFF6B4C3E),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFFF7F2),
    surfaceContainer = Color(0xFFFFEFE6),
    surfaceContainerHigh = Color(0xFFFFE6D9),
    surfaceContainerHighest = Color(0xFFFEDCCC),
    outline = Color(0xFFF3CFC0),
    outlineVariant = Color(0xFFF7DED3)
)

private val OceanSkyColorScheme = lightColorScheme(
    primary = OceanPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFBAE6FD),
    onPrimaryContainer = Color(0xFF0C4A6E),
    secondary = OceanSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDDE3FF),
    onSecondaryContainer = Color(0xFF312E81),
    tertiary = Color(0xFF0D9488),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFA7F3D0),
    onTertiaryContainer = Color(0xFF134E4A),
    error = CrimsonError,
    onError = Color.White,
    errorContainer = CrimsonSoftLight,
    onErrorContainer = Color(0xFF7F1D1D),
    background = OceanBg,
    onBackground = Color(0xFF0D1E33),
    surface = PureSurface,
    onSurface = Color(0xFF0D1E33),
    surfaceVariant = OceanSurfaceVariant,
    onSurfaceVariant = Color(0xFF475D78),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF2F8FF),
    surfaceContainer = Color(0xFFE7F2FF),
    surfaceContainerHigh = Color(0xFFDCECFF),
    surfaceContainerHighest = Color(0xFFD0E5FF),
    outline = Color(0xFFC9DCF5),
    outlineVariant = Color(0xFFDCE9FA)
)

private val MidnightDarkColorScheme = darkColorScheme(
    primary = EmeraldBright,
    onPrimary = Color(0xFF022C22),
    primaryContainer = Color(0xFF0E3F31),
    onPrimaryContainer = Color(0xFFA7F3D0),
    secondary = CobaltBright,
    onSecondary = Color(0xFF0B1F44),
    secondaryContainer = Color(0xFF193258),
    onSecondaryContainer = Color(0xFFDBEAFE),
    tertiary = AmberBright,
    onTertiary = Color(0xFF331800),
    tertiaryContainer = Color(0xFF4A250A),
    onTertiaryContainer = Color(0xFFFEF3C7),
    error = CrimsonBright,
    onError = Color(0xFF450A0A),
    errorContainer = CrimsonSoftDark,
    onErrorContainer = CrimsonSoftLight,
    background = NavyObsidian,
    onBackground = DarkOnSurface,
    surface = NavySurface,
    onSurface = DarkOnSurface,
    surfaceVariant = NavySurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = Color(0xFF0B1420),
    surfaceContainerLow = Color(0xFF111D2D),
    surfaceContainer = Color(0xFF162436),
    surfaceContainerHigh = Color(0xFF1C2D42),
    surfaceContainerHighest = Color(0xFF233750),
    outline = NavyBorder,
    outlineVariant = Color(0xFF223348)
)

val CardWiseShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

private fun buildLightWidgets(
    ink: Color,
    subtleInk: Color,
    heroColors: List<Color>,
    spendingColors: List<Color>,
    rewardsColors: List<Color>,
    limitColors: List<Color>,
    feesColors: List<Color>,
    paymentsColors: List<Color>,
    aiColors: List<Color>
): List<GlassWidgetPalette> = listOf(
    // 0: Available Credit (Ice Blue & Cyan)
    GlassWidgetPalette(
        gradient = heroColors,
        borderColors = listOf(Color.White, Color(0xFF7DD3FC).copy(alpha = 0.72f), Color(0xFFA5F3FC).copy(alpha = 0.65f)),
        accent = Color(0xFF0284C7),
        secondaryAccent = Color(0xFF06B6D4),
        ink = ink,
        subtleInk = subtleInk,
        innerSurface = Color.White.copy(alpha = 0.74f),
        shadowColor = Color(0xFF0284C7).copy(alpha = 0.16f)
    ),
    // 1: Spending (Blue & Indigo)
    GlassWidgetPalette(
        gradient = spendingColors,
        borderColors = listOf(Color.White, Color(0xFF93C5FD).copy(alpha = 0.72f), Color(0xFFA5B4FC).copy(alpha = 0.65f)),
        accent = Color(0xFF2563EB),
        secondaryAccent = Color(0xFF4F46E5),
        ink = Color(0xFF0D1D42),
        subtleInk = Color(0xFF44567E),
        innerSurface = Color.White.copy(alpha = 0.76f),
        shadowColor = Color(0xFF2563EB).copy(alpha = 0.14f)
    ),
    // 2: Rewards (Peach, Coral & Rose)
    GlassWidgetPalette(
        gradient = rewardsColors,
        borderColors = listOf(Color.White, Color(0xFFFDBA74).copy(alpha = 0.72f), Color(0xFFFDA4AF).copy(alpha = 0.68f)),
        accent = Color(0xFFE11D48),
        secondaryAccent = Color(0xFFEA580C),
        ink = Color(0xFF3A121C),
        subtleInk = Color(0xFF78434E),
        innerSurface = Color.White.copy(alpha = 0.76f),
        shadowColor = Color(0xFFE11D48).copy(alpha = 0.14f)
    ),
    // 3: Total Limit (Mint & Emerald)
    GlassWidgetPalette(
        gradient = limitColors,
        borderColors = listOf(Color.White, Color(0xFF6EE7B7).copy(alpha = 0.75f), Color(0xFFA7F3D0).copy(alpha = 0.65f)),
        accent = Color(0xFF059669),
        secondaryAccent = Color(0xFF10B981),
        ink = Color(0xFF062E22),
        subtleInk = Color(0xFF356353),
        innerSurface = Color.White.copy(alpha = 0.76f),
        shadowColor = Color(0xFF059669).copy(alpha = 0.14f)
    ),
    // 4: Annual Fees (Lavender & Blue)
    GlassWidgetPalette(
        gradient = feesColors,
        borderColors = listOf(Color.White, Color(0xFFC4B5FD).copy(alpha = 0.75f), Color(0xFF93C5FD).copy(alpha = 0.65f)),
        accent = Color(0xFF6D28D9),
        secondaryAccent = Color(0xFF3B82F6),
        ink = Color(0xFF1E1647),
        subtleInk = Color(0xFF534B7D),
        innerSurface = Color.White.copy(alpha = 0.76f),
        shadowColor = Color(0xFF6D28D9).copy(alpha = 0.14f)
    ),
    // 5: Upcoming Payments (Soft Amber)
    GlassWidgetPalette(
        gradient = paymentsColors,
        borderColors = listOf(Color.White, Color(0xFFFCD34D).copy(alpha = 0.80f), Color(0xFFFDE68A).copy(alpha = 0.65f)),
        accent = Color(0xFFD97706),
        secondaryAccent = Color(0xFFF59E0B),
        ink = Color(0xFF382105),
        subtleInk = Color(0xFF735224),
        innerSurface = Color.White.copy(alpha = 0.78f),
        shadowColor = Color(0xFFD97706).copy(alpha = 0.14f)
    ),
    // 6: AI Insights (Lavender & Cyan)
    GlassWidgetPalette(
        gradient = aiColors,
        borderColors = listOf(Color.White, Color(0xFFA5B4FC).copy(alpha = 0.72f), Color(0xFF67E8F9).copy(alpha = 0.65f)),
        accent = Color(0xFF4F46E5),
        secondaryAccent = Color(0xFF06B6D4),
        ink = ink,
        subtleInk = subtleInk,
        innerSurface = Color.White.copy(alpha = 0.80f),
        shadowColor = Color(0xFF4F46E5).copy(alpha = 0.14f)
    )
)

private fun buildDarkWidgets(): List<GlassWidgetPalette> = listOf(
    // 0: Available Credit (Translucent Midnight Graphite + Subtle Silver Rim + Restrained Cyan Utilization)
    GlassWidgetPalette(
        gradient = listOf(Color(0xC9222A35), Color(0xBA171C24), Color(0xC21C222D)),
        borderColors = listOf(Color.White.copy(alpha = 0.24f), Color(0xFFCBD5E1).copy(alpha = 0.14f), Color.White.copy(alpha = 0.08f)),
        accent = Color(0xFF38BDF8),
        secondaryAccent = Color(0xFF4F8FF7),
        ink = Color(0xFFF5F7FA),
        subtleInk = Color(0xFF9CA6B5),
        innerSurface = Color(0xFF141820).copy(alpha = 0.72f),
        shadowColor = Color(0xFF000000).copy(alpha = 0.62f)
    ),
    // 1: Spending (Charcoal Graphite Glass + Restrained Blue Chart Accent)
    GlassWidgetPalette(
        gradient = listOf(Color(0xBF1D232D), Color(0xB3151A22), Color(0xBA181E27)),
        borderColors = listOf(Color.White.copy(alpha = 0.18f), Color(0xFF94A3B8).copy(alpha = 0.11f), Color.White.copy(alpha = 0.07f)),
        accent = Color(0xFF4F8FF7),
        secondaryAccent = Color(0xFF60A5FA),
        ink = Color(0xFFF3F5F8),
        subtleInk = Color(0xFF9CA6B5),
        innerSurface = Color(0xFF12161E).copy(alpha = 0.72f),
        shadowColor = Color(0xFF000000).copy(alpha = 0.56f)
    ),
    // 2: Rewards (Dark Graphite Surface + Restrained Violet / Muted Purple Highlights)
    GlassWidgetPalette(
        gradient = listOf(Color(0xBF1E202B), Color(0xB3161822), Color(0xBA1B1D28)),
        borderColors = listOf(Color.White.copy(alpha = 0.18f), Color(0xFFA78BFA).copy(alpha = 0.22f), Color.White.copy(alpha = 0.07f)),
        accent = Color(0xFFA78BFA),
        secondaryAccent = Color(0xFFC084FC),
        ink = Color(0xFFF4F3FA),
        subtleInk = Color(0xFFA3A3B8),
        innerSurface = Color(0xFF141620).copy(alpha = 0.72f),
        shadowColor = Color(0xFF000000).copy(alpha = 0.56f)
    ),
    // 3: Total Limit (Dark Graphite + Restrained Emerald)
    GlassWidgetPalette(
        gradient = listOf(Color(0xBF1B2329), Color(0xB3151B20), Color(0xBA182026)),
        borderColors = listOf(Color.White.copy(alpha = 0.19f), Color(0xFF34D399).copy(alpha = 0.20f), Color.White.copy(alpha = 0.07f)),
        accent = Color(0xFF34D399),
        secondaryAccent = EmeraldBright,
        ink = Color(0xFFF3F5F8),
        subtleInk = Color(0xFF9AA9A5),
        innerSurface = Color(0xFF12181C).copy(alpha = 0.72f),
        shadowColor = Color(0xFF000000).copy(alpha = 0.56f)
    ),
    // 4: Annual Fees (Dark Graphite + Subtle Silver/Indigo)
    GlassWidgetPalette(
        gradient = listOf(Color(0xBF1E242E), Color(0xB3161B23), Color(0xBA1A2029)),
        borderColors = listOf(Color.White.copy(alpha = 0.19f), Color(0xFF94A3B8).copy(alpha = 0.14f), Color.White.copy(alpha = 0.07f)),
        accent = Color(0xFF94A3B8),
        secondaryAccent = Color(0xFF818CF8),
        ink = Color(0xFFF3F5F8),
        subtleInk = Color(0xFF9CA6B5),
        innerSurface = Color(0xFF131720).copy(alpha = 0.72f),
        shadowColor = Color(0xFF000000).copy(alpha = 0.56f)
    ),
    // 5: Upcoming Payments (Dark Graphite + Restrained Warm Amber)
    GlassWidgetPalette(
        gradient = listOf(Color(0xBF1F222A), Color(0xB3171A21), Color(0xBA1C1F27)),
        borderColors = listOf(Color.White.copy(alpha = 0.18f), Color(0xFFF59E0B).copy(alpha = 0.20f), Color.White.copy(alpha = 0.07f)),
        accent = Color(0xFFF59E0B),
        secondaryAccent = GoldLuxury,
        ink = Color(0xFFF5F6F8),
        subtleInk = Color(0xFFA7A9B2),
        innerSurface = Color(0xFF14161D).copy(alpha = 0.72f),
        shadowColor = Color(0xFF000000).copy(alpha = 0.54f)
    ),
    // 6: AI Insights (Dark Graphite + Restrained Violet/Blue)
    GlassWidgetPalette(
        gradient = listOf(Color(0xBF1C212C), Color(0xB3151923), Color(0xBA191E28)),
        borderColors = listOf(Color.White.copy(alpha = 0.18f), Color(0xFF9D8DF1).copy(alpha = 0.20f), Color.White.copy(alpha = 0.07f)),
        accent = Color(0xFF9D8DF1),
        secondaryAccent = Color(0xFF4F8FF7),
        ink = Color(0xFFF3F5F8),
        subtleInk = Color(0xFFA0A8B8),
        innerSurface = Color(0xFF131720).copy(alpha = 0.72f),
        shadowColor = Color(0xFF000000).copy(alpha = 0.56f)
    )
)

private fun buildVisualStyle(option: CardWiseThemeOption): CardWiseVisualStyle {
    return when (option) {
        CardWiseThemeOption.PREMIUM_LIGHT -> {
            val w = buildLightWidgets(
                ink = PremiumLightInk,
                subtleInk = PremiumLightInkSubtle,
                heroColors = listOf(Color(0xFFFFFFFF), Color(0xFFF3F7FE), Color(0xFFFAFBFD)),
                spendingColors = listOf(Color(0xFFFFFFFF), Color(0xFFF5F8FD)),
                rewardsColors = listOf(Color(0xFFFFFFFF), Color(0xFFFDF6F8)),
                limitColors = listOf(Color(0xFFFFFFFF), Color(0xFFF2FAF6)),
                feesColors = listOf(Color(0xFFFFFFFF), Color(0xFFF6F5FE)),
                paymentsColors = listOf(Color(0xFFFFFFFF), Color(0xFFFFFBF2)),
                aiColors = listOf(Color(0xFFFFFFFF), Color(0xFFF4F7FE))
            ).map {
                it.copy(
                    borderColors = listOf(Color(0xFFE2E8F0), it.accent.copy(alpha = 0.14f), Color(0xFFD8E2F0)),
                    innerSurface = Color(0xFFF6F9FD),
                    shadowColor = Color(0xFF0F172A).copy(alpha = 0.08f)
                )
            }
            CardWiseVisualStyle(
                option = option,
                isDark = false,
                isLiquidGlass = false,
                heroGradient = w[0].gradient,
                heroBorder = Color(0xFFD0DCF0),
                heroInk = PremiumLightInk,
                heroSubtleInk = PremiumLightInkSubtle,
                heroInnerPillBg = Color(0xFFF3F7FC),
                spendingBentoBg = w[1].gradient.first(),
                spendingBentoAccent = w[1].accent,
                spendingBentoInk = w[1].ink,
                rewardsBentoBg = w[2].gradient.first(),
                rewardsBentoAccent = w[2].accent,
                rewardsBentoInk = w[2].ink,
                lavenderBentoBg = w[4].gradient.first(),
                lavenderBentoAccent = w[4].accent,
                goldAccent = Color(0xFFD97706),
                availableCreditWidget = w[0],
                spendingWidget = w[1],
                rewardsWidget = w[2],
                totalLimitWidget = w[3],
                annualFeesWidget = w[4],
                upcomingPaymentsWidget = w[5],
                aiInsightsWidget = w[6],
                cardFillBrush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFFFFFFF), Color(0xFFF8FAFD))
                ),
                cardBorderBrush = Brush.linearGradient(
                    colors = listOf(Color(0xFFE6ECF5), Color(0xFFD9E2EF)),
                    start = Offset(0f, 0f),
                    end = Offset(650f, 650f)
                ),
                cardHighlightBrush = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.45f), Color.Transparent)
                ),
                cardShadowColor = Color(0xFF0F172A).copy(alpha = 0.08f),
                cardElevation = 7.dp,
                navDockFillBrush = Brush.verticalGradient(
                    colors = listOf(Color(0xFAFFFFFF), Color(0xF5F6F9FD))
                ),
                navDockBorderBrush = Brush.linearGradient(
                    colors = listOf(Color(0xFFE2E8F0), Color(0xFFCBD5E1))
                ),
                centerActionBg = Color(0xFF0F1F3D),
                centerActionContent = Color.White,
                backdropGradient = listOf(Color(0xFFF8FAFC), Color(0xFFF2F5FA), Color(0xFFF7F9FC)),
                backdropBase = PremiumLightBg,
                orbTopLeft = Color(0x16DBEAFE),
                orbTopRight = Color(0x12E0E7FF),
                orbCarouselHalo = Color(0x14DBEAFE),
                orbBottom = Color(0x10E2E8F0)
            )
        }

        CardWiseThemeOption.PREMIUM_DARK -> {
            val w = buildDarkWidgets()
            CardWiseVisualStyle(
                option = option,
                isDark = true,
                isLiquidGlass = true,
                heroGradient = w[0].gradient,
                heroBorder = Color.White.copy(alpha = 0.22f),
                heroInk = PremiumDarkInk,
                heroSubtleInk = PremiumDarkInkSubtle,
                heroInnerPillBg = Color(0xFF141820).copy(alpha = 0.72f),
                spendingBentoBg = w[1].gradient.first(),
                spendingBentoAccent = w[1].accent,
                spendingBentoInk = w[1].ink,
                rewardsBentoBg = w[2].gradient.first(),
                rewardsBentoAccent = w[2].accent,
                rewardsBentoInk = w[2].ink,
                lavenderBentoBg = w[4].gradient.first(),
                lavenderBentoAccent = w[4].accent,
                goldAccent = Color(0xFF94A3B8),
                availableCreditWidget = w[0],
                spendingWidget = w[1],
                rewardsWidget = w[2],
                totalLimitWidget = w[3],
                annualFeesWidget = w[4],
                upcomingPaymentsWidget = w[5],
                aiInsightsWidget = w[6],
                cardFillBrush = Brush.linearGradient(
                    colors = listOf(Color(0xBF1E2530), Color(0xB3171C24), Color(0xBC1B222C)),
                    start = Offset(0f, 0f),
                    end = Offset(600f, 550f)
                ),
                cardBorderBrush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.22f),
                        Color(0xFF94A3B8).copy(alpha = 0.13f),
                        Color.White.copy(alpha = 0.08f)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(650f, 650f)
                ),
                cardHighlightBrush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.06f),
                        Color.Transparent,
                        Color(0x0A000000)
                    )
                ),
                cardShadowColor = Color(0xFF000000).copy(alpha = 0.64f),
                cardElevation = 12.dp,
                navDockFillBrush = Brush.linearGradient(
                    colors = listOf(Color(0xCC1E242F), Color(0xBF141920), Color(0xC7191F28))
                ),
                navDockBorderBrush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.24f),
                        Color(0xFF94A3B8).copy(alpha = 0.16f),
                        Color.White.copy(alpha = 0.10f)
                    )
                ),
                centerActionBg = Color(0xFF3B82F6),
                centerActionContent = Color.White,
                backdropGradient = listOf(Color(0xFF101318), Color(0xFF13171E), Color(0xFF171C24)),
                backdropBase = PremiumDarkBg,
                orbTopLeft = Color(0x183B82F6),
                orbTopRight = Color(0x157C3AED),
                orbCarouselHalo = Color(0x1F3B82F6),
                orbBottom = Color(0x121E293B)
            )
        }

        CardWiseThemeOption.MINT_FRESH -> {
            val w = buildLightWidgets(
                ink = Color(0xFF0D2818),
                subtleInk = Color(0xFF285139),
                heroColors = listOf(Color(0xFFA7EE99), Color(0xFFC3F5B4), Color(0xFFD9FBD4)),
                spendingColors = listOf(Color(0xFFC5E6FF), Color(0xFFD6EEFF)),
                rewardsColors = listOf(Color(0xFFFFDAC5), Color(0xFFFFE5D6)),
                limitColors = listOf(Color(0xFFD1FAE5), Color(0xFFE5FDF1)),
                feesColors = listOf(Color(0xFFE7DEFF), Color(0xFFF0EAFF)),
                paymentsColors = listOf(Color(0xFFFEF0B8), Color(0xFFFFF6D6)),
                aiColors = listOf(Color(0xFFE7DEFF), Color(0xFFD6EEFF))
            )
            CardWiseVisualStyle(
                option = option,
                isDark = false,
                isLiquidGlass = false,
                heroGradient = w[0].gradient,
                heroBorder = Color(0xFF8BD87E),
                heroInk = Color(0xFF0D2818),
                heroSubtleInk = Color(0xFF285139),
                heroInnerPillBg = Color.White.copy(alpha = 0.72f),
                spendingBentoBg = Color(0xFFC5E6FF),
                spendingBentoAccent = Color(0xFF0D5BD7),
                spendingBentoInk = Color(0xFF0D2440),
                rewardsBentoBg = Color(0xFFFFDAC5),
                rewardsBentoAccent = Color(0xFFD9531E),
                rewardsBentoInk = Color(0xFF35190D),
                lavenderBentoBg = Color(0xFFE7DEFF),
                lavenderBentoAccent = Color(0xFF6D28D9),
                goldAccent = Color(0xFFD97706),
                availableCreditWidget = w[0],
                spendingWidget = w[1],
                rewardsWidget = w[2],
                totalLimitWidget = w[3],
                annualFeesWidget = w[4],
                upcomingPaymentsWidget = w[5],
                aiInsightsWidget = w[6],
                cardFillBrush = Brush.verticalGradient(listOf(Color.White, Color(0xFFF6FBF6))),
                cardBorderBrush = Brush.linearGradient(
                    colors = listOf(Color.White, Color(0xFFD9E7DA), Color(0xFFC5DAC7)),
                    start = Offset(0f, 0f),
                    end = Offset(600f, 600f)
                ),
                cardHighlightBrush = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.75f), Color.Transparent, Color(0x0D0F8B5F))
                ),
                cardShadowColor = Color(0xFF1F5B3D).copy(alpha = 0.16f),
                cardElevation = 7.dp,
                navDockFillBrush = Brush.verticalGradient(listOf(Color(0xFAFFFFFF), Color(0xF5F1F8F2))),
                navDockBorderBrush = Brush.linearGradient(listOf(Color.White, Color(0xFFD2E4D4))),
                centerActionBg = Color(0xFF0E281B),
                centerActionContent = Color.White,
                backdropGradient = listOf(MintCreamBg, Color(0xFFF1F9F3), MintCreamBg),
                backdropBase = MintCreamBg,
                orbTopLeft = Color(0x4DA7EA9A),
                orbTopRight = Color(0x45C2E4FF),
                orbCarouselHalo = Color(0x26C2E4FF),
                orbBottom = Color(0x3DFFDFC8)
            )
        }

        CardWiseThemeOption.LIQUID_GLASS -> {
            val ink = LiquidGlassInk
            val subtle = LiquidGlassSubtle
            val heroW = GlassWidgetPalette(
                gradient = listOf(
                    Color(0xD8FFFFFF),
                    Color(0xB2E2EEFF),
                    Color(0xC8F5F9FF)
                ),
                borderColors = listOf(
                    Color(0xFFFFFFFF),
                    Color(0xD493C5FD),
                    Color(0xC4A5B4FC),
                    Color(0xFAFFFFFF)
                ),
                accent = Color(0xFF0284C7),
                secondaryAccent = Color(0xFF2563EB),
                ink = ink,
                subtleInk = subtle,
                innerSurface = Color(0xA8FFFFFF),
                shadowColor = Color(0xFF1E3A8A).copy(alpha = 0.14f)
            )
            val spendW = GlassWidgetPalette(
                gradient = listOf(
                    Color(0xD6FFFFFF),
                    Color(0xB0E5F0FF),
                    Color(0xC6F4F8FF)
                ),
                borderColors = listOf(
                    Color(0xFFFFFFFF),
                    Color(0xCC93C5FD),
                    Color(0xF5FFFFFF)
                ),
                accent = Color(0xFF1D4ED8),
                secondaryAccent = Color(0xFF0284C7),
                ink = Color(0xFF091426),
                subtleInk = Color(0xFF394D6B),
                innerSurface = Color(0xA6FFFFFF),
                shadowColor = Color(0xFF1E3A8A).copy(alpha = 0.13f)
            )
            val rewardW = GlassWidgetPalette(
                gradient = listOf(
                    Color(0xD6FFFFFF),
                    Color(0xB0FDE8F3),
                    Color(0xC6F4ECFF)
                ),
                borderColors = listOf(
                    Color(0xFFFFFFFF),
                    Color(0xC4F9A8D4),
                    Color(0xC0C4B5FD),
                    Color(0xF5FFFFFF)
                ),
                accent = Color(0xFFDB2777),
                secondaryAccent = Color(0xFF7C3AED),
                ink = Color(0xFF1E1024),
                subtleInk = Color(0xFF5A3D61),
                innerSurface = Color(0xA6FFFFFF),
                shadowColor = Color(0xFF4C1D95).copy(alpha = 0.13f)
            )
            val limitW = GlassWidgetPalette(
                gradient = listOf(
                    Color(0xD6FFFFFF),
                    Color(0xB0DFFCEB),
                    Color(0xC6E6F4FE)
                ),
                borderColors = listOf(
                    Color(0xFFFFFFFF),
                    Color(0xC46EE7B7),
                    Color(0xF5FFFFFF)
                ),
                accent = Color(0xFF059669),
                secondaryAccent = Color(0xFF0284C7),
                ink = Color(0xFF072118),
                subtleInk = Color(0xFF2D594B),
                innerSurface = Color(0xA6FFFFFF),
                shadowColor = Color(0xFF065F46).copy(alpha = 0.12f)
            )
            val feeW = GlassWidgetPalette(
                gradient = listOf(
                    Color(0xD6FFFFFF),
                    Color(0xB0EEEAFF),
                    Color(0xC6E5EAFF)
                ),
                borderColors = listOf(
                    Color(0xFFFFFFFF),
                    Color(0xC4A5B4FC),
                    Color(0xF5FFFFFF)
                ),
                accent = Color(0xFF6D28D9),
                secondaryAccent = Color(0xFF2563EB),
                ink = Color(0xFF17123B),
                subtleInk = Color(0xFF463F73),
                innerSurface = Color(0xA6FFFFFF),
                shadowColor = Color(0xFF312E81).copy(alpha = 0.13f)
            )
            val payW = GlassWidgetPalette(
                gradient = listOf(
                    Color(0xD6FFFFFF),
                    Color(0xB0FEF3C7),
                    Color(0xC6FFFBEB)
                ),
                borderColors = listOf(
                    Color(0xFFFFFFFF),
                    Color(0xC4FCD34D),
                    Color(0xF5FFFFFF)
                ),
                accent = Color(0xFFD97706),
                secondaryAccent = Color(0xFFF59E0B),
                ink = Color(0xFF291A06),
                subtleInk = Color(0xFF664C23),
                innerSurface = Color(0xA6FFFFFF),
                shadowColor = Color(0xFF78350F).copy(alpha = 0.12f)
            )
            val aiW = GlassWidgetPalette(
                gradient = listOf(
                    Color(0xD6FFFFFF),
                    Color(0xB0E3EBFF),
                    Color(0xC6E5F4FE)
                ),
                borderColors = listOf(
                    Color(0xFFFFFFFF),
                    Color(0xCC93C5FD),
                    Color(0xC0A5B4FC),
                    Color(0xF5FFFFFF)
                ),
                accent = Color(0xFF4F46E5),
                secondaryAccent = Color(0xFF0284C7),
                ink = ink,
                subtleInk = subtle,
                innerSurface = Color(0xA8FFFFFF),
                shadowColor = Color(0xFF1E3A8A).copy(alpha = 0.13f)
            )
            CardWiseVisualStyle(
                option = option,
                isDark = false,
                isLiquidGlass = true,
                heroGradient = heroW.gradient,
                heroBorder = Color(0xFFFFFFFF),
                heroInk = ink,
                heroSubtleInk = subtle,
                heroInnerPillBg = Color(0xA8FFFFFF),
                spendingBentoBg = Color(0xB0E6F0FF),
                spendingBentoAccent = Color(0xFF1D4ED8),
                spendingBentoInk = Color(0xFF091426),
                rewardsBentoBg = Color(0xB0FBE8F4),
                rewardsBentoAccent = Color(0xFFDB2777),
                rewardsBentoInk = Color(0xFF1E1024),
                lavenderBentoBg = Color(0xB0EDE9FE),
                lavenderBentoAccent = Color(0xFF6D28D9),
                goldAccent = Color(0xFFD97706),
                availableCreditWidget = heroW,
                spendingWidget = spendW,
                rewardsWidget = rewardW,
                totalLimitWidget = limitW,
                annualFeesWidget = feeW,
                upcomingPaymentsWidget = payW,
                aiInsightsWidget = aiW,
                cardFillBrush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xD6FFFFFF),
                        Color(0xB0E8F1FE),
                        Color(0xC6F7FAFF)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(720f, 640f)
                ),
                cardBorderBrush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFFFFFFF),
                        Color(0xCC93C5FD),
                        Color(0xBCC7D2FE),
                        Color(0xFAFFFFFF)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(700f, 700f)
                ),
                cardHighlightBrush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.42f),
                        Color.White.copy(alpha = 0.04f),
                        Color(0x1438BDF8)
                    )
                ),
                cardShadowColor = Color(0xFF1E3A8A).copy(alpha = 0.14f),
                cardElevation = 10.dp,
                navDockFillBrush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xCCFFFFFF),
                        Color(0xA6E0EEFF),
                        Color(0xBCF2F7FF)
                    )
                ),
                navDockBorderBrush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFCFFFFFF),
                        Color(0xC893C5FD),
                        Color(0xB8A5B4FC),
                        Color(0xFAFFFFFF)
                    )
                ),
                centerActionBg = Color(0xFF1D4ED8),
                centerActionContent = Color.White,
                backdropGradient = listOf(
                    Color(0xFFEAF1FB),
                    Color(0xFFDFEAFA),
                    Color(0xFFE6EFFC),
                    Color(0xFFF0F5FD)
                ),
                backdropBase = LiquidGlassBg,
                orbTopLeft = Color(0x7356C8FA),
                orbTopRight = Color(0x6398A2FA),
                orbCarouselHalo = Color(0x5E7AB5FB),
                orbBottom = Color(0x5C5EDCCF)
            )
        }

        CardWiseThemeOption.SUNSET_CORAL -> {
            val w = buildLightWidgets(
                ink = Color(0xFF2D140A),
                subtleInk = Color(0xFF6B3A26),
                heroColors = listOf(Color(0xFFFFC1A1), Color(0xFFFFD6BF), Color(0xFFFFEAB8)),
                spendingColors = listOf(Color(0xFFFFD9E3), Color(0xFFFFE8EE)),
                rewardsColors = listOf(Color(0xFFFEF0B8), Color(0xFFFFE4C4)),
                limitColors = listOf(Color(0xFFD1FAE5), Color(0xFFECFDF5)),
                feesColors = listOf(Color(0xFFFFE2D4), Color(0xFFFFEFE6)),
                paymentsColors = listOf(Color(0xFFFEF3C7), Color(0xFFFFFBEB)),
                aiColors = listOf(Color(0xFFFFE2D4), Color(0xFFFFD9E3))
            )
            CardWiseVisualStyle(
                option = option,
                isDark = false,
                isLiquidGlass = false,
                heroGradient = w[0].gradient,
                heroBorder = Color(0xFFF6A782),
                heroInk = Color(0xFF2D140A),
                heroSubtleInk = Color(0xFF6B3A26),
                heroInnerPillBg = Color.White.copy(alpha = 0.72f),
                spendingBentoBg = Color(0xFFFFD9E3),
                spendingBentoAccent = Color(0xFFE11D48),
                spendingBentoInk = Color(0xFF3A101E),
                rewardsBentoBg = Color(0xFFFEF0B8),
                rewardsBentoAccent = Color(0xFFB45309),
                rewardsBentoInk = Color(0xFF362105),
                lavenderBentoBg = Color(0xFFFFE2D4),
                lavenderBentoAccent = Color(0xFFEA580C),
                goldAccent = Color(0xFFD97706),
                availableCreditWidget = w[0],
                spendingWidget = w[1],
                rewardsWidget = w[2],
                totalLimitWidget = w[3],
                annualFeesWidget = w[4],
                upcomingPaymentsWidget = w[5],
                aiInsightsWidget = w[6],
                cardFillBrush = Brush.verticalGradient(listOf(Color.White, Color(0xFFFFF7F2))),
                cardBorderBrush = Brush.linearGradient(
                    colors = listOf(Color.White, Color(0xFFF5D8CA), Color(0xFFEBC3AF)),
                    start = Offset(0f, 0f),
                    end = Offset(600f, 600f)
                ),
                cardHighlightBrush = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.75f), Color.Transparent, Color(0x0DEA580C))
                ),
                cardShadowColor = Color(0xFF9A3412).copy(alpha = 0.16f),
                cardElevation = 7.dp,
                navDockFillBrush = Brush.verticalGradient(listOf(Color(0xFAFFFFFF), Color(0xF5FFF4EE))),
                navDockBorderBrush = Brush.linearGradient(listOf(Color.White, Color(0xFFF3CFC0))),
                centerActionBg = Color(0xFF9A3412),
                centerActionContent = Color.White,
                backdropGradient = listOf(SunsetBg, Color(0xFFFFF2EC), SunsetBg),
                backdropBase = SunsetBg,
                orbTopLeft = Color(0x4DFFBD9B),
                orbTopRight = Color(0x45FECDD3),
                orbCarouselHalo = Color(0x28FDBA74),
                orbBottom = Color(0x40FDE68A)
            )
        }

        CardWiseThemeOption.OCEAN_SKY -> {
            val w = buildLightWidgets(
                ink = Color(0xFF0A2138),
                subtleInk = Color(0xFF284F73),
                heroColors = listOf(Color(0xFF9AD8FF), Color(0xFFBBE7FF), Color(0xFFC8F7EA)),
                spendingColors = listOf(Color(0xFFD9DFFF), Color(0xFFE8ECFF)),
                rewardsColors = listOf(Color(0xFFBDF5E3), Color(0xFFDDFBF0)),
                limitColors = listOf(Color(0xFFDCF2FF), Color(0xFFECF8FF)),
                feesColors = listOf(Color(0xFFE0E7FF), Color(0xFFEDF2FF)),
                paymentsColors = listOf(Color(0xFFFEF3C7), Color(0xFFFFFBEB)),
                aiColors = listOf(Color(0xFFDCF2FF), Color(0xFFD9DFFF))
            )
            CardWiseVisualStyle(
                option = option,
                isDark = false,
                isLiquidGlass = false,
                heroGradient = w[0].gradient,
                heroBorder = Color(0xFF7EC5F4),
                heroInk = Color(0xFF0A2138),
                heroSubtleInk = Color(0xFF284F73),
                heroInnerPillBg = Color.White.copy(alpha = 0.72f),
                spendingBentoBg = Color(0xFFD9DFFF),
                spendingBentoAccent = Color(0xFF4F46E5),
                spendingBentoInk = Color(0xFF171A42),
                rewardsBentoBg = Color(0xFFBDF5E3),
                rewardsBentoAccent = Color(0xFF0F766E),
                rewardsBentoInk = Color(0xFF0C2E28),
                lavenderBentoBg = Color(0xFFDCF2FF),
                lavenderBentoAccent = Color(0xFF0284C7),
                goldAccent = Color(0xFFD97706),
                availableCreditWidget = w[0],
                spendingWidget = w[1],
                rewardsWidget = w[2],
                totalLimitWidget = w[3],
                annualFeesWidget = w[4],
                upcomingPaymentsWidget = w[5],
                aiInsightsWidget = w[6],
                cardFillBrush = Brush.verticalGradient(listOf(Color.White, Color(0xFFF3F8FF))),
                cardBorderBrush = Brush.linearGradient(
                    colors = listOf(Color.White, Color(0xFFCFE2FA), Color(0xFFBAD4F5)),
                    start = Offset(0f, 0f),
                    end = Offset(600f, 600f)
                ),
                cardHighlightBrush = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.75f), Color.Transparent, Color(0x0D0284C7))
                ),
                cardShadowColor = Color(0xFF0C4A6E).copy(alpha = 0.16f),
                cardElevation = 7.dp,
                navDockFillBrush = Brush.verticalGradient(listOf(Color(0xFAFFFFFF), Color(0xF5EFF6FF))),
                navDockBorderBrush = Brush.linearGradient(listOf(Color.White, Color(0xFFC8DFF9))),
                centerActionBg = Color(0xFF0C4A6E),
                centerActionContent = Color.White,
                backdropGradient = listOf(OceanBg, Color(0xFFEAF3FF), OceanBg),
                backdropBase = OceanBg,
                orbTopLeft = Color(0x4D7DD3FC),
                orbTopRight = Color(0x45A5B4FC),
                orbCarouselHalo = Color(0x28BAE6FD),
                orbBottom = Color(0x4099F6E4)
            )
        }

        CardWiseThemeOption.MIDNIGHT -> {
            val w = buildDarkWidgets()
            CardWiseVisualStyle(
                option = option,
                isDark = true,
                isLiquidGlass = false,
                heroGradient = listOf(Color(0xFF102D3B), Color(0xFF164352), Color(0xFF0F5A4B)),
                heroBorder = Color(0xFF33766D),
                heroInk = Color.White,
                heroSubtleInk = Color(0xFFB7E4D8),
                heroInnerPillBg = Color.White.copy(alpha = 0.14f),
                spendingBentoBg = Color(0xFF17304D),
                spendingBentoAccent = Color(0xFF60A5FA),
                spendingBentoInk = Color(0xFFE6F0FF),
                rewardsBentoBg = Color(0xFF31241D),
                rewardsBentoAccent = Color(0xFFFBBF24),
                rewardsBentoInk = Color(0xFFFFF3DC),
                lavenderBentoBg = Color(0xFF271F43),
                lavenderBentoAccent = Color(0xFFA78BFA),
                goldAccent = GoldLuxury,
                availableCreditWidget = w[0],
                spendingWidget = w[1],
                rewardsWidget = w[2],
                totalLimitWidget = w[3],
                annualFeesWidget = w[4],
                upcomingPaymentsWidget = w[5],
                aiInsightsWidget = w[6],
                cardFillBrush = Brush.verticalGradient(listOf(Color(0xFF17263A), Color(0xFF101B29))),
                cardBorderBrush = Brush.linearGradient(
                    colors = listOf(Color(0xFF395270), Color(0xFF24354B), Color(0xFF152233)),
                    start = Offset(0f, 0f),
                    end = Offset(600f, 600f)
                ),
                cardHighlightBrush = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.08f), Color.Transparent, Color.Black.copy(alpha = 0.18f))
                ),
                cardShadowColor = Color.Black.copy(alpha = 0.45f),
                cardElevation = 9.dp,
                navDockFillBrush = Brush.verticalGradient(listOf(Color(0xF519293D), Color(0xF5101B2A))),
                navDockBorderBrush = Brush.linearGradient(listOf(Color(0xFF3D5A7D), Color(0xFF223348))),
                centerActionBg = EmeraldBright,
                centerActionContent = Color(0xFF022C22),
                backdropGradient = listOf(NavyObsidian, Color(0xFF0B1626), NavyObsidian),
                backdropBase = NavyObsidian,
                orbTopLeft = Color(0x2E10B981),
                orbTopRight = Color(0x293B82F6),
                orbCarouselHalo = Color(0x1E10B981),
                orbBottom = Color(0x248B5CF6)
            )
        }
    }
}

val LocalCardWiseVisualStyle = staticCompositionLocalOf {
    buildVisualStyle(CardWiseThemeOption.PREMIUM_LIGHT)
}

@Composable
fun rememberPrefersReducedMotion(): Boolean {
    return remember {
        runCatching { !ValueAnimator.areAnimatorsEnabled() }.getOrDefault(false)
    }
}

@Composable
fun CardWiseTheme(
    themeMode: String = "PREMIUM_LIGHT",
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val resolvedOption = CardWiseThemeOption.resolve(themeMode, systemDark)
    val reducedMotion = rememberPrefersReducedMotion()
    val colorAnimSpec = tween<Color>(durationMillis = if (reducedMotion) 0 else 220)

    val baseScheme = remember(resolvedOption) {
        when (resolvedOption) {
            CardWiseThemeOption.PREMIUM_LIGHT -> PremiumLightColorScheme
            CardWiseThemeOption.PREMIUM_DARK -> PremiumDarkColorScheme
            CardWiseThemeOption.MINT_FRESH -> MintFreshColorScheme
            CardWiseThemeOption.LIQUID_GLASS -> LiquidGlassColorScheme
            CardWiseThemeOption.SUNSET_CORAL -> SunsetCoralColorScheme
            CardWiseThemeOption.OCEAN_SKY -> OceanSkyColorScheme
            CardWiseThemeOption.MIDNIGHT -> MidnightDarkColorScheme
        }
    }

    val visualStyle = remember(resolvedOption) {
        buildVisualStyle(resolvedOption)
    }

    val activeShapes = CardWiseShapes

    val animBg by animateColorAsState(baseScheme.background, colorAnimSpec, label = "theme_bg")
    val animOnBg by animateColorAsState(baseScheme.onBackground, colorAnimSpec, label = "theme_on_bg")
    val animSurface by animateColorAsState(baseScheme.surface, colorAnimSpec, label = "theme_surface")
    val animOnSurface by animateColorAsState(baseScheme.onSurface, colorAnimSpec, label = "theme_on_surface")
    val animPrimary by animateColorAsState(baseScheme.primary, colorAnimSpec, label = "theme_primary")
    val animPrimaryContainer by animateColorAsState(baseScheme.primaryContainer, colorAnimSpec, label = "theme_primary_c")
    val animSecondary by animateColorAsState(baseScheme.secondary, colorAnimSpec, label = "theme_secondary")
    val animSecondaryContainer by animateColorAsState(baseScheme.secondaryContainer, colorAnimSpec, label = "theme_secondary_c")
    val animTertiary by animateColorAsState(baseScheme.tertiary, colorAnimSpec, label = "theme_tertiary")
    val animTertiaryContainer by animateColorAsState(baseScheme.tertiaryContainer, colorAnimSpec, label = "theme_tertiary_c")

    val colorScheme = remember(
        baseScheme, animBg, animOnBg, animSurface, animOnSurface,
        animPrimary, animPrimaryContainer, animSecondary, animSecondaryContainer,
        animTertiary, animTertiaryContainer
    ) {
        if (animBg == baseScheme.background &&
            animOnBg == baseScheme.onBackground &&
            animSurface == baseScheme.surface &&
            animOnSurface == baseScheme.onSurface &&
            animPrimary == baseScheme.primary &&
            animPrimaryContainer == baseScheme.primaryContainer &&
            animSecondary == baseScheme.secondary &&
            animSecondaryContainer == baseScheme.secondaryContainer &&
            animTertiary == baseScheme.tertiary &&
            animTertiaryContainer == baseScheme.tertiaryContainer
        ) {
            baseScheme
        } else {
            baseScheme.copy(
                background = animBg,
                onBackground = animOnBg,
                surface = animSurface,
                onSurface = animOnSurface,
                primary = animPrimary,
                primaryContainer = animPrimaryContainer,
                secondary = animSecondary,
                secondaryContainer = animSecondaryContainer,
                tertiary = animTertiary,
                tertiaryContainer = animTertiaryContainer
            )
        }
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = findWindowFromContext(view.context)
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !visualStyle.isDark
                controller.isAppearanceLightNavigationBars = !visualStyle.isDark
            }
        }
    }

    CompositionLocalProvider(LocalCardWiseVisualStyle provides visualStyle) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = CardWiseTypography,
            shapes = activeShapes
        ) {
            CompositionLocalProvider(LocalContentColor provides colorScheme.onBackground) {
                content()
            }
        }
    }
}

private tailrec fun findWindowFromContext(context: Context): android.view.Window? = when (context) {
    is Activity -> context.window
    is ContextWrapper -> findWindowFromContext(context.baseContext)
    else -> null
}

@Composable
fun CardWiseBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val style = LocalCardWiseVisualStyle.current
    val reducedMotion = rememberPrefersReducedMotion()
    val animSpec = tween<Color>(durationMillis = if (reducedMotion) 0 else 280)

    val bgTop by animateColorAsState(style.backdropGradient.first(), animSpec, label = "backdrop_top")
    val bgUpperMid by animateColorAsState(
        style.backdropGradient.getOrElse(1) { style.backdropGradient.first() },
        animSpec,
        label = "backdrop_upper_mid"
    )
    val bgLowerMid by animateColorAsState(
        style.backdropGradient.getOrElse(2) { bgUpperMid },
        animSpec,
        label = "backdrop_lower_mid"
    )
    val bgBottom by animateColorAsState(style.backdropGradient.last(), animSpec, label = "backdrop_bottom")
    val orbTL by animateColorAsState(style.orbTopLeft, animSpec, label = "orb_tl")
    val orbTR by animateColorAsState(style.orbTopRight, animSpec, label = "orb_tr")
    val orbHalo by animateColorAsState(style.orbCarouselHalo, animSpec, label = "orb_halo")
    val orbBot by animateColorAsState(style.orbBottom, animSpec, label = "orb_bot")

    val bgBrush = remember(bgTop, bgUpperMid, bgLowerMid, bgBottom) {
        Brush.verticalGradient(listOf(bgTop, bgUpperMid, bgLowerMid, bgBottom))
    }
    val isCrystalLiquidGlass = style.option == CardWiseThemeOption.LIQUID_GLASS

    // Soft multi-stop atmospheric gradients cached in drawWithCache replace the full-screen
    // 50dp RenderEffect blur pass, preserving identical Liquid Glass depth with minimal GPU load.
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgBrush)
    ) {
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val w = size.width
                    val h = size.height

                    val tlCenter = Offset(w * 0.14f, h * 0.10f)
                    val tlRadius = w * (if (isCrystalLiquidGlass) 1.05f else 0.96f)
                    val tlBrush = Brush.radialGradient(
                        0f to orbTL,
                        0.45f to orbTL.copy(alpha = orbTL.alpha * 0.55f),
                        0.78f to orbTL.copy(alpha = orbTL.alpha * 0.16f),
                        1f to Color.Transparent,
                        center = tlCenter,
                        radius = tlRadius
                    )

                    val trCenter = Offset(w * 0.88f, h * 0.18f)
                    val trRadius = w * (if (isCrystalLiquidGlass) 1.00f else 0.90f)
                    val trBrush = Brush.radialGradient(
                        0f to orbTR,
                        0.45f to orbTR.copy(alpha = orbTR.alpha * 0.52f),
                        0.78f to orbTR.copy(alpha = orbTR.alpha * 0.15f),
                        1f to Color.Transparent,
                        center = trCenter,
                        radius = trRadius
                    )

                    val haloCenter = Offset(w * 0.50f, h * 0.34f)
                    val haloRadius = w * (if (isCrystalLiquidGlass) 0.98f else 0.88f)
                    val haloBrush = Brush.radialGradient(
                        0f to orbHalo,
                        0.50f to orbHalo.copy(alpha = orbHalo.alpha * 0.45f),
                        1f to Color.Transparent,
                        center = haloCenter,
                        radius = haloRadius
                    )

                    val botCenter = Offset(w * 0.28f, h * 0.84f)
                    val botRadius = w * (if (isCrystalLiquidGlass) 1.02f else 0.94f)
                    val botBrush = Brush.radialGradient(
                        0f to orbBot,
                        0.48f to orbBot.copy(alpha = orbBot.alpha * 0.50f),
                        1f to Color.Transparent,
                        center = botCenter,
                        radius = botRadius
                    )

                    val ribbonCenter = Offset(w * 0.50f, h * 0.48f)
                    val ribbonRadius = w * 1.15f
                    val ribbonBrush = if (isCrystalLiquidGlass) {
                        Brush.radialGradient(
                            0f to Color(0x2E818CF8),
                            0.42f to Color(0x284CC3FA),
                            0.74f to Color(0x1438BDF8),
                            1f to Color.Transparent,
                            center = ribbonCenter,
                            radius = ribbonRadius
                        )
                    } else null

                    val depthCenter = Offset(w * 0.84f, h * 0.66f)
                    val depthRadius = w * 0.82f
                    val depthBrush = if (isCrystalLiquidGlass) {
                        Brush.radialGradient(
                            0f to Color(0x3B8B5CF6),
                            0.45f to Color(0x2238BDF8),
                            0.78f to Color(0x0E38BDF8),
                            1f to Color.Transparent,
                            center = depthCenter,
                            radius = depthRadius
                        )
                    } else null

                    onDrawBehind {
                        drawCircle(brush = tlBrush, radius = tlRadius, center = tlCenter)
                        drawCircle(brush = trBrush, radius = trRadius, center = trCenter)
                        drawCircle(brush = haloBrush, radius = haloRadius, center = haloCenter)
                        drawCircle(brush = botBrush, radius = botRadius, center = botCenter)
                        if (ribbonBrush != null && depthBrush != null) {
                            drawCircle(brush = ribbonBrush, radius = ribbonRadius, center = ribbonCenter)
                            drawCircle(brush = depthBrush, radius = depthRadius, center = depthCenter)
                        }
                    }
                }
        )
        content()
    }
}

/**
 * Tactile iOS-style 3D press scale + micro-tilt for interactive glass cards & tiles.
 */
@Composable
fun Modifier.pressableGlassScale(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.976f
): Modifier {
    val style = LocalCardWiseVisualStyle.current
    val reducedMotion = rememberPrefersReducedMotion()
    val pressed by interactionSource.collectIsPressedAsState()
    val duration = CardWiseMotion.duration(CardWiseMotion.FastMs, reducedMotion)
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) pressedScale else 1f,
        animationSpec = tween(durationMillis = duration, easing = CardWiseMotion.EnterEasing),
        label = "glass_press_scale"
    )
    val tiltX by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion && style.isAppleLiquidGlass) -2.2f else 0f,
        animationSpec = tween(durationMillis = duration, easing = CardWiseMotion.EnterEasing),
        label = "glass_press_tilt"
    )
    return this.graphicsLayer {
        cameraDistance = 14f * density
        scaleX = scale
        scaleY = scale
        rotationX = tiltX
    }
}

/**
 * Draws realistic Apple-style 3D optical glass reflections: convex dome specular catchlight,
 * diagonal crystal refraction streak, bottom-right caustic bounce, and dual-bevel glass thickness.
 *
 * Uses [drawWithCache] so outlines, Paths, Brushes, and Strokes are allocated once per size/shape
 * change and replayed at 120Hz with zero per-frame allocations.
 */
fun Modifier.appleLiquidGlassOptics(
    shape: Shape,
    accent: Color = Color(0xFF38BDF8),
    isInnerLayer: Boolean = false,
    isDark: Boolean = false,
    tier: GlassMaterialTier = if (isInnerLayer) GlassMaterialTier.CLEAR_GLASS else GlassMaterialTier.FROSTED_GLASS
): Modifier = this.drawWithCache {
    val outline = shape.createOutline(size, layoutDirection, this)
    if (outline !is Outline.Rounded) {
        return@drawWithCache onDrawWithContent { drawContent() }
    }

    val rr = outline.roundRect
    val lensAlpha = when {
        isDark && tier == GlassMaterialTier.ELEVATED_GLASS -> 0.11f
        isDark && tier == GlassMaterialTier.CLEAR_GLASS -> 0.09f
        isDark -> 0.065f
        tier == GlassMaterialTier.ELEVATED_GLASS -> 0.64f
        tier == GlassMaterialTier.CLEAR_GLASS -> 0.56f
        else -> 0.46f
    }
    val streakAlpha = when {
        isDark && tier == GlassMaterialTier.ELEVATED_GLASS -> 0.045f
        isDark -> 0.025f
        tier == GlassMaterialTier.ELEVATED_GLASS -> 0.26f
        else -> 0.18f
    }
    val causticAlpha = when {
        isDark && tier == GlassMaterialTier.ELEVATED_GLASS -> 0.07f
        isDark -> 0.045f
        tier == GlassMaterialTier.ELEVATED_GLASS -> 0.34f
        tier == GlassMaterialTier.CLEAR_GLASS -> 0.28f
        else -> 0.24f
    }

    val corner = rr.topLeftCornerRadius
    val lensBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = lensAlpha),
            Color.White.copy(alpha = if (isDark) 0.015f else 0.14f),
            Color.Transparent
        ),
        start = Offset.Zero,
        end = Offset(size.width * 0.68f, size.height * 0.55f)
    )
    val streakBrush = Brush.linearGradient(
        colors = listOf(
            Color.Transparent,
            Color.White.copy(alpha = streakAlpha),
            Color.Transparent
        ),
        start = Offset(size.width * 0.18f, 0f),
        end = Offset(size.width * 0.85f, size.height * 0.72f)
    )
    val causticBrush = Brush.radialGradient(
        colors = listOf(
            Color.White.copy(alpha = causticAlpha),
            if (isDark) Color(0xFFCBD5E1).copy(alpha = 0.025f) else accent.copy(alpha = 0.09f),
            Color.Transparent
        ),
        center = Offset(size.width * 0.88f, size.height * 0.92f),
        radius = maxOf(size.width, size.height) * 0.65f
    )

    val inset = if (isInnerLayer || tier == GlassMaterialTier.CLEAR_GLASS) 1.dp.toPx() else 1.45.dp.toPx()
    val innerRr = RoundRect(
        left = inset,
        top = inset,
        right = (size.width - inset).coerceAtLeast(inset),
        bottom = (size.height - inset).coerceAtLeast(inset),
        topLeftCornerRadius = CornerRadius(
            (rr.topLeftCornerRadius.x - inset).coerceAtLeast(0f),
            (rr.topLeftCornerRadius.y - inset).coerceAtLeast(0f)
        ),
        topRightCornerRadius = CornerRadius(
            (rr.topRightCornerRadius.x - inset).coerceAtLeast(0f),
            (rr.topRightCornerRadius.y - inset).coerceAtLeast(0f)
        ),
        bottomRightCornerRadius = CornerRadius(
            (rr.bottomRightCornerRadius.x - inset).coerceAtLeast(0f),
            (rr.bottomRightCornerRadius.y - inset).coerceAtLeast(0f)
        ),
        bottomLeftCornerRadius = CornerRadius(
            (rr.bottomLeftCornerRadius.x - inset).coerceAtLeast(0f),
            (rr.bottomLeftCornerRadius.y - inset).coerceAtLeast(0f)
        )
    )
    val innerPath = Path().apply { addRoundRect(innerRr) }
    val rimStartAlpha = when {
        isDark && tier == GlassMaterialTier.ELEVATED_GLASS -> 0.24f
        isDark -> 0.17f
        tier == GlassMaterialTier.ELEVATED_GLASS -> 0.98f
        tier == GlassMaterialTier.CLEAR_GLASS -> 0.92f
        else -> 0.88f
    }
    val rimEndAlpha = when {
        isDark && tier == GlassMaterialTier.ELEVATED_GLASS -> 0.11f
        isDark -> 0.08f
        tier == GlassMaterialTier.ELEVATED_GLASS -> 0.72f
        else -> 0.56f
    }
    val rimBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = rimStartAlpha),
            Color.White.copy(alpha = if (isDark) 0.025f else 0.18f),
            if (isDark) Color(0xFFCBD5E1).copy(alpha = 0.09f) else Color(0xFF1E3A8A).copy(alpha = 0.14f),
            Color.White.copy(alpha = rimEndAlpha)
        ),
        start = Offset.Zero,
        end = Offset(size.width, size.height)
    )
    val rimStroke = Stroke(width = if (isInnerLayer) 0.9.dp.toPx() else 1.2.dp.toPx())

    onDrawWithContent {
        drawRoundRect(brush = lensBrush, cornerRadius = corner)
        drawRoundRect(brush = streakBrush, cornerRadius = corner)
        drawRoundRect(brush = causticBrush, cornerRadius = corner)
        drawContent()
        drawPath(path = innerPath, brush = rimBrush, style = rimStroke)
    }
}

private fun resolveTierElevation(baseElevation: Dp, tier: GlassMaterialTier, isGlass: Boolean): Dp {
    if (!isGlass) return baseElevation
    return when (tier) {
        GlassMaterialTier.CLEAR_GLASS -> (baseElevation - 4.dp).coerceAtLeast(2.dp)
        GlassMaterialTier.FROSTED_GLASS -> baseElevation
        GlassMaterialTier.ELEVATED_GLASS -> baseElevation + 2.dp
    }
}

@Composable
fun Modifier.livelyCardSurface(
    shape: Shape = RoundedCornerShape(24.dp),
    borderWidth: Dp = 1.2.dp,
    tier: GlassMaterialTier = GlassMaterialTier.FROSTED_GLASS
): Modifier {
    val style = LocalCardWiseVisualStyle.current
    val resolvedElevation = resolveTierElevation(style.cardElevation, tier, style.isAppleLiquidGlass)
    val resolvedBorderWidth = if (style.isAppleLiquidGlass && tier == GlassMaterialTier.ELEVATED_GLASS) {
        borderWidth + 0.25.dp
    } else {
        borderWidth
    }
    val base = this
        .shadow(
            elevation = resolvedElevation,
            shape = shape,
            ambientColor = style.cardShadowColor,
            spotColor = style.cardShadowColor
        )
        .clip(shape)
        .background(style.cardFillBrush)
        .background(style.cardHighlightBrush)
        .border(resolvedBorderWidth, style.cardBorderBrush, shape)

    return if (style.isAppleLiquidGlass) {
        base.appleLiquidGlassOptics(
            shape = shape,
            accent = style.availableCreditWidget.accent,
            isInnerLayer = false,
            isDark = style.isDark,
            tier = tier
        )
    } else {
        base
    }
}

@Composable
fun Modifier.lively3dBentoSurface(
    fillBrush: Brush,
    shape: Shape = RoundedCornerShape(24.dp),
    borderBrush: Brush? = null,
    borderWidth: Dp = 1.25.dp,
    elevation: Dp? = null,
    tier: GlassMaterialTier = GlassMaterialTier.FROSTED_GLASS
): Modifier {
    val style = LocalCardWiseVisualStyle.current
    val resolvedBorder = borderBrush ?: style.cardBorderBrush
    val resolvedElevation = elevation ?: resolveTierElevation(style.cardElevation + 1.dp, tier, style.isAppleLiquidGlass)
    val base = this
        .shadow(
            elevation = resolvedElevation,
            shape = shape,
            ambientColor = style.cardShadowColor,
            spotColor = style.cardShadowColor
        )
        .clip(shape)
        .background(fillBrush)
        .background(style.cardHighlightBrush)
        .border(borderWidth, resolvedBorder, shape)

    return if (style.isAppleLiquidGlass) {
        base.appleLiquidGlassOptics(
            shape = shape,
            accent = style.availableCreditWidget.accent,
            isInnerLayer = false,
            isDark = style.isDark,
            tier = tier
        )
    } else {
        base
    }
}

@Composable
fun Modifier.livelyTintedGlassSurface(
    palette: GlassWidgetPalette,
    shape: Shape = RoundedCornerShape(24.dp),
    borderWidth: Dp = 1.25.dp,
    elevation: Dp? = null,
    tier: GlassMaterialTier = GlassMaterialTier.FROSTED_GLASS
): Modifier {
    val style = LocalCardWiseVisualStyle.current
    val resolvedElevation = elevation ?: resolveTierElevation(style.cardElevation + 1.dp, tier, style.isAppleLiquidGlass)
    val resolvedBorderWidth = if (style.isAppleLiquidGlass && tier == GlassMaterialTier.ELEVATED_GLASS) {
        borderWidth + 0.25.dp
    } else {
        borderWidth
    }
    val fillBrush = remember(palette.gradient) {
        Brush.linearGradient(
            colors = palette.gradient,
            start = Offset(0f, 0f),
            end = Offset(750f, 650f)
        )
    }
    val borderBrush = remember(palette.borderColors) {
        Brush.linearGradient(
            colors = palette.borderColors,
            start = Offset(0f, 0f),
            end = Offset(750f, 650f)
        )
    }
    val base = this
        .shadow(
            elevation = resolvedElevation,
            shape = shape,
            ambientColor = palette.shadowColor,
            spotColor = palette.shadowColor
        )
        .clip(shape)
        .background(fillBrush)
        .background(style.cardHighlightBrush)
        .border(
            width = resolvedBorderWidth,
            brush = borderBrush,
            shape = shape
        )

    return if (style.isAppleLiquidGlass) {
        base.appleLiquidGlassOptics(
            shape = shape,
            accent = palette.accent,
            isInnerLayer = false,
            isDark = style.isDark,
            tier = tier
        )
    } else {
        base
    }
}

@Composable
fun Modifier.livelyInnerGlassSurface(
    shape: Shape = RoundedCornerShape(16.dp),
    tintColor: Color? = null,
    accentColor: Color? = null,
    tier: GlassMaterialTier = GlassMaterialTier.CLEAR_GLASS
): Modifier {
    val style = LocalCardWiseVisualStyle.current
    val resolvedAccent = accentColor ?: style.availableCreditWidget.accent
    if (!style.isAppleLiquidGlass) {
        val bg = tintColor ?: style.heroInnerPillBg
        return this
            .clip(shape)
            .background(bg)
            .border(0.8.dp, resolvedAccent.copy(alpha = if (style.isDark) 0.22f else 0.14f), shape)
    }

    val glassFill = remember(style.isDark, tintColor, tier) {
        if (style.isDark) {
            val baseDark = tintColor ?: Color(0xFF171C24)
            Brush.linearGradient(
                colors = listOf(
                    Color(0xFF222A35).copy(alpha = if (tier == GlassMaterialTier.CLEAR_GLASS) 0.72f else 0.82f),
                    baseDark.copy(alpha = if (tier == GlassMaterialTier.CLEAR_GLASS) 0.66f else 0.76f),
                    Color(0xFF141820).copy(alpha = if (tier == GlassMaterialTier.CLEAR_GLASS) 0.72f else 0.82f)
                ),
                start = Offset(0f, 0f),
                end = Offset(420f, 360f)
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (tier == GlassMaterialTier.CLEAR_GLASS) 0.72f else 0.82f),
                    (tintColor ?: Color(0xFFF3F7FE)).copy(alpha = if (tier == GlassMaterialTier.CLEAR_GLASS) 0.56f else 0.68f),
                    Color.White.copy(alpha = if (tier == GlassMaterialTier.CLEAR_GLASS) 0.68f else 0.78f)
                ),
                start = Offset(0f, 0f),
                end = Offset(420f, 360f)
            )
        }
    }

    val borderBrush = remember(style.isDark, resolvedAccent) {
        if (style.isDark) {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.24f),
                    Color(0xFF94A3B8).copy(alpha = 0.16f),
                    Color.White.copy(alpha = 0.10f)
                )
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.98f),
                    resolvedAccent.copy(alpha = 0.30f),
                    Color.White.copy(alpha = 0.86f)
                )
            )
        }
    }

    // Nested glass wells sit flush inside frosted cards without casting a dark shadow band through translucent content.
    return this
        .clip(shape)
        .background(glassFill)
        .border(
            width = 1.dp,
            brush = borderBrush,
            shape = shape
        )
        .appleLiquidGlassOptics(
            shape = shape,
            accent = resolvedAccent,
            isInnerLayer = true,
            isDark = style.isDark,
            tier = tier
        )
}

@Composable
fun CardWiseVisualStyle.drawerFrostedContainerColor(): Color = when {
    isDark -> Color(0xF5141A24)
    isAppleLiquidGlass -> Color(0xF5F4F8FF)
    else -> Color(0xFAFFFFFF)
}

@Composable
fun CardWiseVisualStyle.drawerScrimColor(): Color = when {
    isDark -> Color.Black.copy(alpha = 0.66f)
    else -> Color(0xFF0F172A).copy(alpha = 0.44f)
}

@Composable
fun Modifier.livelyFrostedDrawerSurface(
    shape: Shape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp)
): Modifier {
    val style = LocalCardWiseVisualStyle.current
    val fillBrush = when {
        style.isDark -> Brush.verticalGradient(
            listOf(Color(0xF7161C26), Color(0xF511161F), Color(0xF7151B25))
        )
        style.isAppleLiquidGlass -> Brush.verticalGradient(
            listOf(Color(0xF7FAFCFF), Color(0xF5F1F6FF), Color(0xF7F6FAFF))
        )
        else -> Brush.verticalGradient(
            listOf(Color(0xFCFFFFFF), Color(0xFAF7F9FC))
        )
    }
    val borderBrush = if (style.isDark) {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.22f),
                Color(0xFF94A3B8).copy(alpha = 0.14f),
                Color.White.copy(alpha = 0.10f)
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.96f),
                Color(0xFF93C5FD).copy(alpha = 0.36f),
                Color.White.copy(alpha = 0.85f)
            )
        )
    }
    return this
        .shadow(
            elevation = if (style.isDark) 24.dp else 20.dp,
            shape = shape,
            ambientColor = style.cardShadowColor,
            spotColor = style.cardShadowColor
        )
        .clip(shape)
        .background(fillBrush)
        .border(1.1.dp, borderBrush, shape)
}
