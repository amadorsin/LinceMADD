package com.example.linceops.utils

import com.example.linceops.model.EstadoServicio
import com.example.linceops.model.ParticipacionServicio
import com.example.linceops.model.Servicio

/**
 * Fase de marcaje que ve el usuario conectado.
 *
 * El estado general de un servicio con conductor y guía queda "En curso" hasta que
 * los dos hacen check-out. Si Marcaje usara ese estado, quien ya terminó seguiría viendo
 * "Registrar Check-Out" y el servidor rechazaría el segundo intento.
 * Sin usuario o sin participación propia (administrador) se usa el estado general.
 */
fun estadoParaMarcaje(servicio: Servicio, usuarioId: String?): EstadoServicio =
    participacionPropia(servicio, usuarioId)?.estado ?: servicio.estado

/** Participaciones cuyos check-in y check-out se muestran: solo la propia si existe. */
fun participacionesParaMarcaje(servicio: Servicio, usuarioId: String?): List<ParticipacionServicio> =
    participacionPropia(servicio, usuarioId)?.let { listOf(it) } ?: servicio.participaciones

private fun participacionPropia(servicio: Servicio, usuarioId: String?): ParticipacionServicio? =
    usuarioId?.let { id -> servicio.participaciones.firstOrNull { it.usuarioId == id } }
