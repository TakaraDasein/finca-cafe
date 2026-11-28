package com.efren.fincacafe.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

/*
 * Ilustraciones animadas de la "Mesa de la finca".
 * Trazos portados del prototipo (prototype/index.html), dibujados en un lienzo de 64×64.
 */

object Tinta {
    val c1 = Color(0xFFC8A07E)   // café claro
    val c2 = Color(0xFFA47551)   // café medio
    val c3 = Color(0xFF6F4E37)   // café oscuro
    val linea = Color(0xFFE9DCCD)
    val linea2 = Color(0xFF9C8B7C)
    val hoja = Color(0xFF8FBF7F)
}

private val cache = mutableMapOf<String, Path>()
private fun p(d: String): Path = cache.getOrPut(d) { PathParser().parsePathString(d).toPath() }

private fun DrawScope.trazo(d: String, color: Color = Tinta.linea, ancho: Float = 2.6f, efecto: PathEffect? = null) =
    drawPath(p(d), color, style = Stroke(ancho, cap = StrokeCap.Round, pathEffect = efecto))

private fun DrawScope.relleno(d: String, color: Color) = drawPath(p(d), color)

/** Lienzo 64×64 escalado al tamaño pedido. */
@Composable
private fun Lienzo(tam: Dp, modifier: Modifier, dibujo: DrawScope.(t: Float) -> Unit) {
    val inf = rememberInfiniteTransition(label = "ilu")
    // t va de 0 a 1 cada 12 s; cada animación usa su propia fracción.
    val t by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(12_000, easing = LinearEasing)), label = "t")
    Canvas(modifier.size(tam)) {
        val k = size.minDimension / 64f
        scale(k, k, pivot = Offset.Zero) { dibujo(t) }
    }
}

/** onda 0..1..0 con periodo en segundos, desfase en segundos. */
private fun onda(t: Float, periodo: Float, desfase: Float = 0f): Float {
    val x = ((t * 12f + desfase) / periodo) % 1f
    return ((1 - kotlin.math.cos(2 * PI * x)) / 2).toFloat()
}
private fun ciclo(t: Float, periodo: Float, desfase: Float = 0f) = ((t * 12f + desfase) / periodo) % 1f

@Composable
fun IluCosecha(tam: Dp = 72.dp, modifier: Modifier = Modifier) = Lienzo(tam, modifier) { t ->
    val vaiven = -4f * onda(t, 4f)
    rotate(vaiven, pivot = Offset(8f, 56f)) {
        trazo("M8 56 C22 46 34 32 56 10")
        relleno("M34 32 c-2-10 4-16 12-16 c0 8-4 14-12 16z", Tinta.hoja.copy(alpha = .85f))
        relleno("M24 42 c-10-2-14 4-14 10 c8 0 12-4 14-10z", Tinta.hoja.copy(alpha = .7f))
    }
    listOf(Triple(26f, 48f, 4.6f) to Tinta.c1, Triple(35f, 45f, 4.2f) to Tinta.c2,
        Triple(44f, 28f, 4.4f) to Tinta.c1, Triple(30f, 54f, 3.8f) to Tinta.c3)
        .forEachIndexed { i, (c, col) ->
            val s = 1f + .15f * onda(t, 2.6f, -i * .3f)
            drawCircle(Color(0xFFB5483B).copy(alpha = .9f).compositeOver(col, i), c.third * s, Offset(c.first, c.second))
            drawCircle(Color.White.copy(alpha = .35f), c.third * .28f, Offset(c.first - c.third * .35f, c.second - c.third * .35f))
        }
}

/** Mezcla roja para las cerezas maduras (las dos primeras) y café para las demás. */
private fun Color.compositeOver(base: Color, i: Int) = if (i < 2) this else base

