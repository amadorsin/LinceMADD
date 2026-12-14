package com.example.linceops.utils

import com.example.linceops.model.Servicio

/**
 * Agrupación por referencia de reserva para las pantallas de terreno.
 * Regla del mapper: si la API no trae reserva, reservaId = id del servicio.
 * Ese servicio NO tiene reserva real y nunca se mezcla con otros.
 */
fun Servicio.tieneReservaReal(): Boolean =
    reservaId.isNotBlank() && reservaId != id

private val ordenFechaHora = compareBy<Servicio>({ it.fecha }, { it.hora }, { it.id })

/**
 * Todos los servicios de la misma reserva que [servicio] (incluido él), ordenados por fecha y hora.
 * Si no tiene reserva real, devuelve solo el servicio.
 */
fun serviciosDeLaReserva(servicio: Servicio, todos: List<Servicio>): List<Servicio> {
    if (!servicio.tieneReservaReal()) return listOf(servicio)
    val mismos = todos.filter { it.tieneReservaReal() && it.reservaId == servicio.reservaId }
    val conActual = if (mismos.any { it.id == servicio.id }) mismos else mismos + servicio
    return conActual.distinctBy { it.id }.sortedWith(ordenFechaHora)
}

/**
 * Bloque de la lista de Servicios.
 * [reservaId] != null solo cuando 2 o más servicios comparten la referencia (lleva encabezado).
 */
data class BloqueServicios(
    val reservaId: String?,
    val servicios: List<Servicio>
) {
    /** Máximo de pasajeros entre los servicios: comparten pasajeros, no se suman (Plan de Cierre). */
    val pasajerosReserva: Int get() = servicios.maxOfOrNull { it.pasajeros } ?: 0
}

/**
 * Arma los bloques de la lista respetando el orden que ya trae la pantalla:
 * cada reserva con 2+ servicios aparece donde aparece su primer servicio,
 * con sus servicios juntos y ordenados por fecha y hora.
 */
fun agruparEnBloquesPorReserva(servicios: List<Servicio>): List<BloqueServicios> {
    val porReserva = servicios
        .filter { it.tieneReservaReal() }
        .groupBy { it.reservaId }
        .filterValues { it.size >= 2 }

    val yaAgregadas = mutableSetOf<String>()
    val bloques = mutableListOf<BloqueServicios>()
    servicios.forEach { servicio ->
        val grupo = if (servicio.tieneReservaReal()) porReserva[servicio.reservaId] else null
        when {
            grupo == null -> bloques += BloqueServicios(reservaId = null, servicios = listOf(servicio))
            yaAgregadas.add(servicio.reservaId) ->
                bloques += BloqueServicios(servicio.reservaId, grupo.sortedWith(ordenFechaHora))
            else -> Unit // ya quedó dentro del bloque de su reserva
        }
    }
    return bloques
}
