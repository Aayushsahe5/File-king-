package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val FireEsportsColorScheme = darkColorScheme(
    primary = CrimsonPrimary,
    onPrimary = OnCrimson,
    primaryContainer = DeepCrimsonContainer,
    onPrimaryContainer = IvoryText,
    secondary = TournamentGold,
    onSecondary = OnGold,
    secondaryContainer = DeepGoldContainer,
    onSecondaryContainer = BrightAmber,
    tertiary = EmberGlow,
    onTertiary = OnCrimson,
    background = ObsidianBg,
    onBackground = IvoryText,
    surface = EmberCharcoal,
    onSurface = IvoryText,
    surfaceVariant = ForgedSlate,
    onSurfaceVariant = MutedAsh,
    surfaceContainerHigh = ElevatedEmber,
    outline = BorderCrimson,
    outlineVariant = BorderGold,
    error = ErrorScarlet,
    onError = OnCrimson,
)

private val FireEsportsShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun GameHubTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FireEsportsColorScheme,
        typography = AppTypography,
        shapes = FireEsportsShapes,
        content = content,
    )
}
