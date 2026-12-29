package com.example.domain

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb

@Immutable
data class WalletColorPreset(
    val id: String,
    val name: String,
    val hex: String,
    val argb: Long,
    val isMetallicFinish: Boolean = false
) {
    val color: Color get() = Color(argb)
}

@Immutable
data class WalletMaterialStyle(
    val baseColor: Color,
    val surfaceTop: Color,
    val surfaceMid: Color,
    val surfaceBottom: Color,
    val backWallTop: Color,
    val backWallBottom: Color,
    val stitchColor: Color,
    val rimHighlightColor: Color,
    val rimShadowColor: Color,
    val wordmarkColor: Color,
    val claspTop: Color,
    val claspBottom: Color,
    val claspIconColor: Color,
    val isLightMaterial: Boolean,
    val isMetallicFinish: Boolean
)

/**
 * Curated physical card-holder palette and per-card persistence for CardWise's wallet sleeve.
 *
 * Scoped strictly to the wallet card-holder widget — never mutates app-wide MaterialTheme colors
 * or original uploaded credit card artwork.
 */
object WalletColorPalette {
    val DEFAULT_COLOR_ARGB: Long = 0xFF17243BL

    val presets: List<WalletColorPreset> = listOf(
        WalletColorPreset("midnight_navy", "Midnight Navy", "#17243B", 0xFF17243BL),
        WalletColorPreset("emerald", "Emerald", "#173F3A", 0xFF173F3AL),
        WalletColorPreset("royal_plum", "Royal Plum", "#39334E", 0xFF39334EL),
        WalletColorPreset("slate_blue", "Slate Blue", "#263B52", 0xFF263B52L),
        WalletColorPreset("mocha", "Mocha", "#49372F", 0xFF49372FL),
        WalletColorPreset("graphite", "Graphite", "#343638", 0xFF343638L),
        WalletColorPreset("ocean_teal", "Ocean Teal", "#174D65", 0xFF174D65L),
        WalletColorPreset("burgundy", "Burgundy", "#68434B", 0xFF68434BL),
        WalletColorPreset("silver_titanium", "Silver Titanium", "#B9C2CA", 0xFFB9C2CAL, isMetallicFinish = true),
        WalletColorPreset("champagne_gold", "Champagne Gold", "#C5A46D", 0xFFC5A46DL, isMetallicFinish = true),
        WalletColorPreset("warm_sand", "Warm Sand", "#C5B9AC", 0xFFC5B9ACL, isMetallicFinish = true),
        WalletColorPreset("forest_green", "Forest Green", "#273B38", 0xFF273B38L)
    )

    fun findPreset(argb: Long): WalletColorPreset? {
        val masked = (argb and 0x00FFFFFFL) or 0xFF000000L
        return presets.firstOrNull { ((it.argb and 0x00FFFFFFL) or 0xFF000000L) == masked }
    }

    fun formatHex(argb: Long): String {
        val rgb = (argb and 0x00FFFFFFL).toInt()
        return String.format("#%06X", rgb)
    }

    fun parseHex(raw: String): Long? {
        val cleaned = raw.trim().removePrefix("#").uppercase()
        if (cleaned.length != 6) return null
        val rgb = cleaned.toLongOrNull(16) ?: return null
        return 0xFF000000L or rgb
    }

    fun resolveLabel(argb: Long): String = findPreset(argb)?.name ?: "Custom"

    /**
     * Derives realistic leather / brushed-metal shading, readable perimeter stitching, wordmark ink,
     * and harmonious clasp contrast for any preset or custom color.
     */
    fun computeMaterialStyle(argb: Long): WalletMaterialStyle {
        val base = Color(argb or 0xFF000000L)
        val preset = findPreset(argb)
        val lum = base.luminance()
        val isLight = lum > 0.36f
        val isMetallic = preset?.isMetallicFinish == true || isLight

        // Restrained tonal depth: subtle physical bevel, zero flashy glow
        val surfaceTop = if (isLight) {
            lerp(base, Color.White, if (isMetallic) 0.16f else 0.10f)
        } else {
            lerp(base, Color.White, 0.085f)
        }
        val surfaceMid = base
        val surfaceBottom = if (isLight) {
            lerp(base, Color(0xFF23272F), if (isMetallic) 0.13f else 0.11f)
        } else {
            lerp(base, Color.Black, 0.24f)
        }

        val backWallTop = if (isLight) {
            lerp(base, Color(0xFF1F242C), 0.56f)
        } else {
            lerp(base, Color.Black, 0.48f)
        }
        val backWallBottom = lerp(backWallTop, Color.Black, 0.35f)

        val stitchColor = if (isLight) {
            lerp(base, Color(0xFF1F2937), 0.46f).copy(alpha = 0.38f)
        } else {
            Color.White.copy(alpha = 0.24f)
        }

        val rimHighlightColor = if (isLight) {
            Color.White.copy(alpha = 0.56f)
        } else {
            Color.White.copy(alpha = 0.22f)
        }
        val rimShadowColor = Color.Black.copy(alpha = if (isLight) 0.22f else 0.34f)

        val wordmarkColor = if (isLight) {
            Color(0xFF161C26).copy(alpha = 0.92f)
        } else {
            Color.White.copy(alpha = 0.95f)
        }

        // Clasp color: classic emerald leather accent for most tones; brushed dark graphite or warm bronze
        // when the wallet body itself is green/teal so the clasp stands out cleanly.
        val isGreenishBody = isGreenOrTealTone(base)
        val (claspTop, claspBottom, claspIcon) = when {
            isGreenishBody && !isLight -> Triple(
                Color(0xFFC9AA74),
                Color(0xFFA98850),
                Color(0xFF1A1F26)
            )
            isLight -> Triple(
                Color(0xFF1E293B),
                Color(0xFF0F172A),
                Color.White
            )
            else -> Triple(
                Color(0xFF0A855C),
                Color(0xFF066A48),
                Color.White
            )
        }

        return WalletMaterialStyle(
            baseColor = base,
            surfaceTop = surfaceTop,
            surfaceMid = surfaceMid,
            surfaceBottom = surfaceBottom,
            backWallTop = backWallTop,
            backWallBottom = backWallBottom,
            stitchColor = stitchColor,
            rimHighlightColor = rimHighlightColor,
            rimShadowColor = rimShadowColor,
            wordmarkColor = wordmarkColor,
            claspTop = claspTop,
            claspBottom = claspBottom,
            claspIconColor = claspIcon,
            isLightMaterial = isLight,
            isMetallicFinish = isMetallic
        )
    }

