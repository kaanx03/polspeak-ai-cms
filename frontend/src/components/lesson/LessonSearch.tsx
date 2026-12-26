"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { errorMessage, searchLessons, type LessonListItem } from "@/lib/api";

interface Results {
  query: string;
  lessons: LessonListItem[];
  error?: string;
}

/** Results of a search in all lessons, the best first. */
export default function LessonSearch({ query }: { query: string }) {
  const [results, setResults] = useState<Results | null>(null);

  useEffect(() => {
    let isCurrent = true;
    // Wait until the person stops typing.
    const timer = setTimeout(async () => {
      let found: Results;
      try {
        found = { query, lessons: await searchLessons(query) };
      } catch (error) {
        found = { query, lessons: [], error: errorMessage(error) };
      }
      if (isCurrent) setResults(found);
    }, 250);
    return () => {
      isCurrent = false;
      clearTimeout(timer);
    };
  }, [query]);

  if (results?.error) {
    return <p role="alert" className="py-16 text-center text-sm text-red-600">{results.error}</p>;
  }
  // Earlier results stay visible while the next ones are loading.
  if (!results || (results.lessons.length === 0 && results.query !== query)) {
    return <p role="status" className="py-16 text-center text-sm text-slate-500">Searching…</p>;
  }
  if (results.lessons.length === 0) {
    return (
      <p role="status" className="py-16 text-center text-sm text-slate-500">
        No lesson contains “{results.query}”.
      </p>
    );
  }
  return (
    <ol aria-label="Search results" className="bg-white border border-slate-200 rounded-xl divide-y divide-slate-100">
      {results.lessons.map((lesson) => (
        <li key={lesson.id}>
          <Link
            href={`/lessons/${lesson.level.toLowerCase()}/${lesson.id}/edit`}
            className="flex items-center gap-3 px-4 py-3 hover:bg-slate-50"
          >
            <span className="shrink-0 rounded-md bg-indigo-50 px-2 py-1 text-xs font-bold text-indigo-700">
              {lesson.level}
            </span>
            <span className="min-w-0 flex-1">
              <span className="block truncate text-sm font-medium text-slate-900">{lesson.title}</span>
              {(lesson.topic_title || lesson.description) && (
                <span className="block truncate text-xs text-slate-500">
                  {lesson.topic_title || lesson.description}
                </span>
              )}
            </span>
            <span className="shrink-0 text-xs text-slate-500">
              {lesson.status === "PUBLISHED" ? "Published" : "Draft"}
            </span>
          </Link>
        </li>
      ))}
    </ol>
  );
}
