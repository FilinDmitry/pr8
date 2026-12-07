package com.example.pr8.data

import androidx.room.TypeConverter

class Converters {
    @TypeConverter
    fun sexToString(sex: Sex): String = sex.name

    @TypeConverter
    fun stringToSex(value: String): Sex = Sex.valueOf(value)
}