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

/* ---------- Ilustraciones por etapa del beneficio ---------- */

private val Agua = Color(0xFF7FB3D5)
private val Cereza = Color(0xFFB5483B)
private val Fuego = Color(0xFFE8915A)
private val Llama = Color(0xFFF2C46D)
private val Metal = Color(0xFF8C8178)

/** Revalse: tanque con agua; los granos buenos se hunden y los vanos flotan y se retiran. */
@Composable
fun IluRevalse(tam: Dp = 64.dp, modifier: Modifier = Modifier) = Lienzo(tam, modifier) { t ->
    drawRect(Agua.copy(alpha = .28f), Offset(10f, 22f), Size(44f, 34f))
    val ola = 1.2f * sin(t * 12f * 2f)
    trazo("M10 ${22 + ola} Q21 ${19 - ola} 32 ${22 + ola} T54 ${22 + ola}", Agua, 2f)
    for (i in 0 until 4) {                                   // vanos flotando (claros, se mecen)
        val x = 16f + i * 9f + 2f * sin((t * 12f + i) * 1.6f)
        drawCircle(Color(0xFFD9B26A), 3f, Offset(x, 22f + ola * .6f - 1f))
    }
    for (i in 0 until 4) {                                   // buenos que se hunden
        val f = ciclo(t, 2.2f, -i * .55f)
        drawCircle(Cereza.copy(alpha = if (f > .85f) (1 - f) / .15f else 1f), 3.2f, Offset(18f + i * 9f, 26f + 24f * f))
    }
    for (i in 0 until 6) drawCircle(Cereza.copy(alpha = .8f), 3f, Offset(15f + i * 7f, 52f))  // fondo
    trazo("M8 16 V58 H56 V16", Tinta.linea, 2.4f)
    // malla que retira los vanos
    rotate(-12f * onda(t, 3f), pivot = Offset(54f, 8f)) {
        trazo("M54 8 L40 18", Tinta.linea2, 2f)
        trazo("M36 15 Q40 22 46 19", Tinta.linea2, 2f)
    }
}

/** Despulpadora: cerezas que caen a la tolva, tambor girando y pulpa saliendo. */
@Composable
fun IluDespulpado(tam: Dp = 64.dp, modifier: Modifier = Modifier) = Lienzo(tam, modifier) { t ->
    trazo("M14 8 L50 8 L40 24 L24 24 Z", Tinta.linea, 2.2f)                 // tolva
    for (i in 0 until 3) {                                                    // cerezas cayendo
        val f = ciclo(t, 1.8f, -i * .6f)
        drawCircle(Cereza.copy(alpha = 1f - f * .6f), 3.2f, Offset(26f + i * 6f, 2f + 22f * f))
    }
    val c = Offset(32f, 36f)
    drawCircle(Metal, 11f, c)
    rotate(360f * ciclo(t, 1.5f), pivot = c) {                                // tambor
        for (k in 0 until 6) rotate(k * 60f, pivot = c) { drawLine(Tinta.linea, c, Offset(32f, 27f), 2f, StrokeCap.Round) }
    }
    drawCircle(Tinta.linea, 11f, c, style = Stroke(2.2f))
    trazo("M6 58 H58", Tinta.linea2, 2f)
    for (i in 0 until 3) {                                                    // granos y pulpa saliendo
        val f = ciclo(t, 1.4f, -i * .45f)
        drawOval(Tinta.c1, Offset(42f + 12f * f, 44f + 10f * f), Size(4.4f, 3.2f))
        drawCircle(Cereza.copy(alpha = .7f), 2.2f, Offset(22f - 12f * f, 46f + 9f * f))
    }
}

