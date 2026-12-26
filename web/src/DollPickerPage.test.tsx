import { renderToStaticMarkup } from "react-dom/server";
import { expect, test } from "vitest";
import { DollPickerPage } from "./DollPickerPage";
import { DOLLS } from "./dolls";

const state = { model: null, photoDoll: false, photoAvailable: true };

test("offers every doll and waits for a choice", () => {
  const markup = renderToStaticMarkup(<DollPickerPage state={state} onChosen={() => {}} />);

  for (const { image, label } of DOLLS) {
    expect(markup).toContain(image);
    expect(markup).toContain(label);
  }
  expect(markup).toContain("My photo");
  expect(markup).toContain('class="primary" disabled=""');
});
