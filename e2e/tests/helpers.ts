import { expect, type Locator, type Page } from "@playwright/test";

export const TEACHER = {
  email: "teacher@polspeak.local",
  password: process.env.DEMO_PASSWORD ?? "",
};

export async function signIn(page: Page, email: string, password: string) {
  await page.goto("/login");
  await page.getByLabel(/email/i).fill(email);
  await page.locator("#password").fill(password);
  await page.locator("form button[type=submit]").click();
}

export async function signInAsTeacher(page: Page) {
  await signIn(page, TEACHER.email, TEACHER.password);
  await expect(page).toHaveURL(/\/dashboard$/);
}

/** Sends a request with the session of the page, as the frontend does. */
export async function callApi(page: Page, method: string, path: string, body?: unknown) {
  return page.evaluate(
    async ([verb, address, json]) => {
      const token = /(?:^|; )XSRF-TOKEN=([^;]*)/.exec(document.cookie)?.[1] ?? "";
      const response = await fetch(`/api/v1${address}`, {
        method: verb,
        headers: {
          Accept: "application/json, application/problem+json",
          "Content-Type": "application/json",
          "X-XSRF-TOKEN": decodeURIComponent(token),
        },
        body: json,
      });
      const text = await response.text();
      return { status: response.status, body: text ? JSON.parse(text) : null };
    },
    [method, path, body === undefined ? undefined : JSON.stringify(body)] as const,
  );
}

/** Asks for a B1 draft and returns its entry in the list of generated lessons. */
export async function requestDraft(page: Page, note = ""): Promise<Locator> {
  await page.goto("/lessons/b1");
  await page.getByRole("button", { name: "Generate with AI" }).click();
  const dialog = page.getByRole("dialog", { name: "Generate a lesson" });
  await expect(dialog.getByRole("combobox", { name: "Level" })).toHaveValue("B1");
  const topic = dialog.getByRole("combobox", { name: "Topic" });
  await expect(topic.locator("option").nth(1)).toBeAttached();
  await topic.selectOption({ index: 1 });
  await dialog.getByLabel("Note").fill(note);
  await dialog.getByRole("button", { name: "Generate" }).click();
  await expect(dialog).toBeHidden();
  return page.getByRole("region", { name: "Generated lessons" }).getByRole("listitem").first();
}
