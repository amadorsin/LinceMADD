package com.example.linceops.viewmodel

import com.example.linceops.data.local.AvisoCambioEntity
import com.example.linceops.fakes.FakeAvisoCambioDao
import com.example.linceops.fakes.FakeBackendApi
import com.example.linceops.fakes.FakeServicioDao
import com.example.linceops.fakes.FakeSouthboundApi
import com.example.linceops.fakes.MainDispatcherRule
import com.example.linceops.repository.ServiceRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AvisoCambioViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun esperar(timeoutMs: Long = 5_000, condicion: () -> Boolean) {
        val limite = System.currentTimeMillis() + timeoutMs
        while (!condicion() && System.currentTimeMillis() < limite) {
            Thread.sleep(10)
        }
        assertTrue("Condición no alcanzada en $timeoutMs ms", condicion())
    }

    @Test
    fun avisosSinLeerSeExponenYSeMarcanComoLeidos() = runBlocking {
        val dao = FakeServicioDao()
        val avisoDao = FakeAvisoCambioDao()
        avisoDao.insertar(
            AvisoCambioEntity(
                servicioId = "100",
                resumen = "HORA: 09:00→10:30",
                creadoEnMillis = 10L
            )
        )
        val repository = ServiceRepository(
            dao = dao,
            backendApi = FakeBackendApi(),
            southboundApi = FakeSouthboundApi(),
            avisoCambioDao = avisoDao
        )

        val viewModel = ServiceViewModel(
            dao = dao,
            avisoCambioDao = avisoDao,
            repository = repository
        )

        esperar { viewModel.uiState.value.avisosSinLeer.size == 1 }
        val aviso = viewModel.uiState.value.avisosSinLeer.single()
        assertEquals("100", aviso.servicioId)

        viewModel.marcarAvisoLeido(aviso.id)

        esperar { viewModel.uiState.value.avisosSinLeer.isEmpty() }
        assertTrue(viewModel.uiState.value.avisosSinLeer.isEmpty())
    }

    @Test
    fun avisosSinLeerSeMantienenAlCerrarSesionYVolverAEntrar() = runBlocking {
        val dao = FakeServicioDao()
        val avisoDao = FakeAvisoCambioDao()
        avisoDao.insertar(
            AvisoCambioEntity(
                servicioId = "100",
                resumen = "CONDUCTOR: Juan→Pedro",
                creadoEnMillis = 20L
            )
        )
        val repository = ServiceRepository(
            dao = dao,
            backendApi = FakeBackendApi(),
            southboundApi = FakeSouthboundApi(),
            avisoCambioDao = avisoDao
        )
        val viewModel = ServiceViewModel(
            dao = dao,
            avisoCambioDao = avisoDao,
            repository = repository
        )

        esperar { viewModel.uiState.value.avisosSinLeer.size == 1 }

        viewModel.cerrarSesion()

        assertEquals(null, viewModel.uiState.value.usuarioLogueado)
        assertEquals(1, viewModel.uiState.value.avisosSinLeer.size)
        assertEquals("100", viewModel.uiState.value.avisosSinLeer.single().servicioId)
    }
}
