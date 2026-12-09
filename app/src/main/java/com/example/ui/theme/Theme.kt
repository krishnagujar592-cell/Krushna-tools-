package com.example.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.core.view.WindowCompat
import com.example.model.AppLanguage
import com.example.model.AppearanceConfig
import com.example.model.StudioThemePreset

@Immutable
data class LuxuryGlassTokens(
    val isDark: Boolean,
    val glassFillTop: Color,
    val glassFillBottom: Color,
    val glassDockFill: Color,
    val rimTop: Color,
    val rimBottom: Color,
    val specularSheenTop: Color,
    val specularSheenMid: Color,
    val auraCrimson: Color,
    val auraTeal: Color,
    val auraGold: Color,
    val primaryGradient: Brush,
    val aiGradient: Brush,
    val dockIndicatorGradient: Brush,
    val dockActiveContentColor: Color,
    val fabContentColor: Color,
    val heroScrimGradient: Brush,
    val heroRimGradient: Brush,
    val heroHighlightTint: Color
)

// Flagship Default: Smoked Grey & Rich Chocolate Liquid Glass
private val MochaSlateLiquidTokens = LuxuryGlassTokens(
    isDark = true,
    glassFillTop = Color(0xBA312C2B),
    glassFillBottom = Color(0x9E1C1919),
    glassDockFill = Color(0xCC211D1C),
    rimTop = Color(0x88F7E8DB),
    rimBottom = Color(0x45C88D5E),
    specularSheenTop = Color(0x36FFF6EE),
    specularSheenMid = Color(0x0DFFFFFF),
    auraCrimson = Color(0x528B5A3C), // Warm liquid chocolate aura
    auraTeal = Color(0x408E8A87),    // Smoked metallic grey liquid aura
    auraGold = Color(0x42C88D5E),    // Caramel mocha shimmer aura
    primaryGradient = Brush.linearGradient(listOf(Color(0xFFD49A6A), Color(0xFF8C5633))),
    aiGradient = Brush.linearGradient(listOf(Color(0xFF4A2E1B), Color(0xFF7B5035), Color(0xFFC88D5E))),
    dockIndicatorGradient = Brush.linearGradient(listOf(Color(0xFFD49A6A), Color(0xFF9C623B))),
    dockActiveContentColor = Color(0xFF1A0E06),
    fabContentColor = Color(0xFF1A0E06),
    heroScrimGradient = Brush.linearGradient(listOf(Color(0xF0151313), Color(0xD9271F1D), Color(0xA64B2F1D))),
    heroRimGradient = Brush.linearGradient(listOf(Color(0x99F5E3D3), Color(0x36FFFFFF), Color(0x80C88D5E))),
    heroHighlightTint = Color(0xFFE5BA92)
)

// Daytime Sister Theme: Pearl Grey & Espresso Cocoa Liquid Glass
private val SilkCocoaLightTokens = LuxuryGlassTokens(
    isDark = false,
    glassFillTop = Color(0xD9FFFFFF),
    glassFillBottom = Color(0xBAE5E0DC),
    glassDockFill = Color(0xE0F4F1EE),
    rimTop = Color(0xFFFFFFFF),
    rimBottom = Color(0x596B442A),
    specularSheenTop = Color(0x7AFFFFFF),
    specularSheenMid = Color(0x1EFFFFFF),
    auraCrimson = Color(0x307C4D30), // Soft cocoa latte liquid mist
    auraTeal = Color(0x388A8480),    // Architectural dove grey liquid mist
    auraGold = Color(0x2BB8845B),    // Warm caramel highlight
    primaryGradient = Brush.linearGradient(listOf(Color(0xFF6B4226), Color(0xFF3E2414))),
    aiGradient = Brush.linearGradient(listOf(Color(0xFF332D2B), Color(0xFF5D3A24), Color(0xFF9C6644))),
    dockIndicatorGradient = Brush.linearGradient(listOf(Color(0xFF6B4226), Color(0xFF4B2B17))),
    dockActiveContentColor = Color.White,
    fabContentColor = Color.White,
    heroScrimGradient = Brush.linearGradient(listOf(Color(0xEC211B18), Color(0xD63E291D), Color(0xA66B4226))),
    heroRimGradient = Brush.linearGradient(listOf(Color(0xB3FFFFFF), Color(0x44FFFFFF), Color(0x809C6644))),
    heroHighlightTint = Color(0xFFE7C5A8)
)

