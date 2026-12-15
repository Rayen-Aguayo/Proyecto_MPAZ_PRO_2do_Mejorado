package com.example.escuela_escritora_marcela_paz.repository

import com.example.escuela_escritora_marcela_paz.DIA_MS
import com.example.escuela_escritora_marcela_paz.asignacionDePrueba
import com.example.escuela_escritora_marcela_paz.data.local.AppDatabase
import com.example.escuela_escritora_marcela_paz.data.local.dao.AsignacionDao
import com.example.escuela_escritora_marcela_paz.data.local.dao.IntentoPruebaDao
import com.example.escuela_escritora_marcela_paz.data.local.dao.ObservacionDao
import com.example.escuela_escritora_marcela_paz.data.local.dao.PreguntaDao
import com.example.escuela_escritora_marcela_paz.data.local.dao.UnidadDao
import com.example.escuela_escritora_marcela_paz.data.local.dao.UsuarioDao
import com.example.escuela_escritora_marcela_paz.data.remote.AsignacionApi
import com.example.escuela_escritora_marcela_paz.data.remote.AsignacionRemoteDto
import com.example.escuela_escritora_marcela_paz.data.remote.AuthApi
import com.example.escuela_escritora_marcela_paz.data.remote.EvaluacionApi
import com.example.escuela_escritora_marcela_paz.data.remote.IntentoRemoteDto
import com.example.escuela_escritora_marcela_paz.data.remote.MisIntentosRemoto
import com.example.escuela_escritora_marcela_paz.data.remote.ObservacionRemoteDto
import com.example.escuela_escritora_marcela_paz.data.remote.ResultadoDesafioRemoto
import com.example.escuela_escritora_marcela_paz.data.remote.UsuarioResponse
import com.example.escuela_escritora_marcela_paz.entity.Asignacion
import com.example.escuela_escritora_marcela_paz.entity.Pregunta
import com.example.escuela_escritora_marcela_paz.entity.RespuestaPrueba
import com.example.escuela_escritora_marcela_paz.httpError
import com.example.escuela_escritora_marcela_paz.session.SesionDataStore
import com.example.escuela_escritora_marcela_paz.unidadDePrueba
import com.example.escuela_escritora_marcela_paz.util.Calificacion
import com.example.escuela_escritora_marcela_paz.util.EstadoUnidad
import com.example.escuela_escritora_marcela_paz.util.Fechas
import com.example.escuela_escritora_marcela_paz.util.Roles
import com.example.escuela_escritora_marcela_paz.util.Validadores
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import java.io.IOException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Reglas de asignaciones, pruebas, desafíos y observaciones (DAOs y APIs mockeados). */
class AprendizajeRepositoryTest {

    private lateinit var unidadDao: UnidadDao
    private lateinit var preguntaDao: PreguntaDao
    private lateinit var asignacionDao: AsignacionDao
    private lateinit var intentoDao: IntentoPruebaDao
    private lateinit var observacionDao: ObservacionDao
    private lateinit var usuarioDao: UsuarioDao
    private lateinit var db: AppDatabase
    private lateinit var asignacionApi: AsignacionApi
    private lateinit var evaluacionApi: EvaluacionApi
    private lateinit var authApi: AuthApi

    private val hoy = Fechas.inicioHoyUtc()
    private val asignacion = asignacionDePrueba(inicio = hoy, fin = hoy + DIA_MS)
    private val sinConexion = "Sin conexión con el servidor. Revisa que el backend esté encendido."

    @Before
    fun preparar() {
        unidadDao = mockk(relaxed = true)
        preguntaDao = mockk(relaxed = true)
        asignacionDao = mockk(relaxed = true)
        intentoDao = mockk(relaxed = true)
        observacionDao = mockk(relaxed = true)
        usuarioDao = mockk(relaxed = true)
        db = mockk()
        every { db.unidadDao() } returns unidadDao
        every { db.preguntaDao() } returns preguntaDao
        every { db.asignacionDao() } returns asignacionDao
        every { db.intentoPruebaDao() } returns intentoDao
        every { db.observacionDao() } returns observacionDao
        every { db.usuarioDao() } returns usuarioDao
        asignacionApi = mockk()
        evaluacionApi = mockk()
        authApi = mockk()
    }

