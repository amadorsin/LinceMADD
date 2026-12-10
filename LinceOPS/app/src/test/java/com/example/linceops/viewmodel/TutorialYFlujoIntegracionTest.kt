package com.example.linceops.viewmodel

import com.example.linceops.fakes.FakeBackendApi
import com.example.linceops.fakes.FakeHitoPendienteDao
import com.example.linceops.fakes.FakeServicioDao
import com.example.linceops.fakes.FakeSouthboundApi
import com.example.linceops.fakes.MainDispatcherRule
import com.example.linceops.model.EstadoServicio
import com.example.linceops.model.RolUsuario
import com.example.linceops.model.TutorialStepsProvider
import com.example.linceops.network.dto.AsignacionDto
import com.example.linceops.network.dto.OficinaDto
import com.example.linceops.network.dto.PersonaRefDto
import com.example.linceops.network.dto.ServicioDto
import com.example.linceops.repository.ServiceRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class TutorialYFlujoIntegracionTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var dao: FakeServicioDao
    private lateinit var hitoDao: FakeHitoPendienteDao
    private lateinit var backend: FakeBackendApi
    private lateinit var southbound: FakeSouthboundApi
    private lateinit var viewModel: ServiceViewModel

    @Before
    fun setUp() {
        dao = FakeServicioDao()
        hitoDao = FakeHitoPendienteDao()
        backend = FakeBackendApi()
        southbound = FakeSouthboundApi()
        val repository = ServiceRepository(
            dao = dao,
            hitoPendienteDao = hitoDao,
            backendApi = backend,
            southboundApi = southbound
        )
        viewModel = ServiceViewModel(
            dao = dao,
            hitoPendienteDao = hitoDao,
            repository = repository
        )
    }

    @Test
    fun tutorialStepsProvider_entregaPasosEspecificosParaCadaRol() {
        RolUsuario.entries.forEach { rol ->
            val pasos = TutorialStepsProvider.obtenerPasosParaRol(rol)
            assertEquals(4, pasos.size)
            assertTrue(pasos.all { it.tituloRes != 0 && it.descripcionRes != 0 })
        }
    }

    @Test
    fun flujoCompleto_loginAceptarCheckInBitacoraYCheckOut() = runBlocking {
        southbound.servicios = listOf(
            ServicioDto(
                id = 300,
                codigo = "SRV-300",
                srv = "TR",
                tipo = "TRANSFER",
                fecha = "2026-12-10",
                horaPickup = "10:00",
                descripcion = "Traslado Puerto Montt",
                pickup = "Hotel",
                dropoff = "Aeropuerto",
                oficina = OficinaDto(codigo = "PUX"),
                asignacion = AsignacionDto(statusPL = "RQ"),
                transportista = PersonaRefDto(id = 20)
            )
        )

        viewModel.iniciarSesion("driver@linceops.cl")
        val usuario = viewModel.uiState.value.usuarioLogueado
        assertNotNull(usuario)
        assertEquals(RolUsuario.CONDUCTOR, usuario?.rol)
        assertEquals(1, viewModel.uiState.value.servicios.size)

        viewModel.confirmarServicio("300")
        assertEquals(EstadoServicio.CONFIRMADO, viewModel.obtenerServicio("300")?.estado)

        viewModel.registrarCheckIn("300", -41.47, -72.94)
        assertEquals(EstadoServicio.EN_CURSO, viewModel.obtenerServicio("300")?.estado)

        viewModel.registrarBitacora(
            servicioId = "300",
            categoria = "Ruta",
            descripcion = "Pasajeros a bordo sin novedades"
        )
        assertEquals(1, viewModel.obtenerServicio("300")?.bitacoras?.size)

        viewModel.registrarCheckOut("300", -41.43, -73.09)
        assertEquals(EstadoServicio.FINALIZADO, viewModel.obtenerServicio("300")?.estado)
        assertNull(viewModel.uiState.value.error)
    }
}