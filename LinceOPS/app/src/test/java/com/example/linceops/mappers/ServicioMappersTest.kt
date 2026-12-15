package com.example.linceops.mappers

import com.example.linceops.model.CodigoIdioma
import com.example.linceops.model.CodigoOficina
import com.example.linceops.model.CodigoSrv
import com.example.linceops.model.EstadoServicio
import com.example.linceops.model.EstadoTourplan
import com.example.linceops.model.InfoVuelo
import com.example.linceops.model.ParticipacionServicio
import com.example.linceops.model.Pasajero
import com.example.linceops.model.RegistroAvisoCorreo
import com.example.linceops.model.RegistroBitacora
import com.example.linceops.model.Servicio
import com.example.linceops.model.StatusPL
import com.example.linceops.model.TipoServicio
import com.example.linceops.model.TipoVehiculo
import com.example.linceops.network.dto.AsignacionDto
import com.example.linceops.network.dto.ClienteDto
import com.example.linceops.network.dto.IdiomaDto
import com.example.linceops.network.dto.OficinaDto
import com.example.linceops.network.dto.PaxDto
import com.example.linceops.network.dto.PersonaRefDto
import com.example.linceops.network.dto.ReservaDto
import com.example.linceops.network.dto.ServicioDto
import com.example.linceops.network.dto.VehiculoDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import com.example.linceops.model.agruparPorReserva

class ServicioMappersTest {

    private fun dto(
        id: Int? = 1,
        codigo: String? = null,
        descripcion: String? = null,
        descripcionPadre: String? = null,
        estadoServicio: String? = null,
        statusPL: String? = null
    ) = ServicioDto(
        id = id,
        codigo = codigo,
        descripcion = descripcion,
        descripcionPadre = descripcionPadre,
        estadoServicio = estadoServicio,
        asignacion = statusPL?.let { AsignacionDto(statusPL = it) }
    )

    @Test
    fun titulo_combinaPadreYDescripcion() {
        val entidad = dto(descripcionPadre = "City Tour", descripcion = "Frutillar").aEntidadLocal(null)
        assertEquals("City Tour · Frutillar", entidad.titulo)
    }

    @Test
    fun titulo_soloDescripcion() {
        val entidad = dto(descripcion = "Frutillar").aEntidadLocal(null)
        assertEquals("Frutillar", entidad.titulo)
    }

    @Test
    fun titulo_soloDescripcionPadre() {
        val entidad = dto(descripcionPadre = "City Tour").aEntidadLocal(null)
        assertEquals("City Tour", entidad.titulo)
    }

    @Test
    fun titulo_fallbackConCodigo() {
        val entidad = dto(id = 77, codigo = "TR-77").aEntidadLocal(null)
        assertEquals("TR-77", entidad.titulo)
    }

    @Test
    fun titulo_fallbackConId() {
        val entidad = dto(id = 77, codigo = null).aEntidadLocal(null)
        assertEquals("77", entidad.titulo)
    }

    @Test
    fun estadoRemoto_confirmado() {
        val entidad = dto(statusPL = "CF").aEntidadLocal(null)
        assertEquals(EstadoServicio.CONFIRMADO, entidad.estado)
    }

    @Test
    fun estadoRemoto_pendientePorSolicitud() {
        val entidad = dto(statusPL = "RQ").aEntidadLocal(null)
        assertEquals(EstadoServicio.PENDIENTE, entidad.estado)
    }

    @Test
    fun estadoRemoto_pendienteSinStatus() {
        val entidad = dto().aEntidadLocal(null)
        assertEquals(EstadoServicio.PENDIENTE, entidad.estado)
        assertNull(entidad.statusPL)
    }

    @Test
    fun estadoRemoto_rechazadoPorTourplanXX() {
        val entidad = dto(estadoServicio = "XX").aEntidadLocal(null)
        assertEquals(EstadoServicio.RECHAZADO, entidad.estado)
        assertEquals(EstadoTourplan.XX, entidad.estadoTourplan)
    }

    @Test
    fun estadoRemoto_rechazadoPorStatusCX() {
        val entidad = dto(statusPL = "CX").aEntidadLocal(null)
        assertEquals(EstadoServicio.RECHAZADO, entidad.estado)
    }

