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
import androidx.compose.ui.unit.dp
import com.example.escuela_escritora_marcela_paz.ui.components.BotonAnimado
import com.example.escuela_escritora_marcela_paz.ui.components.Cabecera
import com.example.escuela_escritora_marcela_paz.ui.components.CampoTexto
import com.example.escuela_escritora_marcela_paz.ui.components.MensajeError
import com.example.escuela_escritora_marcela_paz.util.Notificaciones
import com.example.escuela_escritora_marcela_paz.viewmodel.AuthViewModel

/** Recuperación de clave: usuario + nombre completo + clave nueva. */
@Composable
fun RecuperarScreen(authVm: AuthViewModel, onVolver: () -> Unit) {
    val context = LocalContext.current
    val errores by authVm.errores.collectAsState()
    val cargando by authVm.cargando.collectAsState()
    val recuperada by authVm.claveRecuperada.collectAsState()

    var username by rememberSaveable { mutableStateOf("") }
    var nombre by rememberSaveable { mutableStateOf("") }
    var clave by rememberSaveable { mutableStateOf("") }
    var confirmacion by rememberSaveable { mutableStateOf("") }
    var mostrarClave by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) { authVm.limpiarErrores() }

    LaunchedEffect(recuperada) {
        if (recuperada) {
            Notificaciones.mostrar(
                context,
                "Clave actualizada",
                "Ya puedes ingresar con tu clave nueva."
            )
            authVm.consumirClaveRecuperada()
            onVolver()
        }
    }

    Scaffold(topBar = { Cabecera("Recuperar clave", onVolver = onVolver) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                "Escribe tu usuario y tu nombre tal como los registraste, y elige una clave nueva.",
                style = MaterialTheme.typography.bodyLarge
            )
            CampoTexto(username, { username = it }, "Usuario", errores.username)
            CampoTexto(nombre, { nombre = it }, "Nombre registrado", errores.nombre)
            CampoTexto(
                clave, { clave = it }, "Clave nueva (mín. 6, con un número)", errores.clave,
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
                texto = "Cambiar clave",
                onClick = { authVm.recuperarClave(username, nombre, clave, confirmacion) },
                cargando = cargando
            )
        }
    }
}
