package com.example.linceops.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "avisos_cambio")
data class AvisoCambioEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val servicioId: String,
    val resumen: String,
    val creadoEnMillis: Long,
    val leido: Boolean = false
)
