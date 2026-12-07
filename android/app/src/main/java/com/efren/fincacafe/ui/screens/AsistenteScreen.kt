package com.efren.fincacafe.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.efren.fincacafe.data.Finca
import com.efren.fincacafe.ui.FincaViewModel
import com.efren.fincacafe.ui.components.*

private val VARIEDADES = listOf("Castillo", "Colombia", "Caturra", "Cenicafé 1", "Tabi", "Típica", "Borbón", "Geisha", "Otra")

/**
 * Asistente de primeros registros. Con [editar] solo cambia los datos de esa finca (pasos 0–2);
 * sin ella, crea la finca, el primer lote, el precio por kilo y los recolectores.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AsistenteScreen(vm: FincaViewModel, editar: Finca? = null, onListo: () -> Unit, onOmitir: (() -> Unit)? = null) {
    val soloFinca = editar != null
    val pasos = if (soloFinca) 3 else 6
    var paso by rememberSaveable { mutableIntStateOf(0) }
    var nombre by rememberSaveable { mutableStateOf(editar?.nombre ?: "") }
    var municipio by rememberSaveable { mutableStateOf(editar?.municipio ?: "") }
    var depto by rememberSaveable { mutableStateOf(editar?.departamento ?: "") }
    var ha by rememberSaveable { mutableStateOf(editar?.hectareas?.takeIf { it > 0 }?.let { fmt(it) } ?: "") }
    var altitud by rememberSaveable { mutableStateOf(editar?.altitudMsnm?.toString() ?: "") }
    var lote by rememberSaveable { mutableStateOf("") }
    var variedad by rememberSaveable { mutableStateOf("Castillo") }
    var haLote by rememberSaveable { mutableStateOf("") }
    var precio by rememberSaveable { mutableStateOf("") }
    val recolectores = remember { mutableStateListOf<String>() }
    var nuevoRec by remember { mutableStateOf("") }
    val horizontal = androidx.compose.ui.platform.LocalConfiguration.current.let { it.screenWidthDp > it.screenHeightDp && it.screenWidthDp >= 600 }

    val valido = when (paso) { 0 -> nombre.isNotBlank(); 1 -> depto.isNotBlank(); else -> true }
    fun guardar() {
        val f = (editar ?: Finca(nombre = "")).copy(
            nombre = nombre.trim(), municipio = municipio.trim(), departamento = depto,
            hectareas = ha.replace(',', '.').toDoubleOrNull() ?: 0.0, altitudMsnm = altitud.toIntOrNull(),
        )
        if (soloFinca) vm.actualizarFinca(f)
        else vm.configurarInicio(f, lote, variedad, haLote.replace(',', '.').toDoubleOrNull() ?: 0.0,
            precio.filter { it.isDigit() }.toLongOrNull(), recolectores + nuevoRec)
        onListo()
    }

    val escena: @Composable (Modifier) -> Unit = { m ->
        Surface(m, shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
            Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                IluPedacitoCielo(Modifier.fillMaxWidth().aspectRatio(1.6f), departamento = depto.ifBlank { null })
                Text(nombre.ifBlank { "Tu finca" }, fontFamily = FontFamily.Serif, fontStyle = FontStyle.Italic,
                    fontWeight = FontWeight.Bold, fontSize = 26.sp, color = MaterialTheme.colorScheme.primary)
                val d = Departamentos.de(depto)
                Text(listOfNotNull(municipio.ifBlank { null }, d?.nombre).joinToString(", ").ifBlank { "Colombia" },
                    style = MaterialTheme.typography.bodyMedium)
                d?.let { Text(it.lema, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        }
    }

    val formulario: @Composable (Modifier) -> Unit = { m ->
        Column(m) {
            // Progreso
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                repeat(pasos) { i ->
                    Surface(Modifier.weight(1f).height(6.dp), shape = RoundedCornerShape(3.dp),
                        color = if (i <= paso) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh) {}
                }
            }
            Spacer(Modifier.height(16.dp))
            AnimatedContent(paso, label = "paso") { p ->
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    when (p) {
                        0 -> {
                            Titulo(if (soloFinca) "Datos de la finca" else "¡Bienvenido! ¿Cómo se llama tu finca?",
                                "Así aparecerá en la portada de la app.")
                            Campo(nombre, { nombre = it }, "Nombre de la finca", "Ej: Pedacito de Cielo", palabras = true)
                            Campo(municipio, { municipio = it }, "Vereda o municipio (opcional)", "Ej: Pitalito", palabras = true)
                        }
                        1 -> {
                            Titulo("¿En qué departamento está?", "Elige y mira cómo cambia el paisaje de tu finca.")
                            Text("Departamentos cafeteros", style = MaterialTheme.typography.labelLarge)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Departamentos.todos.filter { it.cafetero }.forEach { d ->
                                    FilterChip(depto == d.nombre, { depto = d.nombre }, { Text(d.nombre) })
                                }
                            }
                            Text("Otros", style = MaterialTheme.typography.labelLarge)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Departamentos.todos.filter { !it.cafetero }.forEach { d ->
                                    FilterChip(depto == d.nombre, { depto = d.nombre }, { Text(d.nombre) })
                                }
                            }
                        }
                        2 -> {
                            Titulo("¿Qué tamaño tiene?", "Sirve para calcular kilos por hectárea. Puedes dejarlo vacío.")
                            Campo(ha, { ha = it }, "Extensión total (hectáreas)", "Ej: 4.5", numero = true)
                            Campo(altitud, { altitud = it.filter(Char::isDigit) }, "Altitud (msnm, opcional)", "Ej: 1650", numero = true)
                            val n = ha.replace(',', '.').toDoubleOrNull()
                            if (n != null && n > 0) Text("≈ ${fmt(n * 10_000 / 6400)} cuadras · ${fmt(n * 10_000)} m²",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        3 -> {
                            Titulo("Tu primer lote", "Un lote es una parte de la finca (ej: El Alto, La Quebrada). Así sabes de dónde sale cada kilo.")
                            Campo(lote, { lote = it }, "Nombre del lote", "Ej: El Alto", palabras = true)
                            Text("Variedad", style = MaterialTheme.typography.labelLarge)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                VARIEDADES.forEach { v -> FilterChip(variedad == v, { variedad = v }, { Text(v) }) }
                            }
                            Campo(haLote, { haLote = it }, "Hectáreas del lote (opcional)", "Ej: 1.5", numero = true)
                        }
                        4 -> {
                            Titulo("¿A cómo pagas el kilo recogido?", "Lo usa la app para calcular cuánto lleva cada recolector. Lo puedes cambiar después en Pagos.")
                            Campo(precio, { precio = it.filter(Char::isDigit) }, "Precio por kilo", "Ej: 1200", numero = true, prefijo = "$ ")
                            precio.toLongOrNull()?.let { Text("${pesos(it)} por kilo · 50 kg = ${pesos(it * 50)}",
                                style = MaterialTheme.typography.bodySmall) }
                        }
                        5 -> {
                            Titulo("¿Quiénes recogen?", "Agrega a tus recolectores. Puedes agregar más en cualquier momento desde Cosecha.")
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Campo(nuevoRec, { nuevoRec = it }, "Nombre", "Ej: Don Arturo", palabras = true, modifier = Modifier.weight(1f))
                                Spacer(Modifier.width(8.dp))
                                FilledTonalButton({ if (nuevoRec.isNotBlank()) { recolectores += nuevoRec.trim(); nuevoRec = "" } }) { Text("Agregar") }
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                recolectores.forEach { r ->
                                    InputChip(true, { recolectores.remove(r) }, { Text(r) },
                                        avatar = { AvatarTrabajador(r, 24.dp) }, trailingIcon = { Text("×") })
                                }
                            }
                            if (recolectores.isEmpty()) Text("Aún no has agregado a nadie.", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (paso > 0) TextButton({ paso-- }) { Text("‹ Atrás") }
                else if (onOmitir != null) TextButton(onOmitir) { Text("Omitir") }
                Spacer(Modifier.weight(1f))
                val ultimo = paso == pasos - 1
                Button({ if (ultimo) guardar() else paso++ }, enabled = valido, modifier = Modifier.height(52.dp),
                    shape = RoundedCornerShape(18.dp)) {
                    Text(if (ultimo) (if (soloFinca) "Guardar" else "Empezar a usar la app") else "Siguiente ›", fontSize = 16.sp)
                }
            }
        }
    }

    Surface(Modifier.fillMaxSize()) {
        if (horizontal) Row(Modifier.fillMaxSize().padding(32.dp), horizontalArrangement = Arrangement.spacedBy(32.dp)) {
            escena(Modifier.weight(1f).align(Alignment.CenterVertically))
            formulario(Modifier.weight(1f).verticalScroll(rememberScrollState()))
        } else Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
            escena(Modifier.fillMaxWidth())
            Spacer(Modifier.height(20.dp))
            formulario(Modifier.fillMaxWidth())
        }
    }
}

private fun fmt(d: Double) = if (d % 1.0 == 0.0) "%.0f".format(d) else "%.1f".format(d)

@Composable
private fun Titulo(t: String, sub: String) {
    Text(t, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
    Text(sub, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun Campo(
    v: String, on: (String) -> Unit, label: String, ejemplo: String, numero: Boolean = false,
    palabras: Boolean = false, prefijo: String? = null, modifier: Modifier = Modifier.fillMaxWidth(),
) = OutlinedTextField(
    v, on, modifier, singleLine = true, label = { Text(label) }, placeholder = { Text(ejemplo) },
    prefix = prefijo?.let { { Text(it) } },
    keyboardOptions = KeyboardOptions(
        keyboardType = if (numero) KeyboardType.Decimal else KeyboardType.Text,
        capitalization = if (palabras) KeyboardCapitalization.Words else KeyboardCapitalization.None,
    ),
)
