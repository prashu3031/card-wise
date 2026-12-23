package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.domain.GlobalCurrencyFormatter
import com.example.model.CardCategories
import com.example.ui.theme.AmberBright
import com.example.ui.theme.CardWiseMotion
import com.example.ui.theme.CobaltSecondary
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.LocalCardWiseVisualStyle
import com.example.ui.theme.asFinancialAmount
import com.example.ui.theme.livelyCardSurface
import com.example.ui.theme.rememberPrefersReducedMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Holds lightweight per-category allocation data for the animated summary bar.
 */
data class CategoryAllocationSlice(
    val categoryKey: String,
    val label: String,
    val amount: Double,
    val percent: Float,
    val color: Color
)

/**
 * Smooth number-counting amount display inspired by tactile fintech rolling counters.
 * Tracks seen keys in [animatedKeys] so ordinary LazyColumn scrolling never replays row animations,
 * while genuine value changes (like filter switches) count smoothly from previous to target.
 */
@Composable
fun AnimatedCountingAmount(
    targetAmount: Double,
    currencyCode: String,
    numberLocaleTag: String,
    countryCode: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    prefix: String = "",
    animationKey: String? = null,
    animatedKeys: MutableSet<String>? = null,
    durationMs: Int = 460
) {
    val reducedMotion = rememberPrefersReducedMotion()
    val normCurrency = remember(currencyCode) {
        com.example.domain.CountryCurrencyCatalog.normalizeCurrencyCode(currencyCode)
    }

    val shouldAnimateInitial = remember(animationKey) {
        animationKey == null || animatedKeys == null || animatedKeys.add(animationKey)
    }

    val initialValue = if (reducedMotion || !shouldAnimateInitial) {
        targetAmount.toFloat()
    } else if (animationKey != null) {
        0f
    } else {
        targetAmount.toFloat()
    }

    val animatable = remember(animationKey) { Animatable(initialValue) }

    LaunchedEffect(targetAmount, reducedMotion) {
        val target = targetAmount.toFloat()
        if (reducedMotion || (!shouldAnimateInitial && abs(animatable.value - target) < 0.005f)) {
            animatable.snapTo(target)
        } else {
            animatable.animateTo(
                targetValue = target,
                animationSpec = tween(
                    durationMillis = durationMs,
                    easing = CardWiseMotion.EnterEasing
                )
            )
        }
    }

    val formatted = GlobalCurrencyFormatter.format(
        animatable.value.toDouble(),
        normCurrency,
        numberLocaleTag,
        countryCode
    )

    Text(
        text = "$prefix$formatted",
        style = style.asFinancialAmount(),
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

/**
 * Staggered entrance wrapper for transaction rows.
 * Only plays once for keys not yet recorded in [seenTxIds], keeping scrolling buttery smooth
 * even across hundreds of rows.
 */
@Composable
fun StaggeredTransactionRowItem(
    txId: String,
    index: Int,
    seenTxIds: MutableSet<String>,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val reducedMotion = rememberPrefersReducedMotion()
    val shouldAnimate = remember(txId) {
        val newlySeen = seenTxIds.add(txId)
        !reducedMotion && newlySeen && index < 8
    }

    if (!shouldAnimate) {
        Box(modifier = modifier) { content() }
        return
    }

    val alpha = remember(txId) { Animatable(0f) }
    val offsetY = remember(txId) { Animatable(18f) }

    LaunchedEffect(txId) {
        val staggerDelay = (index.coerceIn(0, 8) * 30L)
        if (staggerDelay > 0L) delay(staggerDelay)
        launch {
            alpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = CardWiseMotion.StandardMs, easing = CardWiseMotion.EnterEasing)
            )
        }
        launch {
            offsetY.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = CardWiseMotion.PageMs, easing = CardWiseMotion.EnterEasing)
            )
        }
    }

    Box(
        modifier = modifier.graphicsLayer {
            this.alpha = alpha.value
            this.translationY = offsetY.value
        }
    ) {
        content()
    }
}

