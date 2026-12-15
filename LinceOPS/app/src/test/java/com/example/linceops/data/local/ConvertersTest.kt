package com.example.linceops.data.local

import com.example.linceops.model.CodigoIdioma
import com.example.linceops.model.CodigoOficina
import com.example.linceops.model.CodigoSrv
import com.example.linceops.model.EstadoServicio
import com.example.linceops.model.EstadoTourplan
import com.example.linceops.model.InfoVuelo
import com.example.linceops.model.Marcaje
import com.example.linceops.model.Pasajero
import com.example.linceops.model.ParticipacionServicio
import com.example.linceops.model.RegistroAvisoCorreo
import com.example.linceops.model.RegistroBitacora
import com.example.linceops.model.StatusPL
import com.example.linceops.model.TipoServicio
import com.example.linceops.model.TipoVehiculo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue

class ConvertersTest {

    private val converters = Converters()

    @Test
    fun estadoServicio_idaYVuelta() {
        EstadoServicio.entries.forEach { valor ->
            assertEquals(
                valor,
                converters.toEstadoServicio(converters.fromEstadoServicio(valor))
            )
        }
    }

    @Test
    fun codigoOficina_idaYVuelta() {
        CodigoOficina.entries.forEach { valor ->
            assertEquals(
                valor,
                converters.toCodigoOficina(converters.fromCodigoOficina(valor))
            )
        }
    }

    @Test
    fun tipoServicio_idaYVuelta() {
        TipoServicio.entries.forEach { valor ->
            assertEquals(
                valor,
                converters.toTipoServicio(converters.fromTipoServicio(valor))
            )
        }
    }

    @Test
    fun codigoSrv_idaYVuelta() {
        CodigoSrv.entries.forEach { valor ->
            assertEquals(valor, converters.toCodigoSrv(converters.fromCodigoSrv(valor)))
        }
    }

    @Test
    fun estadoTourplan_idaYVuelta() {
        EstadoTourplan.entries.forEach { valor ->
            assertEquals(
                valor,
                converters.toEstadoTourplan(converters.fromEstadoTourplan(valor))
            )
        }
    }

    @Test
    fun statusPL_idaYVueltaYNull() {
        StatusPL.entries.forEach { valor ->
            assertEquals(valor, converters.toStatusPL(converters.fromStatusPL(valor)))
        }
        assertNull(converters.fromStatusPL(null))
        assertNull(converters.toStatusPL(null))
    }

    @Test
    fun codigoIdioma_idaYVueltaYNull() {
        CodigoIdioma.entries.forEach { valor ->
            assertEquals(
                valor,
                converters.toCodigoIdioma(converters.fromCodigoIdioma(valor))
            )
        }
        assertNull(converters.fromCodigoIdioma(null))
        assertNull(converters.toCodigoIdioma(null))
    }

    @Test
    fun tipoVehiculo_idaYVueltaYNull() {
        TipoVehiculo.entries.forEach { valor ->
            assertEquals(
                valor,
                converters.toTipoVehiculo(converters.fromTipoVehiculo(valor))
            )
        }
        assertNull(converters.fromTipoVehiculo(null))
        assertNull(converters.toTipoVehiculo(null))
    }

    @Test
    fun listaString_idaYVuelta() {
        val original = listOf("Español", "Inglés", "Alemán")
        assertEquals(original, converters.toStringList(converters.fromStringList(original)))
    }

    @Test
    fun listaPasajeros_idaYVuelta() {
        val original = listOf(
            Pasajero("Ana Pérez", "ES"),
            Pasajero("John Smith", "EN", "Silla de ruedas")
        )
        assertEquals(original, converters.toPasajeroList(converters.fromPasajeroList(original)))
    }
    @Test
    fun listaPasajeros_conservaMarcaDemo() {
        val original = listOf(
            Pasajero("Ana Pérez", "ES", esDemo = false),
            Pasajero("Lucas Morales", "EN", esDemo = true)
        )
        assertEquals(original, converters.toPasajeroList(converters.fromPasajeroList(original)))
    }

    @Test
    fun listaPasajeros_jsonAntiguoSinEsDemo_seLeeComoDemo() {
        // JSON guardado antes de existir el campo: Gson lo dejaría en false.
        val jsonAntiguo = """[{"nombre":"Lucas Morales","idioma":"Español",""" +
                """"requerimientos":"Sin requerimientos especiales"}]"""

        val pasajeros = converters.toPasajeroList(jsonAntiguo)

        assertEquals("Lucas Morales", pasajeros.single().nombre)
        assertTrue(pasajeros.single().esDemo)
    }

