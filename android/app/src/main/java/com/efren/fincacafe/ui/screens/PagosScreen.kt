package com.efren.fincacafe.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.efren.fincacafe.data.Pendiente
import com.efren.fincacafe.data.TipoMovimiento
import com.efren.fincacafe.data.Trabajador
import com.efren.fincacafe.ui.FincaViewModel
import com.efren.fincacafe.ui.components.Calculadora
import com.efren.fincacafe.ui.components.pesos
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val FMT = DateTimeFormatter.ofPattern("dd/MM")
private fun dia(e: Long) = LocalDate.ofEpochDay(e).format(FMT)

/** Qué está pidiendo la calculadora en este momento. */
private sealed interface Captura {
    data object Precio : Captura
    data class Jornal(val t: Trabajador, val labor: String) : Captura
    data class Mov(val t: Trabajador, val tipo: String) : Captura
    data object Libre : Captura
}

@Composable
fun PagosScreen(vm: FincaViewModel) {
    val trabajadores by vm.trabajadores.collectAsState()
    val pendientes by vm.pendientesPorTrabajador.collectAsState()
    val tarifa by vm.tarifa.collectAsState()
    val periodo by vm.periodo.collectAsState()
    val pagos by vm.pagos.collectAsState()
    var abierto by remember { mutableStateOf<Trabajador?>(null) }
    var captura by remember { mutableStateOf<Captura?>(null) }
    var pedirLabor by remember { mutableStateOf<Trabajador?>(null) }

    Pantalla("Pagos", "Calculadora", { captura = Captura.Libre }) {
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Precio por kg", style = MaterialTheme.typography.labelMedium)
                            Text(tarifa?.let { pesos(it.precioKg) } ?: "Sin definir", fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleLarge)
                        }
                        OutlinedButton({ captura = Captura.Precio }) { Text("Cambiar") }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Periodo: ${dia(periodo.first)} – ${dia(periodo.second)}")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(periodo.first == vm.hoy, { vm.periodo.value = vm.hoy to vm.hoy }, { Text("Hoy") })
                        FilterChip(periodo.first == vm.inicioSemana, { vm.periodo.value = vm.inicioSemana to vm.hoy }, { Text("Semana") })
                        FilterChip(periodo.first == vm.hoy - 14, { vm.periodo.value = (vm.hoy - 14) to vm.hoy }, { Text("Quincena") })
                        FilterChip(periodo.first == 0L, { vm.periodo.value = 0L to vm.hoy }, { Text("Todo") })
                    }
                }
            }
        }
        item { Text("Pendiente por pagar", style = MaterialTheme.typography.titleMedium) }
        items(trabajadores, key = { it.id }) { t ->
            val pend by remember(t.id) { vm.pendiente(t.id) }.collectAsState(Pendiente(0.0, 0, 0, 0, 0))
            Card(onClick = { abierto = if (abierto?.id == t.id) null else t }, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(t.nombre, fontWeight = FontWeight.Bold)
                            Text("${"%.1f".format(pendientes[t.id] ?: 0.0)} kg")
                        }
                        Text(pesos(pend.total), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    }
                    if (abierto?.id == t.id) {
                        HorizontalDivider(Modifier.padding(vertical = 8.dp))
                        Linea("Café (${"%.1f".format(pend.kilos)} kg)", pend.valorKilos)
                        Linea("Jornales / labores", pend.valorJornales)
                        Linea("Bonos", pend.bonos)
                        Linea("Anticipos y descuentos", -pend.descuentos)
                        HorizontalDivider(Modifier.padding(vertical = 4.dp))
                        Linea("Total a pagar", pend.total, negrita = true)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AssistChip({ pedirLabor = t }, { Text("+ Jornal") })
                            AssistChip({ captura = Captura.Mov(t, TipoMovimiento.ANTICIPO) }, { Text("Anticipo") })
                            AssistChip({ captura = Captura.Mov(t, TipoMovimiento.BONO) }, { Text("Bono") })
                            AssistChip({ captura = Captura.Mov(t, TipoMovimiento.DESCUENTO) }, { Text("Desc.") })
                        }
                        Button({ vm.liquidar(t.id, pend); abierto = null }, Modifier.fillMaxWidth(),
                            enabled = pend.total != 0L || pend.kilos > 0) { Text("Liquidar y marcar pagado") }
                    }
                }
            }
        }
        if (pagos.isNotEmpty()) item { Text("Pagos realizados", style = MaterialTheme.typography.titleMedium) }
        items(pagos, key = { "p" + it.pago.id }) { p ->
            ListItem(
                headlineContent = { Text(p.nombre) },
                supportingContent = { Text("${dia(p.pago.desdeEpochDay)}–${dia(p.pago.hastaEpochDay)} · ${"%.1f".format(p.pago.kilos)} kg · pagado ${dia(p.pago.fechaPagoEpochDay)}") },
                trailingContent = { Text(pesos(p.pago.total), fontWeight = FontWeight.Bold) },
            )
        }
    }

    pedirLabor?.let { t ->
        Formulario("Labor de ${t.nombre}", listOf("Labor (ej. desyerba, poda, beneficio)"), { pedirLabor = null }) { v ->
            if (v[0].isNotBlank()) captura = Captura.Jornal(t, v[0].trim())
        }
    }

    captura?.let { c ->
        val titulo = when (c) {
            Captura.Precio -> "Nuevo precio por kg"
            is Captura.Jornal -> "${c.labor} · ${c.t.nombre}"
            is Captura.Mov -> "${c.tipo.lowercase().replaceFirstChar { it.uppercase() }} · ${c.t.nombre}"
            Captura.Libre -> "Calculadora"
        }
        AlertDialog(
            onDismissRequest = { captura = null },
            title = { Text(titulo) },
            text = {
                Calculadora(unidad = "$", textoUsar = if (c == Captura.Libre) null else "Guardar") { v ->
                    val valor = Math.round(v)
                    when (c) {
                        Captura.Precio -> vm.fijarPrecioKg(valor)
                        is Captura.Jornal -> vm.registrarJornal(c.t.id, c.labor, valor)
                        is Captura.Mov -> vm.registrarMovimiento(c.t.id, c.tipo, valor, "")
                        Captura.Libre -> {}
                    }
                    captura = null
                }
            },
            confirmButton = {}, dismissButton = { TextButton({ captura = null }) { Text("Cerrar") } },
        )
    }
}

@Composable
private fun Linea(texto: String, valor: Long, negrita: Boolean = false) {
    Row(Modifier.fillMaxWidth()) {
        Text(texto, Modifier.weight(1f), fontWeight = if (negrita) FontWeight.Bold else null)
        Text((if (valor < 0) "−" else "") + pesos(kotlin.math.abs(valor)), fontWeight = if (negrita) FontWeight.Bold else null)
    }
}
