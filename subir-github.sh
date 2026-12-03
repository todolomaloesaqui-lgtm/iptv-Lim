#!/data/data/com.termux/files/usr/bin/bash
# Uso: bash subir-github.sh "mensaje del commit"
# Ejecútalo DENTRO de la carpeta de tu proyecto (donde está .git)
set -e
pkg install -y git >/dev/null 2>&1 || true
MSG="${1:-Actualización LUMIO}"
git add -A
git commit -m "$MSG" || echo "Nada nuevo que commitear"
git push origin HEAD
