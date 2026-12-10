package com.example.linceops.fakes

import com.example.linceops.data.local.AvisoCambioDao
import com.example.linceops.data.local.AvisoCambioEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeAvisoCambioDao : AvisoCambioDao {

    private val avisos = MutableStateFlow<List<AvisoCambioEntity>>(emptyList())
    private var siguienteId = 1L

    override suspend fun insertar(aviso: AvisoCambioEntity): Long {
        val id = if (aviso.id == 0L) siguienteId++ else aviso.id
        avisos.value = avisos.value + aviso.copy(id = id)
        return id
    }

    override fun observarSinLeer(): Flow<List<AvisoCambioEntity>> =
        avisos.map { lista ->
            lista.filterNot { it.leido }.sortedByDescending { it.creadoEnMillis }
        }

    override fun observarPorServicio(servicioId: String): Flow<List<AvisoCambioEntity>> =
        avisos.map { lista ->
            lista.filter { it.servicioId == servicioId }.sortedByDescending { it.creadoEnMillis }
        }

    override suspend fun obtenerPorServicio(servicioId: String): List<AvisoCambioEntity> =
        avisos.value
            .filter { it.servicioId == servicioId }
            .sortedByDescending { it.creadoEnMillis }

    override suspend fun marcarLeido(id: Long) {
        avisos.value = avisos.value.map {
            if (it.id == id) it.copy(leido = true) else it
        }
    }

    override suspend fun marcarLeidosPorServicio(servicioId: String) {
        avisos.value = avisos.value.map {
            if (it.servicioId == servicioId) it.copy(leido = true) else it
        }
    }

    fun snapshot(): List<AvisoCambioEntity> = avisos.value
}
