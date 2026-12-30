# Wardrobe Quest

An AI wardrobe stylist built as a 2D dress-up game. Upload your clothes, let AI clean and tag them,
and approve the outfits a stylist suggests for your plans and the weather.

## Stack

Java 25, Spring Boot 4, Spring AI, PostgreSQL with pgvector, S3-compatible object storage,
TypeScript, React, PixiJS, Docker.

## Status

Phase 3: outfits.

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

## Quest 0

After registering, choose one of five ready-made dolls, or have one drawn from your own photo. You can change it later.

Drawing from a photo needs an [OpenRouter](https://openrouter.ai) key with credit, set before starting:

```sh
export OPENROUTER_API_KEY=...
./dev.sh
```

Without a key the photo option is hidden. ComfyUI must be running too: its SAM model removes the drawing's background.

The photo is sent to Google's image model through OpenRouter after the user confirms they are 18 or older, that the
photo is of them and that they agree to sending it. The backend never saves the photo, only the drawing, which is
deleted when the user picks a ready-made doll. The model is fixed in code because its safety filter cannot be turned
off. Each account gets five drawings. Google's API terms are for adults only, so do not offer the app to children.

## Wardrobe

Pick a category to see its items. New photos are added to the selected category. You can select several: they are
drawn one at a time, and waiting photos stay in the browser, so keep the page open. Click an item to put it on
the doll or take it off. You can also drag an item onto the doll. Layers from the body outwards: shoes, bottom, dress, top, outerwear, accessory.
A dress replaces the top and bottom.

## Tags

With an `OPENROUTER_API_KEY`, each new item is tagged: type, colors, material, pattern, seasons, weather,
style, formality and a description. The tags are columns of `clothing_item`, and the description's embedding
is stored with pgvector. Only the generated drawing and its description are sent, never the photo.
Press **Edit tags** on an item to correct them (`GET` and `PUT /api/items/{id}/tags`);
a changed description is embedded again.
If tagging fails, the item is kept without tags. Items added earlier or without a key stay untagged.
Each call's tokens and cost are logged.

| Variable | Default |
| --- | --- |
| `TAGGING_VISION_MODEL` | `google/gemini-3.5-flash-lite` |
| `TAGGING_EMBEDDING_MODEL` | `google/gemini-embedding-2` (must return 1536 numbers) |

`google/gemini-embedding-001` also works. Vectors from different models cannot be compared, so
`embedding_model` records which one made each.

## Weather

`PUT /api/location` with `{"city": "Warsaw"}` saves the best match for that name, and `GET /api/weather` gives today's
season, temperature band, rain and snow there. Type your city in the **Stylist suggests** panel.

Forecasts come from [Open-Meteo](https://open-meteo.com/) under CC BY 4.0, so the panel credits it.
Its free API is for non-commercial use only. The city name and its coordinates are sent to Open-Meteo.

## Outfit suggestions

`POST /api/outfits/suggestions` returns up to three outfits for today's weather, each with a reason. It needs a
saved city and `OPENROUTER_API_KEY`. Java first drops the items that do not suit the temperature, or the season
when an item has no temperature tags. The model then combines and ranks the rest, and any outfit that uses an
unknown item or is not complete is thrown away. When there is nothing to wear in a required category, the answer
names it under `missing` and no model is called.

Each candidate's id, category and tags and the day's weather are sent to OpenRouter. `OUTFIT_MODEL` changes the
model (default `google/gemini-3.5-flash-lite`). 

In the web app, press **Suggest an outfit** in the stylist panel. The doll puts it on, arrows beside her swap the
top, bottom, dress or shoes among the items that suit today, and **Approve** saves what she is wearing
(`POST /api/outfits`). **Reject** shows the next idea. The chat opens with a daily style challenge; **I'm in** asks the stylist to dress the doll for it. The streak counts days
in a row with a saved outfit. You can also type to the stylist, or press a quick reply such as **Warmer**.

`POST /api/chat` takes the conversation and the ids on the doll, and streams the reply as one JSON object per line: pieces of text, then sometimes an outfit.
The model can read the weather and the wardrobe and propose outfits; it cannot save or delete.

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
| `DOLL_DIR` | `../web/public/doll` |

The workflow is `backend/src/main/resources/comfy/flux2-klein-item.json` (API format). Its node IDs are
used by the backend, so keep them when you edit it.

### Privacy

The original photo is never saved to the database or object storage, and uploads never go to a temporary file.
The photo is held in memory and written only to ComfyUI's input folder, under a `wardrobe-` name.
The backend deletes it and ComfyUI's copy of the result after success or failure, removes the history entry,
and deletes leftover `wardrobe-` files when it starts. The workflow writes nothing to ComfyUI's temp folder.
Run one backend per ComfyUI, and do not expose ComfyUI to a network.

## Voice

With an `ELEVENLABS_API_KEY`, `POST /api/voice/transcription` turns a recording into text and `POST /api/voice/speech`
reads a text aloud. Recordings are sent to ElevenLabs and are not stored by the app. `ELEVENLABS_VOICE_ID` picks another
voice; the default is Jessica, a young and lively one.

In the chat, the microphone button writes what you say into the box, so you can correct it before sending. The
stylist's replies are read aloud unless the sound is off, and **Listen** plays one again.
