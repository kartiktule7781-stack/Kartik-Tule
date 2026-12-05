package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val TuleDarkColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = Color(0xFF041029),
    primaryContainer = Color(0xFF1D356B),
    onPrimaryContainer = IceWhite,
    secondary = LuminousViolet,
    onSecondary = Color(0xFF150930),
    secondaryContainer = Color(0xFF2D1E5F),
    onSecondaryContainer = SoftLavender,
    tertiary = PhysicsCyan,
    onTertiary = Color(0xFF02202E),
    background = VoidNavy,
    onBackground = IceWhite,
    surface = MidnightNavy,
    onSurface = IceWhite,
    surfaceVariant = ElevatedSlate,
    onSurfaceVariant = PeriwinkleMuted,
    outline = CardBorder,
    outlineVariant = Color(0xFF1F2A4D),
    error = ErrorCoral,
    onError = Color.White
)

private val TuleLightColorScheme = lightColorScheme(
    primary = DeepCobalt,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF0F2557),
    secondary = LuminousViolet,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDE9FE),
    onSecondaryContainer = Color(0xFF2E1065),
    background = Color(0xFFF4F7FF),
    onBackground = Color(0xFF0F172A),
    surface = Color.White,
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE8EEFC),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFCBD5E1),
    error = ErrorCoral,
    onError = Color.White
)

val TuleShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun TuleStudyTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) TuleDarkColorScheme else TuleLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = TuleShapes,
        content = content
    )
}
