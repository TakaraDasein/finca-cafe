package com.efren.fincacafe

import android.app.Application
import com.efren.fincacafe.data.AppDatabase

/** Contenedor de dependencias simple. Sustituible por Hilt cuando crezca la app. */
class FincaApp : Application() {
    val db: AppDatabase by lazy { AppDatabase.build(this) }
}
