package com.efren.fincacafe.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.efren.fincacafe.data.Lote
import com.efren.fincacafe.ui.FincaViewModel
import com.efren.fincacafe.ui.components.pesos

/** Rangos para mirar un lote: semana, 30 días, cosecha (desde el 1 de enero o septiembre), todo. */
internal fun rangosLote(hoy: Long): List<Pair<String, Long>> {
    val f = java.time.LocalDate.ofEpochDay(hoy)
    val inicioCosecha = if (f.monthValue >= 9) f.withMonth(9).withDayOfMonth(1) else f.minusYears(1).withMonth(9).withDayOfMonth(1)
    return listOf("7 días" to hoy - 6, "30 días" to hoy - 29, "Cosecha" to inicioCosecha.toEpochDay(), "Todo" to 0L)
}

@Composable
fun LoteDetalle(vm: FincaViewModel, lote: Lote, onCerrar: () -> Unit) {
    val rangos = remember { rangosLote(vm.hoy) }
    var desde by remember { mutableStateOf(rangos[2].second) }
    val resumen by remember(desde) { vm.resumenLotes(desde, vm.hoy) }.collectAsState(emptyList())
    val porTrab by remember(desde) { vm.kilosLotePorTrabajador(lote.id, desde, vm.hoy) }.collectAsState(emptyList())
    val porDia by remember(desde) { vm.kilosLotePorDia(lote.id, desde, vm.hoy) }.collectAsState(emptyList())
    val r = resumen.firstOrNull { it.loteId == lote.id }
    val kg = r?.kilos ?: 0.0
    val maxDia = porDia.maxOfOrNull { it.kilos } ?: 1.0
    val tandas by remember(lote.id) { vm.tandas(lote.id) }.collectAsState(emptyList())
    var nuevaTanda by remember { mutableStateOf(false) }
    var tandaAbierta by remember { mutableStateOf<Long?>(null) }

    Dialog(onCerrar, DialogProperties(usePlatformDefaultWidth = false)) {
        com.efren.fincacafe.ui.components.HojaCompleta {
            LazyColumn(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(lote.nombre, style = MaterialTheme.typography.headlineSmall)
                            Text(listOf(lote.variedad, "${lote.hectareas} ha").filter { it.isNotBlank() }.joinToString(" · "))
                        }
                        TextButton(onCerrar) { Text("Cerrar") }
                    }
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        rangos.forEach { (n, d) -> FilterChip(desde == d, { desde = d }, { Text(n) }) }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Dato("Café cereza", "${"%.1f".format(kg)} kg", Modifier.weight(1f))
                        Dato("Por hectárea", if (lote.hectareas > 0) "${"%.0f".format(kg / lote.hectareas)} kg" else "—", Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Dato("Costo recolección", pesos(r?.valor ?: 0), Modifier.weight(1f))
                        Dato("Días / recolectores", "${r?.dias ?: 0} / ${r?.trabajadores ?: 0}", Modifier.weight(1f))
                    }
                }
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Beneficio (tandas)", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        TextButton({ nuevaTanda = true }) { Text("+ Tanda") }
                    }
                    if (tandas.isEmpty()) Text("Aún no hay café de este lote en proceso.", style = MaterialTheme.typography.bodySmall)
                }
                items(tandas, key = { "t" + it.tanda.id }) { TarjetaTanda(vm, it) { tandaAbierta = it.tanda.id } }
                item { Text("Quién recogió", style = MaterialTheme.typography.titleMedium) }
                if (porTrab.isEmpty()) item { Text("Sin recolección en este rango.") }
                items(porTrab) { k ->
                    Row(Modifier.fillMaxWidth()) {
                        Text(k.nombre, Modifier.weight(1f))
                        Text("${"%.1f".format(k.kilos)} kg · ${pesos(k.valor)}", fontWeight = FontWeight.Bold)
                    }
                }
                item { Text("Por día", style = MaterialTheme.typography.titleMedium) }
                items(porDia) { d ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(dia(d.fechaEpochDay), Modifier.width(56.dp))
                        Box(Modifier.weight(1f).height(18.dp)) {
                            Box(Modifier.fillMaxHeight().fillMaxWidth((d.kilos / maxDia).toFloat().coerceIn(0.02f, 1f))
                                .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(4.dp)))
                        }
                        Text(" ${"%.1f".format(d.kilos)} kg", Modifier.width(80.dp))
                    }
                }
            }
        }
    }
    if (nuevaTanda) NuevaTanda(vm, lote) { nuevaTanda = false }
    tandaAbierta?.let { TandaDetalle(vm, it) { tandaAbierta = null } }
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
