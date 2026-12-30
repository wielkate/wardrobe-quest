import { ApiError } from "./api";

export function voiceError(error: unknown): string {
  if (error instanceof DOMException && error.name === "NotAllowedError") {
    return "The browser is not letting the app use the microphone or play sound.";
  }
  if (error instanceof ApiError && error.status === 503) return "Voice needs an ElevenLabs key on the server.";
  if (error instanceof ApiError && error.detail) return error.detail;
  return "Voice did not work. Try again.";
}
