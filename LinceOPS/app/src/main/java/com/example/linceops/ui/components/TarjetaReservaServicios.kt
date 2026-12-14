package com.example.linceops.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.linceops.R
import com.example.linceops.model.Servicio
import com.example.linceops.ui.screens.EstadoBadge
import com.example.linceops.ui.screens.nombreTipo
import com.example.linceops.ui.screens.resolverNombreTrabajador
import com.example.linceops.ui.theme.LinceSpacing
import com.example.linceops.ui.theme.LinceTheme

/**
 * Sección "Servicios de la reserva" del detalle.
 * Muestra juntos todos los servicios con la misma referencia de reserva,
 * con su conductor, guía y pasajeros. Tocar otro servicio abre su detalle.
 * [servicios] ya viene ordenado por fecha y hora (ver serviciosDeLaReserva).
 */
@Composable
fun TarjetaReservaServicios(
    reservaId: String,
    servicioActualId: String,
    servicios: List<Servicio>,
    nombresPorId: Map<String, String>,
    onAbrirServicio: (String) -> Unit
) {
    val colors = LinceTheme.colors
    val context = LocalContext.current
    // Los servicios de una reserva comparten pasajeros: el total es el máximo, no la suma
    val pasajeros = servicios.maxOfOrNull { it.pasajeros } ?: 0

    LinceSurfaceCard(
        modifier = Modifier.testTag("detalle_reserva_servicios"),
        variant = LinceSurfaceCardVariant.Default,
        contentPadding = LinceSpacing.medium
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(LinceSpacing.small)) {
            LinceSectionHeader(
                title = stringResource(R.string.detalle_reserva_titulo),
                action = {
                    Icon(
                        imageVector = Icons.Rounded.DateRange,
                        contentDescription = null,
                        tint = colors.greenPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            )
            Text(
                text = stringResource(
                    R.string.detalle_reserva_resumen,
                    reservaId,
                    servicios.size,
                    pasajeros
                ),
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary,
                fontWeight = FontWeight.SemiBold
            )
            LinceDivider()

            servicios.forEach { servicio ->
                val esActual = servicio.id == servicioActualId
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (esActual) Modifier else Modifier.clickable(role = Role.Button) {
                                onAbrirServicio(servicio.id)
                            }
                        )
                        .testTag("detalle_reserva_fila_${servicio.id}"),
                    shape = RoundedCornerShape(14.dp),
                    color = if (esActual) colors.greenSageLight else colors.surfaceContainerLow,
                    border = BorderStroke(
                        1.dp,
                        if (esActual) colors.greenPrimary.copy(alpha = 0.5f) else colors.outlineVariant
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${servicio.fecha} · ${servicio.hora} · " +
                                        "${servicio.srv.name} ${nombreTipo(context, servicio.tipo)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(LinceSpacing.small))
                            if (esActual) {
                                LinceStatusBadge(
                                    text = stringResource(R.string.detalle_reserva_este),
                                    tone = LinceStatusTone.Success
                                )
                            } else {
                                EstadoBadge(estado = servicio.estado)
                            }
                        }
                        Text(
                            text = servicio.titulo,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(
                                R.string.detalle_reserva_equipo,
                                resolverNombreTrabajador(servicio.conductorId, nombresPorId)
                                    ?: stringResource(R.string.detalle_reserva_sin_asignar),
                                resolverNombreTrabajador(servicio.guiaId, nombresPorId)
                                    ?: stringResource(R.string.detalle_reserva_sin_asignar),
                                servicio.pasajeros
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Text(
                text = stringResource(R.string.detalle_reserva_nota),
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary
            )
        }
    }
}
