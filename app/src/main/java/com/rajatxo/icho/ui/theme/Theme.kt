package com.rajatxo.icho.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import com.rajatxo.icho.R

/**
 * Icho — a ginkgo-leaf palette. Warm cream type on near-black, one quiet sage
 * accent, a little ginkgo gold when something is complete.
 */
object IchoColors {
    val Ink = Color(0xFF060706)

    /** Home canvas — near-black, a touch above Ink so the bottom fade reads. */
    val Canvas = Color(0xFF0C0D0C)
    val Card = Color(0xFF0E100E)
    val CardRaised = Color(0xFF141814)
    val Line = Color(0xFF1E241E)
    val Cream = Color(0xFFF4F1E8)
    val Muted = Color(0xFF8B9086)
    val Sage = Color(0xFFA9C7A4)
    val Gold = Color(0xFFD9BC7A)
}

val InstrumentSerifFamily = FontFamily(
    Font(R.font.instrument_serif, FontWeight.Normal),
    Font(R.font.instrument_serif_italic, FontWeight.Normal, FontStyle.Italic),
)

val PoppinsFamily = FontFamily(
    Font(R.font.poppins_light, FontWeight.Light),
    Font(R.font.poppins_regular, FontWeight.Normal),
    Font(R.font.poppins_medium, FontWeight.Medium),
)

private val IchoScheme = darkColorScheme(
    primary = IchoColors.Sage,
    onPrimary = IchoColors.Ink,
    background = IchoColors.Ink,
    onBackground = IchoColors.Cream,
    surface = IchoColors.Card,
    onSurface = IchoColors.Cream,
)

@Composable
fun IchoTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = IchoScheme, content = content)
}
