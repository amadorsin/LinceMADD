package com.example.linceops.utils

import com.example.linceops.model.EstadoServicio
import com.example.linceops.model.Servicio
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DetectorCambiosServicioTest {

    private fun servicio(
        fecha: String = "2026-11-20",
        hora: String = "09:00",
        pickup: String = "Hotel",
        dropoff: String = "Aeropuerto",
        conductorId: String? = "20",
        guiaId: String? = "12",
        pasajeros: Int = 2
    ) = Servicio(
        id = "100",
        titulo = "Traslado",
        origenDestino = "Hotel -> Aeropuerto",
        fecha = fecha,
        hora = hora,
        pickup = pickup,
        dropoff = dropoff,
        estado = EstadoServicio.PENDIENTE,
        pasajeros = pasajeros,
        conductorId = conductorId,
        guiaId = guiaId
    )

    @Test
    fun servicioSinCambiosNoGeneraAvisos() {
        val cambios = detectarCambios(servicio(), servicio())

        assertTrue(cambios.isEmpty())
    }

    @Test
    fun servicioConNullYVacioSeConsideraIgual() {
        val cambios = detectarCambios(
            servicio(conductorId = null, guiaId = null),
            servicio(conductorId = "", guiaId = "")
        )

        assertTrue(cambios.isEmpty())
    }

    @Test
    fun detectaTodosLosCamposRastreados() {
        val anterior = servicio()
        val actualizado = servicio(
            fecha = "2026-11-21",
            hora = "10:30",
            pickup = "Nuevo hotel",
            dropoff = "Nuevo destino",
            conductorId = "30",
            guiaId = "13",
            pasajeros = 4
        )

        val cambios = detectarCambios(anterior, actualizado)

        assertEquals(7, cambios.size)
        assertEquals(
            setOf(
                CampoCambio.FECHA,
                CampoCambio.HORA,
                CampoCambio.PICKUP,
                CampoCambio.DROPOFF,
                CampoCambio.CONDUCTOR,
                CampoCambio.GUIA,
                CampoCambio.PASAJEROS
            ),
            cambios.map { it.campo }.toSet()
        )
    }

    @Test
    fun resumenIncluyeCampoValorAnteriorYValorNuevo() {
        val cambios = detectarCambios(
            servicio(hora = "09:00"),
            servicio(hora = "10:30")
        )

        val resumen = formatearResumenCambios(cambios)

        assertTrue(resumen.contains(CampoCambio.HORA.name))
        assertTrue(resumen.contains("09:00"))
        assertTrue(resumen.contains("10:30"))
        assertTrue(resumen.contains("→"))
    }
}
