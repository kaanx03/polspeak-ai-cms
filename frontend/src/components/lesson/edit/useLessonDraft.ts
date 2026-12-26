"use client";

import { useCallback, useEffect, useRef, useState } from "react";
import {
  ApiError,
  errorMessage,
  fetchLessonContentById,
  archiveLessonContent,
  publishLessonContent,
  restoreLessonContent,
  unpublishLessonContent,
  updateLessonContent,
  type LessonContent,
  type Violation,
} from "@/lib/api";
import { runAsync } from "@/lib/async";
import type { LessonModule } from "@/lib/lesson/modules";

/** What the teacher edits. */
export interface Draft {
  title: string;
  topic_id: string | null;
  modules: LessonModule[];
}

export type SaveState =
  | { kind: "saved" }
  | { kind: "waiting" }
  | { kind: "refused"; message: string; violations: Violation[] }
  /** Somebody else saved a newer version, so saving again would overwrite it. */
  | { kind: "outdated"; message: string };

const PAUSE_MS = 800;

const toDraft = ({ title, topic_id, modules }: LessonContent): Draft => ({
  title,
  topic_id: topic_id ?? null,
  modules,
});

/**
 * A lesson that saves itself a moment after each change. Requests run one after another, because
 * each needs the version that the one before it returned.
 */
export function useLessonDraft(id: string) {
  /** The lesson as the server knows it: undefined while loading, null when there is none. */
  const [lesson, setLesson] = useState<LessonContent | null>();
  const [draft, setDraft] = useState<Draft | null>(null);
  const [saveState, setSaveState] = useState<SaveState>({ kind: "saved" });

  const latest = useRef<Draft | null>(null);
  const version = useRef(0);
  const unsaved = useRef(false);
  const timer = useRef<number | undefined>(undefined);
  const queue = useRef<Promise<unknown>>(Promise.resolve());

  const load = useCallback(async () => {
    const loaded = await fetchLessonContentById(id);
    if (loaded) {
      latest.current = toDraft(loaded);
      version.current = loaded.version;
      setDraft(latest.current);
    }
    unsaved.current = false;
    setSaveState({ kind: "saved" });
    setLesson(loaded);
  }, [id]);

  const report = useCallback((error: unknown) => {
    const message = errorMessage(error);
    if (error instanceof ApiError && error.status === 409) setSaveState({ kind: "outdated", message });
    else setSaveState({ kind: "refused", message, violations: error instanceof ApiError ? error.violations : [] });
  }, []);

  /** Runs one request after the others and takes over the version it returns. */
  const send = useCallback(
    (request: () => Promise<LessonContent>): Promise<boolean> => {
      const result = queue.current.then(async () => {
        try {
          const saved = await request();
          version.current = saved.version;
          setLesson(saved);
          if (!unsaved.current) setSaveState({ kind: "saved" });
          return true;
        } catch (error) {
          report(error);
          return false;
        }
      });
      queue.current = result;
      return result;
    },
    [report],
  );

  /** Saves what is not saved yet. False when the server refused it. */
  const save = useCallback(async (): Promise<boolean> => {
    window.clearTimeout(timer.current);
    const current = latest.current;
    if (!unsaved.current || !current) {
      await queue.current;
      return !unsaved.current;
    }
    unsaved.current = false;
    const ok = await send(() => updateLessonContent(id, { ...current, version: version.current }));
    if (!ok) unsaved.current = true;
    return ok;
  }, [id, send]);

  const change = useCallback(
    (update: (draft: Draft) => Partial<Draft>) => {
      if (!latest.current) return;
      latest.current = { ...latest.current, ...update(latest.current) };
      unsaved.current = true;
      setDraft(latest.current);
      setSaveState((state) => (state.kind === "outdated" ? state : { kind: "waiting" }));
      window.clearTimeout(timer.current);
      timer.current = window.setTimeout(() => void save(), PAUSE_MS);
    },
    [save],
  );

  const publish = useCallback(
    async () => (await save()) && send(() => publishLessonContent(id, version.current)),
    [id, save, send],
  );

  const unpublish = useCallback(
    async () => (await save()) && send(() => unpublishLessonContent(id, version.current)),
    [id, save, send],
  );

  const archive = useCallback(
    async () => (await save()) && send(() => archiveLessonContent(id, version.current)),
    [id, save, send],
  );

  const restore = useCallback(() => send(() => restoreLessonContent(id, version.current)), [id, send]);

  useEffect(() => runAsync(load), [load]);

  useEffect(() => {
    const warn = (event: BeforeUnloadEvent) => {
      if (unsaved.current) event.preventDefault();
    };
    window.addEventListener("beforeunload", warn);
    return () => {
      window.removeEventListener("beforeunload", warn);
      void save();
    };
  }, [save]);

  return { lesson, draft, saveState, change, save, publish, unpublish, archive, restore, reload: load };
}