    @Test
    fun listaPasajeros_jsonConEsDemoFalse_respetaValorGuardado() {
        val json = """[{"nombre":"Ana Pérez","idioma":"ES","esDemo":false}]"""
        assertFalse(converters.toPasajeroList(json).single().esDemo)
    }

    @Test
    fun infoVuelo_jsonAntiguoSinEsDemo_seLeeComoDemo() {
        val jsonAntiguo = """{"codigoVuelo":"LA-321","horaOriginal":"09:00",""" +
                """"horaActualizada":"09:00","retrasado":false}"""

        val vuelo = converters.toInfoVuelo(jsonAntiguo)!!

        assertEquals("LA-321", vuelo.codigoVuelo)
        assertTrue(vuelo.esDemo)
    }

    @Test
    fun infoVuelo_conservaMarcaDemoFalse() {
        val original = InfoVuelo("LA-900", "08:00", esDemo = false)
        assertEquals(original, converters.toInfoVuelo(converters.fromInfoVuelo(original)))
    }

    @Test
    fun listaParticipaciones_idaYVuelta() {
        val original = listOf(
            ParticipacionServicio(
                usuarioId = "20",
                estado = EstadoServicio.EN_CURSO,
                checkIn = Marcaje(1_700_000_000_000L, -41.47, -72.94)
            ),
            ParticipacionServicio(
                usuarioId = "12",
                estado = EstadoServicio.RECHAZADO,
                motivoRechazo = "Sin disponibilidad"
            )
        )
        assertEquals(
            original,
            converters.toParticipacionList(converters.fromParticipacionList(original))
        )
    }

    @Test
    fun listasVacias_idaYVuelta() {
        assertEquals(emptyList<String>(), converters.toStringList(converters.fromStringList(emptyList())))
        assertEquals(emptyList<Pasajero>(), converters.toPasajeroList(converters.fromPasajeroList(emptyList())))
        assertEquals(
            emptyList<ParticipacionServicio>(),
            converters.toParticipacionList(converters.fromParticipacionList(emptyList()))
        )
    }

    @Test
    fun listaBitacoras_jsonBidireccionalConCamposOpcionalesYVacia() {
        val original = listOf(
            RegistroBitacora(
                id = "bit-1",
                autorId = "20",
                autorNombre = "Conductor QA",
                categoria = "Ruta",
                descripcion = "Demora en salida",
                fechaHoraMillis = 1_700_000_000_000L,
                evidenciaSimulada = "foto://evidencia"
            ),
            RegistroBitacora(
                id = "bit-2",
                autorId = "12",
                autorNombre = "Guía QA",
                categoria = "Pasajeros",
                descripcion = "Grupo completo",
                fechaHoraMillis = 1_700_000_100_000L,
                evidenciaSimulada = null
            )
        )

        assertEquals(original, converters.toBitacoraList(converters.fromBitacoraList(original)))
        assertEquals(emptyList<RegistroBitacora>(), converters.toBitacoraList(converters.fromBitacoraList(emptyList())))
        assertEquals(emptyList<RegistroBitacora>(), converters.toBitacoraList(""))
    }

    @Test
    fun infoVuelo_jsonBidireccionalYValoresNulos() {
        val original = InfoVuelo(
            codigoVuelo = "LA-123",
            horaOriginal = "09:30",
            horaActualizada = "10:15",
            retrasado = true,
            motivoRetraso = "Clima",
            actualizadoEnMillis = 1_700_000_000_000L
        )

        assertEquals(original, converters.toInfoVuelo(converters.fromInfoVuelo(original)))
        assertNull(converters.fromInfoVuelo(null))
        assertNull(converters.toInfoVuelo(null))
        assertNull(converters.toInfoVuelo(""))
    }

    @Test
    fun listaAvisosCorreo_jsonBidireccionalIncluyeVaciaYNula() {
        val original = listOf(
            RegistroAvisoCorreo(
                destinatarioFicticio = "qa@example.test",
                asunto = "Actualización de vuelo",
                resumen = "Vuelo LA-123 retrasado",
                fechaHoraMillis = 1_700_000_000_000L
            )
        )

        assertEquals(original, converters.toAvisoCorreoList(converters.fromAvisoCorreoList(original)))
        assertEquals(emptyList<RegistroAvisoCorreo>(), converters.toAvisoCorreoList(converters.fromAvisoCorreoList(emptyList())))
        assertEquals(emptyList<RegistroAvisoCorreo>(), converters.toAvisoCorreoList(null))
    }
}
