package com.example.musicroomlab

import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    // Проверочный сценарий из 23 команд
    private val script = listOf(

        "add artist Queen|ROCK",
        "add artist Daft Punk|ELECTRONIC",
        "add artist Adele|POP",

        "add track 1|Bohemian Rhapsody|354|9.8",
        "add track 2|Get Lucky|245|9.0",

        "addmany 1|We Will Rock You|122|8.8;" +
                "1|Radio Ga Ga|343|8.5",

        "add track 3|Hello|295|9.2",

        "list",

        "find title Bohemian Rhapsody",

        "find artist 1|8.5",

        "stat",

        "join",

        "update 3|1|We Will Rock You|210|9.2",

        "delete 4",

        "delete artist 3",

        // Ошибочные команды
        "add artist |ROCK",

        "update 99999|1|Unknown Track|180|7.0",

        "delete 99999",

        "add track 99999|Unknown Artist Track|180|8.0",

        // Проверка отката транзакции
        "addmany 2|Rollback Track|100|5.0;" +
                "2|Invalid Track|-5|8.0",

        // Итоговая проверка
        "list",

        "stat",

        "join"
    )

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        val db = AppDatabase.getDatabase(this)
        val console = Console(db)

        // Простой вертикальный интерфейс
        val layout = LinearLayout(this).apply {

            orientation = LinearLayout.VERTICAL

            setPadding(40, 80, 40, 40)
        }

        val title = TextView(this).apply {

            text = "Музыкальный плеер\nПрактическая работа Room"

            textSize = 24f
        }

        val status = TextView(this).apply {

            text = "Подготовка базы данных..."

            textSize = 16f

            setPadding(0, 24, 0, 24)
        }

        val runButton = Button(this).apply {
            text = "Запустить проверку"
        }

        val benchmarkButton = Button(this).apply {
            text = "Тест производительности"
        }

        layout.addView(title)
        layout.addView(status)
        layout.addView(runButton)
        layout.addView(benchmarkButton)

        setContentView(layout)

        // Запуск операции в корутине
        fun launchTask(task: suspend () -> Unit) {

            runButton.isEnabled = false
            benchmarkButton.isEnabled = false

            status.text = "Выполнение..."

            lifecycleScope.launch {

                try {

                    // Работа с базой вне UI-потока
                    withContext(Dispatchers.IO) {
                        task()
                    }

                    status.text =
                        "Готово. Проверьте Logcat."

                } catch (e: CancellationException) {

                    throw e

                } catch (e: Exception) {

                    Log.e("ROOM_LAB", e.message ?: "Ошибка")

                    status.text = "Ошибка: ${e.message}"

                } finally {

                    runButton.isEnabled = true
                    benchmarkButton.isEnabled = true
                }
            }
        }

        // Открываем базу для Database Inspector
        launchTask {
            db.artistDao().getAll()
        }

        // Кнопка запуска основного сценария
        runButton.setOnClickListener {

            launchTask {

                check(
                    db.artistDao().getAll().isEmpty() &&
                            db.trackDao().getAll().isEmpty()
                ) {
                    "Для повторной проверки очистите данные приложения"
                }

                console.run(script)
            }
        }

        // Кнопка тестирования производительности
        benchmarkButton.setOnClickListener {

            launchTask {

                console.run(
                    listOf("benchmark")
                )
            }
        }
    }
}