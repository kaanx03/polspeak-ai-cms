"use client";

import { useState } from "react";
import { ModuleContent } from "@/components/lesson/present";
import { createBlock, errorMessage, rewriteModule, type BlockResult, type CefrLevel, type TextModuleType } from "@/lib/api";
import type { LessonModule, ModuleOf } from "@/lib/lesson/modules";

/** Types that can be written without pictures, files or addresses. */
const EXERCISES: { type: TextModuleType; label: string }[] = [
  { type: "fill_in_blank", label: "Fill in the blank" },
  { type: "quiz", label: "Quiz" },
  { type: "true_false", label: "True or false" },
  { type: "inline_choice", label: "Inline choice" },
  { type: "matching", label: "Matching" },
  { type: "vocabulary", label: "Vocabulary" },
];

type Writable = ModuleOf<Exclude<TextModuleType, "section">>;

export const isWritable = (data: LessonModule): data is Writable =>
  data.type === "text" || EXERCISES.some(({ type }) => type === data.type);

interface Offer extends BlockResult {
  /** A new exercise is added below; a rewritten module takes the place of the old one. */
  isNew: boolean;
}

interface SuggestionProps {
  data: Writable;
  level: CefrLevel;
  onReplace: (data: LessonModule) => void;
  onAdd: (data: LessonModule) => void;
}

/** AI actions for one module. Nothing changes until the teacher accepts the suggestion. */
export default function Suggestion({ data, level, onReplace, onAdd }: SuggestionProps) {
  const [offer, setOffer] = useState<Offer | null>(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");

  const ask = async (request: () => Promise<BlockResult>, isNew = false) => {
    setBusy(true);
    setError("");
    setOffer(null);
    try {
      setOffer({ ...(await request()), isNew });
    } catch (e) {
      setError(errorMessage(e));
    } finally {
      setBusy(false);
    }
  };

  const accept = () => {
    if (!offer) return;
    if (offer.isNew) onAdd(offer.module);
    else onReplace(offer.module);
    setOffer(null);
  };

  const actions = [
    { label: "Easier", hidden: level === "A1", run: () => rewriteModule({ action: "EASIER", level, module: data }) },
    { label: "Harder", hidden: level === "C2", run: () => rewriteModule({ action: "HARDER", level, module: data }) },
    {
      label: `Simplify to ${level}`,
      hidden: data.type !== "text",
      run: () => rewriteModule({ action: "SIMPLIFY", level, module: data }),
    },
    {
      label: "New one",
      hidden: data.type === "text",
      run: () => createBlock({ action: "REGENERATE", level, module_type: data.type, module: data }),
    },
  ].filter(({ hidden }) => !hidden);

  const shown = offer?.module;

  return (
    <div className="mt-3 space-y-3">
      <div role="group" aria-label="AI actions" className="flex items-center justify-end gap-2 flex-wrap">
        <span aria-hidden="true" className="material-symbols-outlined text-[18px] text-violet-500">auto_awesome</span>
        {actions.map(({ label, run }) => (
          <button
            key={label}
            type="button"
            disabled={busy}
            onClick={() => void ask(run)}
            className="px-2.5 py-1 rounded-md border border-violet-200 bg-violet-50 hover:bg-violet-100 text-violet-700 text-xs font-medium disabled:opacity-50"
          >
            {label}
          </button>
        ))}
        {data.type === "text" && (
          <select
            aria-label="Add an exercise about this text"
            value=""
            disabled={busy || !data.text?.trim()}
            onChange={(e) => {
              const type = EXERCISES.find((exercise) => exercise.type === e.target.value)?.type;
              const source_text = data.text;
              if (type) void ask(() => createBlock({ action: "FROM_TEXT", level, module_type: type, source_text }), true);
            }}
            className="px-2 py-1 rounded-md border border-violet-200 bg-violet-50 text-violet-700 text-xs font-medium disabled:opacity-50"
          >
            <option value="">Exercise from this text…</option>
            {EXERCISES.map(({ type, label }) => (
              <option key={type} value={type}>{label}</option>
            ))}
          </select>
        )}
      </div>

      {busy && <p role="status" className="text-sm text-violet-700 text-right">Writing a suggestion…</p>}
      {error && <p role="alert" className="text-sm text-red-600 text-right">{error}</p>}

      {offer && shown && shown.type !== "section" && (
        <section aria-label="Suggestion" className="rounded-lg border-2 border-violet-200 bg-white p-4">
          <p className="flex items-center justify-between text-xs font-semibold text-violet-700 mb-3">
            Suggestion
            {offer.estimated_level && <span>estimated level {offer.estimated_level}</span>}
          </p>
          <ModuleContent key={JSON.stringify(shown)} data={shown} />
          <div className="flex justify-end gap-2 mt-4">
            <button
              type="button"
              onClick={() => setOffer(null)}
              className="px-3 py-1.5 rounded-lg bg-slate-100 hover:bg-slate-200 text-slate-700 text-sm font-medium"
            >
              Discard
            </button>
            <button
              type="button"
              onClick={accept}
              className="px-3 py-1.5 rounded-lg bg-violet-600 hover:bg-violet-700 text-white text-sm font-medium"
            >
              {offer.isNew ? "Add below" : "Use this"}
            </button>
          </div>
        </section>
      )}
    </div>
  );
}
