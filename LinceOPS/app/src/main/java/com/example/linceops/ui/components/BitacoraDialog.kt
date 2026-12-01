package com.example.linceops.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.linceops.R
import com.example.linceops.ui.theme.LinceTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BitacoraDialog(
    onDismiss: () -> Unit,
    onConfirmar: (
        categoria: String,
        descripcion: String,
        estado: String,
        evidenciaSimulada: String?
    ) -> Unit
) {
    val categorias = listOf(
        "Ruta" to stringResource(R.string.bitacora_cat_ruta),
        "Aeropuerto" to stringResource(R.string.bitacora_cat_aeropuerto),
        "Pasajeros" to stringResource(R.string.bitacora_cat_pasajeros),
        "Incidente" to stringResource(R.string.bitacora_cat_incidente)
    )

    val estados = listOf(
        "Informativo" to stringResource(R.string.bitacora_estado_informativo),
        "En seguimiento" to stringResource(R.string.bitacora_estado_seguimiento),
        "Requiere atención" to stringResource(R.string.bitacora_estado_atencion)
    )

    var categoriaSeleccionada by remember { mutableStateOf(categorias.first().first) }
    var estadoSeleccionado by remember { mutableStateOf(estados.first().first) }
    var descripcion by remember { mutableStateOf("") }
    var evidenciaSimulada by remember { mutableStateOf("") }
    var mostrarErrorDescripcion by remember { mutableStateOf(false) }

    val colors = LinceTheme.colors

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
                            text = stringResource(R.string.bitacora_titulo_dialogo),
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.bitacora_subtitulo_dialogo),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }

                // Selector de categoría (2x2)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.bitacora_categoria_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                    categorias.chunked(2).forEach { fila ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            fila.forEach { (valor, etiqueta) ->
                                val seleccionado = categoriaSeleccionada == valor
                                FilterChip(
                                    selected = seleccionado,
                                    onClick = { categoriaSeleccionada = valor },
                                    modifier = Modifier.weight(1f),
                                    label = {
                                        Text(
                                            text = etiqueta,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            fontWeight = if (seleccionado) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    leadingIcon = if (seleccionado) {
                                        {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    } else null,
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = colors.greenSageLight,
                                        selectedLabelColor = colors.greenDark,
                                        selectedLeadingIconColor = colors.greenPrimary,
                                        containerColor = colors.surfaceContainerLow,
                                        labelColor = colors.textSecondary
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = seleccionado,
                                        borderColor = colors.outlineVariant,
                                        selectedBorderColor = colors.greenPrimary.copy(alpha = 0.6f)
                                    )
                                )
                            }
                        }
                    }
                }

                // Selector de estado del reporte
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.bitacora_estado_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        estados.forEach { (valor, etiqueta) ->
                            val seleccionado = estadoSeleccionado == valor
                            val esAlerta = valor == "Requiere atención"
                            FilterChip(
                                selected = seleccionado,
                                onClick = { estadoSeleccionado = valor },
                                modifier = Modifier.fillMaxWidth(),
                                label = {
                                    Text(
                                        text = etiqueta,
                                        fontWeight = if (seleccionado) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                leadingIcon = if (seleccionado) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else null,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = if (esAlerta) colors.warningContainer else colors.greenSageLight,
                                    selectedLabelColor = if (esAlerta) colors.warning else colors.greenDark,
                                    selectedLeadingIconColor = if (esAlerta) colors.warning else colors.greenPrimary,
                                    containerColor = colors.surfaceContainerLow,
                                    labelColor = colors.textSecondary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = seleccionado,
                                    borderColor = colors.outlineVariant,
                                    selectedBorderColor = if (esAlerta) colors.warning.copy(alpha = 0.6f) else colors.greenPrimary.copy(alpha = 0.6f)
                                )
                            )
                        }
                    }
                }

                // Campo de descripción obligatorio
                OutlinedTextField(
                    value = descripcion,
                    onValueChange = {
                        descripcion = it
                        if (mostrarErrorDescripcion && it.trim().length >= 5) {
                            mostrarErrorDescripcion = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.bitacora_descripcion_label)) },
                    placeholder = { Text(stringResource(R.string.bitacora_descripcion_placeholder)) },
                    isError = mostrarErrorDescripcion,
                    supportingText = if (mostrarErrorDescripcion) {
                        {
                            Text(
                                text = stringResource(R.string.bitacora_descripcion_error),
                                color = colors.error
                            )
                        }
                    } else null,
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.greenPrimary,
                        unfocusedBorderColor = colors.outlineVariant,
                        errorBorderColor = colors.error,
                        focusedLabelColor = colors.greenPrimary,
                        cursorColor = colors.greenPrimary
                    )
                )

                // Evidencia simulada opcional
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    OutlinedTextField(
                        value = evidenciaSimulada,
                        onValueChange = { evidenciaSimulada = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.bitacora_evidencia_label)) },
                        placeholder = { Text(stringResource(R.string.bitacora_evidencia_placeholder)) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.greenPrimary,
                            unfocusedBorderColor = colors.outlineVariant,
                            focusedLabelColor = colors.greenPrimary,
                            cursorColor = colors.greenPrimary
                        )
                    )
                    TextButton(
                        onClick = {
                            val sello = SimpleDateFormat("HHmmss", Locale.ROOT).format(Date())
                            evidenciaSimulada = "evidencia_${categoriaSeleccionada.lowercase(Locale.ROOT)}_$sello.jpg"
                        },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = colors.greenPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.size(4.dp))
                        Text(
                            text = stringResource(R.string.bitacora_evidencia_generar),
                            color = colors.greenPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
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
                            val textoLimpio = descripcion.trim()
                            if (textoLimpio.length < 5) {
                                mostrarErrorDescripcion = true
                            } else {
                                onConfirmar(
                                    categoriaSeleccionada,
                                    textoLimpio,
                                    estadoSeleccionado,
                                    evidenciaSimulada.trim().takeIf { it.isNotBlank() }
                                )
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.greenPrimary)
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
private fun BitacoraDialogPreview() {
    BitacoraDialog(
        onDismiss = {},
        onConfirmar = { _, _, _, _ -> }
    )
}