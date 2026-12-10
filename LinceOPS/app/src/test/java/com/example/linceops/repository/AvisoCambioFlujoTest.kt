package com.example.linceops.repository

import com.example.linceops.fakes.FakeAvisoCambioDao
import com.example.linceops.fakes.FakeBackendApi
import com.example.linceops.fakes.FakeServicioDao
import com.example.linceops.fakes.FakeSouthboundApi
import com.example.linceops.model.EstadoServicio
import com.example.linceops.model.Servicio
import com.example.linceops.network.dto.ServicioDto
import com.example.linceops.utils.RESUMEN_REASIGNACION
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AvisoCambioFlujoTest {

    private fun servicio(
        fecha: String = "2026-11-20",
        hora: String = "09:00",
        pickup: String = "Hotel",
        dropoff: String = "Aeropuerto",
        pasajeros: Int = 1
    ) = Servicio(
        id = "100",
        titulo = "Traslado",
        origenDestino = "Hotel -> Aeropuerto",
        fecha = fecha,
        hora = hora,
        pickup = pickup,
        dropoff = dropoff,
        estado = EstadoServicio.PENDIENTE,
        pasajeros = pasajeros
    )

    private fun dto(
        fecha: String = "2026-11-20",
        hora: String = "09:00",
        pickup: String = "Hotel",
        dropoff: String = "Aeropuerto"
    ) = ServicioDto(
        id = 100,
        descripcion = "Traslado",
        fecha = fecha,
        horaPickup = hora,
        pickup = pickup,
        dropoff = dropoff
    )

    @Test
    fun sincronizacionDetectaCambiosYPersisteAviso() = runBlocking {
        val dao = FakeServicioDao().apply { guardarServicio(servicio()) }
        val avisoDao = FakeAvisoCambioDao()
        val southbound = FakeSouthboundApi().apply {
            servicios = listOf(dto(fecha = "2026-11-21", hora = "10:30"))
        }
        val repository = ServiceRepository(
            dao = dao,
            backendApi = FakeBackendApi(),
            southboundApi = southbound,
            avisoCambioDao = avisoDao,
            ahora = { 123L }
        )

        val (lista, esOffline) = repository.obtenerServicios(usuarioId = "A301")

        assertFalse(esOffline)
        assertEquals(1, lista.size)
        val avisos = avisoDao.snapshot()
        assertEquals(1, avisos.size)
        val aviso = avisos.single()
        assertEquals("100", aviso.servicioId)
        assertEquals(123L, aviso.creadoEnMillis)
        assertFalse(aviso.leido)
        assertTrue(aviso.resumen.contains("FECHA"))
        assertTrue(aviso.resumen.contains("HORA"))
    }

    @Test
    fun sincronizacionSinCambiosNoPersisteAvisos() = runBlocking {
        val dao = FakeServicioDao().apply { guardarServicio(servicio()) }
        val avisoDao = FakeAvisoCambioDao()
        val southbound = FakeSouthboundApi().apply { servicios = listOf(dto()) }
        val repository = ServiceRepository(
            dao = dao,
            backendApi = FakeBackendApi(),
            southboundApi = southbound,
            avisoCambioDao = avisoDao,
            ahora = { 123L }
        )

        repository.obtenerServicios(usuarioId = "A301")

        assertTrue(avisoDao.snapshot().isEmpty())
    }

    @Test
    fun reasignacionPersisteAvisoConResumenTecnico() = runBlocking {
        val dao = FakeServicioDao().apply { guardarServicio(servicio()) }
        val avisoDao = FakeAvisoCambioDao()
        val repository = ServiceRepository(
            dao = dao,
            backendApi = FakeBackendApi(),
            southboundApi = FakeSouthboundApi(),
            avisoCambioDao = avisoDao,
            ahora = { 456L }
        )

        val resultado = repository.reasignarServicio("100")

        assertTrue(resultado.isSuccess)
        val aviso = avisoDao.snapshot().single()
        assertEquals(RESUMEN_REASIGNACION, aviso.resumen)
        assertEquals(456L, aviso.creadoEnMillis)
    }

    @Test
    fun marcarAvisoLeidoLoRetiraDelFlujoDeNoLeidos() = runBlocking {
        val dao = FakeServicioDao()
        val avisoDao = FakeAvisoCambioDao()
        val repository = ServiceRepository(
            dao = dao,
            backendApi = FakeBackendApi(),
            southboundApi = FakeSouthboundApi(),
            avisoCambioDao = avisoDao
        )
        avisoDao.insertar(
            com.example.linceops.data.local.AvisoCambioEntity(
                servicioId = "100",
                resumen = "HORA: 09:00→10:30",
                creadoEnMillis = 1L
            )
        )

        val pendientes = repository.observarAvisosSinLeer().first()
        assertEquals(1, pendientes.size)

        repository.marcarAvisoLeido(pendientes.single().id)

        assertTrue(repository.observarAvisosSinLeer().first().isEmpty())
        assertEquals(1, repository.obtenerHistorialAvisos("100").size)
    }
}
