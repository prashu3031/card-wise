package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.domain.CardArtworkRegistry
import com.example.domain.WalletColorPalette
import com.example.domain.WalletMaterialStyle
import com.example.model.CreditCard
import com.example.ui.theme.LocalCardWiseVisualStyle
import com.example.ui.theme.rememberPrefersReducedMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor
import kotlin.random.Random

@Immutable
private data class WalletIssuerStyle(
    val brandColor: Color,
    val badgeBg: Color,
    val badgeInk: Color,
    val monogram: String
)

private val WalletBadgeVisualSize = 28.dp
private val WalletBadgeSlotStep = 48.dp
private val WalletOuterRadius = 18.dp
private val WalletSideOverhang = 14.dp

/**
 * Remembers the last settled card index per carousel instance so navigating from
 * Home -> Cards can play the mild left/right slide transition into the newly chosen
 * card without restoring stale saved PagerState or overwriting the user's choice.
 */
private object WalletCarouselTransitionState {
    val lastVisitedCardIdByTag = mutableMapOf<String, String>()
}

private fun resolveIssuerStyle(card: CreditCard): WalletIssuerStyle {
    val bank = card.bankName.lowercase(Locale.US)
    val name = card.cardName.lowercase(Locale.US)
    return when {
        bank.contains("chase") -> WalletIssuerStyle(Color(0xFF1D6CE0), Color(0xFF117ACA), Color.White, "CH")
        bank.contains("citi") -> WalletIssuerStyle(Color(0xFF0076CE), Color(0xFF003B70), Color.White, "CT")
        bank.contains("american express") || bank.contains("amex") -> WalletIssuerStyle(
            Color(0xFF006FCF), Color(0xFF006FCF), Color.White, "AX"
        )
        bank.contains("capital one") -> WalletIssuerStyle(Color(0xFFD03027), Color(0xFF004977), Color.White, "C1")
        bank.contains("hsbc") -> WalletIssuerStyle(Color(0xFFDB0011), Color(0xFFDB0011), Color.White, "HS")
        bank.contains("bank of america") || bank.contains("bofa") -> WalletIssuerStyle(
            Color(0xFFE31837), Color(0xFF012169), Color.White, "BA"
        )
        bank.contains("wells fargo") -> WalletIssuerStyle(Color(0xFFD71E28), Color(0xFFD71E28), Color(0xFFFFCD41), "WF")
        bank.contains("discover") -> WalletIssuerStyle(Color(0xFFF97316), Color(0xFFEA580C), Color.White, "DS")
        bank.contains("hdfc") -> WalletIssuerStyle(Color(0xFF1E5CB8), Color(0xFF004C8F), Color.White, "HD")
        bank.contains("icici") -> WalletIssuerStyle(Color(0xFFF37021), Color(0xFFB02A30), Color.White, "IC")
        bank.contains("sbi") -> WalletIssuerStyle(Color(0xFF1D74C5), Color(0xFF280071), Color.White, "SB")
        bank.contains("axis") -> WalletIssuerStyle(Color(0xFFAE1B59), Color(0xFF97144D), Color.White, "AX")
        bank.contains("barclays") -> WalletIssuerStyle(Color(0xFF00AEEF), Color(0xFF00395D), Color.White, "BC")
        bank.contains("apple") || name.contains("apple card") -> WalletIssuerStyle(
            Color(0xFF94A3B8), Color(0xFF334155), Color.White, "AP"
        )
        bank.contains("kotak") -> WalletIssuerStyle(Color(0xFFED1C24), Color(0xFF003874), Color.White, "KT")
        bank.contains("idfc") -> WalletIssuerStyle(Color(0xFF9D1D27), Color(0xFF9D1D27), Color.White, "ID")
        bank.contains("goldman") -> WalletIssuerStyle(Color(0xFF60A5FA), Color(0xFF0F172A), Color.White, "GS")
        else -> {
            val cleaned = card.bankName
                .trim()
                .split(Regex("\\s+"))
                .filter { it.isNotBlank() }
            val monogram = when {
                cleaned.size >= 2 -> "${cleaned[0].first()}${cleaned[1].first()}".uppercase(Locale.US)
                cleaned.size == 1 -> cleaned[0].take(2).uppercase(Locale.US)
                else -> "CW"
            }
            WalletIssuerStyle(Color(0xFF3B82F6), Color(0xFF1E3A8A), Color.White, monogram)
        }
    }
}

