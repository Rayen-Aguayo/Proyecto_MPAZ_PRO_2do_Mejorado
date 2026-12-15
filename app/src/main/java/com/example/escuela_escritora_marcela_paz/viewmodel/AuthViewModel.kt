package com.example.escuela_escritora_marcela_paz.viewmodel

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.escuela_escritora_marcela_paz.data.local.AppDatabase
import com.example.escuela_escritora_marcela_paz.entity.Usuario
import com.example.escuela_escritora_marcela_paz.repository.UsuarioRepository
import com.example.escuela_escritora_marcela_paz.session.SesionDataStore
import com.example.escuela_escritora_marcela_paz.util.ErrorApp
import com.example.escuela_escritora_marcela_paz.util.Roles
import com.example.escuela_escritora_marcela_paz.util.Validadores
import com.example.escuela_escritora_marcela_paz.util.comoErrorAuth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class AuthErrores(
    val nombre: String? = null,
    val username: String? = null,
    val clave: String? = null,
    val confirmacion: String? = null,
    val rol: String? = null,
    val curso: String? = null,
    val general: String? = null,
    val claveActual: String? = null
) {
    fun hayErrores() = listOf(nombre, username, clave, confirmacion, rol, curso, general, claveActual)
        .any { it != null }
}

/**
 * ViewModel de autenticación. Recibe sus dependencias por constructor (inyección) para poder
 * probarlo con mocks; en la app las crea [Factory].
 */
