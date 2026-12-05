package com.rajatxo.icho.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.rajatxo.icho.R
import com.rajatxo.icho.ui.foundation.IchoTab
import com.rajatxo.icho.ui.foundation.IchoTabCapsule
import com.rajatxo.icho.ui.theme.IchoColors

/**
 * Home — a near-black canvas with a dark stone standing in the middle, its
 * lower half swallowed by a black fade rising from the bottom. The fluid-glass
 * tab bar sits on top.
 */
@Composable
fun HomeScreen() {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(IchoColors.Canvas),
    ) {
        val width = maxWidth
        val height = maxHeight
        var activeTab by remember { mutableStateOf(IchoTab.Home) }

        // Kyant liquid glass: capture layer first, fade + nav drawn on top.
        val glassBackdrop = rememberLayerBackdrop(graphicsLayer = rememberGraphicsLayer()) { drawContent() }

        // The stone: same place as Opal's centre rock, centred and a little
        // above the middle, its body running under the fade.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(glassBackdrop),
        ) {
            Image(
                painter = painterResource(R.drawable.rock),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .width(width * 0.66f)
                    .offset(y = height * 0.345f)
                    .align(Alignment.TopCenter),
            )
        }

        // Black fade, transparent at Opal's score line down to solid black.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.40f to Color.Transparent,
                        0.50f to Color.Black.copy(alpha = 0.55f),
                        0.58f to Color.Black.copy(alpha = 0.90f),
                        0.66f to Color.Black,
                    ),
                ),
        )

        // Fluid-glass nav, centred at the bottom, nav inset owned here.
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(
                    bottom = WindowInsets.navigationBars
                        .asPaddingValues()
                        .calculateBottomPadding() + height * 0.012f,
                ),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IchoTabCapsule(
                tabs = IchoTab.entries.toList(),
                activeTab = activeTab,
                onTabSelected = { activeTab = it },
                backdrop = glassBackdrop,
            )
        }
    }
}
