package com.example.linceops.utils

import com.example.linceops.model.Servicio

enum class CampoCambio {
    FECHA,
    HORA,
    PICKUP,
    DROPOFF,
    CONDUCTOR,
    GUIA,
    PASAJEROS
}

data class CambioServicio(
    val campo: CampoCambio,
    val anterior: String,
    val nuevo: String
)

/** Código técnico persistido cuando una reasignación no altera campos rastreados. */
const val RESUMEN_REASIGNACION: String = "REASSIGNMENT"

fun detectarCambios(anterior: Servicio, nuevo: Servicio): List<CambioServicio> {
    val cambios = mutableListOf<CambioServicio>()

    fun comparar(campo: CampoCambio, valorAnterior: String?, valorNuevo: String?) {
        val antes = valorAnterior.orEmpty()
        val despues = valorNuevo.orEmpty()
        if (antes != despues) {
            cambios += CambioServicio(campo, antes, despues)
        }
    }

    comparar(CampoCambio.FECHA, anterior.fecha, nuevo.fecha)
    comparar(CampoCambio.HORA, anterior.hora, nuevo.hora)
    comparar(CampoCambio.PICKUP, anterior.pickup, nuevo.pickup)
    comparar(CampoCambio.DROPOFF, anterior.dropoff, nuevo.dropoff)
    comparar(CampoCambio.CONDUCTOR, anterior.conductorId, nuevo.conductorId)
    comparar(CampoCambio.GUIA, anterior.guiaId, nuevo.guiaId)
    comparar(CampoCambio.PASAJEROS, anterior.pasajeros.toString(), nuevo.pasajeros.toString())

    return cambios
}

fun formatearResumenCambios(cambios: List<CambioServicio>): String =
    cambios.joinToString(" · ") { cambio ->
        "${cambio.campo.name}: ${cambio.anterior}→${cambio.nuevo}"
    }
