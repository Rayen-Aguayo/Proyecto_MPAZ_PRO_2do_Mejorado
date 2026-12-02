package com.example.escuela_escritora_marcela_paz.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FechasTest {

    private val dia = 86_400_000L

    @Test
    fun inicioDeHoyEsMultiploDeUnDia() {
        assertEquals(0L, Fechas.inicioHoyUtc() % dia)
    }

    @Test
    fun hoyEstaEnUnRangoQueLoIncluye() {
        val hoy = Fechas.inicioHoyUtc()
        assertTrue(Fechas.estaEnRango(hoy - dia, hoy + dia))
        assertTrue(Fechas.estaEnRango(hoy, hoy))
    }

    @Test
    fun unRangoPasadoNoEstaVigente() {
        val hoy = Fechas.inicioHoyUtc()
        assertFalse(Fechas.estaEnRango(hoy - 3 * dia, hoy - dia))
        assertFalse(Fechas.estaVigente(hoy - dia))
    }

    @Test
    fun unRangoFuturoTampocoEstaEnRango() {
        val hoy = Fechas.inicioHoyUtc()
        assertFalse(Fechas.estaEnRango(hoy + dia, hoy + 3 * dia))
    }
}
