package com.example.escuela_escritora_marcela_paz.repository

import com.example.escuela_escritora_marcela_paz.data.local.AppDatabase
import com.example.escuela_escritora_marcela_paz.data.remote.ApiClient
import com.example.escuela_escritora_marcela_paz.data.remote.AsignacionApi
import com.example.escuela_escritora_marcela_paz.data.remote.AsignacionRemoteRequest
import com.example.escuela_escritora_marcela_paz.data.remote.AuthApi
import com.example.escuela_escritora_marcela_paz.data.remote.EvaluacionApi
import com.example.escuela_escritora_marcela_paz.data.remote.IntentoRemoteRequest
import com.example.escuela_escritora_marcela_paz.data.remote.ObservacionRemoteRequest
import com.example.escuela_escritora_marcela_paz.data.remote.ResolverRemoteRequest
import com.example.escuela_escritora_marcela_paz.data.remote.RespuestaItemRemoto
import com.example.escuela_escritora_marcela_paz.data.remote.respuestas
import com.example.escuela_escritora_marcela_paz.data.remote.toEntity
import com.example.escuela_escritora_marcela_paz.entity.Asignacion
import com.example.escuela_escritora_marcela_paz.entity.AsignacionConUnidad
import com.example.escuela_escritora_marcela_paz.entity.AvanceDesafio
import com.example.escuela_escritora_marcela_paz.entity.AvanceEstudiante
import com.example.escuela_escritora_marcela_paz.entity.ConteoPrueba
import com.example.escuela_escritora_marcela_paz.entity.IntentoPrueba
import com.example.escuela_escritora_marcela_paz.entity.Observacion
import com.example.escuela_escritora_marcela_paz.entity.Pregunta
import com.example.escuela_escritora_marcela_paz.entity.RespuestaPrueba
import com.example.escuela_escritora_marcela_paz.entity.ResumenOA
import com.example.escuela_escritora_marcela_paz.entity.Usuario
import com.example.escuela_escritora_marcela_paz.session.SesionDataStore
import com.example.escuela_escritora_marcela_paz.util.Calificacion
import com.example.escuela_escritora_marcela_paz.util.EstadoUnidad
import com.example.escuela_escritora_marcela_paz.util.Fechas
import com.example.escuela_escritora_marcela_paz.util.Validadores
import com.example.escuela_escritora_marcela_paz.util.mensajeRed
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

sealed class ResultadoPrueba {
    object NoDisponible : ResultadoPrueba()
    object SinIntentos : ResultadoPrueba()
    /** El servidor rechazó la entrega o no hubo conexión; el mensaje se puede mostrar tal cual. */
    data class Error(val mensaje: String) : ResultadoPrueba()
    data class Terminada(
        val intentoId: Int,
        val aciertos: Int,
        val total: Int,
        val nota: Double,
        val intentosRestantes: Int
    ) : ResultadoPrueba()
}

/** Una pregunta de la prueba junto a lo que respondió el estudiante. */
data class ItemRevision(val pregunta: Pregunta, val elegida: Int, val correcta: Boolean)

/**
 * Asignaciones, pruebas, avance de desafíos, informes y observaciones.
 *
 * Con sesión iniciada en el servidor (hay token JWT) los datos viajan a asignacion-service y
 * evaluacion-service a través del api-gateway, y Room queda como caché para que las pantallas
 * (que observan Flows) se actualicen solas. Sin token (cuentas de prueba sin conexión) todo
 * funciona solo en Room, como antes.
 */
