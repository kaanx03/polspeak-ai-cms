import { expect, test } from "@playwright/test";
import { callApi, signInAsTeacher } from "./helpers";

test("a teacher finds a lesson by any form of a word in it", async ({ page }) => {
  await signInAsTeacher(page);
  const word = `zorb${Date.now().toString(36).replace(/\d/g, "x")}omp`; // ends like a real verb
  const { body: lesson } = await callApi(page, "POST", "/lessons", {
    level: "B1",
    title: "Playwright search",
    modules: [{ id: "1", type: "text", text: `Two brave friends went ${word}ing in the hills.` }],
  });

  try {
    await page.goto("/lessons");
    const search = page.getByRole("searchbox", { name: "Search all lessons" });
    // Every copy of the service hears about a new lesson after a moment.
    await expect(async () => {
      await search.fill("");
      await search.fill(`${word}ed`);
      await expect(page.getByRole("link", { name: /Playwright search/ })).toBeVisible({ timeout: 2000 });
    }).toPass({ timeout: 15000 });

    await search.fill("qqqqxyz");
    await expect(page.getByText("No lesson contains “qqqqxyz”.")).toBeVisible();

    await search.fill(`${word}s`);
    await page.getByRole("link", { name: /Playwright search/ }).click();
    await expect(page).toHaveURL(new RegExp(`/lessons/b1/${lesson.id}/edit`));
  } finally {
    await callApi(page, "DELETE", `/lessons/${lesson.id}`);
  }
});
