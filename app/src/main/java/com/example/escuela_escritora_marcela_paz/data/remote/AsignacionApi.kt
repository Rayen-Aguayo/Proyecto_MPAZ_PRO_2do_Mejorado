package com.example.escuela_escritora_marcela_paz.data.remote

import com.example.escuela_escritora_marcela_paz.entity.Asignacion
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path

/** Resumen de la unidad que viene dentro de una asignación. */
data class UnidadResumenRemoto(
    val id: Long,
    val asignatura: String? = null,
    val titulo: String? = null,
    val codigoOA: String? = null,
    val objetivo: String? = null,
    val estado: String? = null
)

/** Respuesta de POST /asignaciones, GET /asignaciones/docente y GET /asignaciones/mias */
data class AsignacionRemoteDto(
    val id: Long,
    val unidadId: Long,
    val docenteId: Long,
    val curso: String,
    val fechaInicio: Long,
    val fechaFin: Long,
    val maxIntentos: Int,
    val notificarCurso: Boolean? = true,
    val permitirVerRespuestas: Boolean? = true,
    val vigente: Boolean = true,
    val unidad: UnidadResumenRemoto? = null
)

/** Cuerpo de POST /asignaciones */
data class AsignacionRemoteRequest(
    val unidadId: Long,
    val curso: String,
    val fechaInicio: Long,
    val fechaFin: Long,
    val maxIntentos: Int,
    val notificarCurso: Boolean,
    val permitirVerRespuestas: Boolean
)

fun AsignacionRemoteDto.toEntity(): Asignacion = Asignacion(
    id = id.toInt(),
    unidadId = unidadId.toInt(),
    docenteId = docenteId.toInt(),
    curso = curso,
    fechaInicio = fechaInicio,
    fechaFin = fechaFin,
    maxIntentos = maxIntentos,
    notificarCurso = notificarCurso ?: true,
    permitirVerRespuestas = permitirVerRespuestas ?: true
)

/** Endpoints de asignacion-service a través del api-gateway. */
interface AsignacionApi {

    @POST("asignaciones")
    suspend fun crear(
        @Header("Authorization") bearer: String,
        @Body request: AsignacionRemoteRequest
    ): AsignacionRemoteDto

    @GET("asignaciones/docente")
    suspend fun delDocente(@Header("Authorization") bearer: String): List<AsignacionRemoteDto>

    @GET("asignaciones/mias")
    suspend fun mias(@Header("Authorization") bearer: String): List<AsignacionRemoteDto>

    @DELETE("asignaciones/{id}")
    suspend fun eliminar(
        @Header("Authorization") bearer: String,
        @Path("id") id: Long
    ): Response<Unit>
}
