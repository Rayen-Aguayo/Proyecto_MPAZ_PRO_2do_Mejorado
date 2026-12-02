package com.example.escuela_escritora_marcela_paz.util

import java.io.IOException
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class ErroresRedTest {

    private fun http(codigo: Int) = HttpException(Response.error<Any>(codigo, "".toResponseBody()))

    @Test
    fun sinConexionExplicaQueFaltaElBackend() {
        assertTrue(IOException("timeout").mensajeRed().contains("Sin conexión"))
    }

    @Test
    fun error401PideIniciarSesionDeNuevo() {
        assertTrue(http(401).mensajeRed().contains("sesión"))
    }

    @Test
    fun error403InformaFaltaDePermiso() {
        assertTrue(http(403).mensajeRed().contains("permiso"))
    }

    @Test
    fun error409InformaRegistroDuplicado() {
        assertTrue(http(409).mensajeRed().contains("Ya existe"))
    }

    @Test
    fun errores5xxSeAgrupan() {
        assertEquals(http(500).mensajeRed(), http(503).mensajeRed())
    }

    @Test
    fun codigoDesconocidoIncluyeElNumero() {
        assertTrue(http(418).mensajeRed().contains("418"))
    }
}
