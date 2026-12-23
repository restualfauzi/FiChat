package com.visentastudio.fichat.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

// Dynamic Theme Colors (adapts automatically to Light and Dark mode)
val FiBackground: Color
    @Composable get() = MaterialTheme.colorScheme.background

val FiSurface: Color
    @Composable get() = MaterialTheme.colorScheme.surface

val FiPrimary: Color
    @Composable get() = MaterialTheme.colorScheme.onBackground

val FiSecondaryText: Color
    @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant

val FiBorder: Color
    @Composable get() = MaterialTheme.colorScheme.outline

val FiChatBubbleOther: Color
    @Composable get() = MaterialTheme.colorScheme.surfaceVariant

val FiChatBubbleSelf: Color
    @Composable get() = if (MaterialTheme.colorScheme.background.luminance() < 0.5f) {
        Color(0xFF2C2C2E)
    } else {
        Color(0xFF1C1C1E)
    }

val FiSurfaceVariant: Color
    @Composable get() = MaterialTheme.colorScheme.surfaceVariant

// High-Contrast Button Colors (Black/White inverted based on theme)
val FiButtonContainer: Color
    @Composable get() = MaterialTheme.colorScheme.onBackground

val FiButtonContent: Color
    @Composable get() = MaterialTheme.colorScheme.background

val FiMeshConnected = Color(0xFF34C759)
val FiOffline = Color(0xFF8E8E93)
val FiError = Color(0xFFFF3B30)
val FiTextOnPrimary = Color(0xFFFFFFFF)

// Dedicated iOS System Colors (Monochrome Gray & White Palette)
val IosSystemBlue: Color
    @Composable get() = if (MaterialTheme.colorScheme.background.luminance() < 0.5f) {
        Color(0xFF0A84FF)
    } else {
        Color(0xFF18181B)
    }

val IosSystemRed = Color(0xFFFF3B30)
val IosSystemGreen = Color(0xFF34C759)

val IosSystemGroupedBg: Color
    @Composable get() = MaterialTheme.colorScheme.background

val IosCardBackground: Color
    @Composable get() = MaterialTheme.colorScheme.surface

val IosHairlineBorder: Color
    @Composable get() = MaterialTheme.colorScheme.outline
