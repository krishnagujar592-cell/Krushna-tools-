package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.GlassStyle
import com.example.ui.theme.LocalAppearanceConfig
import com.example.ui.theme.LocalGlassTokens
import com.example.ui.theme.LocalStudioStrings

data class FloatingDockDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

/**
 * Full-screen subtly breathing Luxury Glass & Gradient Studio ambient backdrop.
 */
@Composable
fun AmbientGradientBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val glass = LocalGlassTokens.current
    val appearance = LocalAppearanceConfig.current
    val bgColor = MaterialTheme.colorScheme.background
    val infinite = rememberInfiniteTransition(label = "ambient_aura")
    val drift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_drift"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        if (appearance.ambientAuraEnabled) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Flowing Liquid Glass ambient blobs
                val orb1 = Offset(x = w * (0.86f - drift * 0.14f), y = h * (0.10f + drift * 0.06f))
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glass.auraCrimson.copy(alpha = glass.auraCrimson.alpha * 0.95f), Color.Transparent),
                        center = orb1,
                        radius = w * 0.85f
                    ),
                    radius = w * 0.85f,
                    center = orb1
                )

                val orb2 = Offset(x = w * (0.12f + drift * 0.12f), y = h * (0.48f - drift * 0.07f))
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glass.auraTeal.copy(alpha = glass.auraTeal.alpha * 0.88f), Color.Transparent),
                        center = orb2,
                        radius = w * 0.78f
                    ),
                    radius = w * 0.78f,
                    center = orb2
                )

                val orb3 = Offset(x = w * (0.78f - drift * 0.09f), y = h * (0.86f - drift * 0.05f))
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glass.auraGold.copy(alpha = glass.auraGold.alpha * 0.82f), Color.Transparent),
                        center = orb3,
                        radius = w * 0.72f
                    ),
                    radius = w * 0.72f,
                    center = orb3
                )
            }
        }
        content()
    }
}

/**
 * Reusable Liquid Glass container with translucent refraction depth,
 * curved specular top sheen, luminous diagonal rim border, and spring bounce.
 */
