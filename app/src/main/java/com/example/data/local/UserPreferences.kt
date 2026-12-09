package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.NoxszPersonality
import com.example.data.model.NoxszSpeed
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "noxsz_prefs")

class UserPreferences(private val context: Context) {

    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val SPEED_MODE = stringPreferencesKey("speed_mode")
        val PERSONALITY = stringPreferencesKey("personality")
        val CUSTOM_PERSONALITY = stringPreferencesKey("custom_personality")
        val MEMORY_ENABLED = booleanPreferencesKey("memory_enabled")
    }

    val isDarkTheme: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.DARK_THEME] ?: true
    }

    val speedMode: Flow<NoxszSpeed> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.SPEED_MODE] ?: NoxszSpeed.FAST.name
        runCatching { NoxszSpeed.valueOf(raw) }.getOrDefault(NoxszSpeed.FAST)
    }

    val personality: Flow<NoxszPersonality> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.PERSONALITY] ?: NoxszPersonality.DEFAULT.name
        runCatching { NoxszPersonality.valueOf(raw) }.getOrDefault(NoxszPersonality.DEFAULT)
    }

    val customPersonalityText: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.CUSTOM_PERSONALITY] ?: ""
    }

    val isMemoryEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.MEMORY_ENABLED] ?: true
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setSpeedMode(speed: NoxszSpeed) {
        context.dataStore.edit { it[Keys.SPEED_MODE] = speed.name }
    }

    suspend fun setPersonality(personality: NoxszPersonality) {
        context.dataStore.edit { it[Keys.PERSONALITY] = personality.name }
    }

    suspend fun setCustomPersonalityText(text: String) {
        context.dataStore.edit { it[Keys.CUSTOM_PERSONALITY] = text }
    }

    suspend fun setMemoryEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.MEMORY_ENABLED] = enabled }
    }
}