    @Test
    fun estadoRemoto_rechazadoPorStatusDL() {
        val entidad = dto(statusPL = "DL").aEntidadLocal(null)
        assertEquals(EstadoServicio.RECHAZADO, entidad.estado)
    }

    @Test
    fun servicioExistente_preservaEstadoParticipacionesDetalleEInclusiones() {
        val participaciones = listOf(
            ParticipacionServicio(usuarioId = "20", estado = EstadoServicio.EN_CURSO)
        )
        val existente = Servicio(
            id = "1",
            titulo = "Anterior",
            origenDestino = "A -> B",
            fecha = "2026-11-20",
            hora = "09:00",
            pickup = "Hotel",
            estado = EstadoServicio.EN_CURSO,
            pasajeros = 2,
            detallePasajeros = listOf(Pasajero("Ana", "ES")),
            inclusiones = listOf("Almuerzo"),
            participaciones = participaciones
        )

        val entidad = dto(statusPL = "CF").aEntidadLocal(existente)

        assertEquals(EstadoServicio.EN_CURSO, entidad.estado)
        assertEquals(participaciones, entidad.participaciones)
        assertEquals(listOf(Pasajero("Ana", "ES")), entidad.detallePasajeros)
        assertEquals(listOf("Almuerzo"), entidad.inclusiones)
    }

    @Test
    fun pickupNulo_conservaRellenoAntiguoParaNoGenerarAvisoFalso() {
        val guardado = dto(id = 6).aEntidadLocal(null).copy(pickup = "Por definir")
        val resincronizado = dto(id = 6).aEntidadLocal(guardado)
        assertEquals("Por definir", resincronizado.pickup)
    }

    @Test
    fun pickupNulo_noConservaUnPickupReal() {
        val guardado = dto(id = 7).aEntidadLocal(null).copy(pickup = "Hotel Plaza")
        val resincronizado = dto(id = 7).aEntidadLocal(guardado)
        assertEquals("", resincronizado.pickup)
    }

    @Test
    fun valoresPorDefecto_camposNulos() {
        val entidad = dto(id = 5).aEntidadLocal(null)

        assertEquals("5", entidad.id)
        // Sin datos se guarda vacío; la pantalla muestra "Por definir" / "To be defined".
        assertEquals(" -> ", entidad.origenDestino)
        assertEquals("", entidad.pickup)
        assertEquals("", entidad.dropoff)
        assertEquals(1, entidad.pasajeros)
        assertEquals("", entidad.agencia)
        assertEquals("", entidad.hotel)
        assertEquals("", entidad.vehiculo)
        assertEquals(0, entidad.capacidadVehiculo)
        assertEquals(CodigoOficina.SCL, entidad.oficina)
        assertEquals(CodigoSrv.TR, entidad.srv)
        assertEquals(TipoServicio.TRANSFER, entidad.tipo)
        assertEquals(EstadoTourplan.RQ, entidad.estadoTourplan)
        assertNull(entidad.idiomaRequerido)
        assertNull(entidad.tipoVehiculo)
        assertNull(entidad.conductorId)
        assertNull(entidad.guiaId)
        assertEquals("5", entidad.reservaId)
        assertEquals("", entidad.fecha)
        assertEquals("", entidad.hora)
        assertEquals("", entidad.observaciones)
        assertTrue(entidad.participaciones.isEmpty())
    }

