package com.example.linceops.model

/*
 * El modelo y los mappers guardan "" cuando un dato no viene informado.
 * El texto visible ("Por informar" / "To be confirmed") lo pone la pantalla
 * con stringResource, así cambia con el idioma del teléfono.
 *
 * Las versiones anteriores guardaban el relleno en español dentro de Room.
 * Esos valores se reconocen aquí y se tratan como "sin dato".
 */
private val RELLENOS_ANTIGUOS = setOf(
    "sin agencia",
    "sin hotel",
    "por informar",
    "por asignar",
    "por definir",
    "unidad asignada",
    "sin requerimientos especiales"
)

/** Devuelve el texto si es un dato real; null si está vacío o es un relleno antiguo. */
fun String?.valorInformado(): String? =
    this?.trim()?.takeIf { it.isNotEmpty() && it.lowercase() !in RELLENOS_ANTIGUOS }

/**
 * Ruta "Origen -> Destino" lista para mostrar: cada tramo sin dato se reemplaza
 * por [porDefinir] (texto traducido que entrega la pantalla).
 */
fun rutaLegible(origenDestino: String, porDefinir: String): String =
    origenDestino.split("->")
        .map { it.valorInformado() ?: porDefinir }
        .joinToString(" -> ")
