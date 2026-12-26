import { renderToStaticMarkup } from "react-dom/server";
import { expect, test } from "vitest";
import { DollPickerPage } from "./DollPickerPage";
import { DOLLS } from "./dolls";

test("offers every doll and waits for a choice", () => {
  const markup = renderToStaticMarkup(<DollPickerPage onChosen={() => {}} />);

  for (const { image, label } of DOLLS) {
    expect(markup).toContain(image);
    expect(markup).toContain(label);
  }
  expect(markup).toContain('class="primary" disabled=""');
});
