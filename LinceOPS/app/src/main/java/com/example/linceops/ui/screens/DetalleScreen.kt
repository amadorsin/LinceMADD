package com.example.linceops.ui.screens

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.rounded.AccountBox
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.linceops.R
import com.example.linceops.model.CodigoIdioma
import com.example.linceops.model.EstadoServicio
import com.example.linceops.model.InfoVuelo
import com.example.linceops.model.Marcaje
import com.example.linceops.model.RegistroAvisoCorreo
import com.example.linceops.model.RegistroBitacora
import com.example.linceops.model.RolUsuario
import com.example.linceops.model.Servicio
import com.example.linceops.model.rutaLegible
import com.example.linceops.model.valorInformado
import com.example.linceops.ui.components.BitacoraDialog
import com.example.linceops.ui.components.LinceButton
import com.example.linceops.ui.components.LinceButtonVariant
import com.example.linceops.ui.components.LinceDivider
import com.example.linceops.ui.components.LinceSectionHeader
import com.example.linceops.ui.components.LinceStatusBadge
import com.example.linceops.ui.components.LinceStatusTone
import com.example.linceops.ui.components.LinceSurfaceCard
import com.example.linceops.ui.components.LinceSurfaceCardVariant
import com.example.linceops.ui.components.LinceUserAvatar
import com.example.linceops.ui.components.BannerCambioServicio
import com.example.linceops.ui.components.FilaAcordeon
import com.example.linceops.ui.components.TarjetaReservaServicios
import com.example.linceops.ui.components.VueloDialog
import com.example.linceops.ui.theme.*
import com.example.linceops.data.local.AvisoCambioEntity
import com.example.linceops.utils.EmailAvisoHelper
import com.example.linceops.utils.tieneReservaReal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetalleScreen(
    servicio: Servicio,
    rolUsuario: RolUsuario,
    onAceptar: () -> Unit,
    onRechazar: () -> Unit,
    onReasignar: () -> Unit,
    onIrAMarcaje: () -> Unit,
    usuarioId: String? = null,
    nombresPorId: Map<String, String> = emptyMap(),
    onRegistrarBitacora: (
        categoria: String,
        descripcion: String,
        estado: String,
        evidenciaSimulada: String?
    ) -> Unit = { _, _, _, _ -> },
    onActualizarVuelo: (
        horaActualizada: String,
        retrasado: Boolean,
        motivoRetraso: String?,
        codigoVuelo: String?
    ) -> Unit = { _, _, _, _ -> },
    onRegistrarAvisoCorreo: (
        destinatario: String,
        asunto: String,
        resumen: String
    ) -> Unit = { _, _, _ -> },
    /** Servicios con la misma referencia de reserva (incluye este), ver serviciosDeLaReserva. */
    serviciosReserva: List<Servicio> = emptyList(),
    onAbrirServicio: (String) -> Unit = {},
    /** Avisos de cambio sin leer de este servicio (los genera el detector de David). */
    avisosServicio: List<AvisoCambioEntity> = emptyList(),
    onAvisoEntendido: (Long) -> Unit = {}
) {
    val context = LocalContext.current
    var mostrarDialogoBitacora by remember { mutableStateOf(false) }
    var mostrarDialogoVuelo by remember { mutableStateOf(false) }

    val idReferencia = usuarioId ?: when (rolUsuario) {
        RolUsuario.CONDUCTOR -> servicio.conductorId
        RolUsuario.GUIA -> servicio.guiaId
        else -> null
    }

    val estadoActual = if (rolUsuario == RolUsuario.ADMINISTRADOR) {
        servicio.estado
    } else {
        servicio.participaciones
            .firstOrNull { it.usuarioId == idReferencia }
            ?.estado ?: servicio.estado
    }

    val puedeAgregarBitacora = rolUsuario == RolUsuario.CONDUCTOR || rolUsuario == RolUsuario.GUIA
    val puedeMarcar = puedeAgregarBitacora &&
            (estadoActual == EstadoServicio.CONFIRMADO || estadoActual == EstadoServicio.EN_CURSO)

    val tieneAcciones =
        (rolUsuario == RolUsuario.ADMINISTRADOR && estadoActual == EstadoServicio.RECHAZADO) ||
                puedeMarcar ||
                (estadoActual == EstadoServicio.PENDIENTE && rolUsuario != RolUsuario.ADMINISTRADOR)

    if (mostrarDialogoBitacora) {
        BitacoraDialog(
            onDismiss = { mostrarDialogoBitacora = false },
            onConfirmar = { categoria, descripcion, estado, evidenciaSimulada ->
                onRegistrarBitacora(categoria, descripcion, estado, evidenciaSimulada)
                mostrarDialogoBitacora = false
            }
        )
    }

    val infoVueloActual = servicio.infoVuelo
    if (mostrarDialogoVuelo && infoVueloActual != null) {
        VueloDialog(
            codigoVuelo = infoVueloActual.codigoVuelo,
            horaOriginal = infoVueloActual.horaOriginal,
            horaActualInicial = infoVueloActual.horaActualizada,
            retrasadoInicial = infoVueloActual.retrasado,
            motivoInicial = infoVueloActual.motivoRetraso.orEmpty(),
            onDismiss = { mostrarDialogoVuelo = false },
            onConfirmar = { horaActualizada, retrasado, motivoRetraso ->
                onActualizarVuelo(
                    horaActualizada,
                    retrasado,
                    motivoRetraso,
                    infoVueloActual.codigoVuelo
                )
                mostrarDialogoVuelo = false
            }
        )
    }

    Scaffold(
        containerColor = LinceTheme.colors.background,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (servicio.tieneReservaReal()) {
                                    stringResource(
                                        R.string.detalle_cabecera,
                                        servicio.reservaId,
                                        servicio.id,
                                        servicio.oficina.name
                                    )
                                } else {
                                    stringResource(
                                        R.string.detalle_cabecera_sin_reserva,
                                        servicio.id,
                                        servicio.oficina.name
                                    )
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = LinceTheme.colors.textSecondary,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(LinceSpacing.small))
                            EstadoBadge(
                                estado = estadoActual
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
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = LinceSpacing.medium,
                        end = LinceSpacing.medium,
                        top = LinceSpacing.small,
                        bottom = 100.dp
                    ),
                verticalArrangement = Arrangement.spacedBy(LinceSpacing.mediumSmall)
            ) {
                // Banner "Servicio modificado" (componente de David); Entendido lo marca como leído
                avisosServicio.forEach { aviso ->
                    BannerCambioServicio(
                        aviso = aviso,
                        onEntendido = { onAvisoEntendido(aviso.id) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("detalle_banner_aviso_${aviso.id}")
                    )
                }

                LinceSurfaceCard(
                    variant = LinceSurfaceCardVariant.Highlighted,
                    contentPadding = LinceSpacing.medium
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(LinceSpacing.small)) {
                        Text(
                            text = servicio.titulo,
                            style = MaterialTheme.typography.headlineSmall,
                            color = LinceTheme.colors.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            softWrap = true,
                            overflow = TextOverflow.Clip
                        )
                        LinceDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(LinceSpacing.small),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LinceStatusBadge(
                                modifier = Modifier.weight(1f),
                                text = stringResource(R.string.detalle_id, servicio.id),
                                tone = LinceStatusTone.Neutral
                            )
                            servicio.statusPL?.let { pl ->
                                LinceStatusBadge(
                                    text = stringResource(R.string.detalle_pl, pl.name),
                                    tone = LinceStatusTone.Neutral
                                )
                            }
                        }
                        LinceStatusBadge(
                            modifier = Modifier.fillMaxWidth(),
                            text = stringResource(
                                R.string.detalle_tipo_linea,
                                nombreTipo(context, servicio.tipo).uppercase(Locale.getDefault()),
                                servicio.srv.name,
                                servicio.oficina.name
                            ),
                            tone = LinceStatusTone.Info
                        )
                    }
                }

                // Tarjeta de Estado de Vuelo (servicios aeroportuarios)
                if (infoVueloActual != null) {
                    TarjetaEstadoVuelo(
                        infoVuelo = infoVueloActual,
                        onEditarVuelo = { mostrarDialogoVuelo = true },
                        onPrepararCorreo = {
                            val estadoTexto = if (infoVueloActual.retrasado) "Retrasado" else "En horario"
                            val novedadHorario = if (infoVueloActual.retrasado) {
                                val motivo = infoVueloActual.motivoRetraso?.takeIf { it.isNotBlank() }
                                if (motivo != null) {
                                    "Retraso · Nueva hora ${infoVueloActual.horaActualizada} ($motivo)"
                                } else {
                                    "Retraso · Nueva hora ${infoVueloActual.horaActualizada}"
                                }
                            } else if (infoVueloActual.horaActualizada != infoVueloActual.horaOriginal) {
                                "Cambio de hora ${infoVueloActual.horaOriginal} -> ${infoVueloActual.horaActualizada}"
                            } else {
                                "En horario (${infoVueloActual.horaActualizada})"
                            }
                            val ultimaBitacora = servicio.bitacoras.lastOrNull()?.let {
                                "[${it.categoria} · ${it.estado}] ${it.descripcion}"
                            }.orEmpty()

                            val datos = EmailAvisoHelper.crearDatosDesdeServicio(
                                servicio = servicio,
                                codigoVuelo = infoVueloActual.codigoVuelo,
                                horaNuevaORetraso = novedadHorario,
                                ultimoReporteBitacora = ultimaBitacora,
                                estadoVuelo = estadoTexto
                            )
                            val asunto = EmailAvisoHelper.construirAsunto(datos)
                            val resultado = EmailAvisoHelper.enviarAvisoOperativo(context, datos)

                            if (resultado is EmailAvisoHelper.ResultadoEnvio.SinClienteCorreo) {
                                Toast.makeText(context, resultado.mensaje, Toast.LENGTH_LONG).show()
                            }

                            val resumen = buildString {
                                append("Vuelo ${infoVueloActual.codigoVuelo} · $novedadHorario")
                                if (ultimaBitacora.isNotBlank()) {
                                    append(" · Bitácora: $ultimaBitacora")
                                }
                            }
                            onRegistrarAvisoCorreo(
                                EmailAvisoHelper.DESTINATARIO_COORDINACION,
                                asunto,
                                resumen
                            )
                        }
                    )
                }

                TarjetaFinal(
                    icono = Icons.Rounded.LocationOn,
                    titulo = stringResource(R.string.detalle_ruta_titulo)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FichaDato(
                            etiqueta = stringResource(R.string.detalle_fecha),
                            valor = servicio.fecha,
                            modifier = Modifier.weight(1f),
                            icono = Icons.Rounded.DateRange
                        )
                        FichaDato(
                            etiqueta = stringResource(R.string.detalle_hora_salida),
                            valor = servicio.hora,
                            modifier = Modifier.weight(1f),
                            icono = Icons.Rounded.PlayArrow
                        )
                    }

                    ParadasRuta(
                        origenDestino = rutaLegible(
                            servicio.origenDestino,
                            stringResource(R.string.detalle_por_definir)
                        ),
                        hora = servicio.hora
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FichaDato(
                            etiqueta = stringResource(R.string.detalle_punto_recogida_full),
                            valor = servicio.pickup.valorInformado() ?: stringResource(R.string.detalle_por_definir),
                            modifier = Modifier.weight(1f),
                            icono = Icons.Rounded.Place
                        )
                        FichaDato(
                            etiqueta = stringResource(R.string.detalle_punto_destino_full),
                            valor = servicio.dropoff.ifBlank { stringResource(R.string.detalle_segun_ruta) },
                            modifier = Modifier.weight(1f),
                            icono = Icons.Rounded.LocationOn
                        )
                    }

                    FichaDato(
                        etiqueta = stringResource(R.string.detalle_hotel_referencia),
                        valor = servicio.hotel.valorInformado() ?: stringResource(R.string.detalle_sin_hotel),
                        modifier = Modifier.fillMaxWidth(),
                        icono = Icons.Rounded.Home
                    )
                }

                TarjetaFinal(
                    icono = Icons.Rounded.Person,
                    titulo = stringResource(R.string.detalle_equipo)
                ) {
                    val tipoVeh = servicio.tipoVehiculo?.let {
                        "${nombreTipoVehiculo(context, it)} \u00B7 "
                    } ?: ""
                    val vehiculo = servicio.vehiculo.valorInformado()
                        ?: stringResource(R.string.dato_por_informar)
                    val textoVehiculo = if (servicio.capacidadVehiculo > 0) {
                        "$tipoVeh$vehiculo ${stringResource(R.string.detalle_capacidad_pax, servicio.capacidadVehiculo)}"
                    } else {
                        "$tipoVeh$vehiculo"
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(LinceSpacing.medium)
                    ) {
                        RecursoDetalle(
                            titulo = stringResource(R.string.detalle_conductor),
                            valor = resolverNombreTrabajador(servicio.conductorId, nombresPorId)
                                ?: stringResource(R.string.detalle_sin_conductor),
                            guia = false,
                            modifier = Modifier.weight(1f),
                        )
                        RecursoDetalle(
                            titulo = stringResource(R.string.detalle_guia),
                            valor = resolverNombreTrabajador(servicio.guiaId, nombresPorId)
                                ?: stringResource(R.string.detalle_sin_guia),
                            guia = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(LinceSpacing.medium)
                    ) {
                        FichaDato(
                            etiqueta = stringResource(R.string.detalle_vehiculo),
                            valor = textoVehiculo,
                            modifier = Modifier.weight(1f),
                            icono = Icons.Rounded.AccountBox
                        )
                        FichaDato(
                            etiqueta = stringResource(R.string.detalle_agencia),
                            valor = servicio.agencia.valorInformado()?.takeIf { it != "Agencia de prueba" }
                                ?: stringResource(R.string.detalle_no_especificada),
                            modifier = Modifier.weight(1f),
                            icono = Icons.Rounded.AccountBox
                        )
                    }

                    FichaDato(
                        etiqueta = stringResource(R.string.detalle_idioma),
                        valor = servicio.idiomaRequerido?.let {
                            "${nombreIdioma(context, it)} (${it.name})"
                        } ?: stringResource(R.string.detalle_no_especificado),
                        modifier = Modifier.fillMaxWidth(),
                        icono = Icons.Rounded.Face
                    )
                }

                // Servicios de la misma reserva (solo si hay 2 o más)
                if (serviciosReserva.size >= 2) {
                    TarjetaReservaServicios(
                        reservaId = servicio.reservaId,
                        servicioActualId = servicio.id,
                        servicios = serviciosReserva,
                        nombresPorId = nombresPorId,
                        onAbrirServicio = onAbrirServicio
                    )
                }

                FilaAcordeon(
                    titulo = stringResource(R.string.detalle_nomina),
                    icono = Icons.Rounded.Person,
                    contador = servicio.pasajeros,
                    resumen = if (servicio.detallePasajeros.any { it.esDemo }) {
                        stringResource(R.string.detalle_nomina_demo)
                    } else null,
                    etiquetaTest = "detalle_acordeon_pasajeros"
                ) {
                    LinceSectionHeader(
                        title = stringResource(R.string.detalle_detalle_nominal),
                        action = {
                            LinceStatusBadge(
                                text = stringResource(R.string.detalle_pasajeros_count, servicio.pasajeros),
                                tone = LinceStatusTone.Info
                            )
                        }
                    )
                    if (servicio.detallePasajeros.any { it.esDemo }) {
                        RotuloDemostracion(
                            titulo = stringResource(R.string.detalle_nomina_demo),
                            explicacion = stringResource(R.string.detalle_nomina_demo_explicacion)
                        )
                    }

                    if (servicio.detallePasajeros.isEmpty()) {
                        Text(
                            text = stringResource(R.string.detalle_lista_pendiente, servicio.pasajeros),
                            style = MaterialTheme.typography.bodySmall,
                            color = LinceTheme.colors.textSecondary
                        )
                    } else {
                        servicio.detallePasajeros.forEachIndexed { index, pasajero ->
                            if (index > 0) LinceDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = LinceSpacing.xSmall),
                                horizontalArrangement = Arrangement.spacedBy(LinceSpacing.small),
                                verticalAlignment = Alignment.Top
                            ) {
                                LinceUserAvatar(
                                    initials = pasajero.nombre.split(" ")
                                        .filter { it.isNotBlank() }
                                        .take(2)
                                        .mapNotNull { it.firstOrNull()?.uppercaseChar() }
                                        .joinToString("")
                                        .ifBlank { "P" },
                                    size = 34.dp
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(LinceSpacing.xSmall)
                                ) {
                                    Text(
                                        text = pasajero.nombre,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = LinceTheme.colors.textPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    // Se guarda el código ("EN"); datos antiguos traen "Inglés".
                                    val idiomaPasajero = CodigoIdioma.desdeGuardado(pasajero.idioma)
                                    LinceStatusBadge(
                                        text = idiomaPasajero?.let { nombreIdioma(context, it) }
                                            ?: pasajero.idioma,
                                        tone = LinceStatusTone.Info
                                    )
                                    val requerimientoReal = pasajero.requerimientos.valorInformado()

                                    if (requerimientoReal != null) {
                                        Text(
                                            text = requerimientoReal,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = LinceTheme.colors.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Tarjeta de Bitácora e Historial Operativo
                TarjetaBitacoraHistorial(
                    bitacoras = servicio.bitacoras,
                    avisosCorreo = servicio.avisosCorreo,
                    puedeAgregarBitacora = puedeAgregarBitacora,
                    onAgregarBitacora = { mostrarDialogoBitacora = true }
                )

                FilaAcordeon(
                    titulo = stringResource(R.string.detalle_inclusiones),
                    icono = Icons.Rounded.CheckCircle,
                    contador = servicio.inclusiones.size,
                    etiquetaTest = "detalle_acordeon_inclusiones"
                ) {
                    if (servicio.inclusiones.isEmpty()) {
                        Text(
                            text = stringResource(R.string.detalle_sin_inclusiones),
                            style = MaterialTheme.typography.bodySmall,
                            color = LinceTextSecondary
                        )
                    } else {
                        servicio.inclusiones.forEachIndexed { index, inclusion ->
                            if (index > 0) LinceDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = LinceSpacing.xSmall),
                                horizontalArrangement = Arrangement.spacedBy(LinceSpacing.small),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = LinceTheme.colors.success,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = inclusion,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = LinceTheme.colors.textPrimary
                                )
                            }
                        }
                    }

                }

                FilaAcordeon(
                    titulo = stringResource(R.string.detalle_notas),
                    icono = Icons.Rounded.Info,
                    resumen = servicio.instrucciones.ifBlank { servicio.observaciones }.ifBlank { null },
                    etiquetaTest = "detalle_acordeon_notas"
                ) {
                    FichaDato(
                        etiqueta = stringResource(R.string.detalle_instrucciones),
                        valor = servicio.instrucciones.ifBlank { stringResource(R.string.detalle_sin_instrucciones) },
                        modifier = Modifier.fillMaxWidth(),
                        icono = Icons.Rounded.Info
                    )
                    FichaDato(
                        etiqueta = stringResource(R.string.detalle_observaciones),
                        valor = servicio.observaciones.ifBlank { stringResource(R.string.detalle_sin_observaciones) },
                        modifier = Modifier.fillMaxWidth(),
                        icono = Icons.Rounded.Edit
                    )
                }

                val registrosMarcaje = servicio.participaciones.filter {
                    it.checkIn != null || it.checkOut != null
                }
                if (registrosMarcaje.isNotEmpty()) {
                    TarjetaFinal(
                        icono = Icons.Rounded.CheckCircle,
                        titulo = stringResource(R.string.detalle_trazabilidad)
                    ) {
                        registrosMarcaje.forEachIndexed { index, participacion ->
                            if (index > 0) LinceDivider()
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = LinceSpacing.small),
                                verticalArrangement = Arrangement.spacedBy(LinceSpacing.small)
                            ) {
                                LinceSectionHeader(
                                    title = etiquetaParticipante(context, servicio, participacion.usuarioId, nombresPorId)
                                )
                                participacion.checkIn?.let { marcaje ->
                                    MarcajeFila(
                                        titulo = stringResource(R.string.comun_checkin),
                                        marcaje = marcaje,
                                        color = LinceTheme.colors.success,
                                        icono = Icons.Rounded.PlayArrow
                                    )
                                }
                                participacion.checkOut?.let { marcaje ->
                                    MarcajeFila(
                                        titulo = stringResource(R.string.comun_checkout),
                                        marcaje = marcaje,
                                        color = LinceTheme.colors.goldAccent,
                                        icono = Icons.Rounded.CheckCircle
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (tieneAcciones) {
                BarraAcciones(
                    rolUsuario = rolUsuario,
                    estadoActual = estadoActual,
                    onAceptar = onAceptar,
                    onRechazar = onRechazar,
                    onReasignar = onReasignar,
                    onIrAMarcaje = onIrAMarcaje
                )
            }
        }
    }
}
/** Rótulo visible para datos generados por la app (no vienen de Southbound). */
@Composable
private fun RotuloDemostracion(titulo: String, explicacion: String) {
    Column(verticalArrangement = Arrangement.spacedBy(LinceSpacing.xSmall)) {
        LinceStatusBadge(
            text = titulo,
            tone = LinceStatusTone.Warning,
            icon = Icons.Rounded.Info
        )
        Text(
            text = explicacion,
            style = MaterialTheme.typography.bodySmall,
            color = LinceTheme.colors.textSecondary
        )
    }
}

@Composable
private fun TarjetaEstadoVuelo(
    infoVuelo: InfoVuelo,
    onEditarVuelo: () -> Unit,
    onPrepararCorreo: () -> Unit
) {
    val colors = LinceTheme.colors
    TarjetaFinal(
        icono = if (infoVuelo.retrasado) Icons.Rounded.Warning else Icons.Rounded.DateRange,
        titulo = stringResource(R.string.detalle_vuelo_titulo)
    ) {
        if (infoVuelo.esDemo) {
            RotuloDemostracion(
                titulo = stringResource(R.string.detalle_vuelo_demo),
                explicacion = stringResource(R.string.detalle_vuelo_demo_explicacion)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LinceStatusBadge(
                text = stringResource(R.string.vuelo_codigo_badge, infoVuelo.codigoVuelo),
                tone = LinceStatusTone.Info
            )
            LinceStatusBadge(
                text = if (infoVuelo.retrasado) {
                    stringResource(R.string.detalle_vuelo_retrasado)
                } else {
                    stringResource(R.string.detalle_vuelo_en_horario)
                },
                tone = if (infoVuelo.retrasado) LinceStatusTone.Error else LinceStatusTone.Success
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FichaDato(
                etiqueta = stringResource(R.string.detalle_vuelo_hora_original),
                valor = infoVuelo.horaOriginal,
                modifier = Modifier.weight(1f),
                icono = Icons.Rounded.DateRange
            )
            FichaDato(
                etiqueta = stringResource(R.string.detalle_vuelo_hora_actual),
                valor = infoVuelo.horaActualizada,
                modifier = Modifier.weight(1f),
                icono = Icons.Rounded.PlayArrow
            )
        }

        if (infoVuelo.retrasado) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = colors.warningContainer.copy(alpha = 0.75f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, colors.warning.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Warning,
                        contentDescription = null,
                        tint = colors.warning,
                        modifier = Modifier
                            .padding(top = 1.dp)
                            .size(16.dp)
                    )
                    Text(
                        text = stringResource(
                            R.string.detalle_vuelo_alerta_retraso,
                            infoVuelo.motivoRetraso?.takeIf { it.isNotBlank() }
                                ?: stringResource(R.string.detalle_motivo_no_especificado)
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.warning,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        infoVuelo.actualizadoEnMillis?.let { millis ->
            Text(
                text = stringResource(R.string.detalle_vuelo_actualizado, formatearFechaHora(millis)),
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onEditarVuelo,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, colors.greenPrimary.copy(alpha = 0.6f))
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = null,
                    tint = colors.greenPrimary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.detalle_vuelo_editar),
                    color = colors.greenPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }

            LinceButton(
                text = stringResource(R.string.detalle_vuelo_preparar_correo),
                onClick = onPrepararCorreo,
                icon = Icons.AutoMirrored.Filled.Send,
                variant = LinceButtonVariant.Primary,
                fullWidth = true
            )
        }
    }
}

@Composable
private fun TarjetaBitacoraHistorial(
    bitacoras: List<RegistroBitacora>,
    avisosCorreo: List<RegistroAvisoCorreo>,
    puedeAgregarBitacora: Boolean,
    onAgregarBitacora: () -> Unit
) {
    val colors = LinceTheme.colors
    FilaAcordeon(
        titulo = stringResource(R.string.detalle_bitacora_titulo),
        icono = Icons.Rounded.Edit,
        contador = bitacoras.size,
        resumen = bitacoras.maxByOrNull { it.fechaHoraMillis }?.let { "${it.categoria}: ${it.descripcion}" },
        etiquetaTest = "detalle_acordeon_bitacora"
    ) {
        if (puedeAgregarBitacora) {
            OutlinedButton(
                onClick = onAgregarBitacora,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, colors.greenPrimary.copy(alpha = 0.6f))
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = colors.greenPrimary,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.detalle_bitacora_agregar),
                    color = colors.greenPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        if (bitacoras.isEmpty()) {
            Text(
                text = stringResource(R.string.detalle_bitacora_vacia),
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
        } else {
            val ordenadas = bitacoras.sortedByDescending { it.fechaHoraMillis }
            ordenadas.forEachIndexed { index, entrada ->
                if (index > 0) LinceDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = LinceSpacing.xSmall),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            LinceStatusBadge(
                                text = entrada.categoria,
                                tone = LinceStatusTone.Info
                            )
                            val tonoEstado = when {
                                entrada.estado.contains("atenci", ignoreCase = true) -> LinceStatusTone.Error
                                entrada.estado.contains("seguimiento", ignoreCase = true) -> LinceStatusTone.Info
                                else -> LinceStatusTone.Success
                            }
                            LinceStatusBadge(
                                text = entrada.estado,
                                tone = tonoEstado
                            )
                        }
                    }
                    Text(
                        text = "${entrada.autorNombre} · ${formatearFechaHora(entrada.fechaHoraMillis)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                    Text(
                        text = entrada.descripcion,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textPrimary
                    )
                    entrada.evidenciaSimulada?.takeIf { it.isNotBlank() }?.let { adjunto ->
                        Text(
                            text = stringResource(R.string.detalle_bitacora_evidencia, adjunto),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.greenDark,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        if (avisosCorreo.isNotEmpty()) {
            LinceDivider()
            LinceSectionHeader(
                title = stringResource(R.string.detalle_avisos_correo_titulo, avisosCorreo.size)
            )
            avisosCorreo.sortedByDescending { it.fechaHoraMillis }.forEachIndexed { index, aviso ->
                if (index > 0) LinceDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = LinceSpacing.xSmall),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = aviso.asunto,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${stringResource(R.string.detalle_avisos_destinatario, aviso.destinatarioFicticio)} · ${formatearFechaHora(aviso.fechaHoraMillis)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                    Text(
                        text = aviso.resumen,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun RecursoDetalle(
    titulo: String,
    valor: String,
    guia: Boolean,
    modifier: Modifier = Modifier
) {
    val iniciales = valor.split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .mapNotNull { it.firstOrNull()?.uppercaseChar() }
        .joinToString("")

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(LinceSpacing.small),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LinceUserAvatar(
            initials = iniciales.ifBlank { if (guia) "G" else "C" },
            size = 36.dp
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(LinceSpacing.xSmall)
        ) {
            Text(
                text = titulo,
                style = MaterialTheme.typography.labelSmall,
                color = LinceTheme.colors.textSecondary,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = valor,
                style = MaterialTheme.typography.bodySmall,
                color = LinceTheme.colors.textPrimary,
                fontWeight = FontWeight.Medium,
                softWrap = true,
                maxLines = 3,
                overflow = TextOverflow.Clip
            )
        }
    }
}

@Composable
fun TarjetaFinal(
    icono: ImageVector,
    titulo: String,
    contenido: @Composable ColumnScope.() -> Unit
) {
    LinceSurfaceCard(
        variant = LinceSurfaceCardVariant.Default,
        contentPadding = LinceSpacing.medium
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(LinceSpacing.small)) {
            LinceSectionHeader(
                title = titulo,
                action = {
                    Icon(
                        imageVector = icono,
                        contentDescription = null,
                        tint = LinceTheme.colors.greenPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            )
            LinceDivider()
            contenido()
        }
    }
}

@Composable
fun MarcajeFila(
    titulo: String,
    marcaje: Marcaje,
    color: Color,
    icono: ImageVector
) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(
            imageVector = icono,
            contentDescription = null,
            tint = color,
            modifier = Modifier
                .padding(top = 1.dp)
                .size(15.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(
                text = titulo,
                style = MaterialTheme.typography.labelSmall,
                color = color,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp
            )
            Text(
                text = formatearFechaHora(marcaje.fechaHoraMillis),
                style = MaterialTheme.typography.bodySmall,
                color = LinceTheme.colors.textPrimary,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = stringResource(
                    R.string.detalle_lat_lon,
                    formatearCoordenada(marcaje.latitud),
                    formatearCoordenada(marcaje.longitud)
                ),
                style = MaterialTheme.typography.labelSmall,
                color = LinceTheme.colors.textSecondary
            )
        }
    }
}

@Composable
fun BarraAcciones(
    rolUsuario: RolUsuario,
    estadoActual: EstadoServicio,
    onAceptar: () -> Unit,
    onRechazar: () -> Unit,
    onReasignar: () -> Unit,
    onIrAMarcaje: () -> Unit
) {
    Surface(
        color = LinceTheme.colors.cardSurface
    ) {
        Column {
            LinceDivider()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = LinceSpacing.medium,
                        end = LinceSpacing.medium,
                        top = LinceSpacing.small,
                        bottom = LinceSpacing.small
                    ),
                verticalArrangement = Arrangement.spacedBy(LinceSpacing.small)
            ) {
                if (rolUsuario == RolUsuario.ADMINISTRADOR && estadoActual == EstadoServicio.RECHAZADO) {
                    LinceButton(
                        text = stringResource(R.string.detalle_reasignar),
                        onClick = onReasignar,
                        variant = LinceButtonVariant.Primary,
                        fullWidth = true
                    )
                } else if (
                    (rolUsuario == RolUsuario.CONDUCTOR || rolUsuario == RolUsuario.GUIA) &&
                    (estadoActual == EstadoServicio.CONFIRMADO || estadoActual == EstadoServicio.EN_CURSO)
                ) {
                    LinceButton(
                        text = stringResource(R.string.detalle_ir_marcaje),
                        onClick = onIrAMarcaje,
                        icon = Icons.Rounded.LocationOn,
                        variant = LinceButtonVariant.Primary,
                        fullWidth = true
                    )
                } else if (estadoActual == EstadoServicio.PENDIENTE && rolUsuario != RolUsuario.ADMINISTRADOR) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(LinceSpacing.small)
                    ) {
                        LinceButton(
                            text = stringResource(R.string.accion_rechazar),
                            onClick = onRechazar,
                            modifier = Modifier.weight(1f),
                            variant = LinceButtonVariant.Destructive
                        )
                        LinceButton(
                            text = stringResource(R.string.accion_aceptar),
                            onClick = onAceptar,
                            modifier = Modifier.weight(1f),
                            variant = LinceButtonVariant.Primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SeccionHeader(
    icono: ImageVector,
    titulo: String,
    colorIcono: Color = LinceGreenPrimary
) {
    LinceSectionHeader(
        title = titulo,
        action = {
            Icon(
                imageVector = icono,
                contentDescription = titulo,
                tint = colorIcono,
                modifier = Modifier.size(19.dp)
            )
        }
    )
}

@Composable
fun FichaDato(
    etiqueta: String,
    valor: String,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") colorFondo: Color = LinceSurfaceContainerLow,
    icono: ImageVector? = null
) {
    Column(
        modifier = modifier.padding(vertical = LinceSpacing.xSmall),
        verticalArrangement = Arrangement.spacedBy(LinceSpacing.xSmall)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            icono?.let {
                Icon(
                    imageVector = it,
                    contentDescription = null,
                    tint = LinceTheme.colors.greenPrimary,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(LinceSpacing.xSmall))
            }
            Text(
                text = etiqueta,
                style = MaterialTheme.typography.labelSmall,
                color = LinceTheme.colors.textSecondary,
                fontWeight = FontWeight.SemiBold,
                softWrap = true,
                maxLines = 2,
                overflow = TextOverflow.Clip
            )
        }
        Text(
            text = valor,
            style = MaterialTheme.typography.bodyMedium,
            color = LinceTheme.colors.textPrimary,
            fontWeight = FontWeight.Medium,
            softWrap = true,
            maxLines = 4,
            overflow = TextOverflow.Clip
        )
    }
}

@Composable
fun ParadasRuta(
    origenDestino: String,
    hora: String
) {
    val paradas = origenDestino
        .split("->")
        .map { it.trim() }
        .filter { it.isNotEmpty() }

    if (paradas.isEmpty()) {
        Text(
            text = origenDestino,
            style = MaterialTheme.typography.bodyMedium,
            color = LinceTheme.colors.textPrimary,
            fontWeight = FontWeight.Medium
        )
    } else {
        Column {
            paradas.forEachIndexed { index, parada ->
                val esUltima = index == paradas.lastIndex
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            modifier = Modifier
                                .padding(top = LinceSpacing.xSmall)
                                .size(9.dp),
                            shape = CircleShape,
                            color = when {
                                index == 0 -> LinceTheme.colors.greenPrimary
                                esUltima -> LinceTheme.colors.goldAccent
                                else -> LinceTheme.colors.greenPrimary.copy(alpha = 0.45f)
                            }
                        ) {}
                        if (!esUltima) {
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(26.dp)
                                    .background(
                                        LinceTheme.colors.outlineVariant,
                                        RoundedCornerShape(1.dp)
                                    )
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(LinceSpacing.small))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                index == 0 -> stringResource(R.string.detalle_pickup, hora)
                                esUltima -> stringResource(R.string.detalle_destino_final)
                                else -> stringResource(R.string.detalle_parada)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = LinceTheme.colors.textSecondary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = parada,
                            style = MaterialTheme.typography.bodyMedium,
                            color = LinceTheme.colors.textPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (!esUltima) Spacer(modifier = Modifier.height(LinceSpacing.small))
                    }
                }
            }
        }
    }
}

fun resolverNombreTrabajador(
    id: String?,
    nombresPorId: Map<String, String> = emptyMap()
): String? {
    if (id.isNullOrBlank()) return null
    val respaldoBase = mapOf(
        "20" to "Matías Soto Herrera",
        "12" to "Camila Rojas Fuentes",
        "A301" to "Ana Administradora"
    )
    return nombresPorId[id]?.takeIf { it.isNotBlank() }
        ?: respaldoBase[id]
        ?: "ID #$id"
}

fun etiquetaParticipante(
    context: Context,
    servicio: Servicio,
    usuarioId: String,
    nombresPorId: Map<String, String> = emptyMap()
): String {
    val rol = when (usuarioId) {
        servicio.conductorId -> context.getString(R.string.rol_conductor)
        servicio.guiaId -> context.getString(R.string.rol_guia)
        else -> context.getString(R.string.rol_participante)
    }
    val nombre = resolverNombreTrabajador(usuarioId, nombresPorId) ?: usuarioId
    return "$rol \u00B7 $nombre"
}

fun formatearFechaHora(millis: Long): String =
    SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(millis))

fun formatearCoordenada(valor: Double): String =
    String.format(Locale.US, "%.5f", valor)