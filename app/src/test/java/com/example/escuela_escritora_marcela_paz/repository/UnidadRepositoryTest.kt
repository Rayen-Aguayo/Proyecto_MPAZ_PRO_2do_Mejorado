package com.example.escuela_escritora_marcela_paz.repository

import com.example.escuela_escritora_marcela_paz.data.local.dao.PreguntaDao
import com.example.escuela_escritora_marcela_paz.data.local.dao.UnidadDao
import com.example.escuela_escritora_marcela_paz.entity.Pregunta
import com.example.escuela_escritora_marcela_paz.entity.Unidad
import com.example.escuela_escritora_marcela_paz.util.EstadoUnidad
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Reglas de negocio del repositorio de unidades (sin sesión: solo la parte local con Room). */
class UnidadRepositoryTest {

    private lateinit var unidadDao: UnidadDao
    private lateinit var preguntaDao: PreguntaDao
    private lateinit var repo: UnidadRepository

    private fun unidad(estado: EstadoUnidad, id: Int = 1) = Unidad(
        id = id, asignatura = "Lenguaje", titulo = "Las vocales", codigoOA = "OA 3",
        objetivo = "Reconocer vocales", explicacion = "Explicación", ejemplo = "Ejemplo",
        estado = estado.name, creadorId = 10, creadaEn = 1000L
    )

    @Before
    fun preparar() {
        unidadDao = mockk(relaxed = true)
        preguntaDao = mockk(relaxed = true)
        every { unidadDao.observarTodas() } returns emptyFlow()
        every { unidadDao.observarAutorizadas() } returns emptyFlow()
        repo = UnidadRepository(unidadDao, preguntaDao, sesionDataStore = null)
    }

    @Test
    fun sincronizarSinTokenPideIniciarSesion() = runTest {
        assertTrue(repo.sincronizarUnidades()!!.contains("token"))
        assertTrue(repo.sincronizarPreguntas(1)!!.contains("token"))
    }

    @Test
    fun buscarUsaRoomCuandoNoHayToken() = runTest {
        val u = unidad(EstadoUnidad.BORRADOR)
        coEvery { unidadDao.buscarPorId(1) } returns u
        assertEquals(u, repo.buscar(1))
    }

    @Test
    fun guardarUnidadNuevaSinTokenLaInsertaEnRoom() = runTest {
        val nueva = unidad(EstadoUnidad.BORRADOR, id = 0)
        assertNull(repo.guardar(nueva))
        coVerify { unidadDao.insertar(nueva) }
    }

    @Test
    fun editarUnidadInexistenteAvisa() = runTest {
        coEvery { unidadDao.buscarPorId(9) } returns null
        assertEquals("La unidad ya no existe.", repo.guardar(unidad(EstadoUnidad.BORRADOR, id = 9)))
    }

    @Test
    fun unaUnidadAutorizadaNoSePuedeEditar() = runTest {
        coEvery { unidadDao.buscarPorId(1) } returns unidad(EstadoUnidad.AUTORIZADA)
        val mensaje = repo.guardar(unidad(EstadoUnidad.AUTORIZADA))
        assertTrue(mensaje!!.contains("autorizada"))
        coVerify(exactly = 0) { unidadDao.actualizar(any()) }
    }

    @Test
    fun editarConservaEstadoCreadorYFechaOriginales() = runTest {
        val original = unidad(EstadoUnidad.EN_REVISION)
        coEvery { unidadDao.buscarPorId(1) } returns original
        val editada = original.copy(
            titulo = "Título nuevo", estado = EstadoUnidad.BORRADOR.name, creadorId = 99, creadaEn = 5L
        )

        assertNull(repo.guardar(editada))

        coVerify {
            unidadDao.actualizar(
                match {
                    it.titulo == "Título nuevo" &&
                        it.estado == EstadoUnidad.EN_REVISION.name &&
                        it.creadorId == 10 && it.creadaEn == 1000L
                }
            )
        }
    }

    @Test
    fun cambiarEstadoDeUnidadInexistenteAvisa() = runTest {
        coEvery { unidadDao.buscarPorId(1) } returns null
        assertEquals("La unidad ya no existe.", repo.cambiarEstado(1, EstadoUnidad.EN_REVISION))
    }

    @Test
    fun noSePuedeSaltarPasosDelFlujo() = runTest {
        coEvery { unidadDao.buscarPorId(1) } returns unidad(EstadoUnidad.BORRADOR)
        assertEquals(
            "No se puede pasar de Borrador a Autorizada.",
            repo.cambiarEstado(1, EstadoUnidad.AUTORIZADA)
        )
    }

    @Test
    fun paraRevisionHacenFaltaDesafiosYPruebaFinal() = runTest {
        coEvery { unidadDao.buscarPorId(1) } returns unidad(EstadoUnidad.BORRADOR)

        coEvery { preguntaDao.contar(1, false) } returns 0
        assertTrue(repo.cambiarEstado(1, EstadoUnidad.EN_REVISION)!!.contains("desafío"))

        coEvery { preguntaDao.contar(1, false) } returns 2
        coEvery { preguntaDao.contar(1, true) } returns 0
        assertTrue(repo.cambiarEstado(1, EstadoUnidad.EN_REVISION)!!.contains("prueba final"))
    }

    @Test
    fun conTodoCompletoPasaARevision() = runTest {
        coEvery { unidadDao.buscarPorId(1) } returns unidad(EstadoUnidad.BORRADOR)
        coEvery { preguntaDao.contar(1, any()) } returns 1

        assertNull(repo.cambiarEstado(1, EstadoUnidad.EN_REVISION))
        coVerify { unidadDao.cambiarEstado(1, EstadoUnidad.EN_REVISION.name) }
    }

    @Test
    fun noSeAgreganPreguntasAUnidadInexistenteNiAutorizada() = runTest {
        val pregunta = mockk<Pregunta>(relaxed = true)
        every { pregunta.unidadId } returns 1

        coEvery { unidadDao.buscarPorId(1) } returns null
        assertEquals("La unidad ya no existe.", repo.agregarPregunta(pregunta))

        coEvery { unidadDao.buscarPorId(1) } returns unidad(EstadoUnidad.AUTORIZADA)
        assertTrue(repo.agregarPregunta(pregunta)!!.contains("autorizada"))
    }
}
