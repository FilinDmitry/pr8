package com.example.pr8.data

import androidx.room.Dao
import androidx.room.Query

@Dao
interface EnclosureDao : BaseDao<Enclosure> {

    @Query("SELECT * FROM enclosures")
    suspend fun getAll(): List<Enclosure>

    @Query("SELECT * FROM enclosures WHERE id = :id")
    suspend fun getById(id: Long): Enclosure?

    // Агрегат для stat: средний возраст в вольере
    @Query("SELECT AVG(a.age) FROM animals a WHERE a.enclosureId = :enclosureId")
    suspend fun averageAge(enclosureId: Long): Double?

    // Запрос с JOIN
    @Query(
        """SELECT e.title AS enclosureTitle, a.name AS animalName, a.species, a.age
           FROM enclosures e JOIN animals a ON e.id = a.enclosureId
           ORDER BY e.title, a.age DESC"""
    )
    suspend fun joinWithAnimals(): List<EnclosureWithAnimal>
}

data class EnclosureWithAnimal(
    val enclosureTitle: String,
    val animalName: String,
    val species: String,
    val age: Int
)