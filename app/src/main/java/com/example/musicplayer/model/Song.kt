package com.example.musicplayer.model

data class Song(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val audioUrl: String,
    val coverUrl: String
)
