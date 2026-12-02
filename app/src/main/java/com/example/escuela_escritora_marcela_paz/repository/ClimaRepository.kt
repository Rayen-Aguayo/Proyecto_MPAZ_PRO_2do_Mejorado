package com.example.escuela_escritora_marcela_paz.repository

import com.example.escuela_escritora_marcela_paz.data.remote.ApiClient
import com.example.escuela_escritora_marcela_paz.data.remote.ClimaApi
import com.example.escuela_escritora_marcela_paz.util.Clima
import com.example.escuela_escritora_marcela_paz.util.DescripcionClima
import com.example.escuela_escritora_marcela_paz.util.mensajeRed

/** Estado de la tarjeta del clima en la pantalla del estudiante. */
sealed interface EstadoClima {
    data object Cargando : EstadoClima
    data class Listo(val clima: Clima) : EstadoClima
    data class Error(val mensaje: String) : EstadoClima
}

/** Consume la API externa del clima (Open-Meteo) y la deja lista para la interfaz. */
class ClimaRepository(private val api: ClimaApi = ApiClient.climaApi) {

    suspend fun actual(): EstadoClima = try {
        val c = api.climaActual().current
        EstadoClima.Listo(DescripcionClima.armar(c.temperatura, c.codigo, c.viento))
    } catch (e: Exception) {
        EstadoClima.Error(e.mensajeRed())
    }
}