// iPhone Natural Titanium Liquid Glass
private val IphoneNaturalTitaniumTokens = LuxuryGlassTokens(
    isDark = true,
    glassFillTop = Color(0xBD2B2B2E),
    glassFillBottom = Color(0xA619191B),
    glassDockFill = Color(0xD41C1C1E),
    rimTop = Color(0x94FFFFFF),
    rimBottom = Color(0x400A84FF),
    specularSheenTop = Color(0x3DFFFFFF),
    specularSheenMid = Color(0x10FFFFFF),
    auraCrimson = Color(0x360A84FF),
    auraTeal = Color(0x389A9A9E),
    auraGold = Color(0x2C64D2FF),
    primaryGradient = Brush.linearGradient(listOf(Color(0xFF0A84FF), Color(0xFF0066CC))),
    aiGradient = Brush.linearGradient(listOf(Color(0xFF1C1C1E), Color(0xFF0A84FF), Color(0xFF64D2FF))),
    dockIndicatorGradient = Brush.linearGradient(listOf(Color(0xFF0A84FF), Color(0xFF0066D6))),
    dockActiveContentColor = Color.White,
    fabContentColor = Color.White,
    heroScrimGradient = Brush.linearGradient(listOf(Color(0xF0121214), Color(0xD91E222B), Color(0xA60A4B8F))),
    heroRimGradient = Brush.linearGradient(listOf(Color(0xA6FFFFFF), Color(0x33FFFFFF), Color(0x800A84FF))),
    heroHighlightTint = Color(0xFF64D2FF)
)

// iPhone Desert Titanium Liquid Glass
private val IphoneDesertTitaniumTokens = LuxuryGlassTokens(
    isDark = true,
    glassFillTop = Color(0xBD2C2620),
    glassFillBottom = Color(0xA61A1612),
    glassDockFill = Color(0xD41D1915),
    rimTop = Color(0x94FCEBD7),
    rimBottom = Color(0x48D9B896),
    specularSheenTop = Color(0x38FFF5EA),
    specularSheenMid = Color(0x0EFFFFFF),
    auraCrimson = Color(0x42B68E67),
    auraTeal = Color(0x368C7D70),
    auraGold = Color(0x3CD9B896),
    primaryGradient = Brush.linearGradient(listOf(Color(0xFFE0C2A2), Color(0xFFA6815D))),
    aiGradient = Brush.linearGradient(listOf(Color(0xFF2B2118), Color(0xFF8C6949), Color(0xFFD9B896))),
    dockIndicatorGradient = Brush.linearGradient(listOf(Color(0xFFD9B896), Color(0xFFA9835E))),
    dockActiveContentColor = Color(0xFF1C1208),
    fabContentColor = Color(0xFF1C1208),
    heroScrimGradient = Brush.linearGradient(listOf(Color(0xF014110E), Color(0xD9292119), Color(0xA65C432C))),
    heroRimGradient = Brush.linearGradient(listOf(Color(0xA6FCEBD7), Color(0x33FFFFFF), Color(0x80D9B896))),
    heroHighlightTint = Color(0xFFE8D3BC)
)

