"use client";

import { useEffect, useState } from "react";
import {
  compareLessonVersions,
  errorMessage,
  fetchLessonVersions,
  type LessonVersion,
  type TextRun,
  type VersionComparison,
} from "@/lib/api";
import { runAsync } from "@/lib/async";
import { formatDate, formatTime } from "@/lib/format";
import { CATALOG } from "@/lib/lesson/catalog";

/** Saves that follow each other this quickly belong to one step of the work. */
const PAUSE_MS = 5 * 60_000;

const FIELDS = { TITLE: "Title", DESCRIPTION: "Description", LEVEL: "Level", TOPIC: "Topic" };
const CHANGES = { ADDED: "added", REMOVED: "removed", MOVED: "moved", CHANGED: "changed" };

/** The last save of each step, and the state in which the AI delivered the lesson. */
function mainVersions(versions: LessonVersion[]): LessonVersion[] {
  return versions.filter((version, index) => {
    const later = versions[index - 1];
    return (
      !later || version.ai_draft || Date.parse(later.created_at) - Date.parse(version.created_at) > PAUSE_MS
    );
  });
}

const describe = ({ number, ai_draft, created_at }: LessonVersion) =>
  `${number} · ${ai_draft ? "AI draft" : `${formatDate(created_at)}, ${formatTime(created_at)}`}`;

function Changes({ text }: { text: TextRun[] }) {
  if (text.every(({ change }) => change === "KEPT")) {
    return <p className="text-slate-500">The words are the same.</p>;
  }
  return (
    <p className="whitespace-pre-wrap break-words text-slate-700">
      {text.map(({ change, text: words }, index) => {
        if (change === "REMOVED") {
          return <del key={index} className="bg-red-50 text-red-700">{words}</del>;
        }
        if (change === "ADDED") {
          return <ins key={index} className="bg-emerald-50 text-emerald-800">{words}</ins>;
        }
        return <span key={index}>{words}</span>;
      })}
    </p>
  );
}

function Comparison({ comparison }: { comparison: VersionComparison }) {
  const { fields, blocks, ai_draft_kept: kept } = comparison;
  return (
    <div className="space-y-4 text-sm">
      {kept !== undefined && (
        <p className="rounded-lg bg-violet-50 px-3 py-2 font-medium text-violet-700">
          {Math.round(kept * 100)}% of the AI draft kept in version {comparison.to}
        </p>
      )}
      {fields.length + blocks.length === 0 && <p className="text-slate-500">Nothing changed.</p>}
      {fields.map(({ field, text }) => (
        <section key={field}>
          <h4 className="mb-1 font-semibold text-slate-900">{FIELDS[field]}</h4>
          <Changes text={text} />
        </section>
      ))}
      {blocks.map(({ module_id, type, change, text }) => (
        <section key={module_id} className="rounded-lg border border-slate-200 p-3">
          <h4 className="mb-1 font-semibold text-slate-900">
            {CATALOG.find((entry) => entry.type === type)?.label ?? type} {CHANGES[change]}
          </h4>
          {text.length > 0 && <Changes text={text} />}
        </section>
      ))}
    </div>
  );
}

interface VersionHistoryProps {
  lessonId: string;
  onClose: () => void;
}

/** The saved versions of a lesson and what changed between two of them. */
export default function VersionHistory({ lessonId, onClose }: VersionHistoryProps) {
  const [versions, setVersions] = useState<LessonVersion[] | null>(null);
  const [chosen, setChosen] = useState<{ from: number; to: number } | null>(null);
  const [showsAll, setShowsAll] = useState(false);
  const [comparison, setComparison] = useState<VersionComparison | null>(null);
  const [error, setError] = useState("");

  useEffect(() => {
    runAsync(async () => {
      try {
        const loaded = await fetchLessonVersions(lessonId);
        const [newest, before = newest] = mainVersions(loaded);
        setVersions(loaded);
        if (newest) setChosen({ from: before.number, to: newest.number });
      } catch (problem) {
        setError(errorMessage(problem));
      }
    });
  }, [lessonId]);

  useEffect(() => {
    if (!chosen) return;
    let isCurrent = true;
    runAsync(async () => {
      try {
        const result = await compareLessonVersions(lessonId, chosen.from, chosen.to);
        if (isCurrent) {
          setComparison(result);
          setError("");
        }
      } catch (problem) {
        if (isCurrent) setError(errorMessage(problem));
      }
    });
    return () => {
      isCurrent = false;
    };
  }, [lessonId, chosen]);

  const main = versions ? mainVersions(versions) : [];
  const listed = (versions ?? []).filter(
    (version) =>
      showsAll || main.includes(version) || version.number === chosen?.from || version.number === chosen?.to,
  );
  const picker = (label: string, side: "from" | "to") => (
    <label className="block text-xs font-medium text-slate-500">
      {label}
      <select
        value={chosen?.[side] ?? ""}
        onChange={(event) => chosen && setChosen({ ...chosen, [side]: Number(event.target.value) })}
        className="mt-1 w-full rounded-lg border border-slate-200 bg-white px-2 py-2 text-sm text-slate-900"
      >
        {listed.map((version) => (
          <option key={version.number} value={version.number}>{describe(version)}</option>
        ))}
      </select>
    </label>
  );

  return (
    <aside
      aria-label="Version history"
      className="fixed inset-y-0 right-0 z-[60] flex w-full max-w-md flex-col border-l border-slate-200 bg-white shadow-2xl"
    >
      <div className="flex items-center justify-between border-b border-slate-200 px-4 py-3">
        <h3 className="text-base font-bold text-slate-900">Version history</h3>
        <button type="button" aria-label="Close version history" onClick={onClose} className="p-1 text-slate-500 hover:text-slate-700">
          <span aria-hidden="true" className="material-symbols-outlined block text-[20px]">close</span>
        </button>
      </div>
      {error && <p role="alert" className="px-4 pt-3 text-sm text-red-600">{error}</p>}
      {versions === null ? (
        !error && <p role="status" className="p-4 text-sm text-slate-500">Loading versions…</p>
      ) : (
        <>
          <div className="space-y-3 border-b border-slate-200 px-4 py-3">
            <div className="grid grid-cols-2 gap-3">
              {picker("Version", "to")}
              {picker("Compared with", "from")}
            </div>
            {main.length < versions.length && (
              <label className="flex items-center gap-2 text-xs text-slate-600">
                <input type="checkbox" checked={showsAll} onChange={() => setShowsAll(!showsAll)} />
                Show every save ({versions.length})
              </label>
            )}
          </div>
          <div className="flex-1 overflow-y-auto p-4">
            {comparison ? (
              <Comparison comparison={comparison} />
            ) : (
              !error && <p role="status" className="text-sm text-slate-500">Comparing…</p>
            )}
          </div>
        </>
      )}
    </aside>
  );
}
