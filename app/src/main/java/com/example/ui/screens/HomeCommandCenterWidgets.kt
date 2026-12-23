package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.CardWiseEngine
import com.example.domain.CountryCurrencyCatalog
import com.example.domain.GlobalCurrencyFormatter
import com.example.domain.HomeAiInsight
import com.example.domain.HomeDashboardEngine
import com.example.domain.HomeFinancialHealthSummary
import com.example.domain.HomeInsightSeverity
import com.example.domain.HomeRewardsBreakdown
import com.example.model.CardCategories
import com.example.model.CardTransaction
import com.example.model.CardTransactionTypes
import com.example.model.CardWiseDestination
import com.example.ui.components.CategoryIconBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.paymentStatusColor
import com.example.ui.theme.AmberBright
import com.example.ui.theme.CardWiseMotion
import com.example.ui.theme.CobaltSecondary
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.FinancialAnimatedText
import com.example.ui.theme.GlassMaterialTier
import com.example.ui.theme.LocalCardWiseVisualStyle
import com.example.ui.theme.asFinancialAmount
import com.example.ui.theme.livelyCardSurface
import com.example.ui.theme.livelyInnerGlassSurface
import com.example.ui.theme.livelyTintedGlassSurface
import com.example.ui.theme.pressableGlassScale
import com.example.ui.theme.rememberPrefersReducedMotion

