package com.rajatxo.icho.ui.screens

import android.Manifest
import android.accessibilityservice.AccessibilityServiceInfo
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.rajatxo.icho.R
import com.rajatxo.icho.ui.components.BlurRevealText
import com.rajatxo.icho.ui.theme.IchoColors
import com.rajatxo.icho.ui.theme.InstrumentSerifFamily
import com.rajatxo.icho.ui.theme.PoppinsFamily
import kotlinx.coroutines.delay

/**
 * First-run onboarding: notifications, display over other apps, accessibility.
 * Each row opens the right system surface and the state is re-read on resume,
 * so returning from Settings updates the row without a reload.
 */
@Composable
fun PermissionScreen(onComplete: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var notifications by remember { mutableStateOf(notificationsAllowed(context)) }
    var overlay by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    var accessibility by remember { mutableStateOf(accessibilityEnabled(context)) }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        notifications = notificationsAllowed(context)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notifications = notificationsAllowed(context)
                overlay = Settings.canDrawOverlays(context)
                accessibility = accessibilityEnabled(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(650)
        revealed = true
    }
    val contentAlpha by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(900),
        label = "content_alpha",
    )
    val contentOffset by animateDpAsState(
        targetValue = if (revealed) 0.dp else 16.dp,
        animationSpec = tween(900),
        label = "content_offset",
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(IchoColors.Ink),
    ) {
        val width = maxWidth
        val height = maxHeight
        val gutters = width * 0.07f
        val ready = notifications && overlay && accessibility

        // Soft sage light from the top, like sun through a leaf.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.55f)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            IchoColors.Sage.copy(alpha = 0.13f),
                            Color.Transparent,
                        ),
                    ),
                ),
        )

        Image(
            painter = painterResource(R.drawable.ic_ginkgo),
            contentDescription = null,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = height * 0.03f)
                .fillMaxWidth(0.58f)
                .alpha(0.05f),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = gutters)
                .padding(
                    top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() +
                        height * 0.015f,
                    bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
                        height * 0.015f,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(height * 0.025f))

            BlurRevealText(
                text = "Icho",
                modifier = Modifier.clearAndSetSemantics {
                    contentDescription = "Icho"
                },
                color = IchoColors.Cream,
                fontSize = (width.value * 0.165f).toInt(),
                fontFamily = InstrumentSerifFamily,
                letterSpacing = -0.5f,
                maxBlurDp = 14.dp,
                delayMillis = 150,
                perCharDurationMillis = 1100,
                staggerMillis = 130,
            )

            Spacer(Modifier.height(height * 0.004f))

            Text(
                text = "a quieter place to focus",
                color = IchoColors.Muted,
                fontSize = (width.value * 0.032f).sp,
                fontFamily = PoppinsFamily,
                fontWeight = FontWeight.Light,
                letterSpacing = 0.16.sp,
            )

            Spacer(Modifier.height(height * 0.045f))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .alpha(contentAlpha)
                    .offset(y = contentOffset),
            ) {
                Text(
                    text = "Before we begin",
                    color = IchoColors.Cream,
                    fontSize = (width.value * 0.058f).sp,
                    fontFamily = PoppinsFamily,
                    fontWeight = FontWeight.Light,
                    letterSpacing = 0.1.sp,
                )

                Spacer(Modifier.height(width * 0.018f))

                Text(
                    text = "Three permissions let Icho sit quietly in the background. Nothing leaves your phone.",
                    color = IchoColors.Muted,
                    fontSize = (width.value * 0.033f).sp,
                    lineHeight = (width.value * 0.051f).sp,
                    fontFamily = PoppinsFamily,
                    fontWeight = FontWeight.Light,
                )

                Spacer(Modifier.height(height * 0.035f))

                Column(verticalArrangement = Arrangement.spacedBy(height * 0.013f)) {
                    PermissionRow(
                        icon = R.drawable.ic_bell,
                        title = "Notifications",
                        description = "Gentle reminders when a focus session ends.",
                        granted = notifications,
                        width = width,
                        onGrant = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                notifications = notificationsAllowed(context)
                            }
                        },
                    )
                    PermissionRow(
                        icon = R.drawable.ic_overlay,
                        title = "Display over other apps",
                        description = "Lets Icho rest above the apps that distract you.",
                        granted = overlay,
                        width = width,
                        onGrant = { openOverlaySettings(context) },
                    )
                    PermissionRow(
                        icon = R.drawable.ic_accessibility,
                        title = "Accessibility",
                        description = "Lets Icho notice when you open an app you chose to pause.",
                        granted = accessibility,
                        width = width,
                        onGrant = {
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                            }
                        },
                    )
                }
            }

            Spacer(Modifier.height(height * 0.024f))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(contentAlpha)
                    .offset(y = contentOffset),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(width * 0.13f)
                        .clip(CircleShape)
                        .background(if (ready) IchoColors.Cream else IchoColors.CardRaised)
                        .clickable(
                            enabled = ready,
                            role = Role.Button,
                            onClick = onComplete,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Continue",
                        color = if (ready) IchoColors.Ink else IchoColors.Muted,
                        fontSize = (width.value * 0.042f).sp,
                        fontFamily = PoppinsFamily,
                        fontWeight = FontWeight.Medium,
                    )
                }

                Spacer(Modifier.height(height * 0.014f))

                Text(
                    text = "You can change these anytime in Settings.",
                    color = IchoColors.Muted.copy(alpha = 0.7f),
                    fontSize = (width.value * 0.028f).sp,
                    fontFamily = PoppinsFamily,
                    fontWeight = FontWeight.Light,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun PermissionRow(
    @DrawableRes icon: Int,
    title: String,
    description: String,
    granted: Boolean,
    width: Dp,
    onGrant: () -> Unit,
) {
    val shape = RoundedCornerShape(width * 0.055f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (granted) IchoColors.Sage.copy(alpha = 0.07f) else IchoColors.Card)
            .border(
                width = 1.dp,
                color = if (granted) IchoColors.Sage.copy(alpha = 0.28f) else IchoColors.Line,
                shape = shape,
            )
            .clickable(
                enabled = !granted,
                role = Role.Button,
                onClick = onGrant,
            )
            .padding(horizontal = width * 0.04f, vertical = width * 0.038f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(width * 0.095f)
                .clip(CircleShape)
                .background(
                    if (granted) IchoColors.Sage.copy(alpha = 0.07f) else Color.White.copy(alpha = 0.05f)
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = if (granted) IchoColors.Sage else IchoColors.Cream.copy(alpha = 0.8f),
                modifier = Modifier.size(width * 0.048f),
            )
        }

        Spacer(Modifier.width(width * 0.035f))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = IchoColors.Cream,
                fontSize = (width.value * 0.038f).sp,
                fontFamily = PoppinsFamily,
                fontWeight = FontWeight.Medium,
            )
            Spacer(Modifier.height(width * 0.007f))
            Text(
                text = description,
                color = IchoColors.Muted,
                fontSize = (width.value * 0.030f).sp,
                lineHeight = (width.value * 0.043f).sp,
                fontFamily = PoppinsFamily,
                fontWeight = FontWeight.Light,
            )
        }

        Spacer(Modifier.width(width * 0.025f))

        if (granted) {
            Icon(
                painter = painterResource(R.drawable.ic_check),
                contentDescription = "Granted",
                tint = IchoColors.Sage,
                modifier = Modifier.size(width * 0.045f),
            )
        } else {
            Text(
                text = "Set up",
                color = IchoColors.Sage,
                fontSize = (width.value * 0.030f).sp,
                fontFamily = PoppinsFamily,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}


private fun notificationsAllowed(context: Context): Boolean =
    context.getSystemService(NotificationManager::class.java).areNotificationsEnabled()

private fun accessibilityEnabled(context: Context): Boolean = runCatching {
    val manager = context.getSystemService(AccessibilityManager::class.java)
    manager.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
        .any { it.resolveInfo.serviceInfo.packageName == context.packageName }
}.getOrDefault(false)

private fun openOverlaySettings(context: Context) {
    val intent = Intent(
        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
        Uri.parse("package:${context.packageName}"),
    )
    runCatching { context.startActivity(intent) }.onFailure {
        runCatching {
            context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION))
        }
    }
}