    private fun repo(conToken: Boolean): AprendizajeRepository {
        val sesion = if (conToken) {
            mockk<SesionDataStore>().also { every { it.token } returns flowOf("jwt") }
        } else null
        return AprendizajeRepository(db, sesion, asignacionApi, evaluacionApi, authApi)
    }

    private fun pregunta(id: Int, correcta: Int) = Pregunta(
        id = id, unidadId = 1, texto = "Pregunta $id", alternativaA = "a", alternativaB = "b",
        alternativaC = "c", alternativaD = "d", correcta = correcta, esPruebaFinal = true
    )

    private fun intentoRemoto(id: Long = 20, asignacionId: Long = 1, restantes: Int? = null) =
        IntentoRemoteDto(
            id = id, asignacionId = asignacionId, estudianteId = 7, aciertos = 2, total = 2,
            nota = 7.0, fecha = 1000L, intentosRestantes = restantes, detalle = null
        )

    // ================= Asignar =================

    @Test
    fun noSeAsignaUnaUnidadInexistente() = runTest {
        coEvery { unidadDao.buscarPorId(1) } returns null
        assertEquals(
            "La unidad ya no existe.",
            repo(false).asignar(1, 5, "2° Básico A", hoy, hoy + DIA_MS, 2, true, true)
        )
    }

    @Test
    fun soloSeAsignanUnidadesAutorizadas() = runTest {
        coEvery { unidadDao.buscarPorId(1) } returns unidadDePrueba(EstadoUnidad.BORRADOR)
        assertTrue(
            repo(false).asignar(1, 5, "2° Básico A", hoy, hoy + DIA_MS, 2, true, true)!!
                .contains("autorizadas")
        )
    }

    @Test
    fun noSeAsignaDosVecesLaMismaUnidadAlMismoCurso() = runTest {
        coEvery { unidadDao.buscarPorId(1) } returns unidadDePrueba()
        coEvery { asignacionDao.existe(1, "2° Básico A") } returns 1
        assertEquals(
            "Esta unidad ya está asignada a 2° Básico A.",
            repo(false).asignar(1, 5, "2° Básico A", hoy, hoy + DIA_MS, 2, true, true)
        )
    }

    @Test
    fun sinTokenLaAsignacionQuedaSoloEnRoom() = runTest {
        coEvery { unidadDao.buscarPorId(1) } returns unidadDePrueba()
        coEvery { asignacionDao.existe(any(), any()) } returns 0

        assertNull(repo(false).asignar(1, 5, "2° Básico A", hoy, hoy + DIA_MS, 3, false, true))

        coVerify {
            asignacionDao.insertar(match { it.maxIntentos == 3 && !it.notificarCurso && it.docenteId == 5 })
        }
    }

    @Test
    fun conTokenLaAsignacionSeCreaEnElServidorYSeGuardaEnRoom() = runTest {
        coEvery { unidadDao.buscarPorId(1) } returns unidadDePrueba()
        coEvery { asignacionDao.existe(any(), any()) } returns 0
        coEvery { asignacionApi.crear("Bearer jwt", any()) } returns
            AsignacionRemoteDto(9, 1, 5, "2° Básico A", hoy, hoy + DIA_MS, 2)

        assertNull(repo(true).asignar(1, 5, "2° Básico A", hoy, hoy + DIA_MS, 2, true, true))

        coVerify { asignacionDao.borrarDuplicada(1, "2° Básico A", 9) }
        coVerify { asignacionDao.guardarTodas(match { it.size == 1 && it[0].id == 9 }) }
    }

    @Test
    fun siElServidorRechazaLaAsignacionDevuelveUnMensajeEntendible() = runTest {
        coEvery { unidadDao.buscarPorId(1) } returns unidadDePrueba()
        coEvery { asignacionDao.existe(any(), any()) } returns 0
        coEvery { asignacionApi.crear(any(), any()) } throws httpError(403)

        assertEquals(
            "No tienes permiso para realizar esta acción.",
            repo(true).asignar(1, 5, "2° Básico A", hoy, hoy + DIA_MS, 2, true, true)
        )
    }

