package com.stockbot.paper.ui

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * The swipe-direction view preference ("Left is next" by default, or "Right is next"). Purely local, in the same DataStore file as the theme
 * and the connection settings; no repository, network or contract code reads it.
 */
class SwipePreferenceStore(private val dataStore: DataStore<Preferences>) {
    /** True when a swipe to the left goes to the next card. */
    val nextIsLeft: Flow<Boolean> = dataStore.data.map { it[KEY] ?: true }

    suspend fun set(nextIsLeft: Boolean) {
        dataStore.edit { it[KEY] = nextIsLeft }
    }

    private companion object {
        val KEY = booleanPreferencesKey("swipe_next_is_left")
    }
}