// iPhone iOS 26 Frost Light Liquid Glass
private val IphoneFrostLightTokens = LuxuryGlassTokens(
    isDark = false,
    glassFillTop = Color(0xE8FFFFFF),
    glassFillBottom = Color(0xCCF2F2F7),
    glassDockFill = Color(0xEBFFFFFF),
    rimTop = Color(0xFFFFFFFF),
    rimBottom = Color(0x42007AFF),
    specularSheenTop = Color(0x8AFFFFFF),
    specularSheenMid = Color(0x26FFFFFF),
    auraCrimson = Color(0x24007AFF),
    auraTeal = Color(0x225856D6),
    auraGold = Color(0x2030B0C7),
    primaryGradient = Brush.linearGradient(listOf(Color(0xFF007AFF), Color(0xFF005EC4))),
    aiGradient = Brush.linearGradient(listOf(Color(0xFF1C1C1E), Color(0xFF007AFF), Color(0xFF5856D6))),
    dockIndicatorGradient = Brush.linearGradient(listOf(Color(0xFF007AFF), Color(0xFF3395FF))),
    dockActiveContentColor = Color.White,
    fabContentColor = Color.White,
    heroScrimGradient = Brush.linearGradient(listOf(Color(0xED121520), Color(0xD61A2B4C), Color(0xA6007AFF))),
    heroRimGradient = Brush.linearGradient(listOf(Color(0xCCFFFFFF), Color(0x4DFFFFFF), Color(0x80007AFF))),
    heroHighlightTint = Color(0xFF7EC2FF)
)

// iPhone OLED Pitch Black Liquid Glass
private val IphoneOledBlackTokens = LuxuryGlassTokens(
    isDark = true,
    glassFillTop = Color(0xBA1E1E22),
    glassFillBottom = Color(0xA60E0E10),
    glassDockFill = Color(0xE0111114),
    rimTop = Color(0x80FFFFFF),
    rimBottom = Color(0x450A84FF),
    specularSheenTop = Color(0x30FFFFFF),
    specularSheenMid = Color(0x0AFFFFFF),
    auraCrimson = Color(0x2B0A84FF),
    auraTeal = Color(0x265E5CE6),
    auraGold = Color(0x2064D2FF),
    primaryGradient = Brush.linearGradient(listOf(Color(0xFF0A84FF), Color(0xFF5E5CE6))),
    aiGradient = Brush.linearGradient(listOf(Color(0xFF0A0A0C), Color(0xFF0A84FF), Color(0xFF5E5CE6))),
    dockIndicatorGradient = Brush.linearGradient(listOf(Color(0xFF0A84FF), Color(0xFF428BFF))),
    dockActiveContentColor = Color.White,
    fabContentColor = Color.White,
    heroScrimGradient = Brush.linearGradient(listOf(Color(0xF5000000), Color(0xDE0E1424), Color(0xA60A4999))),
    heroRimGradient = Brush.linearGradient(listOf(Color(0x99FFFFFF), Color(0x2EFFFFFF), Color(0x800A84FF))),
    heroHighlightTint = Color(0xFF64D2FF)
)

private val RoyalMidnightGoldTokens = LuxuryGlassTokens(
    isDark = true,
    glassFillTop = Color(0xBD151E3B),
    glassFillBottom = Color(0x9E0C1226),
    glassDockFill = Color(0xD90B1022),
    rimTop = Color(0x66F5B942),
    rimBottom = Color(0x2822D3EE),
    specularSheenTop = Color(0x2EFFFFFF),
    specularSheenMid = Color(0x0AFFFFFF),
    auraCrimson = Color(0x47F5B942),
    auraTeal = Color(0x4222D3EE),
    auraGold = Color(0x3D6366F1),
    primaryGradient = Brush.linearGradient(listOf(Color(0xFFF5B942), Color(0xFFE58A1E))),
    aiGradient = Brush.linearGradient(listOf(Color(0xFF0EA5E9), Color(0xFF6366F1), Color(0xFFF5B942))),
    dockIndicatorGradient = Brush.linearGradient(listOf(Color(0xFFF5B942), Color(0xFFD98A1B))),
    dockActiveContentColor = Color(0xFF1A1100),
    fabContentColor = Color(0xFF1A1100),
    heroScrimGradient = Brush.linearGradient(listOf(Color(0xF2060B1E), Color(0xD9101B3E), Color(0xA6291D04))),
    heroRimGradient = Brush.linearGradient(listOf(Color(0x99F5B942), Color(0x33FFFFFF), Color(0x8022D3EE))),
    heroHighlightTint = Color(0xFFF5B942)
)