    // ================= Sincronización =================

    @Test
    fun sincronizarSinTokenPideIniciarSesion() = runTest {
        val r = repo(false)
        assertTrue(r.sincronizarAsignaciones(true)!!.contains("token"))
        assertTrue(r.sincronizarInformes(5)!!.contains("token"))
        assertNull(r.sincronizarProgreso(7, "2° Básico A"))
        assertNull(r.sincronizarObservaciones(7, 1))
    }

    @Test
    fun sincronizarAsignacionesSoloGuardaLasQueTienenSuUnidadEnRoom() = runTest {
        coEvery { asignacionApi.delDocente("Bearer jwt") } returns listOf(
            AsignacionRemoteDto(1, 1, 5, "2° Básico A", hoy, hoy + DIA_MS, 2),
            AsignacionRemoteDto(2, 9, 5, "2° Básico B", hoy, hoy + DIA_MS, 2)
        )
        coEvery { unidadDao.buscarPorId(1) } returns unidadDePrueba()
        coEvery { unidadDao.buscarPorId(9) } returns null

        assertNull(repo(true).sincronizarAsignaciones(esDocente = true))

        coVerify { asignacionDao.guardarTodas(match { it.size == 1 && it[0].unidadId == 1 }) }
    }

    @Test
    fun elEstudianteSincronizaSusAsignacionesConMias() = runTest {
        coEvery { asignacionApi.mias("Bearer jwt") } returns emptyList()
        assertNull(repo(true).sincronizarAsignaciones(esDocente = false))
        coVerify { asignacionApi.mias("Bearer jwt") }
    }

    @Test
    fun sincronizarAsignacionesSinConexionDevuelveElMensaje() = runTest {
        coEvery { asignacionApi.delDocente(any()) } throws IOException()
        assertEquals(sinConexion, repo(true).sincronizarAsignaciones(true))
    }

    @Test
    fun sincronizarInformesGuardaEstudiantesYSoloLosIntentosDeLaAsignacion() = runTest {
        coEvery { asignacionDao.delDocente(5) } returns listOf(asignacion)
        coEvery { authApi.estudiantes("Bearer jwt", "2° Básico A") } returns
            listOf(UsuarioResponse(7, "Ana Pérez", "ana", Roles.ESTUDIANTE, "2° Básico A"))
        coEvery { evaluacionApi.informeEstudiante(any(), 7L, 1L) } returns
            listOf(intentoRemoto(id = 20, asignacionId = 1), intentoRemoto(id = 21, asignacionId = 99))

        assertNull(repo(true).sincronizarInformes(5))

        coVerify { usuarioDao.guardar(match { it.id == 7 && it.nombre == "Ana Pérez" }) }
        coVerify(exactly = 1) { intentoDao.guardarDelServidor(any(), any()) }
    }

    @Test
    fun sincronizarInformesConErrorDelServidorLoInforma() = runTest {
        coEvery { asignacionDao.delDocente(5) } returns listOf(asignacion)
        coEvery { authApi.estudiantes(any(), any()) } throws httpError(500)
        assertEquals(
            "El servidor tuvo un problema. Intenta más tarde.",
            repo(true).sincronizarInformes(5)
        )
    }

    @Test
    fun sincronizarInformesSigueAunqueUnEstudianteFalle() = runTest {
        coEvery { asignacionDao.delDocente(5) } returns listOf(asignacion)
        coEvery { authApi.estudiantes(any(), any()) } returns listOf(
            UsuarioResponse(7, "Ana", "ana", Roles.ESTUDIANTE, "2° Básico A"),
            UsuarioResponse(8, "Luis", "luis", Roles.ESTUDIANTE, "2° Básico A")
        )
        coEvery { evaluacionApi.informeEstudiante(any(), 7L, any()) } throws IOException()
        coEvery { evaluacionApi.informeEstudiante(any(), 8L, any()) } returns listOf(intentoRemoto())

        assertEquals(sinConexion, repo(true).sincronizarInformes(5))
        coVerify(exactly = 1) { intentoDao.guardarDelServidor(any(), any()) }
    }

