package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.SurfaceStyle
import com.example.model.ThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "cadence_preferences")

class PreferencesRepository(private val context: Context) {
    private val themeKey = stringPreferencesKey("theme_preference")
    private val surfaceStyleKey = stringPreferencesKey("surface_style")
    private val reduceMotionKey = booleanPreferencesKey("reduce_motion")

    val themePreference: Flow<ThemePreference> = context.dataStore.data.map { prefs ->
        val raw = prefs[themeKey]
        runCatching { ThemePreference.valueOf(raw ?: ThemePreference.DARK.name) }
            .getOrDefault(ThemePreference.DARK)
    }

    val surfaceStyle: Flow<SurfaceStyle> = context.dataStore.data.map { prefs ->
        val raw = prefs[surfaceStyleKey]
        runCatching { SurfaceStyle.valueOf(raw ?: SurfaceStyle.FROSTED.name) }
            .getOrDefault(SurfaceStyle.FROSTED)
    }

    val reduceMotion: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[reduceMotionKey] ?: false
    }

    suspend fun setThemePreference(preference: ThemePreference) {
        context.dataStore.edit { prefs ->
            prefs[themeKey] = preference.name
        }
    }

    suspend fun setSurfaceStyle(style: SurfaceStyle) {
        context.dataStore.edit { prefs ->
            prefs[surfaceStyleKey] = style.name
        }
    }

    suspend fun setReduceMotion(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[reduceMotionKey] = enabled
        }
    }
}
