// Generates the TypeScript types of the API from the OpenAPI files of the services.
// With --check it only reports files that are out of date.
import { execFileSync } from "node:child_process";

const GENERATOR = "openapi-typescript@7.13.0";
const SERVICES = ["user", "content", "classroom", "notification", "ai"];

for (const service of SERVICES) {
  execFileSync(
    "npx",
    [
      "--yes",
      GENERATOR,
      `../services/${service}-service/contracts/openapi.yaml`,
      "--output",
      `src/lib/api/generated/${service}.ts`,
      ...process.argv.slice(2),
    ],
    { stdio: "inherit" },
  );
}
