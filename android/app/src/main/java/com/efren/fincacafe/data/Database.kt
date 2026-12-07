package com.efren.fincacafe.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

/*
 * Modelo relacional (v2)
 *
 *  Finca 1─* Lote
 *  Finca 1─* Tarifa            precio por kg vigente desde una fecha
 *  Trabajador 1─* Recoleccion *─1 Lote
 *  Trabajador 1─* Jornal      *─1 Lote      (labores pagadas por día/tarea)
 *  Trabajador 1─* Movimiento               (anticipos, bonos, descuentos)
 *  Trabajador 1─* Pago                     (liquidación de un periodo)
 *  Pago 1─* Recoleccion / Jornal / Movimiento   (pagoId = ya liquidado)
 *
 * Cada recolección guarda el precio con el que se registró (precioKg), así un
 * cambio de tarifa no altera lo ya trabajado. Los valores en pesos son Long.
 */

@Entity(tableName = "finca")
data class Finca(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val municipio: String = "",
    val altitudMsnm: Int? = null,
    @ColumnInfo(defaultValue = "") val departamento: String = "",
    @ColumnInfo(defaultValue = "0") val hectareas: Double = 0.0,
)

@Entity(
    tableName = "lote",
    foreignKeys = [ForeignKey(Finca::class, ["id"], ["fincaId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("fincaId")],
)
data class Lote(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fincaId: Long,
    val nombre: String,
    val variedad: String = "",
    val hectareas: Double = 0.0,
    val anioSiembra: Int? = null,
)

@Entity(tableName = "trabajador")
data class Trabajador(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val activo: Boolean = true,
    @ColumnInfo(defaultValue = "") val documento: String = "",
    @ColumnInfo(defaultValue = "") val telefono: String = "",
    val precioKg: Long? = null, // precio propio; null = usa la tarifa general
)

@Entity(
    tableName = "tarifa",
    foreignKeys = [ForeignKey(Finca::class, ["id"], ["fincaId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("fincaId"), Index("desdeEpochDay")],
)
data class Tarifa(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fincaId: Long? = null, // null = aplica a todas las fincas
    val desdeEpochDay: Long,
    val precioKg: Long,
)

@Entity(
    tableName = "pago",
    foreignKeys = [ForeignKey(Trabajador::class, ["id"], ["trabajadorId"], onDelete = ForeignKey.RESTRICT)],
    indices = [Index("trabajadorId")],
)
data class Pago(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val trabajadorId: Long,
    val desdeEpochDay: Long,
    val hastaEpochDay: Long,
    val fechaPagoEpochDay: Long,
    val kilos: Double,
    val valorKilos: Long,
    val valorJornales: Long,
    val bonos: Long,
    val descuentos: Long, // anticipos + descuentos
    val total: Long,
    val nota: String = "",
)

@Entity(
    tableName = "recoleccion",
    foreignKeys = [
        ForeignKey(Trabajador::class, ["id"], ["trabajadorId"], onDelete = ForeignKey.RESTRICT),
        ForeignKey(Lote::class, ["id"], ["loteId"], onDelete = ForeignKey.SET_NULL),
        ForeignKey(Pago::class, ["id"], ["pagoId"], onDelete = ForeignKey.SET_NULL),
        ForeignKey(Tanda::class, ["id"], ["tandaId"], onDelete = ForeignKey.SET_NULL),
    ],
    indices = [Index("trabajadorId"), Index("fechaEpochDay"), Index("loteId"), Index("pagoId"), Index("tandaId")],
)
data class Recoleccion(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val trabajadorId: Long,
    val loteId: Long? = null,
    val fechaEpochDay: Long,
    val kilos: Double,
    @ColumnInfo(defaultValue = "0") val precioKg: Long = 0,
    val pagoId: Long? = null,
    val tandaId: Long? = null, // tanda de beneficio a la que entró este café
)

@Entity(
    tableName = "jornal",
    foreignKeys = [
        ForeignKey(Trabajador::class, ["id"], ["trabajadorId"], onDelete = ForeignKey.RESTRICT),
        ForeignKey(Lote::class, ["id"], ["loteId"], onDelete = ForeignKey.SET_NULL),
        ForeignKey(Pago::class, ["id"], ["pagoId"], onDelete = ForeignKey.SET_NULL),
    ],
    indices = [Index("trabajadorId"), Index("loteId"), Index("pagoId"), Index("fechaEpochDay")],
)
data class Jornal(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val trabajadorId: Long,
    val loteId: Long? = null,
    val fechaEpochDay: Long,
    val labor: String,       // desyerba, fertilización, poda, beneficio...
    val valor: Long,
    val pagoId: Long? = null,
)

object TipoMovimiento {
    const val ANTICIPO = "ANTICIPO"
    const val BONO = "BONO"
    const val DESCUENTO = "DESCUENTO"
}

@Entity(
    tableName = "movimiento",
    foreignKeys = [
        ForeignKey(Trabajador::class, ["id"], ["trabajadorId"], onDelete = ForeignKey.RESTRICT),
        ForeignKey(Pago::class, ["id"], ["pagoId"], onDelete = ForeignKey.SET_NULL),
    ],
    indices = [Index("trabajadorId"), Index("pagoId")],
)
data class Movimiento(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val trabajadorId: Long,
    val fechaEpochDay: Long,
    val tipo: String,
    val valor: Long,
    val nota: String = "",
    val pagoId: Long? = null,
)

@Entity(tableName = "riego", indices = [Index("loteId")],
    foreignKeys = [ForeignKey(Lote::class, ["id"], ["loteId"], onDelete = ForeignKey.CASCADE)])
data class Riego(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val loteId: Long,
    val fechaEpochDay: Long,
    val litros: Double,
    val minutos: Int = 0,
)

// ---------- Beneficio / procesamiento ----------

/** Etapas del beneficio. Cada método usa un subconjunto en este orden. */
enum class Etapa(val nombre: String, val alertaHoras: Int?) {
    REVALSE("Revalse", 6),       // flotación: se retiran vanos, brocados y pasillas
    DESPULPADO("Despulpado", 12),
    FERMENTACION("Fermentación", 36),
    LAVADO("Lavado", 12),
    SECADO("Secado", 24 * 20),
    TRILLA("Trilla", null),
    TOSTION("Tostión", null),
    EMPAQUE("Empaque", null),
}

enum class Metodo(val nombre: String, val etapas: List<Etapa>) {
    LAVADO("Lavado", Etapa.entries),
    HONEY("Honey", listOf(Etapa.REVALSE, Etapa.DESPULPADO, Etapa.SECADO, Etapa.TRILLA, Etapa.TOSTION, Etapa.EMPAQUE)),
    NATURAL("Natural", listOf(Etapa.REVALSE, Etapa.SECADO, Etapa.TRILLA, Etapa.TOSTION, Etapa.EMPAQUE)),
}

/** Una tanda (batch) de café de un lote que pasa por el beneficio. */
@Entity(
    tableName = "tanda",
    foreignKeys = [ForeignKey(Lote::class, ["id"], ["loteId"], onDelete = ForeignKey.RESTRICT)],
    indices = [Index("loteId")],
)
data class Tanda(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val loteId: Long,
    val codigo: String,
    val inicioMillis: Long,
    val kgCereza: Double,
    val metodo: String = Metodo.LAVADO.name,
    val finMillis: Long? = null, // cerrada
    val notas: String = "",
)

/** Paso de una tanda por una etapa: cuándo empezó/terminó y con cuánto salió. */
@Entity(
    tableName = "etapa_tanda",
    foreignKeys = [ForeignKey(Tanda::class, ["id"], ["tandaId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("tandaId")],
)
data class EtapaTanda(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tandaId: Long,
    val etapa: String,
    val inicioMillis: Long,
    val finMillis: Long? = null,
    val kgSalida: Double? = null,
    val notas: String = "",
)

/** Lecturas durante una etapa (humedad del grano en secado, temperatura en fermentación/tostión). */
@Entity(
    tableName = "medicion",
    foreignKeys = [ForeignKey(EtapaTanda::class, ["id"], ["etapaId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("etapaId")],
)
data class Medicion(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val etapaId: Long,
    val millis: Long,
    val humedad: Double? = null,
    val temperatura: Double? = null,
)

data class TandaResumen(
    @Embedded val tanda: Tanda,
    val lote: String,
    val etapaActual: String?,
    val etapaId: Long?,
    val etapaInicio: Long?,
    val ultimaHumedad: Double?,
)

// ---------- Resultados de consultas ----------
data class KilosTrabajador(val trabajadorId: Long, val kilos: Double)
data class KgValor(val trabajadorId: Long, val kilos: Double, val valor: Long)

/** Lo pendiente de pago de un trabajador en un rango. */
data class Pendiente(
    val kilos: Double,
    val valorKilos: Long,
    val valorJornales: Long,
    val bonos: Long,
    val descuentos: Long,
) {
    val total get() = valorKilos + valorJornales + bonos - descuentos
}

data class KilosLote(val loteId: Long?, val kilos: Double)

data class RegistroKg(val id: Long, val fechaEpochDay: Long, val kilos: Double, val precioKg: Long, val lote: String?)
data class RegistroValor(val id: Long, val fechaEpochDay: Long, val concepto: String, val valor: Long, val esMovimiento: Boolean)
data class ResumenLote(val loteId: Long, val kilos: Double, val valor: Long, val trabajadores: Int, val dias: Int)
data class KilosNombre(val nombre: String, val kilos: Double, val valor: Long)
data class KilosDia(val fechaEpochDay: Long, val kilos: Double)

data class PagoConNombre(
    @Embedded val pago: Pago,
    val nombre: String,
)

@Dao
interface FincaDao {
    @Query("SELECT * FROM finca ORDER BY nombre") fun fincas(): Flow<List<Finca>>
    @Insert suspend fun insertFinca(f: Finca): Long
    @Update suspend fun updateFinca(f: Finca)

    @Query("SELECT * FROM lote ORDER BY nombre") fun lotes(): Flow<List<Lote>>
    @Insert suspend fun insertLote(l: Lote): Long

    @Query("SELECT * FROM trabajador WHERE activo = 1 ORDER BY nombre") fun trabajadores(): Flow<List<Trabajador>>
    @Insert suspend fun insertTrabajador(t: Trabajador): Long

    // ----- Tarifas -----
    @Insert suspend fun insertTarifa(t: Tarifa): Long
    @Query("SELECT * FROM tarifa WHERE desdeEpochDay <= :dia ORDER BY desdeEpochDay DESC, id DESC LIMIT 1")
    fun tarifaVigente(dia: Long): Flow<Tarifa?>
    /** Precio vigente ese día; si es anterior a la primera tarifa, usa la primera. */
    @Query("""SELECT precioKg FROM tarifa ORDER BY (desdeEpochDay <= :dia) DESC,
        CASE WHEN desdeEpochDay <= :dia THEN -desdeEpochDay ELSE desdeEpochDay END, id DESC LIMIT 1""")
    suspend fun precioVigente(dia: Long): Long?
    @Query("""UPDATE recoleccion SET precioKg=:precio WHERE precioKg=0 AND pagoId IS NULL
        AND trabajadorId IN (SELECT id FROM trabajador WHERE precioKg IS NULL)""")
    suspend fun completarSinPrecio(precio: Long)

    // ----- Recolección -----
    @Insert suspend fun insertRecoleccion(r: Recoleccion): Long
    @Query("SELECT trabajadorId, SUM(kilos) AS kilos FROM recoleccion WHERE fechaEpochDay = :dia GROUP BY trabajadorId")
    fun kilosPorTrabajador(dia: Long): Flow<List<KilosTrabajador>>
    @Query("SELECT trabajadorId, SUM(kilos) AS kilos, CAST(ROUND(SUM(kilos*precioKg)) AS INTEGER) AS valor FROM recoleccion WHERE fechaEpochDay = :dia GROUP BY trabajadorId")
    fun kgValorDia(dia: Long): Flow<List<KgValor>>
    @Query("SELECT loteId, SUM(kilos) AS kilos FROM recoleccion WHERE fechaEpochDay BETWEEN :desde AND :hasta GROUP BY loteId")
    fun kilosPorLote(desde: Long, hasta: Long): Flow<List<KilosLote>>
    @Query("DELETE FROM recoleccion WHERE id = (SELECT MAX(id) FROM recoleccion WHERE trabajadorId = :t AND fechaEpochDay = :dia AND pagoId IS NULL)")
    suspend fun deshacerUltima(t: Long, dia: Long): Int

    // ----- Jornales y movimientos -----
    @Insert suspend fun insertJornal(j: Jornal): Long
    @Insert suspend fun insertMovimiento(m: Movimiento): Long

    // ----- Liquidación -----
    @Query("""
        SELECT
          (SELECT IFNULL(SUM(kilos),0) FROM recoleccion WHERE trabajadorId=:t AND pagoId IS NULL AND fechaEpochDay BETWEEN :d AND :h) AS kilos,
          (SELECT IFNULL(CAST(ROUND(SUM(kilos*precioKg)) AS INTEGER),0) FROM recoleccion WHERE trabajadorId=:t AND pagoId IS NULL AND fechaEpochDay BETWEEN :d AND :h) AS valorKilos,
          (SELECT IFNULL(SUM(valor),0) FROM jornal WHERE trabajadorId=:t AND pagoId IS NULL AND fechaEpochDay BETWEEN :d AND :h) AS valorJornales,
          (SELECT IFNULL(SUM(valor),0) FROM movimiento WHERE trabajadorId=:t AND pagoId IS NULL AND tipo='BONO' AND fechaEpochDay BETWEEN :d AND :h) AS bonos,
          (SELECT IFNULL(SUM(valor),0) FROM movimiento WHERE trabajadorId=:t AND pagoId IS NULL AND tipo IN ('ANTICIPO','DESCUENTO') AND fechaEpochDay BETWEEN :d AND :h) AS descuentos
    """)
    fun pendiente(t: Long, d: Long, h: Long): Flow<Pendiente>

    @Query("SELECT trabajadorId, IFNULL(SUM(kilos),0) AS kilos FROM recoleccion WHERE pagoId IS NULL AND fechaEpochDay BETWEEN :d AND :h GROUP BY trabajadorId")
    fun kilosPendientes(d: Long, h: Long): Flow<List<KilosTrabajador>>

    @Insert suspend fun insertPago(p: Pago): Long
    @Query("UPDATE recoleccion SET pagoId=:p WHERE trabajadorId=:t AND pagoId IS NULL AND fechaEpochDay BETWEEN :d AND :h")
    suspend fun marcarRecolecciones(p: Long, t: Long, d: Long, h: Long)
    @Query("UPDATE jornal SET pagoId=:p WHERE trabajadorId=:t AND pagoId IS NULL AND fechaEpochDay BETWEEN :d AND :h")
    suspend fun marcarJornales(p: Long, t: Long, d: Long, h: Long)
    @Query("UPDATE movimiento SET pagoId=:p WHERE trabajadorId=:t AND pagoId IS NULL AND fechaEpochDay BETWEEN :d AND :h")
    suspend fun marcarMovimientos(p: Long, t: Long, d: Long, h: Long)

    /** Crea el pago y enlaza todo lo pendiente del periodo en una sola transacción. */
    @Transaction
    suspend fun liquidar(t: Long, d: Long, h: Long, hoy: Long, pend: Pendiente): Long {
        val id = insertPago(Pago(
            trabajadorId = t, desdeEpochDay = d, hastaEpochDay = h, fechaPagoEpochDay = hoy,
            kilos = pend.kilos, valorKilos = pend.valorKilos, valorJornales = pend.valorJornales,
            bonos = pend.bonos, descuentos = pend.descuentos, total = pend.total,
        ))
        marcarRecolecciones(id, t, d, h); marcarJornales(id, t, d, h); marcarMovimientos(id, t, d, h)
        return id
    }

    @Query("SELECT pago.*, trabajador.nombre AS nombre FROM pago JOIN trabajador ON trabajador.id = pago.trabajadorId ORDER BY pago.id DESC LIMIT 50")
    fun pagos(): Flow<List<PagoConNombre>>

    // ----- Trabajador -----
    @Update suspend fun updateTrabajador(t: Trabajador)
    @Query("SELECT * FROM trabajador WHERE id = :id") suspend fun trabajador(id: Long): Trabajador?

    // ----- Detalle y corrección (solo lo no liquidado se puede tocar) -----
    @Query("""SELECT r.id, r.fechaEpochDay, r.kilos, r.precioKg, l.nombre AS lote FROM recoleccion r
        LEFT JOIN lote l ON l.id = r.loteId
        WHERE r.trabajadorId=:t AND (:pago IS NULL AND r.pagoId IS NULL AND r.fechaEpochDay BETWEEN :d AND :h OR r.pagoId = :pago)
        ORDER BY r.fechaEpochDay DESC, r.id DESC""")
    fun registrosKg(t: Long, d: Long, h: Long, pago: Long?): Flow<List<RegistroKg>>

    @Query("""SELECT id, fechaEpochDay, labor AS concepto, valor, 0 AS esMovimiento FROM jornal
        WHERE trabajadorId=:t AND (:pago IS NULL AND pagoId IS NULL AND fechaEpochDay BETWEEN :d AND :h OR pagoId = :pago)
        UNION ALL
        SELECT id, fechaEpochDay, tipo AS concepto, valor, 1 AS esMovimiento FROM movimiento
        WHERE trabajadorId=:t AND (:pago IS NULL AND pagoId IS NULL AND fechaEpochDay BETWEEN :d AND :h OR pagoId = :pago)
        ORDER BY fechaEpochDay DESC""")
    fun registrosValor(t: Long, d: Long, h: Long, pago: Long?): Flow<List<RegistroValor>>

    @Query("UPDATE recoleccion SET kilos=:kg WHERE id=:id AND pagoId IS NULL") suspend fun corregirKilos(id: Long, kg: Double)
    @Query("DELETE FROM recoleccion WHERE id=:id AND pagoId IS NULL") suspend fun borrarRecoleccion(id: Long)
    @Query("DELETE FROM jornal WHERE id=:id AND pagoId IS NULL") suspend fun borrarJornal(id: Long)
    @Query("DELETE FROM movimiento WHERE id=:id AND pagoId IS NULL") suspend fun borrarMovimiento(id: Long)

    @Query("UPDATE recoleccion SET pagoId=NULL WHERE pagoId=:p") suspend fun soltarRecolecciones(p: Long)
    @Query("UPDATE jornal SET pagoId=NULL WHERE pagoId=:p") suspend fun soltarJornales(p: Long)
    @Query("UPDATE movimiento SET pagoId=NULL WHERE pagoId=:p") suspend fun soltarMovimientos(p: Long)
    @Query("DELETE FROM pago WHERE id=:p") suspend fun borrarPago(p: Long)

    /** Anula una liquidación: sus registros vuelven a quedar pendientes. */
    @Transaction
    suspend fun anularPago(p: Long) { soltarRecolecciones(p); soltarJornales(p); soltarMovimientos(p); borrarPago(p) }

    // ----- Seguimiento por lote -----
    @Query("""SELECT loteId, SUM(kilos) AS kilos, CAST(ROUND(SUM(kilos*precioKg)) AS INTEGER) AS valor,
        COUNT(DISTINCT trabajadorId) AS trabajadores, COUNT(DISTINCT fechaEpochDay) AS dias
        FROM recoleccion WHERE loteId IS NOT NULL AND fechaEpochDay BETWEEN :d AND :h GROUP BY loteId""")
    fun resumenLotes(d: Long, h: Long): Flow<List<ResumenLote>>

    @Query("""SELECT t.nombre AS nombre, SUM(r.kilos) AS kilos, CAST(ROUND(SUM(r.kilos*r.precioKg)) AS INTEGER) AS valor
        FROM recoleccion r JOIN trabajador t ON t.id = r.trabajadorId
        WHERE r.loteId=:lote AND r.fechaEpochDay BETWEEN :d AND :h GROUP BY r.trabajadorId ORDER BY kilos DESC""")
    fun kilosLotePorTrabajador(lote: Long, d: Long, h: Long): Flow<List<KilosNombre>>

    @Query("""SELECT fechaEpochDay, SUM(kilos) AS kilos FROM recoleccion
        WHERE loteId=:lote AND fechaEpochDay BETWEEN :d AND :h GROUP BY fechaEpochDay ORDER BY fechaEpochDay DESC""")
    fun kilosLotePorDia(lote: Long, d: Long, h: Long): Flow<List<KilosDia>>

    @Query("""SELECT fechaEpochDay, SUM(kilos) AS kilos FROM recoleccion
        WHERE trabajadorId=:t AND fechaEpochDay BETWEEN :d AND :h GROUP BY fechaEpochDay""")
    fun kilosTrabajadorPorDia(t: Long, d: Long, h: Long): Flow<List<KilosDia>>

    @Query("""SELECT trabajadorId, COALESCE(SUM(kilos),0) AS kilos, CAST(COALESCE(ROUND(SUM(kilos*precioKg)),0) AS INTEGER) AS valor
        FROM recoleccion WHERE trabajadorId=:t AND fechaEpochDay BETWEEN :d AND :h""")
    fun acumuladoTrabajador(t: Long, d: Long, h: Long): Flow<KgValor?>

    // ----- Beneficio -----
    @Insert suspend fun insertTanda(t: Tanda): Long
    @Update suspend fun updateTanda(t: Tanda)
    @Insert suspend fun insertEtapa(e: EtapaTanda): Long
    @Update suspend fun updateEtapa(e: EtapaTanda)
    @Insert suspend fun insertMedicion(m: Medicion): Long
    @Query("DELETE FROM tanda WHERE id=:id") suspend fun borrarTanda(id: Long)

    @Query("""SELECT t.*, l.nombre AS lote,
          e.etapa AS etapaActual, e.id AS etapaId, e.inicioMillis AS etapaInicio,
          (SELECT m.humedad FROM medicion m JOIN etapa_tanda e2 ON e2.id = m.etapaId
             WHERE e2.tandaId = t.id AND m.humedad IS NOT NULL ORDER BY m.millis DESC LIMIT 1) AS ultimaHumedad
        FROM tanda t JOIN lote l ON l.id = t.loteId
        LEFT JOIN etapa_tanda e ON e.tandaId = t.id AND e.finMillis IS NULL
        WHERE (:lote IS NULL OR t.loteId = :lote)
        ORDER BY (t.finMillis IS NULL) DESC, t.inicioMillis DESC""")
    fun tandas(lote: Long?): Flow<List<TandaResumen>>

    @Query("SELECT * FROM tanda WHERE id=:id") fun tanda(id: Long): Flow<Tanda?>
    @Query("SELECT * FROM etapa_tanda WHERE tandaId=:t ORDER BY inicioMillis, id") fun etapas(t: Long): Flow<List<EtapaTanda>>
    @Query("""SELECT m.* FROM medicion m JOIN etapa_tanda e ON e.id = m.etapaId
        WHERE e.tandaId=:t ORDER BY m.millis""") fun mediciones(t: Long): Flow<List<Medicion>>
    @Query("SELECT COUNT(*) FROM tanda WHERE loteId=:lote") suspend fun contarTandas(lote: Long): Int

    /** Café de un lote recolectado en un rango que aún no entró a ninguna tanda. */
    @Query("SELECT IFNULL(SUM(kilos),0) FROM recoleccion WHERE loteId=:lote AND tandaId IS NULL AND fechaEpochDay BETWEEN :d AND :h")
    fun kgSinTanda(lote: Long, d: Long, h: Long): Flow<Double>
    @Query("UPDATE recoleccion SET tandaId=:t WHERE loteId=:lote AND tandaId IS NULL AND fechaEpochDay BETWEEN :d AND :h")
    suspend fun asignarRecolecciones(t: Long, lote: Long, d: Long, h: Long)

    /** Crea la tanda, abre su primera etapa y le enlaza la recolección del rango. */
    @Transaction
    suspend fun crearTanda(t: Tanda, d: Long, h: Long, vincular: Boolean): Long {
        val id = insertTanda(t)
        if (vincular) asignarRecolecciones(id, t.loteId, d, h)
        insertEtapa(EtapaTanda(tandaId = id, etapa = Metodo.valueOf(t.metodo).etapas.first().name, inicioMillis = t.inicioMillis))
        return id
    }

    /** Termina la etapa abierta y, si hay siguiente, la abre; si no, cierra la tanda. */
    @Transaction
    suspend fun avanzar(tanda: Tanda, actual: EtapaTanda, kgSalida: Double?, siguiente: Etapa?, ahora: Long) {
        updateEtapa(actual.copy(finMillis = ahora, kgSalida = kgSalida))
        if (siguiente != null) insertEtapa(EtapaTanda(tandaId = tanda.id, etapa = siguiente.name, inicioMillis = ahora))
        else updateTanda(tanda.copy(finMillis = ahora))
    }

    @Query("UPDATE etapa_tanda SET finMillis=:fin, kgSalida=:kg WHERE id=:id") suspend fun cerrarEtapa(id: Long, fin: Long, kg: Double?)
    @Query("UPDATE tanda SET finMillis=:fin WHERE id=:id") suspend fun cerrarTanda(id: Long, fin: Long)

    /** Igual que [avanzar] pero solo con ids (para hacerlo desde la tarjeta). */
    @Transaction
    suspend fun avanzarId(tandaId: Long, etapaId: Long, kgSalida: Double?, siguiente: Etapa?, ahora: Long) {
        cerrarEtapa(etapaId, ahora, kgSalida)
        if (siguiente != null) insertEtapa(EtapaTanda(tandaId = tandaId, etapa = siguiente.name, inicioMillis = ahora))
        else cerrarTanda(tandaId, ahora)
    }

    // ----- Riegos -----
    @Query("SELECT * FROM riego ORDER BY fechaEpochDay DESC LIMIT 100") fun riegos(): Flow<List<Riego>>
    @Insert suspend fun insertRiego(r: Riego): Long
    @Query("SELECT MAX(fechaEpochDay) FROM riego") fun ultimoRiego(): Flow<Long?>
}

@Database(
    entities = [Finca::class, Lote::class, Trabajador::class, Tarifa::class, Pago::class,
        Recoleccion::class, Jornal::class, Movimiento::class, Riego::class,
        Tanda::class, EtapaTanda::class, Medicion::class],
    version = 5,
    exportSchema = true,
    autoMigrations = [AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3), AutoMigration(from = 3, to = 4), AutoMigration(from = 4, to = 5)],
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): FincaDao

    companion object {
        const val NOMBRE = "finca_cafe.db" // debe coincidir con res/xml de backup
        fun build(ctx: Context) = Room.databaseBuilder(ctx, AppDatabase::class.java, NOMBRE).build()
    }
}
