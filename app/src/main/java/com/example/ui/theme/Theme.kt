package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import com.example.model.ThemeMode

private val LightColorScheme = lightColorScheme(
    primary = VermilionPrimary,
    onPrimary = OnVermilion,
    primaryContainer = VermilionContainer,
    onPrimaryContainer = OnVermilionContainer,
    secondary = PeacockSecondary,
    onSecondary = OnPeacock,
    secondaryContainer = PeacockContainer,
    onSecondaryContainer = OnPeacockContainer,
    tertiary = SaffronTertiary,
    onTertiary = OnSaffron,
    tertiaryContainer = SaffronContainer,
    onTertiaryContainer = OnSaffronContainer,
    background = PaperIvoryBg,
    onBackground = InkCharcoal,
    surface = CardParchment,
    onSurface = InkCharcoal,
    surfaceVariant = SurfaceWarmVariant,
    onSurfaceVariant = MutedInk,
    outline = WarmOutline,
    outlineVariant = SubtleOutline
)

private val DarkColorScheme = darkColorScheme(
    primary = CoralPrimaryDark,
    onPrimary = OnCoralDark,
    primaryContainer = CoralContainerDark,
    onPrimaryContainer = OnCoralContainerDark,
    secondary = AquaSecondaryDark,
    onSecondary = OnAquaDark,
    secondaryContainer = AquaContainerDark,
    onSecondaryContainer = OnAquaContainerDark,
    tertiary = AmberTertiaryDark,
    onTertiary = OnAmberDark,
    tertiaryContainer = AmberContainerDark,
    onTertiaryContainer = OnAmberContainerDark,
    background = ObsidianBg,
    onBackground = PaperLightInk,
    surface = ObsidianSurface,
    onSurface = PaperLightInk,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = MutedLightInk,
    outline = ObsidianOutline,
    outlineVariant = ObsidianSubtleOutline
)

@Composable
fun PdfKrushnaTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val scheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = scheme,
        typography = Typography,
        content = content
    )
}
