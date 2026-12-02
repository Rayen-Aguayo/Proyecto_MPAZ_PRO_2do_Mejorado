package com.example.escuela_escritora_marcela_paz.data.remote

import com.example.escuela_escritora_marcela_paz.BuildConfig
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object ApiConfig {
    /**
     * Dirección del api-gateway (puerto 9090). Sale de BuildConfig.GATEWAY_URL, que se define
     * en app/build.gradle.kts y se puede cambiar sin tocar el código:
     *   - Emulador de Android Studio (por defecto): http://10.0.2.2:9090/
     *   - Celular físico: agregar en gradle.properties  gatewayUrl=http://192.168.1.50:9090/
     */
    val BASE_URL: String = BuildConfig.GATEWAY_URL

    /** API externa pública y sin clave (Open-Meteo): clima actual de San Bernardo, Chile. */
    const val CLIMA_URL = "https://api.open-meteo.com/"
}

object ApiClient {

    private val http: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    private val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(ApiConfig.BASE_URL)
            .client(http)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    private val retrofitClima: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(ApiConfig.CLIMA_URL)
            .client(http)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    // Microservicios (siempre a través del api-gateway)
    val authApi: AuthApi by lazy { retrofit.create(AuthApi::class.java) }
    val unidadApi: UnidadApi by lazy { retrofit.create(UnidadApi::class.java) }
    val asignacionApi: AsignacionApi by lazy { retrofit.create(AsignacionApi::class.java) }
    val evaluacionApi: EvaluacionApi by lazy { retrofit.create(EvaluacionApi::class.java) }

    // API externa
    val climaApi: ClimaApi by lazy { retrofitClima.create(ClimaApi::class.java) }
}
