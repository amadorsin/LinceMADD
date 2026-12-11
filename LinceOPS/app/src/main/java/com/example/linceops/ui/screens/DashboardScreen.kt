package com.example.linceops.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.AccountBox
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.linceops.R
import com.example.linceops.model.EstadoServicio
import com.example.linceops.model.RolUsuario
import com.example.linceops.model.Servicio
import com.example.linceops.model.rutaLegible
import com.example.linceops.model.valorInformado
import com.example.linceops.ui.components.DashboardSkeleton
import com.example.linceops.ui.components.EfectoScrollBarraInferior
import com.example.linceops.ui.components.LinceButton
import com.example.linceops.ui.components.LinceButtonVariant
import com.example.linceops.ui.components.LinceDivider
import com.example.linceops.ui.components.LinceEmptyState
import com.example.linceops.ui.components.LinceKpiCard
import com.example.linceops.ui.components.LinceSectionHeader
import com.example.linceops.ui.components.LinceStatusBadge
import com.example.linceops.ui.components.LinceStatusTone
import com.example.linceops.ui.components.LinceSurfaceCard
import com.example.linceops.ui.components.LinceSurfaceCardVariant
import com.example.linceops.ui.components.LinceUserAvatar
import com.example.linceops.ui.theme.LinceSpacing
import com.example.linceops.ui.theme.LinceTheme
import com.example.linceops.ui.theme.*
import com.example.linceops.utils.contarActivos
import com.example.linceops.utils.contarPendientes
import com.example.linceops.utils.conteoPorOficina
import com.example.linceops.utils.porcentajesQueSuman100
import com.example.linceops.viewmodel.ServiceUiState

