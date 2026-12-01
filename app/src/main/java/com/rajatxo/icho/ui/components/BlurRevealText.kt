package com.rajatxo.icho.ui.components

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rajatxo.icho.ui.theme.PoppinsFamily
import kotlinx.coroutines.delay

/**
 * Per-character blur reveal — the same mechanic Lutea uses for its name.
 *
 * The word starts blurred and invisible, then each character fades in sharp
 * while the row's blur falls away. Reverse plays it backwards.
 */
@Composable
fun BlurRevealText(
    text: String,
    modifier: Modifier = Modifier,
    delayMillis: Int = 0,
    perCharDurationMillis: Int = 600,
    staggerMillis: Int = 50,
    maxBlurDp: Dp = 10.dp,
    color: Color = Color.White,
    fontSize: Int = 24,
    fontWeight: FontWeight = FontWeight.Normal,
    fontFamily: FontFamily = PoppinsFamily,
    letterSpacing: Float = 0f,
    textAlign: TextAlign = TextAlign.Center,
    reverse: Boolean = false,
) {
    var started by remember(text, reverse) { mutableStateOf(false) }
    LaunchedEffect(text, reverse) {
        if (delayMillis > 0) delay(delayMillis.toLong())
        started = true
    }

    val totalDurationMs = (text.length - 1) * staggerMillis + perCharDurationMillis

    val blurProgress by animateFloatAsState(
        targetValue = if (started) (if (reverse) 0f else 1f) else (if (reverse) 1f else 0f),
        animationSpec = tween(totalDurationMs, easing = LinearEasing),
        label = "row_blur",
    )
    val currentBlurPx = with(LocalDensity.current) {
        (maxBlurDp * (1f - blurProgress)).coerceAtLeast(0.dp).toPx()
    }

    val style = TextStyle(
        color = color,
        fontSize = fontSize.sp,
        fontFamily = fontFamily,
        fontWeight = fontWeight,
        letterSpacing = letterSpacing.sp,
        textAlign = textAlign,
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .wrapContentSize(align = Alignment.Center)
            .graphicsLayer {
                if (started && currentBlurPx > 0f && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    renderEffect = RenderEffect.createBlurEffect(
                        currentBlurPx,
                        currentBlurPx,
                        Shader.TileMode.DECAL,
                    ).asComposeRenderEffect()
                } else {
                    renderEffect = null
                }
            },
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.Center,
    ) {
        text.forEachIndexed { index, char ->
            val charStartDelay = delayMillis + index * staggerMillis
            var charStarted by remember(text, index, reverse) { mutableStateOf(false) }
            LaunchedEffect(text, index, reverse) {
                if (charStartDelay > 0) delay(charStartDelay.toLong())
                charStarted = true
            }

            val charAlpha by animateFloatAsState(
                targetValue = if (charStarted) (if (reverse) 0f else 1f) else (if (reverse) 1f else 0f),
                animationSpec = tween(perCharDurationMillis, easing = LinearEasing),
                label = "char_${index}_alpha",
            )

            Text(
                text = char.toString(),
                style = style,
                modifier = Modifier.alpha(charAlpha),
            )
        }
    }
}