@Composable
internal fun HomeCompactFinancialOverview(
    health: HomeFinancialHealthSummary,
    hideBalances: Boolean,
    expanded: Boolean,
    onTogglePrivacy: () -> Unit,
    onOpenCards: () -> Unit,
    onOpenCreditHealth: () -> Unit,
    maskableMoney: (Double) -> String
) {
    val style = LocalCardWiseVisualStyle.current
    val palette = style.availableCreditWidget
    val reducedMotion = rememberPrefersReducedMotion()
    val utilPct = health.overallUtilizationPercent.coerceIn(0.0, 100.0)
    val animatedUtil by animateFloatAsState(
        targetValue = (utilPct / 100.0).toFloat().coerceIn(0f, 1f),
        animationSpec = tween(
            durationMillis = CardWiseMotion.duration(CardWiseMotion.ChartMs, reducedMotion),
            easing = CardWiseMotion.GentleDecelEasing
        ),
        label = "home_util_bar"
    )
    val utilTone = when {
        utilPct >= 50.0 -> CrimsonError
        utilPct >= 30.0 -> AmberBright
        else -> EmeraldPrimary
    }

    val rewardsPalette = style.rewardsWidget
    val limitPalette = style.totalLimitWidget
    val heroGlassPalette = remember(palette, rewardsPalette, style.isDark, style.isAppleLiquidGlass) {
        if (style.isDark) {
            palette.copy(
                gradient = listOf(
                    Color(0xD41F2536),
                    Color(0xC82C213D),
                    Color(0xCC1B2B3B)
                ),
                borderColors = listOf(
                    Color.White.copy(alpha = 0.34f),
                    Color(0xFFF9A8D4).copy(alpha = 0.34f),
                    Color(0xFFC4B5FD).copy(alpha = 0.32f),
                    Color(0xFF67E8F9).copy(alpha = 0.30f),
                    Color.White.copy(alpha = 0.20f)
                ),
                innerSurface = Color(0xAA16262C),
                shadowColor = Color(0xFF3B0764).copy(alpha = 0.34f)
            )
        } else if (style.isAppleLiquidGlass) {
            palette.copy(
                // Translucent layered base that lets the 4-corner pastel mesh shine through cleanly
                gradient = listOf(
                    Color(0xE0FFFFFF),
                    Color(0xC6EDE7FF),
                    Color(0xCAFCE4F2),
                    Color(0xCCDCF5FF)
                ),
                // Enhanced delicate multicolor gradient border: white -> blush pink -> lavender -> icy cyan -> pearl white
                borderColors = listOf(
                    Color(0xFFFFFFFF),
                    Color(0xE0F9A8D4),
                    Color(0xDEC4B5FD),
                    Color(0xDC67E8F9),
                    Color(0xFAFFFFFF)
                ),
                accent = palette.accent,
                secondaryAccent = rewardsPalette.secondaryAccent,
                innerSurface = Color(0xB8E6F7F4),
                shadowColor = Color(0xFF4C1D95).copy(alpha = 0.16f)
            )
        } else {
            palette.copy(
                gradient = listOf(
                    Color(0xFFFFFFFF),
                    Color(0xFFF6F1FF),
                    Color(0xFFFDF0F6),
                    Color(0xFFEFF9FF)
                ),
                borderColors = listOf(
                    Color.White,
                    Color(0xB8F9A8D4),
                    Color(0xB8C4B5FD),
                    Color(0xB07DD3FC),
                    Color.White
                ),
                innerSurface = limitPalette.gradient.getOrElse(1) { Color(0xFFF2FAF6) },
                shadowColor = rewardsPalette.shadowColor
            )
        }
    }
    val heroShape = remember { RoundedCornerShape(24.dp) }
    val utilShape = remember { RoundedCornerShape(16.dp) }
    val pillShape = remember { RoundedCornerShape(50) }
    val heroReflectionModifier = Modifier.drawWithCache {
        val w = size.width
        val h = size.height
        val maxDim = maxOf(w, h)
        val cornerPx = 24.dp.toPx()
        val corner = CornerRadius(cornerPx, cornerPx)

        // Four-corner pastel mesh with large overlapping radii for seamless blending (no patchy spots)
        val topLeftPearl = Brush.radialGradient(
            colors = if (style.isDark) {
                listOf(Color(0x4A475569), Color(0x1E334155), Color.Transparent)
            } else {
                listOf(Color(0xCCFFFFFF), Color(0x66FAFBFD), Color.Transparent)
            },
            center = Offset(w * 0.05f, h * 0.06f),
            radius = maxDim * 0.78f
        )
        // Top-right: soft lavender & blush pink
        val topRightLavenderPink = Brush.radialGradient(
            colors = if (style.isDark) {
                listOf(Color(0x4AD946EF), Color(0x368B5CF6), Color(0x14EC4899), Color.Transparent)
            } else if (style.isAppleLiquidGlass) {
                listOf(Color(0xA6F5B8DA), Color(0x7CD8B4FE), Color(0x32EDE9FE), Color.Transparent)
            } else {
                listOf(Color(0x66F5B8DA), Color(0x48D8B4FE), Color.Transparent)
            },
            center = Offset(w * 0.94f, h * 0.10f),
            radius = w * 0.94f
        )
        // Subtle pink & lavender ambient reflection floating behind the upper content
        val upperAmbientWash = Brush.radialGradient(
            colors = if (style.isDark) {
                listOf(Color(0x28F472B6), Color(0x1CA78BFA), Color.Transparent)
            } else if (style.isAppleLiquidGlass) {
                listOf(Color(0x52FBCFE8), Color(0x3ADDD6FE), Color.Transparent)
            } else {
                listOf(Color(0x34FBCFE8), Color(0x24DDD6FE), Color.Transparent)
            },
            center = Offset(w * 0.58f, h * 0.24f),
            radius = w * 0.80f
        )
        // Bottom-left: icy cyan
        val bottomLeftCyan = Brush.radialGradient(
            colors = if (style.isDark) {
                listOf(Color(0x4406B6D4), Color(0x220284C7), Color.Transparent)
            } else if (style.isAppleLiquidGlass) {
                listOf(Color(0x9EA5F3FC), Color(0x5E67E8F9), Color(0x22BAE6FD), Color.Transparent)
            } else {
                listOf(Color(0x5EA5F3FC), Color(0x3267E8F9), Color.Transparent)
            },
            center = Offset(w * 0.06f, h * 0.96f),
            radius = w * 0.90f
        )
        // Bottom-right: pale blue & lavender
        val bottomRightBlueLavender = Brush.radialGradient(
            colors = if (style.isDark) {
                listOf(Color(0x466366F1), Color(0x2E7C3AED), Color.Transparent)
            } else if (style.isAppleLiquidGlass) {
                listOf(Color(0x94C4B5FD), Color(0x68BFDBFE), Color(0x22E0E7FF), Color.Transparent)
            } else {
                listOf(Color(0x54C4B5FD), Color(0x3CBBDCFF), Color.Transparent)
            },
            center = Offset(w * 0.94f, h * 0.94f),
            radius = w * 0.92f
        )
        // Soft cyan reflection sweeping along the bottom glass edge
        val bottomEdgeCyan = Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                if (style.isDark) Color(0x1E22D3EE) else Color(0x2A67E8F9),
                if (style.isDark) Color(0x3267E8F9) else Color(0x4AA5F3FC)
            ),
            startY = h * 0.68f,
            endY = h
        )
        // Subtle layered diagonal white glass sheen for realistic translucency & depth
        val layeredGlassSheen = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (style.isDark) 0.14f else 0.44f),
                Color.White.copy(alpha = if (style.isDark) 0.04f else 0.12f),
                Color.Transparent,
                Color.White.copy(alpha = if (style.isDark) 0.03f else 0.10f)
            ),
            start = Offset.Zero,
            end = Offset(w * 0.88f, h * 0.72f)
        )
        // Delicate white inner highlight bevel just inside the multicolor border
        val innerInset = 1.25.dp.toPx()
        val innerRimPath = Path().apply {
            addRoundRect(
                RoundRect(
                    left = innerInset,
                    top = innerInset,
                    right = (w - innerInset).coerceAtLeast(innerInset),
                    bottom = (h - innerInset).coerceAtLeast(innerInset),
                    cornerRadius = CornerRadius(
                        (cornerPx - innerInset).coerceAtLeast(0f),
                        (cornerPx - innerInset).coerceAtLeast(0f)
                    )
                )
            )
        }
        val innerRimBrush = Brush.linearGradient(
            colors = if (style.isDark) {
                listOf(
                    Color.White.copy(alpha = 0.28f),
                    Color(0xFFF9A8D4).copy(alpha = 0.14f),
                    Color(0xFF67E8F9).copy(alpha = 0.16f),
                    Color.White.copy(alpha = 0.18f)
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.96f),
                    Color.White.copy(alpha = 0.36f),
                    Color(0x8867E8F9),
                    Color.White.copy(alpha = 0.84f)
                )
            },
            start = Offset.Zero,
            end = Offset(w, h)
        )
        val innerRimStroke = Stroke(width = 0.95.dp.toPx())
        // Crisp multicolor gradient outer edge drawn above the mesh so reflections never muddy it
        val outerBorderBrush = Brush.linearGradient(
            colors = heroGlassPalette.borderColors,
            start = Offset.Zero,
            end = Offset(w, h)
        )
        val outerBorderStroke = Stroke(width = 1.4.dp.toPx())

        onDrawWithContent {
            drawRoundRect(brush = topRightLavenderPink, cornerRadius = corner)
            drawRoundRect(brush = bottomLeftCyan, cornerRadius = corner)
            drawRoundRect(brush = bottomRightBlueLavender, cornerRadius = corner)
            drawRoundRect(brush = topLeftPearl, cornerRadius = corner)
            drawRoundRect(brush = upperAmbientWash, cornerRadius = corner)
            drawRoundRect(brush = bottomEdgeCyan, cornerRadius = corner)
            drawRoundRect(brush = layeredGlassSheen, cornerRadius = corner)
            drawContent()
            drawPath(path = innerRimPath, brush = innerRimBrush, style = innerRimStroke)
            drawRoundRect(brush = outerBorderBrush, cornerRadius = corner, style = outerBorderStroke)
        }
    }
    val balanceHighlightModifier = Modifier.drawWithCache {
        val highlightBrush = Brush.radialGradient(
            colors = if (style.isDark) {
                listOf(
                    Color(0x28FFFFFF),
                    Color(0x18F9A8D4),
                    Color.Transparent
                )
            } else {
                listOf(
                    Color(0x80FFFFFF),
                    Color(0x36FBCFE8),
                    Color(0x1CE0F2FE),
                    Color.Transparent
                )
            },
            center = Offset(size.width * 0.44f, size.height * 0.54f),
            radius = maxOf(size.width * 0.62f, size.height * 1.1f)
        )
        val padX = 10.dp.toPx()
        val padY = 4.dp.toPx()
        onDrawWithContent {
            drawOval(
                brush = highlightBrush,
                topLeft = Offset(-padX, -padY),
                size = Size(size.width + padX * 2f, size.height + padY * 2f)
            )
            drawContent()
        }
    }
    val utilTintModifier = Modifier.drawWithCache {
        val corner = CornerRadius(16.dp.toPx(), 16.dp.toPx())
        // Soft translucent mint to icy-blue wash referencing Total Limit glass token
        val mintIceWash = Brush.linearGradient(
            colors = if (style.isDark) {
                listOf(
                    utilTone.copy(alpha = 0.14f),
                    Color(0x1838BDF8),
                    Color(0x10FFFFFF)
                )
            } else {
                listOf(
                    Color(0x4FDFFCEB),
                    Color(0x48E6F4FE),
                    Color(0x36FFFFFF)
                )
            },
            start = Offset.Zero,
            end = Offset(size.width, size.height)
        )
        onDrawWithContent {
            drawRoundRect(brush = mintIceWash, cornerRadius = corner)
            drawContent()
        }
    }
    val utilBorderBrush = remember(style.isDark, utilTone, style.isAppleLiquidGlass) {
        Brush.linearGradient(
            colors = if (style.isDark) {
                listOf(
                    Color.White.copy(alpha = 0.24f),
                    utilTone.copy(alpha = 0.26f),
                    Color(0xFF7DD3FC).copy(alpha = 0.20f),
                    Color.White.copy(alpha = 0.10f)
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.96f),
                    Color(0xFF6EE7B7).copy(alpha = 0.48f),
                    Color(0xFF7DD3FC).copy(alpha = 0.44f),
                    Color.White.copy(alpha = 0.90f)
                )
            }
        )
    }
    val eyeBorderBrush = remember(style.isDark, heroGlassPalette.accent, rewardsPalette.borderColors) {
        Brush.linearGradient(
            colors = if (style.isDark) {
                listOf(
                    Color.White.copy(alpha = 0.36f),
                    rewardsPalette.borderColors.getOrElse(2) { Color(0xFFC4B5FD) }.copy(alpha = 0.30f),
                    heroGlassPalette.accent.copy(alpha = 0.36f),
                    Color.White.copy(alpha = 0.14f)
                )
            } else {
                listOf(
                    Color.White,
                    Color(0xFFC4B5FD).copy(alpha = 0.56f),
                    Color(0xFFF9A8D4).copy(alpha = 0.42f),
                    Color(0xFF7DD3FC).copy(alpha = 0.52f),
                    Color.White.copy(alpha = 0.92f)
                )
            }
        )
    }
    val badgeBorderBrush = remember(style.isDark, utilTone) {
        Brush.linearGradient(
            colors = if (style.isDark) {
                listOf(
                    Color.White.copy(alpha = 0.26f),
                    utilTone.copy(alpha = 0.42f)
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.94f),
                    utilTone.copy(alpha = 0.36f),
                    Color(0xFF6EE7B7).copy(alpha = 0.50f)
                )
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .livelyTintedGlassSurface(
                palette = heroGlassPalette,
                shape = heroShape,
                borderWidth = 1.25.dp,
                tier = GlassMaterialTier.FROSTED_GLASS
            )
            .then(heroReflectionModifier)
            .padding(16.dp)
            .testTag("home_credit_summary_panel"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Outstanding Balance
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onOpenCards)
                    .testTag("overview_outstanding_balance"),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = "Outstanding Balance",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = heroGlassPalette.subtleInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Box(modifier = balanceHighlightModifier) {
                    FinancialAnimatedText(
                        text = maskableMoney(health.totalBalance),
                        style = MaterialTheme.typography.headlineLarge.asFinancialAmount(
                            fontSize = if (expanded) 34.sp else 31.sp
                        ),
                        color = heroGlassPalette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "Across all credit cards",
                    style = MaterialTheme.typography.labelSmall,
                    color = heroGlassPalette.subtleInk.copy(alpha = 0.88f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onTogglePrivacy)
                    .testTag("toggle_privacy_balance"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .shadow(
                            elevation = if (style.isDark) 7.dp else 5.dp,
                            shape = CircleShape,
                            ambientColor = heroGlassPalette.shadowColor,
                            spotColor = heroGlassPalette.shadowColor
                        )
                        .livelyInnerGlassSurface(
                            shape = CircleShape,
                            tintColor = if (style.isDark) Color(0xFF283044).copy(alpha = 0.78f) else Color(0xDEFFFFFF),
                            accentColor = heroGlassPalette.accent,
                            tier = GlassMaterialTier.CLEAR_GLASS
                        )
                        .border(
                            width = 1.1.dp,
                            brush = eyeBorderBrush,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (hideBalances) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = if (hideBalances) "Show financial amounts" else "Hide financial amounts",
                        tint = heroGlassPalette.accent,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }

        // 2. Credit Utilization translucent mint/icy-blue inner glass well
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .livelyInnerGlassSurface(
                    shape = utilShape,
                    tintColor = if (style.isDark) Color(0xFF132629) else Color(0xC6DCF9EE),
                    accentColor = utilTone,
                    tier = GlassMaterialTier.CLEAR_GLASS
                )
                .then(utilTintModifier)
                .border(
                    width = 1.dp,
                    brush = utilBorderBrush,
                    shape = utilShape
                )
                .clickable(onClick = onOpenCreditHealth)
                .padding(horizontal = 13.dp, vertical = 11.dp)
                .testTag("overview_credit_utilization"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Credit Utilization",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = heroGlassPalette.ink.copy(alpha = 0.88f),
                    maxLines = 1
                )
                Box(
                    modifier = Modifier
                        .livelyInnerGlassSurface(
                            shape = pillShape,
                            tintColor = when {
                                style.isDark -> utilTone.copy(alpha = 0.24f)
                                utilTone == EmeraldPrimary -> Color(0xC2D1FAE5)
                                else -> utilTone.copy(alpha = 0.16f)
                            },
                            accentColor = utilTone,
                            tier = GlassMaterialTier.CLEAR_GLASS
                        )
                        .border(
                            width = 0.8.dp,
                            brush = badgeBorderBrush,
                            shape = pillShape
                        )
                        .padding(horizontal = 9.dp, vertical = 3.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${"%.1f".format(utilPct)}%",
                        style = MaterialTheme.typography.labelSmall.asFinancialAmount(),
                        color = utilTone,
                        maxLines = 1
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(pillShape)
                    .background(heroGlassPalette.ink.copy(alpha = if (style.isDark) 0.26f else 0.10f))
                    .border(
                        width = 0.7.dp,
                        color = Color.White.copy(alpha = if (style.isDark) 0.12f else 0.82f),
                        shape = pillShape
                    )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedUtil.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .clip(pillShape)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(utilTone.copy(alpha = 0.82f), utilTone, utilTone.copy(alpha = 0.96f))
                            )
                        )
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${maskableMoney(health.totalBalance)} used",
                    style = MaterialTheme.typography.labelSmall.asFinancialAmount(),
                    color = heroGlassPalette.subtleInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("overview_utilized_amount")
                )
                Text(
                    text = "${maskableMoney(health.totalLimit)} limit",
                    style = MaterialTheme.typography.labelSmall.asFinancialAmount(),
                    color = heroGlassPalette.subtleInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("overview_total_limit")
                )
            }
        }
    }
}

