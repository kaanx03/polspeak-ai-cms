import type { components } from "./generated/classroom";
import { apiFetch, query, withFallback } from "./http";

type Schemas = components["schemas"];

export type HomeworkFile = Schemas["HomeworkFile"];
export type HomeworkLink = Schemas["HomeworkLink"];
export type StudentHomework = Schemas["Homework"];
export type NewHomework = Schemas["NewHomework"];

export function fetchStudentHomework(studentId: string): Promise<StudentHomework[]> {
  return withFallback(
    apiFetch<StudentHomework[]>(`/homework${query({ student_id: studentId })}`),
    [],
    "Error fetching student homework",
  );
}

export function fetchAllStudentHomework(): Promise<StudentHomework[]> {
  return withFallback(apiFetch<StudentHomework[]>("/homework"), [], "Error fetching homework");
}

export function fetchHomeworkById(id: string): Promise<StudentHomework | null> {
  return withFallback(apiFetch<StudentHomework>(`/homework/${id}`), null, "Error fetching homework");
}

export function createStudentHomework(hw: NewHomework): Promise<StudentHomework> {
  return apiFetch<StudentHomework>("/homework", { method: "POST", body: hw });
}

export function updateStudentHomework(
  id: string,
  updates: Schemas["HomeworkUpdate"],
): Promise<StudentHomework> {
  return apiFetch<StudentHomework>(`/homework/${id}`, { method: "PATCH", body: updates });
}

/** Student submits the homework (only the owning student is allowed by the backend). */
export function submitHomework(id: string, files: HomeworkFile[], note?: string): Promise<StudentHomework> {
  return apiFetch<StudentHomework>(`/homework/${id}/submission`, {
    method: "POST",
    body: { files, note: note || null },
  });
}

/** Student withdraws a submission that has not been graded yet. */
export function retractHomework(id: string): Promise<StudentHomework> {
  return apiFetch<StudentHomework>(`/homework/${id}/submission`, { method: "DELETE" });
}

export function gradeHomework(id: string, grade: string): Promise<StudentHomework> {
  return apiFetch<StudentHomework>(`/homework/${id}/grade`, { method: "PUT", body: { grade } });
}

export function deleteStudentHomework(id: string): Promise<void> {
  return apiFetch<void>(`/homework/${id}`, { method: "DELETE" });
}
