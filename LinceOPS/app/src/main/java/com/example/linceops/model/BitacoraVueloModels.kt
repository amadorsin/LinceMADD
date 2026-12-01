package com.example.linceops.model

import java.util.UUID

data class RegistroBitacora(
    val id: String = UUID.randomUUID().toString(),
    val autorId: String,
    val autorNombre: String,
    val categoria: String, // "Ruta", "Aeropuerto", "Pasajeros", "Incidente"
    val descripcion: String,
    val fechaHoraMillis: Long,
    val estado: String = "REGISTRADO",
    val evidenciaSimulada: String? = null
)

data class InfoVuelo(
    val codigoVuelo: String,
    val horaOriginal: String,
    val horaActualizada: String = horaOriginal,
    val retrasado: Boolean = false,
    val motivoRetraso: String? = null,
    val actualizadoEnMillis: Long? = null
)

data class RegistroAvisoCorreo(
    val destinatarioFicticio: String,
    val asunto: String,
    val resumen: String,
    val fechaHoraMillis: Long
)