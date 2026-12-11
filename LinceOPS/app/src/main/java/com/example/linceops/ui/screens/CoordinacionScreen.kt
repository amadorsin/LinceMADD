package com.example.linceops.ui.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBox
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.linceops.R
import com.example.linceops.model.RegistroBitacora
import com.example.linceops.model.Servicio
import com.example.linceops.network.dto.GuiaDto
import com.example.linceops.network.dto.HitoDto
import com.example.linceops.network.dto.IncidenciaDto
import com.example.linceops.network.dto.TransportistaDto
import com.example.linceops.network.dto.VehiculoDto
import com.example.linceops.ui.components.BannerCambioServicio
import com.example.linceops.ui.components.LinceEmptyState
import com.example.linceops.ui.components.LinceStatusBadge
import com.example.linceops.ui.components.LinceStatusTone
import com.example.linceops.ui.components.LinceSurfaceCard
import com.example.linceops.ui.components.LinceSurfaceCardVariant
import com.example.linceops.ui.components.LinceUserAvatar
import com.example.linceops.ui.theme.LinceSpacing
import com.example.linceops.ui.theme.LinceTheme
import com.example.linceops.viewmodel.ServiceUiState
import java.util.Locale

enum class SeccionCoordinacion(@StringRes val tituloRes: Int) {
    SUPERVISION(R.string.coord_tab_supervision),
    BITACORAS(R.string.coord_tab_bitacoras),
    VUELOS(R.string.coord_tab_vuelos),
    EQUIPO(R.string.coord_tab_equipo)
}

enum class FiltroSupervision(@StringRes val etiquetaRes: Int) {
    TODOS(R.string.coord_filtro_todos),
    HITOS(R.string.coord_tab_hitos),
    INCIDENCIAS(R.string.coord_tab_incidencias)
}

internal enum class FiltroRolEquipo(@StringRes val etiquetaRes: Int) {
    TODOS(R.string.coord_filtro_todos),
    GUIAS(R.string.coord_filtro_guias),
    CONDUCTORES(R.string.coord_filtro_conductores),
    VEHICULOS(R.string.coord_tab_vehiculos)
}

internal sealed interface SupervisionItem {
    val clave: String
    val servicioId: String?
    val fechaIso: String?
    val identificador: Long

    data class Hito(val dto: HitoDto) : SupervisionItem {
        override val clave: String = "hito-${dto.id ?: dto.hashCode()}"
        override val servicioId: String? = dto.servicioId
        override val fechaIso: String? = dto.timestampRegistro
        override val identificador: Long = dto.id ?: 0L
    }

    data class Incidencia(val dto: IncidenciaDto) : SupervisionItem {
        override val clave: String = "incidencia-${dto.id ?: dto.hashCode()}"
        override val servicioId: String? = dto.servicioId
        override val fechaIso: String? = dto.fechaHora
        override val identificador: Long = dto.id ?: 0L
    }
}

internal fun construirSupervision(
    hitos: List<HitoDto>,
    incidencias: List<IncidenciaDto>,
    filtro: FiltroSupervision
): List<SupervisionItem> {
    val elementos = buildList {
        if (filtro != FiltroSupervision.INCIDENCIAS) {
            addAll(hitos.map { SupervisionItem.Hito(it) })
        }
        if (filtro != FiltroSupervision.HITOS) {
            addAll(incidencias.map { SupervisionItem.Incidencia(it) })
        }
    }
    return elementos.sortedWith(
        compareByDescending<SupervisionItem> { claveFechaOrdenable(it.fechaIso) }
            .thenByDescending { it.identificador }
    )
}

/** Identificador legible y acotado para mostrar en tarjetas de supervisión. */
internal fun formatearIdServicioCorto(servicioId: String?): String {
    val limpio = servicioId?.trim().orEmpty()
    return when {
        limpio.isEmpty() -> "-"
        limpio.length <= 8 -> limpio
        else -> limpio.take(8)
    }
}

private data class VehiculoConConductor(
    val vehiculo: VehiculoDto,
    val conductorNombre: String,
    val oficinaCodigo: String
)

