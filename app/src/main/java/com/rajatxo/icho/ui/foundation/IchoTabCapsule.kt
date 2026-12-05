package com.rajatxo.icho.ui.foundation

import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.rajatxo.icho.R
import com.rajatxo.icho.ui.theme.CalSansFamily
import com.rajatxo.icho.ui.theme.IchoColors
import kotlin.math.roundToInt

/*
 * =============================================================================
 *  IchoTabCapsule.kt  —  FLUID GLASS NAV  (4 expanding frosted-glass capsules)
 * =============================================================================
 *
 *  WHAT IT DOES
 *   - 4 glass capsules in a row, left to right: Home, Apps, Timer, Blocker.
 *   - The active tab is a wide pill (icon + label). The others stay circles
 *     (icon only). Items never merge: it is a plain width animation, NOT gooey.
 *   - Tap a circle (or swipe the bar): it springs open, the old pill springs
 *     shut, the row reflows and stays centred.
 *   - Glass look: backdrop blur + a sage-tinted vertical gradient (lighter at
 *     the top, deeper at the bottom) + a soft top sheen + a thin bright rim +
 *     a glossy reflection + a glint that sweeps the glyph when a tab opens.
 *
 *  THEME-AWARE
 *   - The glass gradient, ink and rim all read from [IchoColors], so a theme
 *     change recolours the whole bar (Sage on the dark canvas; swap the palette
 *     and the bar follows).
 *
 *  FITS ANY PHONE SCREEN  (Icho layout laws)
 *   1. No insets in this file — the caller positions the bar.
 *   2. Root is [BoxWithConstraints]; every size is a fraction of maxWidth /
 *      maxHeight. No screenHeightDp, no LocalConfiguration, no fixed sizes.
 *   3. The pill width is MEASURED from the real label (never guessed); the
 *      label ellipsises before the bar passes 80% of the width.
 *
 *  EASY TUNING: change the constants just below, nothing else.
 * =============================================================================
 */

// ----------------------------- tunables --------------------------------------

/** Ink (icon + label) colour on the glass — warm cream, Icho's foreground. */
private val FluidInk = IchoColors.Cream

/**
 * Glass gradient, top → bottom. Lighter sage at the top (catches light),
 * deeper near-black at the bottom. A vertical gradient is the signature look
 * in the reference video; recolour via IchoColors to re-theme.
 */
private val FluidGlassTop = IchoColors.Sage.copy(alpha = 0.34f)
private val FluidGlassBottom = IchoColors.Sage.copy(alpha = 0.14f)

/** Background blur behind each circle / pill. */
private val FluidGlassBlur = 16.dp

/** Soft shadow under every circle / pill. */
private val FluidShadow = 6.dp

/** Left → right order of the bar. */
private val FluidOrder = IchoTab.entries.toList()

// ------------------------------ brushes --------------------------------------

/** Fallback surface when no backdrop blur is available — same sage gradient. */
private val FluidFallbackSurface = Brush.verticalGradient(
    colors = listOf(FluidGlassTop, FluidGlassBottom)
)

/** Soft sheen across the top of the glass. */
private val FluidSurfaceSheen = Brush.verticalGradient(
    0f to Color.White.copy(alpha = 0.22f),
    0.55f to Color.Transparent,
    1f to Color.Transparent,
)

/** Thin bright rim: light catches the top edge, fades, faint bounce at the bottom. */
private val FluidRimLight = Brush.verticalGradient(
    0f to IchoColors.Cream.copy(alpha = 0.85f),
    0.5f to IchoColors.Cream.copy(alpha = 0.14f),
    1f to IchoColors.Cream.copy(alpha = 0.45f),
)

/** Glossy reflection painted ONLY over the glyphs (BlendMode.SrcAtop). */
private val FluidTextReflection = Brush.verticalGradient(
    0f to Color.White.copy(alpha = 0.40f),
    0.49f to Color.White.copy(alpha = 0.18f),
    0.53f to Color.Transparent,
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
        FluidOrder.filter { it in tabs } + tabs.filter { it !in FluidOrder }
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
        val metrics = fluidNavMetrics(
            maxWidth = maxWidth,
            maxHeight = maxHeight,
            tabCount = orderedTabs.size,
            fontScale = density.fontScale,
        )

        // The tight gap: Lutea's spacedBy(metrics.itemGap) — a small, measured
        // gap (~8dp at 48dp diameter), NOT the old full-width equal spread.
        Row(
            horizontalArrangement = Arrangement.spacedBy(metrics.itemGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            orderedTabs.forEach { tab ->
                key(tab) {
                    FluidNavItem(
                        tab = tab,
                        isActive = tab == activeTab,
                        metrics = metrics,
                        backdrop = backdrop,
                        onClick = { select(tab) },
                    )
                }
            }
        }
    }
}

