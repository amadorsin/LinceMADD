package com.example.linceops.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ValoresNeutrosTest {

    @Test
    fun valorInformado_devuelveElTextoRealSinEspacios() {
        assertEquals("ABCD-12", "  ABCD-12 ".valorInformado())
    }

    @Test
    fun valorInformado_vacioONuloEsSinDato() {
        assertNull("".valorInformado())
        assertNull("   ".valorInformado())
        assertNull((null as String?).valorInformado())
    }

    @Test
    fun valorInformado_rellenosAntiguosEnEspanolSonSinDato() {
        // Datos guardados en Room por versiones anteriores de la app
        listOf(
            "Sin Agencia", "Sin hotel", "Por informar", "Por asignar",
            "Por definir", "Unidad asignada", "Sin requerimientos especiales"
        ).forEach { assertNull(it, it.valorInformado()) }
    }

    @Test
    fun rutaLegible_reemplazaTramosVaciosPorTextoTraducido() {
        assertEquals("Hotel -> To be defined", rutaLegible("Hotel -> ", "To be defined"))
        assertEquals("To be defined -> To be defined", rutaLegible(" -> ", "To be defined"))
    }

    @Test
    fun rutaLegible_traduceRutasAntiguasGuardadasEnEspanol() {
        assertEquals("To be defined -> Airport", rutaLegible("Por definir -> Airport", "To be defined"))
    }

    @Test
    fun rutaLegible_mantieneParadasIntermedias() {
        assertEquals("A -> B -> C", rutaLegible("A -> B -> C", "-"))
    }

    @Test
    fun codigoIdioma_desdeGuardado_leeCodigos() {
        assertEquals(CodigoIdioma.EN, CodigoIdioma.desdeGuardado("EN"))
        assertEquals(CodigoIdioma.DE, CodigoIdioma.desdeGuardado(" de "))
    }

    @Test
    fun codigoIdioma_desdeGuardado_leeNombresAntiguosEnEspanol() {
        assertEquals(CodigoIdioma.ES, CodigoIdioma.desdeGuardado("Español"))
        assertEquals(CodigoIdioma.EN, CodigoIdioma.desdeGuardado("Inglés"))
        assertEquals(CodigoIdioma.PT, CodigoIdioma.desdeGuardado("portugues"))
        assertEquals(CodigoIdioma.FR, CodigoIdioma.desdeGuardado("Francés"))
    }

    @Test
    fun codigoIdioma_desdeGuardado_desconocidoEsNull() {
        assertNull(CodigoIdioma.desdeGuardado("Klingon"))
        assertNull(CodigoIdioma.desdeGuardado(null))
    }

    @Test
    fun guia_idiomasPorDefectoSonCodigos() {
        assertEquals(listOf("ES"), Guia("1", "Ana", "ana@test.cl").idiomas)
    }
}
