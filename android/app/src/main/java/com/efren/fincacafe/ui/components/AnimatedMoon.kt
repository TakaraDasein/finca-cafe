package com.efren.fincacafe.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import com.efren.fincacafe.ui.theme.LunaClara
import com.efren.fincacafe.ui.theme.LunaOscura
import kotlin.math.abs

/** Dibuja la luna con su fase real y un halo que "respira". */
@Composable
fun AnimatedMoon(iluminacion: Float, creciente: Boolean, modifier: Modifier = Modifier) {
    val t = rememberInfiniteTransition(label = "halo")
    val halo by t.animateFloat(
        initialValue = 0.15f, targetValue = 0.5f,
        animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "haloAlpha",
    )
    Canvas(modifier) {
        val r = size.minDimension / 2f * 0.78f
        val c = center
        drawCircle(Color(0xFFFFF3C4).copy(alpha = halo * iluminacion.coerceAtLeast(0.2f)), r * 1.25f, c)
        drawCircle(LunaOscura, r, c)
        // Mitad iluminada: derecha en creciente, izquierda en menguante
        drawArc(
            color = LunaClara,
            startAngle = if (creciente) -90f else 90f, sweepAngle = 180f, useCenter = true,
            topLeft = Offset(c.x - r, c.y - r), size = Size(2 * r, 2 * r),
        )
        // Terminador: elipse oscura (<50%) o clara (>50%)
        val w = r * abs(1 - 2 * iluminacion)
        drawOval(
            color = if (iluminacion < 0.5f) LunaOscura else LunaClara,
            topLeft = Offset(c.x - w, c.y - r), size = Size(2 * w, 2 * r),
        )
    }
}
