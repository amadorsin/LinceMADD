package com.example.linceops.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidacionOperativaTest {

    @Test
    fun validarBitacora_rechazaCamposVaciosYAceptaValidos() {
        val vacia = ValidacionOperativa.validarBitacora("   ", "Descripción válida")
        assertTrue(vacia is ResultadoValidacion.Invalido)
        assertEquals(
            "La categoría y la descripción de la bitácora son obligatorias.",
            (vacia as ResultadoValidacion.Invalido).mensaje
        )

        val sinDescripcion = ValidacionOperativa.validarBitacora("Ruta", "")
        assertTrue(sinDescripcion is ResultadoValidacion.Invalido)

        val valida = ValidacionOperativa.validarBitacora("Ruta", "Pasajeros abordados")
        assertEquals(ResultadoValidacion.Valido, valida)
    }

    @Test
    fun validarRechazo_rechazaMotivoVacioYAceptaConMotivo() {
        val sinMotivo = ValidacionOperativa.validarRechazo("   ")
        assertTrue(sinMotivo is ResultadoValidacion.Invalido)
        assertEquals(
            "El motivo de rechazo es obligatorio.",
            (sinMotivo as ResultadoValidacion.Invalido).mensaje
        )

        val valido = ValidacionOperativa.validarRechazo("Vehículo en mantención")
        assertEquals(ResultadoValidacion.Valido, valido)
    }

    @Test
    fun validarTransicionEstado_rechazaCheckOutSinCheckInYTransicionesInvalidas() {
        val checkOutSinCheckIn = ValidacionOperativa.validarTransicionEstado(
            estadoActual = EstadoServicio.EN_CURSO,
            nuevoEstado = EstadoServicio.FINALIZADO,
            tieneCheckIn = false
        )
        assertTrue(checkOutSinCheckIn is ResultadoValidacion.Invalido)
        assertEquals(
            "Primero debes registrar el check-in.",
            (checkOutSinCheckIn as ResultadoValidacion.Invalido).mensaje
        )

        val pendienteAEnCurso = ValidacionOperativa.validarTransicionEstado(
            estadoActual = EstadoServicio.PENDIENTE,
            nuevoEstado = EstadoServicio.EN_CURSO
        )
        assertTrue(pendienteAEnCurso is ResultadoValidacion.Invalido)
        assertEquals(
            "Cambio de estado no permitido.",
            (pendienteAEnCurso as ResultadoValidacion.Invalido).mensaje
        )

        val checkOutValido = ValidacionOperativa.validarTransicionEstado(
            estadoActual = EstadoServicio.EN_CURSO,
            nuevoEstado = EstadoServicio.FINALIZADO,
            tieneCheckIn = true
        )
        assertEquals(ResultadoValidacion.Valido, checkOutValido)
    }

    @Test
    fun validarActualizacionVuelo_validaHoraRetrasoYCodigo() {
        val horaInvalida = ValidacionOperativa.validarActualizacionVuelo(
            horaActualizada = "25:99",
            retrasado = false,
            motivoRetraso = null,
            codigoVuelo = "LA402"
        )
        assertTrue(horaInvalida is ResultadoValidacion.Invalido)

        val retrasoSinMotivo = ValidacionOperativa.validarActualizacionVuelo(
            horaActualizada = "14:30",
            retrasado = true,
            motivoRetraso = " ",
            codigoVuelo = "LA402"
        )
        assertTrue(retrasoSinMotivo is ResultadoValidacion.Invalido)

        val valido = ValidacionOperativa.validarActualizacionVuelo(
            horaActualizada = "14:30",
            retrasado = true,
            motivoRetraso = "Clima en destino",
            codigoVuelo = "LA402"
        )
        assertEquals(ResultadoValidacion.Valido, valido)
    }
}