    @Test
    fun sincronizarProgresoBajaIntentosYDesafiosCompletados() = runTest {
        coEvery { asignacionDao.delCurso("2° Básico A") } returns listOf(asignacion)
        coEvery { evaluacionApi.misIntentos("Bearer jwt", 1L) } returns
            MisIntentosRemoto(1, 2, 1, 7.0, listOf(intentoRemoto()))
        coEvery { evaluacionApi.avanceDesafios("Bearer jwt", 1L) } returns listOf(3L, 4L)

        assertNull(repo(true).sincronizarProgreso(7, "2° Básico A"))

        coVerify(exactly = 1) { intentoDao.guardarDelServidor(any(), any()) }
        coVerify(exactly = 2) { preguntaDao.registrarAvance(any()) }
    }

    @Test
    fun sincronizarProgresoConErrorLoInforma() = runTest {
        coEvery { asignacionDao.delCurso(any()) } returns listOf(asignacion)
        coEvery { evaluacionApi.misIntentos(any(), any()) } throws IOException()
        assertEquals(sinConexion, repo(true).sincronizarProgreso(7, "2° Básico A"))
    }

    // ================= Observaciones =================

    @Test
    fun sincronizarObservacionesGuardaLasDelServidor() = runTest {
        coEvery { evaluacionApi.observaciones("Bearer jwt", 7L, 1L) } returns
            listOf(ObservacionRemoteDto(1, 7, 1, 5, "Buen trabajo", 1000L))
        assertNull(repo(true).sincronizarObservaciones(7, 1))
        coVerify { observacionDao.guardarTodas(match { it.size == 1 && it[0].texto == "Buen trabajo" }) }
    }

    @Test
    fun sincronizarObservacionesSinConexionLoInforma() = runTest {
        coEvery { evaluacionApi.observaciones(any(), any(), any()) } throws IOException()
        assertEquals(sinConexion, repo(true).sincronizarObservaciones(7, 1))
    }

    @Test
    fun laObservacionMuyCortaSeRechazaSinGuardar() = runTest {
        val esperado = Validadores.observacion("ok")
        assertEquals(esperado, repo(false).agregarObservacion(5, 7, 1, "ok"))
        coVerify(exactly = 0) { observacionDao.insertar(any()) }
    }

    @Test
    fun sinTokenLaObservacionQuedaEnRoomConElTextoLimpio() = runTest {
        assertNull(repo(false).agregarObservacion(5, 7, 1, "  Muy buen trabajo  "))
        coVerify { observacionDao.insertar(match { it.texto == "Muy buen trabajo" && it.docenteId == 5 }) }
    }

    @Test
    fun conTokenLaObservacionSeCreaEnElServidor() = runTest {
        coEvery { evaluacionApi.crearObservacion("Bearer jwt", any()) } returns
            ObservacionRemoteDto(3, 7, 1, 5, "Muy buen trabajo", 1000L)
        assertNull(repo(true).agregarObservacion(5, 7, 1, "Muy buen trabajo"))
        coVerify { observacionDao.guardarTodas(match { it[0].id == 3 }) }
    }

    @Test
    fun siElServidorRechazaLaObservacionDevuelveElMotivo() = runTest {
        coEvery { evaluacionApi.crearObservacion(any(), any()) } throws httpError(403)
        assertEquals(
            "No tienes permiso para realizar esta acción.",
            repo(true).agregarObservacion(5, 7, 1, "Muy buen trabajo")
        )
    }

    // ================= Revisión =================

    @Test
    fun laRevisionUneRespuestasConPreguntasYUsaLaCorrectaDelServidor() = runTest {
        coEvery { intentoDao.respuestasDe(11) } returns listOf(
            RespuestaPrueba(intentoId = 11, preguntaId = 1, elegida = 0, correcta = false, respuestaCorrecta = 1),
            RespuestaPrueba(intentoId = 11, preguntaId = 99, elegida = 2, correcta = true, respuestaCorrecta = 2)
        )
        coEvery { preguntaDao.pruebaFinalDe(1) } returns listOf(pregunta(1, correcta = 3))

        val items = repo(false).revision(1, 11)

        assertEquals(1, items.size) // la pregunta 99 ya no existe
        assertEquals(1, items[0].pregunta.correcta)
        assertEquals(0, items[0].elegida)
        assertEquals(false, items[0].correcta)
    }

