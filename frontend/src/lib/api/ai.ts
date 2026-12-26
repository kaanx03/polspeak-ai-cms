import type { components } from "./generated/ai";
import { apiFetch, query, withFallback } from "./http";

type Schemas = components["schemas"];

export type Generation = Schemas["Generation"];
export type LessonLength = Schemas["LessonLength"];
export type NewGeneration = Schemas["GenerationRequest"];
export type Usage = Schemas["Usage"];
export type TextModuleType = Schemas["TextModuleType"];
export type BlockResult = Schemas["BlockResult"];

export function fetchGeneration(id: string): Promise<Generation> {
  return apiFetch<Generation>(`/ai/generations/${id}`);
}

export function fetchGenerations(size = 10): Promise<Generation[]> {
  return withFallback(
    apiFetch<Schemas["GenerationPage"]>(`/ai/generations${query({ size })}`).then((page) => page.items),
    [],
    "Error fetching generated lessons",
  );
}

export function createGeneration(request: NewGeneration): Promise<Generation> {
  return apiFetch<Generation>("/ai/generations", { method: "POST", body: request });
}

export function retryGeneration(id: string): Promise<Generation> {
  return apiFetch<Generation>(`/ai/generations/${id}/retry`, { method: "POST" });
}

export function createBlock(request: Schemas["BlockRequest"]): Promise<BlockResult> {
  return apiFetch<BlockResult>("/ai/blocks", { method: "POST", body: request });
}

export function rewriteModule(request: Schemas["RewriteRequest"]): Promise<BlockResult> {
  return apiFetch<BlockResult>("/ai/rewrite", { method: "POST", body: request });
}

export function estimateLevel(modules: Schemas["Module"][]): Promise<Schemas["LevelEstimate"]> {
  return apiFetch<Schemas["LevelEstimate"]>("/ai/level-estimate", { method: "POST", body: { modules } });
}

export function fetchUsage(): Promise<Usage | null> {
  return withFallback(apiFetch<Usage>("/ai/usage"), null, "Error fetching the AI budget");
}