/**
 * Animated summary card inspired by the reference video's segmented allocation meter:
 * displays smoothly counting Total Spend, Credits/Refunds, Payments, and an interactive
 * multi-color category spending bar that morphs fluidly whenever filters change.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TransactionsAnimatedSummaryCard(
    totalSpend: Double,
    totalCredits: Double,
    totalPayments: Double,
    transactionCount: Int,
    slices: List<CategoryAllocationSlice>,
    displayCurrency: String,
    numberLocaleTag: String,
    countryCode: String,
    activeCategoryFilter: String? = null,
    onCategorySliceClick: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val style = LocalCardWiseVisualStyle.current
    val reducedMotion = rememberPrefersReducedMotion()
    val animDuration = CardWiseMotion.duration(520, reducedMotion)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .livelyCardSurface(shape = RoundedCornerShape(22.dp), borderWidth = 1.dp)
            .padding(16.dp)
            .testTag("transactions_animated_summary_card"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Filtered Spending",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                AnimatedCountingAmount(
                    targetAmount = totalSpend,
                    currencyCode = displayCurrency,
                    numberLocaleTag = numberLocaleTag,
                    countryCode = countryCode,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    durationMs = 520,
                    modifier = Modifier.testTag("transactions_summary_total_spend")
                )
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = if (style.isDark) 0.22f else 0.12f)
                ) {
                    Text(
                        text = "$transactionCount ${if (transactionCount == 1) "item" else "items"}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
                if (totalCredits > 0.01) {
                    val fmtCredits = GlobalCurrencyFormatter.format(totalCredits, displayCurrency, numberLocaleTag, countryCode)
                    Text(
                        text = "+$fmtCredits credits",
                        style = MaterialTheme.typography.labelSmall.asFinancialAmount(fontWeight = FontWeight.SemiBold),
                        color = EmeraldPrimary
                    )
                } else if (totalPayments > 0.01) {
                    val fmtPayments = GlobalCurrencyFormatter.format(totalPayments, displayCurrency, numberLocaleTag, countryCode)
                    Text(
                        text = "+$fmtPayments paid",
                        style = MaterialTheme.typography.labelSmall.asFinancialAmount(fontWeight = FontWeight.SemiBold),
                        color = CobaltSecondary
                    )
                }
            }
        }

        // Segmented Category Spending Progress Bar
        val trackColor = if (style.isDark) {
            Color.White.copy(alpha = 0.09f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
        }

        if (slices.isNotEmpty() && totalSpend > 0.0) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(trackColor),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    slices.forEach { slice ->
                        val targetWeight = (slice.percent / 100f).coerceAtLeast(0.03f)
                        val animatedWeight by animateFloatAsState(
                            targetValue = targetWeight,
                            animationSpec = if (reducedMotion) snap() else tween(
                                durationMillis = animDuration,
                                easing = CardWiseMotion.EnterEasing
                            ),
                            label = "slice_weight_${slice.categoryKey}"
                        )
                        val isDimmed = activeCategoryFilter != null &&
                            activeCategoryFilter != "ALL" &&
                            activeCategoryFilter != slice.categoryKey
                        val barColor by animateColorAsState(
                            targetValue = if (isDimmed) slice.color.copy(alpha = 0.30f) else slice.color,
                            animationSpec = if (reducedMotion) snap() else tween(CardWiseMotion.StandardMs),
                            label = "slice_color_${slice.categoryKey}"
                        )
                        Box(
                            modifier = Modifier
                                .weight(animatedWeight.coerceAtLeast(0.01f))
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(4.dp))
                                .background(barColor)
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    slices.chunked(2).forEach { rowSlices ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowSlices.forEach { slice ->
                                val isSelected = activeCategoryFilter == slice.categoryKey
                                val animatedPct by animateFloatAsState(
                                    targetValue = slice.percent,
                                    animationSpec = if (reducedMotion) snap() else tween(
                                        durationMillis = animDuration,
                                        easing = CardWiseMotion.EnterEasing
                                    ),
                                    label = "slice_pct_${slice.categoryKey}"
                                )
                                val chipBg by animateColorAsState(
                                    targetValue = when {
                                        isSelected -> slice.color.copy(alpha = if (style.isDark) 0.28f else 0.20f)
                                        style.isDark -> Color.White.copy(alpha = 0.06f)
                                        else -> Color.White.copy(alpha = 0.58f)
                                    },
                                    animationSpec = if (reducedMotion) snap() else tween(CardWiseMotion.FastMs),
                                    label = "slice_chip_bg_${slice.categoryKey}"
                                )
                                val isClickable = onCategorySliceClick != null && slice.categoryKey != "OTHER_GROUP"

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .then(
                                            if (isClickable) {
                                                Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .clickable { onCategorySliceClick?.invoke(slice.categoryKey) }
                                            } else {
                                                Modifier
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(40.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(chipBg)
                                            .border(
                                                width = if (isSelected) 1.2.dp else 0.75.dp,
                                                color = if (isSelected) slice.color.copy(alpha = 0.75f) else slice.color.copy(alpha = 0.28f),
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            .padding(horizontal = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(slice.color)
                                            )
                                            Text(
                                                text = slice.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "${animatedPct.roundToInt()}%",
                                            style = MaterialTheme.typography.labelSmall.asFinancialAmount(fontWeight = FontWeight.SemiBold),
                                            color = slice.color,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            if (rowSlices.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Filter strip with a smooth sliding selection pill indicator driven by spring physics.
 */
