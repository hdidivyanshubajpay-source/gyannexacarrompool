package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CarromColorScheme = darkColorScheme(
    primary = BrassGold,
    onPrimary = EspressoBg,
    primaryContainer = BrassDeep,
    onPrimaryContainer = IvoryCream,
    secondary = EmeraldBright,
    onSecondary = EspressoBg,
    secondaryContainer = EmeraldFelt,
    onSecondaryContainer = IvoryCream,
    tertiary = RubyQueen,
    onTertiary = IvoryCream,
    background = EspressoBg,
    onBackground = IvoryCream,
    surface = MahoganySurface,
    onSurface = IvoryCream,
    surfaceVariant = WalnutCard,
    onSurfaceVariant = ParchmentMuted,
    surfaceContainerLowest = EspressoBg,
    surfaceContainerLow = MahoganySurface,
    surfaceContainer = WalnutCard,
    surfaceContainerHigh = WalnutCardElevated,
    outline = CharcoalOutline,
    outlineVariant = BoardBorderMid,
    error = FoulRed,
    onError = IvoryCream,
)

private val CarromShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun GyanNexaCarromTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = CarromColorScheme,
        typography = Typography,
        shapes = CarromShapes,
        content = content,
    )
}
