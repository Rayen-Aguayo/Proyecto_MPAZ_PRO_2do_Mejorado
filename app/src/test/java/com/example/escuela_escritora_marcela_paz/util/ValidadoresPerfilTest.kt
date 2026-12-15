package com.example.escuela_escritora_marcela_paz.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ValidadoresPerfilTest {

    @Test
    fun claveNuevaVaciaSignificaNoCambiarla() {
        assertNull(Validadores.claveNuevaOpcional(""))
        assertNull(Validadores.claveNuevaOpcional("   "))
    }

    @Test
    fun claveNuevaEscritaSeValidaComoCualquierClave() {
        assertNotNull(Validadores.claveNuevaOpcional("abc"))
        assertNotNull(Validadores.claveNuevaOpcional("abcdefg"))
        assertNull(Validadores.claveNuevaOpcional("abcde1"))
    }

    @Test
    fun alCambiarLaClaveHayQueIndicarLaActual() {
        assertEquals("Ingresa tu clave actual para cambiarla", Validadores.claveActual(""))
        assertNull(Validadores.claveActual("vieja123"))
    }
}
