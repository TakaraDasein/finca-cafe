package com.efren.fincacafe.ui.screens

import com.efren.fincacafe.ui.theme.color
import androidx.compose.foundation.BorderStroke

import androidx.compose.foundation.lazy.grid.items

import androidx.compose.foundation.clickable
import androidx.compose.ui.focus.focusRequester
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
import com.efren.fincacafe.ui.components.IluEtapa
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.sp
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
        if (tandas.isEmpty()) fila {
            Text("Crea una tanda con el café recogido de un lote para seguir su despulpado, " +
                "fermentación, secado, trilla y tostión.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        val activas = tandas.filter { it.tanda.finMillis == null }
        val cerradas = tandas.filter { it.tanda.finMillis != null }
        if (activas.isNotEmpty()) fila { Text("En proceso", style = MaterialTheme.typography.titleMedium) }
        items(activas, key = { it.tanda.id }) { TarjetaTanda(vm, it) { abierta = it.tanda.id } }
        if (cerradas.isNotEmpty()) fila { Text("Terminadas", style = MaterialTheme.typography.titleMedium) }
        items(cerradas, key = { it.tanda.id }) { TarjetaTanda(vm, it) { abierta = it.tanda.id } }
    }
    if (nueva) NuevaTanda(vm, null) { nueva = false }
    abierta?.let { TandaDetalle(vm, it) { abierta = null } }
}

@Composable
internal fun TarjetaTanda(vm: FincaViewModel, r: TandaResumen, onClick: () -> Unit) {
    val now = ahora()
    val e = etapa(r.etapaActual)
    val metodo = Metodo.valueOf(r.tanda.metodo)
    val enEtapa = r.etapaInicio?.let { now - it } ?: 0
    val alerta = e?.alertaHoras?.let { enEtapa > it * 3_600_000L } == true
    val siguiente = e?.let { a -> metodo.etapas.getOrNull(metodo.etapas.indexOf(a) + 1) }
    val terminada = r.tanda.finMillis != null
    var avanzar by remember { mutableStateOf(false) }
    var medir by remember { mutableStateOf(false) }
    val ce = if (terminada) Etapa.EMPAQUE.color else e?.color ?: MaterialTheme.colorScheme.primary

    Card(onClick = onClick, modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = com.efren.fincacafe.ui.theme.tinte(ce, .12f)),
        border = BorderStroke(1.dp, ce.copy(alpha = .5f))) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = RoundedCornerShape(18.dp), color = ce.copy(alpha = .18f)) {
                    Box(Modifier.padding(6.dp)) { IluEtapa(if (terminada) "EMPAQUE" else r.etapaActual, 72.dp) }
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        if (terminada) "Terminada" else e?.nombre ?: "",
                        style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
                        color = if (alerta) MaterialTheme.colorScheme.error else ce,
                    )
                    Text(
                        if (terminada) "Proceso total ${duracion(r.tanda.finMillis!! - r.tanda.inicioMillis)}"
                        else "lleva ${duracion(enEtapa)}" + (r.ultimaHumedad?.let { " · ${kg(it)}% hum." } ?: ""),
                        color = if (alerta) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                    )
                    Text("${r.tanda.codigo} · ${r.lote} · ${kg(r.tanda.kgCereza)} kg · ${metodo.nombre}",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (alerta) Text("⚠ Lleva más de lo usual en ${e?.nombre?.lowercase()}", color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp))
            // Barra de etapas: hecha / actual / pendiente
            Spacer(Modifier.height(10.dp))
            val idx = if (terminada) metodo.etapas.size else metodo.etapas.indexOf(e)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                metodo.etapas.forEachIndexed { i, et ->
                    Box(Modifier.weight(1f).height(if (i == idx) 8.dp else 6.dp).background(
                        when {
                            i < idx -> et.color.copy(alpha = .75f)
                            i == idx -> et.color
                            else -> et.color.copy(alpha = .15f)
                        }, RoundedCornerShape(3.dp)))
                }
            }
            Row(Modifier.padding(top = 4.dp)) {
                metodo.etapas.forEachIndexed { i, et ->
                    Text(et.nombre.take(5), Modifier.weight(1f), fontSize = 10.sp, maxLines = 1,
                        fontWeight = if (i == idx) FontWeight.Bold else null,
                        color = if (i <= idx) et.color else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (!terminada && r.etapaId != null) {
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (e == Etapa.SECADO || e == Etapa.FERMENTACION || e == Etapa.TOSTION)
                        OutlinedButton({ medir = true }, border = BorderStroke(1.dp, ce),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ce)) { Text(if (e == Etapa.SECADO) "Humedad" else "Temp.") }
                    // El botón lleva el color de la etapa a la que se pasa
                    Button({ avanzar = true }, Modifier.weight(1f), colors = ButtonDefaults.buttonColors(
                        containerColor = siguiente?.color ?: Etapa.EMPAQUE.color, contentColor = Color(0xFF1A1410))) {
                        Text(if (siguiente != null) "Pasar a ${siguiente.nombre} ›" else "Terminar tanda ✓", maxLines = 1)
                    }
                }
            }
        }
    }
    if (avanzar && r.etapaId != null && e != null) DialogoAvanzar(e, siguiente, { avanzar = false }) { kgSal, sig ->
        vm.avanzarId(r.tanda.id, r.etapaId, kgSal, sig)
    }
    if (medir && r.etapaId != null) Formulario("Lectura en ${e?.nombre?.lowercase()}",
        listOf("Humedad del grano %", "Temperatura °C"), { medir = false }, numerico = true) { v ->
        val h = v[0].replace(',', '.').toDoubleOrNull(); val c = v[1].replace(',', '.').toDoubleOrNull()
        if (h != null || c != null) vm.medir(r.etapaId, h, c)
    }
}

