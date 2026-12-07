package com.example.pr8.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "animals",
    foreignKeys = [
        ForeignKey(
            entity = Enclosure::class,
            parentColumns = ["id"],
            childColumns = ["enclosureId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["enclosureId"])]
)
data class Animal(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val enclosureId: Long,
    val species: String,
    val name: String,
    val age: Int,
    val sex: Sex
)