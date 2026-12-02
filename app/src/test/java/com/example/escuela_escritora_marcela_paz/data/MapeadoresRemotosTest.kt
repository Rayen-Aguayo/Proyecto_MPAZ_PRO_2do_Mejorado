package com.example.escuela_escritora_marcela_paz.data

import com.example.escuela_escritora_marcela_paz.data.remote.AsignacionRemoteDto
import com.example.escuela_escritora_marcela_paz.data.remote.DetalleRespuestaRemoto
import com.example.escuela_escritora_marcela_paz.data.remote.IntentoRemoteDto
import com.example.escuela_escritora_marcela_paz.data.remote.ObservacionRemoteDto
import com.example.escuela_escritora_marcela_paz.data.remote.PreguntaRemoteDto
import com.example.escuela_escritora_marcela_paz.data.remote.UnidadRemoteDto
import com.example.escuela_escritora_marcela_paz.data.remote.respuestas
import com.example.escuela_escritora_marcela_paz.data.remote.toEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MapeadoresRemotosTest {

    @Test
    fun unidadRemotaConservaSusCampos() {
        val e = UnidadRemoteDto(
            id = 7, asignatura = "Lenguaje", titulo = "Cuentos", codigoOA = "OA 3",
            objetivo = "Leer", explicacion = "x", ejemplo = "y", instrucciones = null,
            estado = "AUTORIZADA", creadorId = 2, creadaEn = 123
        ).toEntity()
        assertEquals(7, e.id)
        assertEquals("AUTORIZADA", e.estado)
        assertEquals("", e.instrucciones)
    }

    @Test
    fun preguntaSinCorrectaQuedaEnCero() {
        val e = PreguntaRemoteDto(
            id = 3, unidadId = 7, texto = "¿?", alternativas = listOf("a", "b"),
            correcta = null, esPruebaFinal = true, orden = 1
        ).toEntity()
        assertEquals(0, e.correcta)
        assertEquals("", e.alternativaC)
        assertTrue(e.esPruebaFinal)
    }

    @Test
    fun asignacionRemotaConvierteIdsYBanderas() {
        val e = AsignacionRemoteDto(
            id = 5, unidadId = 7, docenteId = 2, curso = "2° Básico A",
            fechaInicio = 1, fechaFin = 2, maxIntentos = 3,
            notificarCurso = null, permitirVerRespuestas = false
        ).toEntity()
        assertEquals(5, e.id)
        assertEquals(3, e.maxIntentos)
        assertTrue(e.notificarCurso)
        assertFalse(e.permitirVerRespuestas)
    }

    @Test
    fun intentoRemotoSeConvierteConSusRespuestas() {
        val dto = IntentoRemoteDto(
            id = 9, asignacionId = 5, estudianteId = 11, aciertos = 2, total = 3, nota = 5.0, fecha = 99,
            detalle = listOf(
                DetalleRespuestaRemoto(preguntaId = 1, elegida = 0, correcta = true, respuestaCorrecta = 0),
                DetalleRespuestaRemoto(preguntaId = 2, elegida = null, correcta = false, respuestaCorrecta = 3)
            )
        )
        val intento = dto.toEntity()
        val respuestas = dto.respuestas()
        assertEquals(9, intento.id)
        assertEquals(5.0, intento.nota, 0.0)
        assertEquals(2, respuestas.size)
        assertEquals(-1, respuestas[1].elegida)
        assertEquals(3, respuestas[1].respuestaCorrecta)
        assertTrue(respuestas.all { it.intentoId == 9 })
    }

    @Test
    fun intentoSinDetalleNoTieneRespuestas() {
        val dto = IntentoRemoteDto(1, 1, 1, 0, 0, 1.0, 0)
        assertTrue(dto.respuestas().isEmpty())
        assertNull(dto.detalle)
    }

    @Test
    fun observacionRemotaSeConvierte() {
        val e = ObservacionRemoteDto(4, 11, 7, 2, "Muy bien", 55).toEntity()
        assertEquals(4, e.id)
        assertEquals("Muy bien", e.texto)
        assertEquals(55L, e.fecha)
    }
}
