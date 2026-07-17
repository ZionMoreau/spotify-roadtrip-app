package com.example.votify

data class RoadtripSession(
    val roomId: String = "",
    val hostName: String = "",
    val memberCount: Int = 1,
    val likes: Int = 0,
    val dislikes: Int = 0,
    val queue: List<TrackItem> = emptyList()
)