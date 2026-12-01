package com.rajatxo.icho.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rajatxo.icho.R
import com.rajatxo.icho.ui.components.BlurRevealText
import com.rajatxo.icho.ui.theme.IchoColors
import com.rajatxo.icho.ui.theme.InstrumentSerifFamily
import com.rajatxo.icho.ui.theme.PoppinsFamily

/** Placeholder after onboarding. The next screens start from here. */
@Composable
fun HomeScreen() {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(IchoColors.Ink),
    ) {
        val width = maxWidth
        val height = maxHeight

        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.55f)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            IchoColors.Sage.copy(alpha = 0.12f),
                            Color.Transparent,
                        ),
                    ),
                ),
        )

        Image(
            painter = painterResource(R.drawable.ic_ginkgo),
            contentDescription = null,
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth(0.9f)
                .alpha(0.04f),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = width * 0.08f)
                .padding(
                    top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding(),
                    bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            BlurRevealText(
                text = "Icho",
                modifier = Modifier.clearAndSetSemantics {
                    contentDescription = "Icho"
                },
                color = IchoColors.Cream,
                fontSize = (width.value * 0.14f).toInt(),
                fontFamily = InstrumentSerifFamily,
                letterSpacing = -0.5f,
                maxBlurDp = 14.dp,
                delayMillis = 150,
                perCharDurationMillis = 1000,
                staggerMillis = 120,
            )

            Spacer(Modifier.height(height * 0.02f))

            Text(
                text = "All set.",
                color = IchoColors.Cream,
                fontSize = (width.value * 0.045f).sp,
                fontFamily = PoppinsFamily,
                fontWeight = FontWeight.Light,
            )

            Spacer(Modifier.height(height * 0.008f))

            Text(
                text = "A quieter place to focus.",
                color = IchoColors.Muted,
                fontSize = (width.value * 0.032f).sp,
                fontFamily = PoppinsFamily,
                fontWeight = FontWeight.Light,
            )
        }
    }
}
