package com.example.linceops.utils

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Regla GPS pura y desacoplada de Android.
 * Replica el criterio de [GeocercaService] del backend: distancia Haversine <= radio (150 m).
 */
object ReglaGeocerca {

    const val RADIO_METROS: Double = 150.0
    const val PRECISION_MAXIMA_METROS: Float = 50f
    const val RADIO_TIERRA_METROS: Double = 6_371_000.0

    sealed interface Resultado {
        data class EnRango(val distanciaMetros: Double) : Resultado
        data class FueraDeRango(val distanciaMetros: Double) : Resultado
        data class PrecisionInsuficiente(val precisionMetros: Float) : Resultado
    }

    fun distanciaMetros(
        lat1: Double,
        lon1: Double,
        lat2: Double,
        lon2: Double
    ): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        return 2 * RADIO_TIERRA_METROS * atan2(sqrt(a), sqrt(1 - a))
    }

    fun evaluar(
        latObjetivo: Double,
        lonObjetivo: Double,
        latActual: Double,
        lonActual: Double,
        precisionMetros: Float,
        radioMetros: Double = RADIO_METROS,
        precisionMaximaMetros: Float = PRECISION_MAXIMA_METROS,
        validarPrecision: Boolean = true
    ): Resultado {
        if (validarPrecision && precisionMetros > precisionMaximaMetros) {
            return Resultado.PrecisionInsuficiente(precisionMetros)
        }
        val distancia = distanciaMetros(
            lat1 = latObjetivo,
            lon1 = lonObjetivo,
            lat2 = latActual,
            lon2 = lonActual
        )
        return if (distancia <= radioMetros) {
            Resultado.EnRango(distancia)
        } else {
            Resultado.FueraDeRango(distancia)
        }
    }
}
