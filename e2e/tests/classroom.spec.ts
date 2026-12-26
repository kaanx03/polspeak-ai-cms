import { expect, test } from "@playwright/test";
import { callApi, signIn, signInAsTeacher } from "./helpers";

/** The Monday of next week as YYYY-MM-DD, where a week starts on Monday. */
function nextMonday(): string {
  const day = new Date();
  day.setDate(day.getDate() + 7 - ((day.getDay() + 6) % 7));
  return [day.getFullYear(), day.getMonth() + 1, day.getDate()].map((part) => String(part).padStart(2, "0")).join("-");
}

/** What a failed test would leave behind. */
let cleanUp = async () => {};
test.afterEach(() => cleanUp());

test("messages, homework and schedule between a teacher and a student", async ({ browser }) => {
  const teacher = await (await browser.newContext()).newPage();
  const learner = await (await browser.newContext()).newPage();
  const run = Date.now();
  const name = `Class Student ${run}`;
  const login = { email: `class-${run}@example.com`, password: `pass-${run}` };

  await signInAsTeacher(teacher);
  const student = (await callApi(teacher, "POST", "/students", { name, level: "A2", email: login.email })).body;
  cleanUp = async () => {
    await callApi(teacher, "DELETE", `/students/${student.id}`);
  };
  expect((await callApi(teacher, "POST", `/students/${student.id}/account`, login)).status).toBe(201);
  await signIn(learner, login.email, login.password);
  await expect(learner).toHaveURL(/\/student$/);

  await test.step("messages arrive on the other side without a reload", async () => {
    await learner.getByRole("button", { name: "Messages" }).first().click();
    await teacher.goto("/messages");
    await teacher.getByLabel("Search students").fill(name);
    await teacher.getByRole("button", { name }).click();
    await teacher.getByLabel("Message", { exact: true }).fill("Hello from the teacher");
    await teacher.getByRole("button", { name: "Send" }).click();
    await expect(learner.getByRole("log").getByText("Hello from the teacher")).toBeVisible();
    await learner.getByLabel("Message", { exact: true }).fill("Hello from the student");
    await learner.getByRole("button", { name: "Send" }).click();
    await expect(teacher.getByRole("log").getByText("Hello from the student")).toBeVisible();
  });

  await test.step("homework is assigned, handed in and graded", async () => {
    const homework = (
      await callApi(teacher, "POST", "/homework", { student_id: student.id, title: `Essay ${run}`, type: "FILE" })
    ).body;
    await learner.goto(`/student/homework/${homework.id}`);
    await expect(learner.getByText(`Essay ${run}`).first()).toBeVisible();
    await learner.getByRole("textbox").first().fill("My essay");
    await learner.getByRole("button", { name: /submit/i }).click();
    await expect(learner.getByText(/submitted/i).first()).toBeVisible();
    await teacher.goto("/teacher/homework");
    await teacher.getByText(`Essay ${run}`).click();
    await expect(teacher.getByText("My essay")).toBeVisible();

    await teacher.getByRole("button", { name: "Add Grade" }).click();
    await teacher.getByRole("button", { name: "Grade 4 of 5" }).click();
    await teacher.getByRole("button", { name: "Save", exact: true }).click();
    await expect(teacher.getByRole("img", { name: "Grade: 4 of 5" }).first()).toBeVisible();
    await learner.reload();
    await expect(learner.getByRole("img", { name: "Grade: 4 / 5" })).toBeVisible();
    // Graded homework cannot be handed in again
    await expect(learner.getByRole("button", { name: /submit/i })).toHaveCount(0);
    await teacher.getByRole("button", { name: "Edit Grade" }).click();
    await teacher.getByRole("button", { name: "Grade 5 of 5" }).click();
    await teacher.getByRole("button", { name: "Save", exact: true }).click();
    await learner.reload();
    await expect(learner.getByRole("img", { name: "Grade: 5 / 5" })).toBeVisible();
  });

  await test.step("the weekly time in a profile appears in the schedule, and an overlap is marked", async () => {
    await teacher.goto(`/students/${student.id}`);
    await teacher.getByRole("button", { name: "Edit" }).first().click();
    const dialog = teacher.getByRole("dialog", { name: "Edit student" });
    await dialog.getByRole("combobox", { name: "Day" }).selectOption("MONDAY");
    await dialog.getByLabel("Start time").fill("06:00");
    await dialog.getByLabel("End time").fill("07:00");
    await dialog.getByRole("button", { name: "Save changes" }).click();
    await expect(teacher.getByText(/Every Monday, 06:00 – 07:00/)).toBeVisible();
    // A weekly time starts on the day it is set, so the next Monday is surely in next week
    await teacher.goto("/schedule");
    await teacher.getByRole("button", { name: "Next week" }).click();
    const weekly = teacher.getByRole("article", { name: `${name}, ` }).filter({ hasText: "06:00 – 07:00" });
    await expect(weekly).toHaveCount(1);
    await expect(weekly.getByRole("button", { name: "Delete lesson" })).toHaveCount(0);

    await teacher.getByRole("button", { name: "Add lesson" }).first().click();
    const lesson = teacher.getByRole("dialog", { name: "Add lesson" });
    await lesson.getByRole("combobox", { name: "Student or group" }).selectOption(`student:${student.id}`);
    await lesson.getByLabel("Lesson title").fill("Extra lesson");
    await lesson.getByLabel("Date").fill(nextMonday());
    await lesson.getByLabel(/^Start/).fill("06:30");
    await lesson.getByLabel(/^End/).fill("07:30");
    await lesson.getByRole("button", { name: "Add lesson" }).click();
    await expect(lesson).toBeHidden();
    await expect(weekly.getByRole("img", { name: /Overlaps with .*06:30/ })).toBeAttached();
  });
});

