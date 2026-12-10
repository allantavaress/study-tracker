#!/usr/bin/env bash
# Backup do banco: um pg_dump compactado logo ao subir e depois a cada BACKUP_INTERVAL_SECONDS
# (padrao: 1 dia). Apaga os arquivos com mais de BACKUP_KEEP_DAYS dias.
# Os arquivos ficam em deploy/backups/ no servidor. Copie-os para fora do servidor de vez em quando!
set -uo pipefail

mkdir -p /backups
while true; do
  file="/backups/study_tracker_$(date +%Y-%m-%d_%H%M).sql.gz"
  if pg_dump --no-owner --no-privileges | gzip > "${file}.tmp"; then
    mv "${file}.tmp" "${file}"
    echo "$(date -Iseconds) backup ok: ${file} ($(du -h "${file}" | cut -f1))"
  else
    rm -f "${file}.tmp"
    echo "$(date -Iseconds) ERRO: backup falhou" >&2
  fi
  find /backups -name 'study_tracker_*.sql.gz' -mtime +"${BACKUP_KEEP_DAYS:-14}" -delete
  sleep "${BACKUP_INTERVAL_SECONDS:-86400}"
done
