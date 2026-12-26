import { expect, test } from "@playwright/test";
import { callApi, requestDraft, signInAsTeacher } from "./helpers";

/** Runs last: the delayed request is repeated for 15 minutes, and its failures can pause the AI for all. */
test("AC-4: when the AI provider is down, the teacher is told and can still edit by hand", async ({ page }) => {
  await signInAsTeacher(page);
  const entry = await requestDraft(page, "[fake:down]");
  await expect(entry.getByRole("status")).toContainText("Delayed");
  const created = await callApi(page, "POST", "/lessons", { level: "B1", title: "Written by hand", modules: [] });
  await page.goto(`/lessons/b1/${created.body.id}/edit`);
  await page.getByLabel("Lesson title").fill("Changed by hand");
  await expect(page.getByRole("status").getByText("Saved", { exact: true })).toBeVisible();
  await callApi(page, "DELETE", `/lessons/${created.body.id}`);
});
