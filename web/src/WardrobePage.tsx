import { type ChangeEvent, useEffect, useState } from "react";
import { ApiError, deleteItem, type Item, listItems, logOut, uploadItem } from "./api";
import { CATEGORIES, type Category, layers, takeOff, toggle, type Worn } from "./clothing";
import { Doll } from "./Doll";
import { ItemGrid } from "./ItemGrid";

function message(error: unknown): string {
  const status = error instanceof ApiError ? error.status : 0;
  if (status === 413) return "This photo is larger than 10 MB.";
  if (status === 415) return "Use a JPEG, PNG or WebP photo.";
  if (error instanceof ApiError && [502, 503, 504].includes(status) && error.detail) return error.detail;
  return "Something went wrong. Try again.";
}

export function WardrobePage({ email, onLogout }: { email: string; onLogout: () => void }) {
  const [items, setItems] = useState<Item[]>([]);
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const [category, setCategory] = useState<Category>("TOP");
  const [generating, setGenerating] = useState<Category | null>(null);
  const [worn, setWorn] = useState<Worn>({});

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
    if (!file) return;
    setGenerating(category);
    // The loading card stays until the new item is in the list.
    run(() => uploadItem(category, file)).finally(() => setGenerating(null));
  }

  function remove(id: string) {
    if (!window.confirm("Delete this item?")) return;
    run(async () => {
      await deleteItem(id);
      setWorn((current) => takeOff(current, id));
    });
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
        <Doll layers={layers(worn).map((id) => `/api/items/${id}/image`)} />
      </div>
      <section className="panel">
        <h2>Your wardrobe</h2>
        {error && <p role="alert">{error}</p>}
        <div className="categories" role="group" aria-label="Category">
          {CATEGORIES.map(({ id, label }) => (
            <button key={id} aria-pressed={id === category} onClick={() => setCategory(id)}>
              {label}
            </button>
          ))}
        </div>
        <label className="upload">
          {generating ? "Working…" : "+ Add a photo"}
          <input type="file" accept="image/jpeg,image/png,image/webp" disabled={busy} onChange={upload} />
        </label>
        <ItemGrid
          items={items}
          category={category}
          worn={worn}
          generating={generating}
          disabled={busy}
          onWear={(item) => setWorn((current) => toggle(current, item.category, item.id))}
          onDelete={(item) => remove(item.id)}
        />
      </section>
    </main>
  );
}
