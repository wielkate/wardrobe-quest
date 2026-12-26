#!/usr/bin/env bash
# Installs what is missing to run Wardrobe Quest on macOS. Safe to run again.
# Uses Homebrew, and Colima instead of Docker Desktop, so everything stays in the terminal.
# ComfyUI and its models are separate: ./setup-comfy.sh
set -euo pipefail

fail() {
  echo "Error: $1" >&2
  exit 1
}

found() {
  echo "Already installed: $1"
}

[ "$(uname -s)" = Darwin ] || fail "This script is for macOS."

load_brew() {
  local brew
  for brew in /opt/homebrew/bin/brew /usr/local/bin/brew; do
    if [ -x "$brew" ]; then
      eval "$("$brew" shellenv)"
      return
    fi
  done
}

command -v brew >/dev/null || load_brew
if command -v brew >/dev/null; then
  found Homebrew
else
  echo "==> Homebrew (it may ask for your password)"
  /bin/bash -c "$(curl -fsSL https://raw.githubusercontent.com/Homebrew/install/HEAD/install.sh)"
  load_brew
  command -v brew >/dev/null || fail "Homebrew was not installed."
  echo "To use brew in new terminals, run the 'Next steps' lines printed above."
fi

# Java 25, from Homebrew or any other installer.
is_jdk25() {
  [ -x "$1/bin/java" ] && "$1/bin/java" -version 2>&1 | grep -q 'version "25'
}

if is_jdk25 "$(brew --prefix)/opt/openjdk@25/libexec/openjdk.jdk/Contents/Home" ||
  is_jdk25 "${JAVA_HOME:-}" ||
  is_jdk25 "$(/usr/libexec/java_home -v 25 2>/dev/null || true)"; then
  found "Java 25"
else
  brew install openjdk@25
fi

if command -v mvn >/dev/null; then found Maven; else brew install maven; fi

node_is_new_enough() {
  command -v node >/dev/null && [ "$(node -p 'process.versions.node.split(".")[0]')" -ge 26 ]
}

if node_is_new_enough; then
  found "Node $(node -v)"
else
  if brew list node >/dev/null 2>&1; then brew upgrade node; else brew install node; fi
  hash -r
  node_is_new_enough || fail "An older Node comes first on your PATH (nvm?). Switch it to Node 26 or newer."
fi

python_for_comfy() {
  local candidate
  for candidate in python3.13 python3.12 python3.11 python3.10 python3; do
    command -v "$candidate" >/dev/null &&
      "$candidate" -c 'import sys; sys.exit(not (3, 10) <= sys.version_info[:2] <= (3, 13))' && return 0
  done
  return 1
}

if python_for_comfy; then found "Python for ComfyUI"; else brew install python@3.13; fi

if command -v docker >/dev/null; then found "Docker command"; else brew install docker; fi

if docker compose version >/dev/null 2>&1; then
  found "Docker Compose"
else
  brew install docker-compose
  mkdir -p "$HOME/.docker/cli-plugins"
  ln -sfn "$(brew --prefix)/lib/docker/cli-plugins/docker-compose" "$HOME/.docker/cli-plugins/docker-compose"
fi

# Colima runs the Docker engine.
if command -v colima >/dev/null; then found Colima; else brew install colima; fi
colima status >/dev/null 2>&1 || colima start
DOCKER_CONTEXT=colima docker info >/dev/null 2>&1 || fail "Docker cannot reach Colima. Check 'colima status'."

echo "Done. Start the app with ./dev.sh"
