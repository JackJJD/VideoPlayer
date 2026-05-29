package com.example.videoplayer.data

data class PlaybackRecord(
    val uri: String,
    val title: String,
    val lastPosition: Long,
    val duration: Long,
    val lastPlayedTime: Long
)
