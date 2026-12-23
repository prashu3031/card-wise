package com.example.ui.theme

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.model.CardWiseDestination
import com.example.model.ExpenseSubPage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Centralized motion & transition design tokens for CardWise.
 * All screen transitions, card physics, chart reveals, and microinteractions derive from these constants.
 */
object CardWiseMotion {
    // Duration tokens tuned for crisp 120Hz responsiveness without dragging
    const val FastMs = 115
    const val StandardMs = 200
    const val PageMs = 260
    const val ComplexMs = 340
    const val ChartMs = 560

    // Easing curves (smooth iOS-grade exponential deceleration, never linear)
    val EnterEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)       // Crisp fluid ease-out for entering elements
    val ExitEasing = CubicBezierEasing(0.32f, 0f, 0.67f, 0f)         // Tight ease-in for exiting elements
    val TransitionEasing = CubicBezierEasing(0.25f, 0.1f, 0.25f, 1f) // Smooth symmetric curve for navigation
    val GentleDecelEasing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)

    // Spring physics
    val CardSpring = spring<Float>(
        dampingRatio = 0.84f,
        stiffness = Spring.StiffnessMedium
    )
    val CardDpSpring = spring<Dp>(
        dampingRatio = 0.84f,
        stiffness = Spring.StiffnessMedium
    )
    val IndicatorSpring = spring<Float>(
        dampingRatio = 0.78f,
        stiffness = Spring.StiffnessMediumLow
    )
    val ControlSpring = spring<Float>(
        dampingRatio = 0.84f,
        stiffness = Spring.StiffnessMedium
    )

    val PageOffsetSpec = tween<IntOffset>(durationMillis = PageMs, easing = TransitionEasing)

    fun duration(ms: Int, reducedMotion: Boolean): Int = if (reducedMotion) 0 else ms

    fun destinationOrder(destination: CardWiseDestination): Int = when (destination) {
        CardWiseDestination.OVERVIEW -> 0
        CardWiseDestination.EXPENSE_TRACKER -> 1
        CardWiseDestination.CARDS -> 2
        CardWiseDestination.BILLS -> 3
        else -> 4 + CardWiseDestination.entries.indexOf(destination)
    }

    fun subPageOrder(page: ExpenseSubPage): Int = ExpenseSubPage.entries.indexOf(page)

    fun pageSlideTransform(
        isForward: Boolean,
        reducedMotion: Boolean,
        isDeepLink: Boolean = false
    ): ContentTransform {
        if (reducedMotion || isDeepLink) {
            return ContentTransform(
                targetContentEnter = EnterTransition.None,
                initialContentExit = ExitTransition.None,
                sizeTransform = SizeTransform(clip = false)
            )
        }
        val enterSlideOffset: (Int) -> Int = { width ->
            val shift = (width * 0.16f).toInt().coerceAtLeast(36)
            if (isForward) shift else -shift
        }
        val exitSlideOffset: (Int) -> Int = { width ->
            val shift = (width * 0.10f).toInt().coerceAtLeast(24)
            if (isForward) -shift else shift
        }
        val enter = slideInHorizontally(
            animationSpec = tween(durationMillis = PageMs, easing = TransitionEasing),
            initialOffsetX = enterSlideOffset
        ) + fadeIn(
            animationSpec = tween(durationMillis = StandardMs, easing = EnterEasing)
        )
        val exit = slideOutHorizontally(
            animationSpec = tween(durationMillis = PageMs, easing = TransitionEasing),
            targetOffsetX = exitSlideOffset
        ) + fadeOut(
            animationSpec = tween(durationMillis = FastMs, easing = ExitEasing)
        )
        return ContentTransform(
            targetContentEnter = enter,
            initialContentExit = exit,
            sizeTransform = SizeTransform(clip = false)
        )
    }

    fun subPageSlideTransform(
        isForward: Boolean,
        reducedMotion: Boolean
    ): ContentTransform {
        if (reducedMotion) {
            return ContentTransform(
                targetContentEnter = EnterTransition.None,
                initialContentExit = ExitTransition.None,
                sizeTransform = SizeTransform(clip = false)
            )
        }
        val enter = slideInHorizontally(
            animationSpec = tween(durationMillis = StandardMs, easing = TransitionEasing),
            initialOffsetX = { w ->
                val shift = (w * 0.14f).toInt().coerceAtLeast(28)
                if (isForward) shift else -shift
            }
        ) + fadeIn(tween(durationMillis = StandardMs, easing = EnterEasing))
        val exit = slideOutHorizontally(
            animationSpec = tween(durationMillis = StandardMs, easing = TransitionEasing),
            targetOffsetX = { w ->
                val shift = (w * 0.08f).toInt().coerceAtLeast(18)
                if (isForward) -shift else shift
            }
        ) + fadeOut(tween(durationMillis = FastMs, easing = ExitEasing))
        return ContentTransform(
            targetContentEnter = enter,
            initialContentExit = exit,
            sizeTransform = SizeTransform(clip = false)
        )
    }

    fun cardDetailsTransform(
        isForward: Boolean,
        reducedMotion: Boolean
    ): ContentTransform {
        if (reducedMotion) {
            return ContentTransform(
                targetContentEnter = EnterTransition.None,
                initialContentExit = ExitTransition.None,
                sizeTransform = SizeTransform(clip = false)
            )
        }
        val enter = slideInHorizontally(
            animationSpec = tween(durationMillis = StandardMs, easing = EnterEasing),
            initialOffsetX = { w ->
                val shift = (w * 0.12f).toInt().coerceAtLeast(24)
                if (isForward) shift else -shift
            }
        ) + fadeIn(
            animationSpec = tween(durationMillis = StandardMs, easing = EnterEasing)
        ) + scaleIn(
            initialScale = 0.985f,
            animationSpec = tween(durationMillis = StandardMs, easing = EnterEasing)
        )
        val exit = slideOutHorizontally(
            animationSpec = tween(durationMillis = FastMs, easing = ExitEasing),
            targetOffsetX = { w ->
                val shift = (w * 0.08f).toInt().coerceAtLeast(16)
                if (isForward) -shift else shift
            }
        ) + fadeOut(
            animationSpec = tween(durationMillis = FastMs, easing = ExitEasing)
        )
        return ContentTransform(
            targetContentEnter = enter,
            initialContentExit = exit,
            sizeTransform = SizeTransform(clip = false)
        )
    }

    fun accordionEnter(reducedMotion: Boolean): EnterTransition =
        if (reducedMotion) EnterTransition.None
        else expandVertically(tween(StandardMs, easing = EnterEasing)) +
            fadeIn(tween(StandardMs, easing = EnterEasing))

    fun accordionExit(reducedMotion: Boolean): ExitTransition =
        if (reducedMotion) ExitTransition.None
        else shrinkVertically(tween(FastMs, easing = ExitEasing)) +
            fadeOut(tween(FastMs, easing = ExitEasing))

    fun modalEnter(reducedMotion: Boolean): EnterTransition =
        if (reducedMotion) EnterTransition.None
        else slideInVertically(
            animationSpec = tween(durationMillis = StandardMs, easing = EnterEasing),
            initialOffsetY = { (it * 0.06f).toInt().coerceAtLeast(16) }
        ) + fadeIn(
            animationSpec = tween(durationMillis = StandardMs, easing = EnterEasing)
        ) + scaleIn(
            initialScale = 0.97f,
            animationSpec = tween(durationMillis = StandardMs, easing = EnterEasing)
        )

    fun modalExit(reducedMotion: Boolean): ExitTransition =
        if (reducedMotion) ExitTransition.None
        else fadeOut(tween(durationMillis = FastMs, easing = ExitEasing)) +
            slideOutVertically(
                animationSpec = tween(durationMillis = FastMs, easing = ExitEasing),
                targetOffsetY = { (it * 0.04f).toInt().coerceAtLeast(10) }
            )
}

