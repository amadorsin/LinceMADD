package com.example.linceops.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.linceops.R
import com.example.linceops.model.RolUsuario
import com.example.linceops.model.TutorialStepsProvider
import com.example.linceops.ui.theme.LinceRadius
import com.example.linceops.ui.theme.LinceSpacing
import com.example.linceops.ui.theme.LinceTheme

@Composable
fun TutorialOverlay(
    rolUsuario: RolUsuario,
    onCompletar: () -> Unit,
    onOmitir: () -> Unit
) {
    val pasos = remember(rolUsuario) {
        TutorialStepsProvider.obtenerPasosParaRol(rolUsuario)
    }
    var indiceActual by remember(rolUsuario) { mutableIntStateOf(0) }
    val pasoActual = pasos[indiceActual.coerceIn(0, pasos.lastIndex)]
    val esUltimo = indiceActual == pasos.lastIndex

    Dialog(
        onDismissRequest = onOmitir,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.55f))
                .padding(horizontal = LinceSpacing.large),
            contentAlignment = Alignment.Center
        ) {
            LinceSurfaceCard(
                modifier = Modifier.fillMaxWidth(),
                variant = LinceSurfaceCardVariant.Default,
                contentPadding = LinceSpacing.large
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(LinceSpacing.medium)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(
                                R.string.tutorial_paso_contador,
                                indiceActual + 1,
                                pasos.size
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = LinceTheme.colors.greenPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(onClick = onOmitir) {
                            Text(
                                text = stringResource(R.string.tutorial_omitir),
                                style = MaterialTheme.typography.labelLarge,
                                color = LinceTheme.colors.textSecondary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier.size(64.dp),
                        shape = RoundedCornerShape(LinceRadius.large),
                        color = LinceTheme.colors.greenSageLight
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = pasoActual.icono,
                                contentDescription = null,
                                tint = LinceTheme.colors.greenPrimary,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }

                    Text(
                        text = stringResource(pasoActual.tituloRes),
                        style = MaterialTheme.typography.titleLarge,
                        color = LinceTheme.colors.textPrimary,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = stringResource(pasoActual.descripcionRes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = LinceTheme.colors.textSecondary,
                        textAlign = TextAlign.Center
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(LinceSpacing.xSmall),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        pasos.forEachIndexed { index, _ ->
                            val activo = index == indiceActual
                            Box(
                                modifier = Modifier
                                    .height(8.dp)
                                    .width(if (activo) 22.dp else 8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (activo) LinceTheme.colors.greenPrimary
                                        else LinceTheme.colors.outlineVariant
                                    )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(LinceSpacing.xSmall))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(LinceSpacing.small)
                    ) {
                        if (indiceActual > 0) {
                            LinceButton(
                                text = stringResource(R.string.tutorial_anterior),
                                onClick = { indiceActual -= 1 },
                                variant = LinceButtonVariant.Outline,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        LinceButton(
                            text = if (esUltimo) {
                                stringResource(R.string.tutorial_finalizar)
                            } else {
                                stringResource(R.string.tutorial_siguiente)
                            },
                            onClick = {
                                if (esUltimo) onCompletar() else indiceActual += 1
                            },
                            variant = LinceButtonVariant.Primary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}