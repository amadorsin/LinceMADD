package com.example.linceops.repository

/**
 * El backend rechazó el marcaje (HTTP 400).
 * [codigo] es el campo "error" de la respuesta (FUERA_DE_GEOCERCA, HORARIO_INVALIDO, ...).
 * Sigue siendo IllegalArgumentException y conserva el texto del servidor en [message].
 */
class MarcajeRechazadoException(
    val codigo: String?,
    mensaje: String
) : IllegalArgumentException(mensaje)
