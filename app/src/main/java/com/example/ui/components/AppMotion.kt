package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.delay

/**
 * Refined, 60/90/120Hz-ready Motion System for SICS.
 * Uses GPU-composited graphicsLayer transforms, smooth M3 emphasized easing,
 * and ZERO idle infinite loops so even low-end devices stay silky responsive.
 */
object AppMotion {
    val EmphasizedDecel = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
    val EmphasizedAccel = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)
    val StandardEase = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)

    val tabSpring = spring<Float>(
        dampingRatio = 0.85f,
        stiffness = 380f
    )

    val floatingIconSpring = spring<Float>(
        dampingRatio = 0.82f,
        stiffness = 420f
    )

    fun screenTransform(forward: Boolean = true): ContentTransform {
        val dir = if (forward) 1 else -1
        return (slideInHorizontally(
            animationSpec = tween(320, easing = EmphasizedDecel)
        ) { full -> (full * 0.09f * dir).toInt() } +
            fadeIn(tween(240, easing = StandardEase)))
            .togetherWith(
                slideOutHorizontally(
                    animationSpec = tween(230, easing = EmphasizedAccel)
                ) { full -> (-full * 0.06f * dir).toInt() } +
                    fadeOut(tween(170, easing = StandardEase))
            )
    }

    val overlayEnter = slideInHorizontally(
        animationSpec = tween(340, easing = EmphasizedDecel),
        initialOffsetX = { (it * 0.16f).toInt() }
    ) + fadeIn(tween(250, easing = StandardEase))

    val overlayExit = slideOutHorizontally(
        animationSpec = tween(250, easing = EmphasizedAccel),
        targetOffsetX = { (it * 0.12f).toInt() }
    ) + fadeOut(tween(180, easing = StandardEase))

    val floatingEnter = fadeIn(tween(240, easing = StandardEase)) +
        scaleIn(initialScale = 0.80f, animationSpec = spring(dampingRatio = 0.78f, stiffness = 380f)) +
        slideInVertically(animationSpec = tween(280, easing = EmphasizedDecel)) { (it * 0.40f).toInt() }

    val floatingExit = fadeOut(tween(180, easing = StandardEase)) +
        scaleOut(targetScale = 0.80f, animationSpec = tween(190, easing = EmphasizedAccel)) +
        slideOutVertically(animationSpec = tween(220, easing = EmphasizedAccel)) { (it * 0.40f).toInt() }
}

/**
 * Scroll-only visibility state for floating controls (Ranking, Contact).
 * Uses NestedScrollConnection deltas so normal taps NEVER trigger hiding.
 */
@Stable
class ScrollControlVisibilityState(
    private val hideThresholdPx: Float = 28f,
    private val showThresholdPx: Float = 16f
) {
    var isVisible by mutableStateOf(true)
        private set

    private var accumulatedDelta by mutableFloatStateOf(0f)

    fun show() {
        accumulatedDelta = 0f
        if (!isVisible) isVisible = true
    }

    val nestedScrollConnection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            val dy = available.y
            // Ignore tiny jitter (and taps produce zero onPreScroll events entirely).
            if (kotlin.math.abs(dy) < 0.5f) return Offset.Zero

            if (dy < 0f) {
                // Scrolling down (content moves up) -> accumulate toward hiding
                accumulatedDelta = if (accumulatedDelta > 0f) dy else accumulatedDelta + dy
                if (accumulatedDelta <= -hideThresholdPx && isVisible) {
                    isVisible = false
                    accumulatedDelta = 0f
                }
            } else {
                // Scrolling up (content moves down) -> accumulate toward showing
                accumulatedDelta = if (accumulatedDelta < 0f) dy else accumulatedDelta + dy
                if (accumulatedDelta >= showThresholdPx && !isVisible) {
                    isVisible = true
                    accumulatedDelta = 0f
                }
            }
            return Offset.Zero
        }
    }
}

@Composable
fun rememberScrollControlVisibilityState(): ScrollControlVisibilityState =
    remember { ScrollControlVisibilityState() }

/** Tactile spring press scale feedback using GPU-composited graphicsLayer (60/90/120Hz smooth). */
fun Modifier.pressBounce(pressedScale: Float = 0.96f): Modifier = composed {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = 520f
        ),
        label = "press_bounce_scale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    waitForUpOrCancellation()
                    pressed = false
                }
            }
        }
}

/**
 * GPU-composited staggered entrance reveal for hero cards and primary sections.
 * Uses Animatable + spring physics inside graphicsLayer (ZERO relayout passes)
 * and rememberSaveable so scrolling back never flashes or stutters.
 */