    // ================= Desafíos =================

    @Test
    fun marcarDesafioRegistraElAvanceDelEstudiante() = runTest {
        repo(false).marcarDesafio(7, pregunta(3, 1))
        coVerify { preguntaDao.registrarAvance(match { it.estudianteId == 7 && it.preguntaId == 3 && it.unidadId == 1 }) }
    }

    @Test
    fun sinTokenElDesafioSeCorrigeEnElTelefono() = runTest {
        val r = repo(false)
        assertEquals(true, r.resolverDesafio(7, pregunta(3, correcta = 1), elegida = 1).getOrNull())
        assertEquals(false, r.resolverDesafio(7, pregunta(3, correcta = 1), elegida = 0).getOrNull())
        coVerify(exactly = 1) { preguntaDao.registrarAvance(any()) } // solo el correcto
    }

    @Test
    fun conTokenElServidorCorrigeElDesafio() = runTest {
        coEvery { evaluacionApi.resolverDesafio("Bearer jwt", 3L, any()) } returns
            ResultadoDesafioRemoto(correcta = true)
        assertEquals(true, repo(true).resolverDesafio(7, pregunta(3, 1), 1).getOrNull())
        coVerify { preguntaDao.registrarAvance(any()) }
    }

    @Test
    fun sinConexionElDesafioDevuelveFallo() = runTest {
        coEvery { evaluacionApi.resolverDesafio(any(), any(), any()) } throws IOException()
        assertTrue(repo(true).resolverDesafio(7, pregunta(3, 1), 1).isFailure)
        coVerify(exactly = 0) { preguntaDao.registrarAvance(any()) }
    }

    // ================= Prueba final =================

    @Test
    fun fueraDelRangoDeFechasLaPruebaNoEstaDisponible() = runTest {
        val futura = asignacionDePrueba(inicio = hoy + 5 * DIA_MS, fin = hoy + 6 * DIA_MS)
        assertEquals(ResultadoPrueba.NoDisponible, repo(false).rendirPrueba(futura, 7, emptyMap()))
    }

    @Test
    fun siLaUnidadNoEstaAutorizadaLaPruebaNoEstaDisponible() = runTest {
        coEvery { unidadDao.buscarPorId(1) } returns unidadDePrueba(EstadoUnidad.DESHABILITADA)
        assertEquals(ResultadoPrueba.NoDisponible, repo(false).rendirPrueba(asignacion, 7, emptyMap()))
    }

    @Test
    fun conLosIntentosAgotadosNoSePuedeRendir() = runTest {
        coEvery { unidadDao.buscarPorId(1) } returns unidadDePrueba()
        coEvery { intentoDao.contar(1, 7) } returns 2
        assertEquals(ResultadoPrueba.SinIntentos, repo(false).rendirPrueba(asignacion, 7, emptyMap()))
    }

    @Test
    fun sinPreguntasLaPruebaNoEstaDisponible() = runTest {
        coEvery { unidadDao.buscarPorId(1) } returns unidadDePrueba()
        coEvery { intentoDao.contar(1, 7) } returns 0
        coEvery { preguntaDao.pruebaFinalDe(1) } returns emptyList()
        assertEquals(ResultadoPrueba.NoDisponible, repo(false).rendirPrueba(asignacion, 7, emptyMap()))
    }

    private fun prepararPruebaDisponible(usados: Int = 0) {
        coEvery { unidadDao.buscarPorId(1) } returns unidadDePrueba()
        coEvery { intentoDao.contar(1, 7) } returns usados
        coEvery { preguntaDao.pruebaFinalDe(1) } returns listOf(pregunta(1, 1), pregunta(2, 0))
    }

