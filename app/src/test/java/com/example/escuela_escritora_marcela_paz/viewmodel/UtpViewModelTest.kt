package com.example.escuela_escritora_marcela_paz.viewmodel

import android.net.Uri
import com.example.escuela_escritora_marcela_paz.entity.Pregunta
import com.example.escuela_escritora_marcela_paz.entity.Unidad
import com.example.escuela_escritora_marcela_paz.httpError
import com.example.escuela_escritora_marcela_paz.repository.UnidadRepository
import com.example.escuela_escritora_marcela_paz.unidadDePrueba
import com.example.escuela_escritora_marcela_paz.util.EstadoUnidad
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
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
class UtpViewModelTest {

    private lateinit var repo: UnidadRepository
    private var imagenCopiada: String? = "/interno/foto.jpg"

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        repo = mockk(relaxed = true)
        every { repo.todas } returns flowOf(emptyList())
        coEvery { repo.sincronizarUnidades(any()) } returns null
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    private fun crearVm() = UtpViewModel(repo) { imagenCopiada }

    private fun llenarFormularioValido(vm: UtpViewModel) {
        vm.actualizar {
            it.copy(
                asignatura = "Matemática",
                titulo = "  Sumas hasta 100  ",
                codigoOA = "oa3",
                objetivo = "Sumar números hasta 100",
                explicacion = "Sumar es juntar cantidades para saber el total",
                ejemplo = "2 + 2 = 4",
                instrucciones = "Lee con atención cada ejemplo"
            )
        }
    }

    @Test
    fun alIniciarSincronizaLasUnidadesYMuestraElErrorSiFalla() {
        coEvery { repo.sincronizarUnidades(any()) } returns "Sin conexión"
        val vm = crearVm()
        assertEquals("Sin conexión", vm.mensaje.value)
        vm.limpiarMensaje()
        assertNull(vm.mensaje.value)
    }

    @Test
    fun laListaDeUnidadesVieneDelRepositorio() = runTest {
        every { repo.todas } returns flowOf(listOf(unidadDePrueba()))
        val vm = crearVm()
        assertEquals(1, vm.unidades.first { it.isNotEmpty() }.size)
    }

    @Test
    fun formularioVacioMuestraErroresYNoGuarda() {
        val vm = crearVm()
        vm.guardar(creadorId = 10)
        val e = vm.errores.value
        assertNotNull(e.asignatura)
        assertNotNull(e.titulo)
        assertNotNull(e.codigoOA)
        assertNotNull(e.objetivo)
        assertNotNull(e.explicacion)
        assertNotNull(e.ejemplo)
        assertNotNull(e.instrucciones)
        coVerify(exactly = 0) { repo.guardar(any()) }
    }

    @Test
    fun guardarNormalizaLosDatosYAvisaQueTermino() {
        val guardada = slot<Unidad>()
        coEvery { repo.guardar(capture(guardada)) } returns null
        val vm = crearVm()
        llenarFormularioValido(vm)

        vm.guardar(creadorId = 10)

        assertTrue(vm.guardadoOk.value)
        assertEquals("Sumas hasta 100", guardada.captured.titulo)
        assertEquals("OA 3", guardada.captured.codigoOA)
        assertEquals(10, guardada.captured.creadorId)
        assertEquals(0, guardada.captured.id)
        vm.consumirGuardado()
        assertFalse(vm.guardadoOk.value)
    }

    @Test
    fun siElRepositorioRechazaMuestraSuMotivo() {
        coEvery { repo.guardar(any()) } returns "Una unidad autorizada no se puede editar."
        val vm = crearVm()
        llenarFormularioValido(vm)
        vm.guardar(10)
        assertEquals("Una unidad autorizada no se puede editar.", vm.errores.value.general)
        assertFalse(vm.guardadoOk.value)
    }

    @Test
    fun siGuardarLanzaUnaExcepcionMuestraUnMensajeGeneral() {
        coEvery { repo.guardar(any()) } throws IllegalStateException("room")
        val vm = crearVm()
        llenarFormularioValido(vm)
        vm.guardar(10)
        assertEquals("No se pudo guardar la unidad", vm.errores.value.general)
    }

    @Test
    fun editarCargaLosDatosDeLaUnidadYGuardaConSuId() {
        coEvery { repo.buscar(4) } returns unidadDePrueba(EstadoUnidad.BORRADOR, id = 4)
        val guardada = slot<Unidad>()
        coEvery { repo.guardar(capture(guardada)) } returns null
        val vm = crearVm()

        vm.cargarParaEditar(4)
        assertEquals("Sumas hasta 100", vm.formulario.value.titulo)
        vm.actualizar { it.copy(instrucciones = "Lee con atención cada ejemplo") }
        vm.guardar(10)

        assertEquals(4, guardada.captured.id)
    }

