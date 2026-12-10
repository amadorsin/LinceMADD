package com.example.linceops.ui.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.linceops.R
import com.example.linceops.model.RegistroBitacora
import com.example.linceops.model.Servicio
import com.example.linceops.network.dto.GuiaDto
import com.example.linceops.network.dto.HitoDto
import com.example.linceops.network.dto.IncidenciaDto
import com.example.linceops.network.dto.TransportistaDto
import com.example.linceops.network.dto.VehiculoDto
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

enum class SeccionCoordinacion(val titulo: String, @StringRes val tituloRes: Int) {
    HITOS("Hitos", R.string.coord_tab_hitos),
    INCIDENCIAS("Incidencias", R.string.coord_tab_incidencias),
    BITACORAS("Bitácoras", R.string.coord_tab_bitacoras),
    VUELOS("Vuelos", R.string.coord_tab_vuelos),
    EQUIPO("Equipo", R.string.coord_tab_equipo),
    VEHICULOS("Vehículos", R.string.coord_tab_vehiculos)
}

private enum class FiltroRolEquipo(@StringRes val etiquetaRes: Int) {
    TODOS(R.string.dashboard_todos),
    GUIAS(R.string.coord_filtro_guias),
    CONDUCTORES(R.string.coord_filtro_conductores)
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
    seccionInicial: SeccionCoordinacion = SeccionCoordinacion.HITOS,
    onVolver: () -> Unit,
    onRefrescar: () -> Unit
) {
    var seccionActual by remember(seccionInicial) { mutableStateOf(seccionInicial) }
    var filtroRol by remember { mutableStateOf(FiltroRolEquipo.TODOS) }
    var filtroOficina by remember { mutableStateOf<String?>(null) }

    val sinConductorTexto = stringResource(R.string.crear_sin_conductor)

    val titulosPorServicio = remember(uiState.serviciosTotales) {
        uiState.serviciosTotales.associate { it.id to it.titulo }
    }
    val hitosOrdenados = remember(uiState.hitosCoordinacion) {
        ordenarHitosPorFechaDescendente(uiState.hitosCoordinacion)
    }
    val incidenciasOrdenadas = remember(uiState.incidenciasCoordinacion) {
        ordenarIncidenciasPorFechaDescendente(uiState.incidenciasCoordinacion)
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

    val guiasFiltrados = remember(uiState.guiasSouthbound, filtroRol, filtroOficina) {
        if (filtroRol == FiltroRolEquipo.CONDUCTORES) emptyList()
        else uiState.guiasSouthbound.filter {
            filtroOficina == null || it.oficina?.codigo.equals(filtroOficina, ignoreCase = true)
        }
    }
    val conductoresFiltrados = remember(uiState.transportistasSouthbound, filtroRol, filtroOficina) {
        if (filtroRol == FiltroRolEquipo.GUIAS) emptyList()
        else uiState.transportistasSouthbound.filter {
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
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = LinceSpacing.medium, vertical = LinceSpacing.small),
                horizontalArrangement = Arrangement.spacedBy(LinceSpacing.small)
            ) {
                items(SeccionCoordinacion.entries) { seccion ->
                    val cantidad = when (seccion) {
                        SeccionCoordinacion.HITOS -> hitosOrdenados.size
                        SeccionCoordinacion.INCIDENCIAS -> incidenciasOrdenadas.size
                        SeccionCoordinacion.BITACORAS -> bitacorasOrdenadas.size
                        SeccionCoordinacion.VUELOS -> serviciosConVuelo.size
                        SeccionCoordinacion.EQUIPO -> uiState.guiasSouthbound.size + uiState.transportistasSouthbound.size
                        SeccionCoordinacion.VEHICULOS -> vehiculosLista.size
                    }
                    FilterChip(
                        selected = seccionActual == seccion,
                        onClick = { seccionActual = seccion },
                        label = { Text("${stringResource(seccion.tituloRes)} ($cantidad)") },
                        shape = RoundedCornerShape(50),
                        colors = coordinacionChipColors()
                    )
                }
            }

            if (seccionActual == SeccionCoordinacion.EQUIPO || seccionActual == SeccionCoordinacion.VEHICULOS) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = LinceSpacing.medium)
                        .padding(bottom = LinceSpacing.small),
                    horizontalArrangement = Arrangement.spacedBy(LinceSpacing.small)
                ) {
                    if (seccionActual == SeccionCoordinacion.EQUIPO) {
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
                when (seccionActual) {
                    SeccionCoordinacion.HITOS -> {
                        if (hitosOrdenados.isEmpty()) {
                            item {
                                LinceEmptyState(
                                    title = stringResource(R.string.coord_vacio_hitos_titulo),
                                    description = stringResource(R.string.coord_vacio_hitos_desc),
                                    icon = Icons.Default.CheckCircle
                                )
                            }
                        } else {
                            items(hitosOrdenados) { hito ->
                                HitoCompletoCard(hito, titulosPorServicio)
                            }
                        }
                    }

                    SeccionCoordinacion.INCIDENCIAS -> {
                        if (incidenciasOrdenadas.isEmpty()) {
                            item {
                                LinceEmptyState(
                                    title = stringResource(R.string.coord_vacio_incidencias_titulo),
                                    description = stringResource(R.string.coord_vacio_incidencias_desc),
                                    icon = Icons.Default.Warning
                                )
                            }
                        } else {
                            items(incidenciasOrdenadas) { incidencia ->
                                IncidenciaCompletaCard(incidencia, titulosPorServicio)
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
                        if (guiasFiltrados.isEmpty() && conductoresFiltrados.isEmpty()) {
                            item {
                                LinceEmptyState(
                                    title = stringResource(R.string.coord_vacio_equipo_titulo),
                                    description = stringResource(R.string.coord_vacio_equipo_desc),
                                    icon = Icons.Default.Person
                                )
                            }
                        } else {
                            items(guiasFiltrados) { guia ->
                                GuiaCompletoCard(guia)
                            }
                            items(conductoresFiltrados) { conductor ->
                                ConductorCompletoCard(conductor)
                            }
                        }
                    }

                    SeccionCoordinacion.VEHICULOS -> {
                        if (vehiculosFiltrados.isEmpty()) {
                            item {
                                LinceEmptyState(
                                    title = stringResource(R.string.coord_vacio_vehiculos_titulo),
                                    description = stringResource(R.string.coord_vacio_vehiculos_desc),
                                    icon = Icons.Default.AccountBox
                                )
                            }
                        } else {
                            items(vehiculosFiltrados) { item ->
                                VehiculoCompletoCard(item)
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
                    text = stringResource(R.string.dashboard_srv_tag, servicio.id),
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
                    text = stringResource(R.string.dashboard_srv_tag, servicio.id),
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
                    text = stringResource(R.string.dashboard_srv_tag, hito.servicioId ?: "-"),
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
                    text = "GPS: $coords",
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
                    text = stringResource(R.string.dashboard_srv_tag, incidencia.servicioId ?: "-"),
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
                    text = "${v.tipo ?: stringResource(R.string.coord_unidad)} · ${v.capacidad ?: 0} pax",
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
private fun coordinacionChipColors() = FilterChipDefaults.filterChipColors(
    containerColor = LinceTheme.colors.surfaceContainerHigh,
    labelColor = LinceTheme.colors.textSecondary,
    selectedContainerColor = LinceTheme.colors.greenPrimary,
    selectedLabelColor = LinceTheme.colors.onPrimary
)