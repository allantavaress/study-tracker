#!/usr/bin/env bash
# Restaura um backup gerado pelo servico "backup" (APAGA os dados atuais do banco).
# Uso, nesta pasta:  ./restore.sh backups/study_tracker_2026-12-10_0300.sql.gz
set -euo pipefail

file="${1:?Informe o arquivo .sql.gz do backup}"
[ -f "$file" ] || { echo "Arquivo nao encontrado: $file" >&2; exit 1; }

set -a; source .env; set +a
DB="${POSTGRES_DB:-study_tracker}"
USER_NAME="${POSTGRES_USER:-study}"

read -r -p "Isto APAGA os dados atuais e restaura '$file'. Digite RESTAURAR para continuar: " answer
[ "$answer" = "RESTAURAR" ] || { echo "Cancelado."; exit 1; }

docker compose stop api
docker compose exec -T db psql -v ON_ERROR_STOP=1 -U "$USER_NAME" -d "$DB" \
  -c 'DROP SCHEMA public CASCADE; CREATE SCHEMA public;'
gunzip -c "$file" | docker compose exec -T db psql -v ON_ERROR_STOP=1 -U "$USER_NAME" -d "$DB"
docker compose start api
echo "Backup restaurado."