@Composable
internal fun HomeUpcomingPaymentsCompact(
    health: HomeFinancialHealthSummary,
    todayIso: String,
    expandedByDefault: Boolean,
    hideBalances: Boolean,
    dateFormatPreference: String,
    homeCountryCode: String,
    numberLocaleTag: String,
    onOpenBills: () -> Unit
) {
    val palette = LocalCardWiseVisualStyle.current.upcomingPaymentsWidget
    var showAll by remember(expandedByDefault) { mutableStateOf(expandedByDefault) }
    val allUpcoming = health.upcomingPayments
    if (allUpcoming.isEmpty()) return

    val visibleItems = if (showAll) allUpcoming else allUpcoming.take(2)
    val hiddenCount = (allUpcoming.size - 2).coerceAtLeast(0)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(
            title = "Upcoming Payments",
            actionLabel = "View All",
            onActionClick = onOpenBills
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .livelyTintedGlassSurface(palette = palette, shape = RoundedCornerShape(22.dp))
                .padding(14.dp)
                .testTag("upcoming_payments_card"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            visibleItems.forEachIndexed { idx, card ->
                val daysUntil = HomeDashboardEngine.daysBetween(todayIso, card.paymentDueDate)
                val isOverdue = card.paymentStatus.equals("OVERDUE", ignoreCase = true) || (daysUntil != null && daysUntil < 0)
                val isDueSoon = !isOverdue && daysUntil != null && daysUntil in 0..5
                val accent = when {
                    isOverdue -> CrimsonError
                    isDueSoon -> AmberBright
                    else -> paymentStatusColor(card.paymentStatus)
                }
                val dueFormatted = if (card.paymentDueDate.isBlank()) "N/A"
                else CountryCurrencyCatalog.formatDateForUser(card.paymentDueDate, dateFormatPreference, homeCountryCode)
                val minLabel = if (hideBalances) GlobalCurrencyFormatter.maskedAmount(card.currency)
                else CardWiseEngine.formatMoney(card.minimumPaymentDue, card.currency, numberLocaleTag, card.countryCode)
                val stmtLabel = if (hideBalances) GlobalCurrencyFormatter.maskedAmount(card.currency)
                else CardWiseEngine.formatMoney(card.statementBalance, card.currency, numberLocaleTag, card.countryCode)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenBills)
                        .padding(vertical = 3.dp)
                        .testTag("upcoming_payment_row_${card.id}"),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(accent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = "${card.bankName} ${card.cardName}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val urgencyHint = when {
                            isOverdue -> "Overdue • $dueFormatted"
                            isDueSoon && daysUntil == 0L -> "Due today"
                            isDueSoon -> "Due in ${daysUntil}d ($dueFormatted)"
                            else -> "Due $dueFormatted"
                        }
                        Text(
                            text = "$urgencyHint • Min $minLabel",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isOverdue || isDueSoon) accent else palette.subtleInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stmtLabel,
                            style = MaterialTheme.typography.bodyMedium.asFinancialAmount(),
                            color = palette.ink
                        )
                        StatusPill(
                            label = if (isOverdue) "OVERDUE" else if (isDueSoon) "DUE SOON" else card.paymentStatus.replace("_", " "),
                            color = accent
                        )
                    }
                }
                if (idx < visibleItems.lastIndex) {
                    HorizontalDivider(color = palette.ink.copy(alpha = 0.10f))
                }
            }

            if (hiddenCount > 0) {
                TextButton(
                    onClick = { showAll = !showAll },
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .minimumInteractiveComponentSize()
                        .testTag("upcoming_payments_expand_button")
                ) {
                    Icon(
                        imageVector = if (showAll) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(if (showAll) "Show less" else "Show $hiddenCount more")
                }
            }
        }
    }
}