private val EmeraldAuroraTokens = LuxuryGlassTokens(
    isDark = true,
    glassFillTop = Color(0xBD0F2925),
    glassFillBottom = Color(0x9E071816),
    glassDockFill = Color(0xD9061715),
    rimTop = Color(0x6610E3A2),
    rimBottom = Color(0x2838BDF8),
    specularSheenTop = Color(0x2EFFFFFF),
    specularSheenMid = Color(0x0AFFFFFF),
    auraCrimson = Color(0x4510E3A2),
    auraTeal = Color(0x4038BDF8),
    auraGold = Color(0x30FBBF24),
    primaryGradient = Brush.linearGradient(listOf(Color(0xFF10E3A2), Color(0xFF059669))),
    aiGradient = Brush.linearGradient(listOf(Color(0xFF059669), Color(0xFF0284C7), Color(0xFF10E3A2))),
    dockIndicatorGradient = Brush.linearGradient(listOf(Color(0xFF10E3A2), Color(0xFF0D9488))),
    dockActiveContentColor = Color(0xFF002418),
    fabContentColor = Color(0xFF002418),
    heroScrimGradient = Brush.linearGradient(listOf(Color(0xF2031210), Color(0xD90A2B26), Color(0x99064E54))),
    heroRimGradient = Brush.linearGradient(listOf(Color(0x9910E3A2), Color(0x33FFFFFF), Color(0x8038BDF8))),
    heroHighlightTint = Color(0xFF5EEAD4)
)

private val VelvetRoseTokens = LuxuryGlassTokens(
    isDark = true,
    glassFillTop = Color(0xBD23133B),
    glassFillBottom = Color(0x9E130A24),
    glassDockFill = Color(0xD9120921),
    rimTop = Color(0x66FB5B78),
    rimBottom = Color(0x2DC084FC),
    specularSheenTop = Color(0x2EFFFFFF),
    specularSheenMid = Color(0x0AFFFFFF),
    auraCrimson = Color(0x4DFB5B78),
    auraTeal = Color(0x42A855F7),
    auraGold = Color(0x36FDBA74),
    primaryGradient = Brush.linearGradient(listOf(Color(0xFFFB5B78), Color(0xFFA855F7))),
    aiGradient = Brush.linearGradient(listOf(Color(0xFF9333EA), Color(0xFFEC4899), Color(0xFFF97316))),
    dockIndicatorGradient = Brush.linearGradient(listOf(Color(0xFFFB5B78), Color(0xFFC026D3))),
    dockActiveContentColor = Color.White,
    fabContentColor = Color.White,
    heroScrimGradient = Brush.linearGradient(listOf(Color(0xF212061E), Color(0xD92A0F3D), Color(0x996B1028))),
    heroRimGradient = Brush.linearGradient(listOf(Color(0x99FB5B78), Color(0x33FFFFFF), Color(0x80C084FC))),
    heroHighlightTint = Color(0xFFFDBA74)
)

private val OceanCrystalLightTokens = LuxuryGlassTokens(
    isDark = false,
    glassFillTop = Color(0xDBFFFFFF),
    glassFillBottom = Color(0xB8EBF3FD),
    glassDockFill = Color(0xE6FFFFFF),
    rimTop = Color(0xFFFFFFFF),
    rimBottom = Color(0x521D4ED8),
    specularSheenTop = Color(0x70FFFFFF),
    specularSheenMid = Color(0x1CFFFFFF),
    auraCrimson = Color(0x2B1D4ED8),
    auraTeal = Color(0x290891B2),
    auraGold = Color(0x2438BDF8),
    primaryGradient = Brush.linearGradient(listOf(Color(0xFF1D4ED8), Color(0xFF0891B2))),
    aiGradient = Brush.linearGradient(listOf(Color(0xFF0F172A), Color(0xFF1D4ED8), Color(0xFF06B6D4))),
    dockIndicatorGradient = Brush.linearGradient(listOf(Color(0xFF1D4ED8), Color(0xFF0EA5E9))),
    dockActiveContentColor = Color.White,
    fabContentColor = Color.White,
    heroScrimGradient = Brush.linearGradient(listOf(Color(0xF00B1B3D), Color(0xD912326B), Color(0xA60891B2))),
    heroRimGradient = Brush.linearGradient(listOf(Color(0x9938BDF8), Color(0x66FFFFFF), Color(0x801D4ED8))),
    heroHighlightTint = Color(0xFF7DD3FC)
)

