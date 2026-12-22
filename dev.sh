#!/usr/bin/env bash
# Starts PostgreSQL, object storage, the backend and the web app. Stop with Ctrl+C.
# Needs Docker, Java 25, Maven and Node 22.12+.
set -euo pipefail
cd "$(dirname "$0")"

docker compose up -d --wait
[ -d web/node_modules ] || npm --prefix web ci

trap 'kill 0' EXIT
(cd backend && mvn -q spring-boot:run) &
npm --prefix web run dev &
wait
