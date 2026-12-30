import type { Item } from "./api";
import { CATEGORIES, type Category, DRAGGED_ITEM, type Worn } from "./clothing";
import { Thumbnail } from "./Thumbnail";
import type { Upload } from "./uploadQueue";

type Props = {
  items: Item[];
  category: Category;
  worn: Worn;
  uploads: Upload[];
  disabled: boolean;
  onWear: (item: Item) => void;
  onDelete: (item: Item) => void;
  onEdit: (item: Item) => void;
  onCancel: (upload: Upload) => void;
};

/** The items of the selected category only, after a card for each of its queued photos. */
export function ItemGrid({ items, category, worn, uploads, disabled, onWear, onDelete, onEdit, onCancel }: Props) {
  const label = CATEGORIES.find(({ id }) => id === category)!.label;
  const shown = items.filter((item) => item.category === category);
  const queued = uploads.filter((upload) => upload.category === category);

  return (
    <>
      {shown.length === 0 && queued.length === 0 && <p>Nothing in {label} yet.</p>}
      <ul className="items">
        {queued.map((upload) => {
          const { key, file, active } = upload;
          return (
          <li key={`upload-${key}`} className={active ? "queued active" : "queued"}>
            {active && <span className="spinner" />}
            <span role="status">{active ? "Drawing…" : "Waiting"}</span>
            <span className="file-name">{file.name}</span>
            {!active && (
              <button className="delete" aria-label={`Cancel ${file.name}`} title="Cancel" onClick={() => onCancel(upload)}>
                ×
              </button>
            )}
          </li>
          );
        })}
        {shown.map((item) => {
          const wearing = worn[category] === item.id;
          return (
            <li key={item.id}>
              <button
                className="wear"
                aria-pressed={wearing}
                draggable
                onDragStart={(event) => event.dataTransfer.setData(DRAGGED_ITEM, item.id)}
                onClick={() => onWear(item)}
              >
                <Thumbnail src={`/api/items/${item.id}/image`} alt={label} />
                {wearing ? "Take off" : "Put on"}
              </button>
              <button className="edit" onClick={() => onEdit(item)}>
                ✎ Edit tags
              </button>
              <button className="delete" aria-label="Delete" title="Delete" disabled={disabled} onClick={() => onDelete(item)}>
                ×
              </button>
            </li>
          );
        })}
      </ul>
    </>
  );
}
