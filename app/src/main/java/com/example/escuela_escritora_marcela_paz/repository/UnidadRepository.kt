package com.example.escuela_escritora_marcela_paz.repository

import com.example.escuela_escritora_marcela_paz.data.local.dao.PreguntaDao
import com.example.escuela_escritora_marcela_paz.data.local.dao.UnidadDao
import com.example.escuela_escritora_marcela_paz.data.remote.ApiClient
import com.example.escuela_escritora_marcela_paz.data.remote.EstadoRemoteRequest
import com.example.escuela_escritora_marcela_paz.data.remote.PreguntaRemoteRequest
import com.example.escuela_escritora_marcela_paz.data.remote.toEntity
import com.example.escuela_escritora_marcela_paz.data.remote.toRemoteRequest
import com.example.escuela_escritora_marcela_paz.entity.Pregunta
import com.example.escuela_escritora_marcela_paz.entity.Unidad
import com.example.escuela_escritora_marcela_paz.session.SesionDataStore
import com.example.escuela_escritora_marcela_paz.util.EstadoUnidad
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import retrofit2.HttpException

/**
 * Conecta el microservicio unidad-service (vía api-gateway en puerto 9090) con Room.
 * Mantiene la firma de métodos originales para no romper los ViewModels existentes.
 */
class UnidadRepository(
    private val unidadDao: UnidadDao,
    private val preguntaDao: PreguntaDao,
    private val sesionDataStore: SesionDataStore? = null
) {
    val todas: Flow<List<Unidad>> = unidadDao.observarTodas()
    val autorizadas: Flow<List<Unidad>> = unidadDao.observarAutorizadas()

    private suspend fun bearerHeader(): String? {
        val rawToken = sesionDataStore?.token?.first()
        return if (!rawToken.isNullOrBlank()) "Bearer $rawToken" else null
    }

    /**
     * Descarga las unidades desde unidad-service y actualiza la caché local en Room.
     * Devuelve null si sincronizó correctamente o el mensaje de error si falló.
     */
    suspend fun sincronizarUnidades(estado: String? = null): String? {
        val bearer = bearerHeader() ?: return "Sesión sin token JWT. Inicia sesión nuevamente."
        return try {
            val remotas = ApiClient.unidadApi.listarUnidades(bearer, estado)
            val entidades = remotas.map { it.toEntity() }
            if (estado == null) {
                unidadDao.eliminarTodas()
            }
            unidadDao.insertarTodas(entidades)
            null
        } catch (e: HttpException) {
            "Error del servidor (${e.code()}) al obtener unidades."
        } catch (e: Exception) {
            "Sin conexión con unidad-service: ${e.localizedMessage ?: "Error de red"}"
        }
    }

    /**
     * Sincroniza las preguntas (desafíos y prueba final) de una unidad desde el backend hacia Room.
     */
    suspend fun sincronizarPreguntas(unidadId: Int): String? {
        val bearer = bearerHeader() ?: return "Sesión sin token JWT."
        return try {
            val remotas = ApiClient.unidadApi.listarPreguntas(bearer, unidadId.toLong())
            remotas.forEach { dto ->
                preguntaDao.insertar(dto.toEntity())
            }
            null
        } catch (e: Exception) {
            "Error al sincronizar preguntas: ${e.localizedMessage ?: "Error de red"}"
        }
    }

    fun preguntasDe(unidadId: Int): Flow<List<Pregunta>> = preguntaDao.observarDeUnidad(unidadId)

    suspend fun buscar(id: Int): Unidad? {
        val bearer = bearerHeader()
        if (bearer != null) {
            try {
                val remota = ApiClient.unidadApi.obtenerUnidad(bearer, id.toLong()).toEntity()
                unidadDao.insertar(remota)
                return remota
            } catch (_: Exception) {
                // Fallback a Room si no hay red
            }
        }
        return unidadDao.buscarPorId(id)
    }

    /** Crea (id = 0) o edita una unidad sincronizando con unidad-service y Room. */
    suspend fun guardar(unidad: Unidad): String? {
        val bearer = bearerHeader()

        if (unidad.id == 0) {
            if (bearer != null) {
                return try {
                    val creada = ApiClient.unidadApi.crearUnidad(bearer, unidad.toRemoteRequest()).toEntity()
                    unidadDao.insertar(creada)
                    null
                } catch (e: HttpException) {
                    "No se pudo crear la unidad en el servidor (HTTP ${e.code()})."
                } catch (e: Exception) {
                    "Error de conexión al crear la unidad: ${e.localizedMessage}"
                }
            }
            unidadDao.insertar(unidad)
            return null
        }

        val actual = unidadDao.buscarPorId(unidad.id) ?: return "La unidad ya no existe."
        if (!actual.estadoUnidad().sePuedeEditar()) {
            return "Una unidad autorizada no se puede editar. Deshabilítala primero."
        }

        if (bearer != null) {
            return try {
                val editada = ApiClient.unidadApi.editarUnidad(
                    bearer,
                    unidad.id.toLong(),
                    unidad.toRemoteRequest()
                ).toEntity()
                unidadDao.insertar(editada)
                null
            } catch (e: HttpException) {
                "No se pudo editar la unidad en el servidor (HTTP ${e.code()})."
            } catch (e: Exception) {
                "Error de conexión al editar la unidad: ${e.localizedMessage}"
            }
        }

        unidadDao.actualizar(
            unidad.copy(
                estado = actual.estado,
                creadorId = actual.creadorId,
                creadaEn = actual.creadaEn
            )
        )
        return null
    }

    suspend fun cambiarEstado(id: Int, nuevo: EstadoUnidad): String? {
        val unidad = unidadDao.buscarPorId(id) ?: return "La unidad ya no existe."
        val actual = unidad.estadoUnidad()

        if (nuevo !in actual.siguientesPermitidos()) {
            return "No se puede pasar de ${actual.texto} a ${nuevo.texto}."
        }
        if (nuevo == EstadoUnidad.EN_REVISION) {
            if (preguntaDao.contar(id, false) == 0) {
                return "Agrega al menos un desafío antes de enviar la unidad a revisión."
            }
            if (preguntaDao.contar(id, true) == 0) {
                return "Agrega al menos una pregunta de prueba final antes de enviar a revisión."
            }
        }

        val bearer = bearerHeader()
        if (bearer != null) {
            return try {
                val actualizada = ApiClient.unidadApi.cambiarEstado(
                    bearer,
                    id.toLong(),
                    EstadoRemoteRequest(nuevo.name)
                ).toEntity()
                unidadDao.insertar(actualizada)
                null
            } catch (e: HttpException) {
                "Error del servidor al cambiar estado (HTTP ${e.code()})."
            } catch (e: Exception) {
                "Error de red al cambiar estado: ${e.localizedMessage}"
            }
        }

        unidadDao.cambiarEstado(id, nuevo.name)
        return null
    }

    suspend fun agregarPregunta(pregunta: Pregunta): String? {
        val unidad = unidadDao.buscarPorId(pregunta.unidadId) ?: return "La unidad ya no existe."
        if (!unidad.estadoUnidad().sePuedeEditar()) {
            return "Una unidad autorizada no admite cambios en sus preguntas."
        }

        val bearer = bearerHeader()
        if (bearer != null) {
            return try {
                val req = PreguntaRemoteRequest(
                    texto = pregunta.texto,
                    alternativas = listOf(
                        pregunta.alternativaA,
                        pregunta.alternativaB,
                        pregunta.alternativaC,
                        pregunta.alternativaD
                    ),
                    correcta = pregunta.correcta,
                    esPruebaFinal = pregunta.esPruebaFinal
                )
                val creada = ApiClient.unidadApi.crearPregunta(bearer, pregunta.unidadId.toLong(), req).toEntity()
                preguntaDao.insertar(creada)
                null
            } catch (e: HttpException) {
                "Error al guardar pregunta en servidor (HTTP ${e.code()})."
            } catch (e: Exception) {
                "Error de red al guardar pregunta: ${e.localizedMessage}"
            }
        }

        val orden = preguntaDao.siguienteOrden(pregunta.unidadId, pregunta.esPruebaFinal)
        preguntaDao.insertar(pregunta.copy(orden = orden))
        return null
    }

    suspend fun eliminarPregunta(id: Int): String? {
        val pregunta = preguntaDao.buscarPorId(id) ?: return "La pregunta ya no existe."
        val unidad = unidadDao.buscarPorId(pregunta.unidadId) ?: return "La unidad ya no existe."
        if (!unidad.estadoUnidad().sePuedeEditar()) {
            return "Una unidad autorizada no admite cambios en sus preguntas."
        }

        val bearer = bearerHeader()
        if (bearer != null) {
            return try {
                ApiClient.unidadApi.eliminarPregunta(bearer, pregunta.unidadId.toLong(), id.toLong())
                preguntaDao.eliminar(id)
                null
            } catch (e: Exception) {
                "Error al eliminar pregunta en el servidor: ${e.localizedMessage}"
            }
        }

        preguntaDao.eliminar(id)
        return null
    }
}
