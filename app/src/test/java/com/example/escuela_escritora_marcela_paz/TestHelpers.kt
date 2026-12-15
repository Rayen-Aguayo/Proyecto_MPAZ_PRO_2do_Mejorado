package com.example.escuela_escritora_marcela_paz

import com.example.escuela_escritora_marcela_paz.entity.Asignacion
import com.example.escuela_escritora_marcela_paz.entity.Unidad
import com.example.escuela_escritora_marcela_paz.util.EstadoUnidad
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response

/** Utilidades compartidas por las pruebas unitarias. */
fun httpError(codigo: Int) = HttpException(
    Response.error<Any>(codigo, "".toResponseBody("application/json".toMediaType()))
)

const val DIA_MS = 86_400_000L

fun unidadDePrueba(estado: EstadoUnidad = EstadoUnidad.AUTORIZADA, id: Int = 1) = Unidad(
    id = id, asignatura = "Matemática", titulo = "Sumas hasta 100", codigoOA = "OA 3",
    objetivo = "Sumar números hasta 100", explicacion = "Explicación de la unidad",
    ejemplo = "2 + 2 = 4", estado = estado.name, creadorId = 10, creadaEn = 1000L
)

fun asignacionDePrueba(
    id: Int = 1,
    unidadId: Int = 1,
    inicio: Long,
    fin: Long,
    maxIntentos: Int = 2,
    verRespuestas: Boolean = true
) = Asignacion(
    id = id, unidadId = unidadId, docenteId = 5, curso = "2° Básico A",
    fechaInicio = inicio, fechaFin = fin, maxIntentos = maxIntentos,
    permitirVerRespuestas = verRespuestas, creadaEn = 1000L
)