/**
 * Tactile press scale microinteraction using centralized fast duration token.
 */
fun Modifier.pressableControlScale(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.972f,
    enabled: Boolean = true
): Modifier = composed {
    val reducedMotion = rememberPrefersReducedMotion()
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && pressed && !reducedMotion) pressedScale else 1f,
        animationSpec = if (reducedMotion) tween(0) else tween(CardWiseMotion.FastMs, easing = CardWiseMotion.EnterEasing),
        label = "control_press_scale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Smoothly transitions financial values or privacy-masked amounts using crossfade + subtle vertical slide,
 * without ever interpolating fake intermediate monetary figures.
 */
@Composable
fun FinancialAnimatedText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    maxLines: Int = 1,
    overflow: TextOverflow = TextOverflow.Ellipsis,
    textAlign: TextAlign? = null,
    softWrap: Boolean = true
) {
    val reducedMotion = rememberPrefersReducedMotion()
    if (reducedMotion) {
        Text(
            text = text,
            modifier = modifier,
            style = style,
            color = color,
            maxLines = maxLines,
            overflow = overflow,
            textAlign = textAlign,
            softWrap = softWrap
        )
        return
    }

    AnimatedContent(
        targetState = text,
        transitionSpec = {
            (
                fadeIn(tween(CardWiseMotion.StandardMs, easing = CardWiseMotion.EnterEasing)) +
                    slideInVertically(tween(CardWiseMotion.StandardMs, easing = CardWiseMotion.EnterEasing)) { h -> (h * 0.28f).toInt() }
                ) togetherWith (
                fadeOut(tween(CardWiseMotion.FastMs, easing = CardWiseMotion.ExitEasing)) +
                    slideOutVertically(tween(CardWiseMotion.FastMs, easing = CardWiseMotion.ExitEasing)) { h -> -(h * 0.22f).toInt() }
                ) using SizeTransform(clip = false)
        },
        modifier = modifier,
        label = "financial_animated_text"
    ) { targetText ->
        Text(
            text = targetText,
            style = style,
            color = color,
            maxLines = maxLines,
            overflow = overflow,
            textAlign = textAlign,
            softWrap = softWrap
        )
    }
}

