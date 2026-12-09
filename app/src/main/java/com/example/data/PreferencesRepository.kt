package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.studioDataStore: DataStore<Preferences> by preferencesDataStore(name = "pdf_krushna_prefs")

class PreferencesRepository(private val context: Context) {

    private val favoritesKey = stringSetPreferencesKey("favorite_tool_ids")
    private val recentsKey = stringPreferencesKey("recent_tool_ids_csv")
    private val themeModeKey = stringPreferencesKey("theme_mode")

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
}
