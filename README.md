# Finca Café

App Android para llevar la finca: kilos recogidos por trabajador, pagos, lotes,
beneficio del café (revalse → despulpado → fermentación → lavado → secado → trilla → tostión → empaque),
riegos y calendario lunar. Funciona sin internet: todo queda guardado en el teléfono.

## Instalar en el teléfono

**Opción recomendada — con actualizaciones automáticas (Obtainium):**
1. Instala [Obtainium](https://github.com/ImranR98/Obtainium/releases) (descarga el `.apk` más reciente).
2. En Obtainium: **Add App** → pega `https://github.com/TakaraDasein/finca-cafe` → **Add** → **Install**.
3. Cuando haya una versión nueva, Obtainium avisa y la instala.

**Opción directa:** abre en el teléfono
<https://github.com/TakaraDasein/finca-cafe/releases/latest>, descarga `finca-cafe-*.apk` y ábrelo.
Android pedirá permitir "instalar apps desconocidas" para el navegador; acéptalo una vez.

Requiere Android 8.0 o superior.

## Tus datos

- Se guardan solo en el teléfono (base de datos local). No se envían a ningún servidor.
- **Respaldo:** en La Mesa, tarjeta *Respaldo de datos* → **Guardar copia** crea un archivo `.db`
  (guárdalo en Descargas, Drive o envíatelo por WhatsApp). La tarjeta se pone roja si pasan más de 7 días sin copia.
- **Restaurar / cambiar de teléfono:** instala la app → **Restaurar** → elige el archivo. Reemplaza los datos actuales
  (antes guarda una copia interna `antes-de-restaurar.db`).
- Android también incluye la base de datos en la copia de seguridad de Google si la tienes activada.
- Actualizar la app **no** borra los datos. Desinstalarla **sí**: guarda una copia antes.

## Publicar una versión nueva (desarrollo)

```
android/publicar.sh 0.3.0
```
Sube `versionCode`/`versionName`, compila el APK firmado, crea la etiqueta y el Release en GitHub.
Necesita JDK 17, el SDK de Android, `gh` autenticado y `android/keystore.properties` con la llave de firma
(la llave está fuera del repositorio; **sin ella no se pueden publicar actualizaciones que instalen encima**).

Ver [docs/ROADMAP.md](docs/ROADMAP.md).
