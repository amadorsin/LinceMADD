package com.example.linceops.utils

import com.example.linceops.model.EstadoServicio
import org.junit.Assert.assertEquals
import org.junit.Test

class ResumenDashboardTest {

    @Test
    fun porcentajes_casoDelPlan_14_8_6_dan_50_29_21() {
        assertEquals(listOf(50, 29, 21), porcentajesQueSuman100(listOf(14, 8, 6)))
    }

    @Test
    fun porcentajes_siempreSuman100() {
        val casos = listOf(
            listOf(1, 1, 1),
            listOf(7, 3, 1),
            listOf(10, 20, 30),
            listOf(1, 0, 0),
            listOf(33, 33, 34),
            listOf(2, 2, 3)
        )
        casos.forEach { valores ->
            assertEquals("Caso $valores", 100, porcentajesQueSuman100(valores).sum())
        }
    }

    @Test
    fun porcentajes_empateDeRestos_favoreceAlPrimero() {
        assertEquals(listOf(34, 33, 33), porcentajesQueSuman100(listOf(1, 1, 1)))
    }

    @Test
    fun porcentajes_totalCero_devuelveCeros() {
        assertEquals(listOf(0, 0, 0), porcentajesQueSuman100(listOf(0, 0, 0)))
    }

    @Test
    fun porcentajes_negativosSeTratanComoCero() {
        assertEquals(listOf(100, 0, 0), porcentajesQueSuman100(listOf(5, -3, 0)))
    }

    @Test
    fun activos_excluyeFinalizadoYRechazado() {
        val estados = listOf(
            EstadoServicio.PENDIENTE,
            EstadoServicio.CONFIRMADO,
            EstadoServicio.EN_CURSO,
            EstadoServicio.FINALIZADO,
            EstadoServicio.RECHAZADO,
            EstadoServicio.PENDIENTE
        )
        assertEquals(4, contarActivos(estados))
        assertEquals(2, contarPendientes(estados))
    }

    @Test
    fun conteoPorOficina_ordenaRellenaYSuma() {
        val conteos = listOf<Pair<String?, Int>>(
            "puq" to 6,
            "SCL" to 10,
            "SCL" to 4,
            null to 99,
            "XXX" to 5
        )
        assertEquals(
            listOf("SCL" to 14, "PUX" to 0, "PUQ" to 6),
            conteoPorOficina(conteos)
        )
    }
}
