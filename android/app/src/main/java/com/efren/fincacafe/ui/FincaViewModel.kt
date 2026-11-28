package com.efren.fincacafe.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.efren.fincacafe.data.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class FincaViewModel(private val dao: FincaDao) : ViewModel() {
    val hoy: Long = LocalDate.now().toEpochDay()
    val inicioSemana: Long = LocalDate.now().with(DayOfWeek.MONDAY).toEpochDay()

    private fun <T> Flow<T>.state(initial: T): StateFlow<T> =
        stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initial)

    val fincas = dao.fincas().state(emptyList())
    val lotes = dao.lotes().state(emptyList())
    val trabajadores = dao.trabajadores().state(emptyList())
    val riegos = dao.riegos().state(emptyList())
    val ultimoRiego = dao.ultimoRiego().state(null)
    val kilosHoy: StateFlow<Map<Long, Double>> =
        dao.kilosPorTrabajador(hoy).map { l -> l.associate { it.trabajadorId to it.kilos } }.state(emptyMap())
    val tarifa = dao.tarifaVigente(hoy).state(null)
    val pagos = dao.pagos().state(emptyList())

    /** Lote activo de la jornada: lo que se recolecte se asigna a este lote. */
    val loteActivo = MutableStateFlow<Long?>(null)

    // ----- Periodo de liquidación (por defecto: semana actual) -----
    val periodo = MutableStateFlow(inicioSemana to hoy)
    val pendientesPorTrabajador: StateFlow<Map<Long, Double>> = periodo
        .flatMapLatest { (d, h) -> dao.kilosPendientes(d, h) }
        .map { l -> l.associate { it.trabajadorId to it.kilos } }.state(emptyMap())

    fun pendiente(trabajadorId: Long): Flow<Pendiente> =
        periodo.flatMapLatest { (d, h) -> dao.pendiente(trabajadorId, d, h) }

    fun agregarFinca(nombre: String, municipio: String, altitud: Int?) = viewModelScope.launch {
        dao.insertFinca(Finca(nombre = nombre, municipio = municipio, altitudMsnm = altitud))
    }

    fun agregarLote(fincaId: Long, nombre: String, variedad: String, ha: Double) = viewModelScope.launch {
        dao.insertLote(Lote(fincaId = fincaId, nombre = nombre, variedad = variedad, hectareas = ha))
    }

    fun agregarTrabajador(nombre: String, documento: String = "", telefono: String = "") = viewModelScope.launch {
        dao.insertTrabajador(Trabajador(nombre = nombre, documento = documento, telefono = telefono))
    }

    fun fijarPrecioKg(precio: Long) = viewModelScope.launch {
        dao.insertTarifa(Tarifa(desdeEpochDay = hoy, precioKg = precio))
    }

    fun sumarKilos(trabajadorId: Long, kilos: Double) = viewModelScope.launch {
        val precio = dao.precioVigente(hoy) ?: 0
        dao.insertRecoleccion(Recoleccion(
            trabajadorId = trabajadorId, loteId = loteActivo.value,
            fechaEpochDay = hoy, kilos = kilos, precioKg = precio,
        ))
    }

    fun deshacer(trabajadorId: Long) = viewModelScope.launch { dao.deshacerUltima(trabajadorId, hoy) }

    fun registrarJornal(trabajadorId: Long, labor: String, valor: Long) = viewModelScope.launch {
        dao.insertJornal(Jornal(trabajadorId = trabajadorId, loteId = loteActivo.value,
            fechaEpochDay = hoy, labor = labor, valor = valor))
    }

    fun registrarMovimiento(trabajadorId: Long, tipo: String, valor: Long, nota: String) = viewModelScope.launch {
        dao.insertMovimiento(Movimiento(trabajadorId = trabajadorId, fechaEpochDay = hoy,
            tipo = tipo, valor = valor, nota = nota))
    }

    fun liquidar(trabajadorId: Long, pend: Pendiente) = viewModelScope.launch {
        val (d, h) = periodo.value
        dao.liquidar(trabajadorId, d, h, hoy, pend)
    }

    fun registrarRiego(loteId: Long, litros: Double, minutos: Int) = viewModelScope.launch {
        dao.insertRiego(Riego(loteId = loteId, fechaEpochDay = hoy, litros = litros, minutos = minutos))
    }

    companion object {
        fun factory(dao: FincaDao) = viewModelFactory { initializer { FincaViewModel(dao) } }
    }
}
