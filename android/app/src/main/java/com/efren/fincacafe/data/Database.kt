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
    ],
    indices = [Index("trabajadorId"), Index("fechaEpochDay"), Index("loteId"), Index("pagoId")],
)
data class Recoleccion(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val trabajadorId: Long,
    val loteId: Long? = null,
    val fechaEpochDay: Long,
    val kilos: Double,
    @ColumnInfo(defaultValue = "0") val precioKg: Long = 0,
    val pagoId: Long? = null,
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

// ---------- Resultados de consultas ----------
data class KilosTrabajador(val trabajadorId: Long, val kilos: Double)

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

data class PagoConNombre(
    @Embedded val pago: Pago,
    val nombre: String,
)

@Dao
interface FincaDao {
    @Query("SELECT * FROM finca ORDER BY nombre") fun fincas(): Flow<List<Finca>>
    @Insert suspend fun insertFinca(f: Finca): Long

    @Query("SELECT * FROM lote ORDER BY nombre") fun lotes(): Flow<List<Lote>>
    @Insert suspend fun insertLote(l: Lote): Long

    @Query("SELECT * FROM trabajador WHERE activo = 1 ORDER BY nombre") fun trabajadores(): Flow<List<Trabajador>>
    @Insert suspend fun insertTrabajador(t: Trabajador): Long

    // ----- Tarifas -----
    @Insert suspend fun insertTarifa(t: Tarifa): Long
    @Query("SELECT * FROM tarifa WHERE desdeEpochDay <= :dia ORDER BY desdeEpochDay DESC, id DESC LIMIT 1")
    fun tarifaVigente(dia: Long): Flow<Tarifa?>
    @Query("SELECT precioKg FROM tarifa WHERE desdeEpochDay <= :dia ORDER BY desdeEpochDay DESC, id DESC LIMIT 1")
    suspend fun precioVigente(dia: Long): Long?

    // ----- Recolección -----
    @Insert suspend fun insertRecoleccion(r: Recoleccion): Long
    @Query("SELECT trabajadorId, SUM(kilos) AS kilos FROM recoleccion WHERE fechaEpochDay = :dia GROUP BY trabajadorId")
    fun kilosPorTrabajador(dia: Long): Flow<List<KilosTrabajador>>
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

    // ----- Riegos -----
    @Query("SELECT * FROM riego ORDER BY fechaEpochDay DESC LIMIT 100") fun riegos(): Flow<List<Riego>>
    @Insert suspend fun insertRiego(r: Riego): Long
    @Query("SELECT MAX(fechaEpochDay) FROM riego") fun ultimoRiego(): Flow<Long?>
}

@Database(
    entities = [Finca::class, Lote::class, Trabajador::class, Tarifa::class, Pago::class,
        Recoleccion::class, Jornal::class, Movimiento::class, Riego::class],
    version = 2,
    exportSchema = true,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): FincaDao

    companion object {
        const val NOMBRE = "finca_cafe.db" // debe coincidir con res/xml de backup
        fun build(ctx: Context) = Room.databaseBuilder(ctx, AppDatabase::class.java, NOMBRE).build()
    }
}
