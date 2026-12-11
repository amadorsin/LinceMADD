package com.example.linceops.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.example.linceops.R
import com.example.linceops.data.local.AvisoCambioEntity
import com.example.linceops.ui.theme.LinceSpacing
import com.example.linceops.utils.RESUMEN_REASIGNACION
import com.example.linceops.ui.theme.LinceTheme

@Composable
fun BannerCambioServicio(
    aviso: AvisoCambioEntity,
    onEntendido: () -> Unit,
    modifier: Modifier = Modifier
) {
    LinceSurfaceCard(
        modifier = modifier,
        variant = LinceSurfaceCardVariant.Highlighted
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(LinceSpacing.xSmall)) {
            Text(
                text = stringResource(R.string.aviso_cambio_titulo),
                style = MaterialTheme.typography.titleSmall,
                color = LinceTheme.colors.textPrimary,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = resumenAvisoLocalizado(aviso.resumen),
                style = MaterialTheme.typography.bodySmall,
                color = LinceTheme.colors.textSecondary
            )
            LinceButton(
                text = stringResource(R.string.aviso_entendido),
                onClick = onEntendido,
                variant = LinceButtonVariant.Outline,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun resumenAvisoLocalizado(resumen: String): String {
    if (resumen == RESUMEN_REASIGNACION) {
        return stringResource(R.string.aviso_reasignado)
    }
    val etiquetasCampo = mapOf(
        "FECHA" to stringResource(R.string.aviso_campo_fecha),
        "HORA" to stringResource(R.string.aviso_campo_hora),
        "PICKUP" to stringResource(R.string.aviso_campo_pickup),
        "DROPOFF" to stringResource(R.string.aviso_campo_dropoff),
        "CONDUCTOR" to stringResource(R.string.aviso_campo_conductor),
        "GUIA" to stringResource(R.string.aviso_campo_guia),
        "PASAJEROS" to stringResource(R.string.aviso_campo_pasajeros)
    )
    return resumen.split(" · ").joinToString(" · ") { fragmento ->
        val separador = fragmento.indexOf(':')
        if (separador <= 0) {
            fragmento
        } else {
            val campo = fragmento.substring(0, separador).trim().uppercase()
            val etiqueta = etiquetasCampo[campo] ?: campo
            "$etiqueta${fragmento.substring(separador)}"
        }
    }
}

@Composable
fun InsigniaServicioModificado(modifier: Modifier = Modifier) {
    LinceStatusBadge(
        text = stringResource(R.string.aviso_servicio_modificado),
        tone = LinceStatusTone.Info,
        modifier = modifier
    )
}