test("a teacher makes a group, moves a student in and out, and deletes it", async ({ page }) => {
  const run = Date.now();
  const name = `Group Student ${run}`;
  await signInAsTeacher(page);
  const student = (await callApi(page, "POST", "/students", { name, level: "B1" })).body;
  let groupPath = "";
  cleanUp = async () => {
    if (groupPath) await callApi(page, "DELETE", groupPath);
    await callApi(page, "DELETE", `/students/${student.id}`);
  };

  await page.goto("/students");
  await page.getByRole("button", { name: "New Group" }).click();
  const dialog = page.getByRole("dialog", { name: "New group" });
  await dialog.getByLabel("Name").fill(`Evening ${run}`);
  await dialog.getByRole("combobox", { name: "Level" }).selectOption("B1");
  await dialog.getByRole("combobox", { name: "Day" }).selectOption("TUESDAY");
  await dialog.getByLabel("Start time").fill("06:00");
  await dialog.getByLabel("End time").fill("07:30");
  await dialog.getByRole("button", { name: "Create group" }).click();
  await expect(dialog).toBeHidden();
  await page.getByRole("button", { name: /Groups \(/ }).click();
  await page.getByRole("heading", { name: `Evening ${run}` }).click();
  await expect(page).toHaveURL(/\/students\/groups\/[0-9a-f-]+$/);
  groupPath = `/groups/${page.url().split("/").pop()}`;
  await expect(page.getByText(/Every Tuesday, 06:00 – 07:30/)).toBeVisible();

  await test.step("the student joins and leaves", async () => {
    await page.getByRole("button", { name: "Add First Student" }).click();
    const picker = page.getByRole("dialog", { name: "Add students to the group" });
    await picker.getByLabel("Search").fill(name);
    await picker.getByRole("checkbox", { name }).check();
    await picker.getByRole("button", { name: "Add (1)" }).click();
    await expect(page.getByRole("heading", { name })).toBeVisible();
    await expect(page.getByText(/1 student$/)).toBeVisible();
    await page.getByRole("button", { name: `Remove ${name} from the group` }).click();
    await expect(page.getByText("No students in this group yet")).toBeVisible();
  });

  await test.step("changes are kept after a reload", async () => {
    await page.getByRole("button", { name: "Edit" }).click();
    const edit = page.getByRole("dialog", { name: "Edit group" });
    await edit.getByLabel("Name").fill(`Night ${run}`);
    await edit.getByLabel("Notes").fill("Bring the workbook");
    await edit.getByRole("button", { name: "Save changes" }).click();
    await expect(edit).toBeHidden();
    await page.reload();
    await expect(page.getByRole("heading", { name: `Night ${run}` })).toBeVisible();
    await expect(page.getByText("Bring the workbook")).toBeVisible();
  });

  await page.getByRole("button", { name: "Delete group" }).click();
  await page.getByRole("dialog", { name: "Delete group?" }).getByRole("button", { name: "Delete group" }).click();
  await expect(page).toHaveURL(/\/students$/);
  groupPath = "";
  expect((await callApi(page, "GET", `/students/${student.id}`)).body.name).toBe(name);
});
