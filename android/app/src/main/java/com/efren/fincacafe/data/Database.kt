package com.efren.fincacafe.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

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
)

@Entity(tableName = "recoleccion", indices = [Index("trabajadorId"), Index("fechaEpochDay")])
data class Recoleccion(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val trabajadorId: Long,
    val loteId: Long? = null,
    val fechaEpochDay: Long,
    val kilos: Double,
)

@Entity(tableName = "riego", indices = [Index("loteId")])
data class Riego(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val loteId: Long,
    val fechaEpochDay: Long,
    val litros: Double,
    val minutos: Int = 0,
)

data class KilosTrabajador(val trabajadorId: Long, val kilos: Double)

@Dao
interface FincaDao {
    @Query("SELECT * FROM finca ORDER BY nombre") fun fincas(): Flow<List<Finca>>
    @Insert suspend fun insertFinca(f: Finca): Long

    @Query("SELECT * FROM lote ORDER BY nombre") fun lotes(): Flow<List<Lote>>
    @Insert suspend fun insertLote(l: Lote): Long

    @Query("SELECT * FROM trabajador WHERE activo = 1 ORDER BY nombre") fun trabajadores(): Flow<List<Trabajador>>
    @Insert suspend fun insertTrabajador(t: Trabajador): Long

    @Insert suspend fun insertRecoleccion(r: Recoleccion): Long
    @Query("SELECT trabajadorId, SUM(kilos) AS kilos FROM recoleccion WHERE fechaEpochDay = :dia GROUP BY trabajadorId")
    fun kilosPorTrabajador(dia: Long): Flow<List<KilosTrabajador>>

    @Query("SELECT * FROM riego ORDER BY fechaEpochDay DESC LIMIT 100") fun riegos(): Flow<List<Riego>>
    @Insert suspend fun insertRiego(r: Riego): Long
    @Query("SELECT MAX(fechaEpochDay) FROM riego") fun ultimoRiego(): Flow<Long?>
}

@Database(
    entities = [Finca::class, Lote::class, Trabajador::class, Recoleccion::class, Riego::class],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): FincaDao

    companion object {
        const val NOMBRE = "finca_cafe.db" // debe coincidir con res/xml de backup
        fun build(ctx: Context) = Room.databaseBuilder(ctx, AppDatabase::class.java, NOMBRE).build()
    }
}
