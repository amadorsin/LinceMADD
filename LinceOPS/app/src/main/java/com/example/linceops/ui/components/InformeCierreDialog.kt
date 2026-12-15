package com.example.linceops.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.linceops.R
import com.example.linceops.model.DatosInformeCierre
import com.example.linceops.model.EtiquetasInforme
import com.example.linceops.model.InformeCierre
import com.example.linceops.ui.theme.LinceTheme

/** Textos del bloque automático en el idioma actual de la app. */
@Composable
fun etiquetasInforme(): EtiquetasInforme = EtiquetasInforme(
    servicio = stringResource(R.string.informe_et_servicio),
    reserva = stringResource(R.string.informe_et_reserva),
    checkIn = stringResource(R.string.informe_et_checkin),
    checkOut = stringResource(R.string.informe_et_checkout),
    duracion = stringResource(R.string.informe_et_duracion),
    duracionHoras = stringResource(R.string.informe_formato_horas),
    duracionMinutos = stringResource(R.string.informe_formato_minutos),
    distancia = stringResource(R.string.informe_et_distancia),
    enRango = stringResource(R.string.informe_et_en_rango),
    fueraRango = stringResource(R.string.informe_et_fuera_rango),
    sinDato = stringResource(R.string.informe_et_sin_dato),
    pasajeros = stringResource(R.string.informe_et_pasajeros),
    incidencias = stringResource(R.string.informe_et_incidencias),
    vuelo = stringResource(R.string.informe_et_vuelo),
    retrasado = stringResource(R.string.informe_et_retrasado),
    aTiempo = stringResource(R.string.informe_et_a_tiempo),
    informe = stringResource(R.string.informe_et_texto)
)

/**
 * Diálogo del check-out: bloque automático de solo lectura, texto del usuario y frases rápidas.
 * "Confirmar check-out" se habilita cuando el texto llega a InformeCierre.MIN_CARACTERES.
 * [onConfirmar] recibe el texto final (datos automáticos + informe) listo para la bitácora.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InformeCierreDialog(
    datos: DatosInformeCierre,
    onConfirmar: (textoFinal: String) -> Unit,
    onCancelar: () -> Unit
) {
    val colors = LinceTheme.colors
    val etiquetas = etiquetasInforme()
    val lineas = InformeCierre.lineasAutomaticas(datos, etiquetas)
    var texto by rememberSaveable { mutableStateOf("") }
    val valido = InformeCierre.esValido(texto)
    val faltan = InformeCierre.caracteresFaltantes(texto)

    val plantillas = listOf(
        stringResource(R.string.informe_plantilla_sin_incidentes),
        stringResource(R.string.informe_plantilla_pickup),
        stringResource(R.string.informe_plantilla_llegada),
        stringResource(R.string.informe_plantilla_trafico),
        stringResource(R.string.informe_plantilla_no_show)
    )

    Dialog(
        onDismissRequest = onCancelar,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .testTag("informe_cierre_dialogo"),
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = null,
                        tint = colors.greenPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.informe_titulo),
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.informe_subtitulo),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }

                // Bloque automático (solo lectura)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = colors.surfaceContainerLow,
                    border = BorderStroke(1.dp, colors.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.informe_datos_automaticos),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                        lineas.forEach { linea ->
                            Text(
                                text = linea,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textPrimary
                            )
                        }
                    }
                }

                // Frases rápidas
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.informe_plantillas),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        plantillas.forEach { frase ->
                            AssistChip(
                                onClick = { texto = InformeCierre.agregarPlantilla(texto, frase) },
                                label = { Text(frase) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = colors.surfaceContainerLow,
                                    labelColor = colors.textPrimary,
                                    leadingIconContentColor = colors.greenPrimary
                                ),
                                border = AssistChipDefaults.assistChipBorder(
                                    enabled = true,
                                    borderColor = colors.outlineVariant
                                )
                            )
                        }
                    }
                }

                // Texto del usuario (obligatorio)
                OutlinedTextField(
                    value = texto,
                    onValueChange = { texto = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("informe_cierre_texto"),
                    label = { Text(stringResource(R.string.informe_texto_label)) },
                    placeholder = { Text(stringResource(R.string.informe_texto_placeholder)) },
                    supportingText = if (!valido) {
                        { Text(stringResource(R.string.informe_faltan_caracteres, faltan)) }
                    } else null,
                    minLines = 3,
                    maxLines = 6,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.greenPrimary,
                        unfocusedBorderColor = colors.outlineVariant,
                        focusedLabelColor = colors.greenPrimary,
                        cursorColor = colors.greenPrimary
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onCancelar,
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
                            onConfirmar(InformeCierre.construirTexto(datos, texto, etiquetas))
                        },
                        enabled = valido,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("informe_cierre_confirmar"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.greenPrimary)
                    ) {
                        Text(
                            text = stringResource(R.string.informe_confirmar),
                            color = colors.onPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
