package com.example.escuela_escritora_marcela_paz.data.remote

import com.google.gson.annotations.SerializedName
import retrofit2.http.GET
import retrofit2.http.Query

/** Bloque "current" de la respuesta de Open-Meteo. */
data class ClimaActualRemoto(
    @SerializedName("temperature_2m") val temperatura: Double,
    @SerializedName("weather_code") val codigo: Int,
    @SerializedName("wind_speed_10m") val viento: Double? = null
)

data class ClimaRemoto(val current: ClimaActualRemoto)

/**
 * API externa (https://open-meteo.com): gratis y sin clave.
 * Por defecto consulta San Bernardo, donde está la escuela.
 */
interface ClimaApi {

    @GET("v1/forecast")
    suspend fun climaActual(
        @Query("latitude") latitud: Double = -33.59,
        @Query("longitude") longitud: Double = -70.70,
        @Query("current") campos: String = "temperature_2m,weather_code,wind_speed_10m",
        @Query("timezone") zona: String = "America/Santiago"
    ): ClimaRemoto
}
