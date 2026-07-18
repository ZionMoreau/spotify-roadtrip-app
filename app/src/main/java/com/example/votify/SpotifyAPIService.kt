package com.example.votify

import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface SpotifyAPIService {
    @GET("v1/me/player/currently-playing")
    suspend fun getCurrentlyPlaying(
        @Header("Authorization") token: String
    ) : Response<CurrentlyPlayingResponse>

    @GET("v1/me/playlists")
    suspend fun getUserPlaylists(
        @Header("Authorization") token: String
    ) : Response<PlaylistsResponse>

    @GET("v1/me")
    suspend fun getCurrentUserProfile(
        @Header("Authorization") token: String) : Response<SpotifyUserResponse>

    @POST("v1/playlists/{playlistId}/tracks")
    suspend fun addTrackToPlaylist(
        @Header("Authorization") token: String,
        @Path("playlistId") playlistId: String,
        @Query("uris") uris: String
    ) : Response<Unit>

    @GET("v1/search")
    suspend fun searchTracks(
        @Header("Authorization") token: String,
        @Query("q") query: String,
        @Query("type") type: String = "track",
        @Query("limit") limit: Int = 10,
    ) : Response<SearchResponse>

    @POST("v1/me/player/queue")
    suspend fun addItemToQueue(
        @Header("Authorization") token: String,
        @Query("uri") uri: String
    ): Response<Unit>

    @GET("v1/me/player/queue")
    suspend fun getUserQueue(
        @Header("Authorization") token: String
    ): Response<QueueResponse>
}

data class QueueResponse(
    val currently_playing: TrackItem? = null,
    val queue: List<TrackItem> = emptyList()
)

data class SearchResponse(val tracks: TrackList)
data class TrackList(val items: List<TrackItem>)

data class SpotifyUserResponse(
    val display_name: String? = null,
    val id:String = ""
)

data class CurrentlyPlayingResponse(
    val item: TrackItem?
)

data class TrackItem(
    val name: String = "",
    val album: Album = Album(),
    val artists: List<Artist> = emptyList(),
    val uri: String = ""
)

data class Artist(
    val name: String = ""
)

data class Album(
    val images: List<SpotifyImage> = emptyList()
)

data class SpotifyImage(
    val url: String = "",
    val height: Int = 0,
    val width: Int = 0
)

data class Playlist(
    val id: String = "",
    val name: String = "",
    val description: String? = "",
    val images: List<SpotifyImage>? = null
)

data class PlaylistsResponse(
    val items: List<Playlist> = emptyList()
)
