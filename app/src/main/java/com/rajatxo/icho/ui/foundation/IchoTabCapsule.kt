package com.rajatxo.icho.ui.foundation

import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.rajatxo.icho.R
import com.rajatxo.icho.ui.theme.IchoColors

/*
 * =============================================================================
 *  IchoTabCapsule.kt  —  TELEGRAM-STYLE FLOATED NAV
 * =============================================================================
 *  Inspired by the Telegram bottom-nav pattern (the interaction language of a
 *  floating frosted-glass capsule with a sliding highlight) — implemented from
 *  scratch in Jetpack Compose. No Telegram source or assets are used; this is
 *  original code that recreates the well-known UX with Icho's palette.
 *
 *  BEHAVIOUR
 *   - One floating frosted-glass capsule holding all four tabs in a row.
 *   - Icon-only tabs (the capsule itself is the affordance; no labels).
 *   - A round highlight pill sits behind the selected icon. Switching tabs
 *     springs the highlight horizontally to the new icon (gooey-ish snap, not a
 *     cross-fade), and the newly selected icon does a quick scale-bounce.
 *   - Tapping a tab or swiping the bar switches tabs; a 25ms haptic fires on
 *     change.
 *
 *  GLASS / BLUR
 *   - When the caller passes a [LayerBackdrop] (Kyant), the capsule blurs the
 *     content behind it — the real Telegram frosted look. Otherwise it falls
 *     back to an opaque tinted gradient so the bar is always legible.
 *
 *  THEME-AWARE
 *   - Glass tint, highlight, ink and rim all read from [IchoColors], so a theme
 *     change recolours the whole bar.
 *
 *  FITS ANY SCREEN  (Icho layout laws)
 *   - Root is [BoxWithConstraints]; every size is a fraction of maxWidth /
 *     maxHeight. No screenHeightDp, no LocalConfiguration, no fixed sizes.
 *   - No insets here — the caller positions the bar and owns the bottom inset.
 * =============================================================================
 */

// ----------------------------- tunables --------------------------------------

/** Icon + highlight colour on the glass — warm cream, Icho's foreground. */
private val NavInk = IchoColors.Cream

/** Inactive icon colour — muted, still on-palette. */
private val NavInkIdle = IchoColors.Muted

/** Glass tint gradient, top → bottom. Lighter sage at the top, deeper below. */
private val NavGlassTop = IchoColors.Sage.copy(alpha = 0.30f)
private val NavGlassBottom = IchoColors.Sage.copy(alpha = 0.12f)

/** Round highlight behind the selected icon — a brighter sage disc. */
private val NavHighlight = IchoColors.Sage.copy(alpha = 0.55f)

/** Background blur radius behind the capsule. */
private val NavGlassBlur = 18.dp

/** Left → right order of the bar (fixed). */
private val NavOrder = IchoTab.entries.toList()

// ------------------------------ brushes --------------------------------------

/** Fallback surface when no backdrop blur is available — same sage gradient. */
private val NavFallbackSurface = Brush.verticalGradient(
    colors = listOf(NavGlassTop, NavGlassBottom)
)

/** Soft sheen across the top of the glass. */
private val NavSurfaceSheen = Brush.verticalGradient(
    0f to Color.White.copy(alpha = 0.20f),
    0.55f to Color.Transparent,
    1f to Color.Transparent,
)

// ------------------------------ public API -----------------------------------

