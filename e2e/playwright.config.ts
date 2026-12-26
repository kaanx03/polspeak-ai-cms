import { defineConfig } from "@playwright/test";

// The password of the demo teacher is in the local settings
if (!process.env.DEMO_PASSWORD) process.loadEnvFile("../.env");

/** The system must be running. BASE_URL is the gateway or the development server of the frontend. */
export default defineConfig({
  testDir: "tests",
  // The tests share the data of one demo teacher
  workers: 1,
  timeout: 60_000,
  expect: { timeout: 15_000 },
  use: {
    actionTimeout: 15_000,
    baseURL: process.env.BASE_URL ?? "http://localhost:3000",
    channel: process.env.BROWSER_CHANNEL,
    screenshot: "only-on-failure",
  },
});
