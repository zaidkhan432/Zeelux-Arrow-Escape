package com.example.arrowescape.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.arrowescape.engine.PraiseBannerEvent
import com.example.arrowescape.engine.PraiseTier
import com.example.arrowescape.ui.theme.DisplayFont
import com.example.arrowescape.ui.theme.EscapeColors
import java.util.Random
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Official ZEELUX ARROW ESCAPE logo rendered sharply with preserved proportions (ContentScale.Fit).
 */
@Composable
fun OfficialBrandLogo(
    size: Dp,
    cornerRadius: Dp = 20.dp,
    elevation: Dp = 6.dp,
    modifier: Modifier = Modifier,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .shadow(elevation, RoundedCornerShape(cornerRadius))
            .clip(RoundedCornerShape(cornerRadius))
            .background(Color(0xFF0A1628)),
    ) {
        Image(
            painter = painterResource(id = R.drawable.zeelux_icon_v2_1798266776296),
            contentDescription = "ZEELUX ARROW ESCAPE official logo",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

/**
 * Three-heart life indicator matching the reference screenshots:
 * Vivid red filled hearts for available lives, pale grey-blue hearts for lost lives,
 * with smooth bounce and color fade transitions when losing a heart.
 */
@Composable
fun HeartsIndicatorRow(
    heartsLeft: Int,
    maxHearts: Int = 3,
    pulseSeq: Int = 0,
    modifier: Modifier = Modifier,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
    ) {
        for (i in 1..maxHearts) {
            val active = i <= heartsLeft
            val color by animateColorAsState(
                targetValue = if (active) EscapeColors.HeartRed else EscapeColors.HeartLost,
                animationSpec = tween(260),
                label = "heart_col_$i",
            )
            val targetScale = if (active) 1f else 0.86f
            val scale by animateFloatAsState(
                targetValue = targetScale,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                label = "heart_scale_$i",
            )
            val justLost = pulseSeq > 0 && i == heartsLeft + 1
            val popAnim = remember(pulseSeq, i) { Animatable(if (justLost) 1.32f else 1f) }
            LaunchedEffect(pulseSeq, i) {
                if (justLost) {
                    popAnim.animateTo(1f, spring(dampingRatio = Spring.DampingRatioLowBouncy))
                }
            }

            Canvas(
                modifier = Modifier
                    .size(26.dp)
                    .scale(scale * popAnim.value),
            ) {
                drawHeartShape(color)
            }
        }
    }
}

private fun DrawScope.drawHeartShape(color: Color) {
    val w = size.width
    val h = size.height
    val path = Path().apply {
        moveTo(w * 0.50f, h * 0.88f)
        cubicTo(w * 0.14f, h * 0.64f, w * 0.04f, h * 0.34f, w * 0.23f, h * 0.18f)
        cubicTo(w * 0.35f, h * 0.09f, w * 0.46f, h * 0.16f, w * 0.50f, h * 0.26f)
        cubicTo(w * 0.54f, h * 0.16f, w * 0.65f, h * 0.09f, w * 0.77f, h * 0.18f)
        cubicTo(w * 0.96f, h * 0.34f, w * 0.86f, h * 0.64f, w * 0.50f, h * 0.88f)
        close()
    }
    drawPath(path, color = color)
}

/**
 * Feedback popup: subtle compact pill for normal moves (GOOD JOB! / VERY GOOD!),
 * and impressive glowing achievement banner for major milestones (EXCELLENT! .. PERFECT!).
 */
@Composable
fun EscapePraiseOverlay(
    event: PraiseBannerEvent?,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = event != null,
        enter = fadeIn(tween(170)) +
            scaleIn(
                initialScale = 0.78f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
            ) +
            slideInVertically(initialOffsetY = { -it / 2 }),
        exit = fadeOut(tween(200)) + scaleOut(targetScale = 0.9f) + slideOutVertically(targetOffsetY = { -it / 3 }),
        modifier = modifier,
    ) {
        event?.let { ev ->
            if (!ev.tier.isMajor) {
                // Subtle compact pill for normal moves
                Box(
                    modifier = Modifier
                        .shadow(6.dp, RoundedCornerShape(20.dp))
                        .clip(RoundedCornerShape(20.dp))
                        .background(EscapeColors.InkNavy)
                        .padding(horizontal = 16.dp, vertical = 7.dp),
                ) {
                    Text(
                        text = ev.tier.headline,
                        fontFamily = DisplayFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        letterSpacing = 0.6.sp,
                        color = Color.White,
                    )
                }
            } else {
                val (c1, c2) = when (ev.tier) {
                    PraiseTier.EXCELLENT -> Color(0xFF4F46E5) to Color(0xFF06B6D4)
                    PraiseTier.FANTASTIC -> Color(0xFF059669) to Color(0xFF0EA5E9)
                    PraiseTier.AMAZING -> Color(0xFFD97706) to Color(0xFFEF4444)
                    PraiseTier.MASTER_SOLVER -> Color(0xFF0F172A) to Color(0xFFE11D48)
                    else -> Color(0xFF7C3AED) to Color(0xFFEC4899)
                }
                Box(
                    modifier = Modifier
                        .shadow(14.dp, RoundedCornerShape(26.dp), ambientColor = c1.copy(alpha = 0.4f))
                        .clip(RoundedCornerShape(26.dp))
                        .background(Brush.horizontalGradient(listOf(c1, c2)))
                        .border(1.5.dp, Color.White.copy(alpha = 0.6f), RoundedCornerShape(26.dp))
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        StarIcon(earned = true, size = 24.dp)
                        Column {
                            Text(
                                text = ev.tier.headline,
                                fontFamily = DisplayFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                color = Color.White,
                            )
                            Text(
                                text = "${ev.tier.subtitle} • ${ev.streak}x streak",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.88f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StarIcon(earned: Boolean, size: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        val out = this.size.minDimension * 0.48f
        val inn = out * 0.45f
        drawStarPoly(c, out, inn, 5, if (earned) EscapeColors.StarGold else Color(0xFFE2E8F0))
        if (earned) {
            drawStarPoly(c, out * 0.68f, inn * 0.65f, 5, Color(0xFFFDE047))
        }
    }
}

@Composable
fun CompletionStarsEmblem(stars: Int, modifier: Modifier = Modifier) {
    val inf = rememberInfiniteTransition(label = "rays")
    val spin by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing)),
        label = "spin",
    )
    val pulse by inf.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse",
    )

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(104.dp)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width / 2f, size.height / 2f)
                val r = size.minDimension * 0.48f
                rotate(spin, c) {
                    drawStarPoly(c, r * 1.05f * pulse, r * 0.56f, 12, Color(0x334F46E5))
                }
                drawCircle(Brush.linearGradient(listOf(EscapeColors.InkNavy, EscapeColors.AccentIndigo)), r * 0.68f, c)
                val path = Path().apply {
                    moveTo(c.x, c.y - r * 0.34f)
                    lineTo(c.x + r * 0.28f, c.y + r * 0.06f)
                    lineTo(c.x + r * 0.11f, c.y + r * 0.06f)
                    lineTo(c.x + r * 0.11f, c.y + r * 0.32f)
                    lineTo(c.x - r * 0.11f, c.y + r * 0.32f)
                    lineTo(c.x - r * 0.11f, c.y + r * 0.06f)
                    lineTo(c.x - r * 0.28f, c.y + r * 0.06f)
                    close()
                }
                drawPath(path, Color.White)
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            for (i in 1..3) {
                StarIcon(earned = i <= stars, size = if (i == 2) 38.dp else 30.dp)
            }
        }
    }
}

