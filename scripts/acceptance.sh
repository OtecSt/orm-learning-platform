#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
project="learning-acceptance-$(date +%s)-$$"
env_file=$(mktemp)
export DB_PORT="${ACCEPTANCE_DB_PORT:-55439}"
export LEARNING_SUBNET="${ACCEPTANCE_SUBNET:-10.231.241.0/24}"
export PORT="${ACCEPTANCE_PORT:-18089}"
export BOOTSTRAP_ADMIN_EMAIL=admin@example.test
export BOOTSTRAP_ADMIN_PASSWORD
BOOTSTRAP_ADMIN_PASSWORD=$(openssl rand -hex 24)
export BASE_URL="http://localhost:$PORT"
printf 'DB_USER=learning\nDB_PASSWORD=%s\n' "$(openssl rand -hex 24)" > "$env_file"
compose() {
    docker compose -p "$project" --env-file "$env_file" "$@"
}
cleanup() {
    code=$?
    if ((code != 0)); then
        compose logs --tail=60 app >&2 || true
    fi
    compose down -v --remove-orphans >/dev/null 2>&1 || true
    rm -f "$env_file"
}
trap cleanup EXIT
compose up --build -d
ready=false
for ((attempt=0; attempt<90; attempt++)); do
    if curl -fsS -u "$BOOTSTRAP_ADMIN_EMAIL:$BOOTSTRAP_ADMIN_PASSWORD" "$BASE_URL/api/courses" 2>/dev/null | python3 -c 'import json,sys; assert json.load(sys.stdin)["totalElements"] > 0' 2>/dev/null; then
        ready=true
        break
    fi
    sleep 2
done
[[ "$ready" == true ]]
python3 scripts/smoke-test.py