/**
 * Compact, physical stitched-leather wallet card switcher with buttery 60/120fps GPU transitions.
 *
 * Layered anatomy (back to front):
 * 1. Soft brand-colored ambient glow (lerped live on GPU during swipe).
 * 2. Dark charcoal rear wallet wall extending wider & slightly higher than the front flap to form
 *    a realistic card slot cavity.
 * 3. Pre-composed [HorizontalPager] cards fanning smoothly inside the cavity (clipped above the
 *    wallet bottom edge so cards never poke out beneath the leather).
 * 4. Full-perimeter stitched matte navy-slate leather front pocket with bold `CardWise` wordmark.
 * 5. Right-edge folded emerald leather clasp tab with animated white checkmark badge.
 */
@Composable
fun WalletPocketCardCarousel(
    cards: List<CreditCard>,
    activeCardId: String?,
    onSelectCard: (String) -> Unit,
    onCardClick: (Int, CreditCard) -> Unit,
    onAddCardClick: () -> Unit,
    walletColorOverrides: Map<String, Long> = emptyMap(),
    hideBalances: Boolean = false,
    carouselTag: String = "horizontal_card_carousel",
    modifier: Modifier = Modifier
) {
    if (cards.isEmpty()) return

    val reducedMotion = rememberPrefersReducedMotion()
    val visualStyle = LocalCardWiseVisualStyle.current
    val density = LocalDensity.current

    val issuerStyles = remember(cards) { cards.map(::resolveIssuerStyle) }
    val materialStyles = remember(cards, walletColorOverrides) {
        cards.map { card ->
            val argb = walletColorOverrides[card.id] ?: WalletColorPalette.DEFAULT_COLOR_ARGB
            WalletColorPalette.computeMaterialStyle(argb)
        }
    }
    val cardIds = remember(cards) { cards.map { it.id } }
    val currentCards by rememberUpdatedState(cards)
    val currentActiveId by rememberUpdatedState(activeCardId)
    val currentOnSelectCard by rememberUpdatedState(onSelectCard)

    val targetInitialIdx = remember(cardIds) {
        cards.indexOfFirst { it.id == activeCardId }.coerceAtLeast(0)
    }

    // Start from the previously viewed card on this carousel (if different) so entering
    // from Home plays the silky left/right card slide right into the newly selected card.
    val entranceStartIdx = remember(cardIds, carouselTag) {
        if (reducedMotion || cards.size <= 1) {
            targetInitialIdx
        } else {
            val prevId = WalletCarouselTransitionState.lastVisitedCardIdByTag[carouselTag]
            val prevIdx = prevId?.let { id -> cards.indexOfFirst { it.id == id } } ?: -1
            if (prevIdx >= 0 && prevIdx != targetInitialIdx) prevIdx else targetInitialIdx
        }
    }
    val hasEntranceSlide = entranceStartIdx != targetInitialIdx

    // Intentionally non-saveable so SaveableStateHolder cannot restore a stale card
    // (or overwrite a fresh selection made on another tab) when entering this screen.
    val pagerState = remember(cardIds) {
        PagerState(
            currentPage = entranceStartIdx,
            currentPageOffsetFraction = 0f,
            pageCount = { currentCards.size }
        )
    }

    val walletSpring = remember {
        spring<Float>(
            dampingRatio = 0.82f,
            stiffness = Spring.StiffnessMediumLow
        )
    }
    val settleSpring = remember {
        spring<Float>(
            dampingRatio = 0.72f,
            stiffness = 440f
        )
    }

    val flingBehavior = PagerDefaults.flingBehavior(
        state = pagerState,
        snapPositionalThreshold = 0.24f,
        snapAnimationSpec = if (reducedMotion) snap() else walletSpring
    )

    val isUserDragging by pagerState.interactionSource.collectIsDraggedAsState()
    var lastSyncedCardId by remember(cardIds) {
        mutableStateOf(cards.getOrNull(targetInitialIdx)?.id)
    }
    var pendingTargetCardId by remember(cardIds) {
        mutableStateOf(if (hasEntranceSlide) cards.getOrNull(targetInitialIdx)?.id else null)
    }
    var isProgrammaticScroll by remember(cardIds) { mutableStateOf(hasEntranceSlide) }
    var scrollRequestSeq by remember(cardIds) { mutableIntStateOf(0) }

    // If the user puts a finger down during a programmatic animation, yield immediately.
    LaunchedEffect(isUserDragging) {
        if (isUserDragging) {
            pendingTargetCardId = null
            isProgrammaticScroll = false
        }
    }

    // Single owner for programmatic pager sync (entrance slide, badge taps, external card changes).
    // Intentionally NOT keyed on isUserDragging so lifting a finger after a swipe never yanks
    // the card back to the old activeCardId before the fling finishes settling.
    LaunchedEffect(pagerState, activeCardId, scrollRequestSeq) {
        val desiredCardId = pendingTargetCardId ?: activeCardId ?: return@LaunchedEffect
        val isExplicitRequest = pendingTargetCardId != null
        // Skip if activeCardId only echoed back what the pager already settled on, or while user drags/flings.
        if (!isExplicitRequest && (desiredCardId == lastSyncedCardId || pagerState.isScrollInProgress || isUserDragging)) {
            return@LaunchedEffect
        }
        val targetIdx = currentCards.indexOfFirst { it.id == desiredCardId }
        if (targetIdx < 0) {
            pendingTargetCardId = null
            isProgrammaticScroll = false
            return@LaunchedEffect
        }
        val isMisaligned = pagerState.currentPage != targetIdx ||
            abs(pagerState.currentPageOffsetFraction) > 0.002f
        if (!isMisaligned) {
            lastSyncedCardId = desiredCardId
            WalletCarouselTransitionState.lastVisitedCardIdByTag[carouselTag] = desiredCardId
            pendingTargetCardId = null
            isProgrammaticScroll = false
            return@LaunchedEffect
        }
        val isEntrance = isExplicitRequest && pagerState.currentPage == entranceStartIdx && hasEntranceSlide
        isProgrammaticScroll = true
        try {
            if (isEntrance) {
                delay(16L)
            }
            if (reducedMotion || abs(targetIdx - pagerState.currentPage) > 3) {
                pagerState.scrollToPage(targetIdx)
            } else {
                pagerState.animateScrollToPage(targetIdx, animationSpec = walletSpring)
            }
            if (pagerState.currentPage != targetIdx || abs(pagerState.currentPageOffsetFraction) > 0.001f) {
                pagerState.scrollToPage(targetIdx)
            }
            lastSyncedCardId = desiredCardId
            WalletCarouselTransitionState.lastVisitedCardIdByTag[carouselTag] = desiredCardId
            pendingTargetCardId = null
        } finally {
            isProgrammaticScroll = false
        }
    }

    // Watchdog: if an interrupted gesture ever leaves the pager resting at a fractional offset,
    // settle cleanly onto the nearest card (pagerState.currentPage) instead of pulling back.
    LaunchedEffect(pagerState, pagerState.isScrollInProgress, isUserDragging) {
        if (pagerState.isScrollInProgress || isUserDragging || isProgrammaticScroll) return@LaunchedEffect
        if (abs(pagerState.currentPageOffsetFraction) <= 0.002f) return@LaunchedEffect
        delay(120L)
        if (!pagerState.isScrollInProgress && !isUserDragging && !isProgrammaticScroll &&
            abs(pagerState.currentPageOffsetFraction) > 0.002f
        ) {
            val targetIdx = pendingTargetCardId
                ?.let { id -> currentCards.indexOfFirst { it.id == id }.takeIf { it >= 0 } }
                ?: pagerState.currentPage.coerceIn(0, currentCards.lastIndex)
            isProgrammaticScroll = true
            try {
                if (reducedMotion) {
                    pagerState.scrollToPage(targetIdx)
                } else {
                    pagerState.animateScrollToPage(targetIdx, animationSpec = walletSpring)
                }
                if (pagerState.currentPage != targetIdx || abs(pagerState.currentPageOffsetFraction) > 0.001f) {
                    pagerState.scrollToPage(targetIdx)
                }
                currentCards.getOrNull(targetIdx)?.id?.let { settledId ->
                    lastSyncedCardId = settledId
                    WalletCarouselTransitionState.lastVisitedCardIdByTag[carouselTag] = settledId
                    if (settledId != currentActiveId) {
                        currentOnSelectCard(settledId)
                    }
                }
                pendingTargetCardId = null
            } finally {
                isProgrammaticScroll = false
            }
        }
    }

    // Only notify parent when a genuine user gesture settles cleanly on a whole card.
    LaunchedEffect(pagerState) {
        snapshotFlow {
            Triple(
                pagerState.settledPage,
                pagerState.isScrollInProgress,
                pagerState.currentPageOffsetFraction
            )
        }
            .distinctUntilChanged()
            .collect { (settled, scrolling, offsetFraction) ->
                if (isProgrammaticScroll || pendingTargetCardId != null || scrolling || abs(offsetFraction) >= 0.01f) {
                    return@collect
                }
                val targetCard = currentCards.getOrNull(settled) ?: return@collect
                if (targetCard.id != lastSyncedCardId) {
                    lastSyncedCardId = targetCard.id
                    WalletCarouselTransitionState.lastVisitedCardIdByTag[carouselTag] = targetCard.id
                    if (targetCard.id != currentActiveId) {
                        currentOnSelectCard(targetCard.id)
                    }
                }
            }
    }

    // Subtle card tuck + clasp snap pulse when a card settles into the wallet
    val tuckOffsetPx = remember { Animatable(0f) }
    val claspPopScale = remember { Animatable(1f) }
    var lastSettledIndex by remember(pagerState) { mutableIntStateOf(pagerState.settledPage) }

    LaunchedEffect(pagerState, pagerState.settledPage, reducedMotion) {
        val newPage = pagerState.settledPage
        if (newPage != lastSettledIndex) {
            lastSettledIndex = newPage
            if (!reducedMotion) {
                val tuckPx = with(density) { 5.dp.toPx() }
                launch {
                    tuckOffsetPx.animateTo(tuckPx, tween(durationMillis = 105))
                    tuckOffsetPx.animateTo(0f, settleSpring)
                }
                launch {
                    claspPopScale.snapTo(0.86f)
                    claspPopScale.animateTo(1.09f, tween(durationMillis = 125))
                    claspPopScale.animateTo(1f, settleSpring)
                }
            }
        }
    }

    val liveDisplayIndex by remember(pagerState, cards.size) {
        derivedStateOf {
            pagerState.currentPage.coerceIn(0, cards.lastIndex)
        }
    }
    val activeCard = cards[liveDisplayIndex]
    val activeMaterialStyle = materialStyles[liveDisplayIndex]

    fun brandColorAtProgress(): Color {
        val rawPos = (pagerState.currentPage + pagerState.currentPageOffsetFraction)
            .coerceIn(0f, cards.lastIndex.toFloat())
        val low = floor(rawPos).toInt().coerceIn(0, issuerStyles.lastIndex)
        val high = (low + 1).coerceIn(0, issuerStyles.lastIndex)
        val frac = (rawPos - low).coerceIn(0f, 1f)
        return lerp(issuerStyles[low].brandColor, issuerStyles[high].brandColor, frac)
    }

    fun materialStyleAtProgress(): WalletMaterialStyle {
        val rawPos = (pagerState.currentPage + pagerState.currentPageOffsetFraction)
            .coerceIn(0f, cards.lastIndex.toFloat())
        val low = floor(rawPos).toInt().coerceIn(0, materialStyles.lastIndex)
        val high = (low + 1).coerceIn(0, materialStyles.lastIndex)
        val frac = (rawPos - low).coerceIn(0f, 1f)
        return if (low == high || frac == 0f) {
            materialStyles[low]
        } else {
            WalletColorPalette.lerpMaterialStyle(materialStyles[low], materialStyles[high], frac)
        }
    }

    fun selectPage(targetIdx: Int) {
        if (targetIdx !in cards.indices) return
        val targetCard = cards[targetIdx]
        pendingTargetCardId = targetCard.id
        scrollRequestSeq++
        if (targetCard.id != currentActiveId) {
            currentOnSelectCard(targetCard.id)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .testTag("wallet_pocket_carousel")
    ) {
        // Compact physical wallet proportions (~30% smaller than full-width card carousels)
        val cardWidth = if (maxWidth < 520.dp) {
            (maxWidth - 134.dp).coerceIn(216.dp, 248.dp)
        } else {
            248.dp
        }
        val cardHeight = cardWidth / CardArtworkRegistry.STANDARD_CARD_ASPECT_RATIO
        val walletWidth = (cardWidth + WalletSideOverhang * 2).coerceAtMost(maxWidth - 40.dp)

        // Exact vertical layering mimicking a real stitched pocket wallet
        val cardTopY = 6.dp
        val cardPeekHeight = (cardHeight * 0.43f).coerceIn(58.dp, 68.dp)
        val backWallTopY = cardTopY + (cardPeekHeight * 0.46f)
        val frontPocketTopY = cardTopY + cardPeekHeight
        val frontPocketHeight = 92.dp
        val stageHeight = frontPocketTopY + frontPocketHeight
        val backWallHeight = stageHeight - backWallTopY
        val sidePad = ((maxWidth - cardWidth) / 2f).coerceAtLeast(24.dp)
        val cardPeekPullPx = with(density) { 22.dp.toPx() }
        val cardVerticalDropPx = with(density) { 14.dp.toPx() }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 18.dp, bottom = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            // =========================================================================
            // 1. COMPACT STITCHED WALLET STAGE
            // =========================================================================
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(stageHeight + 4.dp)
                    .drawBehind {
                        // Restrained soft ambient halo beneath the card holder
                        val glowColor = brandColorAtProgress()
                        val glowAlpha = if (visualStyle.isDark) 0.11f else 0.065f
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(glowColor.copy(alpha = glowAlpha), Color.Transparent),
                                center = Offset(size.width * 0.5f, size.height * 0.44f),
                                radius = size.width * 0.42f
                            ),
                            radius = size.width * 0.42f,
                            center = Offset(size.width * 0.5f, size.height * 0.44f)
                        )
                    },
                contentAlignment = Alignment.TopCenter
            ) {
                // Layer 1 (Back): Darker rear wallet wall forming the physical slot cavity
                Box(
                    modifier = Modifier
                        .offset(y = backWallTopY)
                        .width(walletWidth)
                        .height(backWallHeight)
                        .zIndex(0f)
                        .shadow(
                            elevation = 8.dp,
                            shape = RoundedCornerShape(WalletOuterRadius),
                            ambientColor = Color.Black.copy(alpha = 0.24f),
                            spotColor = Color.Black.copy(alpha = 0.30f)
                        )
                        .clip(RoundedCornerShape(WalletOuterRadius))
                        .drawBehind {
                            val mat = materialStyleAtProgress()
                            drawRect(
                                brush = Brush.verticalGradient(
                                    listOf(mat.backWallTop, mat.backWallBottom)
                                )
                            )
                            drawRoundRect(
                                color = Color.White.copy(alpha = if (mat.isLightMaterial) 0.22f else 0.09f),
                                cornerRadius = CornerRadius(WalletOuterRadius.toPx(), WalletOuterRadius.toPx()),
                                style = Stroke(width = 0.8.dp.toPx())
                            )
                        }
                )

                // Layer 2 (Middle): Fanning cards clipped above the wallet bottom edge
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(stageHeight - 6.dp)
                        .clipToBounds()
                        .zIndex(1f)
                ) {
                    HorizontalPager(
                        state = pagerState,
                        beyondViewportPageCount = cards.size.coerceIn(1, 2),
                        contentPadding = PaddingValues(horizontal = sidePad),
                        pageSpacing = 12.dp,
                        flingBehavior = flingBehavior,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(cardHeight + cardTopY + 12.dp)
                            .padding(top = cardTopY)
                            .testTag(carouselTag)
                    ) { page ->
                        val card = cards[page]
                        val isSelected = page == liveDisplayIndex
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .zIndex(if (isSelected) 2f else 1f)
                                .graphicsLayer {
                                    // Pure GPU snapshot read -> zero Compose recompositions per frame!
                                    val signedOffset = ((page - pagerState.currentPage) - pagerState.currentPageOffsetFraction)
                                        .coerceIn(-1.6f, 1.6f)
                                    val absDist = abs(signedOffset).coerceIn(0f, 1f)
                                    val settleDeadzone = if (absDist < 0.005f) 0f else absDist

                                    val baseScale = if (reducedMotion) {
                                        if (isSelected) 1f else 0.93f
                                    } else {
                                        1f - (settleDeadzone * 0.095f)
                                    }
                                    val activeTuck = if (page == pagerState.settledPage && absDist < 0.08f) {
                                        tuckOffsetPx.value
                                    } else {
                                        0f
                                    }

                                    cameraDistance = 14f * this.density
                                    scaleX = baseScale
                                    scaleY = baseScale
                                    rotationZ = if (reducedMotion) 0f else (signedOffset * 6.0f).coerceIn(-9f, 9f)
                                    rotationY = if (reducedMotion) 0f else (-signedOffset * 8.5f).coerceIn(-12f, 12f)
                                    translationX = if (reducedMotion) 0f else (-signedOffset * cardPeekPullPx)
                                    translationY = if (reducedMotion) 0f else (settleDeadzone * cardVerticalDropPx) + activeTuck
                                    // Keep idle wallet crisp & uncluttered; neighbor cards smoothly emerge on drag
                                    val dragReveal = (abs(pagerState.currentPageOffsetFraction) / 0.14f).coerceIn(0f, 1f)
                                    val neighborAlpha = if (absDist <= 0.08f) {
                                        1f
                                    } else {
                                        val baseFade = (1f - settleDeadzone * 0.20f)
                                        val idleMask = (1f - ((absDist - 0.12f) / 0.55f).coerceIn(0f, 1f))
                                        baseFade * maxOf(idleMask, dragReveal)
                                    }
                                    alpha = if (reducedMotion) {
                                        if (isSelected) 1f else 0f
                                    } else {
                                        neighborAlpha
                                    }
                                }
                        ) {
                            VerifiedCardArtwork(
                                card = card,
                                showBalancesOnFace = false,
                                hideBalances = hideBalances,
                                isSelected = isSelected,
                                walletAspectMode = true,
                                activeTiltProvider = {
                                    val dist = abs((page - pagerState.currentPage) - pagerState.currentPageOffsetFraction)
                                        .coerceIn(0f, 1f)
                                    (dist * 0.65f).coerceIn(0f, 1f)
                                },
                                lightXProvider = {
                                    val offset = ((page - pagerState.currentPage) - pagerState.currentPageOffsetFraction)
                                        .coerceIn(-1f, 1f)
                                    (0.5f - offset * 0.30f).coerceIn(0f, 1f)
                                },
                                onClick = {
                                    if (page == pagerState.currentPage) {
                                        onCardClick(page, card)
                                    } else {
                                        selectPage(page)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // Layer 3 (Front): Stitched physical leather / brushed-metal pocket + contrasting clasp
                WalletFrontLeatherFlap(
                    walletWidth = walletWidth,
                    pocketHeight = frontPocketHeight,
                    activeMaterial = activeMaterialStyle,
                    claspPopScaleProvider = { claspPopScale.value },
                    liveMaterialProvider = ::materialStyleAtProgress,
                    onClick = { onCardClick(liveDisplayIndex, activeCard) },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = frontPocketTopY)
                        .zIndex(5f)
                        .testTag("card_details_strip_${activeCard.id}")
                )
            }

            Spacer(modifier = Modifier.height(26.dp))

            // =========================================================================
            // 2. SYNCED ISSUER LOGO PILL SELECTOR (sliding ring locked to finger)
            // =========================================================================
            WalletIssuerSelectorPill(
                cards = cards,
                issuerStyles = issuerStyles,
                pagerState = pagerState,
                reducedMotion = reducedMotion,
                onSelectCardIndex = ::selectPage,
                onAddCardClick = onAddCardClick,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    }
}

@Composable
private fun WalletFrontLeatherFlap(
    walletWidth: Dp,
    pocketHeight: Dp,
    activeMaterial: WalletMaterialStyle,
    claspPopScaleProvider: () -> Float,
    liveMaterialProvider: () -> WalletMaterialStyle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pocketShape = RoundedCornerShape(WalletOuterRadius)
    val claspShape = RoundedCornerShape(
        topStart = 21.dp,
        bottomStart = 21.dp,
        topEnd = 6.dp,
        bottomEnd = 6.dp
    )
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .width(walletWidth)
            .height(pocketHeight)
    ) {
        // Stitched physical card-holder body (leather micro-grain or subtle brushed titanium/gold)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .shadow(
                    elevation = 10.dp,
                    shape = pocketShape,
                    ambientColor = Color.Black.copy(alpha = 0.28f),
                    spotColor = Color.Black.copy(alpha = 0.36f)
                )
                .clip(pocketShape)
                .drawWithCache {
                    val outerR = WalletOuterRadius.toPx()
                    val stitchInset = 6.5.dp.toPx()
                    val stitchRadius = (outerR - stitchInset).coerceAtLeast(4.dp.toPx())
                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(4.2.dp.toPx(), 3.2.dp.toPx()), 0f)
                    val stitchStroke = Stroke(width = 1.dp.toPx(), pathEffect = dashEffect)
                    val outerRim = Stroke(width = 1.dp.toPx())
                    val stitchTopLeft = Offset(stitchInset, stitchInset)
                    val stitchSize = Size(
                        size.width - stitchInset * 2f,
                        size.height - stitchInset * 2f
                    )
                    // Deterministic fine pebble-leather grain speckles (cached once, zero per-frame alloc)
                    val rng = Random(42)
                    val grainPointsLight = ArrayList<Offset>(180)
                    val grainPointsDark = ArrayList<Offset>(180)
                    repeat(180) {
                        grainPointsLight.add(Offset(rng.nextFloat() * size.width, rng.nextFloat() * size.height))
                        grainPointsDark.add(Offset(rng.nextFloat() * size.width, rng.nextFloat() * size.height))
                    }
                    val brushStepPx = 2.6.dp.toPx()
                    val brushedStrokePx = 0.8.dp.toPx()

                    onDrawBehind {
                        val mat = liveMaterialProvider()
                        // Subtle physical tonal bevel
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(mat.surfaceTop, mat.surfaceMid, mat.surfaceBottom)
                            )
                        )
                        if (mat.isMetallicFinish) {
                            // Fine horizontal brushed-metal lines for titanium, gold & sand holders
                            var y = 0f
                            var lineIdx = 0
                            while (y < size.height) {
                                val lineAlpha = if (lineIdx % 2 == 0) 0.045f else 0.025f
                                val lineColor = if (lineIdx % 2 == 0) Color.White.copy(alpha = lineAlpha)
                                else Color.Black.copy(alpha = lineAlpha)
                                drawLine(
                                    color = lineColor,
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = brushedStrokePx
                                )
                                y += brushStepPx
                                lineIdx++
                            }
                        } else {
                            // Subtle pebble-leather grain micro-texture
                            val lightSpeck = Color.White.copy(alpha = 0.026f)
                            val darkSpeck = Color.Black.copy(alpha = 0.045f)
                            for (i in grainPointsLight.indices) {
                                drawCircle(color = lightSpeck, radius = 0.9f, center = grainPointsLight[i])
                                drawCircle(color = darkSpeck, radius = 1.0f, center = grainPointsDark[i])
                            }
                        }
                        // Crisp top lip bevel highlight
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = if (mat.isLightMaterial) 0.34f else 0.16f),
                                    Color.White.copy(alpha = if (mat.isLightMaterial) 0.08f else 0.03f),
                                    Color.Transparent
                                ),
                                startY = 0f,
                                endY = 7.dp.toPx()
                            )
                        )
                        // Subtle bottom pocket depth crease
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.Black.copy(alpha = if (mat.isLightMaterial) 0.08f else 0.14f)
                                ),
                                startY = size.height - 10.dp.toPx(),
                                endY = size.height
                            )
                        )
                        // Full 4-sided perimeter leather stitching
                        drawRoundRect(
                            color = mat.stitchColor,
                            topLeft = stitchTopLeft,
                            size = stitchSize,
                            cornerRadius = CornerRadius(stitchRadius, stitchRadius),
                            style = stitchStroke
                        )
                        // Clean outer rim edge highlight
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                listOf(
                                    mat.rimHighlightColor,
                                    mat.rimHighlightColor.copy(alpha = mat.rimHighlightColor.alpha * 0.25f),
                                    mat.rimShadowColor
                                )
                            ),
                            cornerRadius = CornerRadius(outerR, outerR),
                            style = outerRim
                        )
                    }
                }
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                )
                .padding(start = 22.dp, end = 64.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                text = "CardWise",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.4).sp,
                    shadow = if (activeMaterial.isLightMaterial) {
                        Shadow(
                            color = Color.White.copy(alpha = 0.35f),
                            offset = Offset(0f, 0.8.dp.value),
                            blurRadius = 1f
                        )
                    } else {
                        Shadow(
                            color = Color.Black.copy(alpha = 0.32f),
                            offset = Offset(0f, 1.dp.value),
                            blurRadius = 2f
                        )
                    }
                ),
                color = activeMaterial.wordmarkColor,
                maxLines = 1
            )
        }

        // Right-edge folded contrasting clasp strap with crisp checkmark
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .offset(x = 3.dp)
                .graphicsLayer {
                    val s = claspPopScaleProvider()
                    scaleX = s
                    scaleY = s
                }
                .width(52.dp)
                .height(42.dp)
                .shadow(
                    elevation = 6.dp,
                    shape = claspShape,
                    ambientColor = Color.Black.copy(alpha = 0.30f),
                    spotColor = Color.Black.copy(alpha = 0.35f)
                )
                .clip(claspShape)
                .drawBehind {
                    val mat = liveMaterialProvider()
                    drawRect(
                        brush = Brush.horizontalGradient(
                            listOf(mat.claspTop, mat.claspBottom)
                        )
                    )
                }
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.26f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.14f)
                        )
                    ),
                    shape = claspShape
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Active card in wallet",
                tint = activeMaterial.claspIconColor,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

