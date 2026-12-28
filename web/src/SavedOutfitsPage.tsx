import { useEffect, useState } from "react";
import { deleteOutfit, listOutfits, type SavedOutfit } from "./api";
import { layers } from "./clothing";
import { Doll } from "./Doll";
import { wear } from "./suggestion";

const DAY = new Intl.DateTimeFormat("en-GB", { weekday: "short", day: "numeric", month: "short" });

type CardProps = {
  outfit: SavedOutfit;
  base: string;
  disabled: boolean;
  onWear: () => void;
  onDelete: () => void;
};

/** An outfit that lost an item is greyed out and can only be deleted. */
export function OutfitCard({ outfit, base, disabled, onWear, onDelete }: CardProps) {
  return (
    <li className={outfit.available ? "outfit" : "outfit unavailable"}>
      <div className="preview">
        <Doll base={base} layers={layers(wear(outfit.items)).map((id) => `/api/items/${id}/image`)} />
        {!outfit.available && <span className="stamp">Unavailable</span>}
      </div>
      <span>{DAY.format(new Date(outfit.createdAt))}</span>
      <div className="row">
        <button className="primary" disabled={disabled || !outfit.available} onClick={onWear}>
          Wear
        </button>
        <button disabled={disabled} onClick={onDelete}>
          Delete
        </button>
      </div>
    </li>
  );
}

type Props = {
  base: string;
  onWear: (outfit: SavedOutfit) => void;
  onDelete: (outfit: SavedOutfit) => void;
};

export function SavedOutfitsPage({ base, onWear, onDelete }: Props) {
  // undefined while loading.
  const [outfits, setOutfits] = useState<SavedOutfit[]>();
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const failed = () => setError("Something went wrong. Try again.");

  useEffect(() => {
    listOutfits().then(setOutfits, failed);
  }, []);

  async function remove(outfit: SavedOutfit) {
    setBusy(true);
    setError("");
    try {
      await deleteOutfit(outfit.id);
      onDelete(outfit);
      setOutfits(await listOutfits());
    } catch {
      failed();
    } finally {
      setBusy(false);
    }
  }

  return (
    <section className="panel saved">
      <h2>Saved outfits</h2>
      {error && <p role="alert">{error}</p>}
      {outfits?.length === 0 && <p>No saved outfits yet.</p>}
      <ul className="outfits">
        {outfits?.map((outfit) => (
          <OutfitCard
            key={outfit.id}
            outfit={outfit}
            base={base}
            disabled={busy}
            onWear={() => onWear(outfit)}
            onDelete={() => remove(outfit)}
          />
        ))}
      </ul>
    </section>
  );
}