/**
 * GPU-friendly vertical fade-in + subtle rise entrance for list/detail sections.
 * Triggers cleanly once on insertion and respects system Reduced Motion.
 */
@Composable
fun StaggeredSectionEntrance(
    index: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val reducedMotion = rememberPrefersReducedMotion()
    if (reducedMotion) {
        Box(modifier = modifier) { content() }
        return
    }

    var played by remember { mutableStateOf(false) }
    val alpha = remember { Animatable(if (played) 1f else 0f) }
    val offsetY = remember { Animatable(if (played) 0f else 18f) }

    LaunchedEffect(Unit) {
        if (!played) {
            val staggerMs = (index.coerceIn(0, 6) * 32L)
            if (staggerMs > 0L) delay(staggerMs)
            val animA = launch {
                alpha.animateTo(1f, tween(CardWiseMotion.StandardMs, easing = CardWiseMotion.EnterEasing))
            }
            val animY = launch {
                offsetY.animateTo(0f, tween(CardWiseMotion.PageMs, easing = CardWiseMotion.EnterEasing))
            }
            animA.join()
            animY.join()
            played = true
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
 * Smooth modal content wrapper using vertical entrance + fade.
 */
@Composable
fun AnimatedModalBody(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val reducedMotion = rememberPrefersReducedMotion()
    if (reducedMotion) {
        Box(modifier = modifier) { content() }
        return
    }
    val alpha = remember { Animatable(0.90f) }
    val scale = remember { Animatable(0.97f) }
    val transY = remember { Animatable(14f) }

    LaunchedEffect(Unit) {
        launch { alpha.animateTo(1f, tween(CardWiseMotion.FastMs, easing = CardWiseMotion.EnterEasing)) }
        launch { scale.animateTo(1f, tween(CardWiseMotion.StandardMs, easing = CardWiseMotion.EnterEasing)) }
        launch { transY.animateTo(0f, tween(CardWiseMotion.StandardMs, easing = CardWiseMotion.EnterEasing)) }
    }

    Box(
        modifier = modifier.graphicsLayer {
            this.alpha = alpha.value
            this.scaleX = scale.value
            this.scaleY = scale.value
            this.translationY = transY.value
        }
    ) {
        content()
    }
}

/**
 * Clean Liquid-Glass shimmer skeleton displayed only while initial portfolio data is loading.
 * Stops immediately once real data arrives and becomes static under Reduced Motion.
 */
@Composable
fun CardWiseLoadingSkeleton(
    modifier: Modifier = Modifier
) {
    val style = LocalCardWiseVisualStyle.current
    val reducedMotion = rememberPrefersReducedMotion()

    val shimmerOffset = if (reducedMotion) {
        0.5f
    } else {
        val transition = rememberInfiniteTransition(label = "cardwise_loading_shimmer")
        val anim by transition.animateFloat(
            initialValue = -0.4f,
            targetValue = 1.4f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = CardWiseMotion.TransitionEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "shimmer_offset"
        )
        anim
    }

    val baseTint = if (style.isDark) Color.White.copy(alpha = 0.08f) else Color(0xFF94A3B8).copy(alpha = 0.16f)
    val highlightTint = if (style.isDark) Color.White.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.62f)
    val shimmerBrush = if (reducedMotion) {
        Brush.linearGradient(listOf(baseTint, baseTint))
    } else {
        Brush.linearGradient(
            colors = listOf(baseTint, highlightTint, baseTint),
            start = Offset(shimmerOffset * 500f - 200f, 0f),
            end = Offset(shimmerOffset * 500f + 240f, 220f)
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("loading_skeleton_screen"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero skeleton
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .livelyCardSurface(shape = RoundedCornerShape(26.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(Modifier.width(120.dp).height(14.dp).clip(RoundedCornerShape(8.dp)).background(shimmerBrush))
            Box(Modifier.width(200.dp).height(34.dp).clip(RoundedCornerShape(10.dp)).background(shimmerBrush))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.weight(1f).height(54.dp).clip(RoundedCornerShape(16.dp)).background(shimmerBrush))
                Box(Modifier.weight(1f).height(54.dp).clip(RoundedCornerShape(16.dp)).background(shimmerBrush))
            }
        }

        // Card wallet skeleton
        Box(
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .aspectRatio(1.586f)
                .clip(RoundedCornerShape(22.dp))
                .background(shimmerBrush)
                .align(Alignment.Start)
        )

        // Spending panel skeleton
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .livelyCardSurface(shape = RoundedCornerShape(24.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(Modifier.width(150.dp).height(16.dp).clip(RoundedCornerShape(8.dp)).background(shimmerBrush))
            Box(Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(16.dp)).background(shimmerBrush))
            Spacer(Modifier.height(2.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(14.dp)).background(shimmerBrush))
                Box(Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(14.dp)).background(shimmerBrush))
            }
        }
    }
}
