package com.efren.fincacafe.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.efren.fincacafe.ui.FincaViewModel
import java.time.LocalDate

// ---------- Recolección ----------
@Composable
fun RecoleccionScreen(vm: FincaViewModel) {
    val trabajadores by vm.trabajadores.collectAsState()
    val kilos by vm.kilosHoy.collectAsState()
    var dialogo by remember { mutableStateOf(false) }

    Pantalla("Recolección de hoy", "+ Trabajador", { dialogo = true }) {
        items(trabajadores, key = { it.id }) { t ->
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(t.nombre, fontWeight = FontWeight.Bold)
                        Text("${"%.1f".format(kilos[t.id] ?: 0.0)} kg")
                    }
                    OutlinedButton(onClick = { vm.sumarKilos(t.id, 1.0) }) { Text("+1") }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = { vm.sumarKilos(t.id, 5.0) }) { Text("+5 kg") }
                }
            }
        }
    }
    if (dialogo) Formulario("Nuevo trabajador", listOf("Nombre"), { dialogo = false }) { v ->
        if (v[0].isNotBlank()) vm.agregarTrabajador(v[0].trim())
    }
}

// ---------- Riegos ----------
@Composable
fun RiegosScreen(vm: FincaViewModel) {
    val riegos by vm.riegos.collectAsState()
    val lotes by vm.lotes.collectAsState()
    var loteSel by remember { mutableStateOf<Long?>(null) }
    var elegir by remember { mutableStateOf(false) }

    Pantalla("Riegos", "+ Registrar riego", { elegir = true }) {
        items(riegos, key = { it.id }) { r ->
            val lote = lotes.firstOrNull { it.id == r.loteId }?.nombre ?: "Lote ${r.loteId}"
            ListItem(
                headlineContent = { Text(lote) },
                supportingContent = { Text("${LocalDate.ofEpochDay(r.fechaEpochDay)} · ${r.minutos} min") },
                trailingContent = { Text("${r.litros.toInt()} L", fontWeight = FontWeight.Bold) },
            )
        }
    }
    if (elegir) AlertDialog(
        onDismissRequest = { elegir = false },
        title = { Text("¿Qué lote?") },
        text = {
            if (lotes.isEmpty()) Text("Primero crea un lote en Fincas.")
            else Column { lotes.forEach { l ->
                Text(l.nombre, Modifier.fillMaxWidth().clickable { loteSel = l.id; elegir = false }.padding(12.dp))
            } }
        },
        confirmButton = { TextButton({ elegir = false }) { Text("Cerrar") } },
    )
    loteSel?.let { id ->
        Formulario("Riego", listOf("Litros", "Minutos"), { loteSel = null }, numerico = true) { v ->
            vm.registrarRiego(id, v[0].toDoubleOrNull() ?: 0.0, v[1].toIntOrNull() ?: 0)
        }
    }
}

// ---------- Fincas ----------
@Composable
fun FincasScreen(vm: FincaViewModel) {
    val fincas by vm.fincas.collectAsState()
    val lotes by vm.lotes.collectAsState()
    var nuevaFinca by remember { mutableStateOf(false) }
    var loteDe by remember { mutableStateOf<Long?>(null) }

    Pantalla("Fincas y lotes", "+ Finca", { nuevaFinca = true }) {
        items(fincas, key = { it.id }) { f ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(f.nombre, style = MaterialTheme.typography.titleMedium)
                    Text(listOfNotNull(f.municipio.ifBlank { null }, f.altitudMsnm?.let { "$it msnm" }).joinToString(" · "))
                    lotes.filter { it.fincaId == f.id }.forEach { l ->
                        Text("🌱 ${l.nombre} · ${l.variedad} · ${l.hectareas} ha", Modifier.padding(top = 6.dp))
                    }
                    TextButton(onClick = { loteDe = f.id }) { Text("+ Lote") }
                }
            }
        }
    }
    if (nuevaFinca) Formulario("Nueva finca", listOf("Nombre", "Municipio", "Altitud (msnm)"), { nuevaFinca = false }) { v ->
        if (v[0].isNotBlank()) vm.agregarFinca(v[0].trim(), v[1].trim(), v[2].toIntOrNull())
    }
    loteDe?.let { fid ->
        Formulario("Nuevo lote", listOf("Nombre", "Variedad", "Hectáreas"), { loteDe = null }) { v ->
            if (v[0].isNotBlank()) vm.agregarLote(fid, v[0].trim(), v[1].trim(), v[2].replace(',', '.').toDoubleOrNull() ?: 0.0)
        }
    }
}

// ---------- Componentes comunes ----------
@Composable
private fun Pantalla(
    titulo: String, accion: String, onAccion: () -> Unit,
    contenido: androidx.compose.foundation.lazy.LazyListScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(titulo, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            Button(onClick = onAccion) { Text(accion) }
        }
        Spacer(Modifier.height(12.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), content = contenido)
    }
}

@Composable
private fun Formulario(
    titulo: String, campos: List<String>, onCerrar: () -> Unit,
    numerico: Boolean = false, onGuardar: (List<String>) -> Unit,
) {
    val valores = remember { mutableStateListOf(*Array(campos.size) { "" }) }
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text(titulo) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                campos.forEachIndexed { i, c ->
                    OutlinedTextField(valores[i], { valores[i] = it }, label = { Text(c) }, singleLine = true,
                        keyboardOptions = if (numerico) KeyboardOptions(keyboardType = KeyboardType.Number) else KeyboardOptions.Default)
                }
            }
        },
        confirmButton = { Button({ onGuardar(valores.toList()); onCerrar() }) { Text("Guardar") } },
        dismissButton = { TextButton(onCerrar) { Text("Cancelar") } },
    )
}
