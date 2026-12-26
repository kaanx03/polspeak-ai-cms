import type { components } from "./generated/content";
import { apiFetch, fetchAllPages, query, withFallback } from "./http";

type Schemas = components["schemas"];

export type CefrLevel = Schemas["CefrLevel"];

export const CEFR_LEVELS: CefrLevel[] = ["A1", "A2", "B1", "B2", "C1", "C2"];

/** The level in an address such as /lessons/b1, or null when there is no such level. */
export function toCefrLevel(value: string): CefrLevel | null {
  return CEFR_LEVELS.find((level) => level === value.toUpperCase()) ?? null;
}

// ---------------------------------------------------------------------------
// Curriculum topics
// ---------------------------------------------------------------------------

export type CurriculumTopic = Schemas["Topic"];
export type TopicCategory = Schemas["TopicCategory"];

export function fetchCurriculumTopics(level?: CefrLevel): Promise<CurriculumTopic[]> {
  return withFallback(
    apiFetch<CurriculumTopic[]>(`/curriculum/topics${query({ level })}`),
    [],
    "Error fetching curriculum topics",
  );
}

export function createCurriculumTopic(topic: Schemas["NewTopic"]): Promise<CurriculumTopic> {
  return apiFetch<CurriculumTopic>("/curriculum/topics", { method: "POST", body: topic });
}

export function updateCurriculumTopic(id: string, updates: Schemas["TopicUpdate"]): Promise<CurriculumTopic> {
  return apiFetch<CurriculumTopic>(`/curriculum/topics/${id}`, { method: "PATCH", body: updates });
}

/** The next topic for somebody who has covered these, or null when none is left. */
export async function fetchNextTopic(coveredTopicIds: string[]): Promise<CurriculumTopic | null> {
  const { topic } = await withFallback(
    apiFetch<Schemas["TopicSuggestion"]>("/curriculum/topics/next", {
      method: "POST",
      body: { covered_topic_ids: coveredTopicIds },
    }),
    {},
    "Error fetching the next topic",
  );
  return topic ?? null;
}

/** Topics that have no lesson yet, in the order of teaching. */
export function fetchTopicsWithoutLesson(): Promise<CurriculumTopic[]> {
  return withFallback(
    apiFetch<CurriculumTopic[]>("/curriculum/topics/without-lesson"),
    [],
    "Error fetching topics without a lesson",
  );
}

export function deleteCurriculumTopic(id: string): Promise<void> {
  return apiFetch<void>(`/curriculum/topics/${id}`, { method: "DELETE" });
}

// ---------------------------------------------------------------------------
// Lesson content (the CMS documents)
// ---------------------------------------------------------------------------

export type LessonContent = Schemas["Lesson"];
/** A lesson in a list, without its modules. */
export type LessonListItem = Schemas["LessonListItem"];
export type LessonUpdate = Schemas["LessonUpdate"];

const LARGEST_PAGE = 200;

export function fetchLessonContent(level?: CefrLevel): Promise<LessonListItem[]> {
  return withFallback(
    fetchAllPages<LessonListItem>("/lessons", { level }, LARGEST_PAGE),
    [],
    "Error fetching lessons",
  );
}

export function fetchArchivedLessons(level: CefrLevel): Promise<LessonListItem[]> {
  return withFallback(
    fetchAllPages<LessonListItem>("/lessons", { level, status: "ARCHIVED" }, LARGEST_PAGE),
    [],
    "Error fetching archived lessons",
  );
}

/** The lessons that contain the words, in any form of them, the best first. */
export function searchLessons(text: string): Promise<LessonListItem[]> {
  return apiFetch<LessonListItem[]>(`/search${query({ q: text })}`);
}

export function fetchLessonContentById(id: string): Promise<LessonContent | null> {
  return withFallback(apiFetch<LessonContent>(`/lessons/${id}`), null, "Error fetching lesson");
}

export function createLessonContent(lesson: Schemas["NewLesson"]): Promise<LessonContent> {
  return apiFetch<LessonContent>("/lessons", { method: "POST", body: lesson });
}

/** Saves a lesson. `version` is the one that was loaded; a newer one on the server answers 409. */
export function updateLessonContent(id: string, updates: LessonUpdate): Promise<LessonContent> {
  return apiFetch<LessonContent>(`/lessons/${id}`, { method: "PATCH", body: updates });
}

export function publishLessonContent(id: string, version: number): Promise<LessonContent> {
  return apiFetch<LessonContent>(`/lessons/${id}/publish`, { method: "POST", body: { version } });
}

export function unpublishLessonContent(id: string, version: number): Promise<LessonContent> {
  return apiFetch<LessonContent>(`/lessons/${id}/unpublish`, { method: "POST", body: { version } });
}

/** Takes a lesson out of the lists and the search. Its students lose it. */
export function archiveLessonContent(id: string, version: number): Promise<LessonContent> {
  return apiFetch<LessonContent>(`/lessons/${id}/archive`, { method: "POST", body: { version } });
}

/** Brings an archived lesson back as a draft. */
export function restoreLessonContent(id: string, version: number): Promise<LessonContent> {
  return apiFetch<LessonContent>(`/lessons/${id}/restore`, { method: "POST", body: { version } });
}

export type LessonVersion = Schemas["LessonVersion"];
export type VersionComparison = Schemas["VersionComparison"];
export type TextRun = Schemas["TextRun"];

/** The saved versions of a lesson, the newest first. */
export function fetchLessonVersions(id: string): Promise<LessonVersion[]> {
  return apiFetch<LessonVersion[]>(`/lessons/${id}/versions`);
}

export function compareLessonVersions(id: string, from: number, to: number): Promise<VersionComparison> {
  return apiFetch<VersionComparison>(`/lessons/${id}/versions/comparison${query({ from, to })}`);
}

/** Saves the order of lessons in one request (one transaction on the server). */
export function updateLessonsOrder(positions: Schemas["LessonPosition"][]): Promise<void> {
  return apiFetch<void>("/lessons/order", { method: "PUT", body: positions });
}

export function deleteLessonContent(id: string): Promise<void> {
  return apiFetch<void>(`/lessons/${id}`, { method: "DELETE" });
}