/** Fermentación: tanque con burbujas que suben. */
@Composable
fun IluFermentacion(tam: Dp = 64.dp, modifier: Modifier = Modifier) = Lienzo(tam, modifier) { t ->
    drawRect(Tinta.c3.copy(alpha = .55f), Offset(14f, 24f), Size(36f, 30f))
    val ola = 1.2f * sin(t * 12f * 2.5f)
    trazo("M14 ${24 + ola} Q23 ${21 - ola} 32 ${24 + ola} T50 ${24 + ola}", Tinta.c1, 2f)
    for (i in 0 until 9) drawOval(Tinta.c1.copy(alpha = .7f), Offset(17f + (i % 5) * 7f, 44f + (i / 5) * 5f), Size(4.4f, 3.2f))
    for (i in 0 until 5) {
        val f = ciclo(t, 2.4f, -i * .5f)
        val x = 18f + i * 7f + sin((t * 12f + i) * 3f) * 1.2f
        drawCircle(Color.White.copy(alpha = .55f * (1 - f)), 1.4f + 1.4f * f, Offset(x, 50f - 26f * f))
    }
    trazo("M12 20 V56 H52 V20", Tinta.linea, 2.4f)
    trazo("M30 12 q2 -3 0 -6 M36 14 q2 -3 0 -6", Tinta.linea2.copy(alpha = .4f + .5f * onda(t, 2f)), 1.6f)
}

/** Lavado: canal con agua corriendo y granos limpios. */
@Composable
fun IluLavado(tam: Dp = 64.dp, modifier: Modifier = Modifier) = Lienzo(tam, modifier) { t ->
    val dx = -12f * ciclo(t, 1.5f)
    drawRect(Agua.copy(alpha = .25f), Offset(4f, 30f), Size(56f, 18f))
    for (fila in 0..2) translate(dx + fila * 4f, 0f) {
        trazo("M-8 ${34 + fila * 5} q3 -2 6 0 t6 0 t6 0 t6 0 t6 0 t6 0 t6 0 t6 0 t6 0 t6 0 t6 0 t6 0", Agua.copy(alpha = .8f), 1.6f)
    }
    for (i in 0 until 5) {
        val x = (8f + i * 12f + 50f * ciclo(t, 4f)) % 56f + 4f
        drawOval(Tinta.c1, Offset(x, 38f + (i % 2) * 4f), Size(4.4f, 3.2f))
    }
    trazo("M4 26 V50 H60 V26", Tinta.linea, 2.4f)
    // chorro desde la manguera
    trazo("M10 8 H22 Q28 8 28 14", Tinta.linea2, 3f)
    for (i in 0 until 3) {
        val f = ciclo(t, .9f, -i * .3f)
        drawCircle(Agua.copy(alpha = 1f - f), 1.8f, Offset(28f, 16f + 14f * f))
    }
}

/** Secado: el patio con sol (misma ilustración de Beneficio). */
@Composable
fun IluSecado(tam: Dp = 64.dp, modifier: Modifier = Modifier) = IluBeneficio(tam, modifier)

/** Trilla: el pergamino entra a la trilladora y sale grano verde; la cascarilla vuela. */
@Composable
fun IluTrilla(tam: Dp = 64.dp, modifier: Modifier = Modifier) = Lienzo(tam, modifier) { t ->
    val vib = sin(t * 12f * 20f) * .5f
    translate(vib, 0f) {
        drawRoundRect(Metal, Offset(16f, 22f), Size(30f, 22f), androidx.compose.ui.geometry.CornerRadius(4f))
        drawRoundRect(Tinta.linea, Offset(16f, 22f), Size(30f, 22f), androidx.compose.ui.geometry.CornerRadius(4f), style = Stroke(2f))
        trazo("M20 22 L16 8 H40 L36 22", Tinta.linea, 2f)
        drawCircle(Tinta.linea2, 4f, Offset(31f, 33f), style = Stroke(1.8f))
    }
    for (i in 0 until 3) {                                                   // pergamino entra
        val f = ciclo(t, 1.6f, -i * .5f)
        drawOval(Color(0xFFE6D3B3).copy(alpha = 1f - f * .5f), Offset(24f + i * 4f, 2f + 18f * f), Size(4.6f, 3.4f))
    }
    for (i in 0 until 3) {                                                   // sale grano verde
        val f = ciclo(t, 1.4f, -i * .45f)
        drawOval(Color(0xFF9DB58A), Offset(46f + 10f * f, 40f + 14f * f), Size(4.4f, 3.2f))
    }
    for (i in 0 until 4) {                                                   // cascarilla al viento
        val f = ciclo(t, 2.2f, -i * .55f)
        val x = 16f - 14f * f; val y = 30f - 18f * f + sin((t * 12f + i) * 4f) * 2f
        drawLine(Color(0xFFE6D3B3).copy(alpha = 1f - f), Offset(x, y), Offset(x + 2.5f, y - 1f), 1.4f, StrokeCap.Round)
    }
    trazo("M6 58 H58", Tinta.linea2, 2f)
}

