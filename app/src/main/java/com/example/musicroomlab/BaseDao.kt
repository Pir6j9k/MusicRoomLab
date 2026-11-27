package com.example.musicroomlab

import androidx.room.Insert
import androidx.room.Update
import androidx.room.Delete
import androidx.room.OnConflictStrategy

interface BaseDao<T> {

    // Добавление одной записи
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(item: T): Long

    // Добавление нескольких записей
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(items: List<T>): List<Long>

    // Обновление записи
    @Update
    suspend fun update(item: T): Int

    // Удаление записи
    @Delete
    suspend fun delete(item: T): Int
}