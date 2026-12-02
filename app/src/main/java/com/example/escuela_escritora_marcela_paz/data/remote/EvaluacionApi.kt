package com.example.escuela_escritora_marcela_paz.data.remote

import com.example.escuela_escritora_marcela_paz.entity.IntentoPrueba
import com.example.escuela_escritora_marcela_paz.entity.Observacion
import com.example.escuela_escritora_marcela_paz.entity.RespuestaPrueba
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

// ---------- Desafíos ----------
data class ResolverRemoteRequest(val elegida: Int)

data class ResultadoDesafioRemoto(
    val correcta: Boolean,
    val siguienteDesafioId: Long? = null,
    val desafiosCompletos: Boolean = false
)

// ---------- Prueba final ----------
data class RespuestaItemRemoto(val preguntaId: Long, val elegida: Int?)

data class IntentoRemoteRequest(val respuestas: List<RespuestaItemRemoto>)

data class DetalleRespuestaRemoto(
    val preguntaId: Long,
    val elegida: Int? = null,
    val correcta: Boolean,
    val respuestaCorrecta: Int? = null
)

/** "detalle" solo llega si la asignación permite ver respuestas. */
data class IntentoRemoteDto(
    val id: Long,
    val asignacionId: Long,
    val estudianteId: Long,
    val aciertos: Int,
    val total: Int,
    val nota: Double,
    val fecha: Long,
    val intentosUsados: Int? = null,
    val intentosRestantes: Int? = null,
    val detalle: List<DetalleRespuestaRemoto>? = null
)

data class MisIntentosRemoto(
    val intentosUsados: Int,
    val maxIntentos: Int,
    val intentosRestantes: Int,
    val mejorNota: Double,
    val intentos: List<IntentoRemoteDto> = emptyList()
)

// ---------- Observaciones ----------
data class ObservacionRemoteRequest(val estudianteId: Long, val unidadId: Long, val texto: String)

data class ObservacionRemoteDto(
    val id: Long,
    val estudianteId: Long,
    val unidadId: Long,
    val docenteId: Long,
    val texto: String,
    val fecha: Long
)

// ---------- Mapeadores a entidades de Room ----------
fun IntentoRemoteDto.toEntity(): IntentoPrueba = IntentoPrueba(
    id = id.toInt(),
    asignacionId = asignacionId.toInt(),
    estudianteId = estudianteId.toInt(),
    aciertos = aciertos,
    total = total,
    nota = nota,
    fecha = fecha
)

fun IntentoRemoteDto.respuestas(): List<RespuestaPrueba> = detalle.orEmpty().map {
    RespuestaPrueba(
        intentoId = id.toInt(),
        preguntaId = it.preguntaId.toInt(),
        elegida = it.elegida ?: -1,
        correcta = it.correcta,
        respuestaCorrecta = it.respuestaCorrecta
    )
}

fun ObservacionRemoteDto.toEntity(): Observacion = Observacion(
    id = id.toInt(),
    estudianteId = estudianteId.toInt(),
    unidadId = unidadId.toInt(),
    docenteId = docenteId.toInt(),
    texto = texto,
    fecha = fecha
)

/** Endpoints de evaluacion-service a través del api-gateway. */
interface EvaluacionApi {

    @POST("desafios/{preguntaId}/resolver")
    suspend fun resolverDesafio(
        @Header("Authorization") bearer: String,
        @Path("preguntaId") preguntaId: Long,
        @Body request: ResolverRemoteRequest
    ): ResultadoDesafioRemoto

    @GET("desafios/unidad/{unidadId}/avance")
    suspend fun avanceDesafios(
        @Header("Authorization") bearer: String,
        @Path("unidadId") unidadId: Long
    ): List<Long>

    @POST("pruebas/{asignacionId}/intentos")
    suspend fun rendir(
        @Header("Authorization") bearer: String,
        @Path("asignacionId") asignacionId: Long,
        @Body request: IntentoRemoteRequest
    ): IntentoRemoteDto

    @GET("pruebas/{asignacionId}/mis-intentos")
    suspend fun misIntentos(
        @Header("Authorization") bearer: String,
        @Path("asignacionId") asignacionId: Long
    ): MisIntentosRemoto

    @GET("informes/estudiante/{estudianteId}/unidad/{unidadId}")
    suspend fun informeEstudiante(
        @Header("Authorization") bearer: String,
        @Path("estudianteId") estudianteId: Long,
        @Path("unidadId") unidadId: Long
    ): List<IntentoRemoteDto>

    @POST("observaciones")
    suspend fun crearObservacion(
        @Header("Authorization") bearer: String,
        @Body request: ObservacionRemoteRequest
    ): ObservacionRemoteDto

    @GET("observaciones")
    suspend fun observaciones(
        @Header("Authorization") bearer: String,
        @Query("estudianteId") estudianteId: Long?,
        @Query("unidadId") unidadId: Long?
    ): List<ObservacionRemoteDto>
}