/** Tostión: tambor girando sobre la llama, con humo. */
@Composable
fun IluTostion(tam: Dp = 64.dp, modifier: Modifier = Modifier) = Lienzo(tam, modifier) { t ->
    val c = Offset(32f, 30f)
    drawCircle(Metal, 14f, c)
    rotate(360f * ciclo(t, 2f), pivot = c) {
        for (i in 0 until 7) {
            val a = i * 51f * (PI / 180).toFloat()
            drawOval(Color(0xFF5A3A22), Offset(c.x + kotlin.math.cos(a) * 8f - 2.2f, c.y + sin(a) * 8f - 1.6f), Size(4.4f, 3.2f))
        }
        drawLine(Tinta.linea2, Offset(c.x - 12f, c.y), Offset(c.x + 12f, c.y), 1.4f)
    }
    drawCircle(Tinta.linea, 14f, c, style = Stroke(2.2f))
    for (i in 0 until 3) {                                                   // llamas
        val h = 6f + 4f * onda(t, .5f, -i * .17f)
        val x = 24f + i * 8f
        relleno("M${x - 3} 56 Q$x ${56 - h * 2} ${x + 3} 56 Z", Fuego)
        relleno("M${x - 1.5f} 56 Q$x ${56 - h} ${x + 1.5f} 56 Z", Llama)
    }
    for (i in 0 until 3) {                                                   // humo
        val f = ciclo(t, 2.6f, -i * .85f)
        drawCircle(Tinta.linea2.copy(alpha = .5f * (1 - f)), 2f + 3f * f, Offset(44f + 6f * f, 14f - 12f * f))
    }
}

/** Empaque: granos tostados que caen al costal. */
@Composable
fun IluEmpaque(tam: Dp = 64.dp, modifier: Modifier = Modifier) = Lienzo(tam, modifier) { t ->
    relleno("M16 26 Q14 58 20 58 H44 Q50 58 48 26 Z", Color(0xFFCDB898))
    trazo("M16 26 Q14 58 20 58 H44 Q50 58 48 26", Color(0xFF8A7458), 2f)
    trazo("M14 26 H50", Color(0xFF8A7458), 2.6f)
    trazo("M24 40 H40 M24 46 H36", Color(0xFF8A7458), 1.6f)
    for (i in 0 until 4) {
        val f = ciclo(t, 1.2f, -i * .3f)
        drawOval(Color(0xFF5A3A22).copy(alpha = if (f > .85f) (1 - f) / .15f else 1f),
            Offset(28f + (i % 2) * 5f, 2f + 26f * f), Size(4.4f, 3.2f))
    }
    val brillo = onda(t, 3f)
    drawCircle(Color.White.copy(alpha = .15f * brillo), 4f, Offset(42f, 36f))
}

/** Ilustración según el nombre de la etapa (enum Etapa.name). */
@Composable
fun IluEtapa(etapa: String?, tam: Dp = 64.dp, modifier: Modifier = Modifier) = when (etapa) {
    "REVALSE" -> IluRevalse(tam, modifier)
    "DESPULPADO" -> IluDespulpado(tam, modifier)
    "FERMENTACION" -> IluFermentacion(tam, modifier)
    "LAVADO" -> IluLavado(tam, modifier)
    "SECADO" -> IluSecado(tam, modifier)
    "TRILLA" -> IluTrilla(tam, modifier)
    "TOSTION" -> IluTostion(tam, modifier)
    else -> IluEmpaque(tam, modifier)
}

