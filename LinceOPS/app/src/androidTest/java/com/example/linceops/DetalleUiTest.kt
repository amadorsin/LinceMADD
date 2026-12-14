package com.example.linceops

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import com.example.linceops.data.local.AvisoCambioEntity
import com.example.linceops.model.EstadoServicio
import com.example.linceops.model.RolUsuario
import com.example.linceops.model.Servicio
import com.example.linceops.ui.screens.DetalleScreen
import com.example.linceops.ui.theme.LinceOPSTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class DetalleUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val contexto = InstrumentationRegistry.getInstrumentation().targetContext

    private val servicio = Servicio(
        id = "100",
        titulo = "Traslado de prueba",
        origenDestino = "Hotel -> Aeropuerto",
        fecha = "2026-11-20",
        hora = "09:00",
        pickup = "Hotel",
        estado = EstadoServicio.CONFIRMADO,
        pasajeros = 2,
        reservaId = "RES-001",
        participaciones = emptyList()
    )

    private fun montar(
        avisos: List<AvisoCambioEntity> = emptyList(),
        onAvisoEntendido: (Long) -> Unit = {}
    ) {
        composeRule.setContent {
            LinceOPSTheme {
                DetalleScreen(
                    servicio = servicio,
                    rolUsuario = RolUsuario.ADMINISTRADOR,
                    onAceptar = {},
                    onRechazar = {},
                    onReasignar = {},
                    onIrAMarcaje = {},
                    avisosServicio = avisos,
                    onAvisoEntendido = onAvisoEntendido
                )
            }
        }
    }

    @Test
    fun acordeonPasajeros_parteCerradoYSeAbreAlTocar() {
        montar()
        val subtitulo = contexto.getString(R.string.detalle_detalle_nominal)

        composeRule.onNodeWithText(subtitulo).assertDoesNotExist()
        composeRule.onNodeWithTag("detalle_acordeon_pasajeros").performScrollTo()
        composeRule.onNodeWithText(
            contexto.getString(R.string.detalle_nomina) + " (2)"
        ).performClick()
        composeRule.onNodeWithText(subtitulo).assertIsDisplayed()
    }

    @Test
    fun bannerDeCambio_entendidoMarcaElAviso() {
        var avisoLeido: Long? = null
        montar(
            avisos = listOf(
                AvisoCambioEntity(id = 7, servicioId = "100", resumen = "HORA: 08:30 → 09:00", creadoEnMillis = 1L)
            ),
            onAvisoEntendido = { avisoLeido = it }
        )

        composeRule.onNodeWithTag("detalle_banner_aviso_7").assertIsDisplayed()
        composeRule.onNodeWithText(contexto.getString(R.string.aviso_entendido)).performClick()

        composeRule.runOnIdle { assertEquals(7L, avisoLeido) }
    }
}
