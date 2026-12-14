package com.example.linceops

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextInput
import androidx.test.platform.app.InstrumentationRegistry
import com.example.linceops.model.DatosInformeCierre
import com.example.linceops.ui.components.InformeCierreDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.linceops.model.EstadoServicio
import com.example.linceops.model.Servicio
import com.example.linceops.ui.screens.MarcajeScreen
import com.example.linceops.ui.theme.LinceOPSTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
 //this comment is only for the commit now lol
class MarcajeUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val servicio = Servicio(
        id = "100",
        titulo = "Traslado de prueba",
        origenDestino = "Hotel -> Aeropuerto",
        fecha = "2026-11-20",
        hora = "09:00",
        pickup = "Hotel",
        estado = EstadoServicio.CONFIRMADO,
        pasajeros = 2,
        participaciones = emptyList()
    )

    private fun montarMarcaje(
        estado: EstadoServicio = EstadoServicio.CONFIRMADO,
        hitosPendientesSync: Int = 0,
        sincronizandoOffline: Boolean = false,
        errorSyncOffline: String? = null,
        onSincronizarAhora: () -> Unit = {},
        onDescartarErrorSync: () -> Unit = {}
    ) {
        composeRule.setContent {
            LinceOPSTheme {
                MarcajeScreen(
                    servicioId = servicio.id,
                    servicio = servicio.copy(estado = estado),
                    hitosPendientesSync = hitosPendientesSync,
                    sincronizandoOffline = sincronizandoOffline,
                    errorSyncOffline = errorSyncOffline,
                    onSincronizarAhora = onSincronizarAhora,
                    onDescartarErrorSync = onDescartarErrorSync,
                    onCheckIn = { _, _ -> },
                    onCheckOut = { _, _, _ -> }
                )
            }
        }
    }

    @Test
    fun confirmado_muestraSoloCheckIn() {
        montarMarcaje(estado = EstadoServicio.CONFIRMADO)

        composeRule.onNodeWithTag("marcaje_cta_checkin").assertIsDisplayed()
        composeRule.onNodeWithTag("marcaje_cta_checkout").assertDoesNotExist()
        composeRule.onNodeWithTag("marcaje_comprobante").assertDoesNotExist()
    }

    @Test
    fun enCurso_muestraSoloCheckOut() {
        montarMarcaje(estado = EstadoServicio.EN_CURSO)

        composeRule.onNodeWithTag("marcaje_cta_checkout").assertIsDisplayed()
        composeRule.onNodeWithTag("marcaje_cta_checkin").assertDoesNotExist()
    }

    @Test
    fun finalizado_muestraComprobanteSinBotones() {
        montarMarcaje(estado = EstadoServicio.FINALIZADO)

        composeRule.onNodeWithTag("marcaje_comprobante").assertIsDisplayed()
        composeRule.onNodeWithTag("marcaje_cta_checkin").assertDoesNotExist()
        composeRule.onNodeWithTag("marcaje_cta_checkout").assertDoesNotExist()
    }

    @Test
    fun sinPendientesNoMuestraBanner() {
        montarMarcaje()

        composeRule.onNodeWithTag("marcaje_banner_offline").assertDoesNotExist()
    }

    @Test
    fun colaPendienteMuestraBannerYReintentar() {
        var clics = 0
        montarMarcaje(hitosPendientesSync = 3, onSincronizarAhora = { clics++ })

        composeRule.onNodeWithTag("marcaje_banner_offline").assertIsDisplayed()
        composeRule.onNodeWithTag("marcaje_btn_reintentar_sync").assertIsDisplayed().performClick()

        composeRule.runOnIdle { assertEquals(1, clics) }
    }

    @Test
    fun errorDeSincronizacionMuestraBannerYCerrar() {
        var clics = 0
        montarMarcaje(
            errorSyncOffline = "Fuera de geocerca (150m)",
            onDescartarErrorSync = { clics++ }
        )

        composeRule.onNodeWithTag("marcaje_banner_offline").assertIsDisplayed()
        composeRule.onNodeWithTag("marcaje_btn_cerrar_error_sync").assertIsDisplayed().performClick()

        composeRule.runOnIdle { assertEquals(1, clics) }
    }

    @Test
    fun sincronizandoMuestraBannerSinAcciones() {
        montarMarcaje(hitosPendientesSync = 1, sincronizandoOffline = true)

        composeRule.onNodeWithTag("marcaje_banner_offline").assertIsDisplayed()
        composeRule.onNodeWithTag("marcaje_btn_reintentar_sync").assertDoesNotExist()
        composeRule.onNodeWithTag("marcaje_btn_cerrar_error_sync").assertDoesNotExist()
    }

    @Test
    fun informeDeCierre_confirmarSoloConTextoMinimo() {
        val contexto = InstrumentationRegistry.getInstrumentation().targetContext
        var textoGuardado: String? = null
        composeRule.setContent {
            LinceOPSTheme {
                InformeCierreDialog(
                    datos = DatosInformeCierre(
                        servicioId = "100",
                        titulo = "Traslado de prueba",
                        reservaId = "RES-001",
                        checkInMillis = 1_000L,
                        checkOutMillis = 61_000L,
                        distanciaMetros = 40.0,
                        radioMetros = 150,
                        pasajeros = 2,
                        incidencias = 0,
                        vuelo = null
                    ),
                    onConfirmar = { textoGuardado = it },
                    onCancelar = {}
                )
            }
        }

        composeRule.onNodeWithTag("informe_cierre_confirmar").assertIsNotEnabled()
        composeRule.onNodeWithTag("informe_cierre_texto").performTextInput("Todo ok")
        composeRule.onNodeWithTag("informe_cierre_confirmar").assertIsNotEnabled()

        // La frase rápida completa el mínimo de caracteres
        composeRule.onNodeWithText(contexto.getString(R.string.informe_plantilla_llegada)).performClick()
        composeRule.onNodeWithTag("informe_cierre_confirmar").assertIsEnabled().performClick()

        composeRule.runOnIdle {
            assertNotNull(textoGuardado)
            assertTrue(textoGuardado!!.contains("RES-001"))
            assertTrue(textoGuardado!!.endsWith(
                "Todo ok. " + contexto.getString(R.string.informe_plantilla_llegada)
            ))
        }
    }
}
