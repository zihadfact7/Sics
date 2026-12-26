package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.formatMoney
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.HeroChampagne
import com.example.ui.theme.HeroMintMuted
import com.example.ui.theme.HeroRoseMuted
import com.example.ui.theme.HeroSapphire
import com.example.ui.theme.HeroViolet
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay

private data class BalloonParticle(
    val xFraction: Float,
    val startYFraction: Float,
    val radiusDp: Float,
    val color: Color,
    val speed: Float,
    val swayAmp: Float,
    val swayPhase: Float,
    val popAtProgress: Float
)

private data class ConfettiParticle(
    val originX: Float,
    val originY: Float,
    val angleRad: Float,
    val speed: Float,
    val sizeDp: Float,
    val color: Color,
    val rotationSpeed: Float,
    val isCircle: Boolean
)

/**
 * Full-screen Balloon Burst & Confetti celebration overlay shown once per newly approved payment.
 */
@Composable
fun CelebrationOverlay(
    visible: Boolean,
    approvedAmount: Long,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    val progress = remember { Animatable(0f) }
    val cardScale = remember { Animatable(0.7f) }

    val palette = remember {
        listOf(
            HeroMintMuted,
            HeroChampagne,
            HeroSapphire,
            HeroRoseMuted,
            HeroViolet,
            Color(0xFF4ADE80),
            Color(0xFFFACC15)
        )
    }

    val balloons = remember {
        val rng = Random(2026)
        List(14) { i ->
            BalloonParticle(
                xFraction = 0.08f + (i / 13f) * 0.84f + (rng.nextFloat() - 0.5f) * 0.04f,
                startYFraction = 1.08f + rng.nextFloat() * 0.25f,
                radiusDp = 18f + rng.nextFloat() * 14f,
                color = palette[i % palette.size],
                speed = 0.9f + rng.nextFloat() * 0.6f,
                swayAmp = 14f + rng.nextFloat() * 18f,
                swayPhase = rng.nextFloat() * (2f * PI.toFloat()),
                popAtProgress = 0.35f + rng.nextFloat() * 0.35f
            )
        }
    }

    val confetti = remember {
        val rng = Random(777)
        List(90) { i ->
            val burstX = if (i % 3 == 0) 0.25f else if (i % 3 == 1) 0.5f else 0.75f
            val burstY = if (i % 2 == 0) 0.34f else 0.48f
            ConfettiParticle(
                originX = burstX,
                originY = burstY,
                angleRad = rng.nextFloat() * (2f * PI.toFloat()),
                speed = 180f + rng.nextFloat() * 440f,
                sizeDp = 5f + rng.nextFloat() * 6f,
                color = palette[i % palette.size],
                rotationSpeed = (rng.nextFloat() - 0.5f) * 720f,
                isCircle = i % 4 == 0
            )
        }
    }

    LaunchedEffect(visible) {
        if (visible) {
            progress.snapTo(0f)
            cardScale.snapTo(0.75f)
            cardScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 4800, easing = LinearEasing)
            )
            delay(300)
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(260)),
        exit = fadeOut(tween(260))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xB8061014))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .testTag("celebration_overlay"),
            contentAlignment = Alignment.Center
        ) {
            // Balloon rise, pop, and confetti burst Canvas
            Canvas(modifier = Modifier.fillMaxSize()) {
                val p = progress.value
                val w = size.width
                val h = size.height

                // Floating balloons that burst cleanly mid-flight
                balloons.forEach { b ->
                    val yFrac = b.startYFraction - p * b.speed * 1.15f
                    val sway = sin(p * 8f + b.swayPhase) * b.swayAmp.dp.toPx()
                    val cx = (b.xFraction * w + sway).coerceIn(24f, w - 24f)
                    val cy = yFrac * h
                    val r = b.radiusDp.dp.toPx()

                    if (p < b.popAtProgress) {
                        // Balloon string
                        val stringPath = Path().apply {
                            moveTo(cx, cy + r * 1.18f)
                            quadraticTo(
                                cx + sway * 0.4f,
                                cy + r * 1.7f,
                                cx - sway * 0.2f,
                                cy + r * 2.4f
                            )
                        }
                        drawPath(
                            path = stringPath,
                            color = Color.White.copy(alpha = 0.45f)
                        )
                        // Balloon body (oval)
                        drawOval(
                            color = b.color,
                            topLeft = Offset(cx - r * 0.85f, cy - r * 1.12f),
                            size = Size(r * 1.7f, r * 2.24f)
                        )
                        // Glossy specular reflection
                        drawOval(
                            color = Color.White.copy(alpha = 0.35f),
                            topLeft = Offset(cx - r * 0.48f, cy - r * 0.72f),
                            size = Size(r * 0.42f, r * 0.72f)
                        )
                    } else {
                        val popDelta = ((p - b.popAtProgress) / 0.22f).coerceIn(0f, 1f)
                        if (popDelta < 1f) {
                            val ringAlpha = (1f - popDelta) * 0.85f
                            for (k in 0 until 8) {
                                val a = k * (PI.toFloat() / 4f)
                                val dist = r * (0.6f + popDelta * 2.0f)
                                drawCircle(
                                    color = b.color.copy(alpha = ringAlpha),
                                    radius = (4.5f * (1f - popDelta)).dp.toPx().coerceAtLeast(1f),
                                    center = Offset(cx + cos(a) * dist, cy + sin(a) * dist)
                                )
                            }
                        }
                    }
                }

                // Confetti explosion starting quickly after balloons rise
                val confettiP = ((p - 0.08f) / 0.92f).coerceIn(0f, 1f)
                if (confettiP > 0f) {
                    val alpha = (1f - (confettiP * 0.72f)).coerceIn(0f, 1f)
                    val eased = FastOutSlowInEasing.transform(confettiP)
                    confetti.forEach { c ->
                        val vx = cos(c.angleRad) * c.speed.dp.toPx() * eased
                        val vy = sin(c.angleRad) * c.speed.dp.toPx() * eased +
                            (confettiP * confettiP * 320.dp.toPx())
                        val px = c.originX * w + vx
                        val py = c.originY * h + vy
                        val sz = c.sizeDp.dp.toPx()
                        if (c.isCircle) {
                            drawCircle(
                                color = c.color.copy(alpha = alpha),
                                radius = sz * 0.5f,
                                center = Offset(px, py)
                            )
                        } else {
                            rotate(
                                degrees = confettiP * c.rotationSpeed,
                                pivot = Offset(px, py)
                            ) {
                                drawRect(
                                    color = c.color.copy(alpha = alpha),
                                    topLeft = Offset(px - sz * 0.65f, py - sz * 0.35f),
                                    size = Size(sz * 1.3f, sz * 0.7f)
                                )
                            }
                        }
                    }
                }
            }

            // Congratulations Card
            AnimatedVisibility(
                visible = visible,
                enter = scaleIn(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ) + fadeIn()
            ) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 8.dp,
                    shadowElevation = 20.dp,
                    modifier = Modifier
                        .padding(horizontal = 24.dp)
                        .widthIn(max = 390.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(HeroMintMuted, HeroChampagne)
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Celebration,
                                contentDescription = null,
                                tint = Color(0xFF062520),
                                modifier = Modifier.size(40.dp)
                            )
                        }

                        Spacer(Modifier.height(18.dp))

                        Text(
                            text = s.celebrationTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )

                        Spacer(Modifier.height(10.dp))

                        if (approvedAmount > 0L) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = if (s.language == AppLanguage.EN) "Approved Savings" else "অনুমোদিত সঞ্চয়",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                    )
                                    Text(
                                        text = formatMoney(approvedAmount, s.language),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                            Spacer(Modifier.height(14.dp))
                        }

                        Text(
                            text = s.celebrationMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        Spacer(Modifier.height(22.dp))

                        Button(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("celebration_dismiss_button")
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(8.dp))
                            Text(
                                text = if (s.language == AppLanguage.EN) "Awesome, Thank You!" else "আলহামদুলিল্লাহ, ধন্যবাদ!",
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}
