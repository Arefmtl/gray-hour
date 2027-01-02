package dev.arefmtl.grayhour.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * GrayHour v1 look: brutalist / minimal, monochrome on purpose.
 * White paper, black ink, hard offset shadows, square corners,
 * monospace numbers. No color anywhere — the app is about grayscale.
 */
object GrayHourColors {
    val Ink = Color(0xFF111111)
    val Paper = Color(0xFFFFFFFF)
    val Concrete = Color(0xFFF2F2F2)
    val Ash = Color(0xFF6B6B6B)
    val Hairline = Color(0xFFD9D9D9)
}

private val GrayHourColorScheme = lightColorScheme(
    primary = GrayHourColors.Ink,
    onPrimary = GrayHourColors.Paper,
    secondary = GrayHourColors.Ash,
    onSecondary = GrayHourColors.Paper,
    background = GrayHourColors.Paper,
    onBackground = GrayHourColors.Ink,
    surface = GrayHourColors.Paper,
    onSurface = GrayHourColors.Ink,
    surfaceVariant = GrayHourColors.Concrete,
    onSurfaceVariant = GrayHourColors.Ink,
    outline = GrayHourColors.Ink,
    error = GrayHourColors.Ink,
    onError = GrayHourColors.Paper
)

private val GrayHourTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 56.sp,
        lineHeight = 56.sp,
        color = GrayHourColors.Ink
    ),
    displayMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 36.sp,
        lineHeight = 38.sp,
        color = GrayHourColors.Ink
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Black,
        fontSize = 22.sp,
        lineHeight = 26.sp,
        color = GrayHourColors.Ink
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 22.sp,
        color = GrayHourColors.Ink
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 20.sp,
        color = GrayHourColors.Ink
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 23.sp,
        color = GrayHourColors.Ink
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = GrayHourColors.Ink
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        letterSpacing = 1.sp,
        color = GrayHourColors.Ink
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        letterSpacing = 1.sp,
        color = GrayHourColors.Ink
    )
)

@Composable
fun GrayHourTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = GrayHourColorScheme,
        typography = GrayHourTypography,
        content = content
    )
}

/** A card with a 2dp black border and a hard offset black shadow. */
@Composable
fun BrutalCard(
    modifier: Modifier = Modifier,
    shadowOffset: Dp = 4.dp,
    content: @Composable () -> Unit
) {
    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(shadowOffset, shadowOffset)
                .background(GrayHourColors.Ink)
        )
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = GrayHourColors.Paper,
            border = BorderStroke(2.dp, GrayHourColors.Ink),
            shape = RectangleShape
        ) {
            Box(modifier = Modifier.padding(16.dp)) { content() }
        }
    }
}

/** A square black button with a hard shadow. */
@Composable
fun BrutalButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    inverted: Boolean = false
) {
    val bg = if (inverted) GrayHourColors.Paper else GrayHourColors.Ink
    val fg = if (inverted) GrayHourColors.Ink else GrayHourColors.Paper
    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(3.dp, 3.dp)
                .background(GrayHourColors.Ink)
        )
        Button(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier.fillMaxSize(),
            shape = RectangleShape,
            border = BorderStroke(2.dp, GrayHourColors.Ink),
            contentPadding = PaddingValues(0.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = bg,
                contentColor = fg,
                disabledContainerColor = GrayHourColors.Hairline,
                disabledContentColor = GrayHourColors.Ash
            )
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) fg else GrayHourColors.Ash
            )
        }
    }
}

/** Brutalist progress bar: black fill on a concrete track, 2dp border. */
@Composable
fun BrutalProgress(
    fraction: Float,
    modifier: Modifier = Modifier
) {
    val clamped = fraction.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .background(GrayHourColors.Concrete)
            .border(2.dp, GrayHourColors.Ink)
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(clamped)
                .background(GrayHourColors.Ink)
        )
    }
}
