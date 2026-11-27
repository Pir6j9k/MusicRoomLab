package com.example.musicroomlab

import android.util.Log
import androidx.room.withTransaction
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.take
import kotlin.system.measureTimeMillis

class Console(private val db: AppDatabase) {

    private val tag = "ROOM_LAB"

    private val artistDao = db.artistDao()
    private val trackDao = db.trackDao()

    // Выполнение списка текстовых команд
    suspend fun run(script: List<String>) {

        for (line in script) {

            Log.d(tag, "> $line")

            try {
                execute(line)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(tag, "Ошибка: ${e.message}")
            }
        }

        Log.d(tag, "Выполнение сценария завершено")
    }

    // Определение команды
    private suspend fun execute(line: String) {

        val text = line.trim()

        val command = text.substringBefore(" ")
        val args = text.substringAfter(" ", "").trim()

        when (command) {

            "add" -> add(args)

            "addmany" -> addMany(args)

            "update" -> update(args)

            "delete" -> delete(args)

            "list" -> list(args)

            "find" -> find(args)

            "stat" -> stat(args)

            "join" -> join(args)

            "benchmark" -> benchmark()

            else -> error("Неизвестная команда")
        }
    }

    // Разделение аргументов символом |
    private fun fields(
        value: String,
        expected: Int
    ): List<String> {

        val parts = value.split("|").map { it.trim() }

        require(parts.size == expected) {
            "Неверное количество аргументов"
        }

        return parts
    }

    // Проверка корректности ID
    private fun parseId(value: String): Long {

        val id = value.toLongOrNull()
            ?: error("ID должен быть целым числом")

        require(id > 0) {
            "ID должен быть больше нуля"
        }

        return id
    }

    // Проверка рейтинга
    private fun parseRating(value: String): Double {

        val rating = value.toDoubleOrNull()
            ?: error("Рейтинг должен быть числом")

        require(rating in 0.0..10.0) {
            "Рейтинг должен быть от 0 до 10"
        }

        return rating
    }

    // Создание объекта Track из аргументов
    private fun parseTrack(
        parts: List<String>
    ): Track {

        val artistId = parseId(parts[0])
        val title = parts[1]

        val seconds = parts[2].toIntOrNull()
            ?: error("Длительность должна быть числом")

        val rating = parseRating(parts[3])

        require(title.isNotBlank()) {
            "Название трека не может быть пустым"
        }

        require(seconds > 0) {
            "Длительность должна быть больше нуля"
        }

        return Track(
            artistId = artistId,
            title = title,
            seconds = seconds,
            rating = rating
        )
    }

    // Команда add
    private suspend fun add(args: String) {

        val type = args.substringBefore(" ")
        val data = args.substringAfter(" ", "")

        when (type) {

            "artist" -> {

                val parts = fields(data, 2)

                val name = parts[0]
                val genre = Genre.valueOf(
                    parts[1].uppercase()
                )

                require(name.isNotBlank()) {
                    "Имя исполнителя не может быть пустым"
                }

                val artist = Artist(
                    name = name,
                    genre = genre
                )

                val id = artistDao.insert(artist)

                Log.d(
                    tag,
                    "Исполнитель добавлен. ID: $id"
                )
            }

            "track" -> {

                val track = parseTrack(fields(data, 4))

                val id = trackDao.insert(track)

                Log.d(
                    tag,
                    "Трек добавлен. ID: $id"
                )
            }

            else -> error(
                "Используйте add artist или add track"
            )
        }
    }

    // Команда addmany.
    // Массовое добавление в одной транзакции.
    private suspend fun addMany(args: String) {

        val ids = db.withTransaction {

            args.split(";").map { record ->

                val track = parseTrack(
                    fields(record, 4)
                )

                trackDao.insert(track)
            }
        }

        Log.d(
            tag,
            "Транзакция выполнена. Добавлено: ${ids.size}"
        )

        Log.d(tag, "ID треков: $ids")
    }