@Composable
fun IchoTabCapsule(
    tabs: List<IchoTab>,
    activeTab: IchoTab,
    onTabSelected: (IchoTab) -> Unit,
    modifier: Modifier = Modifier,
    backdrop: LayerBackdrop? = null,
) {
    val context = LocalContext.current
    val density = LocalDensity.current

    // Always Home -> Apps -> Timer -> Blocker, whatever order the caller passes.
    val orderedTabs = remember(tabs) {
        NavOrder.filter { it in tabs } + tabs.filter { it !in NavOrder }
    }

    // 25ms one-shot vibration on tab change.
    val navVibrator = remember {
        context.getSystemService(android.content.Context.VIBRATOR_SERVICE) as? Vibrator
    }
    val select: (IchoTab) -> Unit = { tab ->
        if (tab != activeTab) {
            navVibrator?.vibrate(VibrationEffect.createOneShot(25, VibrationEffect.DEFAULT_AMPLITUDE))
            onTabSelected(tab)
        }
    }

    // Latest values for the long-lived swipe detector below.
    val latestSelect by rememberUpdatedState(select)
    val latestTabs by rememberUpdatedState(orderedTabs)
    val latestActive by rememberUpdatedState(activeTab)
    val swipeThresholdPx = with(density) { 28.dp.toPx() }

    BoxWithConstraints(
        modifier = modifier.pointerInput(swipeThresholdPx) {
            var travel = 0f
            detectHorizontalDragGestures(
                onDragStart = { travel = 0f },
                onDragCancel = { travel = 0f },
                onDragEnd = {
                    val list = latestTabs
                    val index = list.indexOf(latestActive)
                    if (list.size > 1 && index >= 0) {
                        // Swipe left = next tab, swipe right = previous (wraps around).
                        if (travel <= -swipeThresholdPx) {
                            latestSelect(list[(index + 1) % list.size])
                        } else if (travel >= swipeThresholdPx) {
                            latestSelect(list[(index - 1 + list.size) % list.size])
                        }
                    }
                    travel = 0f
                },
                onHorizontalDrag = { change, dragAmount ->
                    change.consume()
                    travel += dragAmount
                },
            )
        },
    ) {
        val m = telegramNavMetrics(maxWidth = maxWidth, maxHeight = maxHeight)

        // Highlight position, animated to the active tab's index.
        val activeIndex = orderedTabs.indexOf(activeTab).coerceAtLeast(0)
        val highlight = remember { Animatable(activeIndex.toFloat()) }
        LaunchedEffect(activeIndex) {
            highlight.animateTo(
                targetValue = activeIndex.toFloat(),
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
        }

        // One continuous glass capsule. The bar measures its own width from the
        // row of icons, then the glass + sliding highlight are painted as a
        // single backdrop-blurred surface behind them.
        TelegramCapsule(
            metrics = m,
            backdrop = backdrop,
            highlightFraction = { highlight.value },
            tabCount = orderedTabs.size,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(m.itemGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                orderedTabs.forEach { tab ->
                    key(tab) {
                        TelegramNavItem(
                            tab = tab,
                            isActive = tab == activeTab,
                            metrics = m,
                            onClick = { select(tab) },
                        )
                    }
                }
            }
        }
    }
}

// ------------------------------- sizing --------------------------------------

/** Every size the bar needs, derived once from the space the caller gives us. */
class TelegramNavMetrics(
    val diameter: Dp,
    val itemGap: Dp,
    val iconSize: Dp,
)

/** Bar metrics as fractions of the available space (Icho layout laws). */
fun telegramNavMetrics(maxWidth: Dp, maxHeight: Dp): TelegramNavMetrics {
    // Guard: a parent could (rarely) hand us unbounded space.
    val w = if (maxWidth == Dp.Infinity) 360.dp else maxWidth
    val h = if (maxHeight == Dp.Infinity) 800.dp else maxHeight

    // Icon hit target: ~13.3% of width on phones, capped for tablets, never
    // taller than 9% of the available height, never below 40dp.
    val byWidth = if (w >= 600.dp) 52.dp else minOf(48.dp, w * 0.133f)
    val diameter = maxOf(40.dp, minOf(byWidth, h * 0.09f))

    val s = diameter / 48.dp
    val itemGap = 6.dp * s
    val iconSize = 24.dp * s

    return TelegramNavMetrics(
        diameter = diameter,
        itemGap = itemGap,
        iconSize = iconSize,
    )
}

// ------------------------------ capsule --------------------------------------

/**
 * One floating frosted-glass capsule. Measures its [content] (the icon row),
 * then paints a single backdrop-blurred glass surface behind everything, plus
 * the sliding highlight disc that tracks [highlightFraction] across the tabs.
 */
@Composable
private fun TelegramCapsule(
    metrics: TelegramNavMetrics,
    backdrop: LayerBackdrop?,
    /** Animated index of the selected tab (0-based, fractional while sliding). */
    highlightFraction: () -> Float,
    tabCount: Int,
    content: @Composable () -> Unit,
) {
    val shape: Shape = CircleShape
    val density = LocalDensity.current
    val gapPx = with(density) { metrics.itemGap.toPx() }

    val surface: Modifier = if (backdrop != null) {
        Modifier.drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = { blur(NavGlassBlur.toPx()) },
            onDrawSurface = {
                drawRect(brush = Brush.verticalGradient(colors = listOf(NavGlassTop, NavGlassBottom)))
                drawRect(brush = NavSurfaceSheen)
            },
        )
    } else {
        Modifier.background(brush = NavFallbackSurface, shape = shape)
    }

    Layout(
        content = content,
        modifier = Modifier
            .then(surface)
            .drawWithContent {
                // Highlight sits BEHIND the icons: draw it first, then content.
                val d = size.minDimension
                val count = tabCount.coerceAtLeast(1)
                val pitch = d + gapPx
                val totalWidth = pitch * count - gapPx
                val startX = (size.width - totalWidth) / 2f
                val cx = startX + d / 2f + pitch * highlightFraction()
                drawCircle(
                    color = NavHighlight,
                    radius = d / 2f,
                    center = Offset(cx, size.height / 2f),
                )
                drawContent()
            }
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
    ) { measurables, _ ->
        val d = metrics.diameter.roundToPx()
        val gapPx = metrics.itemGap.roundToPx()
        val count = tabCount.coerceAtLeast(1)
        // Content width = icon row (each child slot is the d×d hit target).
        val rowWidth = d * count + gapPx * (count - 1).coerceAtLeast(0)
        // The single child is the icon Row; give it the full bar width so its
        // four slots lay out side by side, then centre it vertically.
        val row = measurables.first().measure(Constraints.fixed(rowWidth, d))
        layout(rowWidth, d) {
            row.placeRelative(0, (d - row.height) / 2)
        }
    }
}

