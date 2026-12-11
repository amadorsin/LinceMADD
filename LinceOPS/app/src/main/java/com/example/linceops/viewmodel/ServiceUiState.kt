package com.example.linceops.viewmodel

import androidx.annotation.StringRes
import com.example.linceops.data.local.AvisoCambioEntity
import com.example.linceops.model.EstadoServicio
import com.example.linceops.model.Servicio
import com.example.linceops.model.Usuario
import com.example.linceops.network.dto.GeocercaDto
import com.example.linceops.network.dto.GuiaDto
import com.example.linceops.network.dto.HitoDto
import com.example.linceops.network.dto.IncidenciaDto
import com.example.linceops.network.dto.ResumenDto
import com.example.linceops.network.dto.TransportistaDto
import com.example.linceops.ui.screens.FiltroSupervision

data class ServiceUiState(
    val usuarioLogueado: Usuario? = null,
    val servicios: List<Servicio> = emptyList(),
    val serviciosTotales: List<Servicio> = emptyList(),
    val isLoading: Boolean = false,
    val errorLogin: String? = null,
    val filtroEstado: EstadoServicio? = null,
    val filtroFecha: String? = null,
    val filtroOficina: String? = null,
    val filtroStatusPL: String? = null,
    val mensaje: String? = null,
    val error: String? = null,
    /** Mensaje traducible (id de strings.xml). La UI lo convierte a texto con getString. */
    @StringRes val mensajeRes: Int? = null,
    /** Error traducible (id de strings.xml). La UI lo convierte a texto con getString. */
    @StringRes val errorRes: Int? = null,
    /** Número que se inserta en mensajeRes (%1$d), por ejemplo los marcajes en cola. */
    val mensajeArg: Int? = null,
    val diasBloqueados: List<String> = emptyList(),
    val resumenOperativo: ResumenDto? = null,
    val guiasSouthbound: List<GuiaDto> = emptyList(),
    val transportistasSouthbound: List<TransportistaDto> = emptyList(),
    val geocercas: List<GeocercaDto> = emptyList(),
    val hitosCoordinacion: List<HitoDto> = emptyList(),
    val incidenciasCoordinacion: List<IncidenciaDto> = emptyList(),
    val filtroSupervision: FiltroSupervision = FiltroSupervision.TODOS,
    val avisosSinLeer: List<AvisoCambioEntity> = emptyList(),
    val hitosPendientesSync: Int = 0,
    val sincronizandoOffline: Boolean = false,
    val errorSyncOffline: String? = null
)