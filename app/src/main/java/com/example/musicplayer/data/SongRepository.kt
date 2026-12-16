package com.example.musicplayer.data

import com.example.musicplayer.model.Song

object SongRepository {
    // Демо-треки. Замени URL на свои или добавь больше.
    val songs = listOf(
        Song(
            id = "song_1",
            title = "Демо трек 1",
            artist = "Исполнитель A",
            album = "Альбом X",
            audioUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3",
            coverUrl = "https://picsum.photos/seed/album1/600/600"
        ),
        Song(
            id = "song_2",
            title = "Демо трек 2",
            artist = "Исполнитель B",
            album = "Альбом Y",
            audioUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-2.mp3",
            coverUrl = "https://picsum.photos/seed/album2/600/600"
        ),
        Song(
            id = "song_3",
            title = "Демо трек 3",
            artist = "Исполнитель C",
            album = "Альбом Z",
            audioUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-3.mp3",
            coverUrl = "https://picsum.photos/seed/album3/600/600"
        )
    )
}
