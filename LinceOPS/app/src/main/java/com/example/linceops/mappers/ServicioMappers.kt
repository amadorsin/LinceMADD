package com.example.linceops.mappers

import com.example.linceops.model.*
import com.example.linceops.network.dto.ServicioDto
import kotlin.math.abs

private val NOMBRES_PASAJEROS_FICTICIOS = listOf(
    "Lucas Morales",
    "Emma Johansson",
    "Sophie Laurent",
    "Daniela Paredes",
    "Oliver Bennett",
    "Hannah Weber",
    "Mateo Villalobos",
    "Clara Dubois"
)

fun ServicioDto.aEntidadLocal(servicioExistente: Servicio?): Servicio {
    val srvId = this.id?.toString() ?: ""
    val driverId = this.transportista?.id?.toString()
    val guideId = this.guia?.id?.toString()

    val statusPLEnum = StatusPL.fromApi(this.asignacion?.statusPL)
    val estadoTourplanEnum = EstadoTourplan.fromApi(this.estadoServicio)

    val estadoRemoto = mapearEstadoRemoto(
        statusPL = statusPLEnum,
        estadoTourplan = estadoTourplanEnum
    )

    val estadoLocal = servicioExistente?.estado ?: estadoRemoto

    val participacionesLocales = servicioExistente?.participaciones ?: listOfNotNull(driverId, guideId)
        .distinct()
        .map { ParticipacionServicio(usuarioId = it, estado = estadoRemoto) }

    val tituloServicio = when {
        !this.descripcionPadre.isNullOrBlank() && !this.descripcion.isNullOrBlank() ->
            "${this.descripcionPadre} · ${this.descripcion}"
        !this.descripcion.isNullOrBlank() -> this.descripcion
        !this.descripcionPadre.isNullOrBlank() -> this.descripcionPadre
        else -> this.codigo ?: srvId
    }

    val totalPax = (this.pax?.total ?: 1).coerceAtLeast(1)
    val idiomaEnum = CodigoIdioma.fromApi(this.idiomaRequerido?.codigo)
    // Sin pickup se guarda "". Si el teléfono ya tenía un relleno antiguo ("Por definir"),
    // se conserva para que el detector de cambios no lo informe como un cambio real.
    val pickupTexto = this.pickup
        ?: servicioExistente?.pickup?.takeIf { it.valorInformado() == null }.orEmpty()
    val dropoffTexto = this.dropoff ?: ""
    val horaTexto = this.horaPickup ?: ""

    val pasajerosLocales = servicioExistente?.detallePasajeros
        ?.takeIf { it.isNotEmpty() }
        ?: generarPasajerosFicticios(srvId, totalPax, idiomaEnum)

    val vueloLocal = servicioExistente?.infoVuelo
        ?: generarInfoVueloSiAeropuerto(srvId, tituloServicio, pickupTexto, dropoffTexto, horaTexto)

    return Servicio(
        id = srvId,
        titulo = tituloServicio,
        // Tramo vacío = "por definir"; la pantalla lo traduce con rutaLegible().
        origenDestino = "$pickupTexto -> $dropoffTexto",
        fecha = this.fecha ?: "",
        hora = horaTexto,
        pickup = pickupTexto,
        dropoff = dropoffTexto,
        estado = estadoLocal,
        pasajeros = totalPax,
        conductorId = driverId,
        guiaId = guideId,
        reservaId = this.reserva?.referencia ?: srvId,
        srv = CodigoSrv.fromApi(this.srv),
        tipo = TipoServicio.fromApi(this.tipo),
        estadoTourplan = estadoTourplanEnum,
        idiomaRequerido = idiomaEnum,
        agencia = this.cliente?.nombre.orEmpty(),
        hotel = this.pickup.orEmpty(),
        vehiculo = this.vehiculo?.patente.orEmpty(),
        tipoVehiculo = TipoVehiculo.fromApi(this.vehiculo?.tipo),
        capacidadVehiculo = this.vehiculo?.capacidad ?: 0,
        oficina = CodigoOficina.fromApi(this.oficina?.codigo),
        statusPL = statusPLEnum,
        detallePasajeros = pasajerosLocales,
        inclusiones = servicioExistente?.inclusiones ?: emptyList(),
        instrucciones = "",
        observaciones = this.notas ?: "",
        participaciones = participacionesLocales,
        bitacoras = servicioExistente?.bitacoras ?: emptyList(),
        infoVuelo = vueloLocal,
        avisosCorreo = servicioExistente?.avisosCorreo ?: emptyList()
    )
}

private fun generarPasajerosFicticios(
    servicioId: String,
    totalPax: Int,
    idioma: CodigoIdioma?
): List<Pasajero> {
    // Se guarda el CÓDIGO ("EN"), no el nombre en español: la pantalla lo traduce.
    val idiomaCodigo = (idioma ?: CodigoIdioma.ES).name
    val semilla = abs(servicioId.hashCode())
    val cantidad = totalPax.coerceIn(1, 6)
    return List(cantidad) { indice ->
        val nombre = NOMBRES_PASAJEROS_FICTICIOS[(semilla + indice) % NOMBRES_PASAJEROS_FICTICIOS.size]
        Pasajero(
            nombre = nombre,
            idioma = idiomaCodigo,
            esDemo = true
        )
    }
}

private fun generarInfoVueloSiAeropuerto(
    servicioId: String,
    titulo: String,
    pickup: String,
    dropoff: String,
    hora: String
): InfoVuelo? {
    val texto = "$titulo $pickup $dropoff".lowercase()
    val esAeropuerto = listOf(
        "aeropuerto",
        "airport",
        "tepual",
        "merino",
        "ibáñez",
        "ibanez",
        "scl",
        "pmc",
        "puq"
    ).any { texto.contains(it) }

    if (!esAeropuerto) return null

    val numero = 100 + (abs(servicioId.hashCode()) % 800)
    val horaBase = hora.ifBlank { "09:00" }
    return InfoVuelo(
        codigoVuelo = "LA-$numero",
        horaOriginal = horaBase,
        horaActualizada = horaBase,
        retrasado = false,
        esDemo = true
    )
}

private fun mapearEstadoRemoto(statusPL: StatusPL?, estadoTourplan: EstadoTourplan): EstadoServicio {
    if (estadoTourplan == EstadoTourplan.XX || statusPL == StatusPL.CX || statusPL == StatusPL.DL) {
        return EstadoServicio.RECHAZADO
    }
    return when (statusPL) {
        StatusPL.CF -> EstadoServicio.CONFIRMADO
        StatusPL.RQ, null -> EstadoServicio.PENDIENTE
        else -> EstadoServicio.PENDIENTE
    }
}