class AprendizajeRepository(
    db: AppDatabase,
    private val sesion: SesionDataStore? = null,
    private val asignacionApi: AsignacionApi = ApiClient.asignacionApi,
    private val evaluacionApi: EvaluacionApi = ApiClient.evaluacionApi,
    private val authApi: AuthApi = ApiClient.authApi
) {

    private val unidadDao = db.unidadDao()
    private val preguntaDao = db.preguntaDao()
    private val asignacionDao = db.asignacionDao()
    private val intentoDao = db.intentoPruebaDao()
    private val observacionDao = db.observacionDao()
    private val usuarioDao = db.usuarioDao()

    private suspend fun bearer(): String? {
        val token = sesion?.token?.first()
        return if (!token.isNullOrBlank()) "Bearer $token" else null
    }

    // ================= Docente =================

    fun asignacionesDocente(docenteId: Int): Flow<List<AsignacionConUnidad>> =
        asignacionDao.observarDeDocente(docenteId)

    /** Devuelve null si se asignó, o el motivo del error. */
    suspend fun asignar(
        unidadId: Int,
        docenteId: Int,
        curso: String,
        inicio: Long,
        fin: Long,
        maxIntentos: Int,
        notificar: Boolean,
        permitirVerRespuestas: Boolean
    ): String? {
        val unidad = unidadDao.buscarPorId(unidadId) ?: return "La unidad ya no existe."
        if (unidad.estadoUnidad() != EstadoUnidad.AUTORIZADA) {
            return "Solo se pueden asignar unidades autorizadas por UTP."
        }
        if (asignacionDao.existe(unidadId, curso) > 0) {
            return "Esta unidad ya está asignada a $curso."
        }

        val bearer = bearer()
        if (bearer == null) {
            asignacionDao.insertar(
                Asignacion(
                    unidadId = unidadId,
                    docenteId = docenteId,
                    curso = curso,
                    fechaInicio = inicio,
                    fechaFin = fin,
                    maxIntentos = maxIntentos,
                    notificarCurso = notificar,
                    permitirVerRespuestas = permitirVerRespuestas
                )
            )
            return null
        }

        return try {
            val creada = asignacionApi.crear(
                bearer,
                AsignacionRemoteRequest(
                    unidadId = unidadId.toLong(),
                    curso = curso,
                    fechaInicio = inicio,
                    fechaFin = fin,
                    maxIntentos = maxIntentos,
                    notificarCurso = notificar,
                    permitirVerRespuestas = permitirVerRespuestas
                )
            )
            guardarAsignaciones(listOf(creada.toEntity()))
            null
        } catch (e: Exception) {
            e.mensajeRed()
        }
    }

    /** Descarga las asignaciones del usuario (docente o estudiante) y las guarda en Room. */
    suspend fun sincronizarAsignaciones(esDocente: Boolean): String? {
        val bearer = bearer() ?: return "Sesión sin token JWT. Inicia sesión nuevamente."
        return try {
            val remotas = if (esDocente) asignacionApi.delDocente(bearer) else asignacionApi.mias(bearer)
            // Solo las que tienen su unidad en Room (la unidad ya se sincronizó antes).
            val validas = remotas
                .filter { unidadDao.buscarPorId(it.unidadId.toInt()) != null }
                .map { it.toEntity() }
            guardarAsignaciones(validas)
            null
        } catch (e: Exception) {
            e.mensajeRed()
        }
    }

    private suspend fun guardarAsignaciones(lista: List<Asignacion>) {
        lista.forEach { asignacionDao.borrarDuplicada(it.unidadId, it.curso, it.id) }
        asignacionDao.guardarTodas(lista)
    }

    /**
     * Docente: baja los estudiantes de cada curso y los intentos de cada uno (informes de
     * evaluacion-service) para que el monitoreo y el rendimiento por OA muestren datos reales.
     */
    suspend fun sincronizarInformes(docenteId: Int): String? {
        val bearer = bearer() ?: return "Sesión sin token JWT. Inicia sesión nuevamente."
        var error: String? = null
        for (a in asignacionDao.delDocente(docenteId)) {
            try {
                val estudiantes = authApi.estudiantes(bearer, a.curso)
                estudiantes.forEach {
                    usuarioDao.guardar(
                        Usuario(
                            id = it.id.toInt(),
                            nombre = it.nombre,
                            username = it.username,
                            sal = "",
                            claveHash = "",
                            rol = it.role,
                            curso = it.curso
                        )
                    )
                }
                for (est in estudiantes) {
                    try {
                        evaluacionApi.informeEstudiante(bearer, est.id, a.unidadId.toLong())
                            .filter { it.asignacionId == a.id.toLong() }
                            .forEach { intentoDao.guardarDelServidor(it.toEntity(), it.respuestas()) }
                    } catch (e: Exception) {
                        error = e.mensajeRed()
                    }
                }
            } catch (e: Exception) {
                error = e.mensajeRed()
            }
        }
        return error
    }

    fun avanceCurso(asignacionId: Int, curso: String): Flow<List<AvanceEstudiante>> =
        intentoDao.observarAvanceCurso(asignacionId, curso)

    fun resumenPorOA(docenteId: Int, curso: String?): Flow<List<ResumenOA>> =
        intentoDao.observarResumenPorOA(docenteId, curso)

    fun intentos(asignacionId: Int, estudianteId: Int): Flow<List<IntentoPrueba>> =
        intentoDao.observarIntentos(asignacionId, estudianteId)

    fun observaciones(estudianteId: Int, unidadId: Int): Flow<List<Observacion>> =
        observacionDao.observarDe(estudianteId, unidadId)

    /** Baja las observaciones de un estudiante en una unidad. */
    suspend fun sincronizarObservaciones(estudianteId: Int, unidadId: Int): String? {
        val bearer = bearer() ?: return null
        return try {
            val remotas = evaluacionApi.observaciones(bearer, estudianteId.toLong(), unidadId.toLong())
            observacionDao.guardarTodas(remotas.map { it.toEntity() })
            null
        } catch (e: Exception) {
            e.mensajeRed()
        }
    }

    suspend fun agregarObservacion(
        docenteId: Int,
        estudianteId: Int,
        unidadId: Int,
        texto: String
    ): String? {
        Validadores.observacion(texto)?.let { return it }
        val bearer = bearer()
        if (bearer == null) {
            observacionDao.insertar(
                Observacion(
                    estudianteId = estudianteId,
                    unidadId = unidadId,
                    docenteId = docenteId,
                    texto = texto.trim()
                )
            )
            return null
        }
        return try {
            val creada = evaluacionApi.crearObservacion(
                bearer,
                ObservacionRemoteRequest(estudianteId.toLong(), unidadId.toLong(), texto.trim())
            )
            observacionDao.guardarTodas(listOf(creada.toEntity()))
            null
        } catch (e: Exception) {
            e.mensajeRed()
        }
    }

    /** Respuestas de un intento, pregunta por pregunta (correctas e incorrectas). */
    suspend fun revision(unidadId: Int, intentoId: Int): List<ItemRevision> {
        val respuestas = intentoDao.respuestasDe(intentoId)
        val porId = preguntaDao.pruebaFinalDe(unidadId).associateBy { it.id }
        return respuestas.mapNotNull { r ->
            porId[r.preguntaId]?.let { p ->
                // El servidor no entrega la correcta al estudiante hasta que rinde: se usa la del detalle.
                ItemRevision(p.copy(correcta = r.respuestaCorrecta ?: p.correcta), r.elegida, r.correcta)
            }
        }
    }

    // ================= Estudiante =================

    fun vigentesDeCurso(curso: String): Flow<List<AsignacionConUnidad>> =
        asignacionDao.observarVigentesDeCurso(curso, Fechas.inicioHoyUtc())

    fun conteos(estudianteId: Int): Flow<List<ConteoPrueba>> =
        intentoDao.observarConteos(estudianteId)

    fun avance(estudianteId: Int, unidadId: Int): Flow<List<AvanceDesafio>> =
        preguntaDao.observarAvance(estudianteId, unidadId)

    /** Estudiante: baja sus intentos y los desafíos completados de cada asignación de su curso. */
    suspend fun sincronizarProgreso(estudianteId: Int, curso: String): String? {
        val bearer = bearer() ?: return null
        var error: String? = null
        for (a in asignacionDao.delCurso(curso)) {
            try {
                evaluacionApi.misIntentos(bearer, a.id.toLong()).intentos
                    .forEach { intentoDao.guardarDelServidor(it.toEntity(), it.respuestas()) }
                evaluacionApi.avanceDesafios(bearer, a.unidadId.toLong())
                    .forEach { preguntaDao.registrarAvance(AvanceDesafio(estudianteId, it.toInt(), a.unidadId)) }
            } catch (e: Exception) {
                error = e.mensajeRed()
            }
        }
        return error
    }

    suspend fun marcarDesafio(estudianteId: Int, pregunta: Pregunta) {
        preguntaDao.registrarAvance(
            AvanceDesafio(
                estudianteId = estudianteId,
                preguntaId = pregunta.id,
                unidadId = pregunta.unidadId
            )
        )
    }

    /**
     * Corrige un desafío. Con servidor, lo corrige evaluacion-service (el estudiante no recibe
     * la respuesta correcta). Devuelve success(true/false) o failure si no hubo conexión.
     */
    suspend fun resolverDesafio(estudianteId: Int, pregunta: Pregunta, elegida: Int): Result<Boolean> {
        val bearer = bearer()
        if (bearer == null) {
            val ok = elegida == pregunta.correcta
            if (ok) marcarDesafio(estudianteId, pregunta)
            return Result.success(ok)
        }
        return try {
            val r = evaluacionApi.resolverDesafio(bearer, pregunta.id.toLong(), ResolverRemoteRequest(elegida))
            if (r.correcta) marcarDesafio(estudianteId, pregunta)
            Result.success(r.correcta)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /** Entrega la prueba final: la corrige el servidor y el resultado queda guardado en Room. */
    suspend fun rendirPrueba(
        asignacion: Asignacion,
        estudianteId: Int,
        respuestas: Map<Int, Int>
    ): ResultadoPrueba {
        if (!Fechas.estaEnRango(asignacion.fechaInicio, asignacion.fechaFin)) {
            return ResultadoPrueba.NoDisponible
        }
        val unidad = unidadDao.buscarPorId(asignacion.unidadId)
        if (unidad == null || unidad.estadoUnidad() != EstadoUnidad.AUTORIZADA) {
            return ResultadoPrueba.NoDisponible
        }
        val usados = intentoDao.contar(asignacion.id, estudianteId)
        if (usados >= asignacion.maxIntentos) return ResultadoPrueba.SinIntentos

        val preguntas = preguntaDao.pruebaFinalDe(asignacion.unidadId)
        if (preguntas.isEmpty()) return ResultadoPrueba.NoDisponible

        val bearer = bearer() ?: return rendirLocal(asignacion, estudianteId, respuestas, preguntas, usados)

        return try {
            val r = evaluacionApi.rendir(
                bearer,
                asignacion.id.toLong(),
                IntentoRemoteRequest(
                    preguntas.map { p ->
                        RespuestaItemRemoto(p.id.toLong(), respuestas[p.id]?.takeIf { it >= 0 })
                    }
                )
            )
            intentoDao.guardarDelServidor(r.toEntity(), r.respuestas())
            ResultadoPrueba.Terminada(
                intentoId = r.id.toInt(),
                aciertos = r.aciertos,
                total = r.total,
                nota = r.nota,
                intentosRestantes = r.intentosRestantes ?: (asignacion.maxIntentos - usados - 1)
            )
        } catch (e: Exception) {
            ResultadoPrueba.Error(e.mensajeRed())
        }
    }

    /** Corrección en el teléfono: solo para las cuentas de prueba sin conexión. */
    private suspend fun rendirLocal(
        asignacion: Asignacion,
        estudianteId: Int,
        respuestas: Map<Int, Int>,
        preguntas: List<Pregunta>,
        usados: Int
    ): ResultadoPrueba {
        val detalle = preguntas.map { p ->
            val elegida = respuestas[p.id] ?: -1
            RespuestaPrueba(
                intentoId = 0,
                preguntaId = p.id,
                elegida = elegida,
                correcta = elegida == p.correcta,
                respuestaCorrecta = p.correcta
            )
        }
        val aciertos = detalle.count { it.correcta }
        val nota = Calificacion.nota(aciertos, preguntas.size)
        val intentoId = intentoDao.registrar(
            IntentoPrueba(
                asignacionId = asignacion.id,
                estudianteId = estudianteId,
                aciertos = aciertos,
                total = preguntas.size,
                nota = nota
            ),
            detalle
        ).toInt()

        return ResultadoPrueba.Terminada(
            intentoId = intentoId,
            aciertos = aciertos,
            total = preguntas.size,
            nota = nota,
            intentosRestantes = asignacion.maxIntentos - usados - 1
        )
    }
}
