import type { CefrLevel } from "@/lib/api";

export const LEVEL_LABELS: Record<CefrLevel, string> = {
  A1: "A1 Beginner",
  A2: "A2 Elementary",
  B1: "B1 Intermediate",
  B2: "B2 Upper Intermediate",
  C1: "C1 Advanced",
  C2: "C2 Proficiency",
};

/** Tailwind classes for a badge with the level. */
export const LEVEL_COLORS: Record<CefrLevel, string> = {
  A1: "bg-emerald-50 text-emerald-700 border-emerald-200",
  A2: "bg-blue-50 text-blue-700 border-blue-200",
  B1: "bg-indigo-50 text-indigo-700 border-indigo-200",
  B2: "bg-purple-50 text-purple-700 border-purple-200",
  C1: "bg-rose-50 text-rose-700 border-rose-200",
  C2: "bg-amber-50 text-amber-700 border-amber-200",
};
