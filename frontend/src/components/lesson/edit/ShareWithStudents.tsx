"use client";

import { useEffect, useState } from "react";
import Avatar from "@/components/Avatar";
import { useToast } from "@/contexts/ToastContext";
import {
  errorMessage,
  fetchStudents,
  fetchStudentsForSharedLesson,
  shareLesson,
  unshareLesson,
  type Student,
} from "@/lib/api";
import { runAsync } from "@/lib/async";

interface ShareWithStudentsProps {
  lessonId: string;
  isPublished: boolean;
}

/** Makes a published lesson available to students, or withdraws it. */
export default function ShareWithStudents({ lessonId, isPublished }: ShareWithStudentsProps) {
  const { showToast } = useToast();
  const [students, setStudents] = useState<Student[]>([]);
  const [shared, setShared] = useState<ReadonlySet<string>>(new Set());
  const [busyId, setBusyId] = useState<string | null>(null);

  useEffect(() => {
    runAsync(async () => {
      const [all, assignments] = await Promise.all([
        fetchStudents(),
        fetchStudentsForSharedLesson(lessonId),
      ]);
      setStudents(all.filter((student) => student.status === "ACTIVE"));
      setShared(new Set(assignments.filter(({ available }) => available).map((assignment) => assignment.student_id)));
    });
  }, [lessonId]);

  const toggle = async (studentId: string) => {
    setBusyId(studentId);
    try {
      const next = new Set(shared);
      if (shared.has(studentId)) {
        await unshareLesson(lessonId, studentId);
        next.delete(studentId);
      } else {
        await shareLesson(lessonId, studentId);
        next.add(studentId);
      }
      setShared(next);
    } catch (error) {
      showToast(errorMessage(error), "error");
    } finally {
      setBusyId(null);
    }
  };

  if (students.length === 0) return null;

  return (
    <div className="mt-8 pt-8 border-t border-slate-200">
      <h4 className="text-xs font-bold text-slate-500 mb-3 uppercase tracking-wider flex items-center gap-1.5">
        <span aria-hidden="true" className="material-symbols-outlined text-sm">share</span>
        Share with Students
      </h4>
      {!isPublished && <p className="text-xs text-slate-500 mb-2">Publish the lesson to share it.</p>}
      <div className="space-y-1.5">
        {students.map((student) => {
          const isShared = shared.has(student.id);
          return (
            <button
              key={student.id}
              type="button"
              aria-pressed={isShared}
              onClick={() => void toggle(student.id)}
              // Withdrawing stays possible after the lesson went back to draft
              disabled={busyId !== null || (!isPublished && !isShared)}
              className={`w-full flex items-center gap-2 px-2.5 py-2 rounded-lg border text-left transition-all disabled:opacity-50 ${
                isShared ? "bg-indigo-50 border-indigo-200" : "bg-slate-50 border-slate-200 hover:border-slate-300"
              }`}
            >
              <Avatar initials={student.initials} color={student.color} className="size-6 text-[10px]" />
              <span className={`text-xs font-medium flex-1 truncate ${isShared ? "text-indigo-700" : "text-slate-600"}`}>
                {student.name}
              </span>
              <span aria-hidden="true" className={`material-symbols-outlined text-sm shrink-0 ${isShared ? "text-indigo-500" : "text-slate-300"}`}>
                {busyId === student.id ? "progress_activity" : isShared ? "check_circle" : "radio_button_unchecked"}
              </span>
            </button>
          );
        })}
      </div>
    </div>
  );
}
