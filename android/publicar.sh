#!/usr/bin/env bash
# Uso: android/publicar.sh 0.3.0  — compila el APK firmado y lo publica como Release en GitHub.
set -euo pipefail
v="${1:?Indica la versión, ej: 0.3.0}"
cd "$(dirname "$0")"
[ -f keystore.properties ] || { echo "Falta keystore.properties (llave de firma)"; exit 1; }
[ -z "$(git status --porcelain)" ] || { echo "Hay cambios sin guardar en git"; exit 1; }
export JAVA_HOME="${JAVA_HOME_17:-$HOME/.local/share/mise/installs/java/temurin-17.0.21.1+2}"
code=$(( $(grep -oP 'versionCode = \K\d+' app/build.gradle.kts) + 1 ))
sed -i "s/versionCode = [0-9]*/versionCode = $code/; s/versionName = \"[^\"]*\"/versionName = \"$v\"/" app/build.gradle.kts
./gradlew -q assembleRelease
apk="app/build/outputs/apk/release/finca-cafe-$v.apk"
cp app/build/outputs/apk/release/app-release.apk "$apk"
git commit -qam "Versión $v" && git tag "v$v" && git push -q && git push -q origin "v$v"
# Notas de la versión: la sección "## v$v" de CHANGELOG.md (si existe)
notas=$(awk -v v="## v$v" '$0==v{f=1;next} /^## /{f=0} f' ../CHANGELOG.md 2>/dev/null || true)
if [ -n "$notas" ]; then
  gh release create "v$v" "$apk" --verify-tag --title "Pedacito de Cielo $v" --notes "$notas"
else
  gh release create "v$v" "$apk" --verify-tag --title "Pedacito de Cielo $v" --generate-notes
fi
echo "Publicado: v$v (versionCode $code)"
