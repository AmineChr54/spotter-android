package com.amine.anvil.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.amine.anvil.domain.Gear
import com.amine.anvil.domain.PULLDOWN
import com.amine.anvil.domain.gearDefaults
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "anvil_settings")

class SettingsStore(private val context: Context) {

    private val gripKey = androidx.datastore.preferences.core.stringPreferencesKey("grip")
    /** Planned lift id to the version you do. Stored as "slot=version". */
    val swaps: Flow<Map<String, String>> = context.dataStore.data.map { prefs ->
        // Before 2.2 only the pulldown grip could be changed.
        listOfNotNull(prefs[gripKey]?.let { PULLDOWN to it }).toMap() +
            prefs[SWAPS].orEmpty().associate { it.substringBefore("=") to it.substringAfter("=") }
    }
    /** Clothes and pocket weights, with your corrections. */
    val gear: Flow<List<Gear>> = context.dataStore.data.map { prefs ->
        val own = prefs[GEAR].orEmpty().associate { it.substringBefore("=") to it.substringAfter("=").toInt() }
        gearDefaults.map { it.copy(grams = own[it.name] ?: it.grams) }
    }
    suspend fun setGearGrams(name: String, grams: Int) {
        context.dataStore.edit { prefs ->
            prefs[GEAR] = prefs[GEAR].orEmpty().filterNot { it.startsWith("$name=") }.toSet() + "$name=${grams.coerceIn(0, 30_000)}"
        }
    }

    /** Strict means the coach never suggests assisted pull-ups. */
    val strictPullups: Flow<Boolean> = context.dataStore.data.map { it[STRICT_PULLUPS] ?: true }
    suspend fun setStrictPullups(value: Boolean) {
        context.dataStore.edit { it[STRICT_PULLUPS] = value }
    }
    /** Everything the coach needs to know about how you do a lift. */
    val style: Flow<Pair<Map<String, String>, Boolean>> = combine(swaps, strictPullups) { swaps, strict -> swaps to strict }

    suspend fun chooseVariant(slot: String, id: String) {
        context.dataStore.edit { prefs ->
            prefs[SWAPS] = prefs[SWAPS].orEmpty().filterNot { it.startsWith("$slot=") }.toSet() + "$slot=$id"
        }
    }

    val restSeconds: Flow<Int> =
        context.dataStore.data.map { it[REST_SECONDS] ?: DEFAULT_REST_SECONDS }

    val autoStartRest: Flow<Boolean> =
        context.dataStore.data.map { it[AUTO_START_REST] ?: true }

    val keepScreenOn: Flow<Boolean> =
        context.dataStore.data.map { it[KEEP_SCREEN_ON] ?: true }

    val headphoneChime: Flow<Boolean> =
        context.dataStore.data.map { it[HEADPHONE_CHIME] ?: true }

    /** Off until chosen: it interrupts whatever app is open. */
    val openAfterRest: Flow<Boolean> =
        context.dataStore.data.map { it[OPEN_AFTER_REST] ?: false }

    suspend fun setHeadphoneChime(value: Boolean) {
        context.dataStore.edit { it[HEADPHONE_CHIME] = value }
    }

    suspend fun setOpenAfterRest(value: Boolean) {
        context.dataStore.edit { it[OPEN_AFTER_REST] = value }
    }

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
        private val HEADPHONE_CHIME = booleanPreferencesKey("headphone_chime")
        private val GEAR = stringSetPreferencesKey("gear_grams")
        private val SWAPS = stringSetPreferencesKey("swaps")
        private val STRICT_PULLUPS = booleanPreferencesKey("strict_pullups")
        private val OPEN_AFTER_REST = booleanPreferencesKey("open_after_rest")
    }
}