// -------------------------------- item ---------------------------------------

@Composable
private fun TelegramNavItem(
    tab: IchoTab,
    isActive: Boolean,
    metrics: TelegramNavMetrics,
    onClick: () -> Unit,
) {
    // Selected icon scale-bounce: pops up to 1.18 then settles to 1.0.
    val scale = remember { Animatable(1f) }
    LaunchedEffect(isActive) {
        if (isActive) {
            scale.snapTo(1f)
            scale.animateTo(
                targetValue = 1.18f,
                animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing),
            )
            scale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
            )
        }
    }

    // Tiny press-in feedback.
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press = animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "telegramTabPress",
    )

    // Transparent hit target — the glass and highlight live on the capsule.
    Box(
        modifier = Modifier
            .size(metrics.diameter)
            .selectable(
                selected = isActive,
                interactionSource = interaction,
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(fluidTabIcon(tab)),
            contentDescription = null,
            tint = if (isActive) NavInk else NavInkIdle,
            modifier = Modifier
                .size(metrics.iconSize)
                .graphicsLayer {
                    scaleX = scale.value * press.value
                    scaleY = scale.value * press.value
                },
        )
    }
}

// ------------------------------- helpers -------------------------------------

private fun fluidTabIcon(tab: IchoTab): Int = when (tab) {
    IchoTab.Home -> R.drawable.ic_home
    IchoTab.Apps -> R.drawable.ic_apps
    IchoTab.Timer -> R.drawable.ic_timer
    IchoTab.Blocker -> R.drawable.ic_blocker
}