@Composable
fun LuxuryGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    accentTint: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val glass = LocalGlassTokens.current
    val appearance = LocalAppearanceConfig.current
    val haptic = LocalHapticFeedback.current
    val effectiveRadius = (cornerRadius.value + appearance.cornerStyle.radiusDeltaDp).coerceIn(10f, 30f).dp
    val shape: Shape = RoundedCornerShape(effectiveRadius)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 0.968f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "glass_press_scale"
    )

    val solidSurfaceColor = MaterialTheme.colorScheme.surface
    val fillBrush = remember(glass, accentTint, appearance.glassStyle, solidSurfaceColor) {
        when (appearance.glassStyle) {
            GlassStyle.CLEAN_SOLID -> {
                val base = if (accentTint != null) {
                    accentTint.copy(alpha = if (glass.isDark) 0.12f else 0.07f)
                } else {
                    solidSurfaceColor
                }
                Brush.linearGradient(colors = listOf(base, solidSurfaceColor))
            }
            GlassStyle.FROSTED_MATTE -> {
                val top = if (accentTint != null) {
                    accentTint.copy(alpha = if (glass.isDark) 0.11f else 0.06f)
                } else {
                    glass.glassFillTop.copy(alpha = if (glass.isDark) 0.86f else 0.92f)
                }
                Brush.linearGradient(colors = listOf(top, glass.glassFillBottom.copy(alpha = 0.88f)))
            }
            GlassStyle.LIQUID_IOS -> {
                val top = if (accentTint != null) {
                    accentTint.copy(alpha = if (glass.isDark) 0.14f else 0.08f)
                } else {
                    glass.glassFillTop
                }
                Brush.linearGradient(
                    colors = listOf(top, glass.glassFillBottom, glass.glassFillTop.copy(alpha = 0.52f))
                )
            }
        }
    }

    val specularSheenBrush = remember(glass, appearance.glassStyle) {
        when (appearance.glassStyle) {
            GlassStyle.LIQUID_IOS -> Brush.verticalGradient(
                0.0f to glass.specularSheenTop,
                0.34f to glass.specularSheenMid,
                0.55f to Color.Transparent
            )
            GlassStyle.FROSTED_MATTE -> Brush.verticalGradient(
                0.0f to glass.specularSheenMid,
                0.45f to Color.Transparent
            )
            GlassStyle.CLEAN_SOLID -> Brush.verticalGradient(
                0.0f to Color.Transparent,
                1.0f to Color.Transparent
            )
        }
    }

    val borderBrush = remember(glass, accentTint, appearance.glassStyle) {
        val alphaBoost = when (appearance.glassStyle) {
            GlassStyle.LIQUID_IOS -> 1.0f
            GlassStyle.FROSTED_MATTE -> 0.72f
            GlassStyle.CLEAN_SOLID -> 0.45f
        }
        val topRim = (accentTint?.copy(alpha = if (glass.isDark) 0.42f else 0.28f)
            ?: glass.rimTop.copy(alpha = if (glass.isDark) 0.42f else 0.85f)).let {
            it.copy(alpha = (it.alpha * alphaBoost).coerceIn(0f, 1f))
        }
        val midRim = Color.White.copy(alpha = (if (glass.isDark) 0.14f else 0.45f) * alphaBoost)
        val bottomRim = glass.rimBottom.copy(alpha = (if (glass.isDark) 0.26f else 0.34f) * alphaBoost)
        Brush.linearGradient(colors = listOf(topRim, midRim, bottomRim))
    }

    val baseMod = modifier
        .scale(scale)
        .shadow(
            elevation = when (appearance.glassStyle) {
                GlassStyle.LIQUID_IOS -> if (glass.isDark) 10.dp else 6.dp
                GlassStyle.FROSTED_MATTE -> 4.dp
                GlassStyle.CLEAN_SOLID -> 2.dp
            },
            shape = shape,
            ambientColor = Color.Black.copy(alpha = 0.22f),
            spotColor = Color.Black.copy(alpha = 0.24f),
            clip = false
        )
        .clip(shape)
        .background(if (appearance.glassStyle == GlassStyle.CLEAN_SOLID) solidSurfaceColor else glass.glassFillBottom)
        .background(fillBrush)
        .background(specularSheenBrush)
        .drawWithContent {
            drawContent()
            if (appearance.glassStyle == GlassStyle.LIQUID_IOS) {
                // Curved iOS 26 liquid-glass upper refraction highlight
                val rPx = effectiveRadius.toPx()
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        0.0f to Color.White.copy(alpha = if (glass.isDark) 0.20f else 0.55f),
                        0.22f to Color.Transparent
                    ),
                    topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
                    size = Size(
                        (size.width - 2.dp.toPx()).coerceAtLeast(0f),
                        (size.height * 0.38f).coerceAtLeast(0f)
                    ),
                    cornerRadius = CornerRadius(rPx, rPx)
                )
            }
        }
        .border(BorderStroke(if (appearance.glassStyle == GlassStyle.CLEAN_SOLID) 0.8.dp else 1.15.dp, borderBrush), shape)

    val finalMod = if (onClick != null) {
        baseMod.clickable(
            interactionSource = interactionSource,
            indication = androidx.compose.material3.ripple(),
            onClick = {
                if (appearance.hapticsEnabled) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                onClick()
            }
        )
    } else {
        baseMod
    }

    Box(modifier = finalMod, content = content)
}

/**
 * Floating Liquid Glass Bottom Navigation Dock with refractive top specular sheen
 * and glowing molten chocolate active pill.
 */