/** Confirmar cambio de etapa: kilos de salida opcionales, o cerrar la tanda. */
@Composable
internal fun DialogoAvanzar(actual: Etapa, siguiente: Etapa?, onCerrar: () -> Unit, onAvanzar: (Double?, Etapa?) -> Unit) {
    AlertDialog(
        onDismissRequest = onCerrar,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IluEtapa(siguiente?.name ?: "EMPAQUE", 48.dp); Spacer(Modifier.width(10.dp))
                Text(if (siguiente != null) "${actual.nombre} → ${siguiente.nombre}" else "Terminar ${actual.nombre.lowercase()}")
            }
        },
        text = {
            Column {
                Text("¿Con cuántos kilos sale de ${actual.nombre.lowercase()}? (opcional)", style = MaterialTheme.typography.bodySmall)
                Calculadora(unidad = "kg", maximo = 50_000.0, textoUsar = if (siguiente != null) "Guardar y seguir" else "Guardar y cerrar") { k ->
                    onAvanzar(k, siguiente); onCerrar()
                }
                Row {
                    TextButton({ onAvanzar(null, siguiente); onCerrar() }) { Text("Sin pesar") }
                    if (siguiente != null) TextButton({ onAvanzar(null, null); onCerrar() }) { Text("Cerrar tanda aquí") }
                }
            }
        },
        confirmButton = {}, dismissButton = { TextButton(onCerrar) { Text("Cancelar") } },
    )
}

