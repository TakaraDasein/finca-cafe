package com.efren.fincacafe

import android.os.Bundle
import kotlinx.coroutines.launch
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.efren.fincacafe.ui.FincaViewModel
import com.efren.fincacafe.ui.components.*
import com.efren.fincacafe.ui.screens.*
import com.efren.fincacafe.ui.theme.FincaTheme
import com.efren.fincacafe.ui.theme.color

@OptIn(kotlinx.coroutines.DelicateCoroutinesApi::class)
class MainActivity : ComponentActivity() {
    // Al salir de la app (o pasarla a segundo plano) se hace la copia automática del día.
    override fun onStop() {
        super.onStop()
        (application as FincaApp).let { app ->
            kotlinx.coroutines.GlobalScope.launch { com.efren.fincacafe.data.Respaldo.automatico(app) }
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val dao = (application as FincaApp).db.dao()
        setContent {
            FincaTheme {
                val vm: FincaViewModel = viewModel(factory = FincaViewModel.factory(dao))
                val nav = rememberNavController()
                var acciones by remember { mutableStateOf(false) }
                val tablet = esTablet()
                val sinFinca by vm.sinFinca.collectAsState()
                val finca by vm.finca.collectAsState()
                val prefs = remember { getSharedPreferences("app", MODE_PRIVATE) }
                // Espera a saber si hay finca para elegir la primera pantalla.
                val inicio = when (sinFinca) {
                    null -> return@FincaTheme
                    true -> if (prefs.getBoolean("asistente_omitido", false)) "portada" else "asistente"
                    false -> "portada"
                }
                val irInicio: () -> Unit = { nav.navigate("portada") { popUpTo(0) { inclusive = true } } }
                val ruta = nav.currentBackStackEntryAsState().value?.destination?.route
                val abrir: (Seccion) -> Unit = {
                    nav.navigate(it.name) { launchSingleTop = true; if (tablet) popUpTo("mesa") }
                }
                val irMesa: () -> Unit = { nav.popBackStack("mesa", inclusive = false) }
                val volver: (() -> Unit)? = if (tablet) null else ({ nav.popBackStack() })

                CompositionLocalProvider(LocalDepartamento provides finca?.departamento, LocalInicio provides irInicio,
                    LocalEditarFinca provides { nav.navigate("editarFinca") }) {
                Scaffold { pad ->
                  Row(Modifier.padding(pad).fillMaxSize()) {
                    if (tablet && ruta !in listOf("portada", "asistente", "editarFinca", null)) Riel(ruta, irInicio, irMesa, abrir) { acciones = true }
                    Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
                        NavHost(
                            nav, startDestination = remember { inicio },
                            modifier = if (tablet) Modifier.fillMaxSize().padding(horizontal = 8.dp)
                                else Modifier.widthIn(max = ANCHO_MAX).fillMaxHeight(),
                            enterTransition = { slideInHorizontally { it / 4 } + fadeIn() },
                            exitTransition = { fadeOut() },
                            popEnterTransition = { fadeIn() },
                            popExitTransition = { slideOutHorizontally { it / 4 } + fadeOut() },
                        ) {
                            composable("asistente") {
                                AsistenteScreen(vm, onListo = { nav.navigate("mesa") { popUpTo(0) { inclusive = true } } },
                                    onOmitir = { prefs.edit().putBoolean("asistente_omitido", true).apply(); irInicio() })
                            }
                            composable("editarFinca") {
                                finca?.let { f -> AsistenteScreen(vm, editar = f, onListo = { nav.popBackStack() }, onOmitir = { nav.popBackStack() }) }
                            }
                            composable("portada") {
                                val aMesa = { nav.navigate("mesa") { popUpTo("portada") { inclusive = true } } }
                                PortadaScreen(finca, entrar = aMesa, abrir = { aMesa(); abrir(it) })
                            }
                            composable("mesa") {
                                Box(Modifier.fillMaxSize()) {
                                    MesaScreen(vm, abrir)
                                    if (!tablet) LargeFloatingActionButton(
                                        onClick = { acciones = true },
                                        modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
                                        shape = RoundedCornerShape(24.dp),
                                    ) { Text("+", fontSize = 36.sp) }
                                }
                            }
                            fun seccion(s: Seccion, ilu: @Composable () -> Unit, pantalla: @Composable () -> Unit) =
                                composable(s.name) {
                                    CompositionLocalProvider(LocalVolver provides volver, LocalIlustracion provides ilu) {
                                        MaterialTheme(colorScheme = com.efren.fincacafe.ui.theme.esquemaDe(s)) {
                                            Surface(color = MaterialTheme.colorScheme.background) { pantalla() }
                                        }
                                    }
                                }
                            seccion(Seccion.COSECHA, { IluCosecha(44.dp) }) { RecoleccionScreen(vm) }
                            seccion(Seccion.PAGOS, { IluPagos(44.dp) }) { PagosScreen(vm) }
                            seccion(Seccion.BENEFICIO, { IluBeneficio(44.dp) }) { BeneficioScreen(vm) }
                            seccion(Seccion.LOTES, { IluLotes(44.dp) }) { FincasScreen(vm) }
                            seccion(Seccion.RIEGOS, { IluRiego(44.dp) }) { RiegosScreen(vm) }
                            seccion(Seccion.LUNA, {}) { LunaScreen() }
                        }
                    }
                  }
                }

                }
                if (acciones) ModalBottomSheet(onDismissRequest = { acciones = false }) {
                    Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("¿Qué vas a registrar?", fontWeight = FontWeight.Bold, fontSize = 20.sp,
                            modifier = Modifier.padding(bottom = 8.dp))
                        Accion(Seccion.COSECHA.color, "Pesar café", "Kilos de un recolector", { IluCosecha(48.dp) }) { acciones = false; abrir(Seccion.COSECHA) }
                        Accion(Seccion.PAGOS.color, "Anticipo, bono o jornal", "Movimientos de pago", { IluPagos(48.dp) }) { acciones = false; abrir(Seccion.PAGOS) }
                        Accion(Seccion.BENEFICIO.color, "Nueva tanda", "Llevar café al beneficio", { IluBeneficio(48.dp) }) {
                            acciones = false; vm.abrirNuevaTanda.value = true; abrir(Seccion.BENEFICIO)
                        }
                        Accion(Seccion.RIEGOS.color, "Registrar riego", "Litros y minutos por lote", { IluRiego(48.dp) }) { acciones = false; abrir(Seccion.RIEGOS) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Accion(color: androidx.compose.ui.graphics.Color, titulo: String, sub: String, ilu: @Composable () -> Unit, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = RoundedCornerShape(18.dp), color = com.efren.fincacafe.ui.theme.tinte(color, .14f),
        border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = .5f)),
        modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            ilu(); Spacer(Modifier.width(14.dp))
            Column { Text(titulo, fontWeight = FontWeight.Bold, color = color); Text(sub, style = MaterialTheme.typography.bodySmall) }
        }
    }
}

/** Tablet: pantalla de al menos 700 dp de ancho (vertical u horizontal). */
@Composable
fun esTablet() = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 700

/** Menú lateral fijo para tablet: la Mesa y cada sección con su ilustración, y el botón de registrar. */
@Composable
private fun Riel(ruta: String?, irInicio: () -> Unit, irMesa: () -> Unit, abrir: (Seccion) -> Unit, onMas: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxHeight().width(124.dp)) {
        Column(Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            LargeFloatingActionButton(onMas, shape = RoundedCornerShape(24.dp), modifier = Modifier.size(68.dp)) {
                Text("+", fontSize = 36.sp)
            }
            Spacer(Modifier.height(10.dp))
            ItemRiel("Inicio", false, MaterialTheme.colorScheme.primary, irInicio) { Text("⌂", fontSize = 30.sp, color = MaterialTheme.colorScheme.primary) }
            ItemRiel("Mesa", ruta == "mesa", MaterialTheme.colorScheme.primary, irMesa) { Text("▦", fontSize = 30.sp, color = MaterialTheme.colorScheme.primary) }
            ItemRiel("Cosecha", ruta == Seccion.COSECHA.name, Seccion.COSECHA.color, { abrir(Seccion.COSECHA) }) { IluCosecha(38.dp) }
            ItemRiel("Pagos", ruta == Seccion.PAGOS.name, Seccion.PAGOS.color, { abrir(Seccion.PAGOS) }) { IluPagos(38.dp) }
            ItemRiel("Beneficio", ruta == Seccion.BENEFICIO.name, Seccion.BENEFICIO.color, { abrir(Seccion.BENEFICIO) }) { IluBeneficio(38.dp) }
            ItemRiel("Lotes", ruta == Seccion.LOTES.name, Seccion.LOTES.color, { abrir(Seccion.LOTES) }) { IluLotes(38.dp) }
            ItemRiel("Riegos", ruta == Seccion.RIEGOS.name, Seccion.RIEGOS.color, { abrir(Seccion.RIEGOS) }) { IluRiego(38.dp) }
            ItemRiel("Luna", ruta == Seccion.LUNA.name, Seccion.LUNA.color, { abrir(Seccion.LUNA) }) { Text("☾", fontSize = 30.sp) }
        }
    }
}

@Composable
private fun ItemRiel(titulo: String, activo: Boolean, color: androidx.compose.ui.graphics.Color, onClick: () -> Unit, ilu: @Composable () -> Unit) {
    Surface(onClick = onClick, shape = RoundedCornerShape(20.dp),
        color = if (activo) color.copy(alpha = .22f) else androidx.compose.ui.graphics.Color.Transparent,
        border = if (activo) androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = .6f)) else null,
        modifier = Modifier.width(104.dp)) {
        Column(Modifier.padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.height(40.dp), contentAlignment = Alignment.Center) { ilu() }
            Text(titulo, style = MaterialTheme.typography.labelLarge, color = color,
                fontWeight = if (activo) FontWeight.Bold else FontWeight.Normal)
        }
    }
}
