package com.efren.fincacafe.lunar

import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.math.cos
import kotlin.math.floor

enum class ActividadRadicular { BAJA, MEDIA, ALTA }

enum class FaseLunar(
    val nombre: String,
    val raiz: ActividadRadicular,
    val descripcion: String,
    val labores: List<String>,
) {
    NUEVA("Luna nueva", ActividadRadicular.MEDIA,
        "Savia concentrada en la raíz. Reposo de la planta.",
        listOf("Preparar suelo y hoyos", "Control de arvenses", "Abonos orgánicos")),
    CRECIENTE("Creciente", ActividadRadicular.BAJA,
        "La savia asciende hacia tallos y hojas: impulso foliar.",
        listOf("Siembra de germinador/almácigo", "Injertos", "Fertilización foliar")),
    CUARTO_CRECIENTE("Cuarto creciente", ActividadRadicular.BAJA,
        "Máximo crecimiento aéreo.",
        listOf("Fertilización foliar", "Evitar trasplantes")),
    GIBOSA_CRECIENTE("Gibosa creciente", ActividadRadicular.BAJA,
        "Savia en hojas y frutos.",
        listOf("Preparar cosecha", "Evitar podas")),
    LLENA("Luna llena", ActividadRadicular.MEDIA,
        "Máxima savia en follaje y frutos.",
        listOf("Cosecha de cereza madura", "No podar ni zoquear")),
    GIBOSA_MENGUANTE("Gibosa menguante", ActividadRadicular.ALTA,
        "La savia desciende hacia las raíces: fase de enraizamiento.",
        listOf("Trasplante de chapolas", "Siembra definitiva", "Fertilización edáfica")),
    CUARTO_MENGUANTE("Cuarto menguante", ActividadRadicular.ALTA,
        "Máxima actividad radicular.",
        listOf("Siembra definitiva", "Podas y zocas", "Cosecha de semilla")),
    BALSAMICA("Menguante balsámica", ActividadRadicular.MEDIA,
        "Cierre de ciclo, baja savia aérea.",
        listOf("Control de broca y plagas", "Corte de guadua/madera")),
}

data class LunaInfo(
    val fecha: LocalDate,
    val edadDias: Double,      // 0..29.53 desde luna nueva
    val iluminacion: Float,    // 0..1
    val creciente: Boolean,
    val fase: FaseLunar,
)

/** Cálculo astronómico offline basado en el mes sinódico medio. Precisión ≈ ±0.5 días. */
object LunarCalendar {
    const val MES_SINODICO = 29.530588853
    private const val LUNA_NUEVA_REF_MS = 947_182_440_000L // 2000-01-06 18:14 UTC

    fun info(fecha: LocalDate): LunaInfo {
        val ms = fecha.atTime(12, 0).toInstant(ZoneOffset.UTC).toEpochMilli()
        val dias = (ms - LUNA_NUEVA_REF_MS) / 86_400_000.0
        val edad = ((dias % MES_SINODICO) + MES_SINODICO) % MES_SINODICO
        val ilum = ((1 - cos(2 * Math.PI * edad / MES_SINODICO)) / 2).toFloat()
        val idx = floor(edad / MES_SINODICO * 8 + 0.5).toInt() % 8
        return LunaInfo(fecha, edad, ilum, edad < MES_SINODICO / 2, FaseLunar.entries[idx])
    }
}
