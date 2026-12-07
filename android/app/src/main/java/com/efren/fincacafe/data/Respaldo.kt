package com.efren.fincacafe.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.efren.fincacafe.FincaApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** Copia completa de la base de datos a un archivo elegido por el usuario, y restauración. */
object Respaldo {
    private const val PREFS = "respaldo"

    fun nombreSugerido(): String =
        "finca-cafe-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmm")) + ".db"

    fun ultimo(ctx: Context): Long = ctx.getSharedPreferences(PREFS, 0).getLong("ultimo", 0L)

    suspend fun exportar(ctx: Context, destino: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val db = (ctx.applicationContext as FincaApp).db
            // Vuelca el WAL al archivo principal para que la copia quede completa.
            db.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(FULL)").use { it.moveToFirst() }
            val archivo = ctx.getDatabasePath(AppDatabase.NOMBRE)
            ctx.contentResolver.openOutputStream(destino, "wt")!!.use { out -> archivo.inputStream().use { it.copyTo(out) } }
            ctx.getSharedPreferences(PREFS, 0).edit().putLong("ultimo", System.currentTimeMillis()).apply()
        }
    }

    /** Reemplaza los datos actuales por los del archivo y reinicia la app. */
    suspend fun restaurar(ctx: Context, origen: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = ctx.contentResolver.openInputStream(origen)!!.use { it.readBytes() }
            require(bytes.size > 100 && String(bytes, 0, 15) == "SQLite format 3") { "El archivo no es un respaldo de Finca Café" }
            val app = ctx.applicationContext as FincaApp
            // Guarda una copia de lo actual por si acaso.
            val archivo = ctx.getDatabasePath(AppDatabase.NOMBRE)
            app.db.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(FULL)").use { it.moveToFirst() }
            archivo.copyTo(java.io.File(ctx.filesDir, "antes-de-restaurar.db"), overwrite = true)
            app.db.close()
            archivo.writeBytes(bytes)
            listOf("-wal", "-shm").forEach { java.io.File(archivo.path + it).delete() }
        }.also { r ->
            if (r.isSuccess) {
                val i = ctx.packageManager.getLaunchIntentForPackage(ctx.packageName)!!
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                ctx.startActivity(i)
                Runtime.getRuntime().exit(0)
            }
        }
    }
}
