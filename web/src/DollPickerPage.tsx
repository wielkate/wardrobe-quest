import { useState } from "react";
import { chooseDoll, type DollState } from "./api";
import { DOLLS, type DollModel, PHOTO_DOLL_IMAGE } from "./dolls";
import { PhotoDollForm } from "./PhotoDollForm";

type Props = { state: DollState; onChosen: (model: DollModel) => void };

/** Quest 0: the user picks a doll before reaching the wardrobe. */
export function DollPickerPage({ state, onChosen }: Props) {
  const [selected, setSelected] = useState<DollModel | undefined>(state.model ?? undefined);
  // Grows with every new drawing, so the browser loads it again.
  const [drawing, setDrawing] = useState(state.photoDoll ? 1 : 0);
  const [drawingOpen, setDrawingOpen] = useState(false);
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  async function confirm(model: DollModel) {
    setBusy(true);
    setError("");
    try {
      await chooseDoll(model);
      onChosen(model);
    } catch {
      setError("Something went wrong. Try again.");
      setBusy(false);
    }
  }

  return (
    <main className="picker">
      <h1>Quest 0: choose your doll</h1>
      <div className="choices" role="group" aria-label="Doll">
        {DOLLS.map(({ id, label, image }) => (
          <button key={id} aria-pressed={id === selected} onClick={() => { setSelected(id); setDrawingOpen(false); }}>
            <img src={image} alt="" />
            {label}
          </button>
        ))}
        {(state.photoAvailable || drawing > 0) && (
          <button
            aria-pressed={selected === "PHOTO"}
            onClick={() => {
              setSelected(drawing > 0 ? "PHOTO" : undefined);
              setDrawingOpen(state.photoAvailable);
            }}
          >
            {drawing > 0 ? <img src={`${PHOTO_DOLL_IMAGE}?v=${drawing}`} alt="" /> : <span className="placeholder">+</span>}
            My photo
          </button>
        )}
      </div>
      {drawingOpen && (
        <PhotoDollForm
          onDrawn={() => {
            setDrawing((current) => current + 1);
            setSelected("PHOTO");
          }}
        />
      )}
      {error && <p role="alert">{error}</p>}
      <button className="primary" disabled={busy || !selected} onClick={() => selected && confirm(selected)}>
        Start playing
      </button>
    </main>
  );
}