    // Команда update
    private suspend fun update(args: String) {

        val parts = fields(args, 5)

        val id = parseId(parts[0])

        val oldTrack = trackDao.getById(id)
            ?: error("Трек с ID $id не найден")

        val newTrack = parseTrack(
            parts.drop(1)
        ).copy(id = oldTrack.id)

        val count = trackDao.update(newTrack)

        Log.d(tag, "Обновлено записей: $count")
    }

    // Команда delete
    private suspend fun delete(args: String) {

        // Дополнительная возможность:
        // удаление исполнителя с его треками.
        if (args.startsWith("artist ")) {

            val id = parseId(
                args.removePrefix("artist ").trim()
            )

            val artist = artistDao.getById(id)
                ?: error("Исполнитель с ID $id не найден")

            artistDao.delete(artist)

            Log.d(
                tag,
                "Исполнитель $id удалён вместе с треками"
            )

        } else {

            val id = parseId(args)

            val track = trackDao.getById(id)
                ?: error("Трек с ID $id не найден")

            trackDao.delete(track)

            Log.d(tag, "Трек $id удалён")
        }
    }

    // Команда list.
    // Использование filter, sortedBy и map.
    private suspend fun list(args: String) {

        val minRating = if (args.isBlank()) {
            0.0
        } else {
            parseRating(args)
        }

        Log.d(tag, "--- ИСПОЛНИТЕЛИ ---")

        artistDao.getAll()
            .sortedBy { it.name }
            .map {
                "${it.id}: ${it.name}, ${it.genre}"
            }
            .forEach {
                Log.d(tag, it)
            }

        Log.d(tag, "--- ТРЕКИ ---")

        val result = trackDao.getAll()

            // Фильтрация
            .filter { it.rating >= minRating }

            // Сортировка
            .sortedBy { it.title }

            // Преобразование в строки
            .map {
                "${it.id}: ${it.title}, " +
                        "${it.seconds} сек., " +
                        "рейтинг ${it.rating}"
            }

        result.forEach {
            Log.d(tag, it)
        }

        Log.d(tag, "Количество треков: ${result.size}")
    }

    // Команда find.
    // Два способа поиска.
    private suspend fun find(args: String) {

        val type = args.substringBefore(" ")
        val data = args.substringAfter(" ", "")

        when (type) {

            // Поиск по названию с использованием Flow
            "title" -> {

                require(data.isNotBlank()) {
                    "Введите название трека"
                }

                val kotlinResult = trackDao.getAll()
                    .filter { it.title == data }

                // Подписываемся на Flow и получаем
                // первое актуальное состояние таблицы.
                trackDao.findByTitle(data)
                    .take(1)
                    .collect { sqlResult ->

                        check(kotlinResult == sqlResult) {
                            "Результаты поиска отличаются"
                        }

                        Log.d(
                            tag,
                            "Flow: найдено ${sqlResult.size}"
                        )

                        sqlResult.forEach {
                            Log.d(tag, it.toString())
                        }
                    }
            }

            // Особый запрос варианта №12
            "artist" -> {

                val parts = fields(data, 2)

                val artistId = parseId(parts[0])
                val minRating = parseRating(parts[1])

                // Способ 1: фильтрация средствами Kotlin
                val kotlinResult = trackDao.getAll()
                    .filter {
                        it.artistId == artistId &&
                                it.rating >= minRating
                    }

                // Способ 2: фильтрация средствами SQL
                val sqlResult = trackDao.findByArtistRating(
                    artistId,
                    minRating
                )

                Log.d(
                    tag,
                    "Kotlin: найдено ${kotlinResult.size}"
                )

                Log.d(
                    tag,
                    "SQL: найдено ${sqlResult.size}"
                )

                check(kotlinResult == sqlResult) {
                    "Результаты поиска отличаются"
                }

                sqlResult.forEach {
                    Log.d(tag, it.toString())
                }
            }

            else -> error(
                "Используйте find title или find artist"
            )
        }
    }