/**
 * Portada "Pedacito de Cielo": cielo con estrellas, sol que asoma, nubes que pasan,
 * montañas, surcos de café con granos rojos y la casa de la finca con humo. Lienzo 160×100.
 */
@Composable
fun IluPedacitoCielo(modifier: Modifier = Modifier, cubrir: Boolean = false, departamento: String? = LocalDepartamento.current) {
    val paisaje = Departamentos.de(departamento)?.paisaje ?: emptySet()
    val inf = rememberInfiniteTransition(label = "cielo")
    val t by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(12_000, easing = LinearEasing)), label = "t")
    Canvas(modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(24.dp))) {
        val k = if (cubrir) maxOf(size.width / 160f, size.height / 100f) else minOf(size.width / 160f, size.height / 100f)
        translate((size.width - 160f * k) / 2f, if (cubrir) size.height - 100f * k else (size.height - 100f * k) / 2f) {
            scale(k, k, pivot = Offset.Zero) {
                // Estrellas que titilan
                listOf(14f to 10f, 34f to 20f, 58f to 8f, 96f to 14f, 122f to 6f, 146f to 18f, 78f to 24f).forEachIndexed { i, (x, y) ->
                    drawCircle(Tinta.linea.copy(alpha = .25f + .6f * onda(t, 2.5f, i * .7f)), 1.1f, Offset(x, y))
                }
                // Sol
                val sy = 40f - 3f * onda(t, 6f)
                rotate(360f * ciclo(t, 24f), pivot = Offset(118f, sy)) {
                    for (a in 0 until 12) rotate(a * 30f, pivot = Offset(118f, sy)) {
                        drawLine(Tinta.c1.copy(alpha = .7f), Offset(118f, sy - 14f), Offset(118f, sy - 18f), 1.6f, StrokeCap.Round)
                    }
                }
                drawCircle(Color(0xFFE8C07A), 10f, Offset(118f, sy))
                // Nubes que pasan
                listOf(0f to 30f, 6f to 18f).forEachIndexed { i, (d, y) ->
                    val x = -30f + 220f * ciclo(t, 12f, d)
                    translate(x, y) {
                        trazo("M0 6 C0 2 4 0 7 2 C9 -2 15 -2 17 2 C21 1 24 4 22 7 Z", Tinta.linea.copy(alpha = .55f), 1.6f)
                    }
                }
                // Montañas lejanas y cercanas
                if (Paisaje.LLANO in paisaje) {
                    relleno("M0 66 L160 64 L160 100 L0 100 Z", Color(0xFF2E2620))
                    trazo("M0 66 L160 64", Tinta.linea2, 1.6f)
                } else if (Paisaje.VOLCAN in paisaje) {
                    relleno("M0 62 L26 44 L44 52 L62 32 L78 32 L98 50 L116 42 L160 60 L160 100 L0 100 Z", Color(0xFF2E2620))
                    trazo("M0 62 L26 44 L44 52 L62 32 L78 32 L98 50 L116 42 L160 60", Tinta.linea2, 1.6f)
                    for (i in 0 until 3) {   // fumarola
                        val f = ciclo(t, 4f, -i * 1.3f)
                        drawCircle(Tinta.linea2.copy(alpha = .45f * (1 - f)), 2f + 4f * f, Offset(70f + 6f * f, 30f - 14f * f))
                    }
                } else if (Paisaje.CANON in paisaje) {
                    relleno("M0 56 L30 40 L58 48 L70 66 L80 66 L92 46 L122 38 L160 54 L160 100 L0 100 Z", Color(0xFF3A2A20))
                    trazo("M0 56 L30 40 L58 48 L70 66 M80 66 L92 46 L122 38 L160 54", Tinta.c2, 1.6f)
                    trazo("M40 52 L60 56 M98 52 L118 48 M20 50 L44 50", Tinta.c3, 1.2f) // estratos
                } else {
                    relleno("M0 62 L26 40 L44 52 L70 30 L96 50 L116 42 L160 60 L160 100 L0 100 Z", Color(0xFF2E2620))
                    trazo("M0 62 L26 40 L44 52 L70 30 L96 50 L116 42 L160 60", Tinta.linea2, 1.6f)
                    if (Paisaje.NEVADO in paisaje) {
                        relleno("M60 38.5 L70 30 L80 38 L76 37 L72 40 L68 37 L64 40 Z", Color(0xFFF2ECE4))
                        relleno("M20 45 L26 40 L32 44.5 L28 44 L24 46 Z", Color(0xFFF2ECE4))
                    } else trazo("M64 35 L70 30 L76 35", Tinta.linea, 1.6f)
                }
                if (Paisaje.MAR in paisaje) {
                    relleno("M96 64 C110 58 140 56 160 56 V100 H96 Z", Color(0xFF1F3A4A))
                    for (i in 0 until 3) {
                        val dx = 6f * onda(t, 4f, i * 1.2f)
                        trazo("M${108 + dx + i * 14} ${64 + i * 3} q3 -2 6 0 q3 2 6 0", Color(0xFF7FB8D6), 1.2f)
                    }
                }
                relleno("M0 76 C30 60 60 62 84 72 C108 62 136 62 160 72 L160 100 L0 100 Z", Color(0xFF241D18))
                trazo("M0 76 C30 60 60 62 84 72 C108 62 136 62 160 72", Tinta.linea, 2f)
                // Elementos propios del departamento
                if (Paisaje.RIO in paisaje) {
                    val dash = PathEffect.dashPathEffect(floatArrayOf(5f, 4f), -18f * ciclo(t, 3f))
                    trazo("M150 66 C130 70 120 66 104 72 C92 76 96 82 84 84", Color(0xFF5E9EC2), 2.4f)
                    trazo("M150 66 C130 70 120 66 104 72 C92 76 96 82 84 84", Color(0xFFB8DDF0), 1f, dash)
                }
                if (Paisaje.PALMA_CERA in paisaje) listOf(138f to 70f, 150f to 66f, 22f to 72f).forEachIndexed { i, (x, y) ->
                    drawLine(Tinta.linea, Offset(x, y), Offset(x, y - 34f), 1.4f, StrokeCap.Round)
                    rotate(6f * (onda(t, 5f, i.toFloat()) - .5f), pivot = Offset(x, y - 34f)) {
                        trazo("M$x ${y - 34} q-6 -2 -9 3 M$x ${y - 34} q6 -2 9 3 M$x ${y - 34} q-3 -5 -8 -6 M$x ${y - 34} q3 -5 8 -6", Tinta.hoja, 1.4f)
                    }
                }
                if (Paisaje.GUADUA in paisaje) for (i in 0 until 4) {
                    val x = 4f + i * 4f
                    rotate(2f * (onda(t, 4f, i * .5f) - .5f) + (i - 1.5f) * 3f, pivot = Offset(x, 82f)) {
                        trazo("M$x 82 V${50 + i * 3} M${x - 1} 72 h2 M${x - 1} 64 h2", Color(0xFF9DB86B), 1.4f)
                        trazo("M$x ${52 + i * 3} q-5 2 -7 6 M$x ${58 + i * 3} q5 1 7 5", Tinta.hoja, 1f)
                    }
                }
                if (Paisaje.FRAILEJON in paisaje) listOf(120f to 76f, 132f to 74f, 144f to 77f, 154f to 75f).forEach { (x, y) ->
                    drawLine(Tinta.c2, Offset(x, y), Offset(x, y - 7f), 2f, StrokeCap.Round)
                    drawCircle(Color(0xFFB9C4A0), 3.2f, Offset(x, y - 8f))
                    drawCircle(Color(0xFFE8D36A), 1f, Offset(x, y - 11f))
                }
                if (Paisaje.DESIERTO in paisaje) listOf(130f to 76f, 146f to 74f).forEach { (x, y) ->
                    trazo("M$x $y V${y - 12} M$x ${y - 6} h-4 v-4 M$x ${y - 8} h4 v-4", Color(0xFF9DB86B), 2f)
                }
                if (Paisaje.LLANO in paisaje) listOf(120f to 66f, 136f to 65f, 30f to 67f).forEachIndexed { i, (x, y) ->
                    drawLine(Tinta.linea2, Offset(x, y), Offset(x + 1f, y - 20f), 1.4f, StrokeCap.Round)
                    rotate(5f * (onda(t, 4f, i.toFloat()) - .5f), pivot = Offset(x + 1f, y - 20f)) {
                        trazo("M${x + 1} ${y - 20} q-6 0 -8 5 M${x + 1} ${y - 20} q6 0 8 5 M${x + 1} ${y - 20} q0 -5 -6 -7 M${x + 1} ${y - 20} q0 -5 6 -7", Tinta.hoja, 1.2f)
                    }
                }
                if (Paisaje.SELVA in paisaje) listOf(116f to 72f, 130f to 70f, 146f to 72f, 156f to 70f).forEachIndexed { i, (x, y) ->
                    drawLine(Tinta.c2, Offset(x, y), Offset(x, y - 14f), 2f)
                    val r = 7f + 1.2f * onda(t, 5f, i * .8f)
                    drawCircle(Color(0xFF4E7A45), r, Offset(x, y - 18f)); drawCircle(Tinta.hoja.copy(alpha = .8f), r * .6f, Offset(x - 2f, y - 20f))
                }
                if (Paisaje.SILLETA in paisaje) translate(124f, 70f) {
                    relleno("M0 0 H20 V4 H0 Z", Tinta.c2)
                    listOf(Color(0xFFE57373), Color(0xFFFFD54F), Color(0xFFBA68C8), Color(0xFFFFFFFF), Color(0xFFFF8A65))
                        .forEachIndexed { i, c -> drawCircle(c, 2.6f + .4f * onda(t, 3f, i * .5f), Offset(2f + i * 4f, -2f - (i % 2) * 2f)) }
                }
                // Surcos de café con matas y granos
                val dash = PathEffect.dashPathEffect(floatArrayOf(3f, 4f), -14f * ciclo(t, 4f))
                trazo("M4 86 C34 72 62 74 86 82", Tinta.hoja, 2f, dash)
                trazo("M8 96 C40 82 70 84 100 94", Tinta.hoja, 2f, dash)
                trazo("M92 84 C114 76 136 76 156 82", Tinta.hoja, 2f, dash)
                listOf(16f to 82f, 36f to 77f, 56f to 77f, 28f to 90f, 52f to 87f, 76f to 88f, 106f to 80f, 128f to 78f, 148f to 80f)
                    .forEachIndexed { i, (x, y) ->
                        relleno("M${x} ${y} c-3 0-5-3-5-6 c3 0 5 2 5 6z", Tinta.hoja.copy(alpha = .85f))
                        relleno("M${x} ${y} c3 0 5-3 5-6 c-3 0-5 2-5 6z", Tinta.hoja)
                        drawCircle(Color(0xFFC0392B).copy(alpha = .6f + .4f * onda(t, 3f, i * .4f)), 1.3f, Offset(x + 1.5f, y - 1f))
                    }
                // Casa de la finca
                translate(66f, 56f) {
                    relleno("M0 10 L10 2 L20 10 Z", Tinta.c3)
                    trazo("M0 10 L10 2 L20 10", Tinta.c1, 1.6f)
                    relleno("M3 10 H17 V20 H3 Z", Color(0xFF3A2E25))
                    trazo("M3 10 V20 H17 V10", Tinta.linea, 1.4f)
                    relleno("M8 14 H12 V20 H8 Z", Tinta.c1)
                    // Humo de la chimenea
                    trazo("M15 5 V1", Tinta.linea2, 1.4f)
                    for (i in 0 until 3) {
                        val f = ciclo(t, 3f, -i * 1f)
                        drawCircle(Tinta.linea2.copy(alpha = .5f * (1 - f)), 1.2f + 2f * f, Offset(15f + 4f * f, -1f - 10f * f))
                    }
                }
            }
        }
    }
}
