package com.rajatxo.icho.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.rajatxo.icho.ui.components.BottomTabs
import com.rajatxo.icho.ui.theme.IchoColors

/**
 * Home — deliberately empty for now: a 90% black canvas with the three-tab
 * bar and its bottom fade. Screen content lands in the inner Box.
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

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding(),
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