@Composable
fun IluPagos(tam: Dp = 72.dp, modifier: Modifier = Modifier) = Lienzo(tam, modifier) { t ->
    // Billete que flota
    val y = -2f * onda(t, 3f)
    translate(0f, y) {
        drawRoundRect(Tinta.hoja.copy(alpha = .35f), Offset(6f, 12f), Size(34f, 20f), androidx.compose.ui.geometry.CornerRadius(3f))
        drawRoundRect(Tinta.hoja, Offset(6f, 12f), Size(34f, 20f), androidx.compose.ui.geometry.CornerRadius(3f), style = Stroke(2f))
        drawCircle(Tinta.hoja, 5f, Offset(23f, 22f), style = Stroke(2f))
    }
    // Pila de monedas
    for (i in 0 until 4) {
        val cy = 52f - i * 5f
        drawOval(Tinta.c3, Offset(30f, cy - 1f), Size(26f, 9f))
        drawOval(Tinta.c1, Offset(30f, cy - 4f), Size(26f, 9f))
        drawOval(Tinta.c2, Offset(30f, cy - 4f), Size(26f, 9f), style = Stroke(1.4f))
    }
    // Moneda que cae y se suma
    val f = ciclo(t, 2.4f)
    val alpha = when { f < .15f -> f / .15f; f > .8f -> (1 - f) / .2f; else -> 1f }
    drawOval(Tinta.c1.copy(alpha = alpha), Offset(30f, 4f + 26f * f), Size(26f, 9f))
    trazo("M8 58 H58", Tinta.linea2, 2f)
}

@Composable
fun IluBeneficio(tam: Dp = 72.dp, modifier: Modifier = Modifier) = Lienzo(tam, modifier) { t ->
    // Sol girando
    rotate(360f * ciclo(t, 14f), pivot = Offset(48f, 14f)) {
        drawCircle(Color(0xFFE8C77A), 6f, Offset(48f, 14f))
        trazo("M48 2v3M48 23v3M36 14h3M57 14h3M39.5 5.5l2 2M54.5 20.5l2 2M39.5 22.5l2-2M54.5 7.5l2-2", Color(0xFFE8C77A), 2f)
    }
    // Ondas de calor que suben
    for (i in 0 until 3) {
        val f = ciclo(t, 2.2f, -i * .7f)
        val x = 16f + i * 12f
        translate(0f, -10f * f) {
            trazo("M$x 38 q3 -3 0 -6 q-3 -3 0 -6", Tinta.linea2.copy(alpha = 1f - f), 1.8f)
        }
    }
    // Marquesina / patio de secado con granos
    trazo("M4 46 H60", Tinta.linea, 2.6f)
    trazo("M8 46 V58 M56 46 V58", Tinta.linea2, 2f)
    for (fila in 0..1) for (i in 0..8) {
        val dx = 10f + i * 5.2f + fila * 2.6f
        val dy = 42f - fila * 3f + sin((t * 12f + i) * 1.3f) * .4f
        drawOval(if ((i + fila) % 3 == 0) Tinta.c2 else Tinta.c1, Offset(dx - 2.2f, dy - 1.6f), Size(4.4f, 3.2f))
    }
}

@Composable
fun IluLotes(tam: Dp = 72.dp, modifier: Modifier = Modifier) = Lienzo(tam, modifier) { t ->
    rotate(360f * ciclo(t, 14f), pivot = Offset(46f, 16f)) {
        drawCircle(Tinta.c1, 6f, Offset(46f, 16f))
        trazo("M46 4v3M46 25v3M34 16h3M55 16h3M37.5 7.5l2 2M52.5 22.5l2 2M37.5 24.5l2-2M52.5 9.5l2-2", Tinta.c1, 2f)
    }
    trazo("M4 50 C16 34 28 34 38 44 C46 36 54 36 60 42")
    val dash = PathEffect.dashPathEffect(floatArrayOf(2f, 4f), -12f * ciclo(t, 3f))
    trazo("M10 54 C20 44 28 44 36 52", Tinta.hoja, 2f, dash)
    trazo("M14 58 C24 50 32 50 40 58", Tinta.hoja, 2f, dash)
    trazo("M40 50 C46 44 52 44 58 48", Tinta.hoja, 2f, dash)
}

@Composable
fun IluRiego(tam: Dp = 72.dp, modifier: Modifier = Modifier) = Lienzo(tam, modifier) { t ->
    trazo("M8 54 H56")
    trazo("M14 58 H26 M34 58 H50", Tinta.linea2, 2f)
    // Tallo que crece y hojas que brotan
    val g = (ciclo(t, 3f) / .4f).coerceAtMost(1f)
    drawLine(Tinta.linea, Offset(32f, 54f), Offset(32f, 54f - 24f * g), 2.6f, StrokeCap.Round)
    val h = ((ciclo(t, 3f) - .25f) / .3f).coerceIn(0f, 1f)
    scale(h, pivot = Offset(32f, 40f)) { relleno("M32 40 c-10 0-14-6-14-12 c8 0 14 4 14 12z", Tinta.hoja) }
    scale(((ciclo(t, 3f, -.3f) - .25f) / .3f).coerceIn(0f, 1f), pivot = Offset(32f, 34f)) {
        relleno("M32 34 c8 0 12-6 12-12 c-7 0-12 4-12 12z", Tinta.hoja.copy(alpha = .75f))
    }
    // Gotas que caen
    listOf(20f to 8f, 33f to 4f, 46f to 8f).forEachIndexed { i, (x, y0) ->
        val f = ciclo(t, 2f, -i * .65f)
        val a = when { f < .2f -> f / .2f; f > .8f -> (1 - f) / .2f; else -> 1f }
        translate(0f, -6f + 22f * f) {
            relleno("M$x $y0 c2 3 3 5 3 6 a3 3 0 0 1-6 0 c0-1 1-3 3-6z", Color(0xFF7FB3D5).copy(alpha = a))
        }
    }
}

