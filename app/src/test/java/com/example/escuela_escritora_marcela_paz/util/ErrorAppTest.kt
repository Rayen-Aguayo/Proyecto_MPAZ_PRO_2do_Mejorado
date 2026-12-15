package com.example.escuela_escritora_marcela_paz.util

import java.io.IOException
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class ErrorAppTest {

    private fun http(codigo: Int) = HttpException(
        Response.error<Any>(codigo, "".toResponseBody("application/json".toMediaType()))
    )

    @Test
    fun cadaCodigoHttpTieneSuErrorEspecifico() {
        assertTrue(http(401).comoErrorAuth() is ErrorApp.CredencialesInvalidas)
        assertTrue(http(403).comoErrorAuth() is ErrorApp.ClaveActualIncorrecta)
        assertTrue(http(404).comoErrorAuth() is ErrorApp.DatosNoCoinciden)
        assertTrue(http(409).comoErrorAuth() is ErrorApp.UsuarioExistente)
    }

    @Test
    fun otrosCodigosConservanElNumero() {
        val error = http(503).comoErrorAuth()
        assertTrue(error is ErrorApp.ErrorServidor)
        assertEquals(503, (error as ErrorApp.ErrorServidor).codigo)
        assertEquals("Error del servidor (503)", error.message)
    }

    @Test
    fun laFaltaDeRedEsSinConexion() {
        val causa = IOException("sin red")
        val error = causa.comoErrorAuth()
        assertTrue(error is ErrorApp.SinConexion)
        assertSame(causa, error.cause)
    }

    @Test
    fun cualquierOtraExcepcionEsDesconocida() {
        assertTrue(IllegalStateException("x").comoErrorAuth() is ErrorApp.Desconocido)
    }

    @Test
    fun unErrorAppSeDevuelveTalCual() {
        val original = ErrorApp.UsuarioExistente()
        assertSame(original, original.comoErrorAuth())
    }
}
