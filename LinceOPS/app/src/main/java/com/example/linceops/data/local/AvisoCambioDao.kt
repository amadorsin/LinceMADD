package com.example.linceops.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AvisoCambioDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertar(aviso: AvisoCambioEntity): Long

    @Query("SELECT * FROM avisos_cambio WHERE leido = 0 ORDER BY creadoEnMillis DESC")
    fun observarSinLeer(): Flow<List<AvisoCambioEntity>>

    @Query("SELECT * FROM avisos_cambio WHERE servicioId = :servicioId ORDER BY creadoEnMillis DESC")
    fun observarPorServicio(servicioId: String): Flow<List<AvisoCambioEntity>>

    @Query("SELECT * FROM avisos_cambio WHERE servicioId = :servicioId ORDER BY creadoEnMillis DESC")
    suspend fun obtenerPorServicio(servicioId: String): List<AvisoCambioEntity>

    @Query("UPDATE avisos_cambio SET leido = 1 WHERE id = :id")
    suspend fun marcarLeido(id: Long)

    @Query("UPDATE avisos_cambio SET leido = 1 WHERE servicioId = :servicioId")
    suspend fun marcarLeidosPorServicio(servicioId: String)
}
