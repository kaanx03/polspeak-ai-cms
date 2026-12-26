import { formatFileSize } from "../format";
import type { components } from "./generated/content";
import { API_BASE, apiFetch, withFallback } from "./http";

type Schemas = components["schemas"];

export type LibraryFile = Schemas["MediaFile"];
export type LibraryFolder = Schemas["Folder"];
export type LessonReference = Schemas["LessonReference"];

/** content-service enforces the same limit. Checking first saves a long upload. */
const MAX_UPLOAD_BYTES = 100 * 1024 * 1024;

/** For the `accept` attribute. The server looks at the content. */
export const ACCEPTED_FILES = "image/*,audio/*,video/*,.pdf,.docx,.xlsx,.pptx,.txt";

interface UploadTarget {
  /** A folder of the library. */
  folderId?: string | null;
  /** Makes the file an attachment for one student. A student's own uploads always are. */
  learnerId?: string;
}

export async function uploadFile(file: File, { folderId, learnerId }: UploadTarget = {}): Promise<LibraryFile> {
  if (file.size > MAX_UPLOAD_BYTES) {
    throw new Error(`The file is too large. It can have up to ${formatFileSize(MAX_UPLOAD_BYTES)}.`);
  }
  const form = new FormData();
  form.append("file", file);
  if (folderId) form.append("folder_id", folderId);
  if (learnerId) form.append("learner_id", learnerId);
  return apiFetch<LibraryFile>("/media/files", { method: "POST", body: form });
}

/** Address that saves a stored file instead of showing it. */
export function downloadUrl(file: { url: string }): string {
  return file.url.startsWith(API_BASE) ? `${file.url}?download=true` : file.url;
}

export function fetchLibraryFiles(): Promise<LibraryFile[]> {
  return withFallback(apiFetch<LibraryFile[]>("/media/files"), [], "Error fetching library files");
}

export function updateLibraryFile(id: string, changes: Schemas["MediaFileUpdate"]): Promise<LibraryFile> {
  return apiFetch<LibraryFile>(`/media/files/${id}`, { method: "PATCH", body: changes });
}

export function deleteLibraryFile(id: string): Promise<void> {
  return apiFetch<void>(`/media/files/${id}`, { method: "DELETE" });
}

/** The own lessons in which a file would be missing after it is deleted. */
export function fetchLessonsWithFile(id: string): Promise<LessonReference[]> {
  return apiFetch<LessonReference[]>(`/media/files/${id}/lessons`);
}

export function fetchLibraryFolders(): Promise<LibraryFolder[]> {
  return withFallback(apiFetch<LibraryFolder[]>("/media/folders"), [], "Error fetching library folders");
}

export function createLibraryFolder(folder: Schemas["NewFolder"]): Promise<LibraryFolder> {
  return apiFetch<LibraryFolder>("/media/folders", { method: "POST", body: folder });
}

export function updateLibraryFolder(id: string, changes: Schemas["FolderUpdate"]): Promise<LibraryFolder> {
  return apiFetch<LibraryFolder>(`/media/folders/${id}`, { method: "PATCH", body: changes });
}

/** Deletes a folder. The files in it stay in the library. */
export function deleteLibraryFolder(id: string): Promise<void> {
  return apiFetch<void>(`/media/folders/${id}`, { method: "DELETE" });
}
