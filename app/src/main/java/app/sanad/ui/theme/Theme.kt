package app.sanad.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Restrained, warm palette: paper, ink, one calm green.
val Ink = Color(0xFF16181A)
val InkSecondary = Color(0xFF6E7178)
val Paper = Color(0xFFFAF9F6)
val CardSurface = Color(0xFFFFFFFF)
val Sage = Color(0xFF2F6B57)
val SageTint = Color(0xFFE7F0EB)
val Hairline = Color(0xFFE7E3DB)
val Clay = Color(0xFFB4744A)

val NightPaper = Color(0xFF111312)
val NightSurface = Color(0xFF1B1E1D)
val NightInk = Color(0xFFF2F3F1)
val NightInkSecondary = Color(0xFFA0A5A1)
val NightSage = Color(0xFF8FC7B2)
val NightSageTint = Color(0xFF1F2A26)
val NightHairline = Color(0xFF2C302E)

private val LightColors = lightColorScheme(
    primary = Sage,
    onPrimary = Color.White,
    primaryContainer = SageTint,
    onPrimaryContainer = Sage,
    secondary = Clay,
    onSecondary = Color.White,
    background = Paper,
    onBackground = Ink,
    surface = CardSurface,
    onSurface = Ink,
    surfaceVariant = SageTint,
    onSurfaceVariant = InkSecondary,
    outline = Hairline,
    outlineVariant = Hairline,
)

private val DarkColors = darkColorScheme(
    primary = NightSage,
    onPrimary = Color(0xFF0B1A14),
    primaryContainer = NightSageTint,
    onPrimaryContainer = NightSage,
    secondary = Color(0xFFD6A184),
    onSecondary = Color(0xFF2A1509),
    background = NightPaper,
    onBackground = NightInk,
    surface = NightSurface,
    onSurface = NightInk,
    surfaceVariant = NightSageTint,
    onSurfaceVariant = NightInkSecondary,
    outline = NightHairline,
    outlineVariant = NightHairline,
)

/**
 * Type scale with generous sizing and tight leading, in the spirit of
 * iOS large titles. Letter spacing is left at zero: tracking breaks the
 * joined letters of Arabic script.
 */
val SanadTypography = Typography(
    displaySmall = TextStyle(
        fontSize = 34.sp,
        lineHeight = 42.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    headlineSmall = TextStyle(
        fontSize = 22.sp,
        lineHeight = 30.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    titleMedium = TextStyle(
        fontSize = 17.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    bodyLarge = TextStyle(
        fontSize = 17.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.Normal,
    ),
    bodyMedium = TextStyle(
        fontSize = 15.sp,
        lineHeight = 23.sp,
        fontWeight = FontWeight.Normal,
    ),
    labelLarge = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    labelSmall = TextStyle(
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Medium,
    ),
)

@Composable
fun SanadTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = SanadTypography,
        content = content,
    )
}
