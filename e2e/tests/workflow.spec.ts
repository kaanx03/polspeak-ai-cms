import { expect, test } from "@playwright/test";
import { callApi, signInAsTeacher } from "./helpers";

/** What a failed test would leave behind. */
let cleanUp: (() => Promise<unknown>)[] = [];
test.afterEach(async () => {
  for (const step of cleanUp.reverse()) await step();
  cleanUp = [];
});

test("a teacher compares versions, archives a lesson and restores it", async ({ page }) => {
  await signInAsTeacher(page);
  const title = `Playwright versions ${Date.now()}`;
  const { body: lesson } = await callApi(page, "POST", "/lessons", {
    level: "B1",
    title,
    modules: [{ id: "1", type: "text", text: "Tom has went to the shop yesterday." }],
  });
  cleanUp.push(() => callApi(page, "DELETE", `/lessons/${lesson.id}`));
  const { body: student } = await callApi(page, "POST", "/students", { name: `Version Student ${Date.now()}`, level: "B1" });
  cleanUp.push(() => callApi(page, "DELETE", `/students/${student.id}`));
  const changed = await callApi(page, "PATCH", `/lessons/${lesson.id}`, {
    version: lesson.version,
    modules: [{ id: "1", type: "text", text: "Tom went to the old shop yesterday." }],
  });
  await callApi(page, "POST", `/lessons/${lesson.id}/publish`, { version: changed.body.version });
  const share = { lesson_content_id: lesson.id, student_id: student.id };
  expect((await callApi(page, "PUT", "/assignments", share)).status).toBeLessThan(300);

  await page.goto(`/lessons/b1/${lesson.id}/edit`);
  await page.getByRole("button", { name: "Version history" }).click();
  const history = page.getByRole("complementary", { name: "Version history" });
  await history.getByRole("checkbox", { name: "Show every save (2)" }).check();
  await history.getByLabel("Compared with").selectOption("1");
  await expect(history.getByRole("deletion")).toHaveText("has ");
  await expect(history.getByRole("insertion")).toHaveText("old ");
  await history.getByRole("button", { name: "Close version history" }).click();

  await page.getByRole("button", { name: "Archive Lesson" }).click();
  const question = page.getByRole("dialog", { name: "Archive lesson?" });
  await expect(question).toContainText("1 student will lose it");
  await question.getByRole("button", { name: "Archive lesson" }).click();
  await expect(page).toHaveURL(/\/lessons\/b1$/);
  await expect(page.getByRole("link", { name: "Edit" }).first()).toBeVisible();
  await expect(page.getByRole("heading", { name: title })).toBeHidden();
  await expect(async () => {
    const { body } = await callApi(page, "GET", `/assignments?lesson_id=${lesson.id}`);
    expect(body[0].available).toBe(false);
  }).toPass({ timeout: 15000 });

  await page.getByText(/^Archived lessons/).click();
  await page.getByRole("button", { name: `Restore ${title}` }).click();
  await expect(page.getByRole("heading", { name: title })).toBeVisible();
  const { body: restored } = await callApi(page, "GET", `/lessons/${lesson.id}`);
  expect(restored.status).toBe("DRAFT");
});

test("prerequisites decide about the next topic and cannot form a circle", async ({ page }) => {
  await signInAsTeacher(page);
  const run = Date.now();
  const topics: { id: string; title: string }[] = [];
  for (const name of ["First", "Second"]) {
    const { body } = await callApi(page, "POST", "/curriculum/topics", {
      level: "C2",
      category: "CULTURE",
      title: `${name} ${run}`,
      description: "For a test",
    });
    topics.push(body);
    cleanUp.push(() => callApi(page, "DELETE", `/curriculum/topics/${body.id}`));
  }
  const [first, second] = topics;

  const edit = async (topic: string, prerequisite: string) => {
    await page.getByRole("button", { name: `Edit ${topic}` }).click();
    await page.getByRole("checkbox", { name: prerequisite }).check();
    await page.getByRole("button", { name: "Update Topic" }).click();
  };
  await page.goto("/curriculum");
  await page.getByRole("button", { name: "C2" }).click();
  await edit(first.title, second.title);
  await expect(page.getByText(`After ${second.title}`)).toBeVisible();
  await edit(second.title, first.title);
  await expect(page.getByText(/would need each other in a circle/)).toBeVisible();

  const { body: all } = await callApi(page, "GET", "/curriculum/topics");
  const covered = all.map(({ id }: { id: string }) => id).filter((id: string) => id !== first.id && id !== second.id);
  const { body: student } = await callApi(page, "POST", "/students", {
    name: `Topic Student ${run}`,
    level: "C2",
    topics_covered: covered,
  });
  cleanUp.push(() => callApi(page, "DELETE", `/students/${student.id}`));
  await page.goto(`/students/${student.id}`);
  await page.getByRole("button", { name: /^Topics/ }).click();
  const next = page.getByRole("region", { name: "Next topic" });
  await expect(next).toContainText(second.title);
  await next.getByRole("button", { name: "Mark as covered" }).click();
  await expect(next).toContainText(first.title);
  await next.getByRole("button", { name: "Mark as covered" }).click();
  await expect(next).toBeHidden();
});
