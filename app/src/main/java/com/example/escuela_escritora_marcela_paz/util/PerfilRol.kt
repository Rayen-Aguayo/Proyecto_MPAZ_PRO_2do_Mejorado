package com.example.escuela_escritora_marcela_paz.util

import com.example.escuela_escritora_marcela_paz.ui.navigation.Rutas

/**
 * Clase base de los perfiles (herencia). Cada rol la extiende y sobrescribe lo que cambia
 * (polimorfismo): ruta de inicio, resumen y permisos. Se usa desde [Roles] y [Rutas].
 */
abstract class PerfilRol(val rol: String, val etiqueta: String) {
    abstract val rutaInicio: String
    abstract val resumen: String

    open val puedeCrearUnidades: Boolean = false
    open val puedeAsignarUnidades: Boolean = false
    open val puedeRendirPruebas: Boolean = false

    companion object {
        fun desde(rol: String): PerfilRol = when (rol) {
            Roles.UTP -> PerfilUtp
            Roles.DOCENTE -> PerfilDocente
            else -> PerfilEstudiante
        }
    }
}

object PerfilUtp : PerfilRol(Roles.UTP, "Jefatura UTP") {
    override val rutaInicio = Rutas.UTP_HOME
    override val resumen = "Crea y autoriza las unidades por objetivo de aprendizaje"
    override val puedeCrearUnidades = true
}

object PerfilDocente : PerfilRol(Roles.DOCENTE, "Docente") {
    override val rutaInicio = Rutas.DOCENTE_HOME
    override val resumen = "Asigna unidades autorizadas y monitorea el avance del curso"
    override val puedeAsignarUnidades = true
}

object PerfilEstudiante : PerfilRol(Roles.ESTUDIANTE, "Estudiante") {
    override val rutaInicio = Rutas.ESTUDIANTE_HOME
    override val resumen = "Resuelve desafíos y rinde la prueba final de su curso"
    override val puedeRendirPruebas = true
}
