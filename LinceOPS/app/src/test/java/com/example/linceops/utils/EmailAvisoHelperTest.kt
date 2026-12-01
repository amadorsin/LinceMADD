package com.example.linceops.utils

import com.example.linceops.model.CodigoOficina
import com.example.linceops.model.EstadoServicio
import com.example.linceops.model.Servicio
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

class EmailAvisoHelperTest {

    private fun servicioDemo(
        id: String = "SRV-2026-045",
        reservaId: String = "TP-98432"
    ) = Servicio(
        id = id,
        reservaId = reservaId,
        titulo = "Transfer Aeropuerto El Tepual - Hotel Puerto Varas",
        origenDestino = "PMC -> Puerto Varas",
        fecha = "2026-11-30",
        hora = "14:30",
        pickup = "Aeropuerto El Tepual (PMC)",
        dropoff = "Hotel Cabaña del Lago",
        estado = EstadoServicio.CONFIRMADO,
        pasajeros = 4,
        conductorId = "20",
        oficina = CodigoOficina.PUX,
        observaciones = "Pasajeros con equipaje deportivo"
    )

    @Test
    fun construirAsunto_incluyeReferenciaVueloYRetraso() {
        val datos = EmailAvisoHelper.DatosAvisoOperativo(
            referenciaServicio = "TP-98432",
            codigoVuelo = "LA-104",
            estadoVuelo = "Demorado",
            horaNuevaORetraso = "15:15 (+45 min)",
            ultimoReporteBitacora = "Vuelo demorado en origen por meteorología."
        )

        val asunto = EmailAvisoHelper.construirAsunto(datos)

        assertTrue(asunto.contains("TP-98432"))
        assertTrue(asunto.contains("LA-104"))
        assertTrue(asunto.contains("15:15 (+45 min)"))
    }

    @Test
    fun construirCuerpo_contieneReferenciaEstadoVueloHoraNuevaYBitacora() {
        val datos = EmailAvisoHelper.DatosAvisoOperativo(
            referenciaServicio = "TP-98432",
            tituloServicio = "Transfer Aeropuerto El Tepual",
            fechaServicio = "2026-11-30",
            horaProgramada = "14:30",
            pickup = "Aeropuerto El Tepual (PMC)",
            oficina = "PUX (Puerto Varas)",
            codigoVuelo = "LA-104",
            estadoVuelo = "Aterrizado con retraso",
            horaNuevaORetraso = "15:15 (+45 min)",
            ultimoReporteBitacora = "Conductor en posición en zona de arribos nacionales."
        )

        val cuerpo = EmailAvisoHelper.construirCuerpo(datos)

        assertTrue(cuerpo.contains("Referencia: TP-98432"))
        assertTrue(cuerpo.contains("Código de vuelo: LA-104"))
        assertTrue(cuerpo.contains("Estado del vuelo: Aterrizado con retraso"))
        assertTrue(cuerpo.contains("Hora nueva / Retraso: 15:15 (+45 min)"))
        assertTrue(cuerpo.contains("Conductor en posición en zona de arribos nacionales."))
    }

    @Test
    fun crearDatosDesdeServicio_usaReservaIdYMapeaCamposDelDominio() {
        val servicio = servicioDemo(id = "100", reservaId = "TP-98432")

        val datos = EmailAvisoHelper.crearDatosDesdeServicio(
            servicio = servicio,
            codigoVuelo = "H2-215",
            horaNuevaORetraso = "16:00 (+90 min)",
            ultimoReporteBitacora = "Coordinado nuevo horario con recepción del hotel.",
            estadoVuelo = "Reprogramado"
        )

        assertEquals("TP-98432", datos.referenciaServicio)
        assertEquals("H2-215", datos.codigoVuelo)
        assertEquals("Reprogramado", datos.estadoVuelo)
        assertEquals("16:00 (+90 min)", datos.horaNuevaORetraso)
        assertEquals("Coordinado nuevo horario con recepción del hotel.", datos.ultimoReporteBitacora)
        assertEquals("PUX (Puerto Varas)", datos.oficina)
    }

    @Test
    fun crearDatosDesdeServicio_usaIdComoFallbackSiReservaIdEstaVacio() {
        val servicio = servicioDemo(id = "SRV-777", reservaId = "   ")

        val datos = EmailAvisoHelper.crearDatosDesdeServicio(
            servicio = servicio,
            codigoVuelo = "JA-310",
            horaNuevaORetraso = "Sin retraso",
            ultimoReporteBitacora = ""
        )

        assertEquals("SRV-777", datos.referenciaServicio)
        assertEquals("Pasajeros con equipaje deportivo", datos.ultimoReporteBitacora)
    }

    @Test
    fun construirMailtoUriString_apuntaADestinatarioDemoYCodificaParametros() {
        val datos = EmailAvisoHelper.DatosAvisoOperativo(
            referenciaServicio = "TP-98432",
            codigoVuelo = "LA-104",
            estadoVuelo = "Demorado",
            horaNuevaORetraso = "15:15 (+45 min)",
            ultimoReporteBitacora = "Bitácora de prueba: unidad esperando en terminal."
        )

        val uriString = EmailAvisoHelper.construirMailtoUriString(datos)

        assertTrue(uriString.startsWith("mailto:coordinacion.demo@linceops.test?"))
        assertTrue(uriString.contains("subject="))
        assertTrue(uriString.contains("body="))
        assertFalse(uriString.contains(" "))

        val decodificado = URLDecoder.decode(uriString, StandardCharsets.UTF_8.name())
        assertTrue(decodificado.contains("TP-98432"))
        assertTrue(decodificado.contains("LA-104"))
        assertTrue(decodificado.contains("Demorado"))
        assertTrue(decodificado.contains("Bitácora de prueba: unidad esperando en terminal."))
    }

    @Test
    fun contenidoGenerado_noExponeCredencialesNiDatosSensibles() {
        val datos = EmailAvisoHelper.crearDatosDesdeServicio(
            servicio = servicioDemo(),
            codigoVuelo = "LA-104",
            horaNuevaORetraso = "15:15 (+45 min)",
            ultimoReporteBitacora = "Reporte de prueba en bitácora operativa.",
            estadoVuelo = "Demorado"
        )

        val asunto = EmailAvisoHelper.construirAsunto(datos)
        val cuerpo = EmailAvisoHelper.construirCuerpo(datos)
        val uri = EmailAvisoHelper.construirMailtoUriString(datos)
        val todoElContenido = "$asunto\n$cuerpo\n$uri"

        val patronesProhibidos = listOf(
            "Bearer ",
            "jwt",
            "MAPTILER_KEY",
            "RELEASE_STORE_PASSWORD",
            "RELEASE_KEY_PASSWORD",
            "LinceOps2026",
            ".jks",
            "password"
        )

        patronesProhibidos.forEach { secreto ->
            assertFalse(
                "El correo generado no debe contener '$secreto'",
                todoElContenido.contains(secreto, ignoreCase = true)
            )
        }
    }
}