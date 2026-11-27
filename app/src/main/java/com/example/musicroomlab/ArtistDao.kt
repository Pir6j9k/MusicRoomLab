package com.example.musicroomlab

import androidx.room.Dao
import androidx.room.Query

@Dao
interface ArtistDao : BaseDao<Artist> {

    // Получение всех исполнителей
    @Query("SELECT * FROM artists ORDER BY id")
    suspend fun getAll(): List<Artist>

    // Получение исполнителя по ID
    @Query("SELECT * FROM artists WHERE id = :id")
    suspend fun getById(id: Long): Artist?
}