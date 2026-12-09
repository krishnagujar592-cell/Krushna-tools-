package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ToolCatalog
import com.example.model.AppLanguage
import com.example.model.ArcadeGameType
import com.example.model.PdfTool
import com.example.model.SocialAppsCatalog
import com.example.model.ThemeMode
import com.example.model.ToolCategory
import com.example.ui.components.BentoWelcomeHero
import com.example.ui.components.LuxuryGlassCard
import com.example.ui.components.StudioEmptyState
import com.example.ui.components.StudioToolCard
import com.example.ui.components.categoryIcon
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalGlassTokens
import com.example.ui.theme.LocalStudioStrings

@Composable
fun StudioHomeScreen(
    searchQuery: String,
    selectedCategory: ToolCategory?,
    filteredTools: List<PdfTool>,
    favoriteIds: Set<String>,
    recentTools: List<PdfTool>,
    vaultCount: Int,
    themeMode: ThemeMode,
    onSearchChange: (String) -> Unit,
    onSelectCategory: (ToolCategory?) -> Unit,
    onOpenTool: (PdfTool) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onCycleTheme: () -> Unit,
    onToggleLanguage: () -> Unit,
    onOpenVault: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenGeminiAi: () -> Unit,
    onOpenTextEditor: () -> Unit = {},
    onOpenSocialHub: () -> Unit = {},
    onOpenSocialAppInApp: (String) -> Unit = {},
    onOpenArcadeGame: (String) -> Unit = {},
    onOpenMediaEditor: () -> Unit = {},
    onOpenPhoneTransfer: () -> Unit = {},
    customerName: String? = null,
    onOpenAccount: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val strings = LocalStudioStrings.current
    val lang = LocalAppLanguage.current
    val glass = LocalGlassTokens.current

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 162.dp),
        modifier = modifier
            .fillMaxSize()
            .testTag("studio_tools_grid"),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 124.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Minimal Clean Studio Header + AI Scanner Spotlight + Stats Strip
        item(span = { GridItemSpan(maxLineSpan) }) {
            BentoWelcomeHero(
                totalTools = ToolCatalog.allTools.size,
                vaultCount = vaultCount,
                favoritesCount = favoriteIds.size,
                themeMode = themeMode,
                onToggleLanguage = onToggleLanguage,
                onCycleTheme = onCycleTheme,
                onOpenVault = onOpenVault,
                onOpenFavorites = onOpenFavorites,
                onOpenGeminiAi = onOpenGeminiAi,
                onOpenTextEditor = onOpenTextEditor,
                onOpenSocialHub = onOpenSocialHub,
                onOpenMediaEditor = onOpenMediaEditor,
                onOpenPhoneTransfer = onOpenPhoneTransfer,
                onOpenQuickPhotosPdf = {
                    ToolCatalog.findById("to_photos_pdf")?.let(onOpenTool)
                },
                customerName = customerName,
                onOpenAccount = onOpenAccount
            )
        }

        // Featured In-App Social Apps Dock (Instagram, Facebook, Telegram, Snapchat, WhatsApp)
        if (searchQuery.isBlank() && selectedCategory == null) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (lang == AppLanguage.MARATHI) "सोशल ॲप्स (ॲपमध्येच वापरा)" else "Social Apps (Use In-App)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = if (lang == AppLanguage.MARATHI) "सर्व ॲप्स ›" else "All Apps ›",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onOpenSocialHub)
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                .testTag("home_social_all_apps_btn")
                        )
                    }
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.testTag("home_social_apps_dock")
                    ) {
                        items(SocialAppsCatalog.featuredInAppSocials, key = { "home_social_${it.id}" }) { app ->
                            val accent = Color(app.accentHex)
                            LuxuryGlassCard(
                                modifier = Modifier
                                    .width(92.dp)
                                    .testTag("home_social_${app.id}"),
                                cornerRadius = 18.dp,
                                accentTint = accent,
                                onClick = { onOpenSocialAppInApp(app.id) }
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(13.dp))
                                            .background(accent),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = app.badge,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = Color.White,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                    Text(
                                        text = app.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3 Vehicle Games Zone Strip (Turbo Car Race, City Bus Driver, Super Bike Rider)
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (lang == AppLanguage.MARATHI) "गेम्स झोन (कार • बस • बाईक)" else "Games Zone (Car • Bus • Bike)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = if (lang == AppLanguage.MARATHI) "सर्व 3 गेम्स ›" else "All 3 Games ›",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onOpenArcadeGame("hub") }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                .testTag("home_games_hub_btn")
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_games_strip"),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ArcadeGameType.entries.forEach { game ->
                            val accent = Color(game.accentHex)
                            LuxuryGlassCard(
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_game_${game.id}"),
                                cornerRadius = 18.dp,
                                accentTint = accent,
                                onClick = { onOpenArcadeGame(game.id) }
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(13.dp))
                                            .background(accent),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = gameIcon(game),
                                            contentDescription = game.titleEn,
                                            tint = Color.White,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Text(
                                        text = if (lang == AppLanguage.MARATHI) game.titleMr else game.titleEn,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Clean Search Bar
        item(span = { GridItemSpan(maxLineSpan) }) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_tools_input"),
                placeholder = {
                    Text(
                        text = strings.searchPlaceholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onSearchChange("") },
                            modifier = Modifier.testTag("clear_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = stringResource(R.string.action_clear_search)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = glass.glassFillTop,
                    unfocusedContainerColor = glass.glassFillBottom,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                )
            )
        }

        // Clean Category Filter Chips
        item(span = { GridItemSpan(maxLineSpan) }) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { onSelectCategory(null) },
                        label = { Text(strings.allToolsChip) },
                        modifier = Modifier.testTag("chip_cat_all"),
                        shape = RoundedCornerShape(50),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = glass.glassFillBottom,
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selectedCategory == null,
                            borderColor = MaterialTheme.colorScheme.outlineVariant
                        )
                    )
                }
                items(ToolCategory.entries) { cat ->
                    val isSelected = selectedCategory == cat
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectCategory(if (isSelected) null else cat) },
                        label = { Text(strings.categoryShortTitle(cat, lang)) },
                        modifier = Modifier.testTag("chip_cat_${cat.id}"),
                        shape = RoundedCornerShape(50),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = glass.glassFillBottom,
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = MaterialTheme.colorScheme.outlineVariant
                        )
                    )
                }
            }
        }

        // Recently Used Rail (shown only when user has history)
        if (searchQuery.isBlank() && selectedCategory == null && recentTools.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = strings.recentToolsHeader,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(recentTools, key = { "recent_${it.id}" }) { tool ->
                            CleanQuickPill(tool = tool, onClick = { onOpenTool(tool) })
                        }
                    }
                }
            }
        }

        // Clean Section Header
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = selectedCategory?.let { strings.categoryFullTitle(it, lang) } ?: strings.allToolsChip,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${filteredTools.size}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (filteredTools.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                StudioEmptyState(
                    icon = Icons.Filled.SearchOff,
                    title = strings.noMatchesTitle,
                    description = strings.noMatchesDesc
                )
            }
        } else {
            items(filteredTools, key = { it.id }) { tool ->
                StudioToolCard(
                    tool = tool,
                    isFavorite = tool.id in favoriteIds,
                    onOpen = { onOpenTool(tool) },
                    onToggleFavorite = { onToggleFavorite(tool.id) }
                )
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun CleanQuickPill(
    tool: PdfTool,
    onClick: () -> Unit
) {
    val accent = Color(tool.category.accentHex)

    LuxuryGlassCard(
        modifier = Modifier.testTag("quick_pill_${tool.id}"),
        cornerRadius = 14.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoryIcon(tool.category.iconKey),
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = tool.name,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
