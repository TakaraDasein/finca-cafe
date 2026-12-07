package com.efren.fincacafe.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.efren.fincacafe.lunar.LunarCalendar
import com.efren.fincacafe.ui.FincaViewModel
import com.efren.fincacafe.ui.components.*
import com.efren.fincacafe.ui.theme.Noche
import com.efren.fincacafe.ui.theme.color
import java.time.LocalDate
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Destinos que se abren desde la Mesa. */
enum class Seccion { COSECHA, PAGOS, BENEFICIO, LUNA, LOTES, RIEGOS }

/** Mesa de la finca: tablero de tarjetas ilustradas. Cada tarjeta abre su sección a pantalla completa. */
@Composable
fun MesaScreen(vm: FincaViewModel, abrir: (Seccion) -> Unit) {
    val luna = remember { LunarCalendar.info(LocalDate.now()) }
    val kilos by vm.kilosHoy.collectAsState()
    val trabajadores by vm.trabajadores.collectAsState()
    val lotes by vm.lotes.collectAsState()
    val tarifa by vm.tarifa.collectAsState()
    val ultimo by vm.ultimoRiego.collectAsState()
    val tandas by remember { vm.tandas() }.collectAsState(emptyList())
    val desdeCosecha = remember { rangosLote(vm.hoy)[2].second }
    val resumen by remember { vm.resumenLotes(desdeCosecha, vm.hoy) }.collectAsState(emptyList())
    LaunchedEffect(Unit) { vm.fecha.value = vm.hoy }
    val kgHoy = kilos.values.sum()
    val activas = tandas.count { it.tanda.finMillis == null }
    val diasRiego = ultimo?.let { vm.hoy - it }
    val fecha = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", Locale("es")))

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Encabezado: la finca ilustrada, su nombre, la fecha y la luna
        val anchoPantalla = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp
        Box(Modifier.fillMaxWidth().height(if (anchoPantalla >= 700) 210.dp else 170.dp)) {
            if (anchoPantalla >= 700) {
                // Tablet: la escena completa a la derecha, sobre una franja de cielo
                Box(Modifier.matchParentSize().background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(24.dp)))
                IluPedacitoCielo(Modifier.align(Alignment.CenterEnd).padding(end = 56.dp).fillMaxHeight().aspectRatio(1.6f))
            } else IluPedacitoCielo(Modifier.matchParentSize(), cubrir = true)
            // Velo para que el texto se lea sobre el cielo
            Box(Modifier.matchParentSize().background(
                androidx.compose.ui.graphics.Brush.horizontalGradient(
                    listOf(Color(0xCC14100D), Color(0x0014100D))), RoundedCornerShape(24.dp)))
            Column(Modifier.align(Alignment.TopStart).padding(16.dp)) {
                Text(fecha.replaceFirstChar { it.uppercase() }, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelLarge)
                Text(vm.finca.collectAsState().value?.nombre ?: "Pedacito de Cielo", fontFamily = androidx.compose.ui.text.font.FontFamily.Serif,
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic, fontWeight = FontWeight.Bold,
                    fontSize = if (anchoPantalla >= 700) 38.sp else 30.sp, color = MaterialTheme.colorScheme.primary)
            }
            Row(Modifier.align(Alignment.TopEnd).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                LocalInicio.current?.let { ir ->
                    if (anchoPantalla < 700) FilledTonalIconButton(ir) { Text("⌂", fontSize = 22.sp) }
                }
                AnimatedMoon(luna.iluminacion, luna.creciente, Modifier.padding(4.dp).size(36.dp))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Resumen("Hoy", "%.1f".format(kgHoy), "kg", Modifier.weight(1f), Seccion.COSECHA.color)
            Resumen("Recolectores", "${trabajadores.size}", "", Modifier.weight(1f), Seccion.PAGOS.color)
            Resumen("En beneficio", "$activas", if (activas == 1) "tanda" else "tandas", Modifier.weight(1f), Seccion.BENEFICIO.color)
        }

        val cosecha: @Composable (Modifier) -> Unit = { m -> Tarjeta("Cosecha", "%.1f kg hoy".format(kgHoy), m, { abrir(Seccion.COSECHA) }, seccion = Seccion.COSECHA) { IluCosecha() } }
        val pagos: @Composable (Modifier) -> Unit = { m -> Tarjeta("Pagos", tarifa?.let { "${pesos(it.precioKg)} / kg" } ?: "Fija el precio", m,
            { abrir(Seccion.PAGOS) }, seccion = Seccion.PAGOS) { IluPagos() } }
        val beneficio: @Composable (Modifier) -> Unit = { m -> Tarjeta("Beneficio", if (activas == 0) "Sin tandas" else "$activas en proceso", m,
            { abrir(Seccion.BENEFICIO) }, seccion = Seccion.BENEFICIO) { IluBeneficio() } }
        val lunaT: @Composable (Modifier) -> Unit = { m -> Tarjeta("Luna", luna.fase.nombre, m, { abrir(Seccion.LUNA) }, seccion = Seccion.LUNA, oscura = true) {
            AnimatedMoon(luna.iluminacion, luna.creciente, Modifier.size(72.dp)) } }
        val lotesT: @Composable (Modifier) -> Unit = { m -> Tarjeta("Lotes", "${lotes.size} lotes · ${"%.0f".format(resumen.sumOf { it.kilos })} kg esta cosecha",
            m, { abrir(Seccion.LOTES) }, seccion = Seccion.LOTES) { IluLotes(72.dp) } }
        val riegosT: @Composable (Modifier) -> Unit = { m -> Tarjeta("Riegos", if (diasRiego == null) "Sin registros" else "Último hace $diasRiego días",
            m, { abrir(Seccion.RIEGOS) }, seccion = Seccion.RIEGOS, alerta = diasRiego != null && diasRiego > 5) { IluRiego(72.dp) } }
        // Carrusel horizontal de tarjetas: se desliza con el dedo y se detiene en cada tarjeta.
        val tablet = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 700
        val anchoT = if (tablet) 260.dp else 168.dp
        val tarjetas = listOf(cosecha, pagos, beneficio, lotesT, riegosT, lunaT)
        val estado = androidx.compose.foundation.lazy.rememberLazyListState()
        Text("Desliza para ver más  ›", style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        androidx.compose.foundation.lazy.LazyRow(
            state = estado,
            flingBehavior = androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior(estado),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(tarjetas.size) { i -> tarjetas[i](Modifier.width(anchoT)) }
        }
        TarjetaRespaldo()
        Spacer(Modifier.height(80.dp)) // espacio para el botón flotante
    }
}

