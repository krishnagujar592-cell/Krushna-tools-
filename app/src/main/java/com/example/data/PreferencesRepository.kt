package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppLanguage
import com.example.model.AppearanceConfig
import com.example.model.CornerStyle
import com.example.model.GlassStyle
import com.example.model.StudioThemePreset
import com.example.model.TextSizeScale
import com.example.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.studioDataStore: DataStore<Preferences> by preferencesDataStore(name = "pdf_krushna_prefs")

class PreferencesRepository(private val context: Context) {

    private val favoritesKey = stringSetPreferencesKey("favorite_tool_ids")
    private val recentsKey = stringPreferencesKey("recent_tool_ids_csv")
    private val themeModeKey = stringPreferencesKey("theme_mode")
    private val themePresetKey = stringPreferencesKey("studio_theme_preset_v2")
    private val languageKey = stringPreferencesKey("app_language")

    // iPhone Appearance Studio keys
    private val glassStyleKey = stringPreferencesKey("appearance_glass_style")
    private val cornerStyleKey = stringPreferencesKey("appearance_corner_style")
    private val textSizeScaleKey = stringPreferencesKey("appearance_text_scale")
    private val dynamicIslandKey = booleanPreferencesKey("appearance_dynamic_island")
    private val ambientAuraKey = booleanPreferencesKey("appearance_ambient_aura")
    private val hapticsKey = booleanPreferencesKey("appearance_haptics")

    val favoriteToolIds: Flow<Set<String>> = context.studioDataStore.data.map { prefs ->
        prefs[favoritesKey] ?: setOf("org_merge", "to_photos_pdf", "cmp_extreme", "stp_watermark_diag", "flt_dark_mode")
    }

    val recentToolIds: Flow<List<String>> = context.studioDataStore.data.map { prefs ->
        val raw = prefs[recentsKey].orEmpty()
        if (raw.isBlank()) emptyList() else raw.split(",").filter { it.isNotBlank() }
    }

    val themeMode: Flow<ThemeMode> = context.studioDataStore.data.map { prefs ->
        when (prefs[themeModeKey]) {
            ThemeMode.LIGHT.name -> ThemeMode.LIGHT
            ThemeMode.DARK.name -> ThemeMode.DARK
            else -> ThemeMode.SYSTEM
        }
    }

    val themePreset: Flow<StudioThemePreset> = context.studioDataStore.data.map { prefs ->
        StudioThemePreset.fromId(prefs[themePresetKey])
    }

    val appearanceConfig: Flow<AppearanceConfig> = context.studioDataStore.data.map { prefs ->
        AppearanceConfig(
            glassStyle = GlassStyle.fromId(prefs[glassStyleKey]),
            cornerStyle = CornerStyle.fromId(prefs[cornerStyleKey]),
            textSizeScale = TextSizeScale.fromId(prefs[textSizeScaleKey]),
            showDynamicIsland = prefs[dynamicIslandKey] ?: true,
            ambientAuraEnabled = prefs[ambientAuraKey] ?: true,
            hapticsEnabled = prefs[hapticsKey] ?: true
        )
    }

    val appLanguage: Flow<AppLanguage> = context.studioDataStore.data.map { prefs ->
        when (prefs[languageKey]) {
            AppLanguage.MARATHI.name -> AppLanguage.MARATHI
            else -> AppLanguage.ENGLISH
        }
    }

    suspend fun toggleFavorite(toolId: String) {
        context.studioDataStore.edit { prefs ->
            val current = (prefs[favoritesKey] ?: setOf("org_merge", "to_photos_pdf", "cmp_extreme", "stp_watermark_diag", "flt_dark_mode")).toMutableSet()
            if (!current.add(toolId)) {
                current.remove(toolId)
            }
            prefs[favoritesKey] = current
        }
    }

    suspend fun recordRecentTool(toolId: String) {
        context.studioDataStore.edit { prefs ->
            val current = prefs[recentsKey].orEmpty().split(",").filter { it.isNotBlank() && it != toolId }
            val updated = (listOf(toolId) + current).take(12)
            prefs[recentsKey] = updated.joinToString(",")
        }
    }

    suspend fun cycleThemeMode() {
        context.studioDataStore.edit { prefs ->
            val next = when (prefs[themeModeKey]) {
                ThemeMode.LIGHT.name -> ThemeMode.DARK
                ThemeMode.DARK.name -> ThemeMode.SYSTEM
                else -> ThemeMode.LIGHT
            }
            prefs[themeModeKey] = next.name
        }
    }

    suspend fun setThemePreset(preset: StudioThemePreset) {
        context.studioDataStore.edit { prefs ->
            prefs[themePresetKey] = preset.id
        }
    }

    suspend fun setGlassStyle(style: GlassStyle) {
        context.studioDataStore.edit { prefs -> prefs[glassStyleKey] = style.id }
    }

    suspend fun setCornerStyle(style: CornerStyle) {
        context.studioDataStore.edit { prefs -> prefs[cornerStyleKey] = style.id }
    }

    suspend fun setTextSizeScale(scale: TextSizeScale) {
        context.studioDataStore.edit { prefs -> prefs[textSizeScaleKey] = scale.id }
    }

    suspend fun setShowDynamicIsland(enabled: Boolean) {
        context.studioDataStore.edit { prefs -> prefs[dynamicIslandKey] = enabled }
    }

    suspend fun setAmbientAuraEnabled(enabled: Boolean) {
        context.studioDataStore.edit { prefs -> prefs[ambientAuraKey] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.studioDataStore.edit { prefs -> prefs[hapticsKey] = enabled }
    }

    suspend fun resetAppearanceDefaults() {
        context.studioDataStore.edit { prefs ->
            prefs[themePresetKey] = StudioThemePreset.MOCHA_SLATE_LIQUID.id
            prefs[glassStyleKey] = GlassStyle.LIQUID_IOS.id
            prefs[cornerStyleKey] = CornerStyle.IPHONE_SQUIRCLE.id
            prefs[textSizeScaleKey] = TextSizeScale.STANDARD.id
            prefs[dynamicIslandKey] = true
            prefs[ambientAuraKey] = true
            prefs[hapticsKey] = true
        }
    }

    suspend fun toggleLanguage() {
        context.studioDataStore.edit { prefs ->
            val next = if (prefs[languageKey] == AppLanguage.MARATHI.name) {
                AppLanguage.ENGLISH
            } else {
                AppLanguage.MARATHI
            }
            prefs[languageKey] = next.name
        }
    }
}
