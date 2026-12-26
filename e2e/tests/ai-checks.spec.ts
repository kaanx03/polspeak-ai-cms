import { expect, test } from "@playwright/test";
import { callApi, requestDraft, signInAsTeacher } from "./helpers";

/** AC-3 of the functional requirements and the AI actions of the editor. A marker makes the fake AI provider misbehave. */
test.beforeEach(({ page }) => signInAsTeacher(page));

test("AC-3: a quiz with two correct options is not saved as it stands", async ({ page }) => {
  const marker = "[fake:two-correct]";
  // The fake provider has few stories, and a draft left by a stopped run would count as a near-duplicate
  const earlier = (await callApi(page, "GET", "/ai/generations?status=COMPLETED&size=100")).body;
  for (const { note, lesson_id } of earlier.items) {
    if (note === marker && lesson_id) await callApi(page, "DELETE", `/lessons/${lesson_id}`);
  }
  const entry = await requestDraft(page, marker);
  await entry.getByRole("link", { name: "Open draft" }).click();
  await page.waitForURL(/\/edit$/);
  const id = page.url().split("/").at(-2);
  const lesson = (await callApi(page, "GET", `/lessons/${id}`)).body;
  const quizzes = lesson.modules.filter((module: { type: string }) => module.type === "quiz");
  expect(quizzes.length).toBeGreaterThan(0);
  for (const { options } of quizzes) {
    expect(options.filter((option: { correct?: boolean }) => option.correct)).toHaveLength(1);
  }
  await callApi(page, "DELETE", `/lessons/${id}`);
});

for (const [marker, reason] of [
  ["[fake:always-broken]", /./],
  ["[fake:too-hard]", /level|C2|hard/i],
] as const) {
  test(`AC-3: after ${marker} there is no lesson, and the reason is shown`, async ({ page }) => {
    const entry = await requestDraft(page, marker);
    await expect(entry.getByRole("button", { name: "Try again" })).toBeVisible();
    await expect(entry.getByRole("status")).toHaveText(reason);
    await expect(entry.getByRole("link", { name: "Open draft" })).toHaveCount(0);
  });
}

test("the editor suggests an easier exercise and shows the estimated level", async ({ page }) => {
  const options = [
    { id: "a", text: "went", correct: true },
    { id: "b", text: "goed", correct: false },
  ];
  const modules = [
    { id: "t", type: "text", content: "Yesterday we went to the market and bought some fresh bread for our friends." },
    { id: "q", type: "quiz", question: "Yesterday we ... to the market.", options },
  ];
  const created = await callApi(page, "POST", "/lessons", { level: "B1", title: "With suggestions", modules });
  expect(created.status).toBe(201);
  await page.goto(`/lessons/b1/${created.body.id}/edit`);
  await expect(page.getByText(/Estimated level: [ABC][12]/)).toBeVisible();

  const quiz = page.getByRole("region", { name: "Multiple Choice Quiz", exact: true });
  await quiz.getByRole("button", { name: "Easier" }).click();
  const suggestion = page.getByRole("region", { name: "Suggestion" });
  await expect(suggestion).toBeVisible();
  await suggestion.getByRole("button", { name: "Use this" }).click();
  await expect(suggestion).toBeHidden();
  await expect(page.getByRole("status").getByText("Saved", { exact: true })).toBeVisible();
  await callApi(page, "DELETE", `/lessons/${created.body.id}`);
});

test("a new request stays in the list when the earlier ones load slowly", async ({ page }) => {
  let release = () => {};
  const held = new Promise<void>((resolve) => (release = resolve));
  await page.route(/\/api\/v1\/ai\/generations(\?.*)?$/, async (route) => {
    if (route.request().method() === "GET") await held;
    await route.continue();
  });
  const entry = await requestDraft(page);
  await expect(entry).toBeVisible();
  const loaded = page.waitForResponse((answer) => /generations(\?.*)?$/.test(answer.url()) && answer.request().method() === "GET");
  release();
  await (await loaded).finished();
  await entry.getByRole("link", { name: "Open draft" }).click();
  await page.waitForURL(/\/edit$/);
  await callApi(page, "DELETE", `/lessons/${page.url().split("/").at(-2)}`);
});
