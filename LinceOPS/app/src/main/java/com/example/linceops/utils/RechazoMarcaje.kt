package com.example.linceops.utils

import androidx.annotation.StringRes
import com.example.linceops.R

/**
 * Texto traducido para un rechazo de marcaje del backend, según su código.
 * Devuelve null si el código no es conocido: en ese caso se muestra el texto del servidor.
 */
@StringRes
fun textoRechazoMarcaje(codigo: String?): Int? = when (codigo?.trim()?.uppercase()) {
    "FUERA_DE_GEOCERCA" -> R.string.marcaje_rechazo_geocerca
    "HORARIO_INVALIDO" -> R.string.marcaje_rechazo_horario
    else -> null
}
