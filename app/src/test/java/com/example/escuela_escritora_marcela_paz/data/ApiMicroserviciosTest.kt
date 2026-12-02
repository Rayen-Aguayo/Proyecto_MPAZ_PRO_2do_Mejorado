package com.example.escuela_escritora_marcela_paz.data

import com.example.escuela_escritora_marcela_paz.data.remote.AsignacionApi
import com.example.escuela_escritora_marcela_paz.data.remote.AsignacionRemoteRequest
import com.example.escuela_escritora_marcela_paz.data.remote.AuthApi
import com.example.escuela_escritora_marcela_paz.data.remote.ClimaApi
import com.example.escuela_escritora_marcela_paz.data.remote.EvaluacionApi
import com.example.escuela_escritora_marcela_paz.data.remote.IntentoRemoteRequest
import com.example.escuela_escritora_marcela_paz.data.remote.LoginRequest
import com.example.escuela_escritora_marcela_paz.data.remote.ObservacionRemoteRequest
import com.example.escuela_escritora_marcela_paz.data.remote.ResolverRemoteRequest
import com.example.escuela_escritora_marcela_paz.data.remote.RespuestaItemRemoto
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/** Prueba cada cliente Retrofit contra un servidor simulado: ruta, cabecera, cuerpo y respuesta. */
class ApiMicroserviciosTest {

    private lateinit var servidor: MockWebServer
    private lateinit var retrofit: Retrofit

