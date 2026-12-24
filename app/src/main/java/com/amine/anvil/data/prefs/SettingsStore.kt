package com.amine.anvil.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "anvil_settings")

class SettingsStore(private val context: Context) {

    private val gripKey = androidx.datastore.preferences.core.stringPreferencesKey("grip")
    val grip = context.dataStore.data.map { it[gripKey] ?: "Wide-Grip_Lat_Pulldown" }
    suspend fun chooseGrip(id: String) {
        context.dataStore.edit { it[gripKey] = id }
    }

    val restSeconds: Flow<Int> =
        context.dataStore.data.map { it[REST_SECONDS] ?: DEFAULT_REST_SECONDS }

    val autoStartRest: Flow<Boolean> =
        context.dataStore.data.map { it[AUTO_START_REST] ?: true }

    val keepScreenOn: Flow<Boolean> =
        context.dataStore.data.map { it[KEEP_SCREEN_ON] ?: true }

    suspend fun setRestSeconds(value: Int) {
        context.dataStore.edit { it[REST_SECONDS] = value.coerceIn(15, 600) }
    }

    suspend fun setAutoStartRest(value: Boolean) {
        context.dataStore.edit { it[AUTO_START_REST] = value }
    }

    suspend fun setKeepScreenOn(value: Boolean) {
        context.dataStore.edit { it[KEEP_SCREEN_ON] = value }
    }

    companion object {
        const val DEFAULT_REST_SECONDS = 150
        private val REST_SECONDS = intPreferencesKey("rest_seconds")
        private val AUTO_START_REST = booleanPreferencesKey("auto_start_rest")
        private val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
    }
}
