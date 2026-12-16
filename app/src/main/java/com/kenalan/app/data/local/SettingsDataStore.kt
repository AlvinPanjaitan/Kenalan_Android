package com.kenalan.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.kenalan.app.domain.model.StampAudience
import com.kenalan.app.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "kenalan_settings"
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val STAMP_AUDIENCE = stringPreferencesKey("stamp_audience")
    }

    val themeMode: Flow<ThemeMode> = context.settingsDataStore.data.map { prefs ->
        val raw = prefs[Keys.THEME_MODE]
        if (raw == null) ThemeMode.LIGHT else ThemeMode.fromKey(raw)
    }

    val defaultStampAudience: Flow<StampAudience> = context.settingsDataStore.data.map { prefs ->
        StampAudience.fromKey(prefs[Keys.STAMP_AUDIENCE])
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.key
        }
    }

    suspend fun setDefaultStampAudience(audience: StampAudience) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.STAMP_AUDIENCE] = audience.key
        }
    }
}
