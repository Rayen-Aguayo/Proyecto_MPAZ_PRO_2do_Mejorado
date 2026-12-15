package com.example.escuela_escritora_marcela_paz.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Clase base de los ViewModel con estado de carga compartido (herencia).
 * Los hijos solo escriben su lógica dentro de [lanzarConCarga].
 */
abstract class BaseViewModel : ViewModel() {

    protected val _cargando = MutableStateFlow(false)
    val cargando: StateFlow<Boolean> = _cargando.asStateFlow()

    /** Ejecuta [bloque] en viewModelScope encendiendo y apagando el indicador de carga. */
    protected fun lanzarConCarga(bloque: suspend () -> Unit) {
        viewModelScope.launch {
            _cargando.value = true
            try {
                bloque()
            } finally {
                _cargando.value = false
            }
        }
    }
}
