"use client";

import { useState } from "react";
import FormDialog, { FIELD } from "@/components/FormDialog";
import {
  createLesson,
  type Group,
  type Lesson,
  type NewScheduledLesson,
  type Student,
} from "@/lib/api";
import { currentTimeZone } from "@/lib/format";

const TYPES: { value: Lesson["type"]; label: string }[] = [
  { value: "REGULAR", label: "Regular" },
  { value: "TRIAL", label: "Trial" },
  { value: "MAKEUP", label: "Makeup" },
];

interface LessonDialogProps {
  students: Student[];
  groups: Group[];
  date: string;
  startTime: string;
  onClose: () => void;
  onCreated: () => void;
}

export default function LessonDialog({ students, groups, date: firstDate, startTime, onClose, onCreated }: LessonDialogProps) {
  /** "student:<id>" or "group:<id>". */
  const [target, setTarget] = useState("");
  const [title, setTitle] = useState("");
  const [date, setDate] = useState(firstDate);
  const [start, setStart] = useState(startTime);
  const [end, setEnd] = useState(`${String(Math.min(Number(startTime.slice(0, 2)) + 1, 23)).padStart(2, "0")}${startTime.slice(2)}`);
  const [type, setType] = useState<Lesson["type"]>("REGULAR");
  const [weekly, setWeekly] = useState(false);

  const submit = async () => {
    const [kind, id] = target.split(":");
    const lesson: NewScheduledLesson = {
      ...(kind === "group" ? { group_id: id } : { student_id: id }),
      title: title.trim(),
      date,
      start_time: start,
      end_time: end,
      time_zone: currentTimeZone(),
      type,
      repeat: weekly ? "WEEKLY" : "NONE",
    };
    await createLesson(lesson);
    onCreated();
  };

  return (
    <FormDialog title="Add lesson" submitLabel="Add lesson" onSubmit={submit} onClose={onClose}>
      <label className="block">
        Student or group
        <select required value={target} onChange={(e) => setTarget(e.target.value)} className={FIELD}>
          <option value="">Select…</option>
          <optgroup label="Students">
            {students.map((student) => (
              <option key={student.id} value={`student:${student.id}`}>{student.name} ({student.level})</option>
            ))}
          </optgroup>
          <optgroup label="Groups">
            {groups.map((group) => (
              <option key={group.id} value={`group:${group.id}`}>{group.name}</option>
            ))}
          </optgroup>
        </select>
      </label>
      <label className="block">
        Lesson title
        <input
          required
          value={title}
          maxLength={200}
          onChange={(e) => setTitle(e.target.value)}
          placeholder="e.g., Grammar: Present Tense"
          className={FIELD}
        />
      </label>
      <div className="grid grid-cols-3 gap-3">
        <label>
          Date
          <input required type="date" value={date} onChange={(e) => setDate(e.target.value)} className={FIELD} />
        </label>
        <label>
          Start time
          <input required type="time" value={start} onChange={(e) => setStart(e.target.value)} className={FIELD} />
        </label>
        <label>
          End time
          <input required type="time" value={end} onChange={(e) => setEnd(e.target.value)} className={FIELD} />
        </label>
      </div>
      <fieldset className="flex gap-4">
        <legend className="mb-1">Lesson type</legend>
        {TYPES.map(({ value, label }) => (
          <label key={value} className="flex items-center gap-1.5">
            <input type="radio" name="type" checked={type === value} onChange={() => setType(value)} />
            {label}
          </label>
        ))}
      </fieldset>
      <label className="flex items-center gap-2">
        <input type="checkbox" checked={weekly} onChange={(e) => setWeekly(e.target.checked)} />
        Repeat every week
      </label>
    </FormDialog>
  );
}
