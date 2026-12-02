package com.example.grandliftbarbell.data.local

import androidx.room.TypeConverter
import java.time.Instant

/** `Instant` <-> epoch milisaniye. Enum'lar sütunlarda ad olarak tutulur, bkz. [Mappers]. */
class Converters {

    @TypeConverter
    fun toEpochMilli(instant: Instant?): Long? = instant?.toEpochMilli()

    @TypeConverter
    fun toInstant(epochMilli: Long?): Instant? = epochMilli?.let(Instant::ofEpochMilli)
}
