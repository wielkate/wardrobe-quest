import type { Item } from "./api";
import { CATEGORIES, type Category, type Worn } from "./clothing";
import { Thumbnail } from "./Thumbnail";

type Props = {
  items: Item[];
  category: Category;
  worn: Worn;
  generating: Category | null;
  disabled: boolean;
  onWear: (item: Item) => void;
  onDelete: (item: Item) => void;
};

/** The items of the selected category only, with a loading card while one of them is being drawn. */
export function ItemGrid({ items, category, worn, generating, disabled, onWear, onDelete }: Props) {
  const label = CATEGORIES.find(({ id }) => id === category)!.label;
  const shown = items.filter((item) => item.category === category);
  const loading = generating === category;

  return (
    <>
      {shown.length === 0 && !loading && <p>Nothing in {label} yet.</p>}
      <ul className="items">
        {loading && (
          <li className="loading-card" role="status">
            <span className="spinner" />
            Drawing your item…
          </li>
        )}
        {shown.map((item) => {
          const wearing = worn[category] === item.id;
          return (
            <li key={item.id}>
              <button className="wear" aria-pressed={wearing} onClick={() => onWear(item)}>
                <Thumbnail src={`/api/items/${item.id}/image`} alt={label} />
                {wearing ? "Take off" : "Put on"}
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
