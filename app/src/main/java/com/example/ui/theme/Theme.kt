package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val PlannerLightColorScheme = lightColorScheme(
    primary = WarmPrimary,
    onPrimary = Color.White,
    primaryContainer = WarmNavPill,
    onPrimaryContainer = WarmPrimaryDark,
    secondary = StatusSuccess,
    onSecondary = Color.White,
    secondaryContainer = StatusSuccessBg,
    onSecondaryContainer = StatusSuccessText,
    tertiary = StatusWarning,
    onTertiary = Color.White,
    tertiaryContainer = StatusWarningBg,
    onTertiaryContainer = StatusWarningText,
    background = WarmBg,
    onBackground = WarmText,
    surface = WarmCard,
    onSurface = WarmText,
    surfaceVariant = WarmNavBg,
    onSurfaceVariant = WarmMuted,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = WarmBg,
    surfaceContainer = WarmNavBg,
    surfaceContainerHigh = WarmNavPill,
    outline = WarmBorder,
    outlineVariant = WarmBorder,
    error = StatusDanger,
    onError = Color.White,
    errorContainer = StatusDangerBg,
    onErrorContainer = StatusDangerText
)

val TimeTrackerShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(11.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun TimeTrackerTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = PlannerLightColorScheme,
        typography = TimeTrackerTypography,
        shapes = TimeTrackerShapes,
        content = content
    )
}
