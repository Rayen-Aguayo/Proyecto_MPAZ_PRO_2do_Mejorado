package com.example.escuela_escritora_marcela_paz.ui.screens.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.escuela_escritora_marcela_paz.ui.components.BotonAnimado
import com.example.escuela_escritora_marcela_paz.ui.components.Cabecera
import com.example.escuela_escritora_marcela_paz.ui.components.CampoTexto
import com.example.escuela_escritora_marcela_paz.ui.components.MensajeError
import com.example.escuela_escritora_marcela_paz.util.Notificaciones
import com.example.escuela_escritora_marcela_paz.util.PerfilRol
import com.example.escuela_escritora_marcela_paz.viewmodel.AuthViewModel

/** Modificación de perfil: nombre y, opcionalmente, clave (pide la clave actual). */
@Composable
fun PerfilScreen(authVm: AuthViewModel, onVolver: () -> Unit) {
    val context = LocalContext.current
    val usuario by authVm.usuario.collectAsState()
    val errores by authVm.errores.collectAsState()
    val cargando by authVm.cargando.collectAsState()
    val actualizado by authVm.perfilActualizado.collectAsState()

    var nombre by rememberSaveable { mutableStateOf(usuario?.nombre ?: "") }
    var claveActual by rememberSaveable { mutableStateOf("") }
    var claveNueva by rememberSaveable { mutableStateOf("") }
    var confirmacion by rememberSaveable { mutableStateOf("") }
    var mostrarClave by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) { authVm.limpiarErrores() }

    LaunchedEffect(actualizado) {
        if (actualizado) {
            Notificaciones.mostrar(context, "Perfil actualizado", "Tus datos se guardaron.")
            authVm.consumirPerfilActualizado()
            onVolver()
        }
    }

    Scaffold(topBar = { Cabecera("Mi perfil", onVolver = onVolver) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            usuario?.let { u ->
                val perfil = PerfilRol.desde(u.rol)
                Text(
                    perfil.etiqueta,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(perfil.resumen, style = MaterialTheme.typography.bodyMedium)
                Text("Usuario: ${u.username}", style = MaterialTheme.typography.bodyLarge)
                if (u.curso != null) {
                    Text("Curso: ${u.curso}", style = MaterialTheme.typography.bodyLarge)
                }
            }

            CampoTexto(nombre, { nombre = it }, "Nombre", errores.nombre)

            Text(
                "Cambiar clave (opcional)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            CampoTexto(
                claveActual, { claveActual = it }, "Clave actual", errores.claveActual,
                esClave = true, mostrarClave = mostrarClave
            )
            CampoTexto(
                claveNueva, { claveNueva = it }, "Clave nueva (mín. 6, con un número)", errores.clave,
                esClave = true, mostrarClave = mostrarClave
            )
            CampoTexto(
                confirmacion, { confirmacion = it }, "Repite la clave nueva", errores.confirmacion,
                esClave = true, mostrarClave = mostrarClave
            )
            TextButton(onClick = { mostrarClave = !mostrarClave }) {
                Text(if (mostrarClave) "Ocultar claves" else "Mostrar claves")
            }

            MensajeError(errores.general)

            BotonAnimado(
                texto = "Guardar cambios",
                onClick = { authVm.actualizarPerfil(nombre, claveActual, claveNueva, confirmacion) },
                cargando = cargando
            )
        }
    }
}
