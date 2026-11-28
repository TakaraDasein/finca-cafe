package com.efren.fincacafe

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.*
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.efren.fincacafe.ui.FincaViewModel
import com.efren.fincacafe.ui.screens.*
import com.efren.fincacafe.ui.theme.FincaTheme

private data class Tab(val ruta: String, val titulo: String, val icono: ImageVector)

private val TABS = listOf(
    Tab("inicio", "Inicio", Icons.Filled.Home),
    Tab("recoleccion", "Cosecha", Icons.Filled.Person),
    Tab("pagos", "Pagos", Icons.Filled.ShoppingCart),
    Tab("beneficio", "Beneficio", Icons.Filled.DateRange),
    Tab("fincas", "Fincas", Icons.Filled.Place),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val dao = (application as FincaApp).db.dao()
        setContent {
            FincaTheme {
                val vm: FincaViewModel = viewModel(factory = FincaViewModel.factory(dao))
                val nav = rememberNavController()
                val actual by nav.currentBackStackEntryAsState()
                Scaffold(bottomBar = {
                    NavigationBar {
                        TABS.forEach { tab ->
                            NavigationBarItem(
                                selected = actual?.destination?.route == tab.ruta,
                                onClick = {
                                    nav.navigate(tab.ruta) {
                                        popUpTo("inicio") { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Icon(tab.icono, null) },
                                label = { Text(tab.titulo) },
                            )
                        }
                    }
                }) { pad ->
                    NavHost(nav, startDestination = "inicio", modifier = Modifier.padding(pad)) {
                        composable("inicio") { InicioScreen(vm, onRiegos = { nav.navigate("riegos") }) }
                        composable("recoleccion") { RecoleccionScreen(vm) }
                        composable("pagos") { PagosScreen(vm) }
                        composable("beneficio") { BeneficioScreen(vm) }
                        composable("riegos") { RiegosScreen(vm) }
                        composable("fincas") { FincasScreen(vm) }
                    }
                }
            }
        }
    }
}
