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
    /** Día al que se cargan los kilos en Cosecha (permite corregir días anteriores). */
    val fecha = MutableStateFlow(hoy)
    val kilosHoy: StateFlow<Map<Long, Double>> =
        fecha.flatMapLatest { dao.kilosPorTrabajador(it) }.map { l -> l.associate { it.trabajadorId to it.kilos } }.state(emptyMap())
    val valorDia: StateFlow<Map<Long, Long>> =
        fecha.flatMapLatest { dao.kgValorDia(it) }.map { l -> l.associate { it.trabajadorId to it.valor } }.state(emptyMap())
    val tarifa = dao.tarifaVigente(hoy).state(null)
    val pagos = dao.pagos().state(emptyList())

    /** Acción rápida desde la Mesa: abrir directamente el formulario de nueva tanda. */
    val abrirNuevaTanda = MutableStateFlow(false)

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

    /** Finca principal (la primera creada): da nombre e ilustración a la portada. */
    val finca: StateFlow<Finca?> = dao.fincas().map { l -> l.minByOrNull { it.id } }.state(null)
    /** null mientras carga; true si no hay ninguna finca (primer uso). */
    val sinFinca: StateFlow<Boolean?> = dao.fincas().map { it.isEmpty() }.state(null)

    /** Primeros registros del asistente, en orden. */
    fun configurarInicio(
        finca: Finca, lote: String, variedad: String, haLote: Double,
        precioKg: Long?, recolectores: List<String>,
    ) = viewModelScope.launch {
        val fid = if (finca.id == 0L) dao.insertFinca(finca) else { dao.updateFinca(finca); finca.id }
        if (lote.isNotBlank()) dao.insertLote(Lote(fincaId = fid, nombre = lote.trim(), variedad = variedad, hectareas = haLote))
        precioKg?.takeIf { it > 0 }?.let { dao.insertTarifa(Tarifa(desdeEpochDay = hoy, precioKg = it)); dao.completarSinPrecio(it) }
        recolectores.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
            .forEach { dao.insertTrabajador(Trabajador(nombre = it)) }
    }

    fun actualizarFinca(f: Finca) = viewModelScope.launch { dao.updateFinca(f) }

    fun agregarLote(fincaId: Long, nombre: String, variedad: String, ha: Double) = viewModelScope.launch {
        dao.insertLote(Lote(fincaId = fincaId, nombre = nombre, variedad = variedad, hectareas = ha))
    }

    fun agregarTrabajador(nombre: String, documento: String = "", telefono: String = "") = viewModelScope.launch {
        dao.insertTrabajador(Trabajador(nombre = nombre, documento = documento, telefono = telefono))
    }

    fun fijarPrecioKg(precio: Long) = viewModelScope.launch {
        dao.insertTarifa(Tarifa(desdeEpochDay = hoy, precioKg = precio))
        dao.completarSinPrecio(precio)
    }

    fun sumarKilos(trabajadorId: Long, kilos: Double) = viewModelScope.launch {
        val dia = fecha.value
        val precio = dao.trabajador(trabajadorId)?.precioKg ?: dao.precioVigente(dia) ?: 0
        dao.insertRecoleccion(Recoleccion(
            trabajadorId = trabajadorId, loteId = loteActivo.value,
            fechaEpochDay = dia, kilos = kilos, precioKg = precio,
        ))
    }

    fun deshacer(trabajadorId: Long) = viewModelScope.launch { dao.deshacerUltima(trabajadorId, fecha.value) }

    fun precioTrabajador(t: Trabajador, precio: Long?) = viewModelScope.launch {
        dao.updateTrabajador(t.copy(precioKg = precio))
    }

    // ----- Detalle / corrección -----
    fun registrosKg(t: Long, pago: Long? = null) =
        periodo.flatMapLatest { (d, h) -> dao.registrosKg(t, d, h, pago) }
    fun registrosValor(t: Long, pago: Long? = null) =
        periodo.flatMapLatest { (d, h) -> dao.registrosValor(t, d, h, pago) }
    fun corregirKilos(id: Long, kg: Double) = viewModelScope.launch { dao.corregirKilos(id, kg) }
    fun borrarKg(id: Long) = viewModelScope.launch { dao.borrarRecoleccion(id) }
    fun borrarValor(r: RegistroValor) = viewModelScope.launch {
        if (r.esMovimiento) dao.borrarMovimiento(r.id) else dao.borrarJornal(r.id)
    }
    fun anularPago(id: Long) = viewModelScope.launch { dao.anularPago(id) }

    // ----- Lotes -----
    fun resumenLotes(d: Long, h: Long) = dao.resumenLotes(d, h)
    fun kilosLotePorTrabajador(l: Long, d: Long, h: Long) = dao.kilosLotePorTrabajador(l, d, h)
    fun kilosLotePorDia(l: Long, d: Long, h: Long) = dao.kilosLotePorDia(l, d, h)
    fun kilosTrabajadorPorDia(t: Long, d: Long, h: Long) = dao.kilosTrabajadorPorDia(t, d, h)
    fun acumuladoTrabajador(t: Long, d: Long, h: Long) = dao.acumuladoTrabajador(t, d, h)

    /** Para exportar: registros que cubrió un pago. */
    suspend fun detallePago(p: PagoConNombre): Pair<List<RegistroKg>, List<RegistroValor>> =
        dao.registrosKg(p.pago.trabajadorId, 0, 0, p.pago.id).first() to
            dao.registrosValor(p.pago.trabajadorId, 0, 0, p.pago.id).first()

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

    // ----- Beneficio -----
    fun tandas(lote: Long? = null) = dao.tandas(lote)
    fun tanda(id: Long) = dao.tanda(id)
    fun renombrarTanda(t: com.efren.fincacafe.data.Tanda, nombre: String) = viewModelScope.launch {
        if (nombre.isNotBlank()) dao.updateTanda(t.copy(codigo = nombre.trim()))
    }
    fun etapas(id: Long) = dao.etapas(id)
    fun mediciones(id: Long) = dao.mediciones(id)
    fun kgSinTanda(lote: Long, d: Long, h: Long) = dao.kgSinTanda(lote, d, h)

    fun crearTanda(lote: Lote, kgCereza: Double, metodo: Metodo, desde: Long, hasta: Long, vincular: Boolean, nombre: String = "") =
        viewModelScope.launch {
            val n = dao.contarTandas(lote.id) + 1
            val iniciales = lote.nombre.split(" ").filter { it.isNotBlank() }.joinToString("") { it.take(1).uppercase() }
            val codigo = nombre.trim().ifBlank { "$iniciales-${LocalDate.ofEpochDay(hasta)}-$n" }
            dao.crearTanda(Tanda(loteId = lote.id, codigo = codigo, inicioMillis = System.currentTimeMillis(),
                kgCereza = kgCereza, metodo = metodo.name), desde, hasta, vincular)
        }

    fun avanzar(t: Tanda, actual: EtapaTanda, kgSalida: Double?, siguiente: Etapa?) = viewModelScope.launch {
        dao.avanzar(t, actual, kgSalida, siguiente, System.currentTimeMillis())
    }

    fun avanzarId(tandaId: Long, etapaId: Long, kgSalida: Double?, siguiente: Etapa?) = viewModelScope.launch {
        dao.avanzarId(tandaId, etapaId, kgSalida, siguiente, System.currentTimeMillis())
    }

    fun medir(etapaId: Long, humedad: Double?, temperatura: Double?) = viewModelScope.launch {
        dao.insertMedicion(Medicion(etapaId = etapaId, millis = System.currentTimeMillis(), humedad = humedad, temperatura = temperatura))
    }

    fun notaTanda(t: Tanda, nota: String) = viewModelScope.launch { dao.updateTanda(t.copy(notas = nota)) }
    fun borrarTanda(id: Long) = viewModelScope.launch { dao.borrarTanda(id) }

    fun registrarRiego(loteId: Long, litros: Double, minutos: Int) = viewModelScope.launch {
        dao.insertRiego(Riego(loteId = loteId, fechaEpochDay = hoy, litros = litros, minutos = minutos))
    }

    companion object {
        fun factory(dao: FincaDao) = viewModelFactory { initializer { FincaViewModel(dao) } }
    }
}
