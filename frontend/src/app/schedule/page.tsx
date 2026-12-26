"use client";

import { useCallback, useEffect, useRef, useState } from "react";
import ConfirmDialog from "@/components/ConfirmDialog";
import CalendarEntry from "@/components/schedule/CalendarEntry";
import LessonDialog from "@/components/schedule/LessonDialog";
import { minutesOf, placeLessons, weekOf, WEEKDAYS } from "@/components/schedule/calendar";
import Sidebar from "@/components/Sidebar";
import { useToast } from "@/contexts/ToastContext";
import {
  createLessonHistory,
  deleteLesson,
  deleteLessonHistory,
  errorMessage,
  fetchGroups,
  fetchLessons,
  fetchStudents,
  type Group,
  type Lesson,
  type Student,
} from "@/lib/api";
import { runAsync } from "@/lib/async";
import { addDays, formatDate, fromIsoDate, toIsoDate } from "@/lib/format";

/** The hours that are always shown. Earlier and later lessons extend them. */
const USUAL_HOURS = { first: 8, last: 20 };
const PIXELS_PER_MINUTE = 1.6;
const HOUR_HEIGHT = 60 * PIXELS_PER_MINUTE;

const twoDigits = (hour: number) => `${String(hour).padStart(2, "0")}:00`;

