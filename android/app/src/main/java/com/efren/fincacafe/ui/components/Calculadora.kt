package com.efren.fincacafe.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Evalúa expresiones con + − × ÷ respetando precedencia. Devuelve null si es inválida. */
fun evaluar(expr: String): Double? {
    val s = expr.replace('×', '*').replace('÷', '/').replace('−', '-').replace(',', '.').trim()
    if (s.isEmpty()) return null
    var i = 0
    fun numero(): Double? {
        val ini = i
        if (i < s.length && s[i] == '-') i++
        while (i < s.length && (s[i].isDigit() || s[i] == '.')) i++
        return s.substring(ini, i).toDoubleOrNull()
    }
    fun termino(): Double? {
        var v = numero() ?: return null
        while (i < s.length && (s[i] == '*' || s[i] == '/')) {
            val op = s[i++]; val b = numero() ?: return null
            v = if (op == '*') v * b else { if (b == 0.0) return null; v / b }
        }
        return v
    }
    var v = termino() ?: return null
    while (i < s.length && (s[i] == '+' || s[i] == '-')) {
        val op = s[i++]; val b = termino() ?: return null
        v = if (op == '+') v + b else v - b
    }
    return if (i == s.length) v else null
}

fun pesos(v: Long): String = "$" + "%,d".format(v).replace(',', '.')
fun pesos(v: Double): String = pesos(Math.round(v))

/** Teclado de calculadora. [onUsar] recibe el resultado (si hay botón "Usar"). */
@Composable
fun Calculadora(
    modifier: Modifier = Modifier,
    inicial: String = "",
    unidad: String = "",
    textoUsar: String? = null,
    maximo: Double = Double.MAX_VALUE,
    onUsar: (Double) -> Unit = {},
) {
    var expr by remember { mutableStateOf(inicial) }
    val res = evaluar(expr)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(expr.ifEmpty { "0" }, Modifier.fillMaxWidth(), textAlign = TextAlign.End,
            style = MaterialTheme.typography.titleMedium, maxLines = 2)
        Text(
            (res?.let { if (unidad == "$") pesos(it) else "%.2f".format(it).trimEnd('0').trimEnd('.') + " $unidad" } ?: "—"),
            Modifier.fillMaxWidth(), textAlign = TextAlign.End, fontSize = 28.sp, fontWeight = FontWeight.Bold,
        )
        val excede = res != null && res > maximo
        if (excede) Text("Parece un error: máximo ${"%.0f".format(maximo)} $unidad", Modifier.fillMaxWidth(),
            textAlign = TextAlign.End, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        val filas = listOf(
            listOf("7", "8", "9", "÷"),
            listOf("4", "5", "6", "×"),
            listOf("1", "2", "3", "−"),
            listOf(".", "0", "⌫", "+"),
        )
        filas.forEach { fila ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                fila.forEach { k ->
                    val op = k in listOf("÷", "×", "−", "+")
                    val btn: @Composable RowScope.() -> Unit = { Text(k, fontSize = 20.sp) }
                    val mod = Modifier.weight(1f).height(52.dp)
                    val click = {
                        expr = when (k) {
                            "⌫" -> expr.dropLast(1)
                            else -> if (op && expr.isNotEmpty() && expr.last() in "÷×−+") expr.dropLast(1) + k else expr + k
                        }
                    }
                    if (op) FilledTonalButton(click, mod, content = btn) else OutlinedButton(click, mod, content = btn)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TextButton({ expr = "" }, Modifier.weight(1f)) { Text("Borrar") }
            TextButton({ res?.let { expr = "%.2f".format(it).replace(',', '.').trimEnd('0').trimEnd('.') } },
                Modifier.weight(1f)) { Text("=") }
            if (textoUsar != null)
                Button({ res?.let(onUsar) }, Modifier.weight(1.4f), enabled = res != null && res > 0 && !excede) { Text(textoUsar) }
        }
    }
}
