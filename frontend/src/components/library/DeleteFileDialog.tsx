"use client";

import { useEffect, useState } from "react";
import ConfirmDialog from "@/components/ConfirmDialog";
import { fetchLessonsWithFile, type LessonReference, type LibraryFile } from "@/lib/api";
import { runAsync } from "@/lib/async";

interface DeleteFileDialogProps {
  file: LibraryFile;
  onConfirm: () => void;
  onCancel: () => void;
}

/** Names the lessons that use the file before it is deleted. */
export default function DeleteFileDialog({ file, onConfirm, onCancel }: DeleteFileDialogProps) {
  const [lessons, setLessons] = useState<LessonReference[] | null | "unknown">(null);

  useEffect(
    () =>
      runAsync(async () => {
        try {
          setLessons(await fetchLessonsWithFile(file.id));
        } catch {
          setLessons("unknown");
        }
      }),
    [file.id],
  );

  return (
    <ConfirmDialog title="Delete file" confirmLabel="Delete" onConfirm={onConfirm} onCancel={onCancel}>
      <p>“{file.name}” will be deleted. This cannot be undone.</p>
      <div role="status" className="mt-3">
        {lessons === null && <p>Checking which lessons use it…</p>}
        {lessons === "unknown" && <p className="font-medium text-red-700">Lessons may use this file. They could not be checked.</p>}
        {Array.isArray(lessons) && lessons.length === 0 && <p>No lesson uses it.</p>}
        {Array.isArray(lessons) && lessons.length > 0 && (
          <>
            <p className="font-medium text-red-700">It will be missing in these lessons:</p>
            <ul className="mt-1 list-disc pl-5">
              {lessons.map((lesson) => (
                <li key={lesson.id}>{lesson.title} ({lesson.level})</li>
              ))}
            </ul>
          </>
        )}
      </div>
    </ConfirmDialog>
  );
}
