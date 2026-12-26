/**
 * PolSpeak API client.
 *
 * Every function talks to the API gateway under `/api/v1`. The types come from
 * the API descriptions of the services: `npm run api:types` generates them after a change.
 */

export * from "./http";
export * from "./auth";
export * from "./students";
export * from "./groups";
export * from "./schedule";
export * from "./content";
export * from "./media";
export * from "./homework";
export * from "./assignments";
export * from "./messages";
export * from "./notifications";
export * from "./ai";
