import { expect, test, type Page } from "@playwright/test";
import { callApi, requestDraft, signIn, signInAsTeacher, TEACHER } from "./helpers";

/** Sign in, generate, edit, publish, assign and solve: AC-1 to AC-7 of the functional requirements. */
test.describe.serial("main path", () => {
  const run = Date.now();
  const student = { name: `Test Student ${run}`, email: `student-${run}@example.com`, password: `pass-${run}` };
  const title = `Test lesson ${run}`;
  let teacher: Page;
  let learner: Page;
  let lessonId = "";
  let studentId = "";

  const saved = (page: Page) => expect(page.getByRole("status").getByText("Saved", { exact: true })).toBeVisible();
  const editLesson = () => teacher.goto(`/lessons/b1/${lessonId}/edit`);

  test.beforeAll(async ({ browser }) => {
    teacher = await (await browser.newContext()).newPage();
    learner = await (await browser.newContext()).newPage();
  });

  test.afterAll(async () => {
    if (lessonId) await callApi(teacher, "DELETE", `/lessons/${lessonId}`);
    if (studentId) await callApi(teacher, "DELETE", `/students/${studentId}`);
  });

  test("AC-1: a wrong password is refused, the right one opens the dashboard", async () => {
    await signIn(teacher, TEACHER.email, "wrong-password");
    const refusal = teacher.getByText(/incorrect|wrong|invalid/i);
    await expect(refusal).toBeVisible();
    const message = await refusal.textContent();
    await signIn(teacher, `nobody-${run}@example.com`, "wrong-password");
    await expect(refusal).toHaveText(message ?? "");
    await signInAsTeacher(teacher);
  });

  test("a teacher adds a student with a login", async () => {
    await teacher.getByRole("link", { name: "Students" }).first().click();
    await teacher.getByRole("button", { name: "Add Student" }).first().click();
    const dialog = teacher.getByRole("dialog", { name: "Add student" });
    await dialog.getByLabel("Full name").fill(student.name);
    await dialog.getByLabel("Email").fill(student.email);
    await dialog.getByLabel("Password").fill(student.password);
    await dialog.getByRole("button", { name: "Add student" }).click();
    await teacher.getByRole("button", { name: "Done" }).click();
    await teacher.getByRole("heading", { name: student.name }).click();
    await teacher.waitForURL(/\/students\/[0-9a-f-]{36}$/);
    studentId = teacher.url().split("/").at(-1) ?? "";
  });

  test("AC-2: a draft is generated with the requested exercises", async () => {
    const entry = await requestDraft(teacher);
    await entry.getByRole("link", { name: "Open draft" }).click();
    await teacher.waitForURL(/\/edit$/);
    lessonId = teacher.url().split("/").at(-2) ?? "";
    await expect(teacher.getByText("AI-made")).toBeVisible();
    await expect(teacher.getByRole("button", { name: "Publish", exact: true })).toBeVisible();
    for (const type of ["Text Content", "Multiple Choice Quiz", "Fill in the Blank"]) {
      await expect(teacher.getByRole("region", { name: type, exact: true }).first()).toBeVisible();
    }
  });

  test("AC-5: a change is kept after a reload", async () => {
    await teacher.getByLabel("Lesson title").fill(title);
    const question = teacher.getByLabel("Question", { exact: true }).first();
    await question.fill("Which answer is right?");
    await saved(teacher);
    await teacher.reload();
    await expect(teacher.getByLabel("Lesson title")).toHaveValue(title);
    await expect(question).toHaveValue("Which answer is right?");
  });

  test("AC-5: a blank without an answer is refused, and the message names the exercise", async () => {
    const answer = teacher.getByLabel("Answer 1", { exact: true }).first();
    const before = await answer.inputValue();
    await answer.fill("");
    await expect(teacher.getByText("Not saved")).toBeVisible();
    const gapFill = teacher.getByRole("region", { name: "Fill in the Blank", exact: true }).first();
    await expect(gapFill.getByRole("alert")).toBeVisible();
    await answer.fill(before);
    await saved(teacher);
    await expect(gapFill.getByRole("alert")).toBeHidden();
  });

  test("AC-6: a draft cannot be assigned", async () => {
    await expect(teacher.getByRole("button", { name: student.name })).toBeDisabled();
    const body = { lesson_content_id: lessonId, student_id: studentId };
    expect((await callApi(teacher, "PUT", "/assignments", body)).status).toBe(422);
  });

  test("AC-5: the lesson is published", async () => {
    await teacher.getByRole("button", { name: "Publish", exact: true }).click();
    await expect(teacher.getByRole("button", { name: "Unpublish" })).toBeVisible();
  });

  test("AC-6 and AC-1: a student sees no lesson that was not assigned, and no teacher pages", async () => {
    await signIn(learner, student.email, student.password);
    await expect(learner).toHaveURL(/\/student$/);
    expect((await callApi(learner, "GET", "/students")).status).toBe(403);
    await learner.goto("/lessons");
    await expect(learner).toHaveURL(/\/student$/);
    await learner.goto(`/lessons/b1/${lessonId}/present`);
    await expect(learner.getByRole("heading", { name: "Lesson not found" })).toBeVisible();
    await expect(learner.getByText(title)).toHaveCount(0);
    await learner.goto("/student");
  });

  test("AC-6: an assigned lesson appears in the portal, with a notification", async () => {
    // The welcome message has been there since the account was created
    await expect(learner.getByRole("button", { name: "Notifications, 1 unread" })).toBeVisible();
    await editLesson();
    const share = teacher.getByRole("button", { name: student.name });
    await share.click();
    await expect(share).toHaveAttribute("aria-pressed", "true");
    // Arrives over the WebSocket, without a reload
    await expect(learner.getByRole("button", { name: "Notifications, 2 unread" })).toBeVisible();
    // The access follows from an event as well, so it can come a moment later
    await expect(async () => {
      await learner.reload();
      await learner.getByRole("button", { name: "Lessons" }).first().click();
      await expect(learner.getByText(title)).toBeVisible({ timeout: 3_000 });
    }).toPass();
  });

  test("AC-7: an answer is checked on the screen", async () => {
    await learner.getByRole("link", { name: "Start" }).click();
    await learner.waitForURL(/\/present$/);
    const lesson = (await callApi(learner, "GET", `/lessons/${lessonId}`)).body;
    const quiz = lesson.modules.find((module: { type: string }) => module.type === "quiz");
    const textOf = (isCorrect: boolean) =>
      quiz.options.find((option: { text: string; correct?: boolean }) => (option.correct === true) === isCorrect).text;
    await learner.getByRole("button", { name: textOf(false), exact: true }).click();
    await expect(learner.getByRole("button", { name: `${textOf(false)} (wrong answer)` })).toBeVisible();
    await expect(learner.getByRole("button", { name: `${textOf(true)} (correct answer)` })).toBeVisible();
  });
});