    @Test
    fun sinTokenLaPruebaSeCorrigeEnElTelefonoConEscalaChilena() = runTest {
        prepararPruebaDisponible(usados = 0)
        coEvery { intentoDao.registrar(any(), any()) } returns 11L

        val r = repo(false).rendirPrueba(asignacion, 7, mapOf(1 to 1, 2 to 3))

        assertEquals(
            ResultadoPrueba.Terminada(
                intentoId = 11, aciertos = 1, total = 2,
                nota = Calificacion.nota(1, 2), intentosRestantes = 1
            ),
            r
        )
        coVerify {
            intentoDao.registrar(
                match { it.aciertos == 1 && it.total == 2 },
                match { it.size == 2 && it[0].correcta && !it[1].correcta }
            )
        }
    }

    @Test
    fun laPreguntaSinResponderCuentaComoIncorrecta() = runTest {
        prepararPruebaDisponible()
        coEvery { intentoDao.registrar(any(), any()) } returns 12L
        val r = repo(false).rendirPrueba(asignacion, 7, emptyMap()) as ResultadoPrueba.Terminada
        assertEquals(0, r.aciertos)
        assertEquals(1.0, r.nota, 0.0)
    }

    @Test
    fun conTokenElServidorCorrigeYElResultadoQuedaEnRoom() = runTest {
        prepararPruebaDisponible(usados = 0)
        coEvery { evaluacionApi.rendir("Bearer jwt", 1L, any()) } returns intentoRemoto(id = 20)

        val r = repo(true).rendirPrueba(asignacion, 7, mapOf(1 to 1)) as ResultadoPrueba.Terminada

        assertEquals(20, r.intentoId)
        assertEquals(7.0, r.nota, 0.0)
        assertEquals(1, r.intentosRestantes) // 2 - 0 - 1 cuando el servidor no lo informa
        coVerify { intentoDao.guardarDelServidor(any(), any()) }
    }

    @Test
    fun conTokenUsaLosIntentosRestantesQueInformaElServidor() = runTest {
        prepararPruebaDisponible(usados = 0)
        coEvery { evaluacionApi.rendir(any(), any(), any()) } returns intentoRemoto(restantes = 0)
        val r = repo(true).rendirPrueba(asignacion, 7, emptyMap()) as ResultadoPrueba.Terminada
        assertEquals(0, r.intentosRestantes)
    }

    @Test
    fun siElServidorFallaAlRendirDevuelveUnError() = runTest {
        prepararPruebaDisponible()
        coEvery { evaluacionApi.rendir(any(), any(), any()) } throws IOException()
        assertEquals(ResultadoPrueba.Error(sinConexion), repo(true).rendirPrueba(asignacion, 7, emptyMap()))
    }

    // ================= Consultas que observan Room =================

    @Test
    fun lasConsultasObservablesVienenDeLosDao() = runTest {
        every { asignacionDao.observarDeDocente(5) } returns flowOf(emptyList())
        every { asignacionDao.observarVigentesDeCurso("2° Básico A", any()) } returns flowOf(emptyList())
        every { intentoDao.observarAvanceCurso(1, "2° Básico A") } returns flowOf(emptyList())
        every { intentoDao.observarResumenPorOA(5, null) } returns flowOf(emptyList())
        every { intentoDao.observarIntentos(1, 7) } returns flowOf(emptyList())
        every { intentoDao.observarConteos(7) } returns flowOf(emptyList())
        every { observacionDao.observarDe(7, 1) } returns flowOf(emptyList())
        every { preguntaDao.observarAvance(7, 1) } returns flowOf(emptyList())
        val r = repo(false)

        assertTrue(r.asignacionesDocente(5).first().isEmpty())
        assertTrue(r.vigentesDeCurso("2° Básico A").first().isEmpty())
        assertTrue(r.avanceCurso(1, "2° Básico A").first().isEmpty())
        assertTrue(r.resumenPorOA(5, null).first().isEmpty())
        assertTrue(r.intentos(1, 7).first().isEmpty())
        assertTrue(r.conteos(7).first().isEmpty())
        assertTrue(r.observaciones(7, 1).first().isEmpty())
        assertTrue(r.avance(7, 1).first().isEmpty())
    }
}
