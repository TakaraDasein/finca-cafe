package com.efren.fincacafe.ui.screens

import androidx.compose.foundation.lazy.grid.items

import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import com.efren.fincacafe.ui.FincaViewModel
import com.efren.fincacafe.ui.components.Calculadora
import com.efren.fincacafe.ui.components.pesos
import java.time.LocalDate

// ---------- Recolección ----------
@Composable
fun RecoleccionScreen(vm: FincaViewModel) {
    val trabajadores by vm.trabajadores.collectAsState()
    val kilos by vm.kilosHoy.collectAsState()
    val lotes by vm.lotes.collectAsState()
    val loteActivo by vm.loteActivo.collectAsState()
    val tarifa by vm.tarifa.collectAsState()
    val fecha by vm.fecha.collectAsState()
    val valores by vm.valorDia.collectAsState()
    var dialogo by remember { mutableStateOf(false) }
    var calcPara by remember { mutableStateOf<com.efren.fincacafe.data.Trabajador?>(null) }
    var perfil by remember { mutableStateOf<com.efren.fincacafe.data.Trabajador?>(null) }

    Pantalla("Cosecha", "+ Trabajador", { dialogo = true }) {
        fila {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton({ vm.fecha.value = fecha - 1 }) { Text("‹", style = MaterialTheme.typography.headlineSmall) }
                Text(
                    if (fecha == vm.hoy) "Hoy, ${dia(fecha)}" else LocalDate.ofEpochDay(fecha).let {
                        it.dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale("es")) + " " + dia(fecha)
                    },
                    Modifier.weight(1f), fontWeight = FontWeight.Bold,
                    color = if (fecha == vm.hoy) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error,
                )
                IconButton({ vm.fecha.value = fecha + 1 }, enabled = fecha < vm.hoy) { Text("›", style = MaterialTheme.typography.headlineSmall) }
                if (fecha != vm.hoy) TextButton({ vm.fecha.value = vm.hoy }) { Text("Hoy") }
            }
            Text(tarifa?.let { "Precio: ${pesos(it.precioKg)}/kg" } ?: "Sin precio por kg (fíjalo en Pagos)",
                style = MaterialTheme.typography.bodySmall)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(loteActivo == null, { vm.loteActivo.value = null }, { Text("Sin lote") })
                lotes.forEach { l -> FilterChip(loteActivo == l.id, { vm.loteActivo.value = l.id }, { Text(l.nombre) }) }
            }
        }
        items(trabajadores, key = { it.id }) { t ->
            val kg = kilos[t.id] ?: 0.0
            Card(Modifier.fillMaxWidth().clickable { perfil = t }) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    com.efren.fincacafe.ui.components.AvatarTrabajador(t.nombre, 48.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(t.nombre, fontWeight = FontWeight.Bold)
                        Text("${"%.1f".format(kg)} kg" + (if (kg > 0) " · ${pesos(valores[t.id] ?: 0L)}" else ""),
                            color = if (kg > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold)
                    }
                    TextButton(onClick = { vm.deshacer(t.id) }, enabled = kg > 0) { Text("↶") }
                    OutlinedButton(onClick = { vm.sumarKilos(t.id, 1.0) }) { Text("+1") }
                    Spacer(Modifier.width(6.dp))
                    Button(onClick = { calcPara = t }) { Text("kg…") }
                }
            }
        }
    }
    perfil?.let { t -> PerfilTrabajador(vm, t) { perfil = null } }
    calcPara?.let { t ->
        AlertDialog(
            onDismissRequest = { calcPara = null },
            title = { Text("Kilos de ${t.nombre}") },
            text = {
                Column {
                    if (fecha != vm.hoy) Text("Se registrará en ${dia(fecha)}", color = MaterialTheme.colorScheme.error)
                    Calculadora(unidad = "kg", textoUsar = "Registrar", maximo = 500.0) { vm.sumarKilos(t.id, it); calcPara = null }
                }
            },
            confirmButton = {}, dismissButton = { TextButton({ calcPara = null }) { Text("Cancelar") } },
        )
    }
    if (dialogo) Formulario("Nuevo trabajador", listOf("Nombre", "Cédula (opcional)", "Teléfono (opcional)"), { dialogo = false }) { v ->
        if (v[0].isNotBlank()) vm.agregarTrabajador(v[0].trim(), v[1].trim(), v[2].trim())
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
    var verLote by remember { mutableStateOf<com.efren.fincacafe.data.Lote?>(null) }
    val desdeCosecha = remember { rangosLote(vm.hoy)[2].second }
    val resumen by remember { vm.resumenLotes(desdeCosecha, vm.hoy) }.collectAsState(emptyList())

    Pantalla("Fincas y lotes", "+ Finca", { nuevaFinca = true }) {
        items(fincas, key = { it.id }) { f ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(f.nombre, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        if (f.id == fincas.minOf { it.id }) LocalEditarFinca.current?.let { TextButton(it) { Text("Editar ✎") } }
                    }
                    Text(listOfNotNull(f.municipio.ifBlank { null }, f.departamento.ifBlank { null },
                        f.hectareas.takeIf { it > 0 }?.let { "$it ha" }, f.altitudMsnm?.let { "$it msnm" }).joinToString(" · "))
                    lotes.filter { it.fincaId == f.id }.forEach { l ->
                        val kg = resumen.firstOrNull { it.loteId == l.id }?.kilos ?: 0.0
                        ListItem(
                            modifier = Modifier.clickable { verLote = l },
                            headlineContent = { Text("🌱 ${l.nombre}") },
                            supportingContent = { Text("${l.variedad} · ${l.hectareas} ha") },
                            trailingContent = { Text("${"%.1f".format(kg)} kg ›", fontWeight = FontWeight.Bold) },
                        )
                    }
                    TextButton(onClick = { loteDe = f.id }) { Text("+ Lote") }
                }
            }
        }
    }
    verLote?.let { LoteDetalle(vm, it) { verLote = null } }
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
internal fun Pantalla(
    titulo: String, accion: String, onAccion: () -> Unit,
    contenido: androidx.compose.foundation.lazy.grid.LazyGridScope.() -> Unit,
) {
    val volver = LocalVolver.current
    val ilu = LocalIlustracion.current
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(Modifier.padding(top = 12.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (volver != null) IconButton(volver) { Text("‹", style = MaterialTheme.typography.headlineMedium) }
            LocalInicio.current?.let { if (volver != null) IconButton(it) { Text("⌂", style = MaterialTheme.typography.headlineSmall) } }
            if (ilu != null) { ilu(); Spacer(Modifier.width(10.dp)) }
            Text(titulo, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
            Button(onClick = onAccion) { Text(accion) }
        }
        // Franja del color del apartado
        androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth().height(3.dp)
            .background(MaterialTheme.colorScheme.primary.copy(alpha = .5f), androidx.compose.foundation.shape.RoundedCornerShape(2.dp)))
        Spacer(Modifier.height(10.dp))
        // En teléfono queda una columna; en tablet las tarjetas se reparten en 2 o 3 columnas.
        androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
            androidx.compose.foundation.lazy.grid.GridCells.Adaptive(minSize = 420.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 24.dp), content = contenido,
        )
    }
}

/** La sección actual le pasa a [Pantalla] cómo volver a la Mesa y su ilustración. */
internal val LocalVolver = staticCompositionLocalOf<(() -> Unit)?> { null }
/** Volver a la portada (inicio) y editar los datos de la finca. */
val LocalInicio = staticCompositionLocalOf<(() -> Unit)?> { null }
val LocalEditarFinca = staticCompositionLocalOf<(() -> Unit)?> { null }
internal val LocalIlustracion = staticCompositionLocalOf<(@Composable () -> Unit)?> { null }

@Composable
internal fun Formulario(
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

/** Elemento que ocupa todo el ancho de la cuadrícula (títulos, filtros). */
internal fun androidx.compose.foundation.lazy.grid.LazyGridScope.fila(content: @Composable () -> Unit) =
    item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) { Column { content() } }