    @Before
    fun preparar() {
        servidor = MockWebServer()
        servidor.start()
        retrofit = Retrofit.Builder()
            .baseUrl(servidor.url("/"))
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    @After
    fun cerrar() {
        servidor.shutdown()
    }

    private fun responder(json: String, codigo: Int = 200) {
        servidor.enqueue(
            MockResponse().setResponseCode(codigo).setHeader("Content-Type", "application/json").setBody(json)
        )
    }

    @Test
    fun loginEnviaCredencialesYLeeElToken() = runBlocking {
        responder("""{"token":"abc","id":4,"nombre":"Ana","username":"ana","role":"DOCENTE","curso":null}""")
        val r = retrofit.create(AuthApi::class.java).login(LoginRequest("ana", "clave"))
        val pedido = servidor.takeRequest()
        assertEquals("/auth/login", pedido.path)
        assertEquals("POST", pedido.method)
        assertTrue(pedido.body.readUtf8().contains("\"username\":\"ana\""))
        assertEquals("abc", r.token)
        assertEquals("DOCENTE", r.role)
    }

    @Test
    fun listarEstudiantesPideElCursoYEnviaElToken() = runBlocking {
        responder("""[{"id":11,"nombre":"Luz","username":"luz","role":"ESTUDIANTE","curso":"2° Básico A"}]""")
        val lista = retrofit.create(AuthApi::class.java).estudiantes("Bearer t", "2° Básico A")
        val pedido = servidor.takeRequest()
        assertEquals("Bearer t", pedido.getHeader("Authorization"))
        assertTrue(pedido.path!!.startsWith("/auth/estudiantes?curso="))
        assertEquals(1, lista.size)
    }

    @Test
    fun crearAsignacionEnviaElCuerpoYDevuelveElIdDelServidor() = runBlocking {
        responder(
            """{"id":12,"unidadId":7,"docenteId":2,"curso":"2° Básico A","fechaInicio":1,"fechaFin":2,
                "maxIntentos":2,"notificarCurso":true,"permitirVerRespuestas":true,"vigente":true}"""
        )
        val creada = retrofit.create(AsignacionApi::class.java).crear(
            "Bearer t",
            AsignacionRemoteRequest(7, "2° Básico A", 1, 2, 2, true, true)
        )
        val pedido = servidor.takeRequest()
        assertEquals("/asignaciones", pedido.path)
        assertEquals("Bearer t", pedido.getHeader("Authorization"))
        assertTrue(pedido.body.readUtf8().contains("\"maxIntentos\":2"))
        assertEquals(12L, creada.id)
    }

    @Test
    fun asignacionesDelEstudianteUsanLaRutaMias() = runBlocking {
        responder("[]")
        retrofit.create(AsignacionApi::class.java).mias("Bearer t")
        assertEquals("/asignaciones/mias", servidor.takeRequest().path)
    }

    @Test
    fun asignacionYaExistenteLanzaError409() {
        responder("""{"message":"duplicada"}""", 409)
        val error = runCatching {
            runBlocking {
                retrofit.create(AsignacionApi::class.java)
                    .crear("Bearer t", AsignacionRemoteRequest(7, "2° Básico A", 1, 2, 2, true, true))
            }
        }.exceptionOrNull()
        assertTrue(error is retrofit2.HttpException)
        assertEquals(409, (error as retrofit2.HttpException).code())
    }

    @Test
    fun resolverDesafioEnviaLaAlternativaYLeeSiFueCorrecta() = runBlocking {
        responder("""{"correcta":true,"siguienteDesafioId":9,"desafiosCompletos":false}""")
        val r = retrofit.create(EvaluacionApi::class.java)
            .resolverDesafio("Bearer t", 8, ResolverRemoteRequest(2))
        val pedido = servidor.takeRequest()
        assertEquals("/desafios/8/resolver", pedido.path)
        assertTrue(pedido.body.readUtf8().contains("\"elegida\":2"))
        assertTrue(r.correcta)
        assertEquals(9L, r.siguienteDesafioId)
    }

    @Test
    fun rendirPruebaEnviaRespuestasYRecibeLaNota() = runBlocking {
        responder(
            """{"id":30,"asignacionId":12,"estudianteId":11,"aciertos":2,"total":3,"nota":5.0,"fecha":1,
                "intentosUsados":1,"intentosRestantes":1,
                "detalle":[{"preguntaId":1,"elegida":0,"correcta":true,"respuestaCorrecta":0}]}"""
        )
        val r = retrofit.create(EvaluacionApi::class.java).rendir(
            "Bearer t", 12,
            IntentoRemoteRequest(listOf(RespuestaItemRemoto(1, 0), RespuestaItemRemoto(2, null)))
        )
        val pedido = servidor.takeRequest()
        assertEquals("/pruebas/12/intentos", pedido.path)
        assertTrue(pedido.body.readUtf8().contains("\"preguntaId\":1"))
        assertEquals(5.0, r.nota, 0.0)
        assertEquals(1, r.intentosRestantes)
        assertEquals(1, r.detalle!!.size)
    }

    @Test
    fun misIntentosLeeElResumen() = runBlocking {
        responder("""{"intentosUsados":1,"maxIntentos":2,"intentosRestantes":1,"mejorNota":4.5,"intentos":[]}""")
        val r = retrofit.create(EvaluacionApi::class.java).misIntentos("Bearer t", 12)
        assertEquals("/pruebas/12/mis-intentos", servidor.takeRequest().path)
        assertEquals(4.5, r.mejorNota, 0.0)
    }

    @Test
    fun crearObservacionDevuelveLaObservacionGuardada() = runBlocking {
        responder("""{"id":1,"estudianteId":11,"unidadId":7,"docenteId":2,"texto":"Buen avance","fecha":5}""")
        val r = retrofit.create(EvaluacionApi::class.java)
            .crearObservacion("Bearer t", ObservacionRemoteRequest(11, 7, "Buen avance"))
        assertEquals("/observaciones", servidor.takeRequest().path)
        assertEquals("Buen avance", r.texto)
    }

    @Test
    fun climaExternoSeLeeConLosNombresDeOpenMeteo() = runBlocking {
        responder("""{"current":{"temperature_2m":14.2,"weather_code":61,"wind_speed_10m":8.0}}""")
        val r = retrofit.create(ClimaApi::class.java).climaActual()
        val pedido = servidor.takeRequest()
        assertTrue(pedido.path!!.startsWith("/v1/forecast?"))
        assertTrue(pedido.path!!.contains("current=temperature_2m"))
        assertEquals(14.2, r.current.temperatura, 0.0)
        assertEquals(61, r.current.codigo)
    }
}