@Composable
fun SlidingFilterChipStrip(
    options: List<Pair<String, String>>,
    selectedKey: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "sliding_filter",
    compact: Boolean = false
) {
    val style = LocalCardWiseVisualStyle.current
    val reducedMotion = rememberPrefersReducedMotion()
    val density = LocalDensity.current
    val scrollState = rememberScrollState()

    val itemOffsetsPx = remember { mutableStateMapOf<String, Float>() }
    val itemWidthsPx = remember { mutableStateMapOf<String, Float>() }

    val selectedOffsetPx = itemOffsetsPx[selectedKey] ?: 0f
    val selectedWidthPx = itemWidthsPx[selectedKey] ?: 0f

    val targetOffsetDp = with(density) { selectedOffsetPx.toDp() }
    val targetWidthDp = with(density) { selectedWidthPx.toDp() }

    val animatedOffsetDp by animateDpAsState(
        targetValue = targetOffsetDp,
        animationSpec = if (reducedMotion) snap() else CardWiseMotion.CardDpSpring,
        label = "sliding_pill_offset"
    )
    val animatedWidthDp by animateDpAsState(
        targetValue = targetWidthDp,
        animationSpec = if (reducedMotion) snap() else CardWiseMotion.CardDpSpring,
        label = "sliding_pill_width"
    )

    val containerBg = when {
        style.isLiquidGlass && style.isDark -> Color(0x9E1E2633)
        style.isLiquidGlass -> Color.White.copy(alpha = 0.50f)
        style.isDark -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    }
    val containerBorder = when {
        style.isLiquidGlass && style.isDark -> Color.White.copy(alpha = 0.14f)
        style.isLiquidGlass -> Color.White.copy(alpha = 0.72f)
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    }
    val indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = if (style.isDark) 0.28f else 0.18f)
    val indicatorBorder = MaterialTheme.colorScheme.primary.copy(alpha = if (style.isDark) 0.62f else 0.42f)
    val pillHeight = if (compact) 30.dp else 36.dp
    val outerShape = RoundedCornerShape(if (compact) 11.dp else 14.dp)
    val innerShape = RoundedCornerShape(if (compact) 8.dp else 10.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState)
            .clip(outerShape)
            .background(containerBg)
            .border(1.dp, containerBorder, outerShape)
            .padding(if (compact) 3.dp else 4.dp)
    ) {
        if (animatedWidthDp > 0.dp) {
            Box(
                modifier = Modifier
                    .offset(x = animatedOffsetDp)
                    .width(animatedWidthDp)
                    .height(pillHeight)
                    .clip(innerShape)
                    .background(indicatorColor)
                    .border(1.dp, indicatorBorder, innerShape)
                    .align(Alignment.CenterStart)
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEach { (key, label) ->
                val isSelected = selectedKey == key
                val labelColor by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = if (reducedMotion) snap() else tween(CardWiseMotion.FastMs),
                    label = "sliding_label_$key"
                )
                Box(
                    modifier = Modifier
                        .onGloballyPositioned { coords ->
                            itemOffsetsPx[key] = coords.positionInParent().x
                            itemWidthsPx[key] = coords.size.width.toFloat()
                        }
                        .minimumInteractiveComponentSize()
                        .height(pillHeight)
                        .clip(innerShape)
                        .clickable { onSelect(key) }
                        .padding(horizontal = if (compact) 10.dp else 12.dp)
                        .testTag("${testTagPrefix}_${key.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = labelColor,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

/**
 * Subtle animated status badge supporting Pending, Completed/Posted, Refunded, Failed, and Flagged.
 * Animates smoothly on state change without continuous distracting pulsing or flashing.
 */
@Composable
fun AnimatedStatusIndicatorBadge(
    statusKey: String,
    label: String,
    modifier: Modifier = Modifier
) {
    val style = LocalCardWiseVisualStyle.current
    val reducedMotion = rememberPrefersReducedMotion()
    val norm = statusKey.uppercase()

    val (tint, icon) = when (norm) {
        "PENDING" -> AmberBright to Icons.Default.Schedule
        "REFUNDED", "REFUND", "CREDITED" -> EmeraldPrimary to Icons.Default.Replay
        "FAILED", "DECLINED", "DISPUTED" -> CrimsonError to Icons.Default.ErrorOutline
        "FLAGGED", "DUPLICATE" -> CrimsonError to Icons.Default.WarningAmber
        else -> EmeraldPrimary to Icons.Default.CheckCircle
    }

    val badgeShape = RoundedCornerShape(9.dp)

    AnimatedContent(
        targetState = Triple(norm, label, tint),
        transitionSpec = {
            if (reducedMotion) {
                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
            } else {
                (fadeIn(tween(CardWiseMotion.StandardMs, easing = CardWiseMotion.EnterEasing)) +
                    scaleIn(initialScale = 0.90f, animationSpec = tween(CardWiseMotion.StandardMs))) togetherWith
                    fadeOut(tween(CardWiseMotion.FastMs, easing = CardWiseMotion.ExitEasing)) using
                    SizeTransform(clip = false)
            }
        },
        modifier = modifier,
        label = "status_indicator_badge"
    ) { (_, targetLabel, targetTint) ->
        Surface(
            shape = badgeShape,
            color = targetTint.copy(alpha = if (style.isAppleLiquidGlass) 0.14f else 0.16f),
            modifier = Modifier.border(
                width = 0.8.dp,
                color = targetTint.copy(alpha = if (style.isDark) 0.34f else 0.24f),
                shape = badgeShape
            )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = targetLabel,
                    tint = targetTint,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = targetLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = targetTint,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

/**
 * Refined one-shot success feedback banner inspired by the video's "Split applied ✓" confirmation.
 */
@Composable
fun TransactionSuccessBanner(
    message: String?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberPrefersReducedMotion()

    LaunchedEffect(message) {
        if (message != null) {
            delay(2600L)
            onDismiss()
        }
    }

    AnimatedVisibility(
        visible = message != null,
        enter = if (reducedMotion) {
            fadeIn(tween(0))
        } else {
            slideInVertically(tween(CardWiseMotion.StandardMs, easing = CardWiseMotion.EnterEasing)) { -it / 2 } +
                fadeIn(tween(CardWiseMotion.StandardMs, easing = CardWiseMotion.EnterEasing)) +
                scaleIn(initialScale = 0.96f, animationSpec = tween(CardWiseMotion.StandardMs))
        },
        exit = if (reducedMotion) {
            fadeOut(tween(0))
        } else {
            slideOutVertically(tween(CardWiseMotion.FastMs, easing = CardWiseMotion.ExitEasing)) { -it / 2 } +
                fadeOut(tween(CardWiseMotion.FastMs, easing = CardWiseMotion.ExitEasing))
        },
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = EmeraldPrimary,
            shadowElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .clickable(onClick = onDismiss)
                .testTag("transaction_success_banner")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Success",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = message.orEmpty(),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Scroll-safe horizontal swipe container exposing Edit/Categorize (swipe right) and Delete (swipe left).
 * Disabled under multi-select mode and Reduced Motion so all interactions stay accessible.
 */
@Composable
fun SwipeableTransactionRowContainer(
    enabled: Boolean,
    onEdit: () -> Unit,
    onCategorize: () -> Unit,
    onDeleteRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val reducedMotion = rememberPrefersReducedMotion()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    if (!enabled || reducedMotion) {
        Box(modifier = modifier) { content() }
        return
    }

    val maxRightRevealPx = with(density) { 140.dp.toPx() }
    val maxLeftRevealPx = with(density) { 88.dp.toPx() }
    val snapThresholdPx = with(density) { 48.dp.toPx() }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val animatedOffset = remember { Animatable(0f) }

    LaunchedEffect(dragOffset) {
        animatedOffset.snapTo(dragOffset)
    }

    val closeSwipe: () -> Unit = {
        scope.launch {
            animatedOffset.animateTo(0f, CardWiseMotion.CardSpring)
            dragOffset = 0f
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
    ) {
        // Right swipe reveal (Edit & Categorize)
        if (animatedOffset.value > 6f) {
            Row(
                modifier = Modifier
                    .matchParentSize()
                    .background(CobaltSecondary.copy(alpha = 0.16f))
                    .padding(horizontal = 10.dp),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable {
                            closeSwipe()
                            onEdit()
                        }
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit transaction", tint = Color.White, modifier = Modifier.size(16.dp))
                        Text("Edit", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CobaltSecondary,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable {
                            closeSwipe()
                            onCategorize()
                        }
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(Icons.Default.Category, contentDescription = "Categorize transaction", tint = Color.White, modifier = Modifier.size(16.dp))
                        Text("Tag", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Left swipe reveal (Delete with confirmation)
        if (animatedOffset.value < -6f) {
            Row(
                modifier = Modifier
                    .matchParentSize()
                    .background(CrimsonError.copy(alpha = 0.16f))
                    .padding(horizontal = 10.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CrimsonError,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable {
                            closeSwipe()
                            onDeleteRequest()
                        }
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete transaction", tint = Color.White, modifier = Modifier.size(18.dp))
                        Text("Delete", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(animatedOffset.value.roundToInt(), 0) }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            val target = when {
                                dragOffset > snapThresholdPx -> maxRightRevealPx
                                dragOffset < -snapThresholdPx -> -maxLeftRevealPx
                                else -> 0f
                            }
                            scope.launch {
                                animatedOffset.animateTo(target, CardWiseMotion.CardSpring)
                                dragOffset = target
                            }
                        },
                        onDragCancel = {
                            closeSwipe()
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            val next = (dragOffset + dragAmount).coerceIn(-maxLeftRevealPx, maxRightRevealPx)
                            dragOffset = next
                        }
                    )
                }
        ) {
            content()
        }
    }
}

/**
 * Liquid Glass shimmer skeleton rows mirroring the transaction list layout.
 * Becomes static under Reduced Motion.
 */
@Composable
fun TransactionRowSkeletonList(
    rowCount: Int = 5,
    modifier: Modifier = Modifier
) {
    val style = LocalCardWiseVisualStyle.current
    val reducedMotion = rememberPrefersReducedMotion()

    val shimmerOffset = if (reducedMotion) {
        0.5f
    } else {
        val transition = rememberInfiniteTransition(label = "tx_skeleton_shimmer")
        val anim by transition.animateFloat(
            initialValue = -0.5f,
            targetValue = 1.5f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1250, easing = CardWiseMotion.TransitionEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "tx_shimmer_offset"
        )
        anim
    }

    val baseTint = if (style.isDark) Color.White.copy(alpha = 0.08f) else Color(0xFF94A3B8).copy(alpha = 0.16f)
    val highlightTint = if (style.isDark) Color.White.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.68f)
    val brush = if (reducedMotion) {
        Brush.linearGradient(listOf(baseTint, baseTint))
    } else {
        Brush.linearGradient(
            colors = listOf(baseTint, highlightTint, baseTint),
            start = Offset(shimmerOffset * 520f - 220f, 0f),
            end = Offset(shimmerOffset * 520f + 220f, 160f)
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("transaction_skeleton_list"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Summary card skeleton
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .livelyCardSurface(shape = RoundedCornerShape(22.dp), borderWidth = 1.dp)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(Modifier.width(108.dp).height(12.dp).clip(RoundedCornerShape(6.dp)).background(brush))
            Box(Modifier.width(164.dp).height(28.dp).clip(RoundedCornerShape(8.dp)).background(brush))
            Box(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)).background(brush))
        }

        repeat(rowCount) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .livelyCardSurface(shape = RoundedCornerShape(18.dp), borderWidth = 1.dp)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(brush))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(Modifier.fillMaxWidth(0.54f).height(14.dp).clip(RoundedCornerShape(7.dp)).background(brush))
                        Box(Modifier.width(68.dp).height(14.dp).clip(RoundedCornerShape(7.dp)).background(brush))
                    }
                    Box(Modifier.fillMaxWidth(0.72f).height(11.dp).clip(RoundedCornerShape(6.dp)).background(brush))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.width(64.dp).height(18.dp).clip(RoundedCornerShape(8.dp)).background(brush))
                        Box(Modifier.width(54.dp).height(18.dp).clip(RoundedCornerShape(8.dp)).background(brush))
                    }
                }
            }
        }
    }
}

/**
 * Refined Liquid Glass empty state shown when no transactions match active filters or no data exists yet.
 */
@Composable
fun TransactionsEmptyStateCard(
    title: String,
    subtitle: String,
    hasActiveFilters: Boolean,
    onClearFilters: (() -> Unit)? = null,
    onAddTransaction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val style = LocalCardWiseVisualStyle.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .livelyCardSurface(shape = RoundedCornerShape(22.dp), borderWidth = 1.dp)
            .padding(horizontal = 24.dp, vertical = 28.dp)
            .testTag("transactions_empty_state"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(58.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(
                    MaterialTheme.colorScheme.primary.copy(alpha = if (style.isDark) 0.20f else 0.12f)
                )
                .border(
                    1.dp,
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                    RoundedCornerShape(18.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.ReceiptLong,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
        }

        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (hasActiveFilters && onClearFilters != null) {
                OutlinedButton(
                    onClick = onClearFilters,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Clear Filters")
                }
            }
            if (onAddTransaction != null) {
                Button(
                    onClick = onAddTransaction,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add Expense")
                }
            }
        }
    }
}

/**
 * Helper to build sorted category allocation slices from pre-converted transaction amounts.
 */
fun buildCategoryAllocationSlices(
    categoryTotals: Map<String, Double>,
    totalSpend: Double,
    isDark: Boolean,
    maxNamedSlices: Int = 4
): List<CategoryAllocationSlice> {
    if (totalSpend <= 0.0 || categoryTotals.isEmpty()) return emptyList()
    val sorted = categoryTotals.entries
        .filter { it.value > 0.0 }
        .sortedByDescending { it.value }
    val top = sorted.take(maxNamedSlices)
    val restSum = sorted.drop(maxNamedSlices).sumOf { it.value }

    val result = mutableListOf<CategoryAllocationSlice>()
    top.forEach { (cat, amt) ->
        result += CategoryAllocationSlice(
            categoryKey = cat,
            label = CardCategories.displayLabel(cat),
            amount = amt,
            percent = ((amt / totalSpend) * 100.0).toFloat().coerceIn(0f, 100f),
            color = resolveCategoryAccentColor(cat, isDark = isDark)
        )
    }
    if (restSum > 0.01) {
        result += CategoryAllocationSlice(
            categoryKey = "OTHER_GROUP",
            label = "Other",
            amount = restSum,
            percent = ((restSum / totalSpend) * 100.0).toFloat().coerceIn(0f, 100f),
            color = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
        )
    }
    return result
}
