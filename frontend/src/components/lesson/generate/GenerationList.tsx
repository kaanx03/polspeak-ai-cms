"use client";

import Link from "next/link";
import { useEffect } from "react";
import { useToast } from "@/contexts/ToastContext";
import { errorMessage, fetchGeneration, retryGeneration, type Generation } from "@/lib/api";
import { runAsync } from "@/lib/async";

const POLL_MS = 1_500;

/** In the order in which a generation goes through them. */
const STEPS: { step: Generation["step"]; label: string }[] = [
  { step: "WAITING", label: "Waiting…" },
  { step: "COLLECTING_CONTEXT", label: "Reading the topic…" },
  { step: "GENERATING", label: "Writing…" },
  { step: "CHECKING_STRUCTURE", label: "Checking the exercises…" },
  { step: "CHECKING_SAFETY", label: "Checking the content…" },
  { step: "CHECKING_LEVEL", label: "Checking the level…" },
  { step: "CHECKING_SIMILARITY", label: "Comparing with your lessons…" },
  { step: "SAVING", label: "Saving…" },
  { step: "FINISHED", label: "Saving…" },
];

/** A finished lesson is saved a moment after the generation itself is complete. */
const isRunning = (job: Generation) =>
  job.status !== "FAILED" && !(job.status === "COMPLETED" && job.lesson_id);

interface RowProps {
  job: Generation;
  onChange: (job: Generation) => void;
  onRetried: (job: Generation) => void;
  onReady: () => void;
}

function Row({ job, onChange, onRetried, onReady }: RowProps) {
  const { showToast } = useToast();
  const running = isRunning(job);
  const step = STEPS.findIndex((entry) => entry.step === job.step);

  useEffect(() => {
    if (!running) return;
    const timer = window.setTimeout(
      () =>
        runAsync(async () => {
          // A failed read is tried again with the next change of the entry
          const next = await fetchGeneration(job.id).catch(() => ({ ...job }));
          onChange(next);
          if (!isRunning(next) && next.lesson_id) onReady();
        }),
      POLL_MS,
    );
    return () => window.clearTimeout(timer);
  }, [job, running, onChange, onReady]);

  const retry = async () => {
    try {
      onRetried(await retryGeneration(job.id));
    } catch (error) {
      showToast(errorMessage(error), "error");
    }
  };

  return (
    <li className="flex flex-wrap items-center gap-x-4 gap-y-2 px-4 py-3 text-sm">
      <span className="font-medium text-slate-800">{job.topic_title ?? "Lesson"}, {job.level}</span>
      <span role="status" className={`flex-1 min-w-48 ${job.status === "FAILED" ? "text-red-600" : "text-slate-500"}`}>
        {job.status === "FAILED" && (job.failure_reason ?? "Failed")}
        {job.status === "DEFERRED" && "Delayed, it starts again by itself. You can go on working."}
        {running && job.status !== "DEFERRED" && (STEPS[step]?.label ?? "Saving…")}
        {!running && job.status === "COMPLETED" && "Ready"}
      </span>
      {running && job.status !== "DEFERRED" && (
        <progress
          aria-label="Progress"
          max={STEPS.length}
          value={job.status === "COMPLETED" ? STEPS.length : step + 1}
          className="w-28 accent-violet-600"
        />
      )}
      {job.lesson_id && (
        <Link href={`/lessons/${job.level.toLowerCase()}/${job.lesson_id}/edit`} className="font-medium text-indigo-600">
          Open draft
        </Link>
      )}
      {job.status === "FAILED" && (
        <button type="button" onClick={() => void retry()} className="font-medium text-indigo-600">Try again</button>
      )}
    </li>
  );
}

interface GenerationListProps {
  jobs: Generation[];
  onChange: (job: Generation) => void;
  onRetried: (job: Generation) => void;
  /** Called when a draft was saved, so that the list of lessons can be loaded again. */
  onReady: () => void;
}

/** The latest requests to the AI, with progress and result. */
export default function GenerationList({ jobs, ...handlers }: GenerationListProps) {
  if (jobs.length === 0) return null;
  return (
    <section aria-label="Generated lessons" className="mb-6 bg-white rounded-xl border border-violet-200">
      <h3 className="flex items-center gap-2 px-4 pt-3 text-sm font-bold text-violet-700">
        <span aria-hidden="true" className="material-symbols-outlined text-[18px]">auto_awesome</span>
        Generated lessons
      </h3>
      <ul className="divide-y divide-slate-100">
        {jobs.map((job) => <Row key={job.id} job={job} {...handlers} />)}
      </ul>
    </section>
  );
}
