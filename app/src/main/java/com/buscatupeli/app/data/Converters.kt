package com.buscatupeli.app.data

import androidx.room.TypeConverter

class Converters {
    @TypeConverter
    fun signalFromString(value: String?): Signal? =
        value?.let { runCatching { Signal.valueOf(it) }.getOrNull() }

    @TypeConverter
    fun signalToString(signal: Signal?): String? = signal?.name
}
