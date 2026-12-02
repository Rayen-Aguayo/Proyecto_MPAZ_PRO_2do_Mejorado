package com.example.escuela_escritora_marcela_paz.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CursosRolesTest {

    @Test
    fun hayDosCursosDeSegundoBasico() {
        assertEquals(listOf("2° Básico A", "2° Básico B"), Cursos.todos)
    }

    @Test
    fun etiquetasDeRol() {
        assertEquals("Jefatura UTP", Roles.etiqueta(Roles.UTP))
        assertEquals("Docente", Roles.etiqueta(Roles.DOCENTE))
        assertEquals("Estudiante", Roles.etiqueta(Roles.ESTUDIANTE))
    }

    @Test
    fun losTresRolesEstanRegistrados() {
        assertTrue(Roles.todos.containsAll(listOf("UTP", "DOCENTE", "ESTUDIANTE")))
    }
}