    @Test
    fun editarUnaUnidadQueNoExisteNoCambiaElFormulario() {
        coEvery { repo.buscar(99) } returns null
        val vm = crearVm()
        vm.cargarParaEditar(99)
        assertEquals("", vm.formulario.value.titulo)
    }

    @Test
    fun nuevoFormularioLimpiaTodo() {
        val vm = crearVm()
        llenarFormularioValido(vm)
        vm.guardar(10)
        vm.nuevoFormulario()
        assertEquals("", vm.formulario.value.titulo)
        assertFalse(vm.errores.value.hayErrores())
        assertFalse(vm.guardadoOk.value)
    }

    @Test
    fun elegirImagenGuardaLaRutaInternaOAvisaSiFalla() {
        val vm = crearVm()
        val uri = mockk<Uri>()

        vm.elegirImagen(uri)
        assertEquals("/interno/foto.jpg", vm.formulario.value.imagenUri)

        vm.quitarImagen()
        assertNull(vm.formulario.value.imagenUri)

        imagenCopiada = null
        vm.elegirImagen(uri)
        assertEquals("No se pudo cargar la imagen", vm.errores.value.general)
    }

    @Test
    fun cambiarEstadoMuestraElMensajeDelRepositorio() {
        coEvery { repo.cambiarEstado(1, EstadoUnidad.EN_REVISION) } returns "Agrega al menos un desafío"
        val vm = crearVm()
        vm.cambiarEstado(1, EstadoUnidad.EN_REVISION)
        assertEquals("Agrega al menos un desafío", vm.mensaje.value)
    }

    @Test
    fun cambiarEstadoCorrectoNoDejaMensaje() {
        coEvery { repo.cambiarEstado(any(), any()) } returns null
        val vm = crearVm()
        vm.cambiarEstado(1, EstadoUnidad.AUTORIZADA)
        assertNull(vm.mensaje.value)
    }

    @Test
    fun cambiarEstadoConExcepcionAvisa() {
        coEvery { repo.cambiarEstado(any(), any()) } throws httpError(500)
        val vm = crearVm()
        vm.cambiarEstado(1, EstadoUnidad.AUTORIZADA)
        assertEquals("No se pudo cambiar el estado", vm.mensaje.value)
    }

    @Test
    fun validarPreguntaRevisaCadaCampo() {
        val vm = crearVm()
        assertTrue(vm.validarPregunta(PreguntaForm()).hayErrores())
        val buena = PreguntaForm("¿Cuánto es 2 + 2?", "3", "4", "5", "6", correcta = 1)
        assertFalse(vm.validarPregunta(buena).hayErrores())
    }

    @Test
    fun agregarPreguntaArmaLaEntidadConLosTextosLimpios() {
        val guardada = slot<Pregunta>()
        coEvery { repo.agregarPregunta(capture(guardada)) } returns null
        val vm = crearVm()

        vm.agregarPregunta(3, PreguntaForm(" ¿Cuánto es 2 + 2? ", " 3", "4 ", "5", "6", 1), esPruebaFinal = true)

        assertEquals(3, guardada.captured.unidadId)
        assertEquals("¿Cuánto es 2 + 2?", guardada.captured.texto)
        assertEquals("3", guardada.captured.alternativaA)
        assertTrue(guardada.captured.esPruebaFinal)
        assertNull(vm.mensaje.value)
    }

    @Test
    fun agregarOEliminarPreguntaConErrorAvisa() {
        coEvery { repo.agregarPregunta(any()) } throws IllegalStateException()
        coEvery { repo.eliminarPregunta(any()) } throws IllegalStateException()
        val vm = crearVm()

        vm.agregarPregunta(1, PreguntaForm("¿Cuánto es 2 + 2?", "3", "4", "5", "6", 1), false)
        assertEquals("No se pudo guardar la pregunta", vm.mensaje.value)

        vm.eliminarPregunta(7)
        assertEquals("No se pudo eliminar la pregunta", vm.mensaje.value)
    }

    @Test
    fun eliminarPreguntaMuestraElMotivoDelRepositorio() {
        coEvery { repo.eliminarPregunta(7) } returns "Una unidad autorizada no admite cambios"
        val vm = crearVm()
        vm.eliminarPregunta(7)
        assertEquals("Una unidad autorizada no admite cambios", vm.mensaje.value)
    }

    @Test
    fun preguntasSincronizaYDevuelveLasLocales() = runTest {
        every { repo.preguntasDe(2) } returns flowOf(emptyList())
        val vm = crearVm()
        assertTrue(vm.preguntas(2).first().isEmpty())
        coVerify { repo.sincronizarPreguntas(2) }
    }
}
