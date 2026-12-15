package com.example.linceops.model

import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InformeCierreTest {

    private val utc = TimeZone.getTimeZone("UTC")

    private val etiquetas = EtiquetasInforme(
        servicio = "Servicio",
        reserva = "Reserva",
        checkIn = "Check-in",
        checkOut = "Check-out",
        duracion = "Duración",
        duracionHoras = "%1\$d h %2\$d min",
        duracionMinutos = "%1\$d min",
        distancia = "Distancia al punto de término",
        enRango = "en rango",
        fueraRango = "fuera de rango",
        sinDato = "Sin dato",
        pasajeros = "Pasajeros",
        incidencias = "Incidencias",
        vuelo = "Vuelo",
        retrasado = "retrasado",
        aTiempo = "a tiempo",
        informe = "Informe"
    )

    // 09:00 y 10:35 UTC del 20-11-2026
    private val checkIn = 1_795_165_200_000L
    private val checkOut = checkIn + 95 * 60_000L

    private fun datos(vuelo: InfoVuelo? = null) = DatosInformeCierre(
        servicioId = "100",
        titulo = "Traslado Hotel - Aeropuerto",
        reservaId = "RES-001",
        checkInMillis = checkIn,
        checkOutMillis = checkOut,
        distanciaMetros = 45.6,
        radioMetros = 150,
        pasajeros = 4,
        incidencias = 1,
        vuelo = vuelo
    )

    @Test
    fun textoVacio_noEsValido() {
        assertFalse(InformeCierre.esValido(""))
        assertFalse(InformeCierre.esValido("          "))
        assertEquals(InformeCierre.MIN_CARACTERES, InformeCierre.caracteresFaltantes("   "))
    }

    @Test
    fun textoCorto_noEsValido() {
        assertFalse(InformeCierre.esValido("Todo ok"))
        assertEquals(3, InformeCierre.caracteresFaltantes("  Todo ok  "))
    }

    @Test
    fun textoValido_esValido() {
        assertTrue(InformeCierre.esValido("Sin incidentes"))
        assertEquals(0, InformeCierre.caracteresFaltantes("Sin incidentes"))
    }

    @Test
    fun duracion_sinCheckInOHorasInvertidas_esNula() {
        assertNull(InformeCierre.duracionMinutos(null, checkOut))
        assertNull(InformeCierre.duracionMinutos(checkOut, checkIn))
        assertEquals(95L, InformeCierre.duracionMinutos(checkIn, checkOut))
    }

    @Test
    fun formatearDuracion_usaHorasSoloSiPasaDeUnaHora() {
        assertEquals("1 h 35 min", InformeCierre.formatearDuracion(95, etiquetas))
        assertEquals("40 min", InformeCierre.formatearDuracion(40, etiquetas))
    }

    @Test
    fun agregarPlantilla_separaConPuntoYNoRepite() {
        assertEquals("Sin incidentes", InformeCierre.agregarPlantilla("", "Sin incidentes"))
        assertEquals(
            "Sin incidentes. Llegada normal al destino",
            InformeCierre.agregarPlantilla("Sin incidentes", "Llegada normal al destino")
        )
        assertEquals(
            "Todo bien. Retraso por tráfico",
            InformeCierre.agregarPlantilla("Todo bien.", "Retraso por tráfico")
        )
        assertEquals(
            "Sin incidentes",
            InformeCierre.agregarPlantilla("Sin incidentes", "sin incidentes")
        )
    }

    @Test
    fun textoFinal_sinVuelo() {
        val texto = InformeCierre.construirTexto(datos(), "  Viaje sin novedades.  ", etiquetas, utc)

        val esperado = listOf(
            "Servicio: #100 · Traslado Hotel - Aeropuerto",
            "Reserva: RES-001",
            "Check-in: 09:00",
            "Check-out: 10:35",
            "Duración: 1 h 35 min",
            "Distancia al punto de término: 45 m (en rango)",
            "Pasajeros: 4",
            "Incidencias: 1",
            "",
            "Informe: Viaje sin novedades."
        ).joinToString("\n")
        assertEquals(esperado, texto.replace("\r\n", "\n"))
        assertFalse(texto.contains("Vuelo"))
    }

    @Test
    fun textoFinal_conVueloRetrasado() {
        val vuelo = InfoVuelo(
            codigoVuelo = "LA-123",
            horaOriginal = "11:00",
            horaActualizada = "11:40",
            retrasado = true
        )
        val lineas = InformeCierre.lineasAutomaticas(datos(vuelo), etiquetas, utc)

        assertEquals("Vuelo: LA-123 · 11:40 (retrasado)", lineas.last())
    }

    @Test
    fun sinCheckInNiReservaNiPuntoDeTermino_muestraSinDato() {
        val lineas = InformeCierre.lineasAutomaticas(
            datos().copy(reservaId = null, checkInMillis = null, distanciaMetros = 300.0),
            etiquetas,
            utc
        )

        assertTrue("Reserva: Sin dato" in lineas)
        assertTrue("Check-in: Sin dato" in lineas)
        assertTrue("Duración: Sin dato" in lineas)
        assertTrue("Distancia al punto de término: 300 m (fuera de rango)" in lineas)
    }
}
