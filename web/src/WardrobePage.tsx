import { type ChangeEvent, useEffect, useState } from "react";
import { ApiError, deleteItem, type Item, listItems, logOut, uploadItem } from "./api";
import { Doll } from "./Doll";

function message(error: unknown): string {
  const status = error instanceof ApiError ? error.status : 0;
  if (status === 413) return "This photo is larger than 10 MB.";
  if (status === 415) return "Use a JPEG, PNG or WebP photo.";
  return "Something went wrong. Try again.";
}

export function WardrobePage({ email, onLogout }: { email: string; onLogout: () => void }) {
  const [items, setItems] = useState<Item[]>([]);
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  async function run(action: () => Promise<void>) {
    setBusy(true);
    setError("");
    try {
      await action();
      setItems(await listItems());
    } catch (failure) {
      setError(message(failure));
    } finally {
      setBusy(false);
    }
  }

  useEffect(() => {
    listItems().then(setItems, (failure) => setError(message(failure)));
  }, []);

  function upload(event: ChangeEvent<HTMLInputElement>) {
    const file = event.target.files?.[0];
    event.target.value = "";
    if (file) run(() => uploadItem(file));
  }

  return (
    <main className="wardrobe">
      <header>
        <h1>Wardrobe Quest</h1>
        <div>
          {email} <button onClick={() => logOut().then(onLogout, (failure) => setError(message(failure)))}>Log out</button>
        </div>
      </header>
      <section className="panel">
        <h2>Stylist suggests</h2>
        <p>Outfit suggestions are coming in a later update. Start by adding photos of your clothes.</p>
      </section>
      <div className="stage">
        <Doll />
      </div>
      <section className="panel">
        <h2>Your wardrobe</h2>
        {error && <p role="alert">{error}</p>}
        {items.length === 0 && <p>No clothes yet.</p>}
        <ul className="items">
          {items.map((item) => (
            <li key={item.id}>
              <img src={`/api/items/${item.id}/image`} alt="Clothing item" />
              <button
                disabled={busy}
                onClick={() => window.confirm("Delete this item?") && run(() => deleteItem(item.id))}
              >
                Delete
              </button>
            </li>
          ))}
        </ul>
        <label className="upload">
          {busy ? "Working…" : "+ Add a photo"}
          <input type="file" accept="image/jpeg,image/png,image/webp" disabled={busy} onChange={upload} />
        </label>
      </section>
    </main>
  );
}