@Composable
internal fun HomeRewardsSnapshotCompact(
    rewards: HomeRewardsBreakdown,
    expiringCount: Int,
    expanded: Boolean,
    onOpenRewards: () -> Unit,
    maskableMoney: (Double) -> String
) {
    val style = LocalCardWiseVisualStyle.current
    val palette = style.rewardsWidget
    val interaction = remember { MutableInteractionSource() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .pressableGlassScale(interaction, pressedScale = 0.985f)
            .livelyTintedGlassSurface(
                palette = palette,
                shape = RoundedCornerShape(22.dp),
                borderWidth = 1.2.dp,
                tier = GlassMaterialTier.FROSTED_GLASS
            )
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                onClick = onOpenRewards
            )
            .padding(14.dp)
            .testTag("home_rewards_card"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "Rewards Snapshot",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.ink
                )
                if (expiringCount > 0) {
                    StatusPill(label = "$expiringCount expiring", color = AmberBright)
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                FinancialAnimatedText(
                    text = maskableMoney(rewards.totalEstimatedValueUsd),
                    style = MaterialTheme.typography.titleMedium.asFinancialAmount(),
                    color = palette.ink
                )
                Text(
                    text = "Est. total value",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.subtleInk
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CompactRewardCell(
                icon = Icons.Default.Stars,
                label = "Points",
                value = "${CardWiseEngine.formatCompactNumber(rewards.pointsTotal)} pts",
                sub = if (expanded) maskableMoney(rewards.pointsEstimatedValueUsd) else null,
                accent = if (style.isDark) Color(0xFF9D8DF1) else CobaltSecondary,
                bg = palette.innerSurface,
                ink = palette.ink,
                subtleInk = palette.subtleInk,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            CompactRewardCell(
                icon = Icons.Default.FlightTakeoff,
                label = "Miles",
                value = "${CardWiseEngine.formatCompactNumber(rewards.milesTotal)} mi",
                sub = if (expanded) maskableMoney(rewards.milesEstimatedValueUsd) else null,
                accent = palette.accent,
                bg = palette.innerSurface,
                ink = palette.ink,
                subtleInk = palette.subtleInk,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            CompactRewardCell(
                icon = Icons.Default.Savings,
                label = "Cashback",
                value = maskableMoney(rewards.cashbackTotalUsd),
                sub = if (expanded) "${rewards.cashbackCards.size} card(s)" else null,
                accent = if (style.isDark) Color(0xFF34D399) else EmeraldPrimary,
                bg = palette.innerSurface,
                ink = palette.ink,
                subtleInk = palette.subtleInk,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
        }
    }
}

@Composable
private fun CompactRewardCell(
    icon: ImageVector,
    label: String,
    value: String,
    sub: String?,
    accent: Color,
    bg: Color,
    ink: Color,
    subtleInk: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .livelyInnerGlassSurface(shape = RoundedCornerShape(14.dp), tintColor = bg, accentColor = accent)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(13.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = subtleInk, fontWeight = FontWeight.SemiBold)
        }
        Text(value, style = MaterialTheme.typography.labelLarge.asFinancialAmount(), color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (!sub.isNullOrBlank()) {
            Text(sub, style = MaterialTheme.typography.labelSmall, color = subtleInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
internal fun HomeAiInsightsCompact(
    insights: List<HomeAiInsight>,
    onDismissInsight: (String) -> Unit,
    onNavigate: (CardWiseDestination) -> Unit
) {
    val visible = remember(insights) { insights.take(2) }
    if (visible.isEmpty()) return
    val palette = LocalCardWiseVisualStyle.current.aiInsightsWidget

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(
            title = "AI Financial Insights",
            actionLabel = "Ask AI",
            onActionClick = { onNavigate(CardWiseDestination.AI_ASSISTANT) }
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .livelyTintedGlassSurface(palette = palette, shape = RoundedCornerShape(22.dp), borderWidth = 1.2.dp)
                .padding(12.dp)
                .testTag("ai_spending_insights_card"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            visible.forEach { insight ->
                val (accent, icon) = when (insight.severity) {
                    HomeInsightSeverity.ALERT -> CrimsonError to Icons.Default.WarningAmber
                    HomeInsightSeverity.WARNING -> AmberBright to Icons.Default.Insights
                    HomeInsightSeverity.POSITIVE -> EmeraldPrimary to Icons.Default.AutoAwesome
                    HomeInsightSeverity.INFO -> palette.accent to Icons.Default.Insights
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .livelyInnerGlassSurface(shape = RoundedCornerShape(14.dp), tintColor = palette.innerSurface, accentColor = accent)
                        .clickable { onNavigate(insight.targetDestination) }
                        .padding(start = 10.dp, end = 2.dp, top = 8.dp, bottom = 8.dp)
                        .testTag("home_insight_item_${insight.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(17.dp))
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = insight.title,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = insight.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.subtleInk,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = { onDismissInsight(insight.id) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("dismiss_insight_${insight.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Mark insight reviewed",
                            tint = palette.subtleInk,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun HomeRecentActivityCompact(
    transactions: List<CardTransaction>,
    filter: HomeActivityFilter,
    onSelectFilter: (HomeActivityFilter) -> Unit,
    onSeeAll: () -> Unit,
    dateFormatPreference: String,
    homeCountryCode: String,
    numberLocaleTag: String
) {
    val filtered = remember(transactions, filter) {
        transactions.filter { tx ->
            if (tx.deletedAudit) return@filter false
            when (filter) {
                HomeActivityFilter.ALL -> true
                HomeActivityFilter.PURCHASES -> CardTransactionTypes.isPurchaseSpending(tx.transactionType)
                HomeActivityFilter.REFUNDS -> CardTransactionTypes.isSpendReduction(tx.transactionType) ||
                    CardTransactionTypes.isPayment(tx.transactionType)
            }
        }.take(3)
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(
            title = "Recent Activity",
            actionLabel = "View All",
            onActionClick = onSeeAll
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HomeActivityFilter.entries.forEach { option ->
                FilterChip(
                    selected = option == filter,
                    onClick = { onSelectFilter(option) },
                    label = { Text(option.label, style = MaterialTheme.typography.labelMedium) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("recent_filter_${option.name.lowercase()}")
                )
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .livelyCardSurface(shape = RoundedCornerShape(22.dp))
                .padding(14.dp)
                .testTag("recent_activity_card"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (filtered.isEmpty()) {
                Text(
                    text = "No ${filter.label.lowercase()} transactions found.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                filtered.forEachIndexed { idx, tx ->
                    val isRefundOrCredit = CardTransactionTypes.isSpendReduction(tx.transactionType) ||
                        CardTransactionTypes.isPayment(tx.transactionType)
                    val isFee = CardTransactionTypes.isFeeOrInterest(tx.transactionType)
                    val statusLabel = when {
                        CardTransactionTypes.isSpendReduction(tx.transactionType) -> "Refund"
                        CardTransactionTypes.isPayment(tx.transactionType) -> "Payment"
                        isFee -> "Fee"
                        tx.postingDate.isBlank() -> "Pending"
                        else -> "Posted"
                    }
                    val statusColor = when {
                        isRefundOrCredit -> EmeraldPrimary
                        isFee -> CrimsonError
                        tx.postingDate.isBlank() -> AmberBright
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    val displayCur = tx.originalCurrency.ifBlank { tx.currency }
                    val displayAmt = if (tx.originalAmount > 0.0 && tx.originalCurrency.isNotBlank()) tx.originalAmount else tx.amount
                    val formattedDate = CountryCurrencyCatalog.formatDateForUser(tx.transactionDate, dateFormatPreference, homeCountryCode)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onSeeAll)
                            .padding(vertical = 2.dp)
                            .testTag("recent_tx_row_${tx.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CategoryIconBadge(category = tx.category, merchant = tx.merchant, size = 36.dp)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = tx.merchant,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${CardCategories.displayLabel(tx.category)} • $formattedDate • ${tx.cardName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = (if (isRefundOrCredit) "+" else "-") + CardWiseEngine.formatMoney(displayAmt, displayCur, numberLocaleTag, homeCountryCode),
                                style = MaterialTheme.typography.labelLarge.asFinancialAmount(),
                                color = if (isRefundOrCredit) EmeraldPrimary else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = statusColor
                            )
                        }
                    }
                    if (idx < filtered.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                    }
                }
            }
        }
    }
}