export default function SchedulePage() {
  const { showToast } = useToast();
  const [students, setStudents] = useState<Student[]>([]);
  const [groups, setGroups] = useState<Group[]>([]);
  const [lessons, setLessons] = useState<Lesson[] | null>(null);
  const [day, setDay] = useState(() => new Date());
  const [slot, setSlot] = useState<{ date: string; startTime: string } | null>(null);
  const [toDelete, setToDelete] = useState<Lesson | null>(null);
  const latestRequest = useRef(0);

  const today = toIsoDate(new Date());
  const week = weekOf(day);
  const [from] = week;
  const to = week[week.length - 1];

  const load = useCallback(async () => {
    const request = ++latestRequest.current;
    const loaded = await fetchLessons(from, to);
    // A slow answer for another week must not replace the one on the screen
    if (request === latestRequest.current) setLessons(loaded);
  }, [from, to]);

  useEffect(() => runAsync(load), [load]);

  useEffect(
    () =>
      runAsync(async () => {
        const [allStudents, allGroups] = await Promise.all([fetchStudents(), fetchGroups()]);
        setStudents(allStudents);
        setGroups(allGroups);
      }),
    [],
  );

  const change = async (request: () => Promise<unknown>) => {
    try {
      await request();
      await load();
    } catch (error) {
      showToast(errorMessage(error), "error");
    }
  };

  const toggle = (lesson: Lesson) =>
    change(() =>
      lesson.completed
        ? deleteLessonHistory(lesson.id, lesson.date)
        : createLessonHistory({
            student_id: lesson.student_id,
            group_id: lesson.group_id,
            lesson_id: lesson.id,
            date: lesson.date,
            topic: lesson.title,
            start_time: lesson.start_time,
            end_time: lesson.end_time,
            duration: lesson.duration,
            notes: lesson.notes,
          }),
    );

  const nameOf = (lesson: Lesson) => lesson.group_name ?? lesson.student_name ?? "Lesson";
  const colorOf = (lesson: Lesson) =>
    lesson.group_color ?? students.find(({ id }) => id === lesson.student_id)?.color ?? "#6366f1";

  const shown = lessons ?? [];
  const firstHour = Math.min(USUAL_HOURS.first, ...shown.map((lesson) => Math.floor(minutesOf(lesson.start_time) / 60)));
  const lastHour = Math.max(
    USUAL_HOURS.last,
    ...shown.map((lesson) => Math.ceil((minutesOf(lesson.start_time) + lesson.duration) / 60) - 1),
  );
  const hours = Array.from({ length: lastHour - firstHour + 1 }, (_, index) => firstHour + index);

  const completed = shown.filter((lesson) => lesson.completed).length;
  const minutes = shown.reduce((sum, lesson) => sum + lesson.duration, 0);
  const stats = [
    { label: "This week", value: shown.length },
    { label: "Total hours", value: `${(minutes / 60).toFixed(1)}h` },
    { label: "Students and groups", value: new Set(shown.map((lesson) => lesson.group_id ?? lesson.student_id)).size },
    { label: "Completed", value: `${shown.length > 0 ? Math.round((completed / shown.length) * 100) : 0}%` },
  ];

  const newSlot = () => setSlot({ date: week.includes(today) ? today : from, startTime: "09:00" });

  return (
    <div className="flex h-screen w-full overflow-hidden">
      <Sidebar />

      <main className="flex-1 flex flex-col h-full overflow-hidden bg-slate-50/50 pb-16 md:pb-20 xl:pb-0">
        <div className="flex-shrink-0 bg-white border-b border-[#e2e8f0] px-3 md:px-6 py-4 md:py-5">
          <div className="max-w-7xl mx-auto">
            <h2 className="text-xl md:text-3xl font-bold text-[#1e293b] tracking-tight">Schedule</h2>
            <div className="mt-2 flex flex-wrap items-center gap-2">
              <p className="mr-auto text-sm text-[#64748b]">{formatDate(from)} – {formatDate(to)}</p>
              <div className="flex items-center gap-1 bg-white border border-slate-200 rounded-lg p-1">
                <button type="button" aria-label="Previous week" onClick={() => setDay(addDays(day, -7))} className="p-1.5 hover:bg-slate-100 rounded">
                  <span aria-hidden="true" className="material-symbols-outlined block text-[18px]">chevron_left</span>
                </button>
                <button type="button" onClick={() => setDay(new Date())} className="px-2 py-1 text-xs font-medium hover:bg-slate-100 rounded">
                  Today
                </button>
                <button type="button" aria-label="Next week" onClick={() => setDay(addDays(day, 7))} className="p-1.5 hover:bg-slate-100 rounded">
                  <span aria-hidden="true" className="material-symbols-outlined block text-[18px]">chevron_right</span>
                </button>
              </div>
              <button
                type="button"
                onClick={newSlot}
                className="flex items-center gap-1.5 px-3 py-2 bg-[#00132c] hover:bg-[#0f2545] text-white text-xs font-medium rounded-lg"
              >
                <span aria-hidden="true" className="material-symbols-outlined text-[18px]">add</span>
                Add lesson
              </button>
            </div>

            <dl className="grid grid-cols-2 md:grid-cols-4 gap-2 md:gap-3 mt-4">
              {stats.map(({ label, value }) => (
                <div key={label} className="p-2.5 md:p-3 rounded-lg border border-slate-200 bg-white">
                  <dt className="text-xs text-slate-600 font-medium">{label}</dt>
                  <dd className="text-lg md:text-xl font-bold text-slate-900 mt-0.5">{lessons ? value : "–"}</dd>
                </div>
              ))}
            </dl>
          </div>
        </div>

        <div className="flex-1 overflow-auto p-3 md:p-6">
          <div className="max-w-7xl min-w-[900px] mx-auto bg-white rounded-xl border border-slate-200 shadow-sm grid grid-cols-[4rem_repeat(7,minmax(0,1fr))]">
            <div className="border-b border-slate-200" />
            {week.map((date, index) => (
              <h3
                key={date}
                className={`p-2 md:p-3 text-center border-l border-b border-slate-200 ${
                  date === today ? "bg-indigo-50 text-indigo-600" : "text-slate-900"
                }`}
              >
                <span className="block text-xs font-medium">{WEEKDAYS[index].label.slice(0, 3)}</span>
                <span className="text-lg font-bold">{fromIsoDate(date).getDate()}</span>
                {date === today && <span className="sr-only"> (today)</span>}
              </h3>
            ))}

            <div>
              {hours.map((hour) => (
                <p key={hour} style={{ height: HOUR_HEIGHT }} className="p-2 text-xs font-medium text-slate-600 border-b border-slate-200">
                  {twoDigits(hour)}
                </p>
              ))}
            </div>
            {week.map((date) => (
              <div key={date} className="relative border-l border-slate-200">
                {hours.map((hour) => (
                  <button
                    key={hour}
                    type="button"
                    aria-label={`Add lesson on ${formatDate(date)} at ${twoDigits(hour)}`}
                    onClick={() => setSlot({ date, startTime: twoDigits(hour) })}
                    style={{ height: HOUR_HEIGHT }}
                    className={`block w-full border-b border-slate-200 hover:bg-slate-50 ${date === today ? "bg-indigo-50/30" : ""}`}
                  />
                ))}
                {placeLessons(shown.filter((lesson) => lesson.date === date)).map((placed) => (
                  <CalendarEntry
                    key={placed.lesson.id}
                    {...placed}
                    name={nameOf(placed.lesson)}
                    color={colorOf(placed.lesson)}
                    overlaps={shown
                      .filter((other) => other.date === date && placed.lesson.conflicts.includes(other.id))
                      .map((other) => `${nameOf(other)} (${other.start_time})`)}
                    pixelsPerMinute={PIXELS_PER_MINUTE}
                    firstMinute={firstHour * 60}
                    onToggle={(lesson) => void toggle(lesson)}
                    onDelete={setToDelete}
                  />
                ))}
              </div>
            ))}
          </div>
        </div>
      </main>

      {slot && (
        <LessonDialog
          {...slot}
          students={students.filter((student) => student.status === "ACTIVE")}
          groups={groups}
          onClose={() => setSlot(null)}
          onCreated={() => {
            setSlot(null);
            void load();
          }}
        />
      )}

      {toDelete && (
        <ConfirmDialog
          title="Delete lesson?"
          confirmLabel="Delete"
          onCancel={() => setToDelete(null)}
          onConfirm={() => {
            setToDelete(null);
            void change(() => deleteLesson(toDelete.id));
          }}
        >
          “{toDelete.title}” with {nameOf(toDelete)} is deleted
          {toDelete.repeat === "WEEKLY" ? " on all its dates" : ""}, together with its entries in the lesson history.
        </ConfirmDialog>
      )}
    </div>
  );
}
