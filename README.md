# Pedacito de Cielo — app para la finca cafetera

App Android (teléfono y tablet) para llevar la finca: kilos recogidos por trabajador, pagos, lotes,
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

Requiere Android 8.0 o superior. Funciona en teléfono y en tablet (vertical u horizontal).

## Primer uso

Al abrirla por primera vez, un asistente pide: nombre de la finca, municipio, departamento (el dibujo de la finca
cambia según el paisaje del departamento), extensión y altitud, primer lote y variedad, precio por kilo y recolectores.
Todo se puede cambiar después (*Lotes › Editar ✎*). El botón **⌂** vuelve a la portada desde cualquier sección.

Historial de cambios: [CHANGELOG.md](CHANGELOG.md).

## Tus datos

- Se guardan solo en el teléfono (base de datos local). No se envían a ningún servidor.
- **Copia automática (Android 10+):** una vez al día la app guarda una copia en **Descargas › FincaCafe**
  (`finca-cafe-auto-AAAA-MM-DD.db`, conserva las últimas 14). Esa carpeta **no se borra al desinstalar** la app.
  Si la app está vacía (recién instalada) no hace copia, para no reemplazar las buenas.
- **Copia manual:** tarjeta *Respaldo de datos* → **Copiar a…** para guardarla donde quieras (Drive, WhatsApp, USB).
- **Restaurar / cambiar de equipo:** instala la app → **Restaurar** → abre *Descargas › FincaCafe* (o donde la tengas) → elige el archivo. Reemplaza los datos actuales
  (antes guarda una copia interna `antes-de-restaurar.db`).
- Android también incluye la base de datos en la copia de seguridad de Google si la tienes activada.
- Actualizar la app **no** borra los datos. Desinstalarla borra los datos de la app, pero las copias de *Descargas › FincaCafe* quedan.

## Publicar una versión nueva (desarrollo)

```
android/publicar.sh 0.3.0
```
Agrega antes la sección `## v0.3.0` en `CHANGELOG.md` (serán las notas del Release). El script sube `versionCode`/`versionName`, compila el APK firmado, crea la etiqueta y el Release en GitHub.
Necesita JDK 17, el SDK de Android, `gh` autenticado y `android/keystore.properties` con la llave de firma
(la llave está fuera del repositorio; **sin ella no se pueden publicar actualizaciones que instalen encima**).

Ver [docs/ROADMAP.md](docs/ROADMAP.md).
