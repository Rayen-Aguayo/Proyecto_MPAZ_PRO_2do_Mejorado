package com.example.escuela_escritora_marcela_paz.data.remote

import com.example.escuela_escritora_marcela_paz.entity.Pregunta
import com.example.escuela_escritora_marcela_paz.entity.Unidad
import retrofit2.Response
import retrofit2.http.*

/** Respuesta de GET /unidades y GET /unidades/{id} */
data class UnidadRemoteDto(
    val id: Long,
    val asignatura: String,
    val titulo: String,
    val codigoOA: String,
    val objetivo: String,
    val explicacion: String,
    val ejemplo: String,
    val instrucciones: String? = "",
    val imagenUri: String? = null,
    val estado: String,
    val creadorId: Long,
    val creadaEn: Long,
    val totalDesafios: Long = 0,
    val totalPrueba: Long = 0
)

/** Cuerpo para POST /unidades y PUT /unidades/{id} */
data class UnidadRemoteRequest(
    val asignatura: String,
    val titulo: String,
    val codigoOA: String,
    val objetivo: String,
    val explicacion: String,
    val ejemplo: String,
    val instrucciones: String? = null,
    val imagenUri: String? = null
)

/** Cuerpo para PATCH /unidades/{id}/estado */
data class EstadoRemoteRequest(
    val estado: String
)

/** Respuesta de GET /unidades/{id}/preguntas */
data class PreguntaRemoteDto(
    val id: Long,
    val unidadId: Long,
    val texto: String,
    val alternativas: List<String>,
    val correcta: Int? = null,
    val esPruebaFinal: Boolean,
    val orden: Int
)

/** Cuerpo para POST /unidades/{id}/preguntas y PUT /unidades/{id}/preguntas/{preguntaId} */
data class PreguntaRemoteRequest(
    val texto: String,
    val alternativas: List<String>,
    val correcta: Int,
    val esPruebaFinal: Boolean
)

/** Mapper de DTO remoto a Entidad Room */
fun UnidadRemoteDto.toEntity(): Unidad = Unidad(
    id = this.id.toInt(),
    asignatura = this.asignatura,
    titulo = this.titulo,
    codigoOA = this.codigoOA,
    objetivo = this.objetivo,
    explicacion = this.explicacion,
    ejemplo = this.ejemplo,
    instrucciones = this.instrucciones ?: "",
    imagenUri = this.imagenUri,
    estado = this.estado,
    creadorId = this.creadorId.toInt(),
    creadaEn = this.creadaEn
)

/** Mapper de Entidad Room a Request remoto */
fun Unidad.toRemoteRequest(): UnidadRemoteRequest = UnidadRemoteRequest(
    asignatura = this.asignatura,
    titulo = this.titulo,
    codigoOA = this.codigoOA,
    objetivo = this.objetivo,
    explicacion = this.explicacion,
    ejemplo = this.ejemplo,
    instrucciones = this.instrucciones.ifBlank { null },
    imagenUri = this.imagenUri
)

/** Mapper de DTO remoto de Pregunta a Entidad Room */
fun PreguntaRemoteDto.toEntity(): Pregunta = Pregunta(
    id = this.id.toInt(),
    unidadId = this.unidadId.toInt(),
    texto = this.texto,
    alternativaA = this.alternativas.getOrElse(0) { "" },
    alternativaB = this.alternativas.getOrElse(1) { "" },
    alternativaC = this.alternativas.getOrElse(2) { "" },
    alternativaD = this.alternativas.getOrElse(3) { "" },
    correcta = this.correcta ?: 0,
    esPruebaFinal = this.esPruebaFinal,
    orden = this.orden
)

/** Endpoints de unidad-service a través del api-gateway (puerto 9090) */
interface UnidadApi {

    @GET("unidades")
    suspend fun listarUnidades(
        @Header("Authorization") bearerToken: String,
        @Query("estado") estado: String? = null
    ): List<UnidadRemoteDto>

    @GET("unidades/{id}")
    suspend fun obtenerUnidad(
        @Header("Authorization") bearerToken: String,
        @Path("id") id: Long
    ): UnidadRemoteDto

    @POST("unidades")
    suspend fun crearUnidad(
        @Header("Authorization") bearerToken: String,
        @Body request: UnidadRemoteRequest
    ): UnidadRemoteDto

    @PUT("unidades/{id}")
    suspend fun editarUnidad(
        @Header("Authorization") bearerToken: String,
        @Path("id") id: Long,
        @Body request: UnidadRemoteRequest
    ): UnidadRemoteDto

    @PATCH("unidades/{id}/estado")
    suspend fun cambiarEstado(
        @Header("Authorization") bearerToken: String,
        @Path("id") id: Long,
        @Body request: EstadoRemoteRequest
    ): UnidadRemoteDto

    @DELETE("unidades/{id}")
    suspend fun eliminarUnidad(
        @Header("Authorization") bearerToken: String,
        @Path("id") id: Long
    ): Response<Unit>

    @GET("unidades/{id}/preguntas")
    suspend fun listarPreguntas(
        @Header("Authorization") bearerToken: String,
        @Path("id") unidadId: Long,
        @Query("tipo") tipo: String? = null
    ): List<PreguntaRemoteDto>

    @POST("unidades/{id}/preguntas")
    suspend fun crearPregunta(
        @Header("Authorization") bearerToken: String,
        @Path("id") unidadId: Long,
        @Body request: PreguntaRemoteRequest
    ): PreguntaRemoteDto

    @DELETE("unidades/{id}/preguntas/{preguntaId}")
    suspend fun eliminarPregunta(
        @Header("Authorization") bearerToken: String,
        @Path("id") unidadId: Long,
        @Path("preguntaId") preguntaId: Long
    ): Response<Unit>
}
