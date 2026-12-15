package com.example.linceops.utils

import com.example.linceops.model.EstadoServicio

/** Estados que ya no requieren seguimiento: no cuentan como "activos" en el Dashboard. */
val ESTADOS_CERRADOS: Set<EstadoServicio> = setOf(
    EstadoServicio.FINALIZADO,
    EstadoServicio.RECHAZADO
)

/** Orden fijo de las oficinas en la barra del Dashboard. */
val OFICINAS_DASHBOARD: List<String> = listOf("SCL", "PUX", "PUQ")

/** Servicios activos = todos menos Finalizado y Rechazado. */
fun contarActivos(estados: List<EstadoServicio>): Int =
    estados.count { it !in ESTADOS_CERRADOS }

/** Servicios en estado Pendiente (los que requieren gestión del coordinador). */
fun contarPendientes(estados: List<EstadoServicio>): Int =
    estados.count { it == EstadoServicio.PENDIENTE }

/**
 * Agrupa conteos (clave de oficina, cantidad) en el orden SCL, PUX, PUQ.
 * Ignora mayúsculas/minúsculas, suma claves repetidas y deja en 0 las oficinas que no aparecen.
 * Las claves desconocidas o nulas se descartan.
 */
fun conteoPorOficina(conteos: List<Pair<String?, Int>>): List<Pair<String, Int>> =
    OFICINAS_DASHBOARD.map { codigo ->
        codigo to conteos
            .filter { (clave, _) -> clave.equals(codigo, ignoreCase = true) }
            .sumOf { (_, cantidad) -> cantidad.coerceAtLeast(0) }
    }

/**
 * Porcentajes enteros que SIEMPRE suman 100 (método del mayor resto).
 * 1) Se calcula el porcentaje exacto y se trunca.
 * 2) Lo que falta para 100 se reparte de a 1 punto, empezando por el decimal más grande.
 * Ejemplo: 14, 8 y 6 de 28 → 50,0 / 28,57 / 21,43 → truncado 50, 28, 21 (= 99)
 * → falta 1 → va a PUX (0,57 es el mayor resto) → 50, 29, 21.
 * Si el total es 0 devuelve todo en 0 (no hay nada que repartir).
 */
fun porcentajesQueSuman100(valores: List<Int>): List<Int> {
    val positivos = valores.map { it.coerceAtLeast(0) }
    val total = positivos.sum()
    if (total == 0) return positivos.map { 0 }
    val exactos = positivos.map { it * 100.0 / total }
    val base = exactos.map { it.toInt() }.toMutableList()
    var resto = 100 - base.sum()
    exactos.indices
        .sortedByDescending { exactos[it] - base[it] }
        .forEach { indice ->
            if (resto > 0) {
                base[indice]++
                resto--
            }
        }
    return base
}
