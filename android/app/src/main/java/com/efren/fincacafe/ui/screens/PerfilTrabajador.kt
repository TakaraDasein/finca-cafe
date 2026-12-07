package com.efren.fincacafe.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.efren.fincacafe.data.Trabajador
import com.efren.fincacafe.ui.FincaViewModel
import com.efren.fincacafe.ui.components.AvatarTrabajador
import com.efren.fincacafe.ui.components.pesos
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

/** Perfil del recolector: calendario del mes con kilos por día y acumulados. */
@Composable
fun PerfilTrabajador(vm: FincaViewModel, t: Trabajador, onCerrar: () -> Unit) {
    val es = Locale("es")
    var mes by remember { mutableStateOf(YearMonth.from(LocalDate.ofEpochDay(vm.hoy))) }
    val d0 = mes.atDay(1).toEpochDay()
    val d1 = mes.atEndOfMonth().toEpochDay()
    val dias by remember(t.id, mes) { vm.kilosTrabajadorPorDia(t.id, d0, d1) }.collectAsState(emptyList())
    val delMes by remember(t.id, mes) { vm.acumuladoTrabajador(t.id, d0, d1) }.collectAsState(null)
    val inicioCosecha = remember { rangosLote(vm.hoy)[2].second }
    val cosecha by remember(t.id) { vm.acumuladoTrabajador(t.id, inicioCosecha, vm.hoy) }.collectAsState(null)
    val total by remember(t.id) { vm.acumuladoTrabajador(t.id, 0, vm.hoy) }.collectAsState(null)
    val porDia = dias.associate { it.fechaEpochDay to it.kilos }
    val max = porDia.values.maxOrNull() ?: 1.0
    val diasTrabajados = porDia.count { it.value > 0 }

    Dialog(onCerrar, DialogProperties(usePlatformDefaultWidth = false)) {
        com.efren.fincacafe.ui.components.HojaCompleta {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AvatarTrabajador(t.nombre, 64.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(t.nombre, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        val extra = listOfNotNull(t.documento.takeIf { it.isNotBlank() }?.let { "CC $it" },
                            t.telefono.takeIf { it.isNotBlank() }, t.precioKg?.let { "${pesos(it)}/kg propio" })
                        if (extra.isNotEmpty()) Text(extra.joinToString(" · "), style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(onCerrar) { Text("Cerrar") }
                }
                val tablet = com.efren.fincacafe.esTablet() &&
                    androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp > androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp
                val datos: @Composable () -> Unit = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Acumulado("Esta cosecha", cosecha?.kilos ?: 0.0, cosecha?.valor ?: 0, Modifier.weight(1f), true)
                    Acumulado("Desde siempre", total?.kilos ?: 0.0, total?.valor ?: 0, Modifier.weight(1f))
                }

                }
                val calendario: @Composable () -> Unit = {
                // Calendario del mes
                Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                    Column(Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton({ mes = mes.minusMonths(1) }) { Text("‹", fontSize = 24.sp) }
                            Text(mes.month.getDisplayName(TextStyle.FULL, es).replaceFirstChar { it.uppercase() } + " ${mes.year}",
                                Modifier.weight(1f), textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
                            IconButton({ mes = mes.plusMonths(1) }, enabled = mes.atDay(1).toEpochDay() < vm.hoy - 27) {
                                Text("›", fontSize = 24.sp)
                            }
                        }
                        Row {
                            listOf("L", "M", "M", "J", "V", "S", "D").forEach {
                                Text(it, Modifier.weight(1f), textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        val blancos = mes.atDay(1).dayOfWeek.value - 1
                        val celdas = blancos + mes.lengthOfMonth()
                        for (fila in 0 until (celdas + 6) / 7) {
                            Row {
                                for (c in 0 until 7) {
                                    val n = fila * 7 + c - blancos + 1
                                    if (n < 1 || n > mes.lengthOfMonth()) { Spacer(Modifier.weight(1f)); continue }
                                    val dia = mes.atDay(n).toEpochDay()
                                    Celda(n, porDia[dia], max, dia == vm.hoy, dia > vm.hoy, Modifier.weight(1f)) {
                                        vm.fecha.value = dia; onCerrar()
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("${"%.1f".format(delMes?.kilos ?: 0.0)} kg en el mes · ${pesos(delMes?.valor ?: 0)} · " +
                            "$diasTrabajados ${if (diasTrabajados == 1) "día" else "días"}" +
                            (if (diasTrabajados > 0) " · ${"%.1f".format((delMes?.kilos ?: 0.0) / diasTrabajados)} kg/día" else ""),
                            style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                        Text("Toca un día para registrar o corregir kilos en esa fecha.",
                            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                }
                if (tablet) Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) { datos() }
                    Box(Modifier.weight(1.5f)) { calendario() }
                } else { datos(); calendario() }
            }
        }
    }
}

@Composable
private fun Acumulado(titulo: String, kg: Double, valor: Long, modifier: Modifier, destacado: Boolean = false) {
    Surface(modifier, shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column(Modifier.padding(12.dp)) {
            Text(titulo, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("${"%.1f".format(kg)} kg", fontSize = 22.sp, fontWeight = FontWeight.Bold,
                color = if (destacado) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
            Text(pesos(valor), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun Celda(n: Int, kg: Double?, max: Double, hoy: Boolean, futuro: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val p = MaterialTheme.colorScheme.primary
    val intensidad = if (kg != null && kg > 0) (0.25f + 0.75f * (kg / max).toFloat()).coerceIn(0f, 1f) else 0f
    Box(
        modifier.padding(2.dp).aspectRatio(if (com.efren.fincacafe.esTablet()) 1.4f else 0.8f)
            .background(if (intensidad > 0) p.copy(alpha = intensidad * 0.55f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                RoundedCornerShape(10.dp))
            .then(if (hoy) Modifier.background(p.copy(alpha = 0.08f), RoundedCornerShape(10.dp)) else Modifier)
            .then(if (futuro) Modifier else Modifier.clickable(onClick = onClick)),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$n", style = MaterialTheme.typography.labelSmall,
                color = if (hoy) p else if (futuro) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (hoy) FontWeight.Bold else FontWeight.Normal)
            if (kg != null && kg > 0) Text(if (kg >= 100) "%.0f".format(kg) else "%.1f".format(kg),
                fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}