@Composable
private fun Resumen(titulo: String, valor: String, unidad: String, modifier: Modifier, color: Color) {
    Surface(modifier, shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(titulo, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(verticalAlignment = Alignment.Bottom) {
                Text(valor, fontSize = 24.sp, fontWeight = FontWeight.Bold,
                    color = color)
                if (unidad.isNotEmpty()) Text(" $unidad", style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(bottom = 4.dp))
            }
        }
    }
}

@Composable
private fun Tarjeta(
    titulo: String, sub: String, modifier: Modifier, onClick: () -> Unit,
    oscura: Boolean = false, alerta: Boolean = false, seccion: Seccion? = null, ilu: @Composable () -> Unit,
) {
    val c = seccion?.color ?: MaterialTheme.colorScheme.outlineVariant
    Surface(
        onClick = onClick, modifier = modifier.heightIn(min = 176.dp), shape = RoundedCornerShape(26.dp),
        color = if (oscura) Noche else com.efren.fincacafe.ui.theme.tinte(c, .12f),
        border = BorderStroke(if (alerta) 1.5.dp else 1.dp, if (alerta) MaterialTheme.colorScheme.error else c.copy(alpha = .55f)),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
            ilu()
            Spacer(Modifier.height(14.dp))
            Box(Modifier.width(28.dp).height(4.dp).background(c, RoundedCornerShape(2.dp)))
            Spacer(Modifier.height(6.dp))
            Text(titulo, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = if (oscura) Color(0xFFEEEEEE) else c)
            Text(sub, style = MaterialTheme.typography.bodySmall,
                color = if (oscura) Color(0xFFBDBDC7) else if (alerta) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun TarjetaAncha(titulo: String, sub: String, onClick: () -> Unit, alerta: Boolean = false, ilu: @Composable () -> Unit) {
    Surface(
        onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, if (alerta) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            ilu()
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(titulo, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(sub, style = MaterialTheme.typography.bodySmall,
                    color = if (alerta) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("›", fontSize = 28.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Calendario lunar (antes era el Inicio). */
@Composable
fun LunaScreen() {
    val luna = remember { LunarCalendar.info(LocalDate.now()) }
    val fmt = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", Locale("es"))
    val volver = LocalVolver.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (volver != null) IconButton(volver) { Text("‹", style = MaterialTheme.typography.headlineMedium) }
            Text("Calendario lunar", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
        }
        Surface(shape = RoundedCornerShape(26.dp), color = Noche, contentColor = Color(0xFFEEEEEE)) {
            Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                AnimatedMoon(luna.iluminacion, luna.creciente, Modifier.size(180.dp))
                Text(luna.fase.nombre, style = MaterialTheme.typography.headlineSmall)
                Text(luna.fecha.format(fmt), style = MaterialTheme.typography.bodySmall)
                Text("Iluminación ${(luna.iluminacion * 100).toInt()}% · día ${"%.1f".format(luna.edadDias)}",
                    style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(8.dp))
                AssistChip(onClick = {}, label = { Text("Actividad radicular: ${luna.fase.raiz.name.lowercase()}") })
            }
        }
        Text(luna.fase.descripcion)
        Text("Labores recomendadas", fontWeight = FontWeight.Bold)
        luna.fase.labores.forEach { Text("• $it") }
    }
}

/** Respaldo local: guarda o restaura un archivo con todos los datos. */
@Composable
private fun TarjetaRespaldo() {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    var ultimo by remember { mutableLongStateOf(maxOf(com.efren.fincacafe.data.Respaldo.ultimo(ctx),
        com.efren.fincacafe.data.Respaldo.ultimoAuto(ctx))) }
    val auto = android.os.Build.VERSION.SDK_INT >= 29
    LaunchedEffect(Unit) {
        if (com.efren.fincacafe.data.Respaldo.automatico(ctx)) ultimo = com.efren.fincacafe.data.Respaldo.ultimoAuto(ctx)
    }
    var mensaje by remember { mutableStateOf<String?>(null) }
    var confirmar by remember { mutableStateOf<android.net.Uri?>(null) }
    val guardar = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null) scope.launch {
            val r = com.efren.fincacafe.data.Respaldo.exportar(ctx, uri)
            mensaje = if (r.isSuccess) "Respaldo guardado" else "No se pudo guardar: ${r.exceptionOrNull()?.message}"
            ultimo = maxOf(ultimo, com.efren.fincacafe.data.Respaldo.ultimo(ctx))
        }
    }
    val abrir = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri -> confirmar = uri }
    val dias = if (ultimo == 0L) null else ((System.currentTimeMillis() - ultimo) / 86_400_000L)
    val alerta = dias == null || dias > 7

    Surface(shape = RoundedCornerShape(26.dp), color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, if (alerta) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text("Respaldo de datos", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text(when (dias) { null -> "Nunca has guardado un respaldo"; 0L -> "Último respaldo: hoy"
                    1L -> "Último respaldo: ayer"; else -> "Último respaldo: hace $dias días" },
                style = MaterialTheme.typography.bodySmall,
                color = if (alerta) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
            if (auto) Text("Se guarda solo cada día en Descargas › FincaCafe (últimas 14 copias).",
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            mensaje?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary) }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button({ guardar.launch(com.efren.fincacafe.data.Respaldo.nombreSugerido()) }, Modifier.weight(1f)) { Text("Copiar a…") }
                OutlinedButton({ abrir.launch(arrayOf("*/*")) }, Modifier.weight(1f)) { Text("Restaurar") }
            }
        }
    }
    confirmar?.let { uri ->
        AlertDialog(
            onDismissRequest = { confirmar = null },
            title = { Text("¿Restaurar este respaldo?") },
            text = { Text("Los datos actuales se reemplazan por los del archivo. La app se reiniciará.") },
            confirmButton = { TextButton({
                confirmar = null
                scope.launch {
                    val r = com.efren.fincacafe.data.Respaldo.restaurar(ctx, uri)
                    if (r.isFailure) mensaje = r.exceptionOrNull()?.message ?: "No se pudo restaurar"
                }
            }) { Text("Restaurar") } },
            dismissButton = { TextButton({ confirmar = null }) { Text("Cancelar") } },
        )
    }
}