    fun lerpMaterialStyle(a: WalletMaterialStyle, b: WalletMaterialStyle, fraction: Float): WalletMaterialStyle {
        val f = fraction.coerceIn(0f, 1f)
        return WalletMaterialStyle(
            baseColor = lerp(a.baseColor, b.baseColor, f),
            surfaceTop = lerp(a.surfaceTop, b.surfaceTop, f),
            surfaceMid = lerp(a.surfaceMid, b.surfaceMid, f),
            surfaceBottom = lerp(a.surfaceBottom, b.surfaceBottom, f),
            backWallTop = lerp(a.backWallTop, b.backWallTop, f),
            backWallBottom = lerp(a.backWallBottom, b.backWallBottom, f),
            stitchColor = lerp(a.stitchColor, b.stitchColor, f),
            rimHighlightColor = lerp(a.rimHighlightColor, b.rimHighlightColor, f),
            rimShadowColor = lerp(a.rimShadowColor, b.rimShadowColor, f),
            wordmarkColor = lerp(a.wordmarkColor, b.wordmarkColor, f),
            claspTop = lerp(a.claspTop, b.claspTop, f),
            claspBottom = lerp(a.claspBottom, b.claspBottom, f),
            claspIconColor = lerp(a.claspIconColor, b.claspIconColor, f),
            isLightMaterial = if (f < 0.5f) a.isLightMaterial else b.isLightMaterial,
            isMetallicFinish = if (f < 0.5f) a.isMetallicFinish else b.isMetallicFinish
        )
    }

    private fun isGreenOrTealTone(color: Color): Boolean {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(color.toArgb(), hsv)
        val hue = hsv[0]
        val sat = hsv[1]
        return sat > 0.18f && hue in 120f..205f
    }
}

/**
 * Local per-card wallet color preferences backed by SharedPreferences.
 */
object WalletColorPreferences {
    private const val PREFS_NAME = "cardwise_wallet_colors_prefs"
    private const val KEY_PREFIX = "card_wallet_color_"

    fun getAllCardColors(context: Context?): Map<String, Long> {
        if (context == null) return emptyMap()
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val result = mutableMapOf<String, Long>()
        for ((key, value) in prefs.all) {
            if (key.startsWith(KEY_PREFIX) && value is String) {
                val cardId = key.removePrefix(KEY_PREFIX)
                val parsed = WalletColorPalette.parseHex(value)
                if (cardId.isNotBlank() && parsed != null) {
                    result[cardId] = parsed
                }
            }
        }
        return result
    }

    fun getCardColor(context: Context?, cardId: String): Long {
        if (context == null || cardId.isBlank()) return WalletColorPalette.DEFAULT_COLOR_ARGB
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getString("$KEY_PREFIX$cardId", null) ?: return WalletColorPalette.DEFAULT_COLOR_ARGB
        return WalletColorPalette.parseHex(saved) ?: WalletColorPalette.DEFAULT_COLOR_ARGB
    }

    fun saveCardColor(context: Context?, cardId: String, argb: Long) {
        if (context == null || cardId.isBlank()) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString("$KEY_PREFIX$cardId", WalletColorPalette.formatHex(argb)).apply()
    }

    fun saveAllCardsColor(context: Context?, cardIds: List<String>, argb: Long) {
        if (context == null || cardIds.isEmpty()) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val hex = WalletColorPalette.formatHex(argb)
        prefs.edit().apply {
            cardIds.filter { it.isNotBlank() }.forEach { id ->
                putString("$KEY_PREFIX$id", hex)
            }
        }.apply()
    }

    fun resetCardColor(context: Context?, cardId: String) {
        if (context == null || cardId.isBlank()) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().remove("$KEY_PREFIX$cardId").apply()
    }
}
