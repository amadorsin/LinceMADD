package com.example.linceops.utils

import com.example.linceops.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RechazoMarcajeTest {

    @Test
    fun codigosConocidos_tienenTextoTraducido() {
        assertEquals(R.string.marcaje_rechazo_geocerca, textoRechazoMarcaje("FUERA_DE_GEOCERCA"))
        assertEquals(R.string.marcaje_rechazo_horario, textoRechazoMarcaje(" horario_invalido "))
    }

    @Test
    fun codigoDesconocidoONulo_usaTextoDelServidor() {
        assertNull(textoRechazoMarcaje("REGLA_NEGOCIO_INVALIDA"))
        assertNull(textoRechazoMarcaje(null))
    }
}
