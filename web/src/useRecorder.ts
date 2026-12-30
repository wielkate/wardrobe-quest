import { useEffect, useRef, useState } from "react";
import { transcribe } from "./api";

// A request to the stylist is short, and transcription is paid by the minute.
const LIMIT_MS = 60_000;

/** Records from the microphone until stopped, then hands over the words. */
export function useRecorder(onText: (text: string) => void, onError: (error: unknown) => void) {
  const [state, setState] = useState<"idle" | "starting" | "recording" | "writing">("idle");
  const recorder = useRef<MediaRecorder>(undefined);
  const gone = useRef(false);

  async function start() {
    setState("starting");
    try {
      const stream = await navigator.mediaDevices.getUserMedia({ audio: true });
      const release = () => stream.getTracks().forEach((track) => track.stop());
      if (gone.current) return release();
      const chunks: Blob[] = [];
      const recording = new MediaRecorder(stream);
      const timer = setTimeout(() => recording.stop(), LIMIT_MS);
      recording.ondataavailable = (event) => chunks.push(event.data);
      recording.onstop = async () => {
        clearTimeout(timer);
        release();
        if (gone.current) return;
        setState("writing");
        try {
          onText(await transcribe(new Blob(chunks, { type: recording.mimeType })));
        } catch (error) {
          onError(error);
        }
        setState("idle");
      };
      recording.start();
      recorder.current = recording;
      setState("recording");
    } catch (error) {
      setState("idle");
      onError(error);
    }
  }

  useEffect(() => {
    gone.current = false;
    return () => {
      gone.current = true;
      if (recorder.current?.state === "recording") recorder.current.stop();
    };
  }, []);

  return { state, start, stop: () => recorder.current?.stop() };
}
