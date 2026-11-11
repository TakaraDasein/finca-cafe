package com.efren.fincacafe.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.efren.fincacafe.data.*
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

class FincaViewModel(private val dao: FincaDao) : ViewModel() {
    val hoy: Long = LocalDate.now().toEpochDay()

    private fun <T> kotlinx.coroutines.flow.Flow<T>.state(initial: T): StateFlow<T> =
        stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initial)

    val fincas = dao.fincas().state(emptyList())
    val lotes = dao.lotes().state(emptyList())
    val trabajadores = dao.trabajadores().state(emptyList())
    val riegos = dao.riegos().state(emptyList())
    val ultimoRiego = dao.ultimoRiego().state(null)
    val kilosHoy: StateFlow<Map<Long, Double>> =
        dao.kilosPorTrabajador(hoy).map { l -> l.associate { it.trabajadorId to it.kilos } }.state(emptyMap())

    fun agregarFinca(nombre: String, municipio: String, altitud: Int?) = viewModelScope.launch {
        dao.insertFinca(Finca(nombre = nombre, municipio = municipio, altitudMsnm = altitud))
    }

    fun agregarLote(fincaId: Long, nombre: String, variedad: String, ha: Double) = viewModelScope.launch {
        dao.insertLote(Lote(fincaId = fincaId, nombre = nombre, variedad = variedad, hectareas = ha))
    }

    fun agregarTrabajador(nombre: String) = viewModelScope.launch {
        dao.insertTrabajador(Trabajador(nombre = nombre))
    }

    fun sumarKilos(trabajadorId: Long, kilos: Double) = viewModelScope.launch {
        dao.insertRecoleccion(Recoleccion(trabajadorId = trabajadorId, fechaEpochDay = hoy, kilos = kilos))
    }

    fun registrarRiego(loteId: Long, litros: Double, minutos: Int) = viewModelScope.launch {
        dao.insertRiego(Riego(loteId = loteId, fechaEpochDay = hoy, litros = litros, minutos = minutos))
    }

    companion object {
        fun factory(dao: FincaDao) = viewModelFactory { initializer { FincaViewModel(dao) } }
    }
}
