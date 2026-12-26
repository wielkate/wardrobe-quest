#!/usr/bin/env bash
# Installs ComfyUI and the models used to draw clothing items. Terminal only, safe to run again.
# Works on macOS (Apple Silicon) and Linux. On Windows, run it inside WSL.
# Installs next to this repository (../ComfyUI). Set COMFY_DIR to use another folder.
set -euo pipefail
cd "$(dirname "$0")"

comfy_dir="${COMFY_DIR:-../ComfyUI}"

fail() {
  echo "Error: $1" >&2
  exit 1
}

command -v git >/dev/null || fail "git is not installed."
command -v curl >/dev/null || fail "curl is not installed."

python=""
for candidate in python3.13 python3.12 python3.11 python3.10 python3; do
  if command -v "$candidate" >/dev/null &&
    "$candidate" -c 'import sys; sys.exit(not (3, 10) <= sys.version_info[:2] <= (3, 13))'; then
    python="$candidate"
    break
  fi
done
[ -n "$python" ] || fail "Python 3.10 to 3.13 is needed. macOS: brew install python@3.13. Ubuntu: sudo apt install python3 python3-venv."

case "$(uname -s) $(uname -m)" in
  "Darwin arm64") torch_index="" ;;
  "Darwin "*) fail "Intel Macs are not supported by current PyTorch." ;;
  Linux*)
    if command -v nvidia-smi >/dev/null; then
      torch_index="https://download.pytorch.org/whl/cu130"
    else
      torch_index="https://download.pytorch.org/whl/cpu"
      echo "No NVIDIA GPU found. Installing the CPU version: drawing one item can take many minutes."
    fi
    ;;
  *) fail "Use macOS or Linux (on Windows, WSL)." ;;
esac

echo "==> ComfyUI in $comfy_dir"
[ -f "$comfy_dir/main.py" ] || git clone --depth 1 https://github.com/comfyanonymous/ComfyUI "$comfy_dir"

echo "==> Python packages"
[ -x "$comfy_dir/.venv/bin/python" ] || "$python" -m venv "$comfy_dir/.venv"
pip() {
  "$comfy_dir/.venv/bin/python" -m pip "$@"
}
pip install --upgrade pip
if [ -n "$torch_index" ]; then
  pip install torch torchvision torchaudio --index-url "$torch_index"
else
  pip install torch torchvision torchaudio
fi
pip install -r "$comfy_dir/requirements.txt"

# Downloads into a .part file, so an interrupted download resumes on the next run.
download() {
  local file="$comfy_dir/models/$1/${2##*/}"
  if [ -f "$file" ]; then
    echo "Already there: ${2##*/}"
    return
  fi
  mkdir -p "$(dirname "$file")"
  curl --fail --location --continue-at - --output "$file.part" "https://huggingface.co/$2" ||
    fail "Download of ${2##*/} stopped. Run the script again to resume."
  mv "$file.part" "$file"
}

echo "==> Models (several GB, this takes a while)"
download diffusion_models black-forest-labs/FLUX.2-klein-4b-fp8/resolve/main/flux-2-klein-4b-fp8.safetensors
download text_encoders Comfy-Org/z_image_turbo/resolve/main/split_files/text_encoders/qwen_3_4b.safetensors
download vae Comfy-Org/flux2-dev/resolve/main/split_files/vae/flux2-vae.safetensors
download background_removal Comfy-Org/BiRefNet/resolve/main/background_removal/birefnet.safetensors

echo "Done. Start everything with ./dev.sh"
