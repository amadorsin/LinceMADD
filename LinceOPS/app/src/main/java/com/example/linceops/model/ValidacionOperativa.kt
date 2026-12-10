package com.example.linceops.model

import java.text.SimpleDateFormat
import java.util.Locale

sealed interface ResultadoValidacion {
    data object Valido : ResultadoValidacion
    data class Invalido(val mensaje: String) : ResultadoValidacion
}

object ValidacionOperativa {

    fun validarBitacora(
        categoria: String,
        descripcion: String
    ): ResultadoValidacion {
        if (categoria.trim().isBlank() || descripcion.trim().isBlank()) {
            return ResultadoValidacion.Invalido(
                "La categoría y la descripción de la bitácora son obligatorias."
            )
        }
        return ResultadoValidacion.Valido
    }

    fun validarRechazo(motivo: String): ResultadoValidacion {
        if (motivo.trim().isBlank()) {
            return ResultadoValidacion.Invalido(
                "El motivo de rechazo es obligatorio."
            )
        }
        return ResultadoValidacion.Valido
    }

    fun validarTransicionEstado(
        estadoActual: EstadoServicio,
        nuevoEstado: EstadoServicio,
        tieneCheckIn: Boolean = false
    ): ResultadoValidacion {
        val permitido = when (estadoActual) {
            EstadoServicio.PENDIENTE ->
                nuevoEstado == EstadoServicio.CONFIRMADO || nuevoEstado == EstadoServicio.RECHAZADO
            EstadoServicio.CONFIRMADO ->
                nuevoEstado == EstadoServicio.EN_CURSO
            EstadoServicio.EN_CURSO ->
                nuevoEstado == EstadoServicio.FINALIZADO
            EstadoServicio.RECHAZADO, EstadoServicio.FINALIZADO ->
                false
        }
        if (!permitido) {
            return ResultadoValidacion.Invalido("Cambio de estado no permitido.")
        }
        if (nuevoEstado == EstadoServicio.FINALIZADO && !tieneCheckIn) {
            return ResultadoValidacion.Invalido("Primero debes registrar el check-in.")
        }
        return ResultadoValidacion.Valido
    }

    fun validarActualizacionVuelo(
        horaActualizada: String,
        retrasado: Boolean,
        motivoRetraso: String?,
        codigoVuelo: String?
    ): ResultadoValidacion {
        val horaLimpia = horaActualizada.trim()
        if (!esHoraValida(horaLimpia)) {
            return ResultadoValidacion.Invalido("La hora del vuelo debe tener formato HH:mm válido.")
        }
        val motivoLimpio = motivoRetraso?.trim()?.takeIf { it.isNotBlank() }
        if (retrasado && motivoLimpio == null) {
            return ResultadoValidacion.Invalido("Indica el motivo del retraso del vuelo.")
        }
        if (codigoVuelo.isNullOrBlank()) {
            return ResultadoValidacion.Invalido("El código del vuelo es obligatorio.")
        }
        return ResultadoValidacion.Valido
    }

    fun esHoraValida(hora: String): Boolean {
        if (!Regex("""^\d{2}:\d{2}$""").matches(hora)) return false
        return runCatching {
            val parser = SimpleDateFormat("HH:mm", Locale.ROOT).apply { isLenient = false }
            val fecha = parser.parse(hora) ?: return false
            parser.format(fecha) == hora
        }.getOrDefault(false)
    }
}