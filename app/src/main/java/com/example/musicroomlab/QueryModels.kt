package com.example.musicroomlab

// Результат агрегатного запроса
data class TrackStats(
    val trackCount: Int,
    val totalSeconds: Long,
    val averageRating: Double
)

// Результат объединения таблиц
data class TrackWithArtist(
    val trackId: Long,
    val title: String,
    val artistName: String,
    val seconds: Int,
    val rating: Double
)