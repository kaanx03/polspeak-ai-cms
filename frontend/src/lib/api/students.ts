import type { components } from "./generated/classroom";
import { apiFetch, withFallback } from "./http";

type Schemas = components["schemas"];

/** The weekly lesson time in a profile, or null. `duration` is calculated by the server. */
export type RecurringSchedule = NonNullable<Schemas["RecurringSchedule"]>;
export type Weekday = Schemas["Weekday"];
export type Student = Schemas["Student"];
export type NewStudent = Schemas["NewStudent"];
export type StudentUpdate = Schemas["StudentUpdate"];

export function fetchStudents(): Promise<Student[]> {
  return withFallback(apiFetch<Student[]>("/students"), [], "Error fetching students");
}

export function fetchStudentById(id: string): Promise<Student | null> {
  return withFallback(apiFetch<Student>(`/students/${id}`), null, "Error fetching student");
}

/** Resolves the learner profile linked to a login account (used by the student portal). */
export function fetchStudentByUserId(userId: string): Promise<Student | null> {
  return withFallback(
    apiFetch<Student>(`/students/by-user/${userId}`),
    null,
    "Error fetching student by user",
  );
}

export function createStudent(student: NewStudent): Promise<Student> {
  return apiFetch<Student>("/students", { method: "POST", body: student });
}

export function updateStudent(id: string, updates: StudentUpdate): Promise<Student> {
  return apiFetch<Student>(`/students/${id}`, { method: "PATCH", body: updates });
}

/** Removes a student from their group (sends an explicit null for the group). */
export function removeStudentFromGroup(id: string): Promise<Student> {
  return apiFetch<Student>(`/students/${id}`, { method: "PATCH", body: { group_id: null } });
}

/**
 * Deletes the learner profile. The login account, homework, lesson assignments and
 * messages are removed as well, a moment later.
 */
export function deleteStudent(id: string): Promise<void> {
  return apiFetch<void>(`/students/${id}`, { method: "DELETE" });
}

/** Creates the login account of a student (email + initial password chosen by the teacher). */
export function createStudentAccount(
  studentId: string,
  credentials: Schemas["NewStudentAccount"],
): Promise<Schemas["StudentAccount"]> {
  return apiFetch(`/students/${studentId}/account`, { method: "POST", body: credentials });
}
