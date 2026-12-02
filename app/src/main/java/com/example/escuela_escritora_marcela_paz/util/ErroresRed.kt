package com.example.escuela_escritora_marcela_paz.util

import java.io.IOException
import retrofit2.HttpException

/** Convierte un error de red o del servidor en un mensaje entendible para el usuario. */
fun Throwable.mensajeRed(): String = when (this) {
    is HttpException -> when (code()) {
        400 -> "Los datos enviados no son válidos."
        401 -> "Tu sesión expiró. Inicia sesión nuevamente."
        403 -> "No tienes permiso para realizar esta acción."
        404 -> "No se encontró lo solicitado en el servidor."
        409 -> "Ya existe un registro igual (por ejemplo, la unidad ya está asignada a ese curso)."
        in 500..599 -> "El servidor tuvo un problema. Intenta más tarde."
        else -> "Error del servidor (${code()})."
    }
    is IOException -> "Sin conexión con el servidor. Revisa que el backend esté encendido."
    else -> localizedMessage ?: "Ocurrió un error inesperado."
}
