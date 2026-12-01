package com.rajatxo.icho.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import com.rajatxo.icho.R
import com.rajatxo.icho.ui.theme.IchoColors
import kotlin.math.PI
import kotlin.math.sin

/**
 * IchoBackground — the living canvas behind every screen.
 *
 * A quiet, breathing scene in Icho's own palette: a near-black base, two slow
 * sage-and-gold aurora blobs that drift across the sky, a soft cream light
 * that breathes from the top (sun through a leaf), and a handful of ginkgo
 * leaves that fall and turn very slowly. Nothing bright, nothing loud — the
 * point is calm.
 *
 * Everything is drawn in Compose (Canvas + infiniteTransition + the existing
 * [ic_ginkgo] drawable). No external assets, no Opal code. Sizes come from the
 * host's [BoxWithConstraints] constraints so it fits any screen with no
 * clipping.
 *
 * Usage: `IchoBackground { /* screen content */ }`.
 */
@Composable
fun IchoBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxWithConstraintsScope.() -> Unit,
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(IchoColors.Ink),
    ) {
        val w: Dp = maxWidth
        val h: Dp = maxHeight

        val inf = rememberInfiniteTransition(label = "icho_bg")

        // Long, slow loops — this is a focus app; motion must be barely-there.
        val driftA by inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                tween(durationMillis = 26_000, easing = LinearEasing),
                RepeatMode.Reverse,
            ),
            label = "driftA",
        )
        val driftB by inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                tween(durationMillis = 34_000, easing = LinearEasing),
                RepeatMode.Reverse,
            ),
            label = "driftB",
        )
        val breathe by inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                tween(durationMillis = 9_000, easing = FastOutSlowInEasing),
                RepeatMode.Reverse,
            ),
            label = "breathe",
        )
        val fall by inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                tween(durationMillis = 42_000, easing = LinearEasing),
            ),
            label = "fall",
        )

        // ── Sky: base + aurora blobs + breathing top-light ──
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cw = size.width
            val ch = size.height

            // Solid near-black base.
            drawRect(IchoColors.Ink)

            // Breathing cream light from the very top (sun through a leaf).
            val topAlpha = 0.045f + 0.02f * breathe
            drawRect(
                brush = Brush.verticalGradient(
                    0f to IchoColors.Cream.copy(alpha = topAlpha),
                    0.42f to Color.Transparent,
                ),
                size = size,
            )

            // Sage aurora — drifts diagonally in the upper-middle.
            val sageCenter = Offset(
                x = cw * (0.30f + 0.12f * driftA),
                y = ch * (0.22f + 0.06f * driftA),
            )
            val sageRadius = cw * 0.55f
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        IchoColors.Sage.copy(alpha = 0.10f + 0.03f * breathe),
                        Color.Transparent,
                    ),
                    center = sageCenter,
                    radius = sageRadius,
                ),
                size = size,
            )

            // Gold aurora — drifts the opposite way, lower-right, fainter.
            val goldCenter = Offset(
                x = cw * (0.74f - 0.10f * driftB),
                y = ch * (0.66f - 0.05f * driftB),
            )
            val goldRadius = cw * 0.48f
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        IchoColors.Gold.copy(alpha = 0.06f + 0.02f * breathe),
                        Color.Transparent,
                    ),
                    center = goldCenter,
                    radius = goldRadius,
                ),
                size = size,
            )

            // A second, deeper sage wash at the bottom for grounding.
            drawRect(
                brush = Brush.verticalGradient(
                    0.6f to Color.Transparent,
                    1f to IchoColors.Sage.copy(alpha = 0.05f),
                ),
                size = size,
            )
        }

        // ── Falling ginkgo leaves — the signature of the app ──
        // A small handful, very faint, each on its own phase of the same fall
        // loop so they never bunch up. Pure decorative calm.
        val leafCount = 5
        val wPx = w.value
        val hPx = h.value
        val leafSize = w * 0.12f
        val leafSizePx = leafSize.value
        repeat(leafCount) { i ->
            GinkgoLeaf(
                index = i,
                count = leafCount,
                widthPx = wPx,
                heightPx = hPx,
                leafSizePx = leafSizePx,
                fall = fall,
                drift = driftB,
                leafSize = leafSize,
            )
        }

        content()
    }
}

/** One falling, drifting, slowly-turning ginkgo leaf. */
@Composable
private fun GinkgoLeaf(
    index: Int,
    count: Int,
    widthPx: Float,
    heightPx: Float,
    leafSizePx: Float,
    fall: Float,
    drift: Float,
    leafSize: Dp,
) {
    // Spread the leaves across the width and stagger their fall phase.
    val xBase = widthPx * (0.12f + 0.76f * (index.toFloat() / (count - 1).coerceAtLeast(1)))
    val phase = index.toFloat() / count
    // Fall goes from just above the top to just below the bottom.
    val progress = ((fall + phase) % 1f)
    val y = heightPx * (-0.12f + 1.24f * progress)
    // Gentle horizontal wobble + a slow drift.
    val wobble = sin((progress * 2f * PI.toFloat()) + index) * (widthPx * 0.03f)
    val driftX = sin((drift * 2f * PI.toFloat()) + index) * (widthPx * 0.02f)
    val x = xBase + wobble + driftX
    // Slow turn, a little faster for leaves lower down (they've fallen further).
    val rotation = (progress * 360f + index * 47f)
    // Fade in at the very top, fade out near the bottom, so leaves are born and
    // dissolve rather than popping in/out at the edges.
    val edgeFade = when {
        progress < 0.08f -> progress / 0.08f
        progress > 0.92f -> (1f - progress) / 0.08f
        else -> 1f
    }
    val leafAlpha = 0.06f * edgeFade * (0.6f + 0.4f * (index % 2))

    Image(
        painter = painterResource(R.drawable.ic_ginkgo),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = Modifier
            .size(leafSize)
            .graphicsLayer {
                // Centre the leaf on (x, y), then rotate around its own centre.
                translationX = x - leafSizePx / 2f
                translationY = y - leafSizePx / 2f
                rotationZ = rotation
                alpha = leafAlpha
            },
    )
}
