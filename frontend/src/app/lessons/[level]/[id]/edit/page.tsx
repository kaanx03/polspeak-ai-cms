"use client";

import Link from "next/link";
import { useParams, useRouter } from "next/navigation";
import { useEffect, useRef, useState } from "react";
import ConfirmDialog from "@/components/ConfirmDialog";
import LibraryPanel, { LIBRARY_FILE, moduleFromFile } from "@/components/lesson/edit/LibraryPanel";
import ModuleCard from "@/components/lesson/edit/ModuleCard";
import ShareWithStudents from "@/components/lesson/edit/ShareWithStudents";
import { isWritable } from "@/components/lesson/edit/Suggestion";
import { useLessonDraft, type SaveState } from "@/components/lesson/edit/useLessonDraft";
import VersionHistory from "@/components/lesson/edit/VersionHistory";
import Sidebar from "@/components/Sidebar";
import { useLibrary } from "@/hooks/useLibrary";
import { useToast } from "@/contexts/ToastContext";
import {
  deleteLessonContent,
  errorMessage,
  estimateLevel,
  fetchCurriculumTopics,
  fetchStudentsForSharedLesson,
  type CefrLevel,
  type CurriculumTopic,
  type LibraryFile,
} from "@/lib/api";
import { runAsync } from "@/lib/async";
import { CATALOG, newModule } from "@/lib/lesson/catalog";
import type { LessonModule, ModuleType } from "@/lib/lesson/modules";
import EditLoading from "./loading";

/** What the teacher is asked to confirm. */
type Question = { action: "unpublish" | "archive"; students: number } | { action: "delete" };

function SaveStatus({ state, onReload }: { state: SaveState; onReload: () => void }) {
  switch (state.kind) {
    case "saved":
      return <span className="text-xs text-slate-400">Saved</span>;
    case "waiting":
      return <span className="text-xs text-slate-400">Saving…</span>;
    case "refused":
      return <span className="text-xs font-medium text-red-600">Not saved</span>;
    case "outdated":
      return (
        <button type="button" onClick={onReload} className="text-xs font-medium text-red-600 underline">
          Reload lesson
        </button>
      );
  }
}

/** The level of the whole lesson, estimated again after each save. */
function EstimatedLevel({ modules }: { modules: LessonModule[] }) {
  const [level, setLevel] = useState<CefrLevel | null>(null);

  useEffect(() => {
    let current = true;
    const written = modules.filter((data) => data.type === "section" || isWritable(data));
    runAsync(async () => {
      // A lesson without words has no level
      const estimate = written.length > 0 ? await estimateLevel(written).catch(() => null) : null;
      if (current) setLevel(estimate?.level ?? null);
    });
    return () => {
      current = false;
    };
  }, [modules]);

  return <p>Estimated level: {level ?? "–"}</p>;
}

const studentsOf = (count: number) => (count === 1 ? "1 student" : `${count} students`);