private val IvoryRoyalLightTokens = LuxuryGlassTokens(
    isDark = false,
    glassFillTop = Color(0xDBFFFFFF),
    glassFillBottom = Color(0xB8FAF5EE),
    glassDockFill = Color(0xE6FFFFFF),
    rimTop = Color(0xFFFFFFFF),
    rimBottom = Color(0x4AC9B9A6),
    specularSheenTop = Color(0x70FFFFFF),
    specularSheenMid = Color(0x1CFFFFFF),
    auraCrimson = Color(0x28E0463E),
    auraTeal = Color(0x260E8B96),
    auraGold = Color(0x29E69B3A),
    primaryGradient = Brush.linearGradient(listOf(Color(0xFFC9312B), Color(0xFFE65B43))),
    aiGradient = Brush.linearGradient(listOf(Color(0xFF141824), Color(0xFF0E6B74), Color(0xFFC9312B))),
    dockIndicatorGradient = Brush.linearGradient(listOf(Color(0xFFC9312B), Color(0xFFE05246))),
    dockActiveContentColor = Color.White,
    fabContentColor = Color.White,
    heroScrimGradient = Brush.linearGradient(listOf(Color(0xEE10131C), Color(0xCF141B29), Color(0x990E6B74))),
    heroRimGradient = Brush.linearGradient(listOf(Color(0x70FFFFFF), Color(0x20FFFFFF), Color(0x6647D7E3))),
    heroHighlightTint = Color(0xFFFFD580)
)

val LocalGlassTokens = staticCompositionLocalOf { MochaSlateLiquidTokens }
val LocalThemePreset = staticCompositionLocalOf { StudioThemePreset.MOCHA_SLATE_LIQUID }
val LocalAppearanceConfig = staticCompositionLocalOf { AppearanceConfig() }

private val MochaSlateLiquidScheme = darkColorScheme(
    primary = ChocolatePrimary,
    onPrimary = OnChocolatePrimary,
    primaryContainer = ChocolateContainer,
    onPrimaryContainer = OnChocolateContainer,
    secondary = WarmGreySecondary,
    onSecondary = OnWarmGreySecondary,
    secondaryContainer = WarmGreyContainer,
    onSecondaryContainer = OnWarmGreyContainer,
    tertiary = CacaoLatteTertiary,
    onTertiary = OnCacaoLatte,
    tertiaryContainer = CacaoLatteContainer,
    onTertiaryContainer = OnCacaoLatteContainer,
    background = SmokedGreyBg,
    onBackground = SmokedLightInk,
    surface = SmokedGreySurface,
    onSurface = SmokedLightInk,
    surfaceVariant = SmokedGreyVariant,
    onSurfaceVariant = SmokedMutedInk,
    outline = SmokedOutline,
    outlineVariant = SmokedSubtleOutline
)

private val SilkCocoaLightScheme = lightColorScheme(
    primary = CocoaLightPrimary,
    onPrimary = OnCocoaLightPrimary,
    primaryContainer = CocoaLightContainer,
    onPrimaryContainer = OnCocoaLightContainer,
    secondary = SlateGreyLightSecondary,
    onSecondary = OnSlateGreyLightSecondary,
    secondaryContainer = SlateGreyLightContainer,
    onSecondaryContainer = OnSlateGreyLightContainer,
    tertiary = CaramelLightTertiary,
    onTertiary = OnCaramelLight,
    tertiaryContainer = CaramelLightContainer,
    onTertiaryContainer = OnCaramelLightContainer,
    background = PearlGreyBg,
    onBackground = PearlDarkInk,
    surface = PearlGreySurface,
    onSurface = PearlDarkInk,
    surfaceVariant = PearlGreyVariant,
    onSurfaceVariant = PearlMutedInk,
    outline = PearlOutline,
    outlineVariant = PearlSubtleOutline
)