@Composable
fun FloatingGlassBottomDock(
    destinations: List<FloatingDockDestination>,
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassTokens.current
    val appearance = LocalAppearanceConfig.current
    val haptic = LocalHapticFeedback.current
    val shape = RoundedCornerShape(32.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .shadow(elevation = 18.dp, shape = shape, clip = false)
                .clip(shape)
                .background(glass.glassDockFill)
                .background(
                    Brush.verticalGradient(
                        0.0f to glass.specularSheenTop,
                        0.42f to glass.specularSheenMid,
                        1.0f to Color.Transparent
                    )
                )
                .border(
                    BorderStroke(
                        1.25.dp,
                        Brush.linearGradient(
                            listOf(
                                glass.rimTop.copy(alpha = 0.72f),
                                Color.White.copy(alpha = 0.16f),
                                glass.rimBottom.copy(alpha = 0.45f)
                            )
                        )
                    ),
                    shape
                )
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            destinations.forEach { dest ->
                val selected = currentRoute == dest.route
                val itemScale by animateFloatAsState(
                    targetValue = if (selected) 1.04f else 0.96f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "dock_scale_${dest.route}"
                )
                val contentColor by animateColorAsState(
                    targetValue = if (selected) glass.dockActiveContentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    label = "dock_color_${dest.route}"
                )

                val itemShape = RoundedCornerShape(24.dp)
                val pillModifier = if (selected) {
                    Modifier
                        .clip(itemShape)
                        .background(glass.dockIndicatorGradient)
                } else {
                    Modifier.clip(itemShape)
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .scale(itemScale)
                        .then(pillModifier)
                        .clickable {
                            if (appearance.hapticsEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            onNavigate(dest.route)
                        }
                        .padding(vertical = 8.dp, horizontal = 4.dp)
                        .testTag(dest.testTag),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                        contentDescription = dest.label,
                        tint = contentColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = dest.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = contentColor,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Glowing Gradient Quick Action FAB positioned cleanly above the Floating Glass Dock.
 */
@Composable
fun QuickActionFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassTokens.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "fab_scale"
    )

    Box(
        modifier = modifier
            .scale(scale)
            .size(58.dp)
            .shadow(16.dp, CircleShape)
            .clip(CircleShape)
            .background(glass.primaryGradient)
            .background(
                Brush.verticalGradient(
                    0.0f to Color.White.copy(alpha = 0.34f),
                    0.45f to Color.Transparent
                )
            )
            .border(
                1.5.dp,
                Brush.verticalGradient(listOf(Color(0xB3FFFFFF), Color(0x33FFFFFF))),
                CircleShape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(bounded = true),
                onClick = onClick
            )
            .testTag("quick_action_fab"),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Filled.Bolt,
            contentDescription = LocalStudioStrings.current.quickActionsTitle,
            tint = glass.fabContentColor,
            modifier = Modifier.size(28.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickActionsBottomSheet(
    onDismiss: () -> Unit,
    onLaunchTool: (String) -> Unit,
    onOpenGeminiAi: () -> Unit,
    onOpenTextEditor: () -> Unit = {},
    onOpenSocialHub: () -> Unit = {},
    onOpenMediaEditor: () -> Unit = {},
    onOpenPhoneTransfer: () -> Unit = {}
) {
    val strings = LocalStudioStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = strings.quickActionsTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = strings.quickActionsSub,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))

            QuickSheetItem(
                icon = Icons.Filled.SwapHoriz,
                title = strings.quickPhoneTransfer,
                subtitle = "Fast Wi-Fi & Hotspot File Drop Between 2 Phones (Zero Data)",
                accent = Color(0xFF0EA5E9),
                onClick = { onDismiss(); onOpenPhoneTransfer() }
            )
            QuickSheetItem(
                icon = Icons.Filled.AutoFixHigh,
                title = strings.quickMediaEditor,
                subtitle = "Photo Filters/Draw • Video Trim/Speed • Audio Cut/Boost/EQ/Record",
                accent = Color(0xFFEC4899),
                onClick = { onDismiss(); onOpenMediaEditor() }
            )
            QuickSheetItem(
                icon = Icons.Filled.EditNote,
                title = strings.quickTextEditor,
                subtitle = "Edit Text, Whiteout Replace, Sign, Highlight & Stamp",
                accent = Color(0xFF4F46E5),
                onClick = { onDismiss(); onOpenTextEditor() }
            )
            QuickSheetItem(
                icon = Icons.Filled.VideoLibrary,
                title = strings.quickSocialHub,
                subtitle = "WhatsApp Status • Direct Video Saver • 10 Social Apps",
                accent = Color(0xFF25D366),
                onClick = { onDismiss(); onOpenSocialHub() }
            )
            QuickSheetItem(
                icon = Icons.Filled.DocumentScanner,
                title = strings.quickGemini,
                subtitle = "Deep AI Scan • Entities, Page Breakdown & Chat",
                accent = Color(0xFF0E6B74),
                onClick = { onDismiss(); onOpenGeminiAi() }
            )
            QuickSheetItem(
                icon = Icons.Filled.Layers,
                title = strings.quickMerge,
                subtitle = "#001 • Organize & Pages",
                accent = Color(0xFFC9312B),
                onClick = { onDismiss(); onLaunchTool("org_merge") }
            )
            QuickSheetItem(
                icon = Icons.Filled.AddPhotoAlternate,
                title = strings.quickPhotos,
                subtitle = "#041 • Convert to PDF",
                accent = Color(0xFFD97706),
                onClick = { onDismiss(); onLaunchTool("to_photos_pdf") }
            )
            QuickSheetItem(
                icon = Icons.Filled.Compress,
                title = strings.quickCompress,
                subtitle = "#081 • Compress & Optimize",
                accent = Color(0xFF059669),
                onClick = { onDismiss(); onLaunchTool("cmp_extreme") }
            )
            QuickSheetItem(
                icon = Icons.Filled.DarkMode,
                title = strings.quickDarkMode,
                subtitle = "#121 • Color & Visual Filters",
                accent = Color(0xFFDB2777),
                onClick = { onDismiss(); onLaunchTool("flt_dark_mode") }
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun QuickSheetItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit
) {
    LuxuryGlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        accentTint = accent,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(accent),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
