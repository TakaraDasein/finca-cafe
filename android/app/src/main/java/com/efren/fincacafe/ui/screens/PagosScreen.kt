package com.efren.fincacafe.ui.screens

import androidx.compose.foundation.lazy.grid.items

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.efren.fincacafe.data.*
import com.efren.fincacafe.ui.Exportar
import com.efren.fincacafe.ui.FincaViewModel
import com.efren.fincacafe.ui.components.Calculadora
import com.efren.fincacafe.ui.components.pesos
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val FMT = DateTimeFormatter.ofPattern("dd/MM")
internal fun dia(e: Long) = LocalDate.ofEpochDay(e).format(FMT)

/** Qué está pidiendo la calculadora en este momento. */
private sealed interface Captura {
    data object Precio : Captura
    data class PrecioTrab(val t: Trabajador) : Captura
    data class Jornal(val t: Trabajador, val labor: String) : Captura
    data class Mov(val t: Trabajador, val tipo: String) : Captura
    data class Kilos(val r: RegistroKg) : Captura
    data object Libre : Captura
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PagosScreen(vm: FincaViewModel) {
    val trabajadores by vm.trabajadores.collectAsState()
    val pendientes by vm.pendientesPorTrabajador.collectAsState()
    val tarifa by vm.tarifa.collectAsState()
    val periodo by vm.periodo.collectAsState()
    val pagos by vm.pagos.collectAsState()
    var abierto by remember { mutableStateOf<Long?>(null) }
    var captura by remember { mutableStateOf<Captura?>(null) }
    var pedirLabor by remember { mutableStateOf<Trabajador?>(null) }
    var detalle by remember { mutableStateOf<Trabajador?>(null) }
    var pagoSel by remember { mutableStateOf<PagoConNombre?>(null) }

    Pantalla("Pagos", "Calculadora", { captura = Captura.Libre }) {
        fila {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Precio general por kg", style = MaterialTheme.typography.labelMedium)
                            Text(tarifa?.let { pesos(it.precioKg) } ?: "Sin definir", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.titleLarge)
                        }
                        OutlinedButton({ captura = Captura.Precio }) { Text("Cambiar") }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Periodo: ${dia(periodo.first)} – ${dia(periodo.second)}")
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(periodo.first == vm.hoy, { vm.periodo.value = vm.hoy to vm.hoy }, { Text("Hoy") })
                        FilterChip(periodo.first == vm.inicioSemana, { vm.periodo.value = vm.inicioSemana to vm.hoy }, { Text("Semana") })
                        FilterChip(periodo.first == vm.hoy - 14, { vm.periodo.value = (vm.hoy - 14) to vm.hoy }, { Text("Quincena") })
                        FilterChip(periodo.first == 0L, { vm.periodo.value = 0L to vm.hoy }, { Text("Todo") })
                    }
                }
            }
        }
        fila { Text("Pendiente por pagar", style = MaterialTheme.typography.titleMedium) }
        items(trabajadores, key = { it.id }) { t ->
            val pend by remember(t.id) { vm.pendiente(t.id) }.collectAsState(Pendiente(0.0, 0, 0, 0, 0))
            Card(onClick = { abierto = if (abierto == t.id) null else t.id }, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        com.efren.fincacafe.ui.components.AvatarTrabajador(t.nombre, 44.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(t.nombre, fontWeight = FontWeight.Bold)
                            Text("${"%.1f".format(pendientes[t.id] ?: 0.0)} kg" +
                                (t.precioKg?.let { " · precio propio ${pesos(it)}" } ?: ""))
                        }
                        Text(pesos(pend.total), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    if (abierto == t.id) {
                        HorizontalDivider(Modifier.padding(vertical = 8.dp))
                        Linea("Café (${"%.1f".format(pend.kilos)} kg)", pend.valorKilos)
                        Linea("Jornales / labores", pend.valorJornales)
                        Linea("Bonos", pend.bonos)
                        Linea("Anticipos y descuentos", -pend.descuentos)
                        HorizontalDivider(Modifier.padding(vertical = 4.dp))
                        Linea("Total a pagar", pend.total, negrita = true)
                        Spacer(Modifier.height(8.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AssistChip({ pedirLabor = t }, { Text("+ Jornal") })
                            AssistChip({ captura = Captura.Mov(t, TipoMovimiento.ANTICIPO) }, { Text("Anticipo") })
                            AssistChip({ captura = Captura.Mov(t, TipoMovimiento.BONO) }, { Text("Bono") })
                            AssistChip({ captura = Captura.Mov(t, TipoMovimiento.DESCUENTO) }, { Text("Descuento") })
                            AssistChip({ captura = Captura.PrecioTrab(t) }, { Text("Precio propio") })
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton({ detalle = t }, Modifier.weight(1f)) { Text("Ver / corregir") }
                            Button({ vm.liquidar(t.id, pend); abierto = null }, Modifier.weight(1f),
                                enabled = pend.total != 0L || pend.kilos > 0) { Text("Liquidar") }
                        }
                    }
                }
            }
        }
        if (pagos.isNotEmpty()) fila { Text("Pagos realizados (toca para enviar)", style = MaterialTheme.typography.titleMedium) }
        items(pagos, key = { "p" + it.pago.id }) { p ->
            Card(onClick = { pagoSel = p }, modifier = Modifier.fillMaxWidth()) {
                ListItem(
                    headlineContent = { Text(p.nombre) },
                    supportingContent = { Text("${dia(p.pago.desdeEpochDay)}–${dia(p.pago.hastaEpochDay)} · ${"%.1f".format(p.pago.kilos)} kg · pagado ${dia(p.pago.fechaPagoEpochDay)}") },
                    trailingContent = { Text(pesos(p.pago.total), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) },
                )
            }
        }
    }

    pedirLabor?.let { t ->
        Formulario("Labor de ${t.nombre}", listOf("Labor (ej. desyerba, poda, beneficio)"), { pedirLabor = null }) { v ->
            if (v[0].isNotBlank()) captura = Captura.Jornal(t, v[0].trim())
        }
    }

    detalle?.let { t ->
        DetallePendiente(vm, t, onCerrar = { detalle = null }, onEditarKg = { captura = Captura.Kilos(it) })
    }

    pagoSel?.let { p -> AccionesPago(vm, p) { pagoSel = null } }

    captura?.let { c ->
        val titulo = when (c) {
            Captura.Precio -> "Precio general por kg"
            is Captura.PrecioTrab -> "Precio propio · ${c.t.nombre}"
            is Captura.Jornal -> "${c.labor} · ${c.t.nombre}"
            is Captura.Mov -> "${c.tipo.lowercase().replaceFirstChar { it.uppercase() }} · ${c.t.nombre}"
            is Captura.Kilos -> "Corregir kilos del ${dia(c.r.fechaEpochDay)}"
            Captura.Libre -> "Calculadora"
        }
        AlertDialog(
            onDismissRequest = { captura = null },
            title = { Text(titulo) },
            text = {
                Column {
                    Calculadora(
                        unidad = if (c is Captura.Kilos) "kg" else "$",
                        inicial = if (c is Captura.Kilos) "%.1f".format(c.r.kilos).replace(',', '.') else "",
                        textoUsar = if (c == Captura.Libre) null else "Guardar",
                    ) { v ->
                        val valor = Math.round(v)
                        when (c) {
                            Captura.Precio -> vm.fijarPrecioKg(valor)
                            is Captura.PrecioTrab -> vm.precioTrabajador(c.t, valor)
                            is Captura.Jornal -> vm.registrarJornal(c.t.id, c.labor, valor)
                            is Captura.Mov -> vm.registrarMovimiento(c.t.id, c.tipo, valor, "")
                            is Captura.Kilos -> vm.corregirKilos(c.r.id, v)
                            Captura.Libre -> {}
                        }
                        captura = null
                    }
                    if (c is Captura.PrecioTrab && c.t.precioKg != null)
                        TextButton({ vm.precioTrabajador(c.t, null); captura = null }) { Text("Quitar precio propio (usar general)") }
                    if (c is Captura.PrecioTrab)
                        Text("Aplica a los kilos que se registren desde ahora.", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {}, dismissButton = { TextButton({ captura = null }) { Text("Cerrar") } },
        )
    }
}

/** Lista lo pendiente del periodo para corregir o borrar. Lo ya liquidado no se puede tocar. */
@Composable
private fun DetallePendiente(vm: FincaViewModel, t: Trabajador, onCerrar: () -> Unit, onEditarKg: (RegistroKg) -> Unit) {
    val kgs by remember(t.id) { vm.registrosKg(t.id) }.collectAsState(emptyList())
    val vals by remember(t.id) { vm.registrosValor(t.id) }.collectAsState(emptyList())
    var borrar by remember { mutableStateOf<(() -> Unit)?>(null) }
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Pendiente de ${t.nombre}") },
        text = {
            LazyColumn(Modifier.heightIn(max = 480.dp)) {
                if (kgs.isEmpty() && vals.isEmpty()) item { Text("No hay registros pendientes en este periodo.") }
                items(kgs, key = { "k" + it.id }) { r ->
                    ListItem(
                        headlineContent = { Text("${"%.1f".format(r.kilos)} kg · ${pesos(r.kilos * r.precioKg)}") },
                        supportingContent = { Text("${dia(r.fechaEpochDay)} · ${r.lote ?: "sin lote"} · ${pesos(r.precioKg)}/kg") },
                        trailingContent = {
                            Row {
                                TextButton({ onEditarKg(r) }) { Text("Editar") }
                                TextButton({ borrar = { vm.borrarKg(r.id) } }) { Text("Borrar") }
                            }
                        },
                    )
                }
                items(vals, key = { (if (it.esMovimiento) "m" else "j") + it.id }) { r ->
                    ListItem(
                        headlineContent = { Text("${r.concepto.lowercase().replaceFirstChar { it.uppercase() }} · ${pesos(r.valor)}") },
                        supportingContent = { Text(dia(r.fechaEpochDay)) },
                        trailingContent = { TextButton({ borrar = { vm.borrarValor(r) } }) { Text("Borrar") } },
                    )
                }
            }
        },
        confirmButton = { TextButton(onCerrar) { Text("Listo") } },
    )
    borrar?.let { accion ->
        AlertDialog(
            onDismissRequest = { borrar = null },
            title = { Text("¿Borrar este registro?") },
            confirmButton = { Button({ accion(); borrar = null }) { Text("Borrar") } },
            dismissButton = { TextButton({ borrar = null }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun AccionesPago(vm: FincaViewModel, p: PagoConNombre, onCerrar: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var anular by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Pago de ${p.nombre} · ${pesos(p.pago.total)}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button({
                    scope.launch { val (k, v) = vm.detallePago(p); Exportar.compartirTexto(ctx, Exportar.texto(p, k, v)) }
                }, Modifier.fillMaxWidth()) { Text("Enviar por WhatsApp (texto)") }
                Button({
                    scope.launch { val (k, v) = vm.detallePago(p); Exportar.compartirPdf(ctx, p, k, v) }
                }, Modifier.fillMaxWidth()) { Text("Generar PDF") }
                OutlinedButton({ anular = true }, Modifier.fillMaxWidth()) { Text("Anular liquidación") }
            }
        },
        confirmButton = { TextButton(onCerrar) { Text("Cerrar") } },
    )
    if (anular) AlertDialog(
        onDismissRequest = { anular = false },
        title = { Text("¿Anular este pago?") },
        text = { Text("Los kilos, jornales y anticipos vuelven a quedar pendientes para corregirlos y liquidar de nuevo.") },
        confirmButton = { Button({ vm.anularPago(p.pago.id); anular = false; onCerrar() }) { Text("Anular") } },
        dismissButton = { TextButton({ anular = false }) { Text("Cancelar") } },
    )
}

@Composable
private fun Linea(texto: String, valor: Long, negrita: Boolean = false) {
    Row(Modifier.fillMaxWidth()) {
        Text(texto, Modifier.weight(1f), fontWeight = if (negrita) FontWeight.Bold else null)
        Text((if (valor < 0) "−" else "") + pesos(kotlin.math.abs(valor)), fontWeight = if (negrita) FontWeight.Bold else null,
            color = if (valor < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
    }
}
