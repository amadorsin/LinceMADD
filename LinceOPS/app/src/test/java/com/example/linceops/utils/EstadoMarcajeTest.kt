package com.example.linceops.utils

import com.example.linceops.model.EstadoServicio
import com.example.linceops.model.Marcaje
import com.example.linceops.model.ParticipacionServicio
import com.example.linceops.model.Servicio
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EstadoMarcajeTest {

    private val entrada = Marcaje(fechaHoraMillis = 1_000L, latitud = -33.4, longitud = -70.6)
    private val salida = Marcaje(fechaHoraMillis = 2_000L, latitud = -33.4, longitud = -70.6)

    /** Conductor ya hizo check-out; la guía solo check-in: el estado general sigue En curso. */
    private val servicio = Servicio(
        id = "100",
        titulo = "Traslado",
        origenDestino = "SCL - Hotel",
        fecha = "2026-12-14",
        hora = "09:00",
        pickup = "Aeropuerto SCL",
        estado = EstadoServicio.EN_CURSO,
        pasajeros = 2,
        conductorId = "conductor-1",
        guiaId = "guia-1",
        participaciones = listOf(
            ParticipacionServicio(
                usuarioId = "conductor-1",
                estado = EstadoServicio.FINALIZADO,
                checkIn = entrada,
                checkOut = salida
            ),
            ParticipacionServicio(
                usuarioId = "guia-1",
                estado = EstadoServicio.EN_CURSO,
                checkIn = entrada
            )
        )
    )

    @Test
    fun conductorQueYaTerminoVeFinalizadoAunqueLaGuiaSigaEnCurso() {
        assertEquals(EstadoServicio.FINALIZADO, estadoParaMarcaje(servicio, "conductor-1"))
        assertEquals(salida, participacionesParaMarcaje(servicio, "conductor-1").single().checkOut)
    }

    @Test
    fun guiaSinCheckOutSigueEnCursoYNoVeElCheckOutDelConductor() {
        assertEquals(EstadoServicio.EN_CURSO, estadoParaMarcaje(servicio, "guia-1"))
        assertNull(participacionesParaMarcaje(servicio, "guia-1").single().checkOut)
    }

    @Test
    fun sinUsuarioOAdministradorUsaElEstadoGeneral() {
        assertEquals(EstadoServicio.EN_CURSO, estadoParaMarcaje(servicio, null))
        assertEquals(2, participacionesParaMarcaje(servicio, null).size)
        assertEquals(EstadoServicio.EN_CURSO, estadoParaMarcaje(servicio, "admin-1"))
    }
}
