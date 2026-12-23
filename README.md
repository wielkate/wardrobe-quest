# Wardrobe Quest

An AI wardrobe stylist built as a 2D dress-up game. Upload your clothes, let AI clean and tag them,
and approve the outfits a stylist suggests for your plans and the weather.

## Stack

Java 25, Spring Boot 4, Spring AI, PostgreSQL with pgvector, S3-compatible object storage,
TypeScript, React, PixiJS, Docker.

## Status

Phase 1: foundation.

## Run locally

Needs Docker, Java 25, Maven and Node 26 or newer.

```sh
./dev.sh
```

- Web: http://localhost:5173
- Backend health: http://localhost:8080/actuator/health
- PostgreSQL: `localhost:5432`
- S3-compatible storage: `localhost:8333`

`docker compose down` stops the services and keeps the data.

## Wardrobe

Pick a category to see its items. New photos are added to the selected category. You can select several: they are
drawn one at a time, and waiting photos stay in the browser, so keep the page open. Click an item to put it on
the doll or take it off. Layers from the body outwards: shoes, bottom, dress, top, outerwear, accessory.
A dress replaces the top and bottom.

## ComfyUI (item generation)

Items are drawn by a local [ComfyUI](https://github.com/comfyanonymous/ComfyUI) server with FLUX.2 klein 4B.
The backend and ComfyUI must see the same input and output folders, so run them on one machine or mount the folders.

1. Install a current ComfyUI. It needs the `Flux2Scheduler` and `RemoveBackground` nodes.
   **No custom nodes are needed.**
2. Download the models:

   | File | Folder in `ComfyUI/models` |
   | --- | --- |
   | [flux-2-klein-4b-fp8.safetensors](https://huggingface.co/black-forest-labs/FLUX.2-klein-4b-fp8/resolve/main/flux-2-klein-4b-fp8.safetensors) | `diffusion_models` |
   | [qwen_3_4b.safetensors](https://huggingface.co/Comfy-Org/z_image_turbo/resolve/main/split_files/text_encoders/qwen_3_4b.safetensors) | `text_encoders` |
   | [flux2-vae.safetensors](https://huggingface.co/Comfy-Org/flux2-dev/resolve/main/split_files/vae/flux2-vae.safetensors) | `vae` |
   | [birefnet.safetensors](https://huggingface.co/Comfy-Org/BiRefNet/resolve/main/background_removal/birefnet.safetensors) | `background_removal` |

3. Start it with `python main.py --cache-none`, so photos do not stay in ComfyUI's memory cache.
   Keep the defaults for previews and assets (both off), and do not add `--enable-assets`.
4. Point the backend at it with environment variables:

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
Run one backend per ComfyUI, and do not expose ComfyUI to a network.
