package com.efren.fincacafe.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.efren.fincacafe.data.*
import com.efren.fincacafe.ui.FincaViewModel
import com.efren.fincacafe.ui.components.Calculadora
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val HORA = DateTimeFormatter.ofPattern("dd/MM HH:mm").withZone(ZoneId.systemDefault())
internal fun fechaHora(ms: Long) = HORA.format(Instant.ofEpochMilli(ms))

/** "45 min", "18 h", "9 d 4 h". */
internal fun duracion(ms: Long): String {
    val min = ms / 60_000
    return when {
        min < 60 -> "$min min"
        min < 48 * 60 -> "${min / 60} h ${min % 60} min".replace(" 0 min", "")
        else -> "${min / 1440} d ${(min % 1440) / 60} h".replace(" 0 h", "")
    }
}

private fun etapa(n: String?) = n?.let { runCatching { Etapa.valueOf(it) }.getOrNull() }
private fun kg(v: Double) = "%.1f".format(v)

/** Reloj que se actualiza cada minuto para que los tiempos corran solos. */
@Composable
private fun ahora(): Long {
    var t by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { delay(60_000); t = System.currentTimeMillis() } }
    return t
}

@Composable
fun BeneficioScreen(vm: FincaViewModel) {
    val tandas by remember { vm.tandas() }.collectAsState(emptyList())
    val pedida by vm.abrirNuevaTanda.collectAsState()
    var nueva by remember { mutableStateOf(false) }
    var abierta by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(pedida) { if (pedida) { nueva = true; vm.abrirNuevaTanda.value = false } }

    Pantalla("Beneficio", "+ Tanda", { nueva = true }) {
        if (tandas.isEmpty()) item {
            Text("Crea una tanda con el café recogido de un lote para seguir su despulpado, " +
                "fermentación, secado, trilla y tostión.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        val activas = tandas.filter { it.tanda.finMillis == null }
        val cerradas = tandas.filter { it.tanda.finMillis != null }
        if (activas.isNotEmpty()) item { Text("En proceso", style = MaterialTheme.typography.titleMedium) }
        items(activas, key = { it.tanda.id }) { TarjetaTanda(it) { abierta = it.tanda.id } }
        if (cerradas.isNotEmpty()) item { Text("Terminadas", style = MaterialTheme.typography.titleMedium) }
        items(cerradas, key = { it.tanda.id }) { TarjetaTanda(it) { abierta = it.tanda.id } }
    }
    if (nueva) NuevaTanda(vm, null) { nueva = false }
    abierta?.let { TandaDetalle(vm, it) { abierta = null } }
}

@Composable
internal fun TarjetaTanda(r: TandaResumen, onClick: () -> Unit) {
    val now = ahora()
    val e = etapa(r.etapaActual)
    val enEtapa = r.etapaInicio?.let { now - it } ?: 0
    val alerta = e?.alertaHoras?.let { enEtapa > it * 3_600_000L } == true
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(r.tanda.codigo, fontWeight = FontWeight.Bold)
                    Text("${r.lote} · ${kg(r.tanda.kgCereza)} kg cereza · ${Metodo.valueOf(r.tanda.metodo).nombre}",
                        style = MaterialTheme.typography.bodySmall)
                }
                if (r.tanda.finMillis != null) Text("✓", style = MaterialTheme.typography.titleLarge)
            }
            Spacer(Modifier.height(6.dp))
            if (e != null) {
                Text(
                    "${e.nombre} · ${duracion(enEtapa)}" + (r.ultimaHumedad?.let { " · humedad ${kg(it)}%" } ?: ""),
                    color = if (alerta) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                )
                if (alerta) Text("⚠ Lleva más de lo usual en ${e.nombre.lowercase()}", color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall)
            } else if (r.tanda.finMillis != null) {
                Text("Proceso total: ${duracion(r.tanda.finMillis - r.tanda.inicioMillis)}", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

/** Crear tanda: elige lote, toma los kilos recogidos sin procesar y el método. */
@Composable
internal fun NuevaTanda(vm: FincaViewModel, loteFijo: Lote?, onCerrar: () -> Unit) {
    val lotes by vm.lotes.collectAsState()
    var lote by remember { mutableStateOf(loteFijo ?: lotes.firstOrNull()) }
    var dias by remember { mutableIntStateOf(1) } // 1 = solo hoy
    var metodo by remember { mutableStateOf(Metodo.LAVADO) }
    var vincular by remember { mutableStateOf(true) }
    val desde = vm.hoy - (dias - 1)
    val disponible by remember(lote?.id, desde) {
        lote?.let { vm.kgSinTanda(it.id, desde, vm.hoy) } ?: kotlinx.coroutines.flow.flowOf(0.0)
    }.collectAsState(0.0)

    Dialog(onCerrar, DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize()) {
            LazyColumn(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Nueva tanda", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                        TextButton(onCerrar) { Text("Cancelar") }
                    }
                }
                item {
                    Text("Lote", style = MaterialTheme.typography.labelLarge)
                    if (lotes.isEmpty()) Text("Primero crea un lote en Fincas.", color = MaterialTheme.colorScheme.error)
                    FlowRowChips(lotes.map { it.nombre }, lotes.indexOfFirst { it.id == lote?.id }) { lote = lotes[it] }
                }
                item {
                    Text("Café recogido de", style = MaterialTheme.typography.labelLarge)
                    FlowRowChips(listOf("Hoy", "Últimos 2 días", "Últimos 3 días", "Última semana"),
                        listOf(1, 2, 3, 7).indexOf(dias)) { dias = listOf(1, 2, 3, 7)[it] }
                    Text("Sin procesar en ese rango: ${kg(disponible)} kg", fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(vincular, { vincular = it })
                        Text("Vincular esa recolección a la tanda (trazabilidad)")
                    }
                }
                item {
                    Text("Método", style = MaterialTheme.typography.labelLarge)
                    FlowRowChips(Metodo.entries.map { it.nombre }, metodo.ordinal) { metodo = Metodo.entries[it] }
                    Text(metodo.etapas.joinToString(" → ") { it.nombre }, style = MaterialTheme.typography.bodySmall)
                }
                item {
                    Text("Kilos de cereza que entran", style = MaterialTheme.typography.labelLarge)
                    key(disponible) {
                        Calculadora(
                            inicial = if (disponible > 0) kg(disponible).replace(',', '.') else "",
                            unidad = "kg", textoUsar = "Crear tanda",
                        ) { kgIn ->
                            lote?.let { vm.crearTanda(it, kgIn, metodo, desde, vm.hoy, vincular); onCerrar() }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlowRowChips(opciones: List<String>, sel: Int, onSel: (Int) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        opciones.forEachIndexed { i, o -> FilterChip(i == sel, { onSel(i) }, { Text(o) }) }
    }
}

/** Línea de tiempo de la tanda: etapas con duración, kilos y rendimiento. */
@Composable
fun TandaDetalle(vm: FincaViewModel, id: Long, onCerrar: () -> Unit) {
    val tanda by remember(id) { vm.tanda(id) }.collectAsState(null)
    val etapas by remember(id) { vm.etapas(id) }.collectAsState(emptyList())
    val medidas by remember(id) { vm.mediciones(id) }.collectAsState(emptyList())
    val lotes by vm.lotes.collectAsState()
    val now = ahora()
    var avanzar by remember { mutableStateOf(false) }
    var medir by remember { mutableStateOf(false) }
    var borrar by remember { mutableStateOf(false) }
    val t = tanda ?: return
    val metodo = Metodo.valueOf(t.metodo)
    val abierta = etapas.firstOrNull { it.finMillis == null }
    val actual = etapa(abierta?.etapa)
    val siguiente = actual?.let { a -> metodo.etapas.getOrNull(metodo.etapas.indexOf(a) + 1) }
    val pergamino = etapas.firstOrNull { it.etapa == Etapa.SECADO.name }?.kgSalida

    Dialog(onCerrar, DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize()) {
            LazyColumn(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(t.codigo, style = MaterialTheme.typography.headlineSmall)
                            Text("${lotes.firstOrNull { it.id == t.loteId }?.nombre ?: ""} · ${metodo.nombre} · inició ${fechaHora(t.inicioMillis)}")
                        }
                        TextButton(onCerrar) { Text("Cerrar") }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Dato("Cereza", "${kg(t.kgCereza)} kg", Modifier.weight(1f))
                        Dato("Tiempo total", duracion((t.finMillis ?: now) - t.inicioMillis), Modifier.weight(1f))
                    }
                    if (pergamino != null && pergamino > 0) {
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Dato("Pergamino seco", "${kg(pergamino)} kg", Modifier.weight(1f))
                            Dato("Factor cereza:pergamino", "%.1f : 1".format(t.kgCereza / pergamino), Modifier.weight(1f))
                        }
                    }
                }
                item { Text("Etapas", style = MaterialTheme.typography.titleMedium) }
                items(metodo.etapas) { e ->
                    val reg = etapas.lastOrNull { it.etapa == e.name }
                    val lecturas = reg?.let { r -> medidas.filter { it.etapaId == r.id } } ?: emptyList()
                    PasoEtapa(e, reg, lecturas, t.kgCereza, now)
                }
                item {
                    Spacer(Modifier.height(8.dp))
                    if (abierta != null && actual != null) {
                        Button({ avanzar = true }, Modifier.fillMaxWidth()) {
                            Text(if (siguiente != null) "Terminar ${actual.nombre.lowercase()} → ${siguiente.nombre}" else "Terminar ${actual.nombre.lowercase()} y cerrar tanda")
                        }
                        OutlinedButton({ medir = true }, Modifier.fillMaxWidth()) { Text("Registrar humedad / temperatura") }
                    } else Text("Tanda terminada el ${t.finMillis?.let(::fechaHora)}", fontWeight = FontWeight.Bold)
                    TextButton({ borrar = true }) { Text("Eliminar tanda", color = MaterialTheme.colorScheme.error) }
                }
            }
        }
    }

    if (avanzar && abierta != null && actual != null) AlertDialog(
        onDismissRequest = { avanzar = false },
        title = { Text("Fin de ${actual.nombre.lowercase()}") },
        text = {
            Column {
                Text("¿Con cuántos kilos sale? (opcional)", style = MaterialTheme.typography.bodySmall)
                Calculadora(unidad = "kg", textoUsar = if (siguiente != null) "Guardar y seguir" else "Guardar y cerrar") { k ->
                    vm.avanzar(t, abierta, k, siguiente); avanzar = false
                }
                Row {
                    TextButton({ vm.avanzar(t, abierta, null, siguiente); avanzar = false }) { Text("Sin pesar") }
                    if (siguiente != null) TextButton({ vm.avanzar(t, abierta, null, null); avanzar = false }) { Text("Cerrar tanda aquí") }
                }
            }
        },
        confirmButton = {}, dismissButton = { TextButton({ avanzar = false }) { Text("Cancelar") } },
    )
    if (medir && abierta != null) Formulario("Lectura en ${actual?.nombre?.lowercase()}",
        listOf("Humedad del grano %", "Temperatura °C"), { medir = false }, numerico = true) { v ->
        val h = v[0].replace(',', '.').toDoubleOrNull(); val c = v[1].replace(',', '.').toDoubleOrNull()
        if (h != null || c != null) vm.medir(abierta.id, h, c)
    }
    if (borrar) AlertDialog(
        onDismissRequest = { borrar = false },
        title = { Text("¿Eliminar ${t.codigo}?") },
        text = { Text("Se borran sus etapas y lecturas. La recolección vuelve a quedar sin tanda.") },
        confirmButton = { Button({ vm.borrarTanda(t.id); borrar = false; onCerrar() }) { Text("Eliminar") } },
        dismissButton = { TextButton({ borrar = false }) { Text("Cancelar") } },
    )
}

@Composable
private fun PasoEtapa(e: Etapa, reg: EtapaTanda?, lecturas: List<Medicion>, kgCereza: Double, now: Long) {
    val enCurso = reg != null && reg.finMillis == null
    val hecho = reg?.finMillis != null
    val color = when {
        enCurso -> MaterialTheme.colorScheme.primary
        hecho -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    Row {
        Box(Modifier.padding(top = 4.dp).size(14.dp).let {
            if (hecho || enCurso) it.background(color, CircleShape) else it.border(2.dp, color, CircleShape)
        })
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(e.nombre, fontWeight = if (enCurso) FontWeight.Bold else null,
                color = if (reg == null) MaterialTheme.colorScheme.onSurfaceVariant else Color.Unspecified)
            if (reg != null) {
                val dur = (reg.finMillis ?: now) - reg.inicioMillis
                val alerta = enCurso && e.alertaHoras?.let { dur > it * 3_600_000L } == true
                Text(
                    "${fechaHora(reg.inicioMillis)} → ${reg.finMillis?.let(::fechaHora) ?: "en curso"} · ${duracion(dur)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (alerta) MaterialTheme.colorScheme.error else Color.Unspecified,
                )
                reg.kgSalida?.let {
                    Text("Salió con ${kg(it)} kg (${"%.0f".format(it / kgCereza * 100)}% de la cereza)", style = MaterialTheme.typography.bodySmall)
                }
                lecturas.forEach { m ->
                    Text("· ${fechaHora(m.millis)}  " + listOfNotNull(m.humedad?.let { "${kg(it)}% hum." }, m.temperatura?.let { "${kg(it)} °C" }).joinToString("  "),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (e == Etapa.SECADO && enCurso) {
                    val h = lecturas.lastOrNull { it.humedad != null }?.humedad
                    Text(
                        when {
                            h == null -> "Meta: 10–12 % de humedad"
                            h <= 12.0 -> "✓ Listo para guardar/trillar (${kg(h)} %)"
                            else -> "Falta secar: ${kg(h)} % → meta 10–12 %"
                        },
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary,
                    )
                }
            }
        }
    }
}

@Composable
private fun Dato(titulo: String, valor: String, modifier: Modifier) {
    Card(modifier) {
        Column(Modifier.padding(12.dp)) {
            Text(titulo, style = MaterialTheme.typography.labelMedium)
            Text(valor, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
    }
}
