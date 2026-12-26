# Wardrobe Quest

An AI wardrobe stylist built as a 2D dress-up game. Upload your clothes, let AI clean and tag them,
and approve the outfits a stylist suggests for your plans and the weather.

## Stack

Java 25, Spring Boot 4, Spring AI, PostgreSQL with pgvector, S3-compatible object storage,
TypeScript, React, PixiJS, Docker.

## Status

Phase 1: foundation.

## Run locally

Needs Docker, Java 25, Maven and Node 26 or newer. On macOS, Docker runs on
[Colima](https://github.com/abiosoft/colima), not Docker Desktop. This installs whatever is missing:

```sh
./setup-mac.sh
```

```sh
./dev.sh
```

- Web: http://localhost:5173
- Backend health: http://localhost:8080/actuator/health
- PostgreSQL: `localhost:5432`
- S3-compatible storage: `localhost:8333`

On macOS, `dev.sh` starts Colima if it is not running.

`docker compose down` stops the services and keeps the data. On macOS, `colima stop` also shuts down Colima.

## Wardrobe

Pick a category to see its items. New photos are added to the selected category. You can select several: they are
drawn one at a time, and waiting photos stay in the browser, so keep the page open. Click an item to put it on
the doll or take it off. Layers from the body outwards: shoes, bottom, dress, top, outerwear, accessory.
A dress replaces the top and bottom.

## ComfyUI (item generation)

Items are drawn fitted to the doll by a local [ComfyUI](https://github.com/comfyanonymous/ComfyUI) server with FLUX.2 klein 4B.
The backend and ComfyUI must see the same input and output folders, so run them on one machine or mount the folders.

Set it up once from the terminal (macOS with Apple Silicon, or Linux; on Windows use WSL):

```sh
./setup-comfy.sh
./dev.sh
```

`setup-comfy.sh` installs ComfyUI into `../ComfyUI` with its own Python environment and downloads the models.
It needs git, curl, Python 3.10 to 3.13 and plenty of free disk space (plan for about 20 GB).
An NVIDIA GPU or Apple Silicon is strongly recommended; on a CPU one item can take many minutes.
`dev.sh` then starts ComfyUI together with the app. Both scripts accept `COMFY_DIR` for another folder,
such as one on an external drive.

No custom nodes are needed. The models are FLUX.2 klein 4B (draws the item), its text encoder and VAE,
and SAM 3.1 (cuts the item out of the dressed doll, runs locally, free under Meta's SAM license).

The backend reads these environment variables:

| Variable | Default |
| --- | --- |
| `COMFY_URL` | `http://localhost:8188` |
| `COMFY_INPUT_DIR` | `../../ComfyUI/input` (relative to `backend/`) |
| `COMFY_OUTPUT_DIR` | `../../ComfyUI/output` |
| `COMFY_TIMEOUT` | `3m` |
| `DOLL_BASE` | `../web/public/doll/base.png` |

The workflow is `backend/src/main/resources/comfy/flux2-klein-item.json` (API format). Its node IDs are
used by the backend, so keep them when you edit it.

### Privacy

The original photo is never saved to the database or object storage, and uploads never go to a temporary file.
The photo is held in memory and written only to ComfyUI's input folder, under a `wardrobe-` name.
The backend deletes it and ComfyUI's copy of the result after success or failure, removes the history entry,
and deletes leftover `wardrobe-` files when it starts. The workflow writes nothing to ComfyUI's temp folder.
To draw faster, `dev.sh` keeps the models loaded, so the last photo also stays in ComfyUI's memory (not on disk)
until the next item is drawn or ComfyUI stops.
Run one backend per ComfyUI, and do not expose ComfyUI to a network.
