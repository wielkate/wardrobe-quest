import { type ChatOutfit, type Message, readEvents } from "./chat";
import type { Category } from "./clothing";
import type { DollModel } from "./dolls";
import type { Suggestions } from "./suggestion";
import { EMPTY_TAGS, type Tags } from "./tags";
import type { Conditions, Place } from "./weather";

export type Item = { id: string; category: Category };

export type SavedOutfit = { id: string; createdAt: string; items: Item[]; available: boolean };

export class ApiError extends Error {
  constructor(
    readonly status: number,
    readonly detail?: string,
  ) {
    super(`Request failed with status ${status}`);
  }
}

export function csrfToken(cookies: string): string | undefined {
  const match = cookies.match(/(?:^|;\s*)XSRF-TOKEN=([^;]+)/);
  return match ? decodeURIComponent(match[1]) : undefined;
}

async function request(path: string, init: RequestInit = {}): Promise<Response> {
  const response = await fetch(path, init);
  if (!response.ok) {
    // The backend explains some failures in a problem detail.
    const problem = await response.json().catch(() => null);
    throw new ApiError(response.status, problem?.detail);
  }
  return response;
}

async function change(path: string, method: "POST" | "PUT" | "DELETE", body?: BodyInit, type?: string) {
  if (!csrfToken(document.cookie)) {
    // Any response sets the token cookie, including a 401.
    await fetch("/api/auth/me");
  }
  const headers: Record<string, string> = { "X-XSRF-TOKEN": csrfToken(document.cookie) ?? "" };
  if (type) {
    headers["Content-Type"] = type;
  }
  return request(path, { method, body, headers });
}

export async function currentEmail(): Promise<string> {
  const response = await request("/api/auth/me");
  return (await response.json()).email;
}

export async function register(email: string, password: string) {
  await change("/api/auth/register", "POST", JSON.stringify({ email, password }), "application/json");
}

export async function logIn(email: string, password: string) {
  await change("/api/auth/login", "POST", new URLSearchParams({ email, password }));
}

export async function logOut() {
  await change("/api/auth/logout", "POST");
}

/** model is null until the user has finished quest 0. */
export type DollState = { model: DollModel | null; photoDoll: boolean; photoAvailable: boolean };

export async function dollState(): Promise<DollState> {
  return (await request("/api/doll")).json();
}

/** Sends the three consents with the photo; the backend refuses without them. */
export async function drawPhotoDoll(file: File) {
  const form = new FormData();
  form.append("adult", "true");
  form.append("ownPhoto", "true");
  form.append("consent", "true");
  form.append("file", file);
  await change("/api/doll/photo", "POST", form);
}

export async function chooseDoll(model: DollModel) {
  await change("/api/doll", "PUT", JSON.stringify({ model }), "application/json");
}

export async function listItems(): Promise<Item[]> {
  return (await request("/api/items")).json();
}

export async function uploadItem(category: Category, file: File) {
  const form = new FormData();
  form.append("category", category);
  form.append("file", file);
  await change("/api/items", "POST", form);
}

export async function deleteItem(id: string) {
  await change(`/api/items/${id}`, "DELETE");
}

export async function getTags(id: string): Promise<Tags> {
  const response = await request(`/api/items/${id}/tags`);
  // 204: the item has no tags yet.
  return response.status === 204 ? EMPTY_TAGS : response.json();
}

export async function saveTags(id: string, tags: Tags) {
  await change(`/api/items/${id}/tags`, "PUT", JSON.stringify(tags), "application/json");
}

/** null until the user has typed a city. */
export async function getPlace(): Promise<Place | null> {
  const response = await request("/api/location");
  return response.status === 204 ? null : response.json();
}

export async function savePlace(city: string): Promise<Place> {
  const response = await change("/api/location", "PUT", JSON.stringify({ city }), "application/json");
  return response.json();
}

export async function getWeather(): Promise<Conditions> {
  return (await request("/api/weather")).json();
}

export async function suggestOutfits(): Promise<Suggestions> {
  return (await change("/api/outfits/suggestions", "POST")).json();
}

export async function saveOutfit(itemIds: string[]) {
  await change("/api/outfits", "POST", JSON.stringify({ itemIds }), "application/json");
}

export async function listOutfits(): Promise<SavedOutfit[]> {
  return (await request("/api/outfits")).json();
}

export async function deleteOutfit(id: string) {
  await change(`/api/outfits/${id}`, "DELETE");
}

/** The last turn is the user's new message. The reply arrives piece by piece, the outfit at its end. */
export async function sendChat(turns: Message[], worn: string[], onText: (piece: string) => void): Promise<ChatOutfit> {
  const response = await change("/api/chat", "POST", JSON.stringify({ turns, worn }), "application/json");
  let outfit: ChatOutfit | undefined;
  await readEvents(response.body!, (event) => {
    if (event.type === "text") onText(event.text);
    if (event.type === "done") outfit = event.outfit;
  });
  // No closing line: the reply failed or broke off.
  if (outfit === undefined) throw new ApiError(502, "The stylist is unavailable. Try later.");
  return outfit;
}

/** The words in a recording. */
export async function transcribe(audio: Blob): Promise<string> {
  const form = new FormData();
  form.append("audio", audio, "speech");
  return (await (await change("/api/voice/transcription", "POST", form)).json()).text;
}

/** The text read aloud, as MP3. */
export async function speak(text: string): Promise<Blob> {
  return (await change("/api/voice/speech", "POST", JSON.stringify({ text }), "application/json")).blob();
}
