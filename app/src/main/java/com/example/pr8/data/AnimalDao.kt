package com.example.pr8.data

import androidx.room.Dao
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AnimalDao : BaseDao<Animal> {

    @Query("SELECT * FROM animals")
    suspend fun getAll(): List<Animal>

    @Query("SELECT * FROM animals WHERE id = :id")
    suspend fun getById(id: Long): Animal?

    // Особый запрос: животные старше заданного возраста
    @Query("SELECT * FROM animals WHERE age > :minAge ORDER BY age DESC")
    suspend fun olderThan(minAge: Int): List<Animal>

    @Query("SELECT * FROM animals WHERE species = :species ORDER BY age DESC")
    suspend fun findBySpecies(species: String): List<Animal>

    // Один из запросов возвращает Flow
    @Query("SELECT * FROM animals WHERE age > :minAge ORDER BY age DESC")
    fun observeOlderThan(minAge: Int): Flow<List<Animal>>

    @Query("SELECT COUNT(*) FROM animals")
    suspend fun count(): Int
}