"use client";

import { useEffect, useState } from "react";
import { useToast } from "@/contexts/ToastContext";
import { errorMessage, fetchArchivedLessons, restoreLessonContent, type CefrLevel, type LessonListItem } from "@/lib/api";
import { runAsync } from "@/lib/async";

interface ArchivedLessonsProps {
  level: CefrLevel;
  onRestored: () => void;
}

/** The archived lessons of a level, closed until somebody looks for one. */
export default function ArchivedLessons({ level, onRestored }: ArchivedLessonsProps) {
  const { showToast } = useToast();
  const [lessons, setLessons] = useState<LessonListItem[]>([]);

  useEffect(() => runAsync(async () => setLessons(await fetchArchivedLessons(level))), [level]);

  const restore = async (lesson: LessonListItem) => {
    try {
      await restoreLessonContent(lesson.id, lesson.version);
      setLessons((previous) => previous.filter(({ id }) => id !== lesson.id));
      showToast("The lesson is back as a draft.", "success");
      onRestored();
    } catch (error) {
      showToast(errorMessage(error), "error");
    }
  };

  if (lessons.length === 0) return null;
  return (
    <details className="mt-6">
      <summary className="cursor-pointer text-sm font-medium text-slate-600">Archived lessons ({lessons.length})</summary>
      <ul className="mt-3 divide-y divide-slate-100 rounded-xl border border-slate-200 bg-white">
        {lessons.map((lesson) => (
          <li key={lesson.id} className="flex items-center gap-3 px-4 py-3">
            <span className="min-w-0 flex-1 truncate text-sm text-slate-700">{lesson.title}</span>
            <button
              type="button"
              aria-label={`Restore ${lesson.title}`}
              onClick={() => void restore(lesson)}
              className="rounded-lg bg-slate-100 px-3 py-1.5 text-sm font-medium text-slate-700 hover:bg-slate-200"
            >
              Restore
            </button>
          </li>
        ))}
      </ul>
    </details>
  );
}
