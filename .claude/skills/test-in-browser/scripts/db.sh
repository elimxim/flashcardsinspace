#!/usr/bin/env bash
# Runs one read-only query on the dev database: db.sh "select ..."
set -euo pipefail
docker exec -i -e PGOPTIONS="-c default_transaction_read_only=on" flashcardsinspace-db \
  sh -c 'psql -U "$POSTGRES_USER" -d flashcardsinspace -P pager=off -v ON_ERROR_STOP=1' <<<"$1"
