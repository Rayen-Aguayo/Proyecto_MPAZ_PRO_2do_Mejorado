package com.example.escuela_escritora_marcela_paz.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.escuela_escritora_marcela_paz.repository.EstadoClima

/** Datos de la API externa del clima (Open-Meteo) para San Bernardo. */
@Composable
fun TarjetaClima(estado: EstadoClima, onReintentar: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        when (estado) {
            is EstadoClima.Cargando -> Row(
                Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(modifier = Modifier.width(24.dp))
                Spacer(Modifier.width(12.dp))
                Text("Mirando el cielo de San Bernardo...")
            }

            is EstadoClima.Listo -> Row(
                Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(estado.clima.emoji, fontSize = 40.sp)
                Spacer(Modifier.width(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "Hoy en San Bernardo: ${estado.clima.temperatura}°C",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(estado.clima.descripcion, style = MaterialTheme.typography.bodyLarge)
                    Text(estado.clima.consejo, style = MaterialTheme.typography.bodyMedium)
                }
            }

            is EstadoClima.Error -> Column(Modifier.padding(14.dp)) {
                Text("No pudimos ver el clima de hoy.", style = MaterialTheme.typography.titleMedium)
                Text(estado.mensaje, style = MaterialTheme.typography.bodyMedium)
                TextButton(onClick = onReintentar) { Text("Reintentar") }
            }
        }
    }
}
