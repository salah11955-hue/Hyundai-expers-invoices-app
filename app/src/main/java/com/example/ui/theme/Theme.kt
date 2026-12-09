package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val WorkshopLightColorScheme = lightColorScheme(
    primary = WorkshopNavy,
    onPrimary = Color.White,
    primaryContainer = WorkshopCyanSoft,
    onPrimaryContainer = WorkshopNavyDeep,
    secondary = WorkshopCyan,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = WorkshopNavy,
    tertiary = WorkshopNavyLight,
    onTertiary = Color.White,
    background = SilverSurface,
    onBackground = WorkshopNavyDeep,
    surface = SilverCard,
    onSurface = WorkshopNavyDeep,
    surfaceVariant = SilverVariant,
    onSurfaceVariant = Color(0xFF475569),
    outline = SilverOutline,
    outlineVariant = Color(0xFFE2E8F0),
    error = StatusUnpaid,
    onError = Color.White,
    errorContainer = StatusUnpaidContainer,
    onErrorContainer = Color(0xFF7F1D1D)
)

private val WorkshopDarkColorScheme = darkColorScheme(
    primary = WorkshopCyanGlow,
    onPrimary = WorkshopNavyDeep,
    primaryContainer = WorkshopNavyLight,
    onPrimaryContainer = Color(0xFFE0F2FE),
    secondary = WorkshopCyan,
    onSecondary = WorkshopNavyDeep,
    secondaryContainer = Color(0xFF0A3656),
    onSecondaryContainer = Color(0xFFBAE6FD),
    tertiary = Color(0xFF7DD3FC),
    onTertiary = WorkshopNavyDeep,
    background = DarkSurface,
    onBackground = Color(0xFFF1F5F9),
    surface = DarkCard,
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = DarkVariant,
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF284664),
    outlineVariant = Color(0xFF1A3249),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2)
)

val WorkshopShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun WorkshopTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) WorkshopDarkColorScheme else WorkshopLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = WorkshopShapes,
        content = content
    )
}
