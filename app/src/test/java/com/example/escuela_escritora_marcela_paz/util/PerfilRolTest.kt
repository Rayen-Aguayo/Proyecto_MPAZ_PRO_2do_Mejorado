package com.example.escuela_escritora_marcela_paz.util

import com.example.escuela_escritora_marcela_paz.ui.navigation.Rutas
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** Herencia y polimorfismo: cada rol sobrescribe ruta, resumen y permisos de PerfilRol. */
class PerfilRolTest {

    @Test
    fun cadaRolDevuelveSuPropiaSubclase() {
        assertSame(PerfilUtp, PerfilRol.desde(Roles.UTP))
        assertSame(PerfilDocente, PerfilRol.desde(Roles.DOCENTE))
        assertSame(PerfilEstudiante, PerfilRol.desde(Roles.ESTUDIANTE))
    }

    @Test
    fun unRolDesconocidoCaeEnEstudiante() {
        assertSame(PerfilEstudiante, PerfilRol.desde("OTRO"))
    }

    @Test
    fun laRutaDeInicioDependeDelRol() {
        assertEquals(Rutas.UTP_HOME, Rutas.home(Roles.UTP))
        assertEquals(Rutas.DOCENTE_HOME, Rutas.home(Roles.DOCENTE))
        assertEquals(Rutas.ESTUDIANTE_HOME, Rutas.home(Roles.ESTUDIANTE))
    }

    @Test
    fun lasEtiquetasVienenDeLaJerarquia() {
        assertEquals("Jefatura UTP", PerfilUtp.etiqueta)
        assertEquals("Docente", Roles.etiqueta(Roles.DOCENTE))
        assertEquals("Estudiante", Roles.etiqueta("cualquiera"))
    }

    @Test
    fun cadaPerfilTieneSoloSusPermisos() {
        assertTrue(PerfilUtp.puedeCrearUnidades)
        assertFalse(PerfilUtp.puedeAsignarUnidades)
        assertTrue(PerfilDocente.puedeAsignarUnidades)
        assertFalse(PerfilDocente.puedeRendirPruebas)
        assertTrue(PerfilEstudiante.puedeRendirPruebas)
        assertFalse(PerfilEstudiante.puedeCrearUnidades)
    }

    @Test
    fun todosTienenResumen() {
        listOf(PerfilUtp, PerfilDocente, PerfilEstudiante).forEach {
            assertTrue(it.resumen.isNotBlank())
        }
    }
}
