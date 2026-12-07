package com.efren.fincacafe

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.navigation.compose.rememberNavController
import com.efren.fincacafe.ui.FincaViewModel
import com.efren.fincacafe.ui.components.*
import com.efren.fincacafe.ui.screens.*
import com.efren.fincacafe.ui.theme.FincaTheme

class MainActivity : ComponentActivity() {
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
                val abrir: (Seccion) -> Unit = { nav.navigate(it.name) { launchSingleTop = true } }
                val volver: () -> Unit = { nav.popBackStack() }

                Scaffold { pad ->
                    Box(Modifier.padding(pad).fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                        NavHost(
                            nav, startDestination = "mesa",
                            modifier = Modifier.widthIn(max = com.efren.fincacafe.ui.components.ANCHO_MAX).fillMaxHeight(),
                            enterTransition = { slideInHorizontally { it / 4 } + fadeIn() },
                            exitTransition = { fadeOut() },
                            popEnterTransition = { fadeIn() },
                            popExitTransition = { slideOutHorizontally { it / 4 } + fadeOut() },
                        ) {
                            composable("mesa") {
                                Box(Modifier.fillMaxSize()) {
                                    MesaScreen(vm, abrir)
                                    LargeFloatingActionButton(
                                        onClick = { acciones = true },
                                        modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
                                        shape = RoundedCornerShape(24.dp),
                                    ) { Text("+", fontSize = 36.sp) }
                                }
                            }
                            fun seccion(s: Seccion, ilu: @Composable () -> Unit, pantalla: @Composable () -> Unit) =
                                composable(s.name) {
                                    CompositionLocalProvider(LocalVolver provides volver, LocalIlustracion provides ilu) { pantalla() }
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

                if (acciones) ModalBottomSheet(onDismissRequest = { acciones = false }) {
                    Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("¿Qué vas a registrar?", fontWeight = FontWeight.Bold, fontSize = 20.sp,
                            modifier = Modifier.padding(bottom = 8.dp))
                        Accion("Pesar café", "Kilos de un recolector", { IluCosecha(48.dp) }) { acciones = false; abrir(Seccion.COSECHA) }
                        Accion("Anticipo, bono o jornal", "Movimientos de pago", { IluPagos(48.dp) }) { acciones = false; abrir(Seccion.PAGOS) }
                        Accion("Nueva tanda", "Llevar café al beneficio", { IluBeneficio(48.dp) }) {
                            acciones = false; vm.abrirNuevaTanda.value = true; abrir(Seccion.BENEFICIO)
                        }
                        Accion("Registrar riego", "Litros y minutos por lote", { IluRiego(48.dp) }) { acciones = false; abrir(Seccion.RIEGOS) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Accion(titulo: String, sub: String, ilu: @Composable () -> Unit, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            ilu(); Spacer(Modifier.width(14.dp))
            Column { Text(titulo, fontWeight = FontWeight.Bold); Text(sub, style = MaterialTheme.typography.bodySmall) }
        }
    }
}