    @Test
    fun mapeoCompleto_camposRemotos() {
        val remoto = ServicioDto(
            id = 321,
            codigo = "PUQ-321",
            srv = "GS",
            tipo = "GUIDED_SERVICE",
            fecha = "2026-12-01",
            horaPickup = "08:30",
            descripcionPadre = "Excursión",
            descripcion = "Torres del Paine",
            estadoServicio = "CF",
            pickup = "Hotel Lago",
            dropoff = "Aeropuerto",
            notas = "Llevar agua",
            oficina = OficinaDto(codigo = "PUQ", nombre = "Punta Arenas"),
            idiomaRequerido = IdiomaDto(codigo = "EN", nombre = "Inglés"),
            asignacion = AsignacionDto(statusPL = "CF"),
            reserva = ReservaDto(referencia = "RES-9"),
            cliente = ClienteDto(nombre = "Agencia Andes"),
            pax = PaxDto(total = 7),
            guia = PersonaRefDto(id = 12),
            transportista = PersonaRefDto(id = 20),
            vehiculo = VehiculoDto(patente = "ABCD12", tipo = "VAN", capacidad = 9)
        )

        val entidad = remoto.aEntidadLocal(null)

        assertEquals("321", entidad.id)
        assertEquals("Excursión · Torres del Paine", entidad.titulo)
        assertEquals("Hotel Lago -> Aeropuerto", entidad.origenDestino)
        assertEquals("2026-12-01", entidad.fecha)
        assertEquals("08:30", entidad.hora)
        assertEquals(EstadoServicio.CONFIRMADO, entidad.estado)
        assertEquals(7, entidad.pasajeros)
        assertEquals("20", entidad.conductorId)
        assertEquals("12", entidad.guiaId)
        assertEquals("RES-9", entidad.reservaId)
        assertEquals(CodigoSrv.GS, entidad.srv)
        assertEquals(TipoServicio.GUIDED_SERVICE, entidad.tipo)
        assertEquals(EstadoTourplan.CF, entidad.estadoTourplan)
        assertEquals(CodigoIdioma.EN, entidad.idiomaRequerido)
        assertEquals("Agencia Andes", entidad.agencia)
        assertEquals("Hotel Lago", entidad.hotel)
        assertEquals("ABCD12", entidad.vehiculo)
        assertEquals(TipoVehiculo.VAN, entidad.tipoVehiculo)
        assertEquals(9, entidad.capacidadVehiculo)
        assertEquals(CodigoOficina.PUQ, entidad.oficina)
        assertEquals(StatusPL.CF, entidad.statusPL)
        assertEquals("Llevar agua", entidad.observaciones)
        assertEquals(2, entidad.participaciones.size)
        assertEquals(setOf("20", "12"), entidad.participaciones.map { it.usuarioId }.toSet())
        assertTrue(entidad.participaciones.all { it.estado == EstadoServicio.CONFIRMADO })
    }

    @Test
    fun detallePasajerosVacio_generaPasajerosFicticiosDeterministas() {
        val remoto = dto(id = 321).copy(
            pax = PaxDto(total = 4),
            idiomaRequerido = IdiomaDto(codigo = "EN")
        )

        val primeraCarga = remoto.aEntidadLocal(null)
        val resincronizacion = remoto.aEntidadLocal(null)

        assertEquals(4, primeraCarga.detallePasajeros.size)
        assertEquals(primeraCarga.detallePasajeros, resincronizacion.detallePasajeros)
        // Se guarda el código, no el nombre en español
        assertTrue(primeraCarga.detallePasajeros.all { it.idioma == "EN" })
    }

    @Test
    fun servicioExistente_preservaBitacorasVueloYAvisosCorreoLocales() {
        val bitacoras = listOf(
            RegistroBitacora(
                id = "bit-local",
                autorId = "20",
                autorNombre = "Conductor",
                categoria = "Ruta",
                descripcion = "Demora reportada",
                fechaHoraMillis = 1_700_000_000_000L
            )
        )
        val vuelo = InfoVuelo(
            codigoVuelo = "LA-123",
            horaOriginal = "09:30",
            horaActualizada = "10:15",
            retrasado = true,
            motivoRetraso = "Clima",
            actualizadoEnMillis = 1_700_000_100_000L
        )
        val avisos = listOf(
            RegistroAvisoCorreo(
                destinatarioFicticio = "qa@example.test",
                asunto = "Vuelo actualizado",
                resumen = "Nuevo horario 10:15",
                fechaHoraMillis = 1_700_000_200_000L
            )
        )
        val existente = Servicio(
            id = "1",
            titulo = "Servicio local",
            origenDestino = "Hotel -> Aeropuerto",
            fecha = "2026-11-20",
            hora = "09:00",
            pickup = "Hotel",
            estado = EstadoServicio.CONFIRMADO,
            pasajeros = 1,
            bitacoras = bitacoras,
            infoVuelo = vuelo,
            avisosCorreo = avisos
        )

        val actualizado = dto(statusPL = "CF").aEntidadLocal(existente)

        assertEquals(bitacoras, actualizado.bitacoras)
        assertEquals(vuelo, actualizado.infoVuelo)
        assertEquals(avisos, actualizado.avisosCorreo)
    }