@Composable
fun StaggeredEntrance(
    index: Int,
    delayPerItemMs: Int = 32,
    content: @Composable () -> Unit
) {
    var hasAnimated by rememberSaveable { mutableStateOf(false) }
    val progress = remember { Animatable(if (hasAnimated) 1f else 0f) }

    LaunchedEffect(Unit) {
        if (!hasAnimated) {
            if (index > 0) delay((index.coerceAtMost(5) * delayPerItemMs).toLong())
            progress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.80f,
                    stiffness = 340f
                )
            )
            hasAnimated = true
        }
    }
    Box(
        modifier = Modifier.graphicsLayer {
            val p = progress.value
            alpha = p.coerceIn(0f, 1f)
            translationY = (1f - p) * 26f
            val s = 0.965f + (p * 0.035f)
            scaleX = s
            scaleY = s
        }
    ) {
        content()
    }
}

/** Smoothly counts up numeric totals on initial display or data update. */
@Composable
fun rememberAnimatedLong(target: Long, durationMs: Int = 550): Long {
    val cappedTarget = target.coerceIn(Int.MIN_VALUE.toLong(), Int.MAX_VALUE.toLong()).toInt()
    val animated by animateIntAsState(
        targetValue = cappedTarget,
        animationSpec = tween(durationMillis = durationMs, easing = FastOutSlowInEasing),
        label = "animated_long"
    )
    return if (target == cappedTarget.toLong()) animated.toLong() else target
}

/**
 * Refined, minimal scroll-reactive hairline divider underneath headers.
 * No RGB sweeps or infinite animations — just crisp elevation/alpha response to scroll.
 */
@Composable
fun AnimatedHeaderDivider(
    scrollProgress: Float,
    modifier: Modifier = Modifier,
    thickness: Dp = 1.dp
) {
    val isDark = LocalIsDarkTheme.current
    val baseColor = if (isDark) Color.White else MaterialTheme.colorScheme.onBackground
    val accent = MaterialTheme.colorScheme.primary
    val clamped = scrollProgress.coerceIn(0f, 1f)
    val dividerBrush = remember(isDark, baseColor, accent) {
        Brush.horizontalGradient(
            colors = listOf(
                baseColor.copy(alpha = if (isDark) 0.06f else 0.08f),
                accent.copy(alpha = if (isDark) 0.36f else 0.34f),
                baseColor.copy(alpha = if (isDark) 0.12f else 0.14f),
                baseColor.copy(alpha = if (isDark) 0.06f else 0.08f)
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(thickness)
            .graphicsLayer {
                alpha = 0.38f + (clamped * 0.62f)
            }
            .background(dividerBrush)
    )
}

/**
 * Unified Liquid Glass Floating Action Surface used consistently for both
 * Home Ranking and global Contact triggers.
 * Combines frosted translucency, specular diagonal highlight border, and soft depth.
 */
@Composable
fun LiquidGlassSurface(
    onClick: () -> Unit,
    shape: Shape,
    modifier: Modifier = Modifier,
    accentTint: Color = MaterialTheme.colorScheme.primary,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val interactionSource = remember { MutableInteractionSource() }

    val glassFillBrush = remember(isDark, accentTint) {
        if (isDark) {
            Brush.linearGradient(
                colors = listOf(
                    Color(0xFF1F3038).copy(alpha = 0.84f),
                    accentTint.copy(alpha = 0.22f),
                    Color(0xFF111C22).copy(alpha = 0.88f)
                )
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.90f),
                    accentTint.copy(alpha = 0.12f),
                    Color(0xFFF3F7FA).copy(alpha = 0.84f)
                )
            )
        }
    }

    val specularBorderBrush = remember(isDark, accentTint) {
        if (isDark) {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.42f),
                    accentTint.copy(alpha = 0.30f),
                    Color.White.copy(alpha = 0.10f)
                )
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.95f),
                    accentTint.copy(alpha = 0.36f),
                    Color(0xFF9EB1C2).copy(alpha = 0.45f)
                )
            )
        }
    }

    Surface(
        modifier = modifier.pressBounce(0.93f),
        shape = shape,
        color = Color.Transparent,
        shadowElevation = if (isDark) 10.dp else 8.dp,
        border = BorderStroke(1.dp, specularBorderBrush)
    ) {
        Box(
            modifier = Modifier
                .clip(shape)
                .background(glassFillBrush)
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true, color = accentTint.copy(alpha = 0.3f)),
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}