// ------------------------------- sizing --------------------------------------

/** Every size the bar needs, derived once from the space the caller gives us. */
@Immutable
class FluidNavMetrics(
    val diameter: Dp,
    val itemGap: Dp,
    val iconSize: Dp,
    val iconLabelGap: Dp,
    val endPadding: Dp,
    val maxLabelWidth: Dp,
    val labelSize: TextUnit,
)

/**
 * Total width of the nav bar for [tabCount] tabs, given these metrics.
 * Includes the active pill (wider) plus (tabCount-1) circles and gaps.
 */
fun FluidNavMetrics.navBarWidthFor(tabCount: Int): Dp {
    val startPad = (diameter - iconSize) / 2f
    val activePillWidth = startPad + iconSize + iconLabelGap + maxLabelWidth + endPadding
    val others = (tabCount - 1).coerceAtLeast(0)
    val circles = diameter * others
    val gaps = itemGap * others
    return activePillWidth + circles + gaps
}

fun fluidNavMetrics(
    maxWidth: Dp,
    maxHeight: Dp,
    tabCount: Int,
    fontScale: Float,
): FluidNavMetrics {
    // Guard: a parent could (rarely) hand us unbounded space.
    val w = if (maxWidth == Dp.Infinity) 360.dp else maxWidth
    val h = if (maxHeight == Dp.Infinity) 800.dp else maxHeight

    // Circle diameter: 48dp normally, smaller on very narrow screens, a bit
    // larger on tablets/foldables, never taller than 13% of the available
    // height. Never below 40dp.
    val byWidth = if (w >= 600.dp) 56.dp else minOf(48.dp, w * 0.14f)
    val diameter = maxOf(40.dp, minOf(byWidth, h * 0.13f))

    // Everything else scales from the diameter (designed at 48dp).
    val s = diameter / 48.dp
    val itemGap = 8.dp * s
    val iconSize = 22.dp * s
    val iconLabelGap = 10.dp * s
    val endPadding = 20.dp * s
    val startPadding = (diameter - iconSize) / 2f

    // Label size ignores user font scale above 1.15x so the bar can never blow up.
    val cappedScale = minOf(fontScale, 1.15f)
    val labelSize = (17f * s * cappedScale / fontScale).sp

    // The widest the label may be so the bar stays within 80% of the width.
    val others = (tabCount - 1).coerceAtLeast(0)
    val budget = w * 0.80f
    val fixed = (diameter + itemGap) * others + startPadding + iconSize + iconLabelGap + endPadding
    val maxLabelWidth = maxOf(diameter, budget - fixed)

    return FluidNavMetrics(
        diameter = diameter,
        itemGap = itemGap,
        iconSize = iconSize,
        iconLabelGap = iconLabelGap,
        endPadding = endPadding,
        maxLabelWidth = maxLabelWidth,
        labelSize = labelSize,
    )
}

// -------------------------------- item ---------------------------------------

