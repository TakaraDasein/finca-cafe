package com.efren.fincacafe.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import com.efren.fincacafe.ui.screens.Seccion

/** Color propio de cada apartado: ayuda a saber dónde estás de un vistazo. */
val Seccion.color: Color get() = when (this) {
    Seccion.COSECHA -> Color(0xFFE8857A)   // cereza madura
    Seccion.PAGOS -> Color(0xFF8CCB8A)     // billete
    Seccion.BENEFICIO -> Color(0xFFF2B866) // sol del secado
    Seccion.LOTES -> Color(0xFF5FC4B4)     // monte
    Seccion.RIEGOS -> Color(0xFF6FB3EA)    // agua
    Seccion.LUNA -> Color(0xFFA9B1E6)      // noche
}

/** Fondo de tarjeta teñido con el color del apartado. */
@Composable
fun tinte(c: Color, alpha: Float = .10f): Color = c.copy(alpha = alpha).compositeOver(MaterialTheme.colorScheme.surfaceContainer)

/** Esquema de colores de una sección: botones, chips y acentos toman su color. */
@Composable
fun esquemaDe(s: Seccion): ColorScheme {
    val cs = MaterialTheme.colorScheme
    val c = s.color
    return cs.copy(
        primary = c, onPrimary = Color(0xFF1A1410),
        primaryContainer = c.copy(alpha = .30f).compositeOver(cs.surface), onPrimaryContainer = cs.onSurface,
        secondaryContainer = c.copy(alpha = .25f).compositeOver(cs.surface), onSecondaryContainer = cs.onSurface,
        surfaceContainer = c.copy(alpha = .06f).compositeOver(cs.surfaceContainer),
        surfaceContainerHigh = c.copy(alpha = .08f).compositeOver(cs.surfaceContainerHigh),
        surfaceContainerHighest = c.copy(alpha = .10f).compositeOver(cs.surfaceContainerHighest),
    )
}

/** Color propio de cada etapa del beneficio. */
val com.efren.fincacafe.data.Etapa.color: Color get() = when (this) {
    com.efren.fincacafe.data.Etapa.REVALSE -> Color(0xFF6FB3EA)      // agua del tanque
    com.efren.fincacafe.data.Etapa.DESPULPADO -> Color(0xFFE8857A)   // pulpa roja
    com.efren.fincacafe.data.Etapa.FERMENTACION -> Color(0xFFC59AE8) // fermento
    com.efren.fincacafe.data.Etapa.LAVADO -> Color(0xFF5FD0D9)       // agua limpia
    com.efren.fincacafe.data.Etapa.SECADO -> Color(0xFFF2C060)       // sol
    com.efren.fincacafe.data.Etapa.TRILLA -> Color(0xFFD8BC94)       // pergamino
    com.efren.fincacafe.data.Etapa.TOSTION -> Color(0xFFDB7E4E)      // fuego
    com.efren.fincacafe.data.Etapa.EMPAQUE -> Color(0xFF8CCB8A)      // listo
}
