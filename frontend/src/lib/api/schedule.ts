import type { components } from "./generated/classroom";
import { apiFetch, query, withFallback } from "./http";

type Schemas = components["schemas"];

// ---------------------------------------------------------------------------
// Scheduled lessons
// ---------------------------------------------------------------------------

/**
 * One date in the calendar. A weekly lesson appears once for every date, always with the same id,
 * so `id` and `date` together name an entry. Not to be confused with lesson content (content.ts).
 */
export type Lesson = Schemas["ScheduledLesson"];
export type NewScheduledLesson = Schemas["NewScheduledLesson"];
export type ScheduledLessonUpdate = Schemas["ScheduledLessonUpdate"];

/** Lessons from the first to the last date, both included (YYYY-MM-DD). */
export function fetchLessons(from: string, to: string): Promise<Lesson[]> {
  return withFallback(
    apiFetch<Lesson[]>(`/schedule/lessons${query({ from, to })}`),
    [],
    "Error fetching scheduled lessons",
  );
}

export function createLesson(lesson: NewScheduledLesson): Promise<Lesson> {
  return apiFetch<Lesson>("/schedule/lessons", { method: "POST", body: lesson });
}

export function updateLesson(id: string, updates: ScheduledLessonUpdate): Promise<Lesson> {
  return apiFetch<Lesson>(`/schedule/lessons/${id}`, { method: "PATCH", body: updates });
}

/** Deletes a scheduled lesson on all its dates, together with its lesson-history entries. */
export function deleteLesson(id: string): Promise<void> {
  return apiFetch<void>(`/schedule/lessons/${id}`, { method: "DELETE" });
}

// ---------------------------------------------------------------------------
// Lesson history (completed lessons)
// ---------------------------------------------------------------------------

export type LessonHistory = Schemas["LessonHistoryEntry"];

export function fetchLessonHistory(
  of: { student_id?: string; group_id?: string } = {},
): Promise<LessonHistory[]> {
  return withFallback(
    apiFetch<LessonHistory[]>(`/lesson-history${query(of)}`),
    [],
    "Error fetching lesson history",
  );
}

/** Records a lesson that took place. With `lesson_id` the calendar shows that date as completed. */
export function createLessonHistory(entry: Schemas["NewLessonHistoryEntry"]): Promise<LessonHistory> {
  return apiFetch<LessonHistory>("/lesson-history", { method: "POST", body: entry });
}

/** Removes the record of one date, so that the lesson is open again. */
export function deleteLessonHistory(lessonId: string, date: string): Promise<void> {
  return apiFetch<void>(`/lesson-history${query({ lesson_id: lessonId, date })}`, { method: "DELETE" });
}