private val IphoneNaturalTitaniumScheme = darkColorScheme(
    primary = TitaniumBluePrimary,
    onPrimary = OnTitaniumBlue,
    primaryContainer = TitaniumBlueContainer,
    onPrimaryContainer = OnTitaniumBlueContainer,
    secondary = NaturalTitaniumSecondary,
    onSecondary = OnNaturalTitanium,
    secondaryContainer = NaturalTitaniumContainer,
    onSecondaryContainer = OnNaturalTitaniumContainer,
    tertiary = TitaniumIndigoTertiary,
    onTertiary = OnTitaniumIndigo,
    tertiaryContainer = TitaniumIndigoContainer,
    onTertiaryContainer = OnTitaniumIndigoContainer,
    background = NaturalTitaniumBg,
    onBackground = NaturalTitaniumInk,
    surface = NaturalTitaniumSurface,
    onSurface = NaturalTitaniumInk,
    surfaceVariant = NaturalTitaniumVariant,
    onSurfaceVariant = NaturalTitaniumMuted,
    outline = NaturalTitaniumOutline,
    outlineVariant = NaturalTitaniumSubtleOutline
)

private val IphoneDesertTitaniumScheme = darkColorScheme(
    primary = DesertGoldPrimary,
    onPrimary = OnDesertGold,
    primaryContainer = DesertGoldContainer,
    onPrimaryContainer = OnDesertGoldContainer,
    secondary = DesertBronzeSecondary,
    onSecondary = OnDesertBronze,
    secondaryContainer = DesertBronzeContainer,
    onSecondaryContainer = OnDesertBronzeContainer,
    tertiary = DesertSandTertiary,
    onTertiary = OnDesertSand,
    tertiaryContainer = DesertSandContainer,
    onTertiaryContainer = OnDesertSandContainer,
    background = DesertTitaniumBg,
    onBackground = DesertTitaniumInk,
    surface = DesertTitaniumSurface,
    onSurface = DesertTitaniumInk,
    surfaceVariant = DesertTitaniumVariant,
    onSurfaceVariant = DesertTitaniumMuted,
    outline = DesertTitaniumOutline,
    outlineVariant = DesertTitaniumSubtleOutline
)

private val IphoneFrostLightScheme = lightColorScheme(
    primary = IosBluePrimary,
    onPrimary = OnIosBlue,
    primaryContainer = IosBlueContainer,
    onPrimaryContainer = OnIosBlueContainer,
    secondary = IosIndigoSecondary,
    onSecondary = OnIosIndigo,
    secondaryContainer = IosIndigoContainer,
    onSecondaryContainer = OnIosIndigoContainer,
    tertiary = IosTealTertiary,
    onTertiary = OnIosTeal,
    tertiaryContainer = IosTealContainer,
    onTertiaryContainer = OnIosTealContainer,
    background = IosFrostBg,
    onBackground = IosFrostInk,
    surface = IosFrostSurface,
    onSurface = IosFrostInk,
    surfaceVariant = IosFrostVariant,
    onSurfaceVariant = IosFrostMuted,
    outline = IosFrostOutline,
    outlineVariant = IosFrostSubtleOutline
)

private val IphoneOledBlackScheme = darkColorScheme(
    primary = TitaniumBluePrimary,
    onPrimary = OnTitaniumBlue,
    primaryContainer = TitaniumBlueContainer,
    onPrimaryContainer = OnTitaniumBlueContainer,
    secondary = NaturalTitaniumSecondary,
    onSecondary = OnNaturalTitanium,
    secondaryContainer = NaturalTitaniumContainer,
    onSecondaryContainer = OnNaturalTitaniumContainer,
    tertiary = TitaniumIndigoTertiary,
    onTertiary = OnTitaniumIndigo,
    tertiaryContainer = TitaniumIndigoContainer,
    onTertiaryContainer = OnTitaniumIndigoContainer,
    background = OledBlackBg,
    onBackground = NaturalTitaniumInk,
    surface = OledBlackSurface,
    onSurface = NaturalTitaniumInk,
    surfaceVariant = OledBlackVariant,
    onSurfaceVariant = NaturalTitaniumMuted,
    outline = OledOutline,
    outlineVariant = OledSubtleOutline
)

