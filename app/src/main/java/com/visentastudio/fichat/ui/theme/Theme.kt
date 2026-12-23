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
val SoftBorderDark = Color(0xFF2A3A54)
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
    onSurfaceVariant = Color(0xFFA8B6C8),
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

private val AmoledPureColors = darkColorScheme(
    primary = Color(0xFF60A5FA),
    onPrimary = Color(0xFF000000),
    primaryContainer = Color(0xFF141418),
    onPrimaryContainer = Color(0xFFE2E8F0),
    secondary = MeshEmerald,
    onSecondary = Color(0xFF000000),
    tertiary = MeshAmber,
    onTertiary = Color(0xFF000000),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF5F5F7),
    surface = Color(0xFF0C0C0E),
    onSurface = Color(0xFFF5F5F7),
    surfaceVariant = Color(0xFF18181B),
    onSurfaceVariant = Color(0xFFA1A1AA),
    outline = Color(0xFF27272A),
    error = Color(0xFFEF4444),
    onError = PureWhite
)

private val TacticalOliveColors = darkColorScheme(
    primary = Color(0xFFA3B18A),
    onPrimary = Color(0xFF0E140B),
    primaryContainer = Color(0xFF24301E),
    onPrimaryContainer = Color(0xFFE9F0E1),
    secondary = Color(0xFF8AB17D),
    onSecondary = Color(0xFF0E140B),
    tertiary = MeshAmber,
    onTertiary = Color(0xFF0E140B),
    background = Color(0xFF0C110A),
    onBackground = Color(0xFFEDF2E6),
    surface = Color(0xFF161E13),
    onSurface = Color(0xFFEDF2E6),
    surfaceVariant = Color(0xFF222D1D),
    onSurfaceVariant = Color(0xFFAFBFA1),
    outline = Color(0xFF33422C),
    error = Color(0xFFF87171),
    onError = Color(0xFF1A0A0A)
)

private val SlateNightColors = darkColorScheme(
    primary = Color(0xFF93C5FD),
    onPrimary = Color(0xFF0F172A),
    primaryContainer = Color(0xFF1E3A5F),
    onPrimaryContainer = Color(0xFFE0F2FE),
    secondary = Color(0xFF34D399),
    onSecondary = Color(0xFF0F172A),
    tertiary = Color(0xFFFBBF24),
    onTertiary = Color(0xFF0F172A),
    background = Color(0xFF0F172A),
    onBackground = Color(0xFFF8FAFC),
    surface = Color(0xFF1E293B),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF283548),
    onSurfaceVariant = Color(0xFFCBD5E1),
    outline = Color(0xFF3B4C66),
    error = Color(0xFFF87171),
    onError = PureWhite
)

@Composable
fun FiChatTheme(
    darkTheme: Boolean = false,
    themeVariant: String = "LIGHT",
    content: @Composable () -> Unit
) {
    val scheme = when (themeVariant) {
        "AMOLED" -> AmoledPureColors
        "TACTICAL_OLIVE" -> TacticalOliveColors
        "SLATE_NIGHT" -> SlateNightColors
        else -> if (darkTheme) AmoledDarkColors else LightColors
    }
    MaterialTheme(
        colorScheme = scheme,
        typography = FiChatTypography,
        content = content
    )
}
