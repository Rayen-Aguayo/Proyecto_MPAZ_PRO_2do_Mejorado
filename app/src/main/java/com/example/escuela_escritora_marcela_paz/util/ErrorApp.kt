package com.example.escuela_escritora_marcela_paz.util

import java.io.IOException
import retrofit2.HttpException

/**
 * Jerarquía de errores propios de la app (herencia): cada subclase representa una causa
 * concreta y el ViewModel decide con `when` qué mensaje mostrar (polimorfismo).
 */
sealed class ErrorApp(mensaje: String, causa: Throwable? = null) : Exception(mensaje, causa) {
    class SinConexion(causa: Throwable? = null) :
        ErrorApp("No se pudo conectar con el servidor", causa)

    class CredencialesInvalidas : ErrorApp("Usuario o clave incorrectos")
    class DatosNoCoinciden : ErrorApp("Los datos no coinciden con ningún usuario")
    class ClaveActualIncorrecta : ErrorApp("La clave actual no es correcta")
    class UsuarioExistente : ErrorApp("Ese usuario ya existe")
    class ErrorServidor(val codigo: Int) : ErrorApp("Error del servidor ($codigo)")
    class Desconocido(causa: Throwable? = null) : ErrorApp("Ocurrió un error inesperado", causa)
}

/**
 * Traduce lo que lanza Retrofit al ErrorApp que corresponde en el auth-service:
 * 401 credenciales, 403 clave actual, 404 datos que no coinciden, 409 usuario repetido.
 */
fun Throwable.comoErrorAuth(): ErrorApp = when (this) {
    is ErrorApp -> this
    is HttpException -> when (code()) {
        401 -> ErrorApp.CredencialesInvalidas()
        403 -> ErrorApp.ClaveActualIncorrecta()
        404 -> ErrorApp.DatosNoCoinciden()
        409 -> ErrorApp.UsuarioExistente()
        else -> ErrorApp.ErrorServidor(code())
    }
    is IOException -> ErrorApp.SinConexion(this)
    else -> ErrorApp.Desconocido(this)
}
