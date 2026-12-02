package com.example.escuela_escritora_marcela_paz.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DescripcionClimaTest {

    @Test
    fun codigoCeroEsDespejado() {
        assertEquals("Despejado", DescripcionClima.desde(0).first)
    }

    @Test
    fun codigosDeLluviaSeAgrupan() {
        assertEquals("Lluvia", DescripcionClima.desde(63).first)
        assertEquals("Lluvia", DescripcionClima.desde(81).first)
    }

    @Test
    fun tormentaSeReconoce() {
        assertEquals("Tormenta", DescripcionClima.desde(95).first)
    }

    @Test
    fun codigoDesconocidoNoRompe() {
        assertEquals("Clima variable", DescripcionClima.desde(1234).first)
    }

    @Test
    fun armarRedondeaTemperaturaYViento() {
        val clima = DescripcionClima.armar(17.6, 2, 9.4)
        assertEquals(18, clima.temperatura)
        assertEquals(9, clima.viento)
        assertEquals("Parcialmente nublado", clima.descripcion)
    }

    @Test
    fun armarSinVientoDejaNulo() {
        assertNull(DescripcionClima.armar(10.0, 0, null).viento)
    }
}