class AuthViewModel(
    private val repositorio: UsuarioRepository,
    private val sesion: SesionDataStore,
    private val dispatcherIO: CoroutineDispatcher = Dispatchers.Default
) : BaseViewModel() {

    private val _errores = MutableStateFlow(AuthErrores())
    val errores: StateFlow<AuthErrores> = _errores.asStateFlow()

    private val _registroExitoso = MutableStateFlow(false)
    val registroExitoso: StateFlow<Boolean> = _registroExitoso.asStateFlow()

    private val _claveRecuperada = MutableStateFlow(false)
    val claveRecuperada: StateFlow<Boolean> = _claveRecuperada.asStateFlow()

    private val _perfilActualizado = MutableStateFlow(false)
    val perfilActualizado: StateFlow<Boolean> = _perfilActualizado.asStateFlow()

    private val _usuario = MutableStateFlow<Usuario?>(null)
    val usuario: StateFlow<Usuario?> = _usuario.asStateFlow()

    /** true cuando ya se revisó si había una sesión guardada. */
    private val _sesionLista = MutableStateFlow(false)
    val sesionLista: StateFlow<Boolean> = _sesionLista.asStateFlow()

    init {
        restaurarSesion()
    }

    private fun restaurarSesion() {
        viewModelScope.launch {
            try {
                // Cuentas de prueba (utp / docente / alumno) la primera vez que se abre la app.
                withContext(dispatcherIO) { repositorio.sembrarCuentasDemo() }

                val id = sesion.usuarioId.first()
                if (id != null) _usuario.value = repositorio.buscarPorId(id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _usuario.value = null
            } finally {
                _sesionLista.value = true
            }
        }
    }

    fun registrar(
        nombre: String,
        username: String,
        clave: String,
        confirmacion: String,
        rol: String,
        curso: String = ""
    ) {
        val errores = AuthErrores(
            nombre = Validadores.nombre(nombre),
            username = Validadores.username(username),
            clave = Validadores.clave(clave),
            confirmacion = Validadores.confirmacion(clave, confirmacion),
            rol = Validadores.rol(rol),
            curso = if (rol == Roles.ESTUDIANTE) Validadores.curso(curso) else null
        )
        _errores.value = errores
        if (errores.hayErrores()) return

        lanzarConCarga {
            try {
                repositorio.registrarRemoto(nombre, username, clave, rol, curso)
                _registroExitoso.value = true
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _errores.value = when (val error = e.comoErrorAuth()) {
                    is ErrorApp.UsuarioExistente -> errores.copy(username = "Ese usuario ya existe")
                    is ErrorApp.SinConexion -> errores.copy(general = "No se pudo conectar con el servidor")
                    is ErrorApp.ErrorServidor ->
                        if (error.codigo == 400) {
                            errores.copy(general = "Los datos no son válidos para el servidor")
                        } else {
                            errores.copy(general = "Error del servidor (${error.codigo})")
                        }
                    else -> errores.copy(general = "No se pudo completar el registro")
                }
            }
        }
    }

    fun login(username: String, clave: String) {
        val errores = AuthErrores(
            username = if (username.isBlank()) "El usuario es obligatorio" else null,
            clave = if (clave.isBlank()) "La clave es obligatoria" else null
        )
        _errores.value = errores
        if (errores.hayErrores()) return

        lanzarConCarga {
            try {
                val remota = repositorio.loginRemoto(username, clave)
                sesion.guardarSesion(
                    remota.usuario.id, remota.usuario.rol, remota.usuario.nombre, remota.token
                )
                _usuario.value = remota.usuario
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                when (val error = e.comoErrorAuth()) {
                    // Sin conexión con el servidor: se intenta con las cuentas locales de prueba.
                    is ErrorApp.SinConexion -> iniciarSesionLocal(username, clave)
                    is ErrorApp.CredencialesInvalidas ->
                        _errores.value = AuthErrores(general = "Usuario o clave incorrectos")
                    is ErrorApp.ErrorServidor ->
                        _errores.value = AuthErrores(general = "Error del servidor (${error.codigo})")
                    else -> _errores.value = AuthErrores(general = "No se pudo iniciar sesión")
                }
            }
        }
    }

    private suspend fun iniciarSesionLocal(username: String, clave: String) {
        val local = repositorio.login(username, clave)
        if (local == null) {
            _errores.value = AuthErrores(general = "No se pudo conectar con el servidor")
        } else {
            sesion.guardarSesion(local.id, local.rol, local.nombre)
            _usuario.value = local
        }
    }

    /** Recuperación de clave: usuario + nombre completo + clave nueva (con confirmación). */
    fun recuperarClave(username: String, nombre: String, nuevaClave: String, confirmacion: String) {
        val errores = AuthErrores(
            username = Validadores.username(username),
            nombre = Validadores.nombre(nombre),
            clave = Validadores.clave(nuevaClave),
            confirmacion = Validadores.confirmacion(nuevaClave, confirmacion)
        )
        _errores.value = errores
        if (errores.hayErrores()) return

        lanzarConCarga {
            try {
                repositorio.recuperarClave(username, nombre, nuevaClave)
                _claveRecuperada.value = true
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _errores.value = when (val error = e.comoErrorAuth()) {
                    is ErrorApp.DatosNoCoinciden -> AuthErrores(general = error.message)
                    is ErrorApp.SinConexion -> AuthErrores(general = "No se pudo conectar con el servidor")
                    else -> AuthErrores(general = "No se pudo recuperar la clave")
                }
            }
        }
    }

    /** Modificación de perfil. La clave solo cambia si se escribe una clave nueva. */
    fun actualizarPerfil(
        nombre: String,
        claveActual: String,
        claveNueva: String,
        confirmacion: String
    ) {
        val cambiaClave = claveNueva.isNotBlank()
        val errores = AuthErrores(
            nombre = Validadores.nombre(nombre),
            claveActual = if (cambiaClave) Validadores.claveActual(claveActual) else null,
            clave = Validadores.claveNuevaOpcional(claveNueva),
            confirmacion = if (cambiaClave) Validadores.confirmacion(claveNueva, confirmacion) else null
        )
        _errores.value = errores
        if (errores.hayErrores()) return

        lanzarConCarga {
            try {
                val token = sesion.token.first()
                if (token.isNullOrBlank()) {
                    _errores.value = AuthErrores(
                        general = "Necesitas iniciar sesión con el servidor para editar tu perfil"
                    )
                } else {
                    val actualizado = repositorio.actualizarPerfil(
                        "Bearer $token", nombre, claveActual, claveNueva
                    )
                    sesion.guardarSesion(actualizado.id, actualizado.rol, actualizado.nombre, token)
                    _usuario.value = actualizado
                    _perfilActualizado.value = true
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _errores.value = when (e.comoErrorAuth()) {
                    is ErrorApp.ClaveActualIncorrecta ->
                        AuthErrores(claveActual = "La clave actual no es correcta")
                    is ErrorApp.SinConexion ->
                        AuthErrores(general = "No se pudo conectar con el servidor")
                    else -> AuthErrores(general = "No se pudo guardar el perfil")
                }
            }
        }
    }

    fun cerrarSesion() {
        viewModelScope.launch {
            sesion.cerrarSesion()
            _usuario.value = null
        }
    }

    fun limpiarErrores() {
        _errores.value = AuthErrores()
    }

    fun consumirRegistroExitoso() {
        _registroExitoso.value = false
    }

    fun consumirClaveRecuperada() {
        _claveRecuperada.value = false
    }

    fun consumirPerfilActualizado() {
        _perfilActualizado.value = false
    }

    /** Crea el ViewModel con sus dependencias reales (Room, DataStore y Retrofit). */
    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val repositorio = UsuarioRepository(AppDatabase.getInstance(application).usuarioDao())
            return AuthViewModel(repositorio, SesionDataStore(application)) as T
        }
    }
}
