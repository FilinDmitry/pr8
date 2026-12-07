package com.example.pr8.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "enclosures")
data class Enclosure(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val area: Double
)