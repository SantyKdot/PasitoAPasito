package com.example.practica05.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RegistroPasosDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(registro: RegistroPasos)

    @Query("SELECT * FROM registro_pasos WHERE uid = :uid AND fecha = :fecha LIMIT 1")
    suspend fun obtenerDelDia(uid: String, fecha: String): RegistroPasos?

    @Query("SELECT * FROM registro_pasos WHERE uid = :uid ORDER BY fecha DESC")
    fun historial(uid: String): Flow<List<RegistroPasos>>

    @Query("SELECT * FROM registro_pasos WHERE uid = :uid AND sincronizado = 0")
    suspend fun pendientes(uid: String): List<RegistroPasos>

    @Query("UPDATE registro_pasos SET sincronizado = 1 WHERE id = :id")
    suspend fun marcarSincronizado(id: Long)
}