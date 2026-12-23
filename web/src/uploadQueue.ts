import type { Category } from "./clothing";

export type Upload = { key: number; category: Category; file: File; active: boolean };

type Handlers = {
  send: (upload: Upload) => Promise<void>;
  onChange: (uploads: Upload[]) => void;
  onError: (upload: Upload, error: unknown) => void;
};

/** Sends photos one at a time. They wait in the browser only, so closing the page drops them. */
export function createUploadQueue({ send, onChange, onError }: Handlers) {
  let uploads: Upload[] = [];
  let nextKey = 1;
  let running = false;

  function update(next: Upload[]) {
    uploads = next;
    onChange(uploads);
  }

  async function run() {
    if (running) return;
    running = true;
    while (uploads.length > 0) {
      const current = { ...uploads[0], active: true };
      update([current, ...uploads.slice(1)]);
      try {
        await send(current);
      } catch (error) {
        onError(current, error);
      }
      update(uploads.filter(({ key }) => key !== current.key));
    }
    running = false;
  }

  return {
    add(category: Category, files: File[]) {
      update([...uploads, ...files.map((file) => ({ key: nextKey++, category, file, active: false }))]);
      void run();
    },
    /** Only a waiting photo can be cancelled. */
    cancel(key: number) {
      update(uploads.filter((upload) => upload.active || upload.key !== key));
    },
    cancelWaiting() {
      update(uploads.filter(({ active }) => active));
    },
  };
}
