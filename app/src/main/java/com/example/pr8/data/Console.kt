package com.example.pr8.data

import android.util.Log
import androidx.room.withTransaction
import kotlinx.coroutines.flow.first
import kotlin.system.measureTimeMillis

class Console(private val db: AppDatabase) {

    private val tag = "ROOM_LAB"
    private val enclosures get() = db.enclosureDao()
    private val animals get() = db.animalDao()

    suspend fun run(script: List<String>) {
        // Подписка на Flow: снимок до выполнения скрипта
        val snapshot = animals.observeOlderThan(10).first()
        Log.d(tag, "Flow: животных старше 10 лет — ${snapshot.size}: ${snapshot.joinToString { it.name }}")

        for (line in script) {
            Log.d(tag, "> $line")
            try {
                execute(line)
            } catch (e: Exception) {
                Log.e(tag, "Ошибка: ${e.message}")
            }
        }
    }

    private suspend fun execute(line: String) {
        val parts = line.trim().split(" ").filter { it.isNotEmpty() }
        when (parts.getOrNull(0)?.lowercase()) {
            "add" -> add(parts)
            "addmany" -> addMany(parts)
            "update" -> update(parts)
            "delete" -> delete(parts)
            "list" -> list()
            "find" -> find(parts)
            "stat" -> stat(parts)
            "join" -> join()
            "benchmark" -> benchmark()
            else -> Log.d(tag, "Неизвестная команда: '$line'")
        }
    }

    // add: способ 1 — BaseDao.insert
    private suspend fun add(parts: List<String>) {
        when (parts.getOrNull(1)) {
            "enclosure" -> {
                val args = parts.drop(2)
                if (args.size < 2) error("пустое имя вольера или нет площади")
                val area = args.last().toDoubleOrNull()
                    ?: error("площадь должна быть числом: '${args.last()}'")
                val title = args.dropLast(1).joinToString(" ")
                val id = enclosures.insert(Enclosure(title = title, area = area))
                Log.d(tag, "OK: вольер id=$id '$title', $area м²")
            }
            "animal" -> {
                val animal = parseAnimal(parts.drop(2))
                requireEnclosure(animal.enclosureId)
                val id = animals.insert(animal)
                Log.d(tag, "OK: животное id=$id '${animal.name}' (${animal.species})")
            }
            else -> error("add требует 'enclosure' или 'animal'")
        }
    }

    // addmany: массовое добавление в одной транзакции
    private suspend fun addMany(parts: List<String>) {
        when (parts.getOrNull(1)) {
            "enclosure" -> {
                val args = parts.drop(2)
                if (args.size < 2 || args.size % 2 != 0)
                    error("нужны пары 'название площадь'")
                val list = args.chunked(2).map { (title, areaRaw) ->
                    if (title.isBlank()) error("пустое имя вольера")
                    val area = areaRaw.toDoubleOrNull()
                        ?: error("площадь должна быть числом: '$areaRaw'")
                    Enclosure(title = title, area = area)
                }
                db.withTransaction { enclosures.insertAll(list) }
                Log.d(tag, "OK: вольеров добавлено в транзакции — ${list.size}")
            }
            "animal" -> {
                val args = parts.drop(2)
                if (args.size < 5 || args.size % 5 != 0)
                    error("нужны группы: enclosureId species name age sex")
                val list = args.chunked(5).map { parseAnimal(it) }
                list.forEach { requireEnclosure(it.enclosureId) }
                db.withTransaction { animals.insertAll(list) }
                Log.d(tag, "OK: животных добавлено в транзакции — ${list.size}")
            }
            else -> error("addmany требует 'enclosure' или 'animal'")
        }
    }

    // update: способ 1 — BaseDao.update
    private suspend fun update(parts: List<String>) {
        when (parts.getOrNull(1)) {
            "enclosure" -> {
                val id = parts.getOrNull(2)?.toLongOrNull() ?: error("нужен id вольера")
                val existing = enclosures.getById(id) ?: error("вольер id=$id не найден")
                val args = parts.drop(3)
                if (args.size < 2) error("пустое имя вольера или нет площади")
                val area = args.last().toDoubleOrNull()
                    ?: error("площадь должна быть числом")
                enclosures.update(
                    existing.copy(title = args.dropLast(1).joinToString(" "), area = area)
                )
                Log.d(tag, "OK: вольер id=$id обновлён")
            }
            "animal" -> {
                val id = parts.getOrNull(2)?.toLongOrNull() ?: error("нужен id животного")
                val existing = animals.getById(id) ?: error("животное id=$id не найдено")
                val updated = parseAnimal(parts.drop(3), existing.id)
                requireEnclosure(updated.enclosureId)
                animals.update(updated)
                Log.d(tag, "OK: животное id=$id обновлено")
            }
            else -> error("update требует 'enclosure' или 'animal'")
        }
    }