/** Crear tanda: elige lote, toma los kilos recogidos sin procesar y el método. */
@Composable
internal fun NuevaTanda(vm: FincaViewModel, loteFijo: Lote?, onCerrar: () -> Unit) {
    val lotes by vm.lotes.collectAsState()
    var lote by remember { mutableStateOf(loteFijo ?: lotes.firstOrNull()) }
    var dias by remember { mutableIntStateOf(1) } // 1 = solo hoy
    var metodo by remember { mutableStateOf(Metodo.LAVADO) }
    var vincular by remember { mutableStateOf(true) }
    var nombre by remember { mutableStateOf("") }
    val desde = vm.hoy - (dias - 1)
    val disponible by remember(lote?.id, desde) {
        lote?.let { vm.kgSinTanda(it.id, desde, vm.hoy) } ?: kotlinx.coroutines.flow.flowOf(0.0)
    }.collectAsState(0.0)

    Dialog(onCerrar, DialogProperties(usePlatformDefaultWidth = false)) {
        com.efren.fincacafe.ui.components.HojaCompleta {
            LazyColumn(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Nueva tanda", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                        TextButton(onCerrar) { Text("Cancelar") }
                    }
                }
                item {
                    OutlinedTextField(nombre, { nombre = it }, Modifier.fillMaxWidth(), singleLine = true,
                        label = { Text("Nombre de la tanda (opcional)") },
                        placeholder = { Text("Ej: Pasilla del alto, Microlote Geisha…") })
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
                            unidad = "kg", textoUsar = "Crear tanda", maximo = 50_000.0,
                        ) { kgIn ->
                            lote?.let { vm.crearTanda(it, kgIn, metodo, desde, vm.hoy, vincular, nombre); onCerrar() }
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
    var renombrar by remember { mutableStateOf(false) }
    val t = tanda ?: return
    val metodo = Metodo.valueOf(t.metodo)
    val abierta = etapas.firstOrNull { it.finMillis == null }
    val actual = etapa(abierta?.etapa)
    val siguiente = actual?.let { a -> metodo.etapas.getOrNull(metodo.etapas.indexOf(a) + 1) }
    val pergamino = etapas.firstOrNull { it.etapa == Etapa.SECADO.name }?.kgSalida

    Dialog(onCerrar, DialogProperties(usePlatformDefaultWidth = false)) {
        com.efren.fincacafe.ui.components.HojaCompleta {
            LazyColumn(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable { renombrar = true }) {
                                Text(t.codigo, style = MaterialTheme.typography.headlineSmall)
                                Text("  ✎", color = MaterialTheme.colorScheme.primary)
                            }
                            Text("${lotes.firstOrNull { it.id == t.loteId }?.nombre ?: ""} · ${metodo.nombre} · inició ${fechaHora(t.inicioMillis)}")
                        }
                        TextButton(onCerrar) { Text("Cerrar") }
                    }
                }
                item {
                    val ce = if (t.finMillis != null) Etapa.EMPAQUE.color else actual?.color ?: MaterialTheme.colorScheme.primary
                    Surface(shape = RoundedCornerShape(26.dp), color = com.efren.fincacafe.ui.theme.tinte(ce, .14f),
                        border = BorderStroke(1.dp, ce.copy(alpha = .5f)), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            IluEtapa(if (t.finMillis != null) "EMPAQUE" else abierta?.etapa, 140.dp)
                            Text(if (t.finMillis != null) "Terminada" else actual?.nombre ?: "",
                                style = MaterialTheme.typography.headlineSmall, color = ce)
                            abierta?.let { Text("lleva ${duracion(now - it.inicioMillis)}") }
                        }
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
                        Button({ avanzar = true }, Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(
                            containerColor = siguiente?.color ?: Etapa.EMPAQUE.color, contentColor = Color(0xFF1A1410))) {
                            Text(if (siguiente != null) "Terminar ${actual.nombre.lowercase()} → ${siguiente.nombre}" else "Terminar ${actual.nombre.lowercase()} y cerrar tanda")
                        }
                        OutlinedButton({ medir = true }, Modifier.fillMaxWidth()) { Text("Registrar humedad / temperatura") }
                    } else Text("Tanda terminada el ${t.finMillis?.let(::fechaHora)}", fontWeight = FontWeight.Bold)
                    TextButton({ borrar = true }) { Text("Eliminar tanda", color = MaterialTheme.colorScheme.error) }
                }
            }
        }
    }

    if (avanzar && abierta != null && actual != null) DialogoAvanzar(actual, siguiente, { avanzar = false }) { k, sig ->
        vm.avanzar(t, abierta, k, sig)
    }
    if (medir && abierta != null) Formulario("Lectura en ${actual?.nombre?.lowercase()}",
        listOf("Humedad del grano %", "Temperatura °C"), { medir = false }, numerico = true) { v ->
        val h = v[0].replace(',', '.').toDoubleOrNull(); val c = v[1].replace(',', '.').toDoubleOrNull()
        if (h != null || c != null) vm.medir(abierta.id, h, c)
    }
    if (renombrar) {
        var n by remember { mutableStateOf(androidx.compose.ui.text.input.TextFieldValue(t.codigo,
            androidx.compose.ui.text.TextRange(0, t.codigo.length))) }
        val foco = remember { androidx.compose.ui.focus.FocusRequester() }
        LaunchedEffect(Unit) { foco.requestFocus() }
        AlertDialog(
            onDismissRequest = { renombrar = false },
            title = { Text("Nombre de la tanda") },
            text = { OutlinedTextField(n, { n = it }, singleLine = true,
                modifier = Modifier.focusRequester(foco)) },
            confirmButton = { TextButton({ vm.renombrarTanda(t, n.text); renombrar = false }) { Text("Guardar") } },
            dismissButton = { TextButton({ renombrar = false }) { Text("Cancelar") } },
        )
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
        enCurso -> e.color
        hecho -> e.color.copy(alpha = .7f)
        else -> e.color.copy(alpha = .35f)
    }
    Row {
        Box(Modifier.padding(top = 4.dp).size(14.dp).let {
            if (hecho || enCurso) it.background(color, CircleShape) else it.border(2.dp, color, CircleShape)
        })
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(e.nombre, fontWeight = if (enCurso) FontWeight.Bold else null,
                color = if (reg == null) MaterialTheme.colorScheme.onSurfaceVariant else e.color)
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
