package com.example.votify

import com.google.firebase.database.Exclude

data class RoadtripSession(
    val roomId: String = "",
    val hostName: String = "",
    val members: Map<String, String> = emptyMap(),
    val votes: Map<String, Int> = emptyMap(),
    val queue: List<TrackItem> = emptyList(),
    val currentTrack: TrackItem? = null
) {
    @get:Exclude
    val memberCount: Int get() = members.size

    @get:Exclude
    val likes: Int get() = votes.values.count {it == 1}

    @get:Exclude
    val dislikes: Int get() = votes.values.count {it == -1}
}
