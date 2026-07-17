package com.example.votify

import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Header

interface SpotifyAPIService {
    @GET("v1/me/player/currently-playing")
    suspend fun getCurrentlyPlaying(
        @Header("Authorization") token: String
    ) : Response<CurrentlyPlayingResponse>

    @GET("v1/me/playlists")
    suspend fun getUserPlaylists(
        @Header("Authorization") token: String
    ) : Response<PlaylistsResponse>
}

data class CurrentlyPlayingResponse(
    val item: TrackItem?
)

data class TrackItem(
    val name: String,
    val album: Album,
    val artists: List<Artist>
)

data class Artist(
    val name: String
)

data class Album(
    val images: List<SpotifyImage>
)

data class SpotifyImage(
    val url: String,
    val height: Int,
    val width: Int
)

data class Playlist(
    val id: String,
    val name: String,
    val description: String?,
    val images: List<SpotifyImage>?
)

data class PlaylistsResponse(
    val items: List<Playlist>
)
