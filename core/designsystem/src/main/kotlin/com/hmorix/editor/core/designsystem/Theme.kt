package com.hmorix.editor.core.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val HmorixDarkScheme = darkColorScheme(
    primary = HmorixColors.BroadcastRed,
    onPrimary = HmorixColors.TextPrimary,
    secondary = HmorixColors.BroadcastBlue,
    onSecondary = HmorixColors.TextPrimary,
    tertiary = HmorixColors.BroadcastTeal,
    background = HmorixColors.Background,
    onBackground = HmorixColors.TextPrimary,
    surface = HmorixColors.Surface,
    onSurface = HmorixColors.TextPrimary,
    surfaceVariant = HmorixColors.SurfaceElevated,
    onSurfaceVariant = HmorixColors.TextSecondary,
    outline = HmorixColors.Border,
)

private val HmorixTypography = Typography(
    headlineSmall = TextStyle(
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.2).sp,
        color = HmorixColors.TextPrimary,
    ),
    titleMedium = TextStyle(
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        color = HmorixColors.TextPrimary,
    ),
    titleSmall = TextStyle(
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = HmorixColors.TextSecondary,
    ),
    bodyMedium = TextStyle(
        fontSize = 13.sp,
        fontWeight = FontWeight.Normal,
        color = HmorixColors.TextPrimary,
    ),
    labelMedium = TextStyle(
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        color = HmorixColors.TextSecondary,
    ),
)

@Composable
fun HmorixTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = HmorixDarkScheme,
        typography = HmorixTypography,
        content = content,
    )
}
