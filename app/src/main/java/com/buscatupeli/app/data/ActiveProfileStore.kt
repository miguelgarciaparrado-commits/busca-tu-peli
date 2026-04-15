package com.buscatupeli.app.data

import android.content.Context
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "busca-tu-peli-prefs")

/**
 * Persiste qué perfil está activo actualmente en este dispositivo.
 * Un único valor: el id del perfil seleccionado (o -1 si ninguno).
 */
class ActiveProfileStore(private val context: Context) {

    private val key = longPreferencesKey("active_profile_id")

    val idFlow: Flow<Long> = context.dataStore.data.map { it[key] ?: NONE }

    suspend fun current(): Long = idFlow.first()

    suspend fun set(id: Long) {
        context.dataStore.edit { it[key] = id }
    }

    suspend fun clear() {
        context.dataStore.edit { it.remove(key) }
    }

    companion object {
        const val NONE = -1L
    }
}
