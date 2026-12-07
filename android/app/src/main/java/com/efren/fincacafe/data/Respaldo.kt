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

    const val CARPETA = "Download/FincaCafe"
    private const val GUARDAR = 14

    fun ultimoAuto(ctx: Context): Long = ctx.getSharedPreferences(PREFS, 0).getLong("auto", 0L)

    /**
     * Copia automática diaria en Descargas/FincaCafe (fuera de la app: sobrevive a desinstalarla).
     * Guarda las últimas [GUARDAR] copias. Android 10 o superior.
     */
    suspend fun automatico(ctx: Context, forzar: Boolean = false): Boolean = withContext(Dispatchers.IO) {
        if (android.os.Build.VERSION.SDK_INT < 29) return@withContext false
        val prefs = ctx.getSharedPreferences(PREFS, 0)
        if (!forzar && System.currentTimeMillis() - prefs.getLong("auto", 0L) < 20 * 3_600_000L) return@withContext false
        runCatching {
            val db = (ctx.applicationContext as FincaApp).db
            // Una app recién instalada (vacía) no debe reemplazar las copias buenas.
            val hayDatos = db.openHelper.readableDatabase
                .query("SELECT (SELECT COUNT(*) FROM trabajador) + (SELECT COUNT(*) FROM finca)").use { it.moveToFirst(); it.getLong(0) > 0 }
            if (!hayDatos) return@withContext false
            db.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(FULL)").use { it.moveToFirst() }
            val cr = ctx.contentResolver
            val col = android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI
            val nombre = "finca-cafe-auto-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd")) + ".db"
            // Si ya hay copia de hoy, se reemplaza.
            cr.delete(col, "${android.provider.MediaStore.MediaColumns.DISPLAY_NAME}=? AND ${android.provider.MediaStore.MediaColumns.RELATIVE_PATH}=?",
                arrayOf(nombre, "$CARPETA/"))
            val v = android.content.ContentValues().apply {
                put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, nombre)
                put(android.provider.MediaStore.MediaColumns.MIME_TYPE, "application/octet-stream")
                put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, CARPETA)
            }
            val uri = cr.insert(col, v)!!
            cr.openOutputStream(uri)!!.use { out -> ctx.getDatabasePath(AppDatabase.NOMBRE).inputStream().use { it.copyTo(out) } }
            // Borra las más viejas.
            cr.query(col, arrayOf(android.provider.MediaStore.MediaColumns._ID),
                "${android.provider.MediaStore.MediaColumns.RELATIVE_PATH}=? AND ${android.provider.MediaStore.MediaColumns.DISPLAY_NAME} LIKE 'finca-cafe-auto-%'",
                arrayOf("$CARPETA/"), "${android.provider.MediaStore.MediaColumns.DISPLAY_NAME} DESC")?.use { c ->
                var i = 0
                while (c.moveToNext()) if (++i > GUARDAR)
                    cr.delete(android.content.ContentUris.withAppendedId(col, c.getLong(0)), null, null)
            }
            prefs.edit().putLong("auto", System.currentTimeMillis()).apply()
        }.isSuccess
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
