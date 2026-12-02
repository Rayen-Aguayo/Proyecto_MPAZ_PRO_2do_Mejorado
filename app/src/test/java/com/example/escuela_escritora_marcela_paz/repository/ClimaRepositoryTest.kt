package com.example.escuela_escritora_marcela_paz.repository

import com.example.escuela_escritora_marcela_paz.data.remote.ClimaActualRemoto
import com.example.escuela_escritora_marcela_paz.data.remote.ClimaApi
import com.example.escuela_escritora_marcela_paz.data.remote.ClimaRemoto
import java.io.IOException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ClimaRepositoryTest {

    private class ApiFalsa(private val respuesta: () -> ClimaRemoto) : ClimaApi {
        override suspend fun climaActual(
            latitud: Double, longitud: Double, campos: String, zona: String
        ): ClimaRemoto = respuesta()
    }

    @Test
    fun traduceLaRespuestaAUnClimaParaLaInterfaz() = runTest {
        val repo = ClimaRepository(ApiFalsa { ClimaRemoto(ClimaActualRemoto(21.4, 0, 5.0)) })
        val estado = repo.actual()
        assertTrue(estado is EstadoClima.Listo)
        val clima = (estado as EstadoClima.Listo).clima
        assertEquals(21, clima.temperatura)
        assertEquals("Despejado", clima.descripcion)
    }

    @Test
    fun sinInternetDevuelveUnMensajeDeError() = runTest {
        val repo = ClimaRepository(ApiFalsa { throw IOException("sin red") })
        val estado = repo.actual()
        assertTrue(estado is EstadoClima.Error)
        assertTrue((estado as EstadoClima.Error).mensaje.contains("Sin conexión"))
    }
}