    @Test
    fun pasajerosGenerados_quedanMarcadosComoDemo() {
        val entidad = dto(id = 55).copy(pax = PaxDto(total = 3)).aEntidadLocal(null)

        assertEquals(3, entidad.detallePasajeros.size)
        assertTrue(entidad.detallePasajeros.all { it.esDemo })
    }

    @Test
    fun vueloGeneradoEnServicioDeAeropuerto_quedaMarcadoComoDemo() {
        val entidad = dto(id = 56, descripcion = "Traslado Aeropuerto").aEntidadLocal(null)

        val vuelo = entidad.infoVuelo
        assertNotNull(vuelo)
        assertTrue(vuelo!!.esDemo)
    }

    @Test
    fun servicioSinAeropuerto_noGeneraVueloDemo() {
        val entidad = dto(id = 57, descripcion = "City Tour Frutillar").aEntidadLocal(null)
        assertNull(entidad.infoVuelo)
    }

    @Test
    fun servicioExistente_conservaMarcaDemoDeDatosLocales() {
        val pasajeroReal = Pasajero("Ana Pérez", "ES", esDemo = false)
        val vueloReal = InfoVuelo("LA-800", "09:00", esDemo = false)
        val existente = Servicio(
            id = "1",
            titulo = "Servicio local",
            origenDestino = "Hotel -> Aeropuerto",
            fecha = "2026-11-20",
            hora = "09:00",
            pickup = "Hotel",
            estado = EstadoServicio.CONFIRMADO,
            pasajeros = 1,
            detallePasajeros = listOf(pasajeroReal),
            infoVuelo = vueloReal
        )

        val actualizado = dto(descripcion = "Traslado Aeropuerto").aEntidadLocal(existente)

        assertFalse(actualizado.detallePasajeros.single().esDemo)
        assertFalse(actualizado.infoVuelo!!.esDemo)
    }
    @Test
    fun agruparPorReserva_agrupaServiciosConMismaReservaYOrdenaPorHora() {
        val s1 = Servicio(
            id = "101",
            reservaId = "RES-500",
            titulo = "Transfer Out",
            origenDestino = "Hotel -> Aeropuerto",
            fecha = "2026-12-15",
            hora = "14:00",
            pickup = "Hotel",
            estado = EstadoServicio.CONFIRMADO,
            pasajeros = 2
        )
        val s2 = Servicio(
            id = "102",
            reservaId = "RES-500",
            titulo = "Transfer In",
            origenDestino = "Aeropuerto -> Hotel",
            fecha = "2026-12-15",
            hora = "09:30",
            pickup = "Aeropuerto",
            estado = EstadoServicio.CONFIRMADO,
            pasajeros = 2
        )
        val s3 = Servicio(
            id = "103",
            reservaId = "RES-999",
            titulo = "City Tour",
            origenDestino = "Hotel -> Centro",
            fecha = "2026-12-15",
            hora = "11:00",
            pickup = "Hotel",
            estado = EstadoServicio.PENDIENTE,
            pasajeros = 4
        )

        val grupos = listOf(s1, s2, s3).agruparPorReserva()

        assertEquals(2, grupos.size)
        val grupo500 = grupos.first { it.reservaId == "RES-500" }
        assertEquals(2, grupo500.servicios.size)
        assertEquals("102", grupo500.servicios.first().id)
        assertEquals("101", grupo500.servicios.last().id)
    }

    @Test
    fun agruparPorReserva_servicioSinCodigoUsaFallbackIndividual() {
        val sinReserva = Servicio(
            id = "201",
            reservaId = "",
            titulo = "Excursión",
            origenDestino = "Hotel -> Parque",
            fecha = "2026-12-16",
            hora = "08:00",
            pickup = "Hotel",
            estado = EstadoServicio.CONFIRMADO,
            pasajeros = 1
        )

        val grupos = listOf(sinReserva).agruparPorReserva()

        assertEquals(1, grupos.size)
        assertEquals(1, grupos.first().servicios.size)
        assertEquals("201", grupos.first().servicios.first().id)
    }
}

