import type { Item } from "./api";
import { CATEGORIES, type Category, DRAGGED_ITEM, layers, type Worn } from "./clothing";
import { Doll } from "./Doll";
import { Sparkles } from "./Sparkles";
import { arrowCategories, canFlip, flip, isComplete } from "./suggestion";

type Props = {
  base: string;
  worn: Worn;
  options: Item[];
  /** An outfit is waiting for an answer. */
  open: boolean;
  busy: boolean;
  /** What the doll has on is already saved. */
  saved: boolean;
  onWear: (worn: Worn) => void;
  onApprove: () => void;
  onReject: () => void;
  onSave: () => void;
  onDropItem: (id: string) => void;
  /** Changes with each outfit from the stylist; zero when there is nothing to play. */
  sparkle: number;
  onSparkled: () => void;
};

function label(category: Category): string {
  return CATEGORIES.find(({ id }) => id === category)!.label.toLowerCase();
}

/** The doll. While a suggestion is open, it has arrows to swap items and buttons to answer; otherwise a save button. */
export function DollStage({ base, worn, options, open, busy, saved, onWear, onApprove, onReject, onSave, onDropItem, sparkle, onSparkled }: Props) {
  return (
    <div className="middle">
      <div
        className="stage"
        // Cancelling dragover is what allows the drop.
        onDragOver={(event) => {
          if (event.dataTransfer.types.includes(DRAGGED_ITEM)) event.preventDefault();
        }}
        onDrop={(event) => {
          const id = event.dataTransfer.getData(DRAGGED_ITEM);
          if (!id) return;
          event.preventDefault();
          onDropItem(id);
        }}
      >
        <Doll base={base} layers={layers(worn).map((id) => `/api/items/${id}/image`)} />
        {sparkle > 0 && <Sparkles key={sparkle} onDone={onSparkled} />}
        {open &&
          arrowCategories(worn)
            .filter((category) => canFlip(worn, options, category))
            .map((category) => (
              <div key={category} className={`arrows ${category.toLowerCase()}`}>
                <button aria-label={`Previous ${label(category)}`} onClick={() => onWear(flip(worn, options, category, -1))}>
                  ‹
                </button>
                <button aria-label={`Next ${label(category)}`} onClick={() => onWear(flip(worn, options, category, 1))}>
                  ›
                </button>
              </div>
            ))}
      </div>
      {!open && (
        <div className="answer">
          <button className="primary" disabled={busy || saved || !isComplete(worn)} onClick={onSave}>
            {saved ? "♥ Saved" : "♥ Save outfit"}
          </button>
        </div>
      )}
      {open && (
        <div className="answer">
          <button className="reject" disabled={busy} onClick={onReject}>
            ✕ Reject
          </button>
          <button className="approve" disabled={busy || !isComplete(worn)} onClick={onApprove}>
            ♥ Approve
          </button>
        </div>
      )}
    </div>
  );
}
