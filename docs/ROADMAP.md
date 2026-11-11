# Finca Café — Hoja de ruta

Stack: Kotlin · Jetpack Compose · Material 3 · Room (SQLite) · Android Auto Backup.
Sin servidor y sin permisos peligrosos. Preparado para añadir Firebase después.

## Fase 1 — MVP (en curso)
- [x] Prototipo de diseño interactivo (`prototype/index.html`)
- [x] Esqueleto Android (Gradle KTS, Compose, Room, navegación)
- [x] Base de datos: Finca, Lote, Trabajador, Recolección, Riego
- [x] Inicio: luna animada + resumen del día
- [x] Recolección por trabajador (+kg rápido)
- [x] Registro de riegos con alerta de días sin riego
- [x] Fincas y lotes
- [x] Auto Backup de Android (reglas en `res/xml`)
- [ ] Icono y splash propios
- [ ] Pruebas en dispositivo (Tecno Pova / Nova)

## Fase 2 — Gestión agronómica
- [ ] Siembras y labores (almácigo, trasplante, fertilización, poda/zoca, broca, roya)
- [ ] Recordatorios (notificaciones locales con AlarmManager/WorkManager)
- [ ] Calendario lunar mensual con labores sugeridas por día
- [ ] Fichas técnicas offline con fuente citada
- [ ] Informes por lote/temporada y pago a recolectores
- [ ] Exportar/importar JSON y CSV (Storage Access Framework)

## Fase 3 — Clima y sequía
- [ ] Pronóstico 7–16 días con Open-Meteo (sin API key)
- [ ] Balance hídrico simple por lote (lluvia vs. evapotranspiración)
- [ ] Plan de preparación ante sequía (cosecha de agua, coberturas, sombra, goteo)
- [ ] Panel "Perspectiva ENSO" con fuente y fecha

## Fase 4 — Escalado
- [ ] Firebase Firestore + Auth (sincronización multi-dispositivo)
- [ ] Publicación Play Store (AAB firmado, targetSdk vigente, política de privacidad)
