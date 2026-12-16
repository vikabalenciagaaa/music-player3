package com.example.musicplayer.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.musicplayer.model.Song

@Dao
interface SongDao {
    @Query("SELECT * FROM songs ORDER BY title ASC")
    suspend fun getAll(): List<Song>

    @Query("SELECT * FROM songs WHERE album = :album ORDER BY title ASC")
    suspend fun getByAlbum(album: String): List<Song>

    @Query("SELECT DISTINCT album FROM songs ORDER BY album ASC")
    suspend fun getAlbums(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(songs: List<Song>)

    @Query("DELETE FROM songs")
    suspend fun clear()
}
