package com.rajatxo.icho.ui.foundation

import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.rajatxo.icho.R
import com.rajatxo.icho.ui.theme.CalSansFamily

/*
 * =============================================================================
 *  IchoTabCapsule.kt  —  PLAIN BOTTOM NAV  (4 tabs, icon + label)
 * =============================================================================
 *  Matches the reference video:
 *   - Four equal-width tabs in one row: Home, Apps, Timer, Blocker.
 *   - Every tab = icon on top, label underneath.
 *   - The active tab has a dark rounded pill behind its icon, a pale-pink icon
 *     and a bolder pale-pink label. Inactive tabs are plain grey.
 *   - No glass, no blur, no shadow, no springs, no shimmer, no glint.
 *     Selecting a tab just switches the state instantly.
 *
 *  The bar has no background of its own (like the video): the caller decides
 *  what sits behind it and applies the navigation-bar inset / bottom padding.
 *
 *  EASY TUNING: change the constants just below, nothing else.
 * =============================================================================
 */

// ----------------------------- tunables --------------------------------------

/** Active icon + label colour (pale pink). */
private val NavActiveIcon = Color(0xFFFAD3E1)
private val NavActiveLabel = Color(0xFFFFE3EC)

/** Inactive icon + label colour (soft grey). */
private val NavIdle = Color(0xFF9C9095)

/** Dark pill behind the active icon, and its faint outline. */
private val NavPillFill = Color(0xFF332C2F)
private val NavPillRim = Color(0xFF4A4748)

private val NavPillWidth = 74.dp
private val NavPillHeight = 44.dp
private val NavIconSize = 26.dp
private val NavIconLabelGap = 4.dp
private val NavLabelSize = 14.sp

/** Left → right order of the bar. */
private val FluidOrder = IchoTab.entries.toList()

// ------------------------------ public API -----------------------------------

@Composable
fun IchoTabCapsule(
    tabs: List<IchoTab>,
    activeTab: IchoTab,
    onTabSelected: (IchoTab) -> Unit,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") backdrop: LayerBackdrop? = null, // kept so existing callers still compile
) {
    val context = LocalContext.current
    val density = LocalDensity.current

    // Always Home -> Apps -> Timer -> Blocker, whatever order the caller passes in.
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

    // Universal Layout Law: sizes are fractions of the available width, not
    // fixed dp. `s` rescales Claude's 360dp-reference values; s == 1f on a
    // 360dp-wide screen, so nothing changes there.
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val s = (maxWidth / 360.dp).coerceIn(0.85f, 1.25f)
        // Small gap between tabs, scaled with the screen (≈10dp on a 360dp-wide
        // screen). NOT a full-width weight(1f) spread — the four tabs cluster
        // together, centred, so the bar reads as one compact group.
        val tabGap = 10.dp * s
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(swipeThresholdPx) {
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
            horizontalArrangement = Arrangement.spacedBy(tabGap, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.Top,
        ) {
            orderedTabs.forEach { tab ->
                key(tab) {
                    NavTab(
                        tab = tab,
                        isActive = tab == activeTab,
                        onClick = { select(tab) },
                        scale = s,
                    )
                }
            }
        }
    }
}

// -------------------------------- tab ----------------------------------------

@Composable
private fun NavTab(
    tab: IchoTab,
    isActive: Boolean,
    onClick: () -> Unit,
    scale: Float = 1f,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.selectable(
            selected = isActive,
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            role = Role.Tab,
            onClick = onClick,
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Pill (only drawn for the active tab) with the icon centred in it.
        Box(
            modifier = Modifier
                .widthIn(max = NavPillWidth * scale)
                .fillMaxWidth()
                .height(NavPillHeight * scale)
                .then(
                    if (isActive) {
                        Modifier
                            .background(NavPillFill, CircleShape)
                            .border(0.8.dp * scale, NavPillRim, CircleShape)
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(fluidTabIcon(tab)),
                contentDescription = null,
                tint = if (isActive) NavActiveIcon else NavIdle,
                modifier = Modifier.size(NavIconSize * scale),
            )
        }

        Spacer(Modifier.height(NavIconLabelGap * scale))

        Text(
            text = tab.label,
            color = if (isActive) NavActiveLabel else NavIdle,
            fontFamily = CalSansFamily,
            fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
            fontSize = NavLabelSize * scale,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun fluidTabIcon(tab: IchoTab): Int = when (tab) {
    IchoTab.Home -> R.drawable.ic_home
    IchoTab.Apps -> R.drawable.ic_apps
    IchoTab.Timer -> R.drawable.ic_timer
    IchoTab.Blocker -> R.drawable.ic_blocker
}

// ------------------------- legacy sizing helpers -----------------------------
// The new bar does not use these. They are kept only in case another file in the
// project still calls fluidNavMetrics() / navBarWidthFor(). If nothing does, you
// can delete everything below this line.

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
    val w = if (maxWidth == Dp.Infinity) 360.dp else maxWidth
    val h = if (maxHeight == Dp.Infinity) 800.dp else maxHeight

    val byWidth = if (w >= 600.dp) 56.dp else minOf(48.dp, w * 0.14f)
    val diameter = maxOf(40.dp, minOf(byWidth, h * 0.13f))

    val s = diameter / 48.dp
    val itemGap = 8.dp * s
    val iconSize = 22.dp * s
    val iconLabelGap = 10.dp * s
    val endPadding = 20.dp * s
    val startPadding = (diameter - iconSize) / 2f

    val cappedScale = minOf(fontScale, 1.15f)
    val labelSize = (17f * s * cappedScale / fontScale).sp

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
