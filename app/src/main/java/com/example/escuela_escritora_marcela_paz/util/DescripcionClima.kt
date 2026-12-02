package com.example.escuela_escritora_marcela_paz.util

/** Clima ya traducido para mostrarlo a niños de Segundo Básico. */
data class Clima(
    val temperatura: Int,
    val descripcion: String,
    val emoji: String,
    val consejo: String,
    val viento: Int? = null
)

/** Traduce los códigos del clima (WMO) que entrega Open-Meteo. */
object DescripcionClima {

    fun desde(codigo: Int): Triple<String, String, String> = when (codigo) {
        0 -> Triple("Despejado", "☀️", "¡Día perfecto para salir al recreo!")
        1, 2 -> Triple("Parcialmente nublado", "⛅", "Lleva un polerón por si refresca.")
        3 -> Triple("Nublado", "☁️", "Un día gris, ¡pero igual a aprender!")
        45, 48 -> Triple("Niebla", "🌫️", "Hay poca visibilidad, camina con cuidado.")
        in 51..57 -> Triple("Llovizna", "🌦️", "Lleva tu paraguas o tu chaqueta.")
        in 61..67, in 80..82 -> Triple("Lluvia", "🌧️", "¡No olvides el paraguas!")
        in 71..77, 85, 86 -> Triple("Nieve", "❄️", "Abrígate bien.")
        in 95..99 -> Triple("Tormenta", "⛈️", "Mejor quédate bajo techo.")
        else -> Triple("Clima variable", "🌈", "Revisa el cielo antes de salir.")
    }

    fun armar(temperatura: Double, codigo: Int, viento: Double?): Clima {
        val (texto, emoji, consejo) = desde(codigo)
        return Clima(
            temperatura = Math.round(temperatura).toInt(),
            descripcion = texto,
            emoji = emoji,
            consejo = consejo,
            viento = viento?.let { Math.round(it).toInt() }
        )
    }
}
