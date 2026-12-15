package com.example.escuela_escritora_marcela_paz.repository

import com.example.escuela_escritora_marcela_paz.data.local.dao.UsuarioDao
import com.example.escuela_escritora_marcela_paz.data.remote.AuthApi
import com.example.escuela_escritora_marcela_paz.data.remote.LoginRequest
import com.example.escuela_escritora_marcela_paz.data.remote.LoginResponse
import com.example.escuela_escritora_marcela_paz.data.remote.PerfilRequest
import com.example.escuela_escritora_marcela_paz.data.remote.RecuperarRequest
import com.example.escuela_escritora_marcela_paz.data.remote.RegistroRequest
import com.example.escuela_escritora_marcela_paz.data.remote.UsuarioResponse
import com.example.escuela_escritora_marcela_paz.entity.Usuario
import com.example.escuela_escritora_marcela_paz.util.Roles
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class UsuarioRepositoryTest {

    private lateinit var dao: UsuarioDao
    private lateinit var api: AuthApi
    private lateinit var repo: UsuarioRepository

    @Before
    fun preparar() {
        dao = mockk(relaxed = true)
        api = mockk()
        repo = UsuarioRepository(dao, api)
    }

    @Test
    fun loginRemotoNormalizaElUsuarioYGuardaUnaCopiaLocal() = runTest {
        coEvery { api.login(LoginRequest("ana", "clave1")) } returns
            LoginResponse("jwt", 7, "Ana Pérez", "ana", Roles.ESTUDIANTE, "2° Básico A")

        val sesion = repo.loginRemoto("  ANA ", "clave1")

        assertEquals("jwt", sesion.token)
        assertEquals(7, sesion.usuario.id)
        assertEquals("2° Básico A", sesion.usuario.curso)
        coVerify { dao.guardar(match { it.id == 7 && it.sal.isEmpty() && it.rol == Roles.ESTUDIANTE }) }
    }

    @Test
    fun registrarRemotoSoloEnviaCursoSiEsEstudiante() = runTest {
        val enviada = slot<RegistroRequest>()
        coEvery { api.registrar(capture(enviada)) } returns
            UsuarioResponse(1, "Doc", "doc1", Roles.DOCENTE, null)

        repo.registrarRemoto(" Doc Uno ", " DOC1 ", "clave123", Roles.DOCENTE, "2° Básico A")

        assertEquals("Doc Uno", enviada.captured.nombre)
        assertEquals("doc1", enviada.captured.username)
        assertNull(enviada.captured.curso)
    }

    @Test
    fun registrarRemotoConservaElCursoDelEstudiante() = runTest {
        val enviada = slot<RegistroRequest>()
        coEvery { api.registrar(capture(enviada)) } returns
            UsuarioResponse(2, "Ana", "ana", Roles.ESTUDIANTE, "2° Básico B")

        repo.registrarRemoto("Ana Pérez", "ana", "clave123", Roles.ESTUDIANTE, "2° Básico B")

        assertEquals("2° Básico B", enviada.captured.curso)
    }

    @Test
    fun recuperarClaveEnviaLosDatosLimpios() = runTest {
        val enviada = slot<RecuperarRequest>()
        coEvery { api.recuperar(capture(enviada)) } returns Unit

        repo.recuperarClave(" ANA ", " Ana Pérez ", "nueva123")

        assertEquals(RecuperarRequest("ana", "Ana Pérez", "nueva123"), enviada.captured)
    }

    @Test
    fun actualizarPerfilActualizaLaCopiaLocal() = runTest {
        val existente = Usuario(
            id = 7, nombre = "Ana", username = "ana", sal = "", claveHash = "",
            rol = Roles.ESTUDIANTE, curso = "2° Básico A"
        )
        val enviada = slot<PerfilRequest>()
        coEvery { api.actualizarPerfil("Bearer t", capture(enviada)) } returns
            UsuarioResponse(7, "Ana Nueva", "ana", Roles.ESTUDIANTE, "2° Básico A")
        coEvery { dao.buscarPorId(7) } returns existente

        val resultado = repo.actualizarPerfil("Bearer t", " Ana Nueva ", "", "")

        assertEquals("Ana Nueva", resultado.nombre)
        assertEquals("2° Básico A", resultado.curso)
        assertNull(enviada.captured.claveActual)
        assertNull(enviada.captured.claveNueva)
        coVerify { dao.guardar(resultado) }
    }

    @Test
    fun actualizarPerfilEnviaLasClavesCuandoSeCambian() = runTest {
        val enviada = slot<PerfilRequest>()
        coEvery { api.actualizarPerfil(any(), capture(enviada)) } returns
            UsuarioResponse(3, "Doc", "doc", Roles.DOCENTE, null)
        coEvery { dao.buscarPorId(3) } returns null

        val resultado = repo.actualizarPerfil("Bearer t", "Doc", "vieja123", "nueva123")

        assertEquals("vieja123", enviada.captured.claveActual)
        assertEquals("nueva123", enviada.captured.claveNueva)
        assertEquals(Roles.DOCENTE, resultado.rol) // se crea la copia local si no existía
    }

    @Test
    fun registrarLocalDevuelveFalseSiElUsuarioYaExiste() = runTest {
        coEvery { dao.buscarPorUsername("ana") } returns
            Usuario(1, "Ana", "ana", "sal", "hash", Roles.ESTUDIANTE, "2° Básico A")

        assertFalse(repo.registrar("Ana", " ANA ", "clave123", Roles.ESTUDIANTE, "2° Básico A"))
        coVerify(exactly = 0) { dao.insertar(any()) }
    }

    @Test
    fun loginLocalRechazaUsuariosInexistentesYCopiasDelServidor() = runTest {
        coEvery { dao.buscarPorUsername("nadie") } returns null
        coEvery { dao.buscarPorUsername("copia") } returns
            Usuario(2, "Copia", "copia", "", "", Roles.DOCENTE)

        assertNull(repo.login("nadie", "clave"))
        assertNull(repo.login("copia", "clave")) // la copia del servidor no tiene clave local
    }

    @Test
    fun buscarPorIdDelegaEnElDao() = runTest {
        val u = Usuario(5, "Eva", "eva", "", "", Roles.UTP)
        coEvery { dao.buscarPorId(5) } returns u
        assertEquals(u, repo.buscarPorId(5))
    }

    @Test
    fun noSiembraCuentasDemoSiYaHayUsuarios() = runTest {
        coEvery { dao.cantidad() } returns 3
        repo.sembrarCuentasDemo()
        coVerify(exactly = 0) { dao.insertar(any()) }
    }

    @Test
    fun siembraCuentasDemoSoloConLaBaseVacia() = runTest {
        coEvery { dao.cantidad() } returns 0
        coEvery { dao.buscarPorUsername(any()) } returns
            Usuario(1, "Existente", "x", "s", "h", Roles.UTP)
        repo.sembrarCuentasDemo()
        // Con usuarios ya existentes por nombre no inserta nada, pero sí consultó las tres cuentas.
        coVerify(exactly = 3) { dao.buscarPorUsername(any()) }
    }
}