export default function LessonEditorPage() {
  const params = useParams<{ level: string; id: string }>();
  const router = useRouter();
  const { showToast } = useToast();
  const { files, folders } = useLibrary();
  const { lesson, draft, saveState, change, save, publish, unpublish, archive, restore, reload } = useLessonDraft(params.id);
  const [topics, setTopics] = useState<CurriculumTopic[]>([]);
  const [revisions, setRevisions] = useState<ReadonlyMap<string, number>>(new Map());
  const [question, setQuestion] = useState<Question | null>(null);
  const [showsVersions, setShowsVersions] = useState(false);
  const canvas = useRef<HTMLDivElement>(null);
  const level = lesson?.level;

  useEffect(() => {
    if (level) runAsync(async () => setTopics(await fetchCurriculumTopics(level)));
  }, [level]);

  if (lesson === undefined) return <EditLoading />;
  if (lesson === null || !draft) {
    return (
      <div className="h-screen flex flex-col items-center justify-center gap-4 text-slate-600">
        <p>This lesson could not be opened.</p>
        <Link href={`/lessons/${params.level}`} className="text-indigo-600 font-medium">Back to the lessons</Link>
      </div>
    );
  }

  if (lesson.status === "ARCHIVED") {
    return (
      <div className="h-screen flex flex-col items-center justify-center gap-4 px-4 text-center text-slate-600">
        <p>“{lesson.title}” is archived.</p>
        <button
          type="button"
          onClick={() => void restore()}
          className="px-4 py-2 bg-indigo-600 hover:bg-indigo-700 text-white rounded-lg text-sm font-medium"
        >
          Restore lesson
        </button>
        {saveState.kind === "outdated" && <p role="alert" className="text-sm text-red-600">{saveState.message}</p>}
        <Link href={`/lessons/${params.level}`} className="text-indigo-600 font-medium">Back to the lessons</Link>
      </div>
    );
  }

  const { modules } = draft;
  const isPublished = lesson.status === "PUBLISHED";
  const violations = saveState.kind === "refused" ? saveState.violations : [];
  const messageAbove = saveState.kind === "refused" || saveState.kind === "outdated" ? saveState.message : "";

  const add = (data: LessonModule, after?: string) =>
    change((current) => {
      const at = after ? current.modules.findIndex((m) => m.id === after) + 1 : current.modules.length;
      return { modules: current.modules.toSpliced(at, 0, data) };
    });

  const addType = (type: ModuleType) => {
    add(newModule(type));
    // The new module is drawn after this handler
    setTimeout(() => canvas.current?.scrollTo({ top: canvas.current.scrollHeight, behavior: "smooth" }));
  };

  const addFile = (file: LibraryFile | undefined) => {
    const data = file && moduleFromFile(file);
    if (data) add(data);
  };

  const replace = (data: LessonModule) =>
    change((current) => ({ modules: current.modules.map((m) => (m.id === data.id ? data : m)) }));

  const move = (index: number, by: -1 | 1) =>
    change((current) => {
      const next = [...current.modules];
      const [moved] = next.splice(index, 1);
      next.splice(index + by, 0, moved);
      return { modules: next };
    });

  const publishLesson = async () => {
    if (await publish()) showToast("Lesson published.", "success");
  };

  const unpublishLesson = async () => {
    setQuestion(null);
    if (await unpublish()) showToast("The lesson is a draft again.", "success");
  };

  /** Asks first if students would lose the lesson. */
  const askAbout = async (action: "unpublish" | "archive") => {
    const shared = isPublished ? await fetchStudentsForSharedLesson(lesson.id) : [];
    const students = shared.filter(({ available }) => available).length;
    if (action === "unpublish" && students === 0) await unpublishLesson();
    else setQuestion({ action, students });
  };

  const archiveLesson = async () => {
    setQuestion(null);
    if (await archive()) {
      showToast("Lesson archived.", "success");
      router.push(`/lessons/${params.level}`);
    }
  };

  const openVersions = async () => {
    await save();
    setShowsVersions(true);
  };

  const deleteLesson = async () => {
    setQuestion(null);
    try {
      await deleteLessonContent(lesson.id);
      showToast("Lesson deleted.", "success");
      router.push(`/lessons/${params.level}`);
    } catch (error) {
      showToast(errorMessage(error), "error");
    }
  };

  return (
    <div className="flex h-screen w-full overflow-hidden">
      <div className="hidden xl:block">
        <Sidebar />
      </div>

      <main className="flex-1 flex flex-col h-full overflow-hidden bg-slate-50/50">
        <div className="flex-shrink-0 bg-white border-b border-[#e2e8f0] px-3 md:px-6 xl:pr-20 py-3 md:py-4 flex items-center gap-2 md:gap-4">
          <Link href={`/lessons/${params.level}`} aria-label="Back to the lessons" className="text-slate-400 hover:text-slate-600">
            <span aria-hidden="true" className="material-symbols-outlined block">close</span>
          </Link>
          <input
            type="text"
            aria-label="Lesson title"
            value={draft.title}
            maxLength={200}
            onChange={(e) => change(() => ({ title: e.target.value }))}
            className="text-base md:text-xl font-bold text-[#1e293b] bg-transparent border-none focus:outline-none focus:ring-0 p-0 min-w-0 flex-1"
            placeholder="Lesson title"
          />
          {lesson.origin === "AI" && (
            <span className="px-2 py-1 rounded-md bg-violet-50 border border-violet-200 text-xs font-medium text-violet-700">
              AI-made
            </span>
          )}
          <span role="status"><SaveStatus state={saveState} onReload={() => void reload()} /></span>
          <button
            type="button"
            aria-label="Version history"
            title="Version history"
            onClick={() => void openVersions()}
            className="p-2 rounded-lg text-slate-500 hover:bg-slate-100"
          >
            <span aria-hidden="true" className="material-symbols-outlined block text-[20px]">history</span>
          </button>
          <button
            type="button"
            onClick={() => void (isPublished ? askAbout("unpublish") : publishLesson())}
            className={`px-3 md:px-4 py-2 rounded-lg text-sm font-medium transition-colors ${
              isPublished
                ? "bg-emerald-50 hover:bg-amber-50 text-emerald-700 hover:text-amber-700 border border-emerald-200"
                : "bg-emerald-600 hover:bg-emerald-700 text-white"
            }`}
          >
            {isPublished ? "Unpublish" : "Publish"}
          </button>
          <Link
            href={`/lessons/${params.level}/${params.id}/present`}
            aria-label="Present"
            className="inline-flex items-center gap-2 px-2 md:px-4 py-2 bg-indigo-600 hover:bg-indigo-700 text-white rounded-lg text-sm font-medium transition-colors"
          >
            <span aria-hidden="true" className="material-symbols-outlined text-[18px]">present_to_all</span>
            <span className="hidden md:inline">Present</span>
          </Link>
        </div>

        {messageAbove && (
          <p role="alert" className="flex-shrink-0 bg-red-50 border-b border-red-200 px-3 md:px-6 py-2 text-sm text-red-700">
            {messageAbove}
          </p>
        )}

        <div className="flex-1 flex flex-col md:flex-row overflow-hidden">
          <aside className="flex-shrink-0 md:w-64 bg-white border-b md:border-b-0 md:border-r border-[#e2e8f0] p-3 md:p-4 md:overflow-y-auto">
            <h3 className="hidden md:block text-sm font-bold text-[#1e293b] mb-4 uppercase tracking-wider">Add Modules</h3>
            <div className="flex md:flex-col gap-2 overflow-x-auto">
              {CATALOG.map(({ type, icon, label, color }) => (
                <button
                  key={type}
                  type="button"
                  title={label}
                  onClick={() => addType(type)}
                  className={`flex-shrink-0 flex items-center gap-3 px-4 py-3 rounded-lg ${color} text-sm font-medium transition-colors text-left`}
                >
                  <span aria-hidden="true" className="material-symbols-outlined text-[20px]">{icon}</span>
                  <span className="sr-only md:not-sr-only">{label}</span>
                </button>
              ))}
            </div>

            <div className="hidden md:block">
              <LibraryPanel files={files} folders={folders} onPick={addFile} />

              <div className="mt-8 pt-8 border-t border-slate-200">
                <label className="block text-xs font-bold text-slate-500 uppercase tracking-wider">
                  Curriculum Topic
                  <select
                    value={draft.topic_id ?? ""}
                    onChange={(e) => change(() => ({ topic_id: e.target.value || null }))}
                    className="mt-3 w-full px-2 py-2 border border-slate-200 rounded-lg text-xs font-normal normal-case tracking-normal"
                  >
                    <option value="">No topic assigned</option>
                    {topics.map((topic) => (
                      <option key={topic.id} value={topic.id}>{topic.title}</option>
                    ))}
                  </select>
                </label>

                <h4 className="text-xs font-bold text-slate-500 mt-4 mb-3 uppercase tracking-wider">Lesson Info</h4>
                <div className="text-xs text-slate-600 space-y-2">
                  <p>Modules: {modules.length}</p>
                  <p>Level: {lesson.level}</p>
                  <EstimatedLevel modules={lesson.modules} />
                </div>
                <button
                  type="button"
                  onClick={() => void askAbout("archive")}
                  className="mt-4 w-full px-3 py-2 bg-slate-50 hover:bg-slate-100 text-slate-700 text-xs font-medium rounded-lg transition-colors border border-slate-200"
                >
                  Archive Lesson
                </button>
                <button
                  type="button"
                  onClick={() => setQuestion({ action: "delete" })}
                  className="mt-2 w-full px-3 py-2 bg-red-50 hover:bg-red-100 text-red-600 text-xs font-medium rounded-lg transition-colors border border-red-200"
                >
                  Delete Lesson
                </button>
              </div>

              <ShareWithStudents lessonId={lesson.id} isPublished={isPublished} />
            </div>
          </aside>

          <div
            ref={canvas}
            className="flex-1 overflow-y-auto p-3 md:p-6"
            onDragOver={(e) => {
              if (e.dataTransfer.types.includes(LIBRARY_FILE)) e.preventDefault();
            }}
            onDrop={(e) => {
              const id = e.dataTransfer.getData(LIBRARY_FILE);
              addFile(files.find((file) => file.id === id));
            }}
          >
            <div className="max-w-4xl mx-auto space-y-3 md:space-y-4">
              {modules.length === 0 && (
                <div className="flex flex-col items-center justify-center h-96 text-center border-2 border-dashed border-slate-300 rounded-xl bg-slate-50/50">
                  <span aria-hidden="true" className="material-symbols-outlined text-3xl text-slate-400 mb-4">add_circle</span>
                  <h3 className="text-lg font-bold text-[#1e293b] mb-2">Start building your lesson</h3>
                  <p className="text-slate-500 text-sm">Choose a module to add it.</p>
                </div>
              )}
              {modules.map((data, index) => (
                <ModuleCard
                  key={data.id}
                  data={data}
                  level={lesson.level}
                  isFirst={index === 0}
                  isLast={index === modules.length - 1}
                  violations={violations.filter((violation) => violation.module_id === data.id)}
                  revision={revisions.get(data.id) ?? 0}
                  onChange={replace}
                  onReplace={(next) => {
                    replace(next);
                    setRevisions((previous) => new Map(previous).set(next.id, (previous.get(next.id) ?? 0) + 1));
                  }}
                  onAddBelow={(next) => add(next, data.id)}
                  onMove={(by) => move(index, by)}
                  onDelete={() =>
                    change((current) => ({ modules: current.modules.filter((m) => m.id !== data.id) }))
                  }
                />
              ))}
            </div>
          </div>
        </div>
      </main>

      {showsVersions && <VersionHistory lessonId={lesson.id} onClose={() => setShowsVersions(false)} />}

      {question?.action === "delete" && (
        <ConfirmDialog
          title="Delete lesson?"
          confirmLabel="Delete lesson"
          onConfirm={() => void deleteLesson()}
          onCancel={() => setQuestion(null)}
        >
          “{lesson.title}” and its {modules.length} modules are deleted for good. Students can no longer open it.
        </ConfirmDialog>
      )}
      {question?.action === "unpublish" && (
        <ConfirmDialog
          title="Unpublish lesson?"
          confirmLabel="Unpublish lesson"
          onConfirm={() => void unpublishLesson()}
          onCancel={() => setQuestion(null)}
        >
          {studentsOf(question.students)} cannot open “{lesson.title}” until it is published again.
        </ConfirmDialog>
      )}
      {question?.action === "archive" && (
        <ConfirmDialog
          title="Archive lesson?"
          confirmLabel="Archive lesson"
          onConfirm={() => void archiveLesson()}
          onCancel={() => setQuestion(null)}
        >
          “{lesson.title}” leaves the lists and the search. You can restore it as a draft.
          {question.students > 0 && ` ${studentsOf(question.students)} will lose it, and you have to share it again.`}
        </ConfirmDialog>
      )}
    </div>
  );
}