@Composable
private fun FluidNavItem(
    tab: IchoTab,
    isActive: Boolean,
    metrics: FluidNavMetrics,
    backdrop: LayerBackdrop?,
    onClick: () -> Unit,
) {
    val shape: Shape = CircleShape

    // 0 = circle, 1 = full pill. The spring gives the slight overshoot.
    val expand = animateFloatAsState(
        targetValue = if (isActive) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 400f),
        label = "fluidTabExpand",
    )

    // Tiny press-in feedback.
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press = animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "fluidTabPress",
    )

    // Glint that sweeps over the glyphs each time this tab opens (1 = finished).
    val glint = remember { Animatable(1f) }
    LaunchedEffect(isActive) {
        if (isActive) {
            glint.snapTo(0f)
            glint.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 900,
                    delayMillis = 120,
                    easing = FastOutSlowInEasing,
                ),
            )
        } else {
            glint.snapTo(1f)
        }
    }

    // Frosted glass when a backdrop exists, opaque gradient otherwise.
    val surface: Modifier = if (backdrop != null) {
        Modifier.drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = { blur(FluidGlassBlur.toPx()) },
            onDrawSurface = {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(FluidGlassTop, FluidGlassBottom)
                    )
                )
                drawRect(brush = FluidSurfaceSheen)
            },
        )
    } else {
        Modifier.background(brush = FluidFallbackSurface, shape = shape)
    }

    Layout(
        content = {
            Icon(
                painter = painterResource(fluidTabIcon(tab)),
                contentDescription = null,
                tint = FluidInk,
                modifier = Modifier.size(metrics.iconSize),
            )
            Text(
                text = tab.label,
                color = FluidInk,
                fontFamily = CalSansFamily,
                fontWeight = FontWeight.Medium,
                fontSize = metrics.labelSize,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.graphicsLayer {
                    // Label fades in as the pill widens; invisible while it is a circle.
                    alpha = ((expand.value - 0.3f) / 0.7f).coerceIn(0f, 1f)
                },
            )
        },
        modifier = Modifier
            .graphicsLayer {
                scaleX = press.value
                scaleY = press.value
            }
            .shadow(elevation = FluidShadow, shape = shape, clip = true)
            .then(surface)
            .border(width = 0.8.dp, brush = FluidRimLight, shape = shape)
            .fluidGloss { glint.value }
            .selectable(
                selected = isActive,
                interactionSource = interaction,
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            ),
    ) { measurables, _ ->
        val d = metrics.diameter.roundToPx()
        val iconPx = metrics.iconSize.roundToPx()
        val gapPx = metrics.iconLabelGap.roundToPx()
        val endPadPx = metrics.endPadding.roundToPx()
        val startPadPx = (d - iconPx) / 2

        val iconPlaceable = measurables[0].measure(Constraints.fixed(iconPx, iconPx))
        val labelPlaceable = measurables[1].measure(
            Constraints(maxWidth = metrics.maxLabelWidth.roundToPx())
        )

        // Pill width follows the real label width, so nothing is ever clipped.
        val pillWidth = startPadPx + iconPx + gapPx + labelPlaceable.width + endPadPx
        val t = expand.value.coerceIn(0f, 1.25f)
        val width = (d + (pillWidth - d) * t).roundToInt().coerceAtLeast(d)

        layout(width, d) {
            // The icon never moves: it sits where it is centred in the circle.
            iconPlaceable.placeRelative(startPadPx, (d - iconPlaceable.height) / 2)
            // The label is simply revealed (clipped) as the pill grows.
            labelPlaceable.placeRelative(
                startPadPx + iconPx + gapPx,
                (d - labelPlaceable.height) / 2,
            )
        }
    }
}

// ------------------------------- helpers -------------------------------------

private fun fluidTabIcon(tab: IchoTab): Int = when (tab) {
    IchoTab.Home -> R.drawable.ic_home
    IchoTab.Apps -> R.drawable.ic_apps
    IchoTab.Timer -> R.drawable.ic_timer
    IchoTab.Blocker -> R.drawable.ic_blocker
}

/**
 * Glossy look for everything drawn inside (icon + label):
 *  1. a light reflection over the top half of the glyphs,
 *  2. a diagonal glint that sweeps across while [glint] goes 0 -> 1.
 * Both are painted with SrcAtop inside an offscreen layer, so they only ever
 * touch the glyph pixels, never the glass behind them.
 */
private fun Modifier.fluidGloss(glint: () -> Float): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        drawRect(brush = FluidTextReflection, blendMode = BlendMode.SrcAtop)

        val t = glint()
        if (t < 1f) {
            val band = size.height * 1.1f
            val startX = -band + (size.width + band) * t
            drawRect(
                brush = Brush.linearGradient(
                    0f to Color.Transparent,
                    0.5f to Color.White.copy(alpha = 0.9f),
                    1f to Color.Transparent,
                    start = Offset(startX, 0f),
                    end = Offset(startX + band, size.height * 0.6f),
                ),
                blendMode = BlendMode.SrcAtop,
            )
        }
    }
