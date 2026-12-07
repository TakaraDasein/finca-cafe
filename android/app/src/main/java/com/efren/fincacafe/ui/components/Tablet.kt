package com.efren.fincacafe.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Ancho máximo del contenido: en tablet la app queda centrada y legible en vez de estirada. */
val ANCHO_MAX = 760.dp

/** Pantalla completa (diálogos) con el contenido centrado en tablet. */
@Composable
fun HojaCompleta(content: @Composable () -> Unit) = Surface(Modifier.fillMaxSize()) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Box(Modifier.widthIn(max = ANCHO_MAX).fillMaxSize()) { content() }
    }
}
