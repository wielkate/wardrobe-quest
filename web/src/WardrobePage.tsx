import { type ChangeEvent, useEffect, useState } from "react";
import { ApiError, deleteItem, type Item, listItems, listOutfits, logOut, type SavedOutfit, saveOutfit, uploadItem } from "./api";
import { CATEGORIES, type Category, outfitKey, putOn, takeOff, toggle, type Worn } from "./clothing";
import { DollStage } from "./DollStage";
import { dollImage, type DollModel } from "./dolls";
import { ItemGrid } from "./ItemGrid";
import { challengeOf, streak } from "./quest";
import { SavedOutfitsPage } from "./SavedOutfitsPage";
import { StylistPanel } from "./StylistPanel";
import { TagDialog } from "./TagDialog";
import { createUploadQueue, type Upload } from "./uploadQueue";
import { wear } from "./suggestion";
import { useSpeech } from "./useSpeech";
import { useSuggestions } from "./useSuggestions";
import { voiceError } from "./voice";

function message(error: unknown): string {
  const status = error instanceof ApiError ? error.status : 0;
  if (status === 413) return "This photo is larger than 10 MB.";
  if (status === 415) return "Use a JPEG, PNG or WebP photo.";
  if (error instanceof ApiError && [502, 503, 504].includes(status) && error.detail) return error.detail;
  return "Something went wrong. Try again.";
}

type Props = { email: string; doll: DollModel; onChangeDoll: () => void; onLogout: () => void };

export function WardrobePage({ email, doll, onChangeDoll, onLogout }: Props) {
  const [items, setItems] = useState<Item[]>([]);
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const [category, setCategory] = useState<Category>("TOP");
  const [uploads, setUploads] = useState<Upload[]>([]);
  const [failures, setFailures] = useState<string[]>([]);
  const [queue] = useState(() =>
    createUploadQueue({
      async send({ category, file }) {
        await uploadItem(category, file);
        // The queued card stays until the new item is in the list.
        setItems(await listItems());
      },
      onChange: setUploads,
      onError: ({ file }, failure) => setFailures((current) => [...current, `${file.name}: ${message(failure)}`]),
    }),
  );
  const [worn, setWorn] = useState<Worn>({});
  const [editing, setEditing] = useState<string>();
  const [showSaved, setShowSaved] = useState(false);
  const [savedKey, setSavedKey] = useState("");
  const markSaved = (outfit: Worn) => setSavedKey(outfitKey(Object.values(outfit)));
  const [voiceProblem, setVoiceProblem] = useState("");
  const speech = useSpeech((failure) => setVoiceProblem(voiceError(failure)));
  const stylist = useSuggestions(worn, setWorn, markSaved, (text) => {
    setVoiceProblem("");
    speech.announce(text);
  });

  const [days, setDays] = useState(0);

  // Saving or deleting an outfit can change the streak. Without the list, no streak is shown.
  useEffect(() => {
    listOutfits().then(
      (outfits) => setDays(streak(outfits.map((outfit) => outfit.createdAt), new Date())),
      () => setDays(0),
    );
  }, [savedKey, showSaved]);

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

  // Logging out drops the photos that are still waiting.
  useEffect(() => () => queue.cancelWaiting(), [queue]);

  const uploading = uploads.length > 0;
  useEffect(() => {
    if (!uploading) return;
    const warn = (event: BeforeUnloadEvent) => event.preventDefault();
    window.addEventListener("beforeunload", warn);
    return () => window.removeEventListener("beforeunload", warn);
  }, [uploading]);

  function upload(event: ChangeEvent<HTMLInputElement>) {
    const files = Array.from(event.target.files ?? []);
    event.target.value = "";
    if (files.length === 0) return;
    setFailures([]);
    queue.add(category, files);
  }

  function save() {
    run(async () => {
      await saveOutfit(Object.values(worn));
      markSaved(worn);
    });
  }

  function wearSaved(outfit: SavedOutfit) {
    stylist.close();
    const next = wear(outfit.items);
    setWorn(next);
    markSaved(next);
    setShowSaved(false);
  }

  // The outfit on the doll can be saved again once its card is gone.
  function forgetSaved(outfit: SavedOutfit) {
    const key = outfitKey(outfit.items.map((item) => item.id));
    setSavedKey((current) => (current === key ? "" : current));
  }

  function drop(id: string) {
    const item = items.find((candidate) => candidate.id === id);
    if (item) setWorn((current) => putOn(current, item.category, item.id));
  }

  function remove(id: string) {
    run(async () => {
      await deleteItem(id);
      setWorn((current) => takeOff(current, id));
    });
  }

  return (
    <main className={showSaved ? "wardrobe saved-page" : "wardrobe"}>
      <header>
        <h1>Wardrobe Quest</h1>
        <nav>
          <button aria-pressed={!showSaved} onClick={() => setShowSaved(false)}>
            Dressing room
          </button>
          <button aria-pressed={showSaved} onClick={() => setShowSaved(true)}>
            Saved outfits
          </button>
        </nav>
        <div>
          {email} <button disabled={uploading} onClick={onChangeDoll}>Change doll</button>{" "}
          <button onClick={() => logOut().then(onLogout, (failure) => setError(message(failure)))}>Log out</button>
        </div>
      </header>
      {showSaved ? (
        <SavedOutfitsPage base={dollImage(doll)} onWear={wearSaved} onDelete={forgetSaved} />
      ) : (
        <>
          <StylistPanel
            messages={stylist.messages}
            challenge={challengeOf(new Date())}
            streak={days}
            typing={stylist.typing}
            busy={stylist.busy}
            open={stylist.open}
            onSuggest={stylist.suggest}
            onSend={stylist.send}
            onCityChange={stylist.close}
            muted={speech.muted}
            onToggleMute={speech.toggleMute}
            onListen={(text) => {
              setVoiceProblem("");
              void speech.play(text);
            }}
            onQuiet={speech.stop}
            voiceProblem={voiceProblem}
          />
          <DollStage
            base={dollImage(doll)}
            worn={worn}
            // A deleted item is no longer an option.
            options={stylist.options.filter((option) => items.some((item) => item.id === option.id))}
            open={stylist.open}
            busy={stylist.busy || busy}
            saved={outfitKey(Object.values(worn)) === savedKey}
            onWear={setWorn}
            onApprove={stylist.approve}
            onReject={stylist.reject}
            onSave={save}
            onDropItem={drop}
            sparkle={stylist.sparkle}
            onSparkled={stylist.sparkled}
          />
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
              + Add photos
              <input type="file" multiple accept="image/jpeg,image/png,image/webp" onChange={upload} />
            </label>
            {uploading && <p className="queue-status">Photos in the queue: {uploads.length}. Keep this page open.</p>}
            {failures.length > 0 && (
              <ul role="alert" className="failures">
                {failures.map((failure, index) => (
                  <li key={index}>{failure}</li>
                ))}
              </ul>
            )}
            <ItemGrid
              items={items}
              category={category}
              worn={worn}
              uploads={uploads}
              disabled={busy}
              onWear={(item) => setWorn((current) => toggle(current, item.category, item.id))}
              onDelete={(item) => remove(item.id)}
              onEdit={(item) => setEditing(item.id)}
              onCancel={(queued) => queue.cancel(queued.key)}
            />
          </section>
        </>
      )}
      {editing && <TagDialog itemId={editing} onClose={() => setEditing(undefined)} />}
    </main>
  );
}
