package com.example.musicroomlab

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "tracks",

    foreignKeys = [
        ForeignKey(
            entity = Artist::class,
            parentColumns = ["id"],
            childColumns = ["artistId"],
            onDelete = ForeignKey.CASCADE
        )
    ],

    indices = [
        Index(value = ["artistId"])
    ]
)
data class Track(

    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    val artistId: Long,

    val title: String,

    val seconds: Int,

    val rating: Double
)