    // delete: способ 1 — BaseDao.delete
    private suspend fun delete(parts: List<String>) {
        val id = parts.getOrNull(2)?.toLongOrNull() ?: error("нужен id")
        when (parts.getOrNull(1)) {
            "enclosure" -> {
                val existing = enclosures.getById(id) ?: error("вольер id=$id не найден")
                enclosures.delete(existing)
                Log.d(tag, "OK: вольер id=$id удалён (животные удалены каскадом)")
            }
            "animal" -> {
                val existing = animals.getById(id) ?: error("животное id=$id не найдено")
                animals.delete(existing)
                Log.d(tag, "OK: животное id=$id удалено")
            }
            else -> error("delete требует 'enclosure' или 'animal'")
        }
    }

    // list: @Query + filter / map / sortedBy
    private suspend fun list() {
        Log.d(tag, "— Вольеры —")
        enclosures.getAll()
            .sortedBy { it.title }
            .map { "Вольер #${it.id} '${it.title}', ${it.area} м²" }
            .forEach { Log.d(tag, it) }

        Log.d(tag, "— Животные —")
        animals.getAll()
            .filter { it.species.isNotBlank() }
            .sortedBy { it.name }
            .map { it.toString() }
            .forEach { Log.d(tag, it) }
    }

    // find: способ 2 — @Query с параметром
    private suspend fun find(parts: List<String>) {
        when (parts.getOrNull(1)) {
            "age" -> {
                val minAge = parts.getOrNull(2)?.toIntOrNull()
                    ?: error("нужен возраст числом")
                animals.olderThan(minAge).forEach { Log.d(tag, it.toString()) }
            }
            "species" -> {
                val species = parts.getOrNull(2) ?: error("нужен вид")
                animals.findBySpecies(species).forEach { Log.d(tag, it.toString()) }
            }
            else -> error("find требует 'age N' или 'species Вид'")
        }
    }

    // stat: способ 2 — агрегат
    private suspend fun stat(parts: List<String>) {
        when (parts.getOrNull(1)) {
            "avg" -> {
                val id = parts.getOrNull(2)?.toLongOrNull() ?: error("нужен id вольера")
                requireEnclosure(id)
                val avg = enclosures.averageAge(id)
                Log.d(
                    tag,
                    if (avg == null) "В вольере id=$id нет животных"
                    else "Средний возраст в вольере id=$id: ${"%.2f".format(avg)}"
                )
            }
            "count" -> Log.d(tag, "Всего животных: ${animals.count()}")
            else -> error("stat требует 'avg <id вольера>' или 'count'")
        }
    }

    private suspend fun join() {
        enclosures.joinWithAnimals().forEach {
            Log.d(tag, "${it.enclosureTitle}: ${it.animalName} (${it.species}, ${it.age})")
        }
    }

    // Этап 7: сравнение getAll().filter и @Query на 1000 записях
    private suspend fun benchmark() {
        val batch = (1..1000).map { i ->
            Animal(
                enclosureId = 1,
                species = "Species${i % 10}",
                name = "Animal$i",
                age = i % 20,
                sex = if (i % 2 == 0) Sex.FEMALE else Sex.MALE
            )
        }
        db.withTransaction { animals.insertAll(batch) }
        Log.d(tag, "Добавлено 1000 тестовых животных")

        val minAge = 15
        val kotlinTime = measureTimeMillis {
            val result = animals.getAll().filter { it.age > minAge }
            Log.d(tag, "Способ getAll().filter: найдено ${result.size}")
        }
        val sqlTime = measureTimeMillis {
            val result = animals.olderThan(minAge)
            Log.d(tag, "Способ @Query: найдено ${result.size}")
        }
        Log.d(tag, "Время getAll().filter: $kotlinTime мс; время @Query: $sqlTime мс")
    }

    private fun parseAnimal(args: List<String>, id: Long = 0): Animal {
        if (args.size < 5) error("нужно: enclosureId species name age sex (пустое имя?)")
        val enclosureId = args[0].toLongOrNull() ?: error("enclosureId должен быть числом")
        val name = args[2]
        if (name.isBlank()) error("пустое имя животного")
        val age = args[3].toIntOrNull() ?: error("возраст должен быть числом")
        val sex = try {
            Sex.valueOf(args[4].uppercase())
        } catch (e: IllegalArgumentException) {
            error("пол должен быть MALE или FEMALE")
        }
        return Animal(id = id, enclosureId = enclosureId, species = args[1], name = name, age = age, sex = sex)
    }

    private suspend fun requireEnclosure(id: Long) {
        enclosures.getById(id) ?: error("вольер id=$id не существует (нарушение внешнего ключа)")
    }
}