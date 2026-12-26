import { expect, test, type Page } from "@playwright/test";
import { callApi, signIn, signInAsTeacher } from "./helpers";

const PDF = Buffer.from("%PDF-1.4\n1 0 obj\n<< /Type /Catalog >>\nendobj\ntrailer\n<< /Root 1 0 R >>\n%%EOF\n");

const cleanUp: (() => Promise<unknown>)[] = [];
test.afterEach(async () => {
  for (const step of cleanUp.splice(0).reverse()) await step();
});

/** A tone instead of the microphone, which needs a permission of the operating system. */
function replaceMicrophone(page: Page) {
  return page.addInitScript(() => {
    navigator.mediaDevices.getUserMedia = async () => {
      const audio = new AudioContext();
      const tone = audio.createOscillator();
      const output = audio.createMediaStreamDestination();
      tone.connect(output);
      tone.start();
      return output.stream;
    };
  });
}

/** Status of opening an address with the session of a page. */
function open(page: Page, address: string) {
  return page.evaluate(async (url) => (await fetch(url)).status, address);
}

test("a teacher organises files and is warned before deleting a used one", async ({ page }) => {
  const name = `worksheet-${Date.now()}.pdf`;
  const folder = `Folder ${Date.now()}`;
  await signInAsTeacher(page);
  await page.goto("/library");

  await page.getByRole("button", { name: "New folder" }).click();
  const newFolder = page.getByRole("dialog", { name: "New folder" });
  await newFolder.getByLabel("Name").fill(folder);
  await newFolder.getByRole("button", { name: "Save" }).click();
  await page.getByRole("button", { name: folder }).click();

  await test.step("a page that only claims to be a PDF is refused", async () => {
    await page
      .getByLabel("Upload files")
      .setInputFiles({ name: "fake.pdf", mimeType: "application/pdf", buffer: Buffer.from("<html><script>1</script></html>") });
    await expect(page.getByText(/fake\.pdf: This type of file is not supported/)).toBeVisible();
  });

  await page.getByLabel("Upload files").setInputFiles({ name, mimeType: "application/pdf", buffer: PDF });
  await page.getByRole("button", { name: `Pin ${name}` }).click();
  await expect(page.getByRole("button", { name: `Pin ${name}` })).toHaveAttribute("aria-pressed", "true");

  await test.step("the preview shows the document", async () => {
    const answer = page.waitForResponse((response) => response.url().includes("/media/files/") && response.status() === 200);
    await page.getByRole("list", { name: "Files" }).getByRole("button", { name }).first().click();
    expect((await answer).headers()["x-frame-options"]).toBe("SAMEORIGIN");
    await page.getByRole("dialog", { name }).getByRole("button", { name: "Close" }).click();
  });

  const files = (await callApi(page, "GET", "/media/files")).body as { id: string; name: string; url: string }[];
  const file = files.find((entry) => entry.name === name)!;
  const lesson = (
    await callApi(page, "POST", "/lessons", {
      level: "A1",
      title: `Uses ${name}`,
      modules: [{ id: "a", type: "pdf", url: file.url, name }],
    })
  ).body;
  cleanUp.push(() => callApi(page, "DELETE", `/lessons/${lesson.id}`));

  await page.getByRole("button", { name: `Delete ${name}` }).click();
  const dialog = page.getByRole("dialog", { name: "Delete file" });
  await expect(dialog.getByText(`Uses ${name} (A1)`)).toBeVisible();
  await dialog.getByRole("button", { name: "Delete", exact: true }).click();
  await expect(page.getByText("No files here.")).toBeVisible();
  expect(await open(page, file.url)).toBe(404);

  await page.getByRole("button", { name: "Delete folder" }).click();
  await page.getByRole("dialog", { name: "Delete folder" }).getByRole("button", { name: "Delete", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Library", exact: true })).toBeVisible();
  await expect(page.getByRole("button", { name: folder })).toHaveCount(0);
});

test("files in homework and messages reach one student only", async ({ browser }) => {
  const teacher = await (await browser.newContext()).newPage();
  const run = Date.now();
  await signInAsTeacher(teacher);

  const learners: Page[] = [];
  const ids: string[] = [];
  for (const who of ["first", "second"]) {
    const login = { email: `${who}-${run}@example.com`, password: `pass-${run}` };
    const student = (await callApi(teacher, "POST", "/students", { name: `File ${who} ${run}`, level: "A2", email: login.email })).body;
    cleanUp.push(() => callApi(teacher, "DELETE", `/students/${student.id}`));
    expect((await callApi(teacher, "POST", `/students/${student.id}/account`, login)).status).toBe(201);
    const page = await (await browser.newContext()).newPage();
    await replaceMicrophone(page);
    await signIn(page, login.email, login.password);
    await expect(page).toHaveURL(/\/student$/);
    learners.push(page);
    ids.push(student.id);
  }
  const [learner, other] = learners;

  const task = (await callApi(teacher, "POST", "/homework", { student_id: ids[0], title: `Essay ${run}` })).body;
  await learner.goto(`/student/homework/${task.id}`);
  await learner.locator("input[type=file]").setInputFiles({ name: "essay.pdf", mimeType: "application/pdf", buffer: PDF });
  await learner.getByRole("button", { name: /submit/i }).click();
  await expect(learner.getByText(/submitted/i).first()).toBeVisible();
  const [handedIn] = (await callApi(teacher, "GET", `/homework/${task.id}`)).body.student_files;
  expect(await open(teacher, handedIn.url)).toBe(200);
  expect(await open(learner, handedIn.url)).toBe(200);
  expect(await open(other, handedIn.url)).toBe(404);

  await test.step("a file arrives in the open conversation", async () => {
    await learner.goto("/student");
    await learner.getByRole("button", { name: "Messages" }).first().click();
    await teacher.goto("/messages");
    await teacher.getByRole("button", { name: `File first ${run}` }).click();
    await teacher.getByLabel("Add files").setInputFiles({ name: "notes.pdf", mimeType: "application/pdf", buffer: PDF });
    await teacher.getByRole("button", { name: "Send" }).click();
    await expect(learner.getByRole("log").getByRole("link", { name: "notes.pdf" })).toBeVisible();
  });

  const [message] = (await callApi(teacher, "GET", `/messages?student_id=${ids[0]}`)).body.items;
  expect(await open(learner, message.files[0].url)).toBe(200);
  expect(await open(other, message.files[0].url)).toBe(404);

  await test.step("a voice message is recorded and can be played", async () => {
    await learner.getByRole("button", { name: "Record a voice message" }).click();
    await learner.waitForTimeout(1000);
    await learner.getByRole("button", { name: "Stop recording" }).click();
    await expect(learner.getByRole("list", { name: "Files to send" })).toContainText("Voice message");
    await learner.getByRole("button", { name: "Send" }).click();
    const player = teacher.getByRole("log").locator("audio");
    await expect(player).toBeVisible();
    // 1 is HAVE_METADATA: the browser understands the recording
    await expect.poll(() => player.evaluate((audio: HTMLAudioElement) => audio.readyState)).toBeGreaterThanOrEqual(1);
  });

  await test.step("clearing the conversation and deleting the homework delete the files", async () => {
    await teacher.getByRole("button", { name: "Clear conversation" }).click();
    await teacher.getByRole("button", { name: "Delete messages" }).click();
    await expect(teacher.getByText("No messages yet")).toBeVisible();
    await expect.poll(() => open(teacher, message.files[0].url)).toBe(404);
    await callApi(teacher, "DELETE", `/homework/${task.id}`);
    await expect.poll(() => open(teacher, handedIn.url)).toBe(404);
  });
});
