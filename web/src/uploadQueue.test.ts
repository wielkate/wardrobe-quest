import { expect, test } from "vitest";
import { createUploadQueue, type Upload } from "./uploadQueue";

function setUp() {
  const sent: string[] = [];
  const failed: string[] = [];
  const finish: ((error?: Error) => void)[] = [];
  let uploads: Upload[] = [];
  const queue = createUploadQueue({
    send: (upload) => {
      sent.push(upload.file.name);
      return new Promise((resolve, reject) => finish.push((error) => (error ? reject(error) : resolve())));
    },
    onChange: (next) => (uploads = next),
    onError: (upload) => failed.push(upload.file.name),
  });
  const names = () => uploads.map((upload) => upload.file.name);
  return { queue, sent, failed, finish, names, uploads: () => uploads };
}

const photo = (name: string) => new File([], name);
const settle = () => new Promise((resolve) => setTimeout(resolve));

test("sends one photo at a time and continues after a failure", async () => {
  const { queue, sent, failed, finish, names } = setUp();

  queue.add("TOP", [photo("a"), photo("b")]);
  expect(sent).toEqual(["a"]);

  finish[0](new Error("failed"));
  await settle();
  expect(failed).toEqual(["a"]);
  expect(sent).toEqual(["a", "b"]);

  finish[1]();
  await settle();
  expect(names()).toEqual([]);
});

test("cancels a waiting photo but not the one being drawn", async () => {
  const { queue, sent, finish, names, uploads } = setUp();
  queue.add("TOP", [photo("a"), photo("b"), photo("c")]);
  const [first, second] = uploads();

  queue.cancel(first.key);
  queue.cancel(second.key);
  expect(names()).toEqual(["a", "c"]);

  finish[0]();
  await settle();
  expect(sent).toEqual(["a", "c"]);
});
