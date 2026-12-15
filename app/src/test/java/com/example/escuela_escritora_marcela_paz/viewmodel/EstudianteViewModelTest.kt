package com.example.escuela_escritora_marcela_paz.viewmodel

import com.example.escuela_escritora_marcela_paz.DIA_MS
import com.example.escuela_escritora_marcela_paz.asignacionDePrueba
import com.example.escuela_escritora_marcela_paz.entity.AsignacionConUnidad
import com.example.escuela_escritora_marcela_paz.entity.ConteoPrueba
import com.example.escuela_escritora_marcela_paz.entity.IntentoPrueba
import com.example.escuela_escritora_marcela_paz.entity.Pregunta
import com.example.escuela_escritora_marcela_paz.entity.Usuario
import com.example.escuela_escritora_marcela_paz.repository.AprendizajeRepository
import com.example.escuela_escritora_marcela_paz.repository.ClimaRepository
import com.example.escuela_escritora_marcela_paz.repository.EstadoClima
import com.example.escuela_escritora_marcela_paz.repository.ItemRevision
import com.example.escuela_escritora_marcela_paz.repository.ResultadoPrueba
import com.example.escuela_escritora_marcela_paz.repository.UnidadRepository
import com.example.escuela_escritora_marcela_paz.unidadDePrueba
import com.example.escuela_escritora_marcela_paz.util.Fechas
import com.example.escuela_escritora_marcela_paz.util.Roles
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EstudianteViewModelTest {

    private lateinit var unidadRepo: UnidadRepository
    private lateinit var repo: AprendizajeRepository
    private lateinit var climaRepo: ClimaRepository
    private val notificaciones = mutableListOf<Pair<String, String>>()

    private val hoy = Fechas.inicioHoyUtc()
    private val alumna = Usuario(7, "Ana Pérez", "ana", "", "", Roles.ESTUDIANTE, "2° Básico A")
    private val asignacion = asignacionDePrueba(inicio = hoy, fin = hoy + DIA_MS)
    private val pregunta = Pregunta(
        id = 3, unidadId = 1, texto = "¿2 + 2?", alternativaA = "3", alternativaB = "4",
        alternativaC = "5", alternativaD = "6", correcta = 1, esPruebaFinal = false
    )

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        unidadRepo = mockk(relaxed = true)
        repo = mockk(relaxed = true)
        climaRepo = mockk(relaxed = true)
        coEvery { unidadRepo.sincronizarUnidades(any()) } returns null
        coEvery { repo.sincronizarAsignaciones(any()) } returns null
        coEvery { repo.sincronizarProgreso(any(), any()) } returns null
        coEvery { climaRepo.actual() } returns EstadoClima.Error("sin red")
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    private fun crearVm() = EstudianteViewModel(unidadRepo, repo, climaRepo) { t, m ->
        notificaciones.add(t to m)
    }

    // ---------- Inicio ----------

    @Test
    fun alIniciarSincronizaElProgresoDeSuCursoYCargaElClima() {
        val vm = crearVm()
        vm.iniciar(alumna)
        coVerify { repo.sincronizarAsignaciones(false) }
        coVerify { repo.sincronizarProgreso(7, "2° Básico A") }
        assertEquals(EstadoClima.Error("sin red"), vm.clima.value)
        assertNull(vm.errorSync.value)
    }

    @Test
    fun sinCursoNoSincronizaElProgreso() {
        val vm = crearVm()
        vm.iniciar(alumna.copy(curso = null))
        coVerify(exactly = 0) { repo.sincronizarProgreso(any(), any()) }
    }

    @Test
    fun elPrimerErrorDeSincronizacionQuedaVisible() {
        coEvery { unidadRepo.sincronizarUnidades(any()) } returns null
        coEvery { repo.sincronizarAsignaciones(any()) } returns "falló asignaciones"
        coEvery { repo.sincronizarProgreso(any(), any()) } returns "falló progreso"
        val vm = crearVm()
        vm.iniciar(alumna)
        assertEquals("falló asignaciones", vm.errorSync.value)
    }

    @Test
    fun recargarElClimaConsultaDeNuevoLaApi() {
        val vm = crearVm()
        vm.cargarClima()
        coVerify(exactly = 1) { climaRepo.actual() }
    }

    // ---------- Listas ----------

    @Test
    fun lasAsignacionesSonLasVigentesDelCursoDelEstudiante() = runTest {
        val item = AsignacionConUnidad(asignacion, unidadDePrueba())
        every { repo.vigentesDeCurso("2° Básico A") } returns flowOf(listOf(item))
        val vm = crearVm()
        assertTrue(vm.asignaciones.value.isEmpty())
        vm.iniciar(alumna)
        assertEquals(1, vm.asignaciones.first { it.isNotEmpty() }.size)
    }

    @Test
    fun losConteosSeConviertenEnUnMapaPorAsignacion() = runTest {
        every { repo.conteos(7) } returns flowOf(listOf(ConteoPrueba(1, 2), ConteoPrueba(4, 1)))
        val vm = crearVm()
        vm.iniciar(alumna)
        assertEquals(mapOf(1 to 2, 4 to 1), vm.conteos.first { it.isNotEmpty() })
    }

    @Test
    fun preguntasSincronizaYDevuelveLasLocales() = runTest {
        every { unidadRepo.preguntasDe(1) } returns flowOf(listOf(pregunta))
        val vm = crearVm()
        assertEquals(listOf(pregunta), vm.preguntas(1).first())
        coVerify { unidadRepo.sincronizarPreguntas(1) }
    }

    @Test
    fun elAvanceDeDesafiosDependeDelUsuario() = runTest {
        every { repo.avance(7, 1) } returns flowOf(emptyList())
        val vm = crearVm()
        assertTrue(vm.avance(1).first().isEmpty())
        vm.iniciar(alumna)
        assertTrue(vm.avance(1).first().isEmpty())
        coVerify { repo.avance(7, 1) }
    }

    // ---------- Desafíos ----------

    @Test
    fun sinIniciarNoSePuedeMarcarNiResolver() {
        val vm = crearVm()
        var llamado = false
        vm.marcarDesafio(pregunta)
        vm.resolverDesafio(pregunta, 1) { llamado = true }
        assertTrue(!llamado)
        coVerify(exactly = 0) { repo.marcarDesafio(any(), any()) }
    }

    @Test
    fun marcarDesafioLoRegistraParaElEstudiante() {
        val vm = crearVm()
        vm.iniciar(alumna)
        vm.marcarDesafio(pregunta)
        coVerify { repo.marcarDesafio(7, pregunta) }
    }

    @Test
    fun resolverDesafioInformaSiFueCorrectoIncorrectoOSinConexion() {
        coEvery { repo.resolverDesafio(7, pregunta, 1) } returns Result.success(true)
        coEvery { repo.resolverDesafio(7, pregunta, 0) } returns Result.success(false)
        coEvery { repo.resolverDesafio(7, pregunta, 2) } returns Result.failure(java.io.IOException())
        val vm = crearVm()
        vm.iniciar(alumna)
        val resultados = mutableListOf<Boolean?>()

        vm.resolverDesafio(pregunta, 1) { resultados.add(it) }
        vm.resolverDesafio(pregunta, 0) { resultados.add(it) }
        vm.resolverDesafio(pregunta, 2) { resultados.add(it) }

        assertEquals(listOf(true, false, null), resultados)
    }

    // ---------- Prueba final ----------

    @Test
    fun alTerminarLaPruebaMuestraLaRevisionYNotifica() {
        val terminada = ResultadoPrueba.Terminada(11, 4, 5, 6.1, 1)
        val item = ItemRevision(pregunta, 1, true)
        coEvery { repo.rendirPrueba(asignacion, 7, any()) } returns terminada
        coEvery { repo.revision(1, 11) } returns listOf(item)
        val vm = crearVm()
        vm.iniciar(alumna)

        vm.rendir(asignacion, mapOf(3 to 1))

        assertEquals(terminada, vm.resultado.value)
        assertEquals(listOf(item), vm.revision.value)
        assertEquals(1, notificaciones.size)
        assertEquals("Prueba terminada", notificaciones[0].first)
        assertTrue(notificaciones[0].second.startsWith("Tu nota fue"))
    }

    @Test
    fun sinPermisoParaVerRespuestasNoSeCargaLaRevision() {
        val sinVer = asignacionDePrueba(inicio = hoy, fin = hoy + DIA_MS, verRespuestas = false)
        coEvery { repo.rendirPrueba(any(), any(), any()) } returns ResultadoPrueba.Terminada(11, 4, 5, 6.1, 1)
        val vm = crearVm()
        vm.iniciar(alumna)

        vm.rendir(sinVer, emptyMap())

        assertTrue(vm.revision.value.isEmpty())
        coVerify(exactly = 0) { repo.revision(any(), any()) }
    }

    @Test
    fun siLaPruebaNoEstaDisponibleNoNotifica() {
        coEvery { repo.rendirPrueba(any(), any(), any()) } returns ResultadoPrueba.NoDisponible
        val vm = crearVm()
        vm.iniciar(alumna)
        vm.rendir(asignacion, emptyMap())
        assertEquals(ResultadoPrueba.NoDisponible, vm.resultado.value)
        assertTrue(notificaciones.isEmpty())
    }

    @Test
    fun rendirSinIniciarNoHaceNada() {
        val vm = crearVm()
        vm.rendir(asignacion, emptyMap())
        assertNull(vm.resultado.value)
    }

    @Test
    fun limpiarPruebaDejaTodoVacio() {
        coEvery { repo.rendirPrueba(any(), any(), any()) } returns ResultadoPrueba.SinIntentos
        val vm = crearVm()
        vm.iniciar(alumna)
        vm.rendir(asignacion, emptyMap())
        vm.limpiarPrueba()
        assertNull(vm.resultado.value)
        assertTrue(vm.revision.value.isEmpty())
        assertNull(vm.ultimoIntento.value)
    }

    @Test
    fun conIntentosAgotadosMuestraElUltimoIntentoConSuRevision() {
        val intento = IntentoPrueba(11, 1, 7, 4, 5, 6.1)
        every { repo.intentos(1, 7) } returns flowOf(listOf(intento))
        coEvery { repo.revision(1, 11) } returns listOf(ItemRevision(pregunta, 1, true))
        val vm = crearVm()
        vm.iniciar(alumna)

        vm.cargarUltimoIntento(asignacion)

        assertEquals(intento, vm.ultimoIntento.value)
        assertEquals(1, vm.revision.value.size)
    }

    @Test
    fun sinIntentosPreviosNoHayUltimoIntento() {
        every { repo.intentos(1, 7) } returns flowOf(emptyList())
        val vm = crearVm()
        vm.iniciar(alumna)
        vm.cargarUltimoIntento(asignacion)
        assertNull(vm.ultimoIntento.value)
    }
}
