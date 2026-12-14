package com.example.linceops.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.linceops.R
import com.example.linceops.ui.theme.LinceSpacing
import com.example.linceops.ui.theme.LinceTheme

/**
 * Tarjeta plegable para el Detalle (Pasajeros, Bitácora, Inclusiones y Notas).
 * Parte cerrada para que el detalle quepa en pantalla; toda la fila de título es clicable.
 * [contador] se muestra entre paréntesis; [resumen] es una línea corta visible aun cerrada.
 */
@Composable
fun FilaAcordeon(
    titulo: String,
    icono: ImageVector,
    modifier: Modifier = Modifier,
    contador: Int? = null,
    resumen: String? = null,
    abiertoAlInicio: Boolean = false,
    etiquetaTest: String? = null,
    contenido: @Composable ColumnScope.() -> Unit
) {
    var expandido by rememberSaveable(titulo) { mutableStateOf(abiertoAlInicio) }
    val colors = LinceTheme.colors
    val textoAccion = stringResource(
        if (expandido) R.string.acordeon_contraer else R.string.acordeon_expandir
    )

    LinceSurfaceCard(
        modifier = modifier.then(
            if (etiquetaTest != null) Modifier.testTag(etiquetaTest) else Modifier
        ),
        variant = LinceSurfaceCardVariant.Default,
        contentPadding = LinceSpacing.medium
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClickLabel = textoAccion, role = Role.Button) { expandido = !expandido },
            horizontalArrangement = Arrangement.spacedBy(LinceSpacing.small),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icono,
                contentDescription = null,
                tint = colors.greenPrimary,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (contador != null) "$titulo ($contador)" else titulo,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (resumen != null && !expandido) {
                    Text(
                        text = resumen,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Icon(
                imageVector = if (expandido) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                contentDescription = textoAccion,
                tint = colors.textSecondary
            )
        }
        AnimatedVisibility(visible = expandido) {
            Column(
                modifier = Modifier.padding(top = LinceSpacing.small),
                verticalArrangement = Arrangement.spacedBy(LinceSpacing.small)
            ) {
                LinceDivider()
                contenido()
            }
        }
    }
}
