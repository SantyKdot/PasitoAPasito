package com.example.practica05.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "registro_pasos",
    indices = [Index(value = ["uid", "fecha"], unique = true)]
)
data class RegistroPasos(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uid: String,            // id del usuario en Firebase
    val usuario: String,        // nombre de usuario
    val fecha: String,          // formato yyyy-MM-dd
    val pasos: Int,
    val actualizadoEn: Long,    // para resolver conflictos (gana el más reciente)
    val sincronizado: Boolean = false
)