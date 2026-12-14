package com.example.linceops.model

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Datos que la app junta sola al hacer check-out.
 * Se muestran como bloque de solo lectura arriba del texto que escribe el usuario.
 */
data class DatosInformeCierre(
    val servicioId: String,
    val titulo: String,
    /** null = el servicio no trae reserva real (reservaId == id). */
    val reservaId: String?,
    val checkInMillis: Long?,
    val checkOutMillis: Long,
    /** Distancia al punto de término al obtener la ubicación; null si no hay punto en el mapa. */
    val distanciaMetros: Double?,
    val radioMetros: Int,
    val pasajeros: Int,
    val incidencias: Int,
    val vuelo: InfoVuelo?
)

/**
 * Textos ya traducidos. La pantalla los llena con stringResource(...),
 * así esta lógica no depende de Android y se puede probar con JUnit.
 * [duracionHoras] y [duracionMinutos] son formatos: "%1$d h %2$d min" y "%1$d min".
 */
data class EtiquetasInforme(
    val servicio: String,
    val reserva: String,
    val checkIn: String,
    val checkOut: String,
    val duracion: String,
    val duracionHoras: String,
    val duracionMinutos: String,
    val distancia: String,
    val enRango: String,
    val fueraRango: String,
    val sinDato: String,
    val pasajeros: String,
    val incidencias: String,
    val vuelo: String,
    val retrasado: String,
    val aTiempo: String,
    val informe: String
)

object InformeCierre {

    /** Largo mínimo del texto del usuario para habilitar "Confirmar check-out". */
    const val MIN_CARACTERES = 10

    /** Categoría con la que el informe queda guardado en la bitácora del servicio. */
    const val CATEGORIA = "Informe de cierre"

    fun esValido(texto: String): Boolean = texto.trim().length >= MIN_CARACTERES

    fun caracteresFaltantes(texto: String): Int =
        (MIN_CARACTERES - texto.trim().length).coerceAtLeast(0)

    /** Minutos entre check-in y check-out; null si falta el check-in o las horas no cuadran. */
    fun duracionMinutos(checkInMillis: Long?, checkOutMillis: Long): Long? {
        if (checkInMillis == null || checkOutMillis < checkInMillis) return null
        return (checkOutMillis - checkInMillis) / 60_000L
    }

    fun formatearDuracion(minutos: Long, etiquetas: EtiquetasInforme): String =
        if (minutos >= 60) {
            String.format(Locale.ROOT, etiquetas.duracionHoras, minutos / 60, minutos % 60)
        } else {
            String.format(Locale.ROOT, etiquetas.duracionMinutos, minutos)
        }

    fun formatearHora(millis: Long, zona: TimeZone = TimeZone.getDefault()): String =
        SimpleDateFormat("HH:mm", Locale.ROOT).apply { timeZone = zona }.format(Date(millis))

    /**
     * Agrega una frase rápida al final del texto, separada por punto.
     * Si la frase ya está escrita no la repite.
     */
    fun agregarPlantilla(textoActual: String, frase: String): String {
        val base = textoActual.trimEnd()
        if (base.isEmpty()) return frase
        if (base.contains(frase, ignoreCase = true)) return textoActual
        val separador = if (base.last() in ".!?") " " else ". "
        return base + separador + frase
    }

    /** Líneas del bloque automático, en el idioma de [etiquetas]. */
    fun lineasAutomaticas(
        datos: DatosInformeCierre,
        etiquetas: EtiquetasInforme,
        zona: TimeZone = TimeZone.getDefault()
    ): List<String> {
        val sinDato = etiquetas.sinDato
        val duracion = duracionMinutos(datos.checkInMillis, datos.checkOutMillis)
            ?.let { formatearDuracion(it, etiquetas) } ?: sinDato
        val distancia = datos.distanciaMetros?.let { metros ->
            val estado = if (metros <= datos.radioMetros) etiquetas.enRango else etiquetas.fueraRango
            "${metros.toInt()} m ($estado)"
        } ?: sinDato

        return buildList {
            add("${etiquetas.servicio}: #${datos.servicioId} · ${datos.titulo}")
            add("${etiquetas.reserva}: ${datos.reservaId?.takeIf { it.isNotBlank() } ?: sinDato}")
            add("${etiquetas.checkIn}: ${datos.checkInMillis?.let { formatearHora(it, zona) } ?: sinDato}")
            add("${etiquetas.checkOut}: ${formatearHora(datos.checkOutMillis, zona)}")
            add("${etiquetas.duracion}: $duracion")
            add("${etiquetas.distancia}: $distancia")
            add("${etiquetas.pasajeros}: ${datos.pasajeros}")
            add("${etiquetas.incidencias}: ${datos.incidencias}")
            datos.vuelo?.let { vuelo ->
                val estado = if (vuelo.retrasado) etiquetas.retrasado else etiquetas.aTiempo
                add("${etiquetas.vuelo}: ${vuelo.codigoVuelo} · ${vuelo.horaActualizada} ($estado)")
            }
        }
    }

    /** Texto final que se guarda como entrada de bitácora. */
    fun construirTexto(
        datos: DatosInformeCierre,
        textoUsuario: String,
        etiquetas: EtiquetasInforme,
        zona: TimeZone = TimeZone.getDefault()
    ): String = buildString {
        lineasAutomaticas(datos, etiquetas, zona).forEach { appendLine(it) }
        appendLine()
        append("${etiquetas.informe}: ")
        append(textoUsuario.trim())
    }
}
