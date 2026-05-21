package com.example.pokedex.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "app_settings")

enum class SortOrder {
    BY_ID, BY_NAME,
    BY_HP, BY_ATTACK, BY_DEFENSE,
    BY_SPECIAL_ATTACK, BY_SPECIAL_DEFENSE, BY_SPEED
}

@Singleton
class AppPreferences @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val SORT_ORDER = stringPreferencesKey("sort_order")
        val ACTIVE_PROFILE_ID = longPreferencesKey("active_profile_id")

        const val LIST_CACHE_TTL_MS = 3 * 60 * 60 * 1000L
        const val DETAIL_CACHE_TTL_MS = 24 * 60 * 60 * 1000L
    }

    val darkTheme: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[DARK_THEME] ?: false
    }

    val sortOrder: Flow<SortOrder> = context.dataStore.data.map { prefs ->
        SortOrder.entries.find { it.name == prefs[SORT_ORDER] } ?: SortOrder.BY_ID
    }

    val activeProfileId: Flow<Long?> = context.dataStore.data.map { prefs ->
        prefs[ACTIVE_PROFILE_ID]?.takeIf { it > 0 }
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.dataStore.edit { prefs -> prefs[DARK_THEME] = enabled }
    }

    suspend fun setSortOrder(order: SortOrder) {
        context.dataStore.edit { prefs -> prefs[SORT_ORDER] = order.name }
    }

    suspend fun setActiveProfileId(profileId: Long?) {
        context.dataStore.edit { prefs ->
            if (profileId != null) prefs[ACTIVE_PROFILE_ID] = profileId
            else prefs.remove(ACTIVE_PROFILE_ID)
        }
    }
}