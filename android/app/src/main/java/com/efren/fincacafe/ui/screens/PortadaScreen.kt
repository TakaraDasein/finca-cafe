package com.efren.fincacafe.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.efren.fincacafe.ui.components.*
import com.efren.fincacafe.ui.theme.color

/** Menú inicial: portada de la finca con su ilustración y accesos a cada parte. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PortadaScreen(finca: com.efren.fincacafe.data.Finca?, entrar: () -> Unit, abrir: (Seccion) -> Unit) {
    val nombre = finca?.nombre ?: "Pedacito de Cielo"
    val ancho = androidx.compose.ui.platform.LocalConfiguration.current
    val horizontal = ancho.screenWidthDp > ancho.screenHeightDp && ancho.screenWidthDp >= 600
    val titulo: @Composable () -> Unit = {
        Text(listOfNotNull("Finca cafetera", finca?.departamento?.ifBlank { null }).joinToString(" · "), style = MaterialTheme.typography.labelLarge, letterSpacing = 3.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(nombre, fontFamily = FontFamily.Serif, fontStyle = FontStyle.Italic,
            fontWeight = FontWeight.Bold, fontSize = 46.sp, lineHeight = 48.sp, color = MaterialTheme.colorScheme.primary)
    }
    val menu: @Composable () -> Unit = {
        Button(entrar, Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(20.dp)) {
            Text("Entrar a la Mesa", fontSize = 18.sp)
        }
        Spacer(Modifier.height(12.dp))
        val items = listOf(
            Triple("Cosecha", Seccion.COSECHA) @Composable { IluCosecha(36.dp) },
            Triple("Pagos", Seccion.PAGOS) @Composable { IluPagos(36.dp) },
            Triple("Beneficio", Seccion.BENEFICIO) @Composable { IluBeneficio(36.dp) },
            Triple("Lotes", Seccion.LOTES) @Composable { IluLotes(36.dp) },
            Triple("Riegos", Seccion.RIEGOS) @Composable { IluRiego(36.dp) },
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items.forEach { (n, s, ilu) ->
                Surface(onClick = { abrir(s) }, shape = RoundedCornerShape(18.dp),
                    color = com.efren.fincacafe.ui.theme.tinte(s.color, .14f),
                    border = BorderStroke(1.dp, s.color.copy(alpha = .6f))) {
                    Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        ilu(); Spacer(Modifier.width(8.dp)); Text(n, fontWeight = FontWeight.SemiBold, color = s.color)
                    }
                }
            }
        }
    }
    if (horizontal) Row(Modifier.fillMaxSize().padding(32.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(40.dp)) {
        IluPedacitoCielo(Modifier.weight(1.3f).aspectRatio(1.6f))
        Column(Modifier.weight(1f)) { titulo(); Spacer(Modifier.height(28.dp)); menu() }
    } else Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.Center) {
        Spacer(Modifier.height(16.dp))
        titulo()
        Spacer(Modifier.height(16.dp))
        IluPedacitoCielo(Modifier.fillMaxWidth().aspectRatio(1.6f))
        Spacer(Modifier.height(24.dp))
        menu()
    }
}
