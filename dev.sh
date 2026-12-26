#!/usr/bin/env bash
# Starts PostgreSQL, object storage, the backend, the web app and ComfyUI. Stop with Ctrl+C.
# Needs Docker, Java 25, Maven and Node 26+ (macOS: ./setup-mac.sh, which uses Colima). Run ./setup-comfy.sh once to get ComfyUI.
set -euo pipefail
cd "$(dirname "$0")"

# Homebrew's Java 25 is not on the PATH by itself.
for jdk in /opt/homebrew/opt/openjdk@25 /usr/local/opt/openjdk@25; do
  if [ -x "$jdk/libexec/openjdk.jdk/Contents/Home/bin/java" ]; then
    export JAVA_HOME="$jdk/libexec/openjdk.jdk/Contents/Home"
  fi
done

# On macOS the Docker engine is Colima, which does not start by itself after a reboot.
if [ "$(uname -s)" = Darwin ]; then
  command -v colima >/dev/null || { echo "Error: Colima is not installed. Run ./setup-mac.sh" >&2; exit 1; }
  colima status >/dev/null 2>&1 || colima start
  export DOCKER_CONTEXT=colima
fi

docker compose up -d --wait
[ -d web/node_modules ] || npm --prefix web ci

trap 'kill 0' EXIT

comfy_dir="${COMFY_DIR:-../ComfyUI}"
if [ -x "$comfy_dir/.venv/bin/python" ]; then
  comfy_dir="$(cd "$comfy_dir" && pwd)"
  export COMFY_INPUT_DIR="${COMFY_INPUT_DIR:-$comfy_dir/input}"
  export COMFY_OUTPUT_DIR="${COMFY_OUTPUT_DIR:-$comfy_dir/output}"
  gpu_flag=""
  # macOS has no use for ComfyUI's dynamic VRAM (it needs Nvidia or AMD) but still tries to load it and
  # warns. --highvram skips that; on Apple Silicon it changes nothing else, as memory is shared.
  if [ "$(uname -s)" = Darwin ]; then
    gpu_flag="--highvram"
  fi
  if [ "$(uname -s)" = Linux ] && ! command -v nvidia-smi >/dev/null; then
    gpu_flag="--cpu"
    export COMFY_TIMEOUT="${COMFY_TIMEOUT:-30m}"
  fi
  if curl -sf -o /dev/null http://localhost:8188/system_stats; then
    echo "ComfyUI is already running."
  else
    # --cache-classic keeps the models loaded between items. It also keeps the last job in memory,
    # photo included, until the next one starts or ComfyUI stops.
    (cd "$comfy_dir" && .venv/bin/python main.py --cache-classic $gpu_flag) &
  fi
else
  echo "ComfyUI is not installed, so items cannot be drawn. Run ./setup-comfy.sh"
fi
(cd backend && mvn -q spring-boot:run) &
npm --prefix web run dev &
wait
