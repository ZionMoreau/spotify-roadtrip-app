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
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener


class MainViewModel(private val settingsManager: SettingsManager) : ViewModel() {
    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val context = (this[APPLICATION_KEY] as Context)
                MainViewModel(SettingsManager(context))
            }
        }
    }

    private val _currentSession = mutableStateOf<RoadtripSession?>(null)
    val currentSession: State<RoadtripSession?> = _currentSession

    private val _userPlaylists = mutableStateOf<List<Playlist>>(emptyList())
    val userPlaylists: State<List<Playlist>> = _userPlaylists

    private val _isLoggedIn = mutableStateOf(false)
    val isLoggedIn: State<Boolean> = _isLoggedIn

    private val _currentTrack = mutableStateOf<TrackItem?>(null)
    val currentTrack: State<TrackItem?> = _currentTrack

    private val _userName = mutableStateOf("Guest")
    val userName: State<String> = _userName

    private val _toastMessage= mutableStateOf<String?>(null)
    val toastMessage: State<String?> = _toastMessage

    fun clearToast(){
        _toastMessage.value = null
    }

    private val _searchResults = mutableStateOf<List<TrackItem>>(emptyList())
    val searchResults: State<List<TrackItem>> = _searchResults

    private var accessToken: String? = null
    private var lastAddedTrackUri: String? = null
    private var isHost: Boolean = false
    private val spotifyService = Retrofit.Builder()
        .baseUrl("https://api.spotify.com/")
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(SpotifyAPIService::class.java)

    val isDarkMode = mutableStateOf(true)
    var activeRoomId: String? = null
    val addSongThreshold = mutableStateOf(70)



    init {
        viewModelScope.launch {
            settingsManager.isDarkMode.collect { savedIsDark ->
                isDarkMode.value = savedIsDark
            }
        }
        viewModelScope.launch {
            settingsManager.addSongThreshold.collect { threshold ->
                addSongThreshold.value = threshold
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

    fun searchTracks(query: String) {
        val token = accessToken ?: return
        viewModelScope.launch {
            try {
                val response = spotifyService.searchTracks("Bearer $token", query)
                if (response.isSuccessful) {
                    _searchResults.value = response.body()?.tracks?.items ?: emptyList()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
    fun addToQueue(track: TrackItem) {
        val roomID = activeRoomId ?: return
        if (isHost) {
            viewModelScope.launch {
                val response = spotifyService.addItemToQueue("Bearer $accessToken", track.uri)
                if (response.isSuccessful) {
                    _toastMessage.value = "Added ${track.name} to queue!"
                    fetchQueue()
                }
            }
        } else {
            val requestsRef = FirebaseDatabase.getInstance().getReference("sessions")
                .child(roomID)
                .child("requests")
            requestsRef.push().setValue(track)
            _toastMessage.value = "Song requested!"
        }
    }

    fun startRequestSelector(roomId: String) {
        if (!isHost) return
        val requestsRef = FirebaseDatabase.getInstance().getReference("sessions")
            .child(roomId)
            .child("requests")

        requestsRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                snapshot.children.forEach { request ->
                    val track = request.getValue(TrackItem::class.java)
                    if (track != null) {
                        viewModelScope.launch {
                            try {
                                val response = spotifyService.addItemToQueue("Bearer $accessToken", track.uri)
                                if (response.isSuccessful) {
                                    // Once added to the Host's Spotify, remove the request
                                    request.ref.removeValue()
                                    fetchQueue()
                                }
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        }
                    }
                }
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }

    fun updateAddSongThreshold(newThreshold: Int) {
        viewModelScope.launch {
            settingsManager.saveAddSongThreshold(newThreshold)
        }
    }

    fun onLoggedIn(token: String) {
        accessToken = token
        _isLoggedIn.value = true
        fetchUserProfile()
        fetchUserPlaylist()
        startPolling()
    }

    private fun fetchUserProfile() {
        val token = accessToken ?: return
        viewModelScope.launch {
            try {
                val response = spotifyService.getCurrentUserProfile("Bearer $token")
                if(response.isSuccessful){
                    _userName.value = response.body()?.display_name ?: "Guest"
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
    private fun startPolling() {
        viewModelScope.launch {
            while (true) {
                fetchCurrentTrack()
                if(isHost){
                    fetchQueue()
                }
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
                if (isHost && activeRoomId != null) {
                    val sessionRef = FirebaseDatabase.getInstance().getReference("sessions")
                        .child(activeRoomId!!)
                    sessionRef.child("currentTrack").setValue(newTrack)
                }
                if (activeRoomId == null || isHost) {
                    if (newTrack != null && newTrack != _currentTrack.value) {
                        clearVotes()
                        lastAddedTrackUri = null
                    }
                    _currentTrack.value = newTrack
                }
            }
        } catch (e: Exception) {e.printStackTrace()}
    }

    private fun clearVotes() {
        val roomId = activeRoomId ?: return
        FirebaseDatabase.getInstance().getReference("sessions")
            .child(roomId)
            .child("votes")
            .removeValue()
    }

    fun hostRoadtrip(context: Context, userName: String) {
        val roomId = generateRoomId()
        isHost = true
        activeRoomId = roomId
        startRequestSelector(roomId)
        val sessionRef = FirebaseDatabase.getInstance().getReference("sessions").child(roomId)
        val userId = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
        val newSession = RoadtripSession(roomId = roomId, hostName = userName, members = mapOf(userId to userName))
        sessionRef.setValue(newSession).addOnSuccessListener {
            val memberRef = sessionRef.child("members").child(userId)
            memberRef.setValue(userName)
            memberRef.onDisconnect().removeValue()
        }



        sessionRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val session = snapshot.getValue(RoadtripSession::class.java)
                _currentSession.value = session
                val track = currentTrack.value
                val playlist = defaultPlaylist.value

                val currentSession = _currentSession.value
                if (currentSession != null && track != null && playlist != null) {
                    val totalMembers = currentSession.memberCount
                    if (totalMembers > 0) {
                        val percentageOfRoom = (currentSession.likes.toFloat() / totalMembers) * 100
                        if (percentageOfRoom >= addSongThreshold.value && lastAddedTrackUri != track.uri) {
                            lastAddedTrackUri = track.uri
                            addTrackToSpotify(playlist.id, track.uri, track.name)
                        }
                    }
                }
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun addTrackToSpotify(playlistId: String, trackUri: String, trackName: String) {
        val token = accessToken ?: return
        viewModelScope.launch {
            try {
                val response = spotifyService.addTrackToPlaylist("Bearer $token", playlistId, trackUri)
                if(response.isSuccessful){
                    _toastMessage.value = "Added $trackName to playlist!"
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun vote(context: Context, roomId: String, isLike: Boolean) {
        val userId = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
        val database = FirebaseDatabase.getInstance().getReference("sessions")
        val voteRef = database.child(roomId)
            .child("votes")
            .child(userId)

        val voteValue = if(isLike) 1 else -1
        voteRef.setValue(voteValue)
    }

    fun joinRoadTrip(context: Context, roomId: String, onResult: (Boolean) -> Unit) {
        isHost = false
        val userId = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
        val database = FirebaseDatabase.getInstance()
        val sessionRef = database.getReference("sessions").child(roomId.uppercase())

        sessionRef.get().addOnSuccessListener { snapshot ->
            if(snapshot.exists()) {
                activeRoomId = roomId.uppercase()
                val memberRef = sessionRef.child("members").child(userId)
                memberRef.setValue(_userName.value)
                memberRef.onDisconnect().removeValue()

                sessionRef.child("votes").child(userId).onDisconnect().removeValue()

                sessionRef.addValueEventListener(object : ValueEventListener {
                    override fun onDataChange(snapshot: DataSnapshot) {
                        val session = snapshot.getValue(RoadtripSession::class.java)
                        _currentSession.value = session

                        if(session?.currentTrack != null)
                            _currentTrack.value = session.currentTrack
                    }
                    override fun onCancelled(error: DatabaseError) {}
                })
                onResult(true)
            } else {
                onResult(false)
            }
        }.addOnFailureListener {
            onResult(false)
        }

    }

    private suspend fun fetchQueue() {
        val token = accessToken ?: return
        val roomId = activeRoomId ?: return
        if(!isHost) return
        try{
            val response = spotifyService.getUserQueue("Bearer $token")
            if(response.isSuccessful){
                val spotifyQueue = response.body()?.queue ?: emptyList()
                FirebaseDatabase.getInstance().getReference("sessions")
                    .child(roomId)
                    .child("queue")
                    .setValue(spotifyQueue)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

}

