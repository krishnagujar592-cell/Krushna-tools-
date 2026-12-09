package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppLanguage
import com.example.model.AppearanceConfig
import com.example.model.CornerStyle
import com.example.model.GlassStyle
import com.example.model.StudioThemePreset
import com.example.model.TextSizeScale
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppearanceConfig
import com.example.ui.theme.LocalGlassTokens
import com.example.ui.theme.LocalThemePreset

private val IosGreenToggle = Color(0xFF34C759)

/**
 * Interactive iPhone Dynamic Island Pill positioned neatly at the top of the Home Studio.
 * Tapping expands smoothly with iOS spring physics into 1-tap studio shortcuts.
 */
@Composable
fun IphoneDynamicIslandPill(
    vaultCount: Int,
    onOpenAppearance: () -> Unit,
    onOpenEditor: () -> Unit,
    onOpenAiScanner: () -> Unit,
    onToggleLanguage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val appearance = LocalAppearanceConfig.current
    if (!appearance.showDynamicIsland) return

    val lang = LocalAppLanguage.current
    val preset = LocalThemePreset.current
    val haptic = LocalHapticFeedback.current
    var expanded by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
                .clip(RoundedCornerShape(if (expanded) 28.dp else 50.dp))
                .clickable {
                    if (appearance.hapticsEnabled) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    expanded = !expanded
                }
                .testTag("iphone_dynamic_island"),
            shape = RoundedCornerShape(if (expanded) 28.dp else 50.dp),
            color = Color(0xFF0A0A0C),
            border = BorderStroke(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.26f),
                        Color(preset.previewPrimaryHex).copy(alpha = 0.42f),
                        Color.White.copy(alpha = 0.12f)
                    )
                )
            ),
            shadowElevation = 10.dp
        ) {
            Column(
                modifier = Modifier.padding(
                    horizontal = if (expanded) 16.dp else 12.dp,
                    vertical = if (expanded) 12.dp else 6.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.brand_kg_logo),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                    )
                    Text(
                        text = if (lang == AppLanguage.MARATHI) {
                            "iOS स्टुडिओ • $vaultCount PDF सेव्ह"
                        } else {
                            "iOS Studio • $vaultCount Saved"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFF5F5F7),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(Color(preset.previewPrimaryHex))
                    )
                }

                AnimatedVisibility(visible = expanded) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DynamicIslandActionChip(
                            icon = Icons.Filled.Palette,
                            label = if (lang == AppLanguage.MARATHI) "लूक" else "Look",
                            tint = Color(preset.previewPrimaryHex),
                            onClick = {
                                expanded = false
                                onOpenAppearance()
                            },
                            modifier = Modifier.weight(1f)
                        )
                        DynamicIslandActionChip(
                            icon = Icons.Filled.EditNote,
                            label = if (lang == AppLanguage.MARATHI) "एडिटर" else "Editor",
                            tint = Color(0xFF64D2FF),
                            onClick = {
                                expanded = false
                                onOpenEditor()
                            },
                            modifier = Modifier.weight(1f)
                        )
                        DynamicIslandActionChip(
                            icon = Icons.Filled.DocumentScanner,
                            label = "AI",
                            tint = Color(0xFF34C759),
                            onClick = {
                                expanded = false
                                onOpenAiScanner()
                            },
                            modifier = Modifier.weight(1f)
                        )
                        DynamicIslandActionChip(
                            icon = Icons.Filled.Translate,
                            label = if (lang == AppLanguage.MARATHI) "EN" else "मराठी",
                            tint = Color(0xFFFF9F0A),
                            onClick = {
                                expanded = false
                                onToggleLanguage()
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DynamicIslandActionChip(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.10f))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(16.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private enum class ThemeFilterTab { ALL, DARK, LIGHT }

/**
 * Complete iPhone Display & Appearance Studio Bottom Sheet:
 * - Live Mini iPhone Preview Frame
 * - 11 Curated Palettes (Smoked Grey & Chocolate, iPhone Titanium, iOS 26 Frost, OLED Black, etc.)
 * - Glass Material Style (Liquid Glass / Frosted Blur / iOS Solid)
 * - Card Corner Curvature (iPhone Smooth / Balanced / Crisp)
 * - iOS Dynamic Type Text Size (Small / Default / Large)
 * - Dynamic Island, Ambient Liquid Glow & iPhone Haptic Touch switches
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeStudioBottomSheet(
    activePreset: StudioThemePreset,
    appearanceConfig: AppearanceConfig = LocalAppearanceConfig.current,
    onSelectPreset: (StudioThemePreset) -> Unit,
    onSetGlassStyle: (GlassStyle) -> Unit = {},
    onSetCornerStyle: (CornerStyle) -> Unit = {},
    onSetTextSizeScale: (TextSizeScale) -> Unit = {},
    onSetDynamicIsland: (Boolean) -> Unit = {},
    onSetAmbientAura: (Boolean) -> Unit = {},
    onSetHaptics: (Boolean) -> Unit = {},
    onResetDefaults: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val haptic = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var filterTab by remember { mutableStateOf(ThemeFilterTab.ALL) }

    fun tapHaptic() {
        if (appearanceConfig.hapticsEnabled) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    val filteredPresets = remember(filterTab) {
        when (filterTab) {
            ThemeFilterTab.ALL -> StudioThemePreset.entries
            ThemeFilterTab.DARK -> StudioThemePreset.entries.filter { it.isDark }
            ThemeFilterTab.LIGHT -> StudioThemePreset.entries.filter { !it.isDark }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(LocalGlassTokens.current.primaryGradient),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Smartphone,
                            contentDescription = null,
                            tint = LocalGlassTokens.current.fabContentColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = if (lang == AppLanguage.MARATHI) "आयफोन Appearance स्टुडिओ" else "iPhone Appearance Studio",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (lang == AppLanguage.MARATHI) {
                                "iOS लिक्विड ग्लास, थीम्स, फॉन्ट व आयफोन फील सेट करा"
                            } else {
                                "Customize iOS Liquid Glass, themes, corners & Dynamic Island"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                TextButton(
                    onClick = {
                        tapHaptic()
                        onResetDefaults()
                    }
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (lang == AppLanguage.MARATHI) "रिसेट" else "Reset")
                }
            }

            // Live Mini iPhone Frame Preview
            LiveIphonePreviewCard(
                preset = activePreset,
                appearance = appearanceConfig,
                lang = lang
            )

            // 1. iOS Surface Glass Style Selector
            AppearanceSectionLabel(
                title = if (lang == AppLanguage.MARATHI) "ग्लास स्टाईल (iOS Glass Material)" else "GLASS MATERIAL"
            )
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                GlassStyle.entries.forEachIndexed { idx, style ->
                    SegmentedButton(
                        selected = appearanceConfig.glassStyle == style,
                        onClick = {
                            tapHaptic()
                            onSetGlassStyle(style)
                        },
                        shape = SegmentedButtonDefaults.itemShape(idx, GlassStyle.entries.size),
                        modifier = Modifier.testTag("glass_style_${style.id}")
                    ) {
                        Text(
                            text = if (lang == AppLanguage.MARATHI) style.labelMr else style.labelEn,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            // 2. iPhone Corner Smoothness Selector
            AppearanceSectionLabel(
                title = if (lang == AppLanguage.MARATHI) "कार्ड कोपरे (iPhone Squircle)" else "CORNER CURVATURE"
            )
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                CornerStyle.entries.forEachIndexed { idx, style ->
                    SegmentedButton(
                        selected = appearanceConfig.cornerStyle == style,
                        onClick = {
                            tapHaptic()
                            onSetCornerStyle(style)
                        },
                        shape = SegmentedButtonDefaults.itemShape(idx, CornerStyle.entries.size),
                        modifier = Modifier.testTag("corner_style_${style.id}")
                    ) {
                        Text(
                            text = if (lang == AppLanguage.MARATHI) style.labelMr else style.labelEn,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            // 3. iOS Dynamic Type Text Size Selector
            AppearanceSectionLabel(
                title = if (lang == AppLanguage.MARATHI) "मजकूर आकार (iOS Dynamic Type)" else "TEXT SIZE"
            )
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                TextSizeScale.entries.forEachIndexed { idx, scale ->
                    SegmentedButton(
                        selected = appearanceConfig.textSizeScale == scale,
                        onClick = {
                            tapHaptic()
                            onSetTextSizeScale(scale)
                        },
                        shape = SegmentedButtonDefaults.itemShape(idx, TextSizeScale.entries.size),
                        modifier = Modifier.testTag("text_scale_${scale.id}")
                    ) {
                        Text(
                            text = if (lang == AppLanguage.MARATHI) scale.labelMr else scale.labelEn,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            // 4. iOS Grouped Switches (Dynamic Island, Ambient Glow, Haptics)
            AppearanceSectionLabel(
                title = if (lang == AppLanguage.MARATHI) "आयफोन अनुभव (iPhone Feel)" else "IPHONE EXPERIENCE"
            )
            LuxuryGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 20.dp
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                    IosAppearanceToggleRow(
                        icon = Icons.Filled.Smartphone,
                        tint = MaterialTheme.colorScheme.primary,
                        title = if (lang == AppLanguage.MARATHI) "Dynamic Island बार" else "Dynamic Island Pill",
                        subtitle = if (lang == AppLanguage.MARATHI) "वरती आयफोन स्टाईल क्विक बार दाखवा" else "Interactive iPhone status capsule at top",
                        checked = appearanceConfig.showDynamicIsland,
                        onCheckedChange = {
                            tapHaptic()
                            onSetDynamicIsland(it)
                        },
                        testTag = "toggle_dynamic_island"
                    )
                    IosDivider()
                    IosAppearanceToggleRow(
                        icon = Icons.Filled.AutoAwesome,
                        tint = MaterialTheme.colorScheme.secondary,
                        title = if (lang == AppLanguage.MARATHI) "लिक्विड ऑरा बॅकग्राउंड" else "Ambient Liquid Aura",
                        subtitle = if (lang == AppLanguage.MARATHI) "मागे हलता सॉफ्ट ग्लास प्रकाश" else "Subtle floating atmospheric light orbs",
                        checked = appearanceConfig.ambientAuraEnabled,
                        onCheckedChange = {
                            tapHaptic()
                            onSetAmbientAura(it)
                        },
                        testTag = "toggle_ambient_aura"
                    )
                    IosDivider()
                    IosAppearanceToggleRow(
                        icon = Icons.Filled.Vibration,
                        tint = MaterialTheme.colorScheme.tertiary,
                        title = if (lang == AppLanguage.MARATHI) "आयफोन हॅप्टिक टच" else "iPhone Haptic Feel",
                        subtitle = if (lang == AppLanguage.MARATHI) "टॅप करताना स्मूथ व्हायब्रेशन फील" else "Crisp tactile response on glass taps",
                        checked = appearanceConfig.hapticsEnabled,
                        onCheckedChange = {
                            tapHaptic()
                            onSetHaptics(it)
                        },
                        testTag = "toggle_haptics"
                    )
                }
            }

            // 5. All Curated Themes with Quick Filter
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppearanceSectionLabel(
                    title = if (lang == AppLanguage.MARATHI) "थीम कलेक्शन (${filteredPresets.size})" else "THEME PALETTES (${filteredPresets.size})"
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = filterTab == ThemeFilterTab.ALL,
                        onClick = { tapHaptic(); filterTab = ThemeFilterTab.ALL },
                        label = { Text(if (lang == AppLanguage.MARATHI) "सर्व" else "All") }
                    )
                    FilterChip(
                        selected = filterTab == ThemeFilterTab.DARK,
                        onClick = { tapHaptic(); filterTab = ThemeFilterTab.DARK },
                        label = { Text(if (lang == AppLanguage.MARATHI) "डार्क" else "Dark") }
                    )
                    FilterChip(
                        selected = filterTab == ThemeFilterTab.LIGHT,
                        onClick = { tapHaptic(); filterTab = ThemeFilterTab.LIGHT },
                        label = { Text(if (lang == AppLanguage.MARATHI) "लाईट" else "Light") }
                    )
                }
            }

            filteredPresets.forEach { preset ->
                val selected = preset == activePreset
                val primarySwatch = Color(preset.previewPrimaryHex)
                val secondarySwatch = Color(preset.previewSecondaryHex)
                val bgSwatch = Color(preset.previewBgHex)

                LuxuryGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("theme_preset_${preset.id}"),
                    cornerRadius = 18.dp,
                    accentTint = if (selected) primarySwatch else null,
                    onClick = {
                        tapHaptic()
                        onSelectPreset(preset)
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(bgSwatch)
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    brush = Brush.linearGradient(listOf(primarySwatch, secondarySwatch)),
                                    shape = RoundedCornerShape(13.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(primarySwatch, secondarySwatch)))
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (lang == AppLanguage.MARATHI) preset.titleMr else preset.titleEn,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (lang == AppLanguage.MARATHI) preset.subtitleMr else preset.subtitleEn,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (selected) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Active theme",
                                tint = primarySwatch,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun LiveIphonePreviewCard(
    preset: StudioThemePreset,
    appearance: AppearanceConfig,
    lang: AppLanguage
) {
    val bgColor = Color(preset.previewBgHex)
    val primary = Color(preset.previewPrimaryHex)
    val secondary = Color(preset.previewSecondaryHex)
    val cardRadius = (16 + appearance.cornerStyle.radiusDeltaDp).coerceIn(8, 22).dp

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(bgColor)
            .border(
                width = 1.4.dp,
                brush = Brush.linearGradient(listOf(primary.copy(alpha = 0.65f), secondary.copy(alpha = 0.35f))),
                shape = RoundedCornerShape(24.dp)
            )
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (appearance.showDynamicIsland) {
                Box(
                    modifier = Modifier
                        .width(86.dp)
                        .height(18.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.Black)
                        .border(0.7.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(50)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(primary)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(cardRadius))
                        .background(
                            if (preset.isDark) Color.White.copy(alpha = if (appearance.glassStyle == GlassStyle.CLEAN_SOLID) 0.14f else 0.10f)
                            else Color.White.copy(alpha = 0.85f)
                        )
                        .border(
                            0.9.dp,
                            if (appearance.glassStyle == GlassStyle.LIQUID_IOS) Color.White.copy(alpha = 0.45f) else primary.copy(alpha = 0.25f),
                            RoundedCornerShape(cardRadius)
                        )
                        .padding(10.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = if (lang == AppLanguage.MARATHI) preset.titleMr else preset.titleEn,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (preset.isDark) Color.White else Color(0xFF1C1C1E),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${if (lang == AppLanguage.MARATHI) appearance.glassStyle.labelMr else appearance.glassStyle.labelEn} • ${if (lang == AppLanguage.MARATHI) appearance.cornerStyle.labelMr else appearance.cornerStyle.labelEn}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (preset.isDark) Color.White.copy(alpha = 0.72f) else Color(0xFF636366),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(cardRadius))
                        .background(Brush.linearGradient(listOf(primary, secondary))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Tune,
                        contentDescription = null,
                        tint = if (preset.isDark) Color.White else Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Signature iPhone Home Indicator Pill
            Box(
                modifier = Modifier
                    .width(72.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (preset.isDark) Color.White.copy(alpha = 0.45f) else Color.Black.copy(alpha = 0.25f))
            )
        }
    }
}

@Composable
private fun AppearanceSectionLabel(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp)
    )
}

@Composable
private fun IosDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 44.dp)
            .height(0.6.dp)
            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    )
}

@Composable
private fun IosAppearanceToggleRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(tint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(17.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = IosGreenToggle
            )
        )
    }
}
