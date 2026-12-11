package com.example.linceops.ui.screens

import com.example.linceops.network.dto.HitoDto
import com.example.linceops.network.dto.IncidenciaDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CoordinacionLogicaTest {

    private fun hito(id: Long, fecha: String, servicioId: String = "100") = HitoDto(
        id = id,
        servicioId = servicioId,
        tipo = "CHECK_IN",
        timestampRegistro = fecha
    )

    private fun incidencia(id: Long, fecha: String, servicioId: String = "100") = IncidenciaDto(
        id = id,
        servicioId = servicioId,
        motivo = "FUERA_DE_RADIO",
        fechaHora = fecha
    )

    @Test
    fun seccionCoordinacionTieneCuatroPestanasConTitulo() {
        val secciones = SeccionCoordinacion.entries

        assertEquals(4, secciones.size)
        assertEquals(
            listOf("SUPERVISION", "BITACORAS", "VUELOS", "EQUIPO"),
            secciones.map { it.name }
        )
        assertTrue(secciones.all { it.tituloRes != 0 })
    }

    @Test
    fun filtroSupervisionTodosIncluyeHitosEIncidencias() {
        val hitos = listOf(hito(1, "2026-11-20T09:00:00"), hito(2, "2026-11-19T09:00:00"))
        val incidencias = listOf(
            incidencia(3, "2026-11-21T09:00:00"),
            incidencia(4, "2026-11-18T09:00:00")
        )

        val todos = construirSupervision(hitos, incidencias, FiltroSupervision.TODOS)

        assertEquals(4, todos.size)
    }

    @Test
    fun filtroSupervisionSoloHitos() {
        val hitos = listOf(hito(1, "2026-11-20T09:00:00"))
        val incidencias = listOf(incidencia(3, "2026-11-21T09:00:00"))

        val filtrados = construirSupervision(hitos, incidencias, FiltroSupervision.HITOS)

        assertEquals(1, filtrados.size)
        assertTrue(filtrados.single() is SupervisionItem.Hito)
    }

    @Test
    fun filtroSupervisionSoloIncidencias() {
        val hitos = listOf(hito(1, "2026-11-20T09:00:00"))
        val incidencias = listOf(incidencia(3, "2026-11-21T09:00:00"))

        val filtrados = construirSupervision(hitos, incidencias, FiltroSupervision.INCIDENCIAS)

        assertEquals(1, filtrados.size)
        assertTrue(filtrados.single() is SupervisionItem.Incidencia)
    }

    @Test
    fun supervisionOrdenaPorFechaDescendenteEntreTipos() {
        val hitos = listOf(
            hito(1, "2026-11-20T09:00:00"),
            hito(2, "2026-11-18T09:00:00")
        )
        val incidencias = listOf(incidencia(3, "2026-11-21T09:00:00"))

        val ordenados = construirSupervision(hitos, incidencias, FiltroSupervision.TODOS)

        assertTrue(ordenados[0] is SupervisionItem.Incidencia)
        assertEquals("3", (ordenados[0] as SupervisionItem.Incidencia).dto.id.toString())
        assertEquals("1", (ordenados[1] as SupervisionItem.Hito).dto.id.toString())
        assertEquals("2", (ordenados[2] as SupervisionItem.Hito).dto.id.toString())
    }

    @Test
    fun identificadorCortoSeAcotaAOchoCaracteres() {
        assertEquals("-", formatearIdServicioCorto(null))
        assertEquals("-", formatearIdServicioCorto("   "))
        assertEquals("100", formatearIdServicioCorto(" 100 "))
        assertEquals("abcdefgh", formatearIdServicioCorto("abcdefgh-1234-5678"))
    }

    @Test
    fun filtroRolEquipoIncluyeVehiculos() {
        val roles = FiltroRolEquipo.entries.map { it.name }

        assertTrue(roles.contains("VEHICULOS"))
        assertEquals(listOf("TODOS", "GUIAS", "CONDUCTORES", "VEHICULOS"), roles)
    }
}
