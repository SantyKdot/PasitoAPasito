package com.example.practica05.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "ajustes")

class Preferencias(private val context: Context) {

    private val META = intPreferencesKey("meta_diaria")
    private val ULTIMO_USUARIO = stringPreferencesKey("ultimo_usuario")

    val metaDiaria: Flow<Int> = context.dataStore.data.map { it[META] ?: 6000 }
    val ultimoUsuario: Flow<String> = context.dataStore.data.map { it[ULTIMO_USUARIO] ?: "" }

    suspend fun guardarMeta(meta: Int) {
        context.dataStore.edit { it[META] = meta }
    }

    suspend fun guardarUltimoUsuario(usuario: String) {
        context.dataStore.edit { it[ULTIMO_USUARIO] = usuario }
    }

    // Foto de perfil pendiente de subir a la nube (una marca por usuario)
    suspend fun marcarFotoPendiente(uid: String, pendiente: Boolean) {
        context.dataStore.edit { it[booleanPreferencesKey("foto_pendiente_$uid")] = pendiente }
    }

    suspend fun fotoPendiente(uid: String): Boolean =
        context.dataStore.data.first()[booleanPreferencesKey("foto_pendiente_$uid")] ?: false
}