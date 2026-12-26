import type { components } from "./generated/classroom";
import { apiFetch, query, withFallback } from "./http";

type Schemas = components["schemas"];

/** A lesson made available to a student. It is `available` while the lesson is published. */
export type SharedLesson = Schemas["Assignment"];

export function fetchSharedLessonsForStudent(studentId: string): Promise<SharedLesson[]> {
  return withFallback(
    apiFetch<SharedLesson[]>(`/assignments${query({ student_id: studentId })}`),
    [],
    "Error fetching shared lessons",
  );
}

export function fetchStudentsForSharedLesson(lessonContentId: string): Promise<SharedLesson[]> {
  return withFallback(
    apiFetch<SharedLesson[]>(`/assignments${query({ lesson_id: lessonContentId })}`),
    [],
    "Error fetching lesson assignments",
  );
}

/** Shares a lesson with a student (idempotent). */
export function shareLesson(lessonContentId: string, studentId: string): Promise<SharedLesson> {
  return apiFetch<SharedLesson>("/assignments", {
    method: "PUT",
    body: { lesson_content_id: lessonContentId, student_id: studentId },
  });
}

export function unshareLesson(lessonContentId: string, studentId: string): Promise<void> {
  return apiFetch<void>(
    `/assignments${query({ lesson_id: lessonContentId, student_id: studentId })}`,
    { method: "DELETE" },
  );
}
