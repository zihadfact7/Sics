package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.HeroChampagne
import com.example.ui.theme.HeroMintMuted
import com.example.ui.theme.HeroSapphire
import com.example.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.delay

/**
 * Lightweight, 60fps-friendly Motion System for SICS.
 * Designed to stay silky smooth even on lower-end Android devices.
 */
object AppMotion {
    val tabSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    val cardEntranceSpring = spring<Float>(
        dampingRatio = 0.82f,
        stiffness = Spring.StiffnessMediumLow
    )

    fun screenTransform(forward: Boolean = true): ContentTransform {
        val dir = if (forward) 1 else -1
        return (slideInHorizontally(
            animationSpec = tween(240, easing = FastOutSlowInEasing)
        ) { full -> (full * 0.08f * dir).toInt() } + fadeIn(tween(200)))
            .togetherWith(
                slideOutHorizontally(
                    animationSpec = tween(200, easing = FastOutSlowInEasing)
                ) { full -> (-full * 0.06f * dir).toInt() } + fadeOut(tween(150))
            )
    }

    val overlayEnter = slideInVertically(
        animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow),
        initialOffsetY = { (it * 0.14f).toInt() }
    ) + fadeIn(tween(210, easing = FastOutSlowInEasing))

    val overlayExit = slideOutVertically(
        animationSpec = tween(180, easing = FastOutSlowInEasing),
        targetOffsetY = { (it * 0.12f).toInt() }
    ) + fadeOut(tween(150))
}

/** Tactile spring press scale feedback for buttons, chips, and clickable cards. */
fun Modifier.pressBounce(pressedScale: Float = 0.965f): Modifier = composed {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = 0.65f,
            stiffness = Spring.StiffnessMedium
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

/** Staggered entrance reveal for ranking podiums, cards, and hero blocks. */
@Composable
fun StaggeredEntrance(
    index: Int,
    delayPerItemMs: Int = 55,
    content: @Composable () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay((index.coerceAtMost(8) * delayPerItemMs).toLong())
        visible = true
    }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(260, easing = FastOutSlowInEasing)) +
            slideInVertically(
                animationSpec = tween(300, easing = FastOutSlowInEasing),
                initialOffsetY = { (it * 0.18f).toInt().coerceAtLeast(18) }
            ) +
            scaleIn(
                initialScale = 0.96f,
                animationSpec = tween(260, easing = FastOutSlowInEasing)
            )
    ) {
        content()
    }
}

/** Smoothly counts up numeric totals on initial display or data update. */
@Composable
fun rememberAnimatedLong(target: Long, durationMs: Int = 650): Long {
    val cappedTarget = target.coerceIn(Int.MIN_VALUE.toLong(), Int.MAX_VALUE.toLong()).toInt()
    val animated by animateIntAsState(
        targetValue = cappedTarget,
        animationSpec = tween(durationMillis = durationMs, easing = FastOutSlowInEasing),
        label = "animated_long"
    )
    return if (target == cappedTarget.toLong()) animated.toLong() else target
}

/**
 * Distinct, highlighted gradient header divider line that smoothly animates
 * with scroll progress and a subtle luminous sweep (never static or abruptly hidden).
 */
@Composable
fun AnimatedHeaderDivider(
    scrollProgress: Float,
    modifier: Modifier = Modifier,
    thickness: Dp = 3.dp
) {
    val isDark = LocalIsDarkTheme.current
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary

    val transition = rememberInfiniteTransition(label = "header_line_shimmer")
    val shimmerShift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "header_shimmer_shift"
    )

    val clampedScroll = scrollProgress.coerceIn(0f, 1f)
    val glowAlpha = 0.22f + clampedScroll * 0.28f

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(thickness + 6.dp)
    ) {
        val barH = thickness.toPx()
        val barTop = (size.height - barH) / 2f
        val w = size.width

        // Soft ambient glow line underneath
        val colors = if (isDark) {
            listOf(
                Color.Transparent,
                HeroMintMuted.copy(alpha = 0.9f),
                HeroChampagne.copy(alpha = 0.95f),
                HeroSapphire.copy(alpha = 0.85f),
                Color.Transparent
            )
        } else {
            listOf(
                primary.copy(alpha = 0.12f),
                primary.copy(alpha = 0.95f),
                secondary.copy(alpha = 0.92f),
                tertiary.copy(alpha = 0.9f),
                tertiary.copy(alpha = 0.12f)
            )
        }

        // Scroll-coupled horizontal phase keeps the line visibly alive as the user scrolls
        val offset = ((shimmerShift * 0.65f) + (clampedScroll * 0.7f)) % 1f
        val startX = -w * 0.5f + offset * w
        val endX = startX + w * 1.4f

        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    primary.copy(alpha = glowAlpha),
                    secondary.copy(alpha = glowAlpha * 0.9f),
                    tertiary.copy(alpha = glowAlpha)
                ),
                startX = 0f,
                endX = w
            ),
            topLeft = Offset(0f, barTop - 2.dp.toPx()),
            size = Size(w, barH + 4.dp.toPx()),
            cornerRadius = CornerRadius(barH, barH)
        )

        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = colors,
                startX = startX,
                endX = endX
            ),
            topLeft = Offset(0f, barTop),
            size = Size(w, barH),
            cornerRadius = CornerRadius(barH, barH)
        )

        // Bright traveling highlight pill that responds smoothly to scroll
        val pulseWidth = w * (0.22f + clampedScroll * 0.12f)
        val pulseX = ((offset * (w + pulseWidth)) - pulseWidth)
        drawRoundRect(
            color = if (isDark) HeroChampagne.copy(alpha = 0.8f) else Color.White.copy(alpha = 0.85f),
            topLeft = Offset(pulseX, barTop),
            size = Size(pulseWidth, barH),
            cornerRadius = CornerRadius(barH, barH)
        )
    }
}
