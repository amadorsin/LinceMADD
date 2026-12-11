package com.example.linceops.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReglaGeocercaTest {

    @Test
    fun distanciaEntreMismoPuntoEsCero() {
        val distancia = ReglaGeocerca.distanciaMetros(-41.47, -72.94, -41.47, -72.94)

        assertEquals(0.0, distancia, 0.0001)
    }

    @Test
    fun puntoDentroDelRadioQuedaEnRango() {
        val resultado = ReglaGeocerca.evaluar(
            latObjetivo = 0.0,
            lonObjetivo = 0.0,
            latActual = 0.0005,
            lonActual = 0.0,
            precisionMetros = 10f
        )

        assertTrue(resultado is ReglaGeocerca.Resultado.EnRango)
        assertTrue((resultado as ReglaGeocerca.Resultado.EnRango).distanciaMetros < 150.0)
    }

    @Test
    fun puntoFueraDelRadioQuedaFueraDeRango() {
        val resultado = ReglaGeocerca.evaluar(
            latObjetivo = 0.0,
            lonObjetivo = 0.0,
            latActual = 0.002,
            lonActual = 0.0,
            precisionMetros = 10f
        )

        assertTrue(resultado is ReglaGeocerca.Resultado.FueraDeRango)
        assertTrue((resultado as ReglaGeocerca.Resultado.FueraDeRango).distanciaMetros > 150.0)
    }

    @Test
    fun limiteDelRadioEsInclusivo() {
        val distanciaExacta = ReglaGeocerca.distanciaMetros(0.0, 0.0, 0.001, 0.0)

        val enElLimite = ReglaGeocerca.evaluar(
            latObjetivo = 0.0,
            lonObjetivo = 0.0,
            latActual = 0.001,
            lonActual = 0.0,
            precisionMetros = 5f,
            radioMetros = distanciaExacta
        )
        val pasadoElLimite = ReglaGeocerca.evaluar(
            latObjetivo = 0.0,
            lonObjetivo = 0.0,
            latActual = 0.001,
            lonActual = 0.0,
            precisionMetros = 5f,
            radioMetros = distanciaExacta - 0.001
        )

        assertTrue(enElLimite is ReglaGeocerca.Resultado.EnRango)
        assertTrue(pasadoElLimite is ReglaGeocerca.Resultado.FueraDeRango)
    }

    @Test
    fun precisionExcedidaSeValidaAntesDeLaDistancia() {
        val resultado = ReglaGeocerca.evaluar(
            latObjetivo = 0.0,
            lonObjetivo = 0.0,
            latActual = 0.0,
            lonActual = 0.0,
            precisionMetros = 51f
        )

        assertTrue(resultado is ReglaGeocerca.Resultado.PrecisionInsuficiente)
        assertEquals(
            51f,
            (resultado as ReglaGeocerca.Resultado.PrecisionInsuficiente).precisionMetros,
            0.0f
        )
    }

    @Test
    fun precisionEnElLimiteEsAceptada() {
        val resultado = ReglaGeocerca.evaluar(
            latObjetivo = 0.0,
            lonObjetivo = 0.0,
            latActual = 0.0,
            lonActual = 0.0,
            precisionMetros = 50f
        )

        assertTrue(resultado is ReglaGeocerca.Resultado.EnRango)
    }

    @Test
    fun validarPrecisionDesactivadoIgnoraLaPrecision() {
        val resultado = ReglaGeocerca.evaluar(
            latObjetivo = 0.0,
            lonObjetivo = 0.0,
            latActual = 0.0,
            lonActual = 0.0,
            precisionMetros = 500f,
            validarPrecision = false
        )

        assertTrue(resultado is ReglaGeocerca.Resultado.EnRango)
    }
}
