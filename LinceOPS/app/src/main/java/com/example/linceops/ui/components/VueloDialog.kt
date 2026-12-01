package com.example.linceops.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.linceops.R
import com.example.linceops.ui.theme.LinceTheme

@Composable
fun VueloDialog(
    codigoVuelo: String,
    horaOriginal: String,
    horaActualInicial: String = horaOriginal,
    retrasadoInicial: Boolean = false,
    motivoInicial: String = "",
    onDismiss: () -> Unit,
    onConfirmar: (
        horaActualizada: String,
        retrasado: Boolean,
        motivoRetraso: String?
    ) -> Unit
) {
    var horaActualizada by remember(horaActualInicial) { mutableStateOf(horaActualInicial) }
    var retrasado by remember(retrasadoInicial) { mutableStateOf(retrasadoInicial) }
    var motivoRetraso by remember(motivoInicial) { mutableStateOf(motivoInicial) }
    var mostrarErrorMotivo by remember { mutableStateOf(false) }
    var mostrarSelectorHora by remember { mutableStateOf(false) }

    val colors = LinceTheme.colors

    if (mostrarSelectorHora) {
        SelectorHoraDialog(
            horaInicial = horaActualizada,
            onDismiss = { mostrarSelectorHora = false },
            onConfirmar = { nuevaHora ->
                horaActualizada = nuevaHora
                mostrarSelectorHora = false
            }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(28.dp),
            color = colors.cardSurface,
            shadowElevation = 18.dp,
            border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.7f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Cabecera con código de vuelo
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.vuelo_titulo_dialogo),
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.vuelo_subtitulo_dialogo),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                    Spacer(modifier = Modifier.size(8.dp))
                    Surface(
                        color = colors.infoContainer,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = stringResource(R.string.vuelo_codigo_badge, codigoVuelo),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.info,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                // Hora original de referencia
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = colors.surfaceContainerLow,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DateRange,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.vuelo_hora_original),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp
                            )
                        }
                        Text(
                            text = horaOriginal,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Selector de hora actualizada (abre SelectorHoraDialog)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { mostrarSelectorHora = true },
                    color = colors.greenSageLight.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, colors.greenPrimary.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = stringResource(R.string.vuelo_hora_actualizada),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.greenDark,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = colors.greenPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = horaActualizada,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = colors.greenDark,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }

                        Surface(
                            color = colors.cardSurface,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, colors.greenBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = null,
                                    tint = colors.greenPrimary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = stringResource(R.string.vuelo_cambiar_hora),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.greenPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                if (horaActualizada != horaOriginal) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = colors.warning,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = stringResource(R.string.vuelo_hora_modificada_hint, horaOriginal),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.warning,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                // Switch de reporte de retraso
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = if (retrasado) colors.warningContainer.copy(alpha = 0.7f) else colors.surfaceContainerLow,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        1.dp,
                        if (retrasado) colors.warning.copy(alpha = 0.5f) else colors.outlineVariant.copy(alpha = 0.6f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.vuelo_reportar_retraso),
                                style = MaterialTheme.typography.titleSmall,
                                color = if (retrasado) colors.warning else colors.textPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = stringResource(R.string.vuelo_reportar_retraso_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        Spacer(modifier = Modifier.size(8.dp))
                        Switch(
                            checked = retrasado,
                            onCheckedChange = { activo ->
                                retrasado = activo
                                if (!activo) {
                                    mostrarErrorMotivo = false
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = colors.onPrimary,
                                checkedTrackColor = colors.warning
                            )
                        )
                    }
                }

                // Motivo obligatorio cuando se marca retraso
                if (retrasado) {
                    OutlinedTextField(
                        value = motivoRetraso,
                        onValueChange = {
                            motivoRetraso = it
                            if (mostrarErrorMotivo && it.trim().isNotEmpty()) {
                                mostrarErrorMotivo = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.vuelo_motivo_label)) },
                        placeholder = { Text(stringResource(R.string.vuelo_motivo_placeholder)) },
                        isError = mostrarErrorMotivo,
                        supportingText = if (mostrarErrorMotivo) {
                            {
                                Text(
                                    text = stringResource(R.string.vuelo_motivo_error),
                                    color = colors.error
                                )
                            }
                        } else null,
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.warning,
                            unfocusedBorderColor = colors.outlineVariant,
                            errorBorderColor = colors.error,
                            focusedLabelColor = colors.warning,
                            cursorColor = colors.warning
                        )
                    )
                }

                // Acciones
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, colors.greenBorder)
                    ) {
                        Text(
                            text = stringResource(R.string.accion_cancelar),
                            color = colors.textSecondary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Button(
                        onClick = {
                            val motivoLimpio = motivoRetraso.trim()
                            if (retrasado && motivoLimpio.isEmpty()) {
                                mostrarErrorMotivo = true
                            } else {
                                onConfirmar(
                                    horaActualizada,
                                    retrasado,
                                    if (retrasado) motivoLimpio else null
                                )
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (retrasado) colors.warning else colors.greenPrimary
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.accion_guardar),
                            color = colors.onPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun VueloDialogPreview() {
    VueloDialog(
        codigoVuelo = "LA402",
        horaOriginal = "14:30",
        retrasadoInicial = true,
        onDismiss = {},
        onConfirmar = { _, _, _ -> }
    )
}