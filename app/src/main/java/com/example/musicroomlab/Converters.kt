package com.example.musicroomlab

import androidx.room.TypeConverter

class Converters {

    // Преобразование жанра в строку
    // для сохранения в SQLite
    @TypeConverter
    fun fromGenre(genre: Genre): String {
        return genre.name
    }

    // Обратное преобразование строки в enum
    @TypeConverter
    fun toGenre(value: String): Genre {
        return Genre.valueOf(value)
    }
}