private val RoyalMidnightGoldScheme = darkColorScheme(
    primary = RoyalGoldPrimary,
    onPrimary = OnRoyalGold,
    primaryContainer = RoyalGoldContainer,
    onPrimaryContainer = OnRoyalGoldContainer,
    secondary = RoyalCyanSecondary,
    onSecondary = OnRoyalCyan,
    secondaryContainer = RoyalCyanContainer,
    onSecondaryContainer = OnRoyalCyanContainer,
    tertiary = RoyalIndigoTertiary,
    onTertiary = OnRoyalIndigo,
    tertiaryContainer = RoyalIndigoContainer,
    onTertiaryContainer = OnRoyalIndigoContainer,
    background = MidnightSapphireBg,
    onBackground = MidnightLightInk,
    surface = MidnightSapphireSurface,
    onSurface = MidnightLightInk,
    surfaceVariant = MidnightSapphireVariant,
    onSurfaceVariant = MidnightMutedInk,
    outline = MidnightOutline,
    outlineVariant = MidnightSubtleOutline
)

private val EmeraldAuroraScheme = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = OnEmerald,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = OnEmeraldContainer,
    secondary = AuroraSkySecondary,
    onSecondary = OnAuroraSky,
    secondaryContainer = AuroraSkyContainer,
    onSecondaryContainer = OnAuroraSkyContainer,
    tertiary = AuroraAmberTertiary,
    onTertiary = OnAuroraAmber,
    tertiaryContainer = AuroraAmberContainer,
    onTertiaryContainer = OnAuroraAmberContainer,
    background = EmeraldBg,
    onBackground = EmeraldLightInk,
    surface = EmeraldSurface,
    onSurface = EmeraldLightInk,
    surfaceVariant = EmeraldVariant,
    onSurfaceVariant = EmeraldMutedInk,
    outline = EmeraldOutline,
    outlineVariant = EmeraldSubtleOutline
)

private val VelvetRoseScheme = darkColorScheme(
    primary = VelvetRosePrimary,
    onPrimary = OnVelvetRose,
    primaryContainer = VelvetRoseContainer,
    onPrimaryContainer = OnVelvetRoseContainer,
    secondary = VelvetVioletSecondary,
    onSecondary = OnVelvetViolet,
    secondaryContainer = VelvetVioletContainer,
    onSecondaryContainer = OnVelvetVioletContainer,
    tertiary = VelvetPeachTertiary,
    onTertiary = OnVelvetPeach,
    tertiaryContainer = VelvetPeachContainer,
    onTertiaryContainer = OnVelvetPeachContainer,
    background = VelvetBg,
    onBackground = VelvetLightInk,
    surface = VelvetSurface,
    onSurface = VelvetLightInk,
    surfaceVariant = VelvetVariant,
    onSurfaceVariant = VelvetMutedInk,
    outline = VelvetOutline,
    outlineVariant = VelvetSubtleOutline
)

private val OceanCrystalLightScheme = lightColorScheme(
    primary = CobaltPrimary,
    onPrimary = OnCobalt,
    primaryContainer = CobaltContainer,
    onPrimaryContainer = OnCobaltContainer,
    secondary = CrystalAquaSecondary,
    onSecondary = OnCrystalAqua,
    secondaryContainer = CrystalAquaContainer,
    onSecondaryContainer = OnCrystalAquaContainer,
    tertiary = CrystalGoldTertiary,
    onTertiary = OnCrystalGold,
    tertiaryContainer = CrystalGoldContainer,
    onTertiaryContainer = OnCrystalGoldContainer,
    background = OceanCrystalBg,
    onBackground = OceanDarkInk,
    surface = OceanCrystalSurface,
    onSurface = OceanDarkInk,
    surfaceVariant = OceanCrystalVariant,
    onSurfaceVariant = OceanMutedInk,
    outline = OceanOutline,
    outlineVariant = OceanSubtleOutline
)

