import { useState } from "react";
import { chooseDoll } from "./api";
import { DOLLS, type DollModel } from "./dolls";

type Props = { onChosen: (model: DollModel) => void };

/** Quest 0: the user picks a doll before reaching the wardrobe. */
export function DollPickerPage({ onChosen }: Props) {
  const [selected, setSelected] = useState<DollModel>();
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
          <button key={id} aria-pressed={id === selected} onClick={() => setSelected(id)}>
            <img src={image} alt="" />
            {label}
          </button>
        ))}
      </div>
      {error && <p role="alert">{error}</p>}
      <button className="primary" disabled={busy || !selected} onClick={() => selected && confirm(selected)}>
        Start playing
      </button>
    </main>
  );
}
