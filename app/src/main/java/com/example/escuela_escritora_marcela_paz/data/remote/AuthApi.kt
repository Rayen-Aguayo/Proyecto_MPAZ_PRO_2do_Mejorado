package com.example.escuela_escritora_marcela_paz.data.remote

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Query

data class LoginRequest(val username: String, val password: String)

data class RegistroRequest(
    val nombre: String,
    val username: String,
    val password: String,
    val role: String,
    val curso: String? = null
)

data class RecuperarRequest(val username: String, val nombre: String, val nuevaClave: String)

data class PerfilRequest(
    val nombre: String,
    val claveActual: String? = null,
    val claveNueva: String? = null
)

/** Respuesta de POST /auth/login */
data class LoginResponse(
    val token: String,
    val id: Long,
    val nombre: String,
    val username: String,
    val role: String,
    val curso: String? = null
)

/** Respuesta de POST /auth/register */
data class UsuarioResponse(
    val id: Long,
    val nombre: String,
    val username: String,
    val role: String,
    val curso: String? = null
)

/** Endpoints del auth-service, siempre a través del api-gateway (puerto 9090). */
interface AuthApi {

    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): LoginResponse

    @POST("auth/register")
    suspend fun registrar(@Body request: RegistroRequest): UsuarioResponse

    /** Pública: restablece la clave si usuario y nombre coinciden (204 sin cuerpo). */
    @POST("auth/recuperar")
    suspend fun recuperar(@Body request: RecuperarRequest)

    /** Cualquier rol autenticado: modifica su propio nombre y, opcionalmente, su clave. */
    @PUT("auth/perfil")
    suspend fun actualizarPerfil(
        @Header("Authorization") bearer: String,
        @Body request: PerfilRequest
    ): UsuarioResponse

    /** Solo DOCENTE y UTP: estudiantes registrados, opcionalmente de un curso. */
    @GET("auth/estudiantes")
    suspend fun estudiantes(
        @Header("Authorization") bearer: String,
        @Query("curso") curso: String? = null
    ): List<UsuarioResponse>
}