private val IvoryRoyalLightScheme = lightColorScheme(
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
    background = PearlFrostBg,
    onBackground = InkCharcoal,
    surface = PearlGlassSurface,
    onSurface = InkCharcoal,
    surfaceVariant = SurfaceWarmVariant,
    onSurfaceVariant = MutedInk,
    outline = WarmOutline,
    outlineVariant = SubtleOutline
)

@Composable
fun PdfKrushnaTheme(
    themePreset: StudioThemePreset = StudioThemePreset.MOCHA_SLATE_LIQUID,
    appearanceConfig: AppearanceConfig = AppearanceConfig(),
    language: AppLanguage = AppLanguage.ENGLISH,
    content: @Composable () -> Unit
) {
    val scheme = when (themePreset) {
        StudioThemePreset.MOCHA_SLATE_LIQUID -> MochaSlateLiquidScheme
        StudioThemePreset.SILK_COCOA_LIGHT -> SilkCocoaLightScheme
        StudioThemePreset.IPHONE_NATURAL_TITANIUM -> IphoneNaturalTitaniumScheme
        StudioThemePreset.IPHONE_DESERT_TITANIUM -> IphoneDesertTitaniumScheme
        StudioThemePreset.IPHONE_FROST_LIGHT -> IphoneFrostLightScheme
        StudioThemePreset.IPHONE_OLED_BLACK -> IphoneOledBlackScheme
        StudioThemePreset.ROYAL_MIDNIGHT_GOLD -> RoyalMidnightGoldScheme
        StudioThemePreset.EMERALD_AURORA -> EmeraldAuroraScheme
        StudioThemePreset.CYBER_SUNSET_ROSE -> VelvetRoseScheme
        StudioThemePreset.OCEAN_CRYSTAL_LIGHT -> OceanCrystalLightScheme
        StudioThemePreset.IVORY_ROYAL_LIGHT -> IvoryRoyalLightScheme
    }
    val glassTokens = when (themePreset) {
        StudioThemePreset.MOCHA_SLATE_LIQUID -> MochaSlateLiquidTokens
        StudioThemePreset.SILK_COCOA_LIGHT -> SilkCocoaLightTokens
        StudioThemePreset.IPHONE_NATURAL_TITANIUM -> IphoneNaturalTitaniumTokens
        StudioThemePreset.IPHONE_DESERT_TITANIUM -> IphoneDesertTitaniumTokens
        StudioThemePreset.IPHONE_FROST_LIGHT -> IphoneFrostLightTokens
        StudioThemePreset.IPHONE_OLED_BLACK -> IphoneOledBlackTokens
        StudioThemePreset.ROYAL_MIDNIGHT_GOLD -> RoyalMidnightGoldTokens
        StudioThemePreset.EMERALD_AURORA -> EmeraldAuroraTokens
        StudioThemePreset.CYBER_SUNSET_ROSE -> VelvetRoseTokens
        StudioThemePreset.OCEAN_CRYSTAL_LIGHT -> OceanCrystalLightTokens
        StudioThemePreset.IVORY_ROYAL_LIGHT -> IvoryRoyalLightTokens
    }
    val strings = stringsForLanguage(language)
    val baseDensity = LocalDensity.current
    val scaledDensity = Density(
        density = baseDensity.density,
        fontScale = baseDensity.fontScale * appearanceConfig.textSizeScale.factor
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !themePreset.isDark
                controller.isAppearanceLightNavigationBars = !themePreset.isDark
            }
        }
    }

    CompositionLocalProvider(
        LocalGlassTokens provides glassTokens,
        LocalThemePreset provides themePreset,
        LocalAppearanceConfig provides appearanceConfig,
        LocalStudioStrings provides strings,
        LocalAppLanguage provides language,
        LocalDensity provides scaledDensity
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = Typography,
            content = content
        )
    }
}
