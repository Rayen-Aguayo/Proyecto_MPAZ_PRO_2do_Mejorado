package com.example.escuela_escritora_marcela_paz.viewmodel

import com.example.escuela_escritora_marcela_paz.entity.Usuario
import com.example.escuela_escritora_marcela_paz.repository.SesionRemota
import com.example.escuela_escritora_marcela_paz.repository.UsuarioRepository
import com.example.escuela_escritora_marcela_paz.session.SesionDataStore
import com.example.escuela_escritora_marcela_paz.util.Roles
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

/**
 * Pruebas del AuthViewModel. Se mockean el repositorio (servidor + Room) y la sesión (DataStore)
 * para probar solo la lógica del ViewModel: validaciones, estados y manejo de errores.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private lateinit var repo: UsuarioRepository
    private lateinit var sesion: SesionDataStore

    private val alumna = Usuario(
        id = 7, nombre = "Ana Pérez", username = "ana", sal = "", claveHash = "",
        rol = Roles.ESTUDIANTE, curso = "2° Básico A"
    )

    @Before
    fun preparar() {
        Dispatchers.setMain(dispatcher)
        repo = mockk(relaxed = true)
        sesion = mockk(relaxed = true)
        every { sesion.usuarioId } returns flowOf(null)
        every { sesion.token } returns flowOf("jwt")
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    private fun crearVm() = AuthViewModel(repo, sesion, dispatcher)

    private fun http(codigo: Int) = HttpException(
        Response.error<Any>(codigo, "".toResponseBody("application/json".toMediaType()))
    )

    // ---------- Sesión guardada ----------

    @Test
    fun sinSesionGuardadaQuedaListoYSinUsuario() {
        val vm = crearVm()
        assertTrue(vm.sesionLista.value)
        assertNull(vm.usuario.value)
    }

    @Test
    fun conSesionGuardadaRestauraAlUsuario() {
        every { sesion.usuarioId } returns flowOf(7)
        coEvery { repo.buscarPorId(7) } returns alumna
        val vm = crearVm()
        assertEquals(alumna, vm.usuario.value)
        assertTrue(vm.sesionLista.value)
    }

    @Test
    fun siFallaLaRestauracionIgualQuedaListo() {
        coEvery { repo.sembrarCuentasDemo() } throws IllegalStateException("room caído")
        val vm = crearVm()
        assertTrue(vm.sesionLista.value)
        assertNull(vm.usuario.value)
    }

    // ---------- Login ----------

    @Test
    fun loginConCamposVaciosMuestraErroresYNoLlamaAlServidor() {
        val vm = crearVm()
        vm.login("", "")
        assertEquals("El usuario es obligatorio", vm.errores.value.username)
        assertEquals("La clave es obligatoria", vm.errores.value.clave)
        coVerify(exactly = 0) { repo.loginRemoto(any(), any()) }
    }

    @Test
    fun loginCorrectoGuardaLaSesionYPublicaAlUsuario() {
        coEvery { repo.loginRemoto("ana", "clave1") } returns SesionRemota(alumna, "jwt")
        val vm = crearVm()
        vm.login("ana", "clave1")
        assertEquals(alumna, vm.usuario.value)
        assertFalse(vm.cargando.value)
        coVerify { sesion.guardarSesion(7, Roles.ESTUDIANTE, "Ana Pérez", "jwt") }
    }

    @Test
    fun loginConClaveIncorrectaMuestraMensajeGeneral() {
        coEvery { repo.loginRemoto(any(), any()) } throws http(401)
        val vm = crearVm()
        vm.login("ana", "mala")
        assertEquals("Usuario o clave incorrectos", vm.errores.value.general)
        assertNull(vm.usuario.value)
        assertFalse(vm.cargando.value)
    }

    @Test
    fun loginConErrorDelServidorMuestraElCodigo() {
        coEvery { repo.loginRemoto(any(), any()) } throws http(500)
        val vm = crearVm()
        vm.login("ana", "clave1")
        assertEquals("Error del servidor (500)", vm.errores.value.general)
    }

    @Test
    fun sinConexionEntraConLaCuentaLocalDePrueba() {
        coEvery { repo.loginRemoto(any(), any()) } throws IOException("sin red")
        coEvery { repo.login("alumno", "alumno123") } returns alumna
        val vm = crearVm()
        vm.login("alumno", "alumno123")
        assertEquals(alumna, vm.usuario.value)
        coVerify { sesion.guardarSesion(7, Roles.ESTUDIANTE, "Ana Pérez") }
    }

    @Test
    fun sinConexionYSinCuentaLocalAvisaQueNoHayServidor() {
        coEvery { repo.loginRemoto(any(), any()) } throws IOException("sin red")
        coEvery { repo.login(any(), any()) } returns null
        val vm = crearVm()
        vm.login("ana", "clave1")
        assertEquals("No se pudo conectar con el servidor", vm.errores.value.general)
        assertNull(vm.usuario.value)
    }

    @Test
    fun loginConErrorInesperadoMuestraMensajeGenerico() {
        coEvery { repo.loginRemoto(any(), any()) } throws IllegalStateException("boom")
        val vm = crearVm()
        vm.login("ana", "clave1")
        assertEquals("No se pudo iniciar sesión", vm.errores.value.general)
    }

    // ---------- Registro ----------

    @Test
    fun registroConDatosInvalidosMarcaCadaCampo() {
        val vm = crearVm()
        vm.registrar("", "ab", "123", "999", "", "")
        val e = vm.errores.value
        assertNotNull(e.nombre)
        assertNotNull(e.username)
        assertNotNull(e.clave)
        assertNotNull(e.confirmacion)
        assertNotNull(e.rol)
        assertNull(e.curso)
        coVerify(exactly = 0) { repo.registrarRemoto(any(), any(), any(), any(), any()) }
    }

    @Test
    fun estudianteSinCursoRecibeErrorDeCurso() {
        val vm = crearVm()
        vm.registrar("Ana Pérez", "anaperez", "clave123", "clave123", Roles.ESTUDIANTE, "")
        assertEquals("Selecciona un curso", vm.errores.value.curso)
    }

    @Test
    fun registroCorrectoActivaElIndicadorDeExito() {
        val vm = crearVm()
        vm.registrar("Docente Uno", "docente1", "clave123", "clave123", Roles.DOCENTE)
        assertTrue(vm.registroExitoso.value)
        assertFalse(vm.errores.value.hayErrores())
        vm.consumirRegistroExitoso()
        assertFalse(vm.registroExitoso.value)
    }

    @Test
    fun usuarioRepetidoMarcaElCampoUsuario() {
        coEvery { repo.registrarRemoto(any(), any(), any(), any(), any()) } throws http(409)
        val vm = crearVm()
        vm.registrar("Docente Uno", "docente1", "clave123", "clave123", Roles.DOCENTE)
        assertEquals("Ese usuario ya existe", vm.errores.value.username)
        assertFalse(vm.registroExitoso.value)
    }

    @Test
    fun registroConDatosRechazadosPorElServidor() {
        coEvery { repo.registrarRemoto(any(), any(), any(), any(), any()) } throws http(400)
        val vm = crearVm()
        vm.registrar("Docente Uno", "docente1", "clave123", "clave123", Roles.DOCENTE)
        assertEquals("Los datos no son válidos para el servidor", vm.errores.value.general)
    }

    @Test
    fun registroSinConexionAvisa() {
        coEvery { repo.registrarRemoto(any(), any(), any(), any(), any()) } throws IOException()
        val vm = crearVm()
        vm.registrar("Docente Uno", "docente1", "clave123", "clave123", Roles.DOCENTE)
        assertEquals("No se pudo conectar con el servidor", vm.errores.value.general)
    }

    // ---------- Recuperar clave ----------

    @Test
    fun recuperarClaveValidaLosCampos() {
        val vm = crearVm()
        vm.recuperarClave("ab", "", "123", "456")
        val e = vm.errores.value
        assertNotNull(e.username)
        assertNotNull(e.nombre)
        assertNotNull(e.clave)
        assertNotNull(e.confirmacion)
        coVerify(exactly = 0) { repo.recuperarClave(any(), any(), any()) }
    }

    @Test
    fun recuperarClaveCorrectaActivaElIndicador() {
        val vm = crearVm()
        vm.recuperarClave("ana", "Ana Pérez", "nueva123", "nueva123")
        assertTrue(vm.claveRecuperada.value)
        coVerify { repo.recuperarClave("ana", "Ana Pérez", "nueva123") }
        vm.consumirClaveRecuperada()
        assertFalse(vm.claveRecuperada.value)
    }

    @Test
    fun recuperarClaveConDatosQueNoCoincidenMuestraElMensaje() {
        coEvery { repo.recuperarClave(any(), any(), any()) } throws http(404)
        val vm = crearVm()
        vm.recuperarClave("ana", "Otra Persona", "nueva123", "nueva123")
        assertEquals("Los datos no coinciden con ningún usuario", vm.errores.value.general)
        assertFalse(vm.claveRecuperada.value)
    }

    @Test
    fun recuperarClaveSinConexionAvisa() {
        coEvery { repo.recuperarClave(any(), any(), any()) } throws IOException()
        val vm = crearVm()
        vm.recuperarClave("ana", "Ana Pérez", "nueva123", "nueva123")
        assertEquals("No se pudo conectar con el servidor", vm.errores.value.general)
    }

    // ---------- Perfil ----------

    @Test
    fun perfilSoloConNombreNoPideClaves() {
        coEvery { repo.actualizarPerfil("Bearer jwt", "Ana Nueva", "", "") } returns
            alumna.copy(nombre = "Ana Nueva")
        val vm = crearVm()
        vm.actualizarPerfil("Ana Nueva", "", "", "")
        assertTrue(vm.perfilActualizado.value)
        assertEquals("Ana Nueva", vm.usuario.value?.nombre)
        coVerify { sesion.guardarSesion(7, Roles.ESTUDIANTE, "Ana Nueva", "jwt") }
        vm.consumirPerfilActualizado()
        assertFalse(vm.perfilActualizado.value)
    }

    @Test
    fun cambiarClaveExigeLaClaveActualYConfirmacion() {
        val vm = crearVm()
        vm.actualizarPerfil("Ana Pérez", "", "nueva123", "otra123")
        val e = vm.errores.value
        assertNotNull(e.claveActual)
        assertNotNull(e.confirmacion)
        assertFalse(vm.perfilActualizado.value)
    }

    @Test
    fun perfilConNombreInvalidoMarcaElCampo() {
        val vm = crearVm()
        vm.actualizarPerfil("", "", "", "")
        assertNotNull(vm.errores.value.nombre)
    }

    @Test
    fun claveActualIncorrectaSeMuestraEnSuCampo() {
        coEvery { repo.actualizarPerfil(any(), any(), any(), any()) } throws http(403)
        val vm = crearVm()
        vm.actualizarPerfil("Ana Pérez", "mala", "nueva123", "nueva123")
        assertEquals("La clave actual no es correcta", vm.errores.value.claveActual)
        assertFalse(vm.perfilActualizado.value)
    }

    @Test
    fun perfilSinTokenPideIniciarSesionConElServidor() {
        every { sesion.token } returns flowOf(null)
        val vm = crearVm()
        vm.actualizarPerfil("Ana Pérez", "", "", "")
        assertNotNull(vm.errores.value.general)
        coVerify(exactly = 0) { repo.actualizarPerfil(any(), any(), any(), any()) }
    }

    @Test
    fun perfilSinConexionAvisa() {
        coEvery { repo.actualizarPerfil(any(), any(), any(), any()) } throws IOException()
        val vm = crearVm()
        vm.actualizarPerfil("Ana Pérez", "", "", "")
        assertEquals("No se pudo conectar con el servidor", vm.errores.value.general)
    }

    @Test
    fun perfilConErrorInesperadoMuestraMensajeGenerico() {
        coEvery { repo.actualizarPerfil(any(), any(), any(), any()) } throws http(500)
        val vm = crearVm()
        vm.actualizarPerfil("Ana Pérez", "", "", "")
        assertEquals("No se pudo guardar el perfil", vm.errores.value.general)
    }

    // ---------- Cierre de sesión y errores ----------

    @Test
    fun cerrarSesionLimpiaAlUsuarioYLaSesionGuardada() {
        coEvery { repo.loginRemoto(any(), any()) } returns SesionRemota(alumna, "jwt")
        val vm = crearVm()
        vm.login("ana", "clave1")
        assertNotNull(vm.usuario.value)
        vm.cerrarSesion()
        assertNull(vm.usuario.value)
        coVerify { sesion.cerrarSesion() }
    }

    @Test
    fun limpiarErroresDejaElEstadoInicial() {
        val vm = crearVm()
        vm.login("", "")
        assertTrue(vm.errores.value.hayErrores())
        vm.limpiarErrores()
        assertFalse(vm.errores.value.hayErrores())
    }
}