private data class BitacoraConServicio(
    val servicio: Servicio,
    val registro: RegistroBitacora
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoordinacionScreen(
    uiState: ServiceUiState,
    seccionInicial: SeccionCoordinacion = SeccionCoordinacion.SUPERVISION,
    onVolver: () -> Unit,
    onRefrescar: () -> Unit,
    onMarcarAvisoLeido: (Long) -> Unit = {}
) {
    var seccionActual by remember(seccionInicial) { mutableStateOf(seccionInicial) }
    var filtroSupervision by remember(uiState.filtroSupervision) {
        mutableStateOf(uiState.filtroSupervision)
    }
    var filtroRol by remember { mutableStateOf(FiltroRolEquipo.TODOS) }
    var filtroOficina by remember { mutableStateOf<String?>(null) }

    val sinConductorTexto = stringResource(R.string.crear_sin_conductor)

    val titulosPorServicio = remember(uiState.serviciosTotales) {
        uiState.serviciosTotales.associate { it.id to it.titulo }
    }
    val supervisionItems = remember(
        uiState.hitosCoordinacion,
        uiState.incidenciasCoordinacion,
        filtroSupervision
    ) {
        construirSupervision(
            hitos = uiState.hitosCoordinacion,
            incidencias = uiState.incidenciasCoordinacion,
            filtro = filtroSupervision
        )
    }
    val bitacorasOrdenadas = remember(uiState.serviciosTotales) {
        uiState.serviciosTotales
            .flatMap { srv -> srv.bitacoras.map { BitacoraConServicio(srv, it) } }
            .sortedByDescending { it.registro.fechaHoraMillis }
    }
    val serviciosConVuelo = remember(uiState.serviciosTotales) {
        uiState.serviciosTotales
            .filter { it.infoVuelo != null }
            .sortedWith(
                compareByDescending<Servicio> { it.infoVuelo?.retrasado == true }
                    .thenByDescending { it.infoVuelo?.actualizadoEnMillis ?: 0L }
            )
    }
    val vehiculosLista = remember(uiState.transportistasSouthbound, sinConductorTexto) {
        uiState.transportistasSouthbound.flatMap { conductor ->
            val nombre = conductor.nombre ?: sinConductorTexto
            val oficina = conductor.oficina?.codigo ?: "-"
            conductor.vehiculos.map { v -> VehiculoConConductor(v, nombre, oficina) }
        }
    }
    val oficinasDisponibles = remember(uiState.guiasSouthbound, uiState.transportistasSouthbound) {
        (uiState.guiasSouthbound.mapNotNull { it.oficina?.codigo } +
                uiState.transportistasSouthbound.mapNotNull { it.oficina?.codigo })
            .distinct()
            .sorted()
    }

    val guiasFiltrados = remember(uiState.guiasSouthbound, filtroOficina) {
        uiState.guiasSouthbound.filter {
            filtroOficina == null || it.oficina?.codigo.equals(filtroOficina, ignoreCase = true)
        }
    }
    val conductoresFiltrados = remember(uiState.transportistasSouthbound, filtroOficina) {
        uiState.transportistasSouthbound.filter {
            filtroOficina == null || it.oficina?.codigo.equals(filtroOficina, ignoreCase = true)
        }
    }
    val vehiculosFiltrados = remember(vehiculosLista, filtroOficina) {
        vehiculosLista.filter {
            filtroOficina == null || it.oficinaCodigo.equals(filtroOficina, ignoreCase = true)
        }
    }

    Scaffold(
        containerColor = LinceTheme.colors.background,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Text(
                            text = stringResource(R.string.coord_titulo),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onVolver) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.coord_volver)
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = onRefrescar) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = stringResource(R.string.coord_actualizar)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = LinceTheme.colors.background,
                        titleContentColor = LinceTheme.colors.textPrimary
                    )
                )
                HorizontalDivider(color = LinceTheme.colors.outlineVariant.copy(alpha = 0.6f))
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = LinceSpacing.medium, vertical = LinceSpacing.small),
                horizontalArrangement = Arrangement.spacedBy(LinceSpacing.xSmall)
            ) {
                SeccionCoordinacion.entries.forEach { seccion ->
                    CompactSectionChip(
                        text = stringResource(seccion.tituloRes),
                        selected = seccionActual == seccion,
                        onClick = { seccionActual = seccion },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            when (seccionActual) {
                SeccionCoordinacion.SUPERVISION -> {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = LinceSpacing.medium)
                            .padding(bottom = LinceSpacing.small),
                        horizontalArrangement = Arrangement.spacedBy(LinceSpacing.small)
                    ) {
                        items(FiltroSupervision.entries) { filtro ->
                            val cantidad = when (filtro) {
                                FiltroSupervision.TODOS ->
                                    uiState.hitosCoordinacion.size + uiState.incidenciasCoordinacion.size
                                FiltroSupervision.HITOS -> uiState.hitosCoordinacion.size
                                FiltroSupervision.INCIDENCIAS -> uiState.incidenciasCoordinacion.size
                            }
                            FilterChip(
                                selected = filtroSupervision == filtro,
                                onClick = { filtroSupervision = filtro },
                                label = {
                                    Text(
                                        stringResource(
                                            R.string.coord_filtro_count,
                                            stringResource(filtro.etiquetaRes),
                                            cantidad
                                        )
                                    )
                                },
                                shape = RoundedCornerShape(50),
                                colors = coordinacionChipColors()
                            )
                        }
                    }
                }

                SeccionCoordinacion.EQUIPO -> {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = LinceSpacing.medium),
                        horizontalArrangement = Arrangement.spacedBy(LinceSpacing.small)
                    ) {
                        items(FiltroRolEquipo.entries) { rol ->
                            FilterChip(
                                selected = filtroRol == rol,
                                onClick = { filtroRol = rol },
                                label = { Text(stringResource(rol.etiquetaRes)) },
                                shape = RoundedCornerShape(50),
                                colors = coordinacionChipColors()
                            )
                        }
                    }
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = LinceSpacing.medium)
                            .padding(top = LinceSpacing.xSmall, bottom = LinceSpacing.small),
                        horizontalArrangement = Arrangement.spacedBy(LinceSpacing.small)
                    ) {
                        item {
                            FilterChip(
                                selected = filtroOficina == null,
                                onClick = { filtroOficina = null },
                                label = { Text(stringResource(R.string.coord_todas_oficinas)) },
                                shape = RoundedCornerShape(50),
                                colors = coordinacionChipColors()
                            )
                        }
                        items(oficinasDisponibles) { oficina ->
                            FilterChip(
                                selected = filtroOficina == oficina,
                                onClick = { filtroOficina = oficina },
                                label = { Text(oficina) },
                                shape = RoundedCornerShape(50),
                                colors = coordinacionChipColors()
                            )
                        }
                    }
                }

                SeccionCoordinacion.BITACORAS, SeccionCoordinacion.VUELOS -> Unit
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = LinceSpacing.medium,
                    end = LinceSpacing.medium,
                    top = LinceSpacing.xSmall,
                    bottom = 32.dp
                ),
                verticalArrangement = Arrangement.spacedBy(LinceSpacing.small)
            ) {
                if (uiState.avisosSinLeer.isNotEmpty()) {
                    items(
                        items = uiState.avisosSinLeer,
                        key = { aviso -> "aviso-${aviso.id}" }
                    ) { aviso ->
                        BannerCambioServicio(
                            aviso = aviso,
                            onEntendido = { onMarcarAvisoLeido(aviso.id) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                when (seccionActual) {
                    SeccionCoordinacion.SUPERVISION -> {
                        if (supervisionItems.isEmpty()) {
                            item {
                                val titulo = when (filtroSupervision) {
                                    FiltroSupervision.HITOS -> R.string.coord_vacio_hitos_titulo
                                    FiltroSupervision.INCIDENCIAS -> R.string.coord_vacio_incidencias_titulo
                                    FiltroSupervision.TODOS -> R.string.coord_vacio_supervision_titulo
                                }
                                val descripcion = when (filtroSupervision) {
                                    FiltroSupervision.HITOS -> R.string.coord_vacio_hitos_desc
                                    FiltroSupervision.INCIDENCIAS -> R.string.coord_vacio_incidencias_desc
                                    FiltroSupervision.TODOS -> R.string.coord_vacio_supervision_desc
                                }
                                LinceEmptyState(
                                    title = stringResource(titulo),
                                    description = stringResource(descripcion),
                                    icon = if (filtroSupervision == FiltroSupervision.INCIDENCIAS) {
                                        Icons.Default.Warning
                                    } else {
                                        Icons.Default.CheckCircle
                                    }
                                )
                            }
                        } else {
                            items(supervisionItems, key = { it.clave }) { item ->
                                when (item) {
                                    is SupervisionItem.Hito ->
                                        HitoCompletoCard(item.dto, titulosPorServicio)
                                    is SupervisionItem.Incidencia ->
                                        IncidenciaCompletaCard(item.dto, titulosPorServicio)
                                }
                            }
                        }
                    }

                    SeccionCoordinacion.BITACORAS -> {
                        if (bitacorasOrdenadas.isEmpty()) {
                            item {
                                LinceEmptyState(
                                    title = stringResource(R.string.coord_vacio_bitacoras_titulo),
                                    description = stringResource(R.string.coord_vacio_bitacoras_desc),
                                    icon = Icons.Default.Edit
                                )
                            }
                        } else {
                            items(bitacorasOrdenadas) { item ->
                                BitacoraAuditoriaCard(item)
                            }
                        }
                    }

                    SeccionCoordinacion.VUELOS -> {
                        if (serviciosConVuelo.isEmpty()) {
                            item {
                                LinceEmptyState(
                                    title = stringResource(R.string.coord_vacio_vuelos_titulo),
                                    description = stringResource(R.string.coord_vacio_vuelos_desc),
                                    icon = Icons.Default.DateRange
                                )
                            }
                        } else {
                            items(serviciosConVuelo) { servicio ->
                                VueloAuditoriaCard(servicio)
                            }
                        }
                    }

                    SeccionCoordinacion.EQUIPO -> {
                        val mostrarGuias = filtroRol == FiltroRolEquipo.TODOS ||
                                filtroRol == FiltroRolEquipo.GUIAS
                        val mostrarConductores = filtroRol == FiltroRolEquipo.TODOS ||
                                filtroRol == FiltroRolEquipo.CONDUCTORES
                        val mostrarVehiculos = filtroRol == FiltroRolEquipo.TODOS ||
                                filtroRol == FiltroRolEquipo.VEHICULOS
                        val hayGuias = mostrarGuias && guiasFiltrados.isNotEmpty()
                        val hayConductores = mostrarConductores && conductoresFiltrados.isNotEmpty()
                        val hayVehiculos = mostrarVehiculos && vehiculosFiltrados.isNotEmpty()

                        if (!hayGuias && !hayConductores && !hayVehiculos) {
                            item {
                                val soloVehiculos = filtroRol == FiltroRolEquipo.VEHICULOS
                                LinceEmptyState(
                                    title = stringResource(
                                        if (soloVehiculos) {
                                            R.string.coord_vacio_vehiculos_titulo
                                        } else {
                                            R.string.coord_vacio_equipo_titulo
                                        }
                                    ),
                                    description = stringResource(
                                        if (soloVehiculos) {
                                            R.string.coord_vacio_vehiculos_desc
                                        } else {
                                            R.string.coord_vacio_equipo_desc
                                        }
                                    ),
                                    icon = if (soloVehiculos) Icons.Default.AccountBox else Icons.Default.Person
                                )
                            }
                        } else {
                            if (hayGuias) {
                                items(guiasFiltrados) { guia -> GuiaCompletoCard(guia) }
                            }
                            if (hayConductores) {
                                items(conductoresFiltrados) { conductor -> ConductorCompletoCard(conductor) }
                            }
                            if (hayVehiculos) {
                                items(vehiculosFiltrados) { item -> VehiculoCompletoCard(item) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BitacoraAuditoriaCard(item: BitacoraConServicio) {
    val registro = item.registro
    val servicio = item.servicio
    val tonoEstado = when {
        registro.estado.contains("atenci", ignoreCase = true) -> LinceStatusTone.Error
        registro.estado.contains("seguimiento", ignoreCase = true) -> LinceStatusTone.Info
        else -> LinceStatusTone.Success
    }

    LinceSurfaceCard(variant = LinceSurfaceCardVariant.Default) {
        Column(verticalArrangement = Arrangement.spacedBy(LinceSpacing.xSmall)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LinceStatusBadge(text = registro.categoria, tone = LinceStatusTone.Info)
                    LinceStatusBadge(text = registro.estado, tone = tonoEstado)
                }
                LinceStatusBadge(
                    text = stringResource(
                        R.string.coord_srv_id,
                        formatearIdServicioCorto(servicio.id)
                    ),
                    tone = LinceStatusTone.Neutral
                )
            }
            Text(
                text = servicio.titulo,
                style = MaterialTheme.typography.titleSmall,
                color = LinceTheme.colors.textPrimary,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "${registro.autorNombre} · ${formatearFechaHora(registro.fechaHoraMillis)}",
                style = MaterialTheme.typography.labelSmall,
                color = LinceTheme.colors.textSecondary
            )
            Text(
                text = registro.descripcion,
                style = MaterialTheme.typography.bodySmall,
                color = LinceTheme.colors.textPrimary
            )
            registro.evidenciaSimulada?.takeIf { it.isNotBlank() }?.let { adjunto ->
                Text(
                    text = stringResource(R.string.detalle_bitacora_evidencia, adjunto),
                    style = MaterialTheme.typography.labelSmall,
                    color = LinceTheme.colors.greenDark,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun VueloAuditoriaCard(servicio: Servicio) {
    val vuelo = servicio.infoVuelo ?: return
    LinceSurfaceCard(variant = LinceSurfaceCardVariant.Default) {
        Column(verticalArrangement = Arrangement.spacedBy(LinceSpacing.xSmall)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LinceStatusBadge(
                        text = stringResource(R.string.vuelo_codigo_badge, vuelo.codigoVuelo),
                        tone = LinceStatusTone.Info
                    )
                    LinceStatusBadge(
                        text = if (vuelo.retrasado) {
                            stringResource(R.string.detalle_vuelo_retrasado)
                        } else {
                            stringResource(R.string.detalle_vuelo_en_horario)
                        },
                        tone = if (vuelo.retrasado) LinceStatusTone.Error else LinceStatusTone.Success
                    )
                }
                LinceStatusBadge(
                    text = stringResource(
                        R.string.coord_srv_id,
                        formatearIdServicioCorto(servicio.id)
                    ),
                    tone = LinceStatusTone.Neutral
                )
            }
            Text(
                text = servicio.titulo,
                style = MaterialTheme.typography.titleSmall,
                color = LinceTheme.colors.textPrimary,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = stringResource(
                    R.string.coord_vuelo_horario,
                    vuelo.horaOriginal,
                    vuelo.horaActualizada,
                    servicio.fecha
                ),
                style = MaterialTheme.typography.bodySmall,
                color = LinceTheme.colors.textSecondary
            )
            if (vuelo.retrasado && !vuelo.motivoRetraso.isNullOrBlank()) {
                Text(
                    text = stringResource(R.string.coord_vuelo_motivo, vuelo.motivoRetraso),
                    style = MaterialTheme.typography.bodySmall,
                    color = LinceTheme.colors.error,
                    fontWeight = FontWeight.Medium
                )
            }
            vuelo.actualizadoEnMillis?.let { millis ->
                Text(
                    text = stringResource(R.string.coord_vuelo_actualizacion, formatearFechaHora(millis)),
                    style = MaterialTheme.typography.labelSmall,
                    color = LinceTheme.colors.textSecondary
                )
            }
            if (servicio.avisosCorreo.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.coord_vuelo_avisos, servicio.avisosCorreo.size),
                    style = MaterialTheme.typography.labelSmall,
                    color = LinceTheme.colors.greenDark,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun HitoCompletoCard(hito: HitoDto, titulosPorServicio: Map<String, String>) {
    val autor = hito.usuario?.nombre?.takeIf { it.isNotBlank() } ?: stringResource(R.string.coord_sin_autor)
    val fecha = formatearFechaIsoCorta(hito.timestampRegistro)
    val tituloServicio = hito.servicioId?.let { titulosPorServicio[it] }
    val coords = if (hito.latitudMarcaje != null && hito.longitudMarcaje != null) {
        String.format(Locale.US, "%.4f, %.4f", hito.latitudMarcaje, hito.longitudMarcaje)
    } else null

    LinceSurfaceCard(variant = LinceSurfaceCardVariant.Default) {
        Column(verticalArrangement = Arrangement.spacedBy(LinceSpacing.xSmall)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = LinceTheme.colors.success,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(LinceSpacing.xSmall))
                    Text(
                        text = hito.tipo ?: stringResource(R.string.dashboard_hito),
                        style = MaterialTheme.typography.titleSmall,
                        color = LinceTheme.colors.textPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                LinceStatusBadge(
                    text = stringResource(
                        R.string.coord_srv_id,
                        formatearIdServicioCorto(hito.servicioId)
                    ),
                    tone = LinceStatusTone.Success
                )
            }
            Text(
                text = "$autor · $fecha",
                style = MaterialTheme.typography.bodySmall,
                color = LinceTheme.colors.textSecondary
            )
            if (!tituloServicio.isNullOrBlank()) {
                Text(
                    text = tituloServicio,
                    style = MaterialTheme.typography.bodySmall,
                    color = LinceTheme.colors.textPrimary,
                    fontWeight = FontWeight.Medium
                )
            }
            if (coords != null) {
                Text(
                    text = stringResource(R.string.coord_gps, coords),
                    style = MaterialTheme.typography.labelSmall,
                    color = LinceTheme.colors.textSecondary
                )
            }
        }
    }
}

@Composable
private fun IncidenciaCompletaCard(incidencia: IncidenciaDto, titulosPorServicio: Map<String, String>) {
    val autor = incidencia.usuario?.nombre?.takeIf { it.isNotBlank() } ?: stringResource(R.string.coord_sin_autor)
    val fecha = formatearFechaIsoCorta(incidencia.fechaHora)
    val tituloServicio = incidencia.servicioId?.let { titulosPorServicio[it] }

    LinceSurfaceCard(variant = LinceSurfaceCardVariant.Default) {
        Column(verticalArrangement = Arrangement.spacedBy(LinceSpacing.xSmall)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = LinceTheme.colors.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(LinceSpacing.xSmall))
                    Text(
                        text = incidencia.motivo ?: stringResource(R.string.dashboard_incidencia),
                        style = MaterialTheme.typography.titleSmall,
                        color = LinceTheme.colors.error,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                LinceStatusBadge(
                    text = stringResource(
                        R.string.coord_srv_id,
                        formatearIdServicioCorto(incidencia.servicioId)
                    ),
                    tone = LinceStatusTone.Error
                )
            }
            Text(
                text = "$autor · $fecha",
                style = MaterialTheme.typography.bodySmall,
                color = LinceTheme.colors.textSecondary
            )
            if (!tituloServicio.isNullOrBlank()) {
                Text(
                    text = tituloServicio,
                    style = MaterialTheme.typography.bodySmall,
                    color = LinceTheme.colors.textPrimary,
                    fontWeight = FontWeight.Medium
                )
            }
            if (!incidencia.detalle.isNullOrBlank()) {
                Text(
                    text = incidencia.detalle,
                    style = MaterialTheme.typography.bodySmall,
                    color = LinceTheme.colors.textSecondary
                )
            }
        }
    }
}

@Composable
private fun GuiaCompletoCard(guia: GuiaDto) {
    val nombre = guia.nombre ?: stringResource(R.string.coord_sin_nombre)
    val iniciales = nombre.split(" ").filter { it.isNotBlank() }.take(2)
        .mapNotNull { it.firstOrNull()?.uppercaseChar() }.joinToString("").ifBlank { "G" }
    val idiomas = guia.idiomas.mapNotNull { it.codigo }.joinToString(", ")
        .ifBlank { stringResource(R.string.coord_sin_idiomas) }

    LinceSurfaceCard(variant = LinceSurfaceCardVariant.Default) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(LinceSpacing.small),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LinceUserAvatar(initials = iniciales, size = 40.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = nombre,
                    style = MaterialTheme.typography.titleSmall,
                    color = LinceTheme.colors.textPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(LinceSpacing.xSmall)) {
                    LinceStatusBadge(text = stringResource(R.string.rol_guia), tone = LinceStatusTone.Success)
                    LinceStatusBadge(text = guia.oficina?.codigo ?: "-", tone = LinceStatusTone.Info)
                }
                Text(
                    text = stringResource(R.string.coord_idiomas, idiomas),
                    style = MaterialTheme.typography.bodySmall,
                    color = LinceTheme.colors.textSecondary
                )
                val serviciosTexto = guia.totalServicios?.let { stringResource(R.string.coord_servicios_count, it) }
                val meta = buildList {
                    guia.evaluacionPromedio?.let { add("★ ${String.format(Locale.US, "%.1f", it)}") }
                    serviciosTexto?.let { add(it) }
                }.joinToString(" · ")
                if (meta.isNotBlank()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelSmall,
                        color = LinceTheme.colors.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun ConductorCompletoCard(conductor: TransportistaDto) {
    val nombre = conductor.nombre ?: stringResource(R.string.coord_sin_nombre)
    val iniciales = nombre.split(" ").filter { it.isNotBlank() }.take(2)
        .mapNotNull { it.firstOrNull()?.uppercaseChar() }.joinToString("").ifBlank { "C" }
    val vehiculosTexto = conductor.vehiculos.joinToString(", ") { v ->
        listOfNotNull(v.patente, v.tipo).joinToString(" ")
    }.ifBlank { stringResource(R.string.coord_sin_vehiculo_asignado) }

    LinceSurfaceCard(variant = LinceSurfaceCardVariant.Default) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(LinceSpacing.small),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LinceUserAvatar(initials = iniciales, size = 40.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = nombre,
                    style = MaterialTheme.typography.titleSmall,
                    color = LinceTheme.colors.textPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(LinceSpacing.xSmall)) {
                    LinceStatusBadge(text = stringResource(R.string.rol_conductor), tone = LinceStatusTone.Neutral)
                    LinceStatusBadge(text = conductor.oficina?.codigo ?: "-", tone = LinceStatusTone.Info)
                }
                Text(
                    text = stringResource(R.string.coord_flota, vehiculosTexto),
                    style = MaterialTheme.typography.bodySmall,
                    color = LinceTheme.colors.textSecondary
                )
                val serviciosTexto = conductor.totalServicios?.let { stringResource(R.string.coord_servicios_count, it) }
                val meta = buildList {
                    conductor.evaluacionPromedio?.let { add("★ ${String.format(Locale.US, "%.1f", it)}") }
                    serviciosTexto?.let { add(it) }
                }.joinToString(" · ")
                if (meta.isNotBlank()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelSmall,
                        color = LinceTheme.colors.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun VehiculoCompletoCard(item: VehiculoConConductor) {
    val v = item.vehiculo
    LinceSurfaceCard(variant = LinceSurfaceCardVariant.Default) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = v.patente ?: stringResource(R.string.coord_sin_patente),
                    style = MaterialTheme.typography.titleSmall,
                    color = LinceTheme.colors.textPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(
                        R.string.coord_unidad_capacidad,
                        v.tipo ?: stringResource(R.string.coord_unidad),
                        v.capacidad ?: 0
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = LinceTheme.colors.textSecondary
                )
                Text(
                    text = stringResource(R.string.coord_conductor_label, item.conductorNombre),
                    style = MaterialTheme.typography.labelSmall,
                    color = LinceTheme.colors.textSecondary
                )
            }
            LinceStatusBadge(text = item.oficinaCodigo, tone = LinceStatusTone.Info)
        }
    }
}

@Composable
private fun CompactSectionChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LinceTheme.colors
    val container = if (selected) colors.greenPrimary else colors.surfaceContainerHigh
    val content = if (selected) colors.onPrimary else colors.textSecondary
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(container)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            color = content,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun coordinacionChipColors() = FilterChipDefaults.filterChipColors(
    containerColor = LinceTheme.colors.surfaceContainerHigh,
    labelColor = LinceTheme.colors.textSecondary,
    selectedContainerColor = LinceTheme.colors.greenPrimary,
    selectedLabelColor = LinceTheme.colors.onPrimary
)
