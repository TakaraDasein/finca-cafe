package com.efren.fincacafe.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.efren.fincacafe.lunar.LunarCalendar
import com.efren.fincacafe.ui.FincaViewModel
import com.efren.fincacafe.ui.components.AnimatedMoon
import com.efren.fincacafe.ui.theme.Noche
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun InicioScreen(vm: FincaViewModel, onRiegos: () -> Unit = {}) {
    val luna = remember { LunarCalendar.info(LocalDate.now()) }
    val kilos by vm.kilosHoy.collectAsState()
    val ultimo by vm.ultimoRiego.collectAsState()
    val fmt = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", Locale("es"))

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("☕ Finca Café", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

        Card(colors = CardDefaults.cardColors(containerColor = Noche, contentColor = Color(0xFFEEEEEE))) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AnimatedMoon(luna.iluminacion, luna.creciente, Modifier.size(110.dp))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(luna.fase.nombre, style = MaterialTheme.typography.titleLarge)
                        Text(luna.fecha.format(fmt), style = MaterialTheme.typography.bodySmall)
                        Text("Iluminación ${(luna.iluminacion * 100).toInt()}% · día ${"%.1f".format(luna.edadDias)}",
                            style = MaterialTheme.typography.bodySmall)
                        AssistChip(onClick = {}, label = { Text("Actividad radicular: ${luna.fase.raiz.name.lowercase()}") })
                    }
                }
                Text(luna.fase.descripcion, Modifier.padding(top = 8.dp))
                Text("Labores recomendadas", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
                luna.fase.labores.forEach { Text("• $it") }
            }
        }

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("Recolectado hoy", style = MaterialTheme.typography.labelMedium)
                Text("${"%.1f".format(kilos.values.sum())} kg", style = MaterialTheme.typography.headlineMedium)
            }
        }

        val dias = ultimo?.let { vm.hoy - it }
        Card(onClick = onRiegos, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("Último riego", style = MaterialTheme.typography.labelMedium)
                Text(if (dias == null) "Sin registros" else "hace $dias días",
                    style = MaterialTheme.typography.headlineMedium)
                if (dias != null && dias > 5) Text("⚠ Revisar humedad del suelo", color = MaterialTheme.colorScheme.error)
            }
        }
    }
}
