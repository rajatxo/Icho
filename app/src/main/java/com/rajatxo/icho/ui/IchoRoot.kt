package com.rajatxo.icho.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.rajatxo.icho.ui.screens.HomeScreen
import com.rajatxo.icho.ui.screens.PermissionScreen

@Composable
fun IchoRoot() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("icho_prefs", Context.MODE_PRIVATE) }
    var onboardingComplete by remember {
        mutableStateOf(prefs.getBoolean("onboarding_complete", false))
    }

    if (onboardingComplete) {
        HomeScreen()
    } else {
        PermissionScreen(
            onComplete = {
                prefs.edit().putBoolean("onboarding_complete", true).apply()
                onboardingComplete = true
            },
        )
    }
}
