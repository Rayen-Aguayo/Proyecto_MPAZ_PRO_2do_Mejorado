package com.example.escuela_escritora_marcela_paz.viewmodel

import com.example.escuela_escritora_marcela_paz.asignacionDePrueba
import com.example.escuela_escritora_marcela_paz.DIA_MS
import com.example.escuela_escritora_marcela_paz.data.local.dao.UsuarioDao
import com.example.escuela_escritora_marcela_paz.entity.AsignacionConUnidad
import com.example.escuela_escritora_marcela_paz.entity.IntentoPrueba
import com.example.escuela_escritora_marcela_paz.entity.ResumenOA
import com.example.escuela_escritora_marcela_paz.entity.Usuario
import com.example.escuela_escritora_marcela_paz.repository.AprendizajeRepository
import com.example.escuela_escritora_marcela_paz.repository.ItemRevision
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DocenteViewModelTest {

    private lateinit var unidadRepo: UnidadRepository
    private lateinit var repo: AprendizajeRepository
    private lateinit var usuarioDao: UsuarioDao

    private val hoy = Fechas.inicioHoyUtc()

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        unidadRepo = mockk(relaxed = true)
        repo = mockk(relaxed = true)
        usuarioDao = mockk(relaxed = true)
        every { unidadRepo.autorizadas } returns flowOf(emptyList())
        coEvery { unidadRepo.sincronizarUnidades(any()) } returns null
        coEvery { repo.sincronizarAsignaciones(any()) } returns null
        coEvery { repo.sincronizarInformes(any()) } returns null
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    private fun crearVm() = DocenteViewModel(unidadRepo, repo, usuarioDao)

    private fun asignar(vm: DocenteViewModel, curso: String = "2° Básico A", intentos: String = "2") =
        vm.asignar(
            unidadId = 1, curso = curso, inicio = hoy, fin = hoy + DIA_MS,
            intentos = intentos, notificar = true, permitirVerRespuestas = true
        )

    // ---------- Sincronización ----------

    @Test
    fun alIniciarSincronizaUnidadesAsignacionesEInformes() {
        val vm = crearVm()
        vm.iniciar(5)
        coVerify { unidadRepo.sincronizarUnidades(any()) }
        coVerify { repo.sincronizarAsignaciones(true) }
        coVerify { repo.sincronizarInformes(5) }
        assertNull(vm.errorSync.value)
    }

    @Test
    fun elPrimerErrorDeSincronizacionQuedaVisible() {
        coEvery { repo.sincronizarAsignaciones(any()) } returns "falló asignaciones"
        coEvery { repo.sincronizarInformes(any()) } returns "falló informes"
        val vm = crearVm()
        vm.iniciar(5)
        assertEquals("falló asignaciones", vm.errorSync.value)
    }

    @Test
    fun actualizarSoloFuncionaDespuesDeIniciar() {
        val vm = crearVm()
        vm.actualizar()
        coVerify(exactly = 0) { repo.sincronizarInformes(any()) }
        vm.iniciar(5)
        vm.actualizar()
        coVerify(exactly = 2) { repo.sincronizarInformes(5) }
    }

    @Test
    fun sincronizarUnidadesLlamaAlRepositorio() {
        crearVm().sincronizarUnidades()
        coVerify { unidadRepo.sincronizarUnidades(any()) }
    }

    // ---------- Listas ----------

    @Test
    fun lasAutorizadasVienenDelRepositorio() = runTest {
        every { unidadRepo.autorizadas } returns flowOf(listOf(unidadDePrueba()))
        val vm = crearVm()
        assertEquals(1, vm.autorizadas.first { it.isNotEmpty() }.size)
    }

    @Test
    fun lasAsignacionesSonLasDelDocenteIniciado() = runTest {
        val item = AsignacionConUnidad(
            asignacionDePrueba(inicio = hoy, fin = hoy + DIA_MS), unidadDePrueba()
        )
        every { repo.asignacionesDocente(5) } returns flowOf(listOf(item))
        val vm = crearVm()
        assertTrue(vm.asignaciones.value.isEmpty())
        vm.iniciar(5)
        assertEquals(1, vm.asignaciones.first { it.isNotEmpty() }.size)
    }

    @Test
    fun elResumenPorOARespetaElFiltroDeCurso() = runTest {
        val resumen = ResumenOA("OA 3", "Sumar", "Matemática", 10, 15, 5.5)
        every { repo.resumenPorOA(5, "2° Básico A") } returns flowOf(listOf(resumen))
        val vm = crearVm()
        vm.iniciar(5)
        vm.filtrarCurso("2° Básico A")
        assertEquals("2° Básico A", vm.cursoFiltro.value)
        assertEquals(resumen, vm.resumenOA.first { it.isNotEmpty() }.first())
    }

    // ---------- Asignar ----------

    @Test
    fun asignarSinIniciarNoHaceNada() {
        val vm = crearVm()
        asignar(vm)
        coVerify(exactly = 0) { repo.asignar(any(), any(), any(), any(), any(), any(), any(), any()) }
    }

    @Test
    fun asignarConDatosInvalidosMarcaLosCampos() {
        val vm = crearVm()
        vm.iniciar(5)
        vm.asignar(1, "", null, null, "9", notificar = true, permitirVerRespuestas = true)
        val e = vm.errores.value
        assertNotNull(e.curso)
        assertNotNull(e.fechaInicio)
        assertNotNull(e.fechaFin)
        assertNotNull(e.intentos)
        coVerify(exactly = 0) { repo.asignar(any(), any(), any(), any(), any(), any(), any(), any()) }
    }

    @Test
    fun asignarCorrectoAvisaQueTermino() {
        coEvery { repo.asignar(any(), any(), any(), any(), any(), any(), any(), any()) } returns null
        val vm = crearVm()
        vm.iniciar(5)
        asignar(vm)
        assertTrue(vm.asignadoOk.value)
        coVerify { repo.asignar(1, 5, "2° Básico A", hoy, hoy + DIA_MS, 2, true, true) }
        vm.consumirAsignado()
        assertFalse(vm.asignadoOk.value)
    }

    @Test
    fun siElRepositorioRechazaLaAsignacionMuestraElMotivo() {
        coEvery { repo.asignar(any(), any(), any(), any(), any(), any(), any(), any()) } returns
            "Esta unidad ya está asignada a 2° Básico A."
        val vm = crearVm()
        vm.iniciar(5)
        asignar(vm)
        assertEquals("Esta unidad ya está asignada a 2° Básico A.", vm.errores.value.general)
        assertFalse(vm.asignadoOk.value)
    }

    @Test
    fun siAsignarLanzaUnaExcepcionMuestraUnMensajeGeneral() {
        coEvery { repo.asignar(any(), any(), any(), any(), any(), any(), any(), any()) } throws
            IllegalStateException()
        val vm = crearVm()
        vm.iniciar(5)
        asignar(vm)
        assertEquals("No se pudo asignar la unidad", vm.errores.value.general)
    }

    @Test
    fun nuevaAsignacionLimpiaErroresEIndicador() {
        val vm = crearVm()
        vm.iniciar(5)
        vm.asignar(1, "", null, null, "9", true, true)
        vm.nuevaAsignacion()
        assertFalse(vm.errores.value.hayErrores())
        assertFalse(vm.asignadoOk.value)
    }

    // ---------- Monitoreo e informes ----------

    @Test
    fun lasConsultasDelInformeSeDelegan() = runTest {
        val intento = IntentoPrueba(1, 1, 7, 4, 5, 6.0)
        every { repo.avanceCurso(1, "2° Básico A") } returns flowOf(emptyList())
        every { repo.intentos(1, 7) } returns flowOf(listOf(intento))
        every { repo.observaciones(7, 1) } returns flowOf(emptyList())
        coEvery { repo.revision(1, 1) } returns emptyList<ItemRevision>()
        val vm = crearVm()

        assertTrue(vm.avanceCurso(1, "2° Básico A").first().isEmpty())
        assertEquals(listOf(intento), vm.intentos(1, 7).first())
        assertTrue(vm.observaciones(7, 1).first().isEmpty())
        assertTrue(vm.revision(1, 1).isEmpty())
        coVerify { repo.sincronizarObservaciones(7, 1) }
    }

    @Test
    fun cargarEstudianteMuestraSuNombre() {
        coEvery { usuarioDao.buscarPorId(7) } returns
            Usuario(7, "Ana Pérez", "ana", "", "", Roles.ESTUDIANTE, "2° Básico A")
        coEvery { usuarioDao.buscarPorId(8) } returns null
        val vm = crearVm()

        vm.cargarEstudiante(7)
        assertEquals("Ana Pérez", vm.nombreEstudiante.value)
        vm.cargarEstudiante(8)
        assertEquals("", vm.nombreEstudiante.value)
    }

    @Test
    fun agregarObservacionAvisaElResultado() {
        coEvery { repo.agregarObservacion(5, 7, 1, "Muy buen trabajo") } returns null
        coEvery { repo.agregarObservacion(5, 7, 1, "") } returns "Este campo es obligatorio"
        coEvery { repo.agregarObservacion(5, 7, 1, "falla") } throws IllegalStateException()
        val vm = crearVm()
        val resultados = mutableListOf<String?>()

        vm.agregarObservacion(7, 1, "ignorada") { resultados.add(it) } // sin iniciar: no hace nada
        assertTrue(resultados.isEmpty())

        vm.iniciar(5)
        vm.agregarObservacion(7, 1, "Muy buen trabajo") { resultados.add(it) }
        vm.agregarObservacion(7, 1, "") { resultados.add(it) }
        vm.agregarObservacion(7, 1, "falla") { resultados.add(it) }

        assertEquals(
            listOf(null, "Este campo es obligatorio", "No se pudo guardar la observación"),
            resultados
        )
    }
}