/* ---------- Avatar ilustrado del trabajador (determinista por nombre) ---------- */

private fun hsh(s: String) = s.fold(7L) { a, c -> (a * 31 + c.code) and 0xFFFFFFFFL }

@Composable
fun AvatarTrabajador(nombre: String, tam: Dp = 48.dp, modifier: Modifier = Modifier) {
    val h = remember(nombre) { hsh(nombre.ifBlank { "?" }) }
    fun <T> pick(a: List<T>, k: Int) = a[((h / k) % a.size).toInt()]
    val piel = pick(listOf(0xFFF1C9A5, 0xFFE0AD83, 0xFFC68A5F, 0xFF9C6644, 0xFF6F4630), 1).let(::Color)
    val camisa = pick(listOf(0xFF3F3F46, 0xFF6F4E37, 0xFF52525B, 0xFFA47551, 0xFF27272A, 0xFF78716C), 5).let(::Color)
    val pelo = pick(listOf(0xFF1C1917, 0xFF3B2A20, 0xFF57534E, 0xFF6B4A33), 7).let(::Color)
    val gorro = pick(listOf(1, 2, 3, 0, 1), 11)
    val fondo = pick(listOf(0xFF3A2E25, 0xFF33291F, 0xFF2E2620, 0xFF3D3028), 13).let(::Color)
    val tinta = Color(0xFF27272A)
    Canvas(modifier.size(tam).clip(CircleShape)) {
        val k = size.minDimension / 100f
        drawCircle(fondo)
        scale(k, k, pivot = Offset.Zero) {
            relleno("M13 100 C15 77 31 69 50 69 C69 69 85 77 87 100Z", camisa)
            relleno("M43 69 L50 79 L57 69Z", piel)
            drawRoundRect(piel, Offset(44f, 56f), Size(12f, 15f), androidx.compose.ui.geometry.CornerRadius(5f))
            drawCircle(piel, 3.2f, Offset(35f, 47f)); drawCircle(piel, 3.2f, Offset(65f, 47f))
            drawOval(piel, Offset(35f, 28f), Size(30f, 34f))
            val cabello = "M35 45 C33 27 43 23 50 23 C58 23 67 27 65 45 C62 36 56 32 50 33 C44 32 38 36 35 45Z"
            when (gorro) {
                0 -> relleno(cabello, pelo)
                1 -> { // sombrero aguadeño
                    drawOval(Color(0xFFEADFCA), Offset(22f, 26.5f), Size(56f, 13f))
                    relleno("M37 33 C37 19 42 14 50 14 C58 14 63 19 63 33Z", Color(0xFFF3EADB))
                    drawRect(tinta, Offset(37f, 27f), Size(26f, 4f))
                }
                2 -> { // gorra
                    relleno(cabello, pelo)
                    relleno("M35 37 C35 23 42 19 50 19 C58 19 65 23 65 37Z", camisa)
                    relleno("M50 34 L74 37 C72 40 61 39 50 38Z", camisa.copy(alpha = .85f))
                }
                else -> { // pañoleta
                    relleno("M33 42 C33 23 42 19 50 19 C58 19 67 23 67 42 C61 33 39 33 33 42Z", Tinta.c2)
                    relleno("M64 38 l8 6 -3 2 -7-4z", Color(0xFF8A5F42))
                }
            }
            drawCircle(tinta, 1.6f, Offset(44.5f, 47f)); drawCircle(tinta, 1.6f, Offset(55.5f, 47f))
            trazo("M45.5 54 Q50 57.5 54.5 54", tinta.copy(alpha = .7f), 1.4f)
        }
    }
}
