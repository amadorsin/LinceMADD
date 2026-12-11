package com.example.linceops.viewmodel

import com.example.linceops.fakes.FakeBackendApi
import com.example.linceops.fakes.FakeServicioDao
import com.example.linceops.fakes.FakeSouthboundApi
import com.example.linceops.fakes.MainDispatcherRule
import com.example.linceops.model.EstadoServicio
import com.example.linceops.repository.ServiceRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class DashboardKpiViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun crearViewModel(): ServiceViewModel {
        val dao = FakeServicioDao()
        val repository = ServiceRepository(
            dao = dao,
            backendApi = FakeBackendApi(),
            southboundApi = FakeSouthboundApi()
        )
        return ServiceViewModel(dao = dao, repository = repository)
    }

    @Test
    fun kpiPendientes_dejaSoloElFiltroPendienteYLimpiaLosDemas() {
        val viewModel = crearViewModel()
        viewModel.filtrarPorOficina("PUQ")
        viewModel.filtrarPorStatusPL("OK")

        viewModel.verServiciosDesdeDashboard(EstadoServicio.PENDIENTE)

        val estado = viewModel.uiState.value
        assertEquals(EstadoServicio.PENDIENTE, estado.filtroEstado)
        assertNull(estado.filtroOficina)
        assertNull(estado.filtroStatusPL)
        assertNull(estado.filtroFecha)
    }

    @Test
    fun kpiActivos_quitaTodosLosFiltros() {
        val viewModel = crearViewModel()
        viewModel.filtrarPorEstado(EstadoServicio.FINALIZADO)
        viewModel.filtrarPorOficina("SCL")

        viewModel.verServiciosDesdeDashboard(null)

        val estado = viewModel.uiState.value
        assertNull(estado.filtroEstado)
        assertNull(estado.filtroOficina)
    }
}
