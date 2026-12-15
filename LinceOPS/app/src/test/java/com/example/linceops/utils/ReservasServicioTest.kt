package com.example.linceops.utils

import com.example.linceops.model.CodigoSrv
import com.example.linceops.model.EstadoServicio
import com.example.linceops.model.Servicio
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReservasServicioTest {

    private fun servicio(
        id: String,
        reservaId: String = id,
        fecha: String = "2026-11-20",
        hora: String = "09:00",
        pax: Int = 2,
        srv: CodigoSrv = CodigoSrv.TR
    ) = Servicio(
        id = id,
        titulo = "Servicio $id",
        origenDestino = "A -> B",
        fecha = fecha,
        hora = hora,
        pickup = "Hotel",
        estado = EstadoServicio.CONFIRMADO,
        pasajeros = pax,
        reservaId = reservaId,
        srv = srv,
        conductorId = "20",
        guiaId = "12"
    )

    // Reserva con 3 servicios (TR, GS, EX) desordenados
    private val tr = servicio("1", "RES-9", hora = "08:00", pax = 4, srv = CodigoSrv.TR)
    private val ex = servicio("3", "RES-9", fecha = "2026-11-21", hora = "07:30", pax = 3, srv = CodigoSrv.EX)
    private val gs = servicio("2", "RES-9", hora = "10:00", pax = 4, srv = CodigoSrv.GS)
    private val suelto = servicio("50")
    private val otraReserva = servicio("60", "RES-1")

    @Test
    fun servicioSinReservaReal_quedaSolo() {
        assertFalse(suelto.tieneReservaReal())
        assertFalse(servicio("7", reservaId = "").tieneReservaReal())
        assertEquals(listOf(suelto), serviciosDeLaReserva(suelto, listOf(tr, gs, ex, suelto)))
    }

    @Test
    fun serviciosDeLaReserva_ordenadosPorFechaYHora() {
        val resultado = serviciosDeLaReserva(gs, listOf(ex, suelto, gs, otraReserva, tr))

        assertEquals(listOf("1", "2", "3"), resultado.map { it.id })
    }

    @Test
    fun serviciosDeLaReserva_incluyeAlActualAunqueNoEsteEnLaLista() {
        val resultado = serviciosDeLaReserva(gs, listOf(tr))

        assertEquals(listOf("1", "2"), resultado.map { it.id })
    }

    @Test
    fun bloques_juntaReservaDondeApareceSuPrimerServicio() {
        val bloques = agruparEnBloquesPorReserva(listOf(suelto, gs, otraReserva, tr, ex))

        assertEquals(3, bloques.size)
        assertNull(bloques[0].reservaId)
        assertEquals("RES-9", bloques[1].reservaId)
        assertEquals(listOf("1", "2", "3"), bloques[1].servicios.map { it.id })
        // Una reserva con un solo servicio no lleva encabezado
        assertNull(bloques[2].reservaId)
        assertEquals("60", bloques[2].servicios.single().id)
    }

    @Test
    fun bloques_pasajerosSonElMaximoNoLaSuma() {
        val bloque = agruparEnBloquesPorReserva(listOf(tr, gs, ex)).single()

        assertEquals(4, bloque.pasajerosReserva)
    }

    @Test
    fun bloques_listaVacia() {
        assertTrue(agruparEnBloquesPorReserva(emptyList()).isEmpty())
    }

    @Test
    fun bloques_serviciosSinReservaNoSeMezclanAunqueCompartanId() {
        // Dos servicios sin reserva real nunca forman grupo
        val bloques = agruparEnBloquesPorReserva(listOf(servicio("8"), servicio("9")))

        assertEquals(2, bloques.size)
        assertTrue(bloques.all { it.reservaId == null })
    }
}
