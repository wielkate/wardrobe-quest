import { type FormEvent, useEffect, useRef, useState } from "react";
import { getTags, saveTags } from "./api";
import { TagForm } from "./TagForm";
import type { Tags } from "./tags";

type Props = { itemId: string; onClose: () => void };

/** Loads one item's tags and saves the user's corrections. */
export function TagDialog({ itemId, onClose }: Props) {
  const dialog = useRef<HTMLDialogElement>(null);
  const [tags, setTags] = useState<Tags>();
  const [error, setError] = useState("");
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    dialog.current?.showModal();
    getTags(itemId).then(setTags, () => setError("The tags could not be loaded. Close and try again."));
  }, [itemId]);

  // Closing the element itself returns the focus; its close event then calls onClose.
  const close = () => dialog.current?.close();

  async function save(event: FormEvent) {
    event.preventDefault();
    if (!tags) return;
    setSaving(true);
    setError("");
    try {
      await saveTags(itemId, tags);
      close();
    } catch {
      setError("The tags could not be saved. Try again.");
      setSaving(false);
    }
  }

  return (
    <dialog ref={dialog} className="panel tag-dialog" aria-labelledby="tag-dialog-title" onClose={onClose}>
      <h2 id="tag-dialog-title">Edit tags</h2>
      {error && <p role="alert">{error}</p>}
      {!tags && !error && <p>Loading…</p>}
      <form onSubmit={save}>
        {tags && <TagForm tags={tags} onChange={setTags} />}
        <div className="actions">
          <button type="button" onClick={close}>
            Cancel
          </button>
          <button className="primary" disabled={!tags || saving}>
            Save
          </button>
        </div>
      </form>
    </dialog>
  );
}
