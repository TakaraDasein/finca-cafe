package com.efren.fincacafe.ui.components

import androidx.compose.runtime.compositionLocalOf

/** Elementos de paisaje que se agregan a la escena de la finca según el departamento. */
enum class Paisaje { NEVADO, VOLCAN, PALMA_CERA, GUADUA, FRAILEJON, CANON, RIO, DESIERTO, LLANO, SELVA, MAR, SILLETA }

data class Departamento(val nombre: String, val cafetero: Boolean, val paisaje: Set<Paisaje>, val lema: String)

object Departamentos {
    private fun d(n: String, c: Boolean, lema: String, vararg p: Paisaje) = Departamento(n, c, p.toSet(), lema)
    val todos = listOf(
        d("Huila", true, "Río Magdalena y desierto de la Tatacoa", Paisaje.RIO, Paisaje.DESIERTO),
        d("Antioquia", true, "Montañas y silletas de flores", Paisaje.SILLETA, Paisaje.GUADUA),
        d("Tolima", true, "Nevado del Tolima y el Magdalena", Paisaje.NEVADO, Paisaje.RIO),
        d("Cauca", true, "Volcán Puracé y el río Cauca", Paisaje.VOLCAN, Paisaje.RIO),
        d("Nariño", true, "Volcán Galeras y páramo", Paisaje.VOLCAN, Paisaje.FRAILEJON),
        d("Caldas", true, "Nevado del Ruiz y guaduales", Paisaje.NEVADO, Paisaje.GUADUA),
        d("Risaralda", true, "Paisaje cultural cafetero", Paisaje.NEVADO, Paisaje.GUADUA),
        d("Quindío", true, "Palma de cera del valle de Cocora", Paisaje.PALMA_CERA, Paisaje.GUADUA),
        d("Valle del Cauca", true, "Río Cauca y guaduales", Paisaje.RIO, Paisaje.GUADUA),
        d("Santander", true, "Cañón del Chicamocha", Paisaje.CANON),
        d("Norte de Santander", true, "Montañas y páramo de Santurbán", Paisaje.CANON, Paisaje.FRAILEJON),
        d("Cundinamarca", true, "Páramo de frailejones", Paisaje.FRAILEJON, Paisaje.RIO),
        d("Boyacá", true, "Páramo y frailejones", Paisaje.FRAILEJON),
        d("Cesar", true, "Sierra Nevada de Santa Marta", Paisaje.NEVADO, Paisaje.MAR),
        d("Magdalena", true, "La Sierra Nevada frente al mar", Paisaje.NEVADO, Paisaje.MAR),
        d("La Guajira", true, "Sierra Nevada y mar Caribe", Paisaje.NEVADO, Paisaje.MAR, Paisaje.DESIERTO),
        d("Meta", true, "Piedemonte llanero", Paisaje.LLANO),
        d("Casanare", true, "Llanos orientales", Paisaje.LLANO),
        d("Caquetá", true, "Selva y piedemonte amazónico", Paisaje.SELVA, Paisaje.RIO),
        d("Putumayo", true, "Selva y piedemonte amazónico", Paisaje.SELVA, Paisaje.RIO),
        d("Bolívar", true, "Serranía de San Lucas", Paisaje.MAR, Paisaje.RIO),
        d("Chocó", false, "Selva del Pacífico", Paisaje.SELVA, Paisaje.MAR),
        d("Arauca", false, "Llanos orientales", Paisaje.LLANO),
        d("Vichada", false, "Llanos orientales", Paisaje.LLANO, Paisaje.RIO),
        d("Guaviare", false, "Selva amazónica", Paisaje.SELVA, Paisaje.RIO),
        d("Guainía", false, "Selva amazónica", Paisaje.SELVA, Paisaje.RIO),
        d("Vaupés", false, "Selva amazónica", Paisaje.SELVA, Paisaje.RIO),
        d("Amazonas", false, "Selva amazónica", Paisaje.SELVA, Paisaje.RIO),
        d("Córdoba", false, "Sabanas y mar Caribe", Paisaje.MAR, Paisaje.RIO),
        d("Sucre", false, "Sabanas y golfo de Morrosquillo", Paisaje.MAR),
        d("Atlántico", false, "Mar Caribe", Paisaje.MAR),
        d("San Andrés y Providencia", false, "Mar de siete colores", Paisaje.MAR),
    )
    fun de(nombre: String?): Departamento? = todos.firstOrNull { it.nombre == nombre }
}

/** Departamento de la finca: lo usan las ilustraciones de portada y encabezado. */
val LocalDepartamento = compositionLocalOf<String?> { null }
