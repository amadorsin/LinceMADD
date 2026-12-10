package com.example.linceops.model

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.linceops.R

data class TutorialStep(
    @StringRes val tituloRes: Int,
    @StringRes val descripcionRes: Int,
    val icono: ImageVector
)

object TutorialStepsProvider {

    fun obtenerPasosParaRol(rol: RolUsuario): List<TutorialStep> = when (rol) {
        RolUsuario.CONDUCTOR -> listOf(
            TutorialStep(
                tituloRes = R.string.tutorial_conductor_1_titulo,
                descripcionRes = R.string.tutorial_conductor_1_desc,
                icono = Icons.AutoMirrored.Filled.List
            ),
            TutorialStep(
                tituloRes = R.string.tutorial_conductor_2_titulo,
                descripcionRes = R.string.tutorial_conductor_2_desc,
                icono = Icons.Default.LocationOn
            ),
            TutorialStep(
                tituloRes = R.string.tutorial_conductor_3_titulo,
                descripcionRes = R.string.tutorial_conductor_3_desc,
                icono = Icons.Rounded.Edit
            ),
            TutorialStep(
                tituloRes = R.string.tutorial_conductor_4_titulo,
                descripcionRes = R.string.tutorial_conductor_4_desc,
                icono = Icons.Default.DateRange
            )
        )

        RolUsuario.GUIA -> listOf(
            TutorialStep(
                tituloRes = R.string.tutorial_guia_1_titulo,
                descripcionRes = R.string.tutorial_guia_1_desc,
                icono = Icons.AutoMirrored.Filled.List
            ),
            TutorialStep(
                tituloRes = R.string.tutorial_guia_2_titulo,
                descripcionRes = R.string.tutorial_guia_2_desc,
                icono = Icons.Default.CheckCircle
            ),
            TutorialStep(
                tituloRes = R.string.tutorial_guia_3_titulo,
                descripcionRes = R.string.tutorial_guia_3_desc,
                icono = Icons.Rounded.Edit
            ),
            TutorialStep(
                tituloRes = R.string.tutorial_guia_4_titulo,
                descripcionRes = R.string.tutorial_guia_4_desc,
                icono = Icons.Default.AccountCircle
            )
        )

        RolUsuario.ADMINISTRADOR -> listOf(
            TutorialStep(
                tituloRes = R.string.tutorial_admin_1_titulo,
                descripcionRes = R.string.tutorial_admin_1_desc,
                icono = Icons.AutoMirrored.Filled.List
            ),
            TutorialStep(
                tituloRes = R.string.tutorial_admin_2_titulo,
                descripcionRes = R.string.tutorial_admin_2_desc,
                icono = Icons.Default.Add
            ),
            TutorialStep(
                tituloRes = R.string.tutorial_admin_3_titulo,
                descripcionRes = R.string.tutorial_admin_3_desc,
                icono = Icons.Default.LocationOn
            ),
            TutorialStep(
                tituloRes = R.string.tutorial_admin_4_titulo,
                descripcionRes = R.string.tutorial_admin_4_desc,
                icono = Icons.Default.AccountCircle
            )
        )
    }
}