@Composable
private fun WalletIssuerSelectorPill(
    cards: List<CreditCard>,
    issuerStyles: List<WalletIssuerStyle>,
    pagerState: androidx.compose.foundation.pager.PagerState,
    reducedMotion: Boolean,
    onSelectCardIndex: (Int) -> Unit,
    onAddCardClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val style = LocalCardWiseVisualStyle.current
    val density = LocalDensity.current
    val slotStepPx = with(density) { WalletBadgeSlotStep.toPx() }
    val ringColor = MaterialTheme.colorScheme.primary
    val hScrollState = rememberScrollState()

    LaunchedEffect(pagerState.currentPage) {
        val targetScroll = ((pagerState.currentPage - 2).coerceAtLeast(0) * slotStepPx).toInt()
        if (cards.size > 6) {
            if (reducedMotion) {
                hScrollState.scrollTo(targetScroll)
            } else {
                hScrollState.animateScrollTo(targetScroll)
            }
        }
    }

    val pillShape = RoundedCornerShape(18.dp)
    val pillBg = if (style.isDark) Color(0xFF171D28) else Color(0xFFF3F4F6)
    val pillBorder = if (style.isDark) Color.White.copy(alpha = 0.10f) else Color(0xFF0F172A).copy(alpha = 0.06f)
    val activeTileBg = if (style.isDark) Color(0xFF212938) else Color.White

    Box(
        modifier = modifier
            .clip(pillShape)
            .background(pillBg)
            .border(1.dp, pillBorder, pillShape)
            .padding(horizontal = 6.dp, vertical = 2.dp)
            .testTag("wallet_issuer_selector_pill"),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.horizontalScroll(hScrollState),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(contentAlignment = Alignment.CenterStart) {
                // Continuous GPU-tracked rounded-square selector ring locked frame-for-frame to drag
                Box(
                    modifier = Modifier
                        .size(WalletBadgeSlotStep)
                        .graphicsLayer {
                            val continuousPos = (pagerState.currentPage + pagerState.currentPageOffsetFraction)
                                .coerceIn(0f, cards.lastIndex.toFloat())
                            translationX = continuousPos * slotStepPx
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(activeTileBg)
                            .border(
                                width = 1.8.dp,
                                color = ringColor,
                                shape = RoundedCornerShape(14.dp)
                            )
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    cards.forEachIndexed { idx, card ->
                        val issuerStyle = issuerStyles[idx]
                        Box(
                            modifier = Modifier
                                .size(WalletBadgeSlotStep)
                                .clickable(
                                    role = Role.Button,
                                    onClick = { onSelectCardIndex(idx) }
                                )
                                .semantics {
                                    contentDescription = "Select ${card.bankName} ${card.cardName}"
                                }
                                .testTag("wallet_badge_$idx"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(WalletBadgeVisualSize)
                                    .graphicsLayer {
                                        val dist = abs(
                                            (idx - pagerState.currentPage) - pagerState.currentPageOffsetFraction
                                        ).coerceIn(0f, 1f)
                                        val scale = if (reducedMotion) {
                                            if (dist < 0.5f) 1.04f else 0.88f
                                        } else {
                                            1.04f - dist * 0.16f
                                        }
                                        scaleX = scale
                                        scaleY = scale
                                        alpha = 1f - dist * 0.34f
                                    }
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(issuerStyle.badgeBg, issuerStyle.brandColor)
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = issuerStyle.monogram,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.2.sp
                                    ),
                                    color = issuerStyle.badgeInk,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(20.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            )
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clickable(role = Role.Button, onClick = onAddCardClick)
                    .semantics { contentDescription = "Add new credit card" }
                    .testTag("add_new_card_carousel_tile"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(WalletBadgeVisualSize)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add card",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