    // Команда stat
    private suspend fun stat(args: String) {

        val minRating = if (args.isBlank()) {
            0.0
        } else {
            parseRating(args)
        }

        val stats = trackDao.getStats(minRating)

        val minutes = stats.totalSeconds / 60
        val seconds = stats.totalSeconds % 60

        Log.d(tag, "--- СТАТИСТИКА ---")

        Log.d(
            tag,
            "Количество треков: ${stats.trackCount}"
        )

        Log.d(
            tag,
            "Общая длительность: ${stats.totalSeconds} сек."
        )

        Log.d(
            tag,
            "Длительность: $minutes мин. $seconds сек."
        )

        Log.d(
            tag,
            "Средний рейтинг: ${stats.averageRating}"
        )
    }

    // Команда join
    private suspend fun join(args: String) {

        val minRating = if (args.isBlank()) {
            0.0
        } else {
            parseRating(args)
        }

        val result = trackDao.getTracksWithArtists(
            minRating
        )

        Log.d(tag, "--- РЕЗУЛЬТАТ JOIN ---")

        result.forEach {

            Log.d(
                tag,
                "${it.trackId}: ${it.artistName} — " +
                        "${it.title}, ${it.seconds} сек., " +
                        "рейтинг ${it.rating}"
            )
        }
    }

    // Сравнение производительности
    private suspend fun benchmark() {

        val artists = artistDao.getAll()

        require(artists.isNotEmpty()) {
            "Сначала добавьте исполнителей"
        }

        val artistId = artists.first().id

        val minRating = 7.0

        // Генерация 1000 дополнительных записей
        val testTracks = List(1000) { index ->

            Track(
                artistId = artists[
                    index % artists.size
                ].id,

                title = "Test Track ${index + 1}",

                seconds = 120 + index % 200,

                rating = (index % 11).toDouble()
            )
        }

        // Добавление тестовых данных
        db.withTransaction {
            trackDao.insertAll(testTracks)
        }

        Log.d(
            tag,
            "Добавлено 1000 тестовых треков"
        )

        Log.d(
            tag,
            "Всего записей: ${trackDao.getAll().size}"
        )

        // Предварительные запросы для прогрева
        repeat(3) {

            trackDao.getAll().filter {
                it.artistId == artistId &&
                        it.rating >= minRating
            }

            trackDao.findByArtistRating(
                artistId,
                minRating
            )
        }

        val kotlinTimes = mutableListOf<Long>()
        val sqlTimes = mutableListOf<Long>()

        // Десять измерений для каждого способа
        repeat(10) {

            var kotlinResult = emptyList<Track>()
            var sqlResult = emptyList<Track>()

            val kotlinTime = measureTimeMillis {

                kotlinResult = trackDao.getAll()
                    .filter {
                        it.artistId == artistId &&
                                it.rating >= minRating
                    }
            }

            val sqlTime = measureTimeMillis {

                sqlResult = trackDao.findByArtistRating(
                    artistId,
                    minRating
                )
            }

            check(kotlinResult == sqlResult) {
                "Результаты запросов не совпадают"
            }

            kotlinTimes.add(kotlinTime)
            sqlTimes.add(sqlTime)
        }

        val kotlinAverage = kotlinTimes.average()
        val sqlAverage = sqlTimes.average()

        Log.d(tag, "--- BENCHMARK ---")

        Log.d(
            tag,
            "Kotlin, замеры: $kotlinTimes"
        )

        Log.d(
            tag,
            "SQL, замеры: $sqlTimes"
        )

        Log.d(
            tag,
            "Kotlin: $kotlinAverage мс"
        )

        Log.d(
            tag,
            "SQL: $sqlAverage мс"
        )

        when {

            kotlinAverage > sqlAverage ->
                Log.d(tag, "SQL показал лучший результат")

            kotlinAverage < sqlAverage ->
                Log.d(tag, "Kotlin показал лучший результат")

            else ->
                Log.d(tag, "Результаты равны")
        }
    }
}