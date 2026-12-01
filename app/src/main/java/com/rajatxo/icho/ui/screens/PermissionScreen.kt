package com.rajatxo.icho.ui.screens

import android.Manifest
import android.accessibilityservice.AccessibilityServiceInfo
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.graphics.RenderEffect
import android.graphics.Shader
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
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
import com.rajatxo.icho.ui.components.IchoBackground
import com.rajatxo.icho.ui.theme.IchoColors
import com.rajatxo.icho.ui.theme.InstrumentSerifFamily
import com.rajatxo.icho.ui.theme.PoppinsFamily
import kotlinx.coroutines.delay

/**
 * First-run onboarding — Icho's welcome, told the way Lutea tells its name.
 *
 * The page is one continuous reveal, matching Lutea's NameCard choreography:
 *
 *   t=0      wordmark "Icho" blur-reveals (per-char, the [BlurRevealText] mechanic)
 *   ~3.2s    Line 1 — "A quieter place to focus." — reveals, then
 *            smoke-dissolves (blur spreads, scale expands, letters drift apart,
 *            alpha fades, drifts up) exactly like Lutea's S1
 *   ~6.0s    Line 2 — "To sit quietly in the background," — reveals, then
 *            smoke-dissolves the same way
 *   ~8.6s    Line 3 — "I need a few permissions." — reveals and STAYS
 *   ~10.0s   the three permission rows + Continue blur-reveal beneath it
 *
 * Then it is the permission surface: notifications, display over other apps,
 * accessibility. Each row opens the right system screen and state is re-read
 * on resume, so returning from Settings updates the row without a reload.
 *
 * Fitting follows the Icho layout laws: [BoxWithConstraints], sizes as
 * fractions of maxWidth/maxHeight, status + navigation bar padding, edge-to-
 * edge set once in MainActivity (not here). The lower half scrolls so the
 * cards never clip on small screens.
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

    // Re-read all three whenever the user returns from a system settings screen.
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

    // ── The reveal choreography flags ───────────────────────────────────────
    // Each flag flips the next step. Delays mirror Lutea's pacing.
    var line1Dismissing by remember { mutableStateOf(false) }
    var line2Shown by remember { mutableStateOf(false) }
    var line2Dismissing by remember { mutableStateOf(false) }
    var line3Shown by remember { mutableStateOf(false) }
    var showCards by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        // Wordmark reveals at t≈150ms (its own delay); give it room, then start the line sequence.
        delay(3200)             // wordmark + breathing room
        line1Dismissing = true  // line 1 smoke-dissolves; line 2 reveals under it
        delay(2800)             // line 2 reveal + its own dissolve
        line2Shown = true
        delay(600)
        line2Dismissing = true  // line 2 dissolves; line 3 reveals
        delay(2600)
        line3Shown = true
        delay(1400)
        showCards = true        // cards + Continue blur-reveal beneath line 3
    }

    // ── Line 1 smoke-dissolve (Lutea's S1 exit: 5 concurrent properties) ──
    val L1_EXIT = 1500
    val l1Y: Dp by animateDpAsState(
        targetValue = if (line1Dismissing) (-40).dp else 0.dp,
        animationSpec = tween(L1_EXIT, easing = LinearOutSlowInEasing),
        label = "l1_y",
    )
    val l1Alpha by animateFloatAsState(
        targetValue = if (line1Dismissing) 0f else 1f,
        animationSpec = tween(L1_EXIT, easing = LinearOutSlowInEasing),
        label = "l1_alpha",
    )
    val l1Blur by animateFloatAsState(
        targetValue = if (line1Dismissing) 1f else 0f,
        animationSpec = tween(L1_EXIT, easing = LinearOutSlowInEasing),
        label = "l1_blur",
    )
    val l1BlurPx = with(LocalDensity.current) { (32.dp * l1Blur).toPx() }
    val l1Scale by animateFloatAsState(
        targetValue = if (line1Dismissing) 1.3f else 1f,
        animationSpec = tween(L1_EXIT, easing = LinearOutSlowInEasing),
        label = "l1_scale",
    )
    val l1LetterSpacing by animateFloatAsState(
        targetValue = if (line1Dismissing) 12f else 0f,
        animationSpec = tween(L1_EXIT, easing = LinearOutSlowInEasing),
        label = "l1_letterspacing",
    )

    // ── Line 2 smoke-dissolve (same mechanic, lighter) ──
    val L2_EXIT = 1300
    val l2Y: Dp by animateDpAsState(
        targetValue = if (line2Dismissing) (-40).dp else 0.dp,
        animationSpec = tween(L2_EXIT, easing = LinearOutSlowInEasing),
        label = "l2_y",
    )
    val l2Alpha by animateFloatAsState(
        targetValue = if (line2Dismissing) 0f else 1f,
        animationSpec = tween(L2_EXIT, easing = LinearOutSlowInEasing),
        label = "l2_alpha",
    )
    val l2Blur by animateFloatAsState(
        targetValue = if (line2Dismissing) 1f else 0f,
        animationSpec = tween(L2_EXIT, easing = LinearOutSlowInEasing),
        label = "l2_blur",
    )
    val l2BlurPx = with(LocalDensity.current) { (28.dp * l2Blur).toPx() }
    val l2Scale by animateFloatAsState(
        targetValue = if (line2Dismissing) 1.25f else 1f,
        animationSpec = tween(L2_EXIT, easing = LinearOutSlowInEasing),
        label = "l2_scale",
    )

    // ── Cards + Continue blur-reveal (Lutea's permission-phase mechanic) ──
    val cardsBlur by animateFloatAsState(
        targetValue = if (showCards) 0f else 1f,   // 1=max blur, 0=sharp
        animationSpec = tween(800, easing = LinearOutSlowInEasing),
        label = "cards_blur",
    )
    val cardsBlurPx = with(LocalDensity.current) { (16.dp * cardsBlur).toPx() }
    val line3Blur by animateFloatAsState(
        targetValue = if (line3Shown) 0f else 1f,
        animationSpec = tween(600, easing = LinearOutSlowInEasing),
        label = "line3_blur",
    )
    val line3BlurPx = with(LocalDensity.current) { (12.dp * line3Blur).toPx() }

    IchoBackground(modifier = Modifier.fillMaxSize()) {
        val width = maxWidth
        val height = maxHeight
        val gutters = width * 0.07f
        val ready = notifications && overlay && accessibility

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = gutters)
                .padding(
                    top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() +
                        height * 0.02f,
                    bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
                        height * 0.02f,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // ── Wordmark ──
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

            Spacer(Modifier.height(height * 0.06f))

            // ── The three-line reveal sequence (centered) ──
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(height * 0.16f),
                contentAlignment = Alignment.Center,
            ) {
                // ── Line 1 — reveal instance, then smoke-dissolve instance layered on top ──
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    BlurRevealText(
                        text = "A quieter place to focus.",
                        color = IchoColors.Cream,
                        fontSize = (width.value * 0.06f).toInt(),
                        fontWeight = FontWeight.Normal,
                        fontFamily = PoppinsFamily,
                        letterSpacing = 0f,
                        delayMillis = 2200,
                        perCharDurationMillis = 300,
                        staggerMillis = 30,
                        maxBlurDp = 10.dp,
                        reverse = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(if (line1Dismissing) 0f else 1f),
                    )
                    if (line1Dismissing) {
                        Text(
                            text = "A quieter place to focus.",
                            color = IchoColors.Cream,
                            fontSize = (width.value * 0.06f).sp,
                            fontWeight = FontWeight.Normal,
                            fontFamily = PoppinsFamily,
                            letterSpacing = l1LetterSpacing.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(l1Alpha)
                                .scale(l1Scale)
                                .offset(y = l1Y)
                                .graphicsLayer {
                                    if (l1BlurPx > 0f && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                        renderEffect = RenderEffect.createBlurEffect(
                                            l1BlurPx, l1BlurPx, Shader.TileMode.DECAL,
                                        ).asComposeRenderEffect()
                                    }
                                },
                        )
                    }
                }

                // ── Line 2 — reveal under line 1, then its own smoke-dissolve ──
                if (line1Dismissing || line2Shown) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .offset(y = height * 0.075f),
                        contentAlignment = Alignment.Center,
                    ) {
                        BlurRevealText(
                            text = "To sit quietly in the background,",
                            color = IchoColors.Cream,
                            fontSize = (width.value * 0.055f).toInt(),
                            fontWeight = FontWeight.Normal,
                            fontFamily = PoppinsFamily,
                            letterSpacing = 0f,
                            delayMillis = 0,
                            perCharDurationMillis = 300,
                            staggerMillis = 30,
                            maxBlurDp = 10.dp,
                            reverse = false,
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(if (line2Dismissing) 0f else 1f),
                        )
                        if (line2Dismissing) {
                            Text(
                                text = "To sit quietly in the background,",
                                color = IchoColors.Cream,
                                fontSize = (width.value * 0.055f).sp,
                                fontWeight = FontWeight.Normal,
                                fontFamily = PoppinsFamily,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .alpha(l2Alpha)
                                    .scale(l2Scale)
                                    .offset(y = l2Y)
                                    .graphicsLayer {
                                        if (l2BlurPx > 0f && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                            renderEffect = RenderEffect.createBlurEffect(
                                                l2BlurPx, l2BlurPx, Shader.TileMode.DECAL,
                                            ).asComposeRenderEffect()
                                        }
                                    },
                            )
                        }
                    }
                }
            }

            // ── Line 3 — reveals and STAYS, then the cards appear beneath it ──
            // Lower half: scrolls so the cards never clip on small screens.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (line3Shown) {
                    Text(
                        text = "I need a few permissions.",
                        color = IchoColors.Cream,
                        fontSize = (width.value * 0.062f).sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = PoppinsFamily,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                if (line3BlurPx > 0f && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    renderEffect = RenderEffect.createBlurEffect(
                                        line3BlurPx, line3BlurPx, Shader.TileMode.DECAL,
                                    ).asComposeRenderEffect()
                                }
                            },
                    )
                    Spacer(Modifier.height(height * 0.015f))
                }

                AnimatedVisibility(
                    visible = showCards,
                    enter = fadeIn(tween(600)) +
                        slideInVertically(
                            initialOffsetY = { it / 4 },
                            animationSpec = tween(600),
                        ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            if (cardsBlurPx > 0f && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                renderEffect = RenderEffect.createBlurEffect(
                                    cardsBlurPx, cardsBlurPx, Shader.TileMode.DECAL,
                                ).asComposeRenderEffect()
                            }
                        },
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "Three permissions let Icho sit quietly in the background. Nothing leaves your phone.",
                            color = IchoColors.Muted,
                            fontSize = (width.value * 0.033f).sp,
                            lineHeight = (width.value * 0.051f).sp,
                            fontFamily = PoppinsFamily,
                            fontWeight = FontWeight.Light,
                            textAlign = TextAlign.Center,
                        )

                        Spacer(Modifier.height(height * 0.028f))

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

                        Spacer(Modifier.height(height * 0.024f))

                        // ── Continue ──
                        ContinuePill(
                            enabled = ready,
                            width = width,
                            onClick = onComplete,
                        )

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
    }
}

// ────────────────────────────────────────────────────────────────────────────
// Permission surface — rows + Continue, unchanged logic, Icho styling kept.
// ────────────────────────────────────────────────────────────────────────────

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

/** The Continue pill — gentle press scale, sage-tinted when ready. */
@Composable
private fun ContinuePill(
    enabled: Boolean,
    width: Dp,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale = if (pressed && enabled) 0.98f else 1f

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(width * 0.13f)
            .scale(scale)
            .clip(CircleShape)
            .background(if (enabled) IchoColors.Cream else IchoColors.CardRaised)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "Continue",
            color = if (enabled) IchoColors.Ink else IchoColors.Muted,
            fontSize = (width.value * 0.042f).sp,
            fontFamily = PoppinsFamily,
            fontWeight = FontWeight.Medium,
        )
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
