package io.github.yungmegafone.opensophia.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Phosphor / tactical palette — always dark.
val BgBlack = Color(0xFF070A07)
val Surface = Color(0xFF11160F)
val SurfaceHi = Color(0xFF1A2117)
val PhosphorGreen = Color(0xFF5BF870)
val Amber = Color(0xFFFFB000)
val AlertRed = Color(0xFFFF4D4D)
val TextPrimary = Color(0xFFD6F5D6)
val TextMuted = Color(0xFF6E7D6A)

// Category accents
val CatInfrastructure = Color(0xFF4DB6FF)
val CatVehicle = Color(0xFFFFB000)
val CatSurveillance = Color(0xFFFF4D4D)
val CatDrone = Color(0xFFC77DFF)
val CatFleet = Color(0xFF5BF870)
val CatAudio = Color(0xFF8AD1FF)
val CatConsumer = Color(0xFF9AA79A)
val CatUnknown = Color(0xFF6E7D6A)

private val DarkColors = darkColorScheme(
    primary = PhosphorGreen,
    onPrimary = BgBlack,
    secondary = Amber,
    onSecondary = BgBlack,
    background = BgBlack,
    onBackground = TextPrimary,
    surface = Surface,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceHi,
    onSurfaceVariant = TextMuted,
    error = AlertRed,
    onError = BgBlack
)

private val SophiaType = Typography(
    titleLarge = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        letterSpacing = 2.sp
    ),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 15.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 13.sp),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        letterSpacing = 1.sp
    )
)

@Composable
fun OpenSophiaTheme(
    @Suppress("UNUSED_PARAMETER") darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    // Intentionally always dark — the tactical look depends on it.
    MaterialTheme(colorScheme = DarkColors, typography = SophiaType, content = content)
}
