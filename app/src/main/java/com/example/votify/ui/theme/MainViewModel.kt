package com.example.votify.ui.theme

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.votify.Playlist
import com.example.votify.SettingsManager
import com.example.votify.SpotifyAPIService
import com.example.votify.TrackItem
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import android.content.Context
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import com.example.votify.RoadtripSession
import com.example.votify.generateRoomId
import com.google.firebase.database.FirebaseDatabase
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import android.provider.Settings


class MainViewModel(private val settingsManager: SettingsManager) : ViewModel() {
    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val context = (this[APPLICATION_KEY] as Context)
                MainViewModel(SettingsManager(context))
            }
        }
    }
    private val _userPlaylists = mutableStateOf<List<Playlist>>(emptyList())
    val userPlaylists: State<List<Playlist>> = _userPlaylists

    private val _isLoggedIn = mutableStateOf(false)
    val isLoggedIn: State<Boolean> = _isLoggedIn

    private val _currentTrack = mutableStateOf<TrackItem?>(null)
    val currentTrack: State<TrackItem?> = _currentTrack

    private var accessToken: String? = null
    private val spotifyService = Retrofit.Builder()
        .baseUrl("https://api.spotify.com/")
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(SpotifyAPIService::class.java)

    val isDarkMode = mutableStateOf(true)
    var activeRoomId: String? = null



    init {
        viewModelScope.launch {
            settingsManager.isDarkMode.collect { savedIsDark ->
                isDarkMode.value = savedIsDark
            }
        }
        viewModelScope.launch {
            settingsManager.defaultPlaylistId.collect { savedId ->
                if(savedId != null) {
                    val found = userPlaylists.value.find { it.id == savedId }
                    if (found != null) {
                        defaultPlaylist.value = found
                    }
                }

            }
        }
    }
    val defaultPlaylist = mutableStateOf<Playlist?>(null)

    fun toggleTheme() {
        val newValue = !isDarkMode.value
        isDarkMode.value = newValue
        viewModelScope.launch {
            settingsManager.saveTheme(newValue)
        }
    }

    fun onLoggedIn(token: String) {
        accessToken = token
        _isLoggedIn.value = true
        startPolling()
    }

    private fun startPolling() {
        viewModelScope.launch {
            while (true) {
                fetchCurrentTrack()
                delay(10000)
            }
        }
    }


    fun fetchUserPlaylist() {
        val token = accessToken ?: return
        viewModelScope.launch {
            try {
                val response = spotifyService.getUserPlaylists("Bearer $token")
                if (response.isSuccessful) {
                    val items = response.body()?.items ?: emptyList()
                    _userPlaylists.value = items

                    viewModelScope.launch {
                        val savedId = settingsManager.defaultPlaylistId.first()
                        defaultPlaylist.value = items.find { it.id == savedId }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun selectPlaylist(playlist: Playlist) {
        defaultPlaylist.value = playlist
        viewModelScope.launch {
            settingsManager.saveDefaultPlaylist(playlist.id)
        }
    }

    private suspend fun fetchCurrentTrack() {
        val token = accessToken ?: return
        try {
            val response = spotifyService.getCurrentlyPlaying("Bearer $token")
            if (response.isSuccessful) {
                val newTrack = response.body()?.item
                if(newTrack != null && newTrack != _currentTrack.value) {
                    clearVotes()
                }
                _currentTrack.value = response.body()?.item
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun clearVotes() {
        val roomId = activeRoomId ?: return
        FirebaseDatabase.getInstance().getReference("sessions")
            .child(roomId)
            .child("votes")
            .removeValue()
    }

    fun hostRoadtrip(userName : String) {
        val roomId = generateRoomId()
        activeRoomId = roomId
        val database = FirebaseDatabase.getInstance().getReference("sessions")
        val newSession = RoadtripSession(roomId, userName)
        database.child(roomId).setValue(newSession)
            .addOnSuccessListener {

            }
    }

    fun vote(context: Context, roomId: String, isLike: Boolean) {
        val userId = android.provider.Settings.Secure.getString(
            context.contentResolver,
            android.provider.Settings.Secure.ANDROID_ID
        )

        val database = FirebaseDatabase.getInstance().getReference("sessions")
        val voteRef = database.child(roomId)
            .child("votes")
            .child(userId)

        val voteValue = if(isLike) 1 else -1
        voteRef.setValue(voteValue)
    }
}

