package com.example.votify

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsManager(context: Context) {
    private val dataStore = context.dataStore
    val IS_DARK_MODE = booleanPreferencesKey("is_dark_mode")
    val PLAYLIST_ID = stringPreferencesKey("playlist_id")
    val ADD_SONG_THRESHOLD = intPreferencesKey("add_song_threshold")

    val isDarkMode: Flow<Boolean> = dataStore.data.map {it[IS_DARK_MODE] ?: true}
    val defaultPlaylistId: Flow<String?> = dataStore.data.map { it[PLAYLIST_ID] }

    val addSongThreshold: Flow<Int> = dataStore.data.map {it[ADD_SONG_THRESHOLD] ?: 70}

    suspend fun saveTheme(isDark: Boolean) {
        dataStore.edit {it[IS_DARK_MODE] = isDark}
    }

    suspend fun saveDefaultPlaylist(playlistId: String) {
        dataStore.edit { preferences -> preferences[PLAYLIST_ID] = playlistId }
    }

    suspend fun saveAddSongThreshold(threshold: Int) {
        dataStore.edit{it[ADD_SONG_THRESHOLD] = threshold}
    }
}
