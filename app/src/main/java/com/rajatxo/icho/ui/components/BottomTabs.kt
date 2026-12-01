package com.rajatxo.icho.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rajatxo.icho.R
import com.rajatxo.icho.ui.theme.IchoColors
import com.rajatxo.icho.ui.theme.PoppinsFamily

private data class Tab(@DrawableRes val icon: Int, val label: String)

private val tabs = listOf(
    Tab(R.drawable.ic_home, "Home"),
    Tab(R.drawable.ic_apps, "My apps"),
    Tab(R.drawable.ic_timer, "Timer"),
)

/**
 * The bottom edge of every main screen: a black fade rising from the very
 * bottom, with Home / My apps / Timer sitting on top of it.
 */
@Composable
fun BottomTabs(
    selected: Int,
    onSelect: (Int) -> Unit,
    width: Dp,
    height: Dp,
    modifier: Modifier = Modifier,
) {
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height * 0.30f),
        contentAlignment = Alignment.BottomCenter,
    ) {
        // Black fade, from transparent at the top to solid black at the bottom.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.40f to IchoColors.Canvas.copy(alpha = 0.72f),
                        0.74f to IchoColors.Canvas.copy(alpha = 0.96f),
                        1f to Color.Black,
                    ),
                ),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = width * 0.045f)
                .padding(bottom = navInset + height * 0.012f),
            verticalAlignment = Alignment.Bottom,
        ) {
            tabs.forEachIndexed { index, tab ->
                TabItem(
                    tab = tab,
                    active = selected == index,
                    width = width,
                    height = height,
                    modifier = Modifier.weight(1f),
                    onClick = { onSelect(index) },
                )
            }
        }
    }
}

@Composable
private fun TabItem(
    tab: Tab,
    active: Boolean,
    width: Dp,
    height: Dp,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val tint by animateColorAsState(
        targetValue = if (active) IchoColors.Cream else IchoColors.Muted,
        animationSpec = tween(240),
        label = "tab_tint",
    )
    val capsule by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = tween(240),
        label = "tab_capsule",
    )

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(width * 0.035f))
            .selectable(
                selected = active,
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(vertical = height * 0.006f),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .width(width * 0.19f)
                .height(width * 0.125f)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.085f * capsule))
                .border(
                    width = 1.dp,
                    color = Color.White.copy(alpha = 0.07f * capsule),
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(tab.icon),
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(width * 0.058f),
            )
        }

        Spacer(Modifier.height(height * 0.008f))

        Text(
            text = tab.label,
            color = tint,
            fontSize = (width.value * 0.028f).sp,
            fontFamily = PoppinsFamily,
            fontWeight = if (active) FontWeight.Medium else FontWeight.Light,
        )
    }
}
