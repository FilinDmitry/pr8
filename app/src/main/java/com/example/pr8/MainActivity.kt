package com.example.pr8

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.example.pr8.data.AppDatabase
import com.example.pr8.data.Console

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val script = listOf(
            // наполнение
            "add enclosure Саванна 120.5",
            "add enclosure Аквариум 80",
            "add enclosure Джунгли 200",
            "add animal 1 Лев Симба 12 MALE",
            "add animal 1 Тигр Амур 6 FEMALE",
            "add animal 2 Акула Молния 8 MALE",
            "add animal 3 Попугай Кеша 2 MALE",
            "addmany animal 2 Зебра Полоска 4 FEMALE 2 Зебра Тень 9 MALE 1 Жираф Шея 11 FEMALE",
            "addmany enclosure Пустыня 60 Ночь 45",
            // просмотр, изменение, выборки
            "list",
            "update animal 2 1 Тигр Амур 7 FEMALE",
            "update enclosure 3 Джунгли_расширены 250",
            "delete animal 4",
            "find age 7",
            "stat avg 1",
            "stat count",
            "join",
            // ошибочные команды
            "delete enclosure 999",          // несуществующий id
            "delete animal 555",             // несуществующий id
            "update animal 777 1 Волк Серый 5 MALE", // несуществующий id
            "add animal 999 Волк Серый 5 MALE",      // нарушение внешнего ключа
            "add enclosure 99.9",            // пустое имя
            "add animal 1 Тигр 5 MALE",      // пустое имя (не хватает аргументов)
            "foobar",                        // неизвестная команда
            "benchmark"
        )

        lifecycleScope.launch(Dispatchers.IO) {
            Console(AppDatabase.get(this@MainActivity)).run(script)
        }
    }
}