private data class ConfettiDot(
    val x: Float,
    val startY: Float,
    val vx: Float,
    val vy: Float,
    val sz: Float,
    val col: Color,
    val rot: Float,
    val rSpd: Float,
)

@Composable
fun ConfettiBurstLayer(burstId: Long, modifier: Modifier = Modifier) {
    if (burstId == 0L) return
    val p = remember(burstId) { Animatable(0f) }
    val dots = remember(burstId) {
        val rng = Random(burstId * 7919L)
        List(56) { i ->
            ConfettiDot(
                x = 0.08f + rng.nextFloat() * 0.84f,
                startY = -0.05f - rng.nextFloat() * 0.15f,
                vx = (rng.nextFloat() - 0.5f) * 0.4f,
                vy = 0.55f + rng.nextFloat() * 0.65f,
                sz = 7f + rng.nextFloat() * 7f,
                col = EscapeColors.Confetti[i % EscapeColors.Confetti.size],
                rot = rng.nextFloat() * 360f,
                rSpd = (rng.nextFloat() - 0.5f) * 520f,
            )
        }
    }
    LaunchedEffect(burstId) {
        p.snapTo(0f)
        p.animateTo(1f, tween(1950, easing = LinearEasing))
    }
    val prog = p.value
    if (prog >= 0.99f) return

    Canvas(modifier = modifier.fillMaxSize()) {
        val alpha = if (prog > 0.72f) ((1f - prog) / 0.28f).coerceIn(0f, 1f) else 1f
        for (d in dots) {
            val px = (d.x + d.vx * prog + sin(prog * 8f + d.rot) * 0.015f) * size.width
            val py = (d.startY + d.vy * prog + 0.35f * prog * prog) * size.height
            val szPx = d.sz.dp.toPx()
            rotate(d.rot + d.rSpd * prog, Offset(px, py)) {
                drawRoundRect(
                    color = d.col.copy(alpha = alpha),
                    topLeft = Offset(px - szPx * 0.5f, py - szPx * 0.28f),
                    size = Size(szPx, szPx * 0.56f),
                    cornerRadius = CornerRadius(2f, 2f),
                )
            }
        }
    }
}

private fun DrawScope.drawStarPoly(center: Offset, outerR: Float, innerR: Float, points: Int, color: Color) {
    val path = Path()
    val step = PI.toFloat() / points
    for (i in 0 until points * 2) {
        val a = i * step - PI.toFloat() / 2f
        val r = if (i % 2 == 0) outerR else innerR
        val x = center.x + cos(a) * r
        val y = center.y + sin(a) * r
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color = color)
}