@Composable
fun DashboardScreen(
    rolUsuario: RolUsuario,
    uiState: ServiceUiState,
    onIniciarMarcaje: (String) -> Unit,
    onCrearServicio: () -> Unit = {},
    onAbrirCoordinacion: (SeccionCoordinacion) -> Unit = {},
    onVerDetalleServicio: (String) -> Unit = {},
    onVerServicios: (EstadoServicio?) -> Unit = {},
    onScrollBarra: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (uiState.isLoading && uiState.serviciosTotales.isEmpty()) {
        DashboardSkeleton(modifier = modifier)
        return
    }

    val listState = rememberLazyListState()
    EfectoScrollBarraInferior(listState = listState, onVisibleChange = onScrollBarra)
    val context = LocalContext.current
    val usuario = uiState.usuarioLogueado
    val nombreUsuario = usuario?.nombre ?: stringResource(R.string.dashboard_usuario)
    val iniciales = nombreUsuario
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .mapNotNull { it.firstOrNull()?.uppercaseChar() }
        .joinToString("")

    val datosDashboard = uiState.copy(servicios = uiState.serviciosTotales)

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .background(LinceTheme.colors.background),
        contentPadding = PaddingValues(
            start = LinceSpacing.medium,
            end = LinceSpacing.medium,
            top = LinceSpacing.medium,
            bottom = 124.dp
        ),
        verticalArrangement = Arrangement.spacedBy(LinceSpacing.medium)
    ) {
        item {
            val topographicColor = LinceTheme.colors.greenPrimary.copy(alpha = 0.055f)
            Box(modifier = Modifier.fillMaxWidth()) {
                Canvas(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(width = 138.dp, height = 112.dp)
                ) {
                    for (index in 0..4) {
                        drawArc(
                            color = topographicColor,
                            startAngle = 185f + index * 5f,
                            sweepAngle = 145f,
                            useCenter = false,
                            topLeft = Offset(size.width * 0.16f + index * 5f, size.height * 0.04f + index * 6f),
                            size = androidx.compose.ui.geometry.Size(
                                size.width * 0.88f - index * 7f,
                                size.height * 0.84f - index * 7f
                            ),
                            style = Stroke(width = 1.1.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(LinceSpacing.small)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(LinceSpacing.xSmall)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "LINCE OPS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LinceTheme.colors.greenPrimary,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.1.sp
                                )
                                Text(
                                    text = "  ·  ${nombreRol(context, rolUsuario).uppercase()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LinceTheme.colors.textSecondary,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = LinceTheme.colors.goldAccent,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(LinceSpacing.xSmall))
                                Text(
                                    text = stringResource(R.string.dashboard_base_operativa),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = LinceTheme.colors.textSecondary
                                )
                            }
                        }
                        if (rolUsuario == RolUsuario.ADMINISTRADOR) {
                            BotonAvisos(
                                cantidad = uiState.avisosSinLeer.size,
                                onClick = { onAbrirCoordinacion(SeccionCoordinacion.SUPERVISION) }
                            )
                            Spacer(modifier = Modifier.width(LinceSpacing.xSmall))
                        }
                        LinceUserAvatar(
                            initials = iniciales.ifBlank { "LO" },
                            size = 44.dp
                        )
                    }

                    Text(
                        text = stringResource(R.string.dashboard_hola, nombreUsuario),
                        style = MaterialTheme.typography.headlineSmall,
                        color = LinceTheme.colors.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = LinceTheme.colors.success,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(LinceSpacing.xSmall))
                        Text(
                            text = stringResource(R.string.dashboard_turno),
                            style = MaterialTheme.typography.bodySmall,
                            color = LinceTheme.colors.textSecondary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        item {
            when (rolUsuario) {
                RolUsuario.ADMINISTRADOR -> DashboardManagerView(
                    uiState = datosDashboard,
                    onCrearServicio = onCrearServicio,
                    onAbrirCoordinacion = onAbrirCoordinacion,
                    onVerServicios = onVerServicios
                )
                RolUsuario.CONDUCTOR -> DashboardDriverView(
                    uiState = datosDashboard,
                    onIniciarMarcaje = onIniciarMarcaje,
                    onVerDetalleServicio = onVerDetalleServicio
                )
                RolUsuario.GUIA -> DashboardGuiaView(
                    uiState = datosDashboard,
                    onIniciarMarcaje = onIniciarMarcaje,
                    onVerDetalleServicio = onVerDetalleServicio
                )
            }
        }
    }
}

@Composable
private fun DashboardManagerView(
    uiState: ServiceUiState,
    onCrearServicio: () -> Unit,
    onAbrirCoordinacion: (SeccionCoordinacion) -> Unit,
    onVerServicios: (EstadoServicio?) -> Unit
) {
    val usuario = uiState.usuarioLogueado
    val estados = uiState.servicios.map { servicio ->
        usuario?.let { servicio.estadoPara(it) } ?: servicio.estado
    }
    val activos = contarActivos(estados)
    val pendientes = contarPendientes(estados)

    // Barra por oficina: usa el resumen de Southbound si llegó; si no (sin conexión),
    // cuenta los servicios guardados en el teléfono.
    val conteos: List<Pair<String?, Int>> = uiState.resumenOperativo?.porOficina
        ?.takeIf { it.isNotEmpty() }
        ?.map { it.clave to it.servicios }
        ?: uiState.servicios.map { it.oficina.name to 1 }

    Column(verticalArrangement = Arrangement.spacedBy(LinceSpacing.medium)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(LinceSpacing.mediumSmall)
        ) {
            LinceKpiCard(
                value = "$activos",
                label = stringResource(R.string.dashboard_kpi_activos),
                supportingText = stringResource(R.string.dashboard_kpi_seguimiento),
                icon = Icons.AutoMirrored.Filled.List,
                modifier = Modifier.weight(1f).fillMaxHeight(),
                onClick = { onVerServicios(null) }
            )
            LinceKpiCard(
                value = "$pendientes",
                label = stringResource(R.string.dashboard_kpi_pendientes),
                supportingText = stringResource(R.string.dashboard_kpi_gestion),
                icon = Icons.Default.Warning,
                accentColor = LinceTheme.colors.warning,
                modifier = Modifier.weight(1f).fillMaxHeight(),
                onClick = { onVerServicios(EstadoServicio.PENDIENTE) }
            )
        }
        LinceButton(
            text = stringResource(R.string.dashboard_abrir_coordinacion),
            onClick = { onAbrirCoordinacion(SeccionCoordinacion.SUPERVISION) },
            icon = Icons.AutoMirrored.Filled.List,
            variant = LinceButtonVariant.Primary,
            fullWidth = true
        )
        LinceButton(
            text = stringResource(R.string.dashboard_asignacion_local),
            onClick = onCrearServicio,
            icon = Icons.Default.Add,
            variant = LinceButtonVariant.Outline,
            fullWidth = true
        )
        BarraOficinas(oficinas = conteoPorOficina(conteos))
    }
}

@Composable
private fun BarraOficinas(oficinas: List<Pair<String, Int>>) {
    val total = oficinas.sumOf { it.second }
    val porcentajes = porcentajesQueSuman100(oficinas.map { it.second })
    val colores = listOf(
        LinceTheme.colors.greenPrimary,
        LinceTheme.colors.greenDark,
        LinceTheme.colors.goldAccent
    )

    LinceSurfaceCard(variant = LinceSurfaceCardVariant.Default) {
        Column(verticalArrangement = Arrangement.spacedBy(LinceSpacing.mediumSmall)) {
            LinceSectionHeader(
                title = stringResource(R.string.dashboard_oficinas_titulo),
                subtitle = stringResource(R.string.dashboard_oficinas_subtitulo, total)
            )
            if (total > 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(RoundedCornerShape(50)),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    oficinas.forEachIndexed { index, (_, cantidad) ->
                        if (cantidad > 0) {
                            Box(
                                modifier = Modifier
                                    .weight(cantidad.toFloat())
                                    .fillMaxHeight()
                                    .background(colores[index % colores.size])
                            )
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(LinceSpacing.small)
            ) {
                oficinas.forEachIndexed { index, (codigo, cantidad) ->
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(colores[index % colores.size], CircleShape)
                        )
                        Spacer(modifier = Modifier.width(LinceSpacing.xSmall))
                        Column {
                            Text(
                                text = codigo,
                                style = MaterialTheme.typography.labelSmall,
                                color = LinceTheme.colors.textSecondary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = stringResource(
                                    R.string.dashboard_oficina_detalle,
                                    cantidad,
                                    porcentajes[index]
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                color = LinceTheme.colors.textPrimary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BotonAvisos(cantidad: Int, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        BadgedBox(
            badge = {
                if (cantidad > 0) {
                    Badge { Text(if (cantidad > 9) "9+" else "$cantidad") }
                }
            }
        ) {
            Icon(
                imageVector = Icons.Default.Notifications,
                contentDescription = stringResource(R.string.dashboard_avisos_cd, cantidad),
                tint = if (cantidad > 0) LinceTheme.colors.goldAccent else LinceTheme.colors.textSecondary
            )
        }
    }
}

@Composable
private fun DashboardDriverView(
    uiState: ServiceUiState,
    onIniciarMarcaje: (String) -> Unit,
    onVerDetalleServicio: (String) -> Unit
) {
    val usuario = uiState.usuarioLogueado
    val servicio = uiState.servicios.firstOrNull { item ->
        val estado = usuario?.let { item.estadoPara(it) } ?: item.estado
        estado == EstadoServicio.CONFIRMADO || estado == EstadoServicio.EN_CURSO
    }

    if (servicio == null) {
        LinceSurfaceCard {
            LinceSectionHeader(
                title = stringResource(R.string.dashboard_mis_servicios),
                action = {
                    LinceStatusBadge(
                    text = stringResource(R.string.dashboard_visibles, uiState.servicios.size),
                    tone = LinceStatusTone.Neutral
                    )
                }
            )
            LinceEmptyState(
                title = stringResource(R.string.dashboard_sin_confirmados),
                description = stringResource(R.string.dashboard_consulta_feed),
                icon = Icons.Default.DateRange
            )
        }
        return
    }

    val estado = usuario?.let { servicio.estadoPara(it) } ?: servicio.estado
    LinceSurfaceCard(
        modifier = Modifier.clickable { onVerDetalleServicio(servicio.id) },
        variant = LinceSurfaceCardVariant.Highlighted
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(LinceSpacing.medium)) {
            LinceSectionHeader(
                title = stringResource(R.string.dashboard_proximo_servicio),
                action = {
                    LinceStatusBadge(
                        text = nombreEstado(LocalContext.current, estado),
                        tone = tonoEstado(estado)
                    )
                }
            )
            Text(
                text = servicio.titulo,
                style = MaterialTheme.typography.titleLarge,
                color = LinceTheme.colors.textPrimary,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            LinceDivider()
            MetadatoServicio(
                icono = Icons.Default.DateRange,
                texto = stringResource(
                    R.string.dashboard_fecha_hora_oficina,
                    servicio.fecha,
                    servicio.hora,
                    servicio.oficina
                )
            )
            val pickup = servicio.pickup.valorInformado() ?: stringResource(R.string.detalle_por_definir)
            val vehiculo = servicio.vehiculo.valorInformado() ?: stringResource(R.string.dato_por_informar)
            MetadatoServicio(
                icono = Icons.Default.LocationOn,
                texto = if (servicio.dropoff.isNotBlank()) {
                    stringResource(
                        R.string.dashboard_pickup_dropoff,
                        pickup,
                        servicio.dropoff
                    )
                } else {
                    stringResource(R.string.servicios_pickup, pickup)
                }
            )
            MetadatoServicio(
                icono = Icons.Default.Person,
                texto = if (servicio.capacidadVehiculo > 0) {
                    stringResource(
                        R.string.dashboard_pax_unidad,
                        servicio.pasajeros,
                        servicio.capacidadVehiculo,
                        vehiculo
                    )
                } else {
                    stringResource(
                        R.string.dashboard_pax_unidad_sin_cap,
                        servicio.pasajeros,
                        vehiculo
                    )
                }
            )
            LinceButton(
                text = stringResource(R.string.dashboard_iniciar_marcaje),
                onClick = { onIniciarMarcaje(servicio.id) },
                variant = LinceButtonVariant.Primary,
                fullWidth = true
            )
        }
    }
}

@Composable
private fun DashboardGuiaView(
    uiState: ServiceUiState,
    onIniciarMarcaje: (String) -> Unit,
    onVerDetalleServicio: (String) -> Unit
) {
    val usuario = uiState.usuarioLogueado
    val servicioMarcaje = uiState.servicios.firstOrNull { item ->
        val estado = usuario?.let { item.estadoPara(it) } ?: item.estado
        estado == EstadoServicio.CONFIRMADO || estado == EstadoServicio.EN_CURSO
    }
    val servicio = servicioMarcaje ?: uiState.servicios.firstOrNull()

    if (servicio == null) {
        LinceSurfaceCard {
            LinceSectionHeader(
                title = stringResource(R.string.dashboard_panel_guia),
                action = {
                    LinceStatusBadge(
                        text = stringResource(R.string.dashboard_asignados, uiState.servicios.size),
                        tone = LinceStatusTone.Neutral
                    )
                }
            )
            LinceEmptyState(
                title = stringResource(R.string.dashboard_sin_asignados),
                description = stringResource(R.string.dashboard_consulta_feed),
                icon = Icons.Default.Face
            )
        }
        return
    }

    val estado = usuario?.let { servicio.estadoPara(it) } ?: servicio.estado
    LinceSurfaceCard(
        modifier = Modifier.clickable { onVerDetalleServicio(servicio.id) },
        variant = LinceSurfaceCardVariant.Highlighted
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(LinceSpacing.medium)) {
            LinceSectionHeader(
                title = if (estado == EstadoServicio.EN_CURSO) {
                    stringResource(R.string.dashboard_servicio_en_curso)
                } else {
                    stringResource(R.string.dashboard_proximo_asignado)
                },
                action = {
                    LinceStatusBadge(
                        text = nombreEstado(LocalContext.current, estado),
                        tone = tonoEstado(estado)
                    )
                }
            )
            Text(
                text = servicio.titulo,
                style = MaterialTheme.typography.titleLarge,
                color = LinceTheme.colors.textPrimary,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            LinceDivider()
            MetadatoServicio(
                icono = Icons.Default.LocationOn,
                texto = rutaLegible(servicio.origenDestino, stringResource(R.string.detalle_por_definir))
            )
            MetadatoServicio(
                icono = Icons.Default.DateRange,
                texto = stringResource(R.string.dashboard_fecha_hora, servicio.fecha, servicio.hora)
            )
            MetadatoServicio(
                icono = Icons.Default.Person,
                texto = stringResource(R.string.dashboard_pasajeros, servicio.pasajeros)
            )
            if (servicioMarcaje != null) {
                LinceButton(
                    text = stringResource(R.string.dashboard_iniciar_marcaje),
                    onClick = { onIniciarMarcaje(servicioMarcaje.id) },
                    variant = LinceButtonVariant.Primary,
                    fullWidth = true
                )
            }
        }
    }
}

@Composable
private fun MetadatoServicio(
    icono: androidx.compose.ui.graphics.vector.ImageVector,
    texto: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(LinceSpacing.small)
    ) {
        Icon(
            imageVector = icono,
            contentDescription = null,
            tint = LinceTheme.colors.greenPrimary,
            modifier = Modifier.size(17.dp)
        )
        Text(
            text = texto,
            style = MaterialTheme.typography.bodySmall,
            color = LinceTheme.colors.textSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun tonoEstado(estado: EstadoServicio): LinceStatusTone = when (estado) {
    EstadoServicio.PENDIENTE -> LinceStatusTone.Warning
    EstadoServicio.CONFIRMADO -> LinceStatusTone.Success
    EstadoServicio.EN_CURSO -> LinceStatusTone.Info
    EstadoServicio.FINALIZADO -> LinceStatusTone.Neutral
    EstadoServicio.RECHAZADO -> LinceStatusTone.Error
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun InicioScreenPreview() {
    LinceOPSTheme {
        DashboardScreen(
            rolUsuario = RolUsuario.CONDUCTOR,
            uiState = ServiceUiState(),
            onIniciarMarcaje = {},
            onCrearServicio = {}
        )
    }
}
