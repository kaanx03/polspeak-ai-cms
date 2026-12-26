"use client";

import Sidebar from "@/components/Sidebar";
import Link from "next/link";
import { notFound, useParams, useRouter } from "next/navigation";
import { useCallback, useEffect, useState } from "react";
import ArchivedLessons from "@/components/lesson/ArchivedLessons";
import GenerateDialog from "@/components/lesson/generate/GenerateDialog";
import GenerationList from "@/components/lesson/generate/GenerationList";
import { useToast } from "@/contexts/ToastContext";
import {
  createLessonContent,
  errorMessage,
  fetchGenerations,
  fetchLessonContent,
  toCefrLevel,
  updateLessonsOrder,
  type CefrLevel,
  type Generation,
  type LessonListItem,
} from "@/lib/api";
import { runAsync } from "@/lib/async";

/** How many generations the page looks through for those of its level, and how many it shows. */
const GENERATIONS = { loaded: 30, shown: 5 };

export default function LevelLessonsPage() {
  const params = useParams<{ level: string }>();
  const level = toCefrLevel(params.level);
  if (!level) notFound();
  return <LevelLessons key={level} level={level} />;
}

function LevelLessons({ level }: { level: CefrLevel }) {
  const router = useRouter();
  const { showToast } = useToast();
  const address = `/lessons/${level.toLowerCase()}`;
  const [lessons, setLessons] = useState<LessonListItem[] | null>(null);
  const [jobs, setJobs] = useState<Generation[]>([]);
  const [isGenerating, setIsGenerating] = useState(false);
  const [draggedIndex, setDraggedIndex] = useState<number | null>(null);
  const [dragOverIndex, setDragOverIndex] = useState<number | null>(null);

  const loadLessons = useCallback(async () => setLessons(await fetchLessonContent(level)), [level]);

  const changeJob = useCallback(
    (job: Generation) => setJobs((previous) => previous.map((other) => (other.id === job.id ? job : other))),
    [],
  );

  const addJob = (job: Generation) => {
    setIsGenerating(false);
    if (job.level === level) setJobs((previous) => [job, ...previous].slice(0, GENERATIONS.shown));
    else router.push(`/lessons/${job.level.toLowerCase()}`);
  };

  useEffect(() => {
    runAsync(loadLessons);
    runAsync(async () => {
      const all = await fetchGenerations(GENERATIONS.loaded);
      const loaded = all.filter((job) => job.level === level);
      // A request made while the list was loading stays at the top
      setJobs((added) =>
        [...added.filter(({ id }) => !loaded.some((job) => job.id === id)), ...loaded].slice(0, GENERATIONS.shown),
      );
    });
  }, [loadLessons, level]);

  const handleDragStart = (index: number) => {
    setDraggedIndex(index);
  };

  const handleDragOver = (e: React.DragEvent, index: number) => {
    e.preventDefault();
    if (draggedIndex !== null && draggedIndex !== index) {
      setDragOverIndex(index);
    }
  };

  const handleDragLeave = () => {
    setDragOverIndex(null);
  };

  const handleDrop = async (dropIndex: number) => {
    setDraggedIndex(null);
    setDragOverIndex(null);
    if (!lessons || draggedIndex === null || draggedIndex === dropIndex) return;
    await moveLesson(draggedIndex, dropIndex);
  };

  const moveLesson = async (from: number, to: number) => {
    if (!lessons) return;
    const reordered = [...lessons];
    const [moved] = reordered.splice(from, 1);
    reordered.splice(to, 0, moved);
    setLessons(reordered);
    try {
      await updateLessonsOrder(reordered.map(({ id }, position) => ({ id, position })));
    } catch (error) {
      showToast(errorMessage(error), "error");
      await loadLessons();
    }
  };

  const handleDragEnd = () => {
    setDraggedIndex(null);
    setDragOverIndex(null);
  };

  const handleCreateLesson = async () => {
    try {
      const lesson = await createLessonContent({ title: "Untitled Lesson", level });
      router.push(`${address}/${lesson.id}/edit`);
    } catch (error) {
      showToast(errorMessage(error), "error");
    }
  };

  return (
    <div className="flex h-screen w-full overflow-hidden">
      <Sidebar />

      <main className="flex-1 flex flex-col h-full overflow-y-auto bg-slate-50/50 pb-16 md:pb-20 xl:pb-0">
        <div className="sticky top-0 z-10 bg-white border-b border-[#e2e8f0]">
          <div className="px-3 py-3 sm:px-4 sm:py-4 md:px-6 md:py-5 lg:px-8 lg:py-6">
            <div className="max-w-7xl mx-auto w-full">
              <div className="flex items-center gap-3 mb-4">
                <Link href="/lessons" className="text-slate-400 hover:text-slate-600">
                  <span className="material-symbols-outlined">arrow_back</span>
                </Link>
                <div>
                  <h2 className="text-lg sm:text-xl md:text-2xl lg:text-3xl font-bold text-[#1e293b] tracking-tight">
                    {level} Lessons
                  </h2>
                  <p className="text-[#64748b] text-xs sm:text-sm">
                    {lessons ? `${lessons.length} ${lessons.length === 1 ? "lesson" : "lessons"}` : "Loading…"}
                  </p>
                </div>
              </div>
              <button
                onClick={handleCreateLesson}
                className="inline-flex items-center gap-2 px-4 h-10 bg-[#00132c] hover:bg-[#0f2545] text-white text-sm font-medium rounded-lg shadow-lg shadow-[#00132c]/20 transition-all active:scale-95"
              >
                <span className="material-symbols-outlined text-[20px]">add</span>
                <span>Create New Lesson</span>
              </button>
              <button
                onClick={() => setIsGenerating(true)}
                className="ml-2 inline-flex items-center gap-2 px-4 h-10 bg-violet-600 hover:bg-violet-700 text-white text-sm font-medium rounded-lg transition-all active:scale-95"
              >
                <span aria-hidden="true" className="material-symbols-outlined text-[20px]">auto_awesome</span>
                <span>Generate with AI</span>
              </button>
            </div>
          </div>
        </div>

        <div className="px-3 sm:px-4 md:px-6 lg:px-8 py-3 sm:py-4 md:py-6">
          <div className="max-w-7xl mx-auto w-full pb-10">
            <GenerationList
              jobs={jobs}
              onChange={changeJob}
              onRetried={addJob}
              onReady={() => void loadLessons()}
            />
            {lessons === null ? (
              <p role="status" className="py-24 text-center text-sm text-slate-500">Loading lessons…</p>
            ) : lessons.length === 0 ? (
              <div className="flex flex-col items-center justify-center h-96 text-center">
                <div className="size-16 rounded-full bg-slate-100 flex items-center justify-center mb-4">
                  <span className="material-symbols-outlined text-3xl text-slate-400">
                    book_2
                  </span>
                </div>
                <h3 className="text-lg font-bold text-[#1e293b] mb-2">No lessons yet</h3>
                <p className="text-slate-500 text-sm mb-4">
                  Create your first lesson to get started
                </p>
                <button
                  onClick={handleCreateLesson}
                  className="inline-flex items-center gap-2 px-4 py-2 bg-indigo-600 hover:bg-indigo-700 text-white rounded-lg text-sm font-medium transition-colors"
                >
                  <span className="material-symbols-outlined text-[18px]">add</span>
                  <span>Create Lesson</span>
                </button>
              </div>
            ) : (
              <div className="grid grid-cols-1 gap-4">
                {lessons.map((lesson, index) => (
                  <div
                    key={lesson.id}
                    draggable
                    onDragStart={() => handleDragStart(index)}
                    onDragOver={(e) => handleDragOver(e, index)}
                    onDragLeave={handleDragLeave}
                    onDrop={() => handleDrop(index)}
                    onDragEnd={handleDragEnd}
                    className={`bg-white rounded-xl border p-6 transition-all cursor-grab active:cursor-grabbing ${
                      draggedIndex === index
                        ? "opacity-50 border-indigo-400 shadow-lg"
                        : dragOverIndex === index
                        ? "border-indigo-400 bg-indigo-50/50"
                        : "border-[#e2e8f0] hover:shadow-md"
                    }`}
                  >
                    <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
                      <div className="flex items-center gap-3 flex-1">
                        <span className="material-symbols-outlined text-slate-400 cursor-grab active:cursor-grabbing select-none">
                          drag_indicator
                        </span>
                        <div className="flex-1">
                          <div className="flex items-center gap-3 mb-2">
                            <h3 className="text-lg font-bold text-[#1e293b]">{lesson.title}</h3>
                          {lesson.status === "PUBLISHED" ? (
                            <span className="inline-flex items-center gap-1.5 text-xs font-medium text-emerald-600 bg-emerald-50 px-2 py-1 rounded-md border border-emerald-100">
                              <span className="size-1.5 rounded-full bg-emerald-500"></span>
                              Published
                            </span>
                          ) : (
                            <span className="inline-flex items-center gap-1.5 text-xs font-medium text-slate-500 bg-slate-100 px-2 py-1 rounded-md border border-slate-200">
                              <span className="size-1.5 rounded-full bg-slate-400"></span>
                              Draft
                            </span>
                          )}
                          {lesson.origin === "AI" && (
                            <span className="text-xs font-medium text-violet-700 bg-violet-50 px-2 py-1 rounded-md border border-violet-200">
                              AI-made
                            </span>
                          )}
                        </div>
                          <p className="text-sm text-[#64748b]">{lesson.module_count} {lesson.module_count === 1 ? 'module' : 'modules'}</p>
                        </div>
                      </div>
                      <div className="flex items-center gap-2">
                        <button
                          type="button"
                          aria-label={`Move ${lesson.title} up`}
                          disabled={index === 0}
                          onClick={() => void moveLesson(index, index - 1)}
                          className="p-2 rounded-lg text-slate-500 hover:bg-slate-100 disabled:opacity-30"
                        >
                          <span aria-hidden="true" className="material-symbols-outlined text-[18px] block">arrow_upward</span>
                        </button>
                        <Link
                          href={`${address}/${lesson.id}/edit`}
                          className="inline-flex items-center gap-2 px-4 py-2 bg-slate-100 hover:bg-slate-200 text-slate-700 rounded-lg text-sm font-medium transition-colors"
                        >
                          <span className="material-symbols-outlined text-[18px]">edit</span>
                          <span>Edit</span>
                        </Link>
                        <Link
                          href={`${address}/${lesson.id}/present`}
                          className="inline-flex items-center gap-2 px-4 py-2 bg-indigo-600 hover:bg-indigo-700 text-white rounded-lg text-sm font-medium transition-colors"
                        >
                          <span className="material-symbols-outlined text-[18px]">present_to_all</span>
                          <span>Present</span>
                        </Link>
                      </div>
                    </div>
                  </div>
                ))}
              </div>
            )}
            <ArchivedLessons level={level} onRestored={() => void loadLessons()} />
          </div>
        </div>
      </main>

      {isGenerating && (
        <GenerateDialog level={level} onClose={() => setIsGenerating(false)} onStarted={addJob} />
      )}
    </div>
  );
}
