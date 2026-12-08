package com.visentastudio.fichat.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val NavyDark = Color(0xFF081326)
val NavySurface = Color(0xFF101D35)
val AmoledBlack = Color(0xFF05080F)
val SlateGray = Color(0xFF68768D)
val IceBackground = Color(0xFFF6F8FB)
val PureWhite = Color(0xFFFFFFFF)
val SoftBorderLight = Color(0xFFE2E8F0)
val SoftBorderDark = Color(0xFF1E2D47)
val MeshEmerald = Color(0xFF10B981)
val MeshCobalt = Color(0xFF2563EB)
val MeshAmber = Color(0xFFF59E0B)
val SosCrimson = Color(0xFFDC2626)

private val LightColors = lightColorScheme(
    primary = NavyDark,
    onPrimary = PureWhite,
    primaryContainer = Color(0xFFE0ECFF),
    onPrimaryContainer = NavyDark,
    secondary = MeshCobalt,
    onSecondary = PureWhite,
    tertiary = MeshEmerald,
    onTertiary = PureWhite,
    background = IceBackground,
    onBackground = NavyDark,
    surface = PureWhite,
    onSurface = NavyDark,
    surfaceVariant = Color(0xFFEDF2F7),
    onSurfaceVariant = SlateGray,
    outline = SoftBorderLight,
    error = SosCrimson,
    onError = PureWhite
)

private val AmoledDarkColors = darkColorScheme(
    primary = Color(0xFF60A5FA),
    onPrimary = NavyDark,
    primaryContainer = Color(0xFF162847),
    onPrimaryContainer = Color(0xFFDCEAFE),
    secondary = MeshEmerald,
    onSecondary = NavyDark,
    tertiary = MeshAmber,
    onTertiary = NavyDark,
    background = AmoledBlack,
    onBackground = Color(0xFFF1F5F9),
    surface = NavySurface,
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF17253D),
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = SoftBorderDark,
    error = Color(0xFFEF4444),
    onError = PureWhite
)

val FiChatTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

@Composable
fun FiChatTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) AmoledDarkColors else LightColors,
        typography = FiChatTypography,
        content = content
    )
}
