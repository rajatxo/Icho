package com.rajatxo.icho.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.rajatxo.icho.R
import com.rajatxo.icho.ui.components.BottomTabs
import com.rajatxo.icho.ui.theme.IchoColors

/**
 * Home — a near-black canvas with a dark stone standing in the middle, its
 * lower half swallowed by a black fade rising from the bottom. Tabs sit on top.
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
        var selectedTab by remember { mutableIntStateOf(0) }

        // The stone: same place as Opal's centre rock, centred and a little
        // above the middle, its body running under the fade.
        Image(
            painter = painterResource(R.drawable.rock),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .width(width * 0.66f)
                .offset(y = height * 0.345f)
                .align(Alignment.TopCenter),
        )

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

        BottomTabs(
            selected = selectedTab,
            onSelect = { selectedTab = it },
            width = width,
            height = height,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}
