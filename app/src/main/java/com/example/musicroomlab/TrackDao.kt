package com.example.musicroomlab

import androidx.room.Dao
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackDao : BaseDao<Track> {

    // Получение всех треков
    @Query("SELECT * FROM tracks ORDER BY id")
    suspend fun getAll(): List<Track>

    // Получение трека по ID
    @Query("SELECT * FROM tracks WHERE id = :id")
    suspend fun getById(id: Long): Track?

    // Запрос №1: поиск по названию.
    // Flow позволяет наблюдать за изменениями.
    @Query("""
        SELECT * FROM tracks
        WHERE title = :title
        ORDER BY id
    """)
    fun findByTitle(title: String): Flow<List<Track>>

    // Запрос №2: специальный запрос варианта 12.
    // Треки исполнителя с рейтингом не ниже заданного.
    @Query("""
        SELECT * FROM tracks
        WHERE artistId = :artistId
          AND rating >= :minRating
        ORDER BY id
    """)
    suspend fun findByArtistRating(
        artistId: Long,
        minRating: Double
    ): List<Track>

    // Запрос №3: агрегатная статистика
    @Query("""
        SELECT
            COUNT(*) AS trackCount,
            COALESCE(SUM(seconds), 0) AS totalSeconds,
            COALESCE(AVG(rating), 0.0) AS averageRating
        FROM tracks
        WHERE rating >= :minRating
    """)
    suspend fun getStats(
        minRating: Double
    ): TrackStats

    // Запрос №4: объединение двух таблиц
    @Query("""
        SELECT
            tracks.id AS trackId,
            tracks.title AS title,
            artists.name AS artistName,
            tracks.seconds AS seconds,
            tracks.rating AS rating
        FROM tracks
        INNER JOIN artists
            ON tracks.artistId = artists.id
        WHERE tracks.rating >= :minRating
        ORDER BY tracks.id
    """)
    suspend fun getTracksWithArtists(
        minRating: Double
    ): List<TrackWithArtist>
}