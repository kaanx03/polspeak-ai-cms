"use client";

import { useState } from "react";
import FormDialog, { FIELD } from "@/components/FormDialog";
import LevelSelect from "@/components/LevelSelect";
import type { Group, Student, StudentUpdate } from "@/lib/api";
import WeeklyTime from "./WeeklyTime";

const CONTACTS = [
  { field: "email", label: "Email", type: "email", maxLength: 254 },
  { field: "phone", label: "Phone", type: "tel", maxLength: 40 },
  { field: "parent_name", label: "Parent or guardian", type: "text", maxLength: 100 },
  { field: "parent_email", label: "Parent's email", type: "email", maxLength: 254 },
  { field: "parent_phone", label: "Parent's phone", type: "tel", maxLength: 40 },
] as const;

interface EditStudentDialogProps {
  student: Student;
  groups: Group[];
  onClose: () => void;
  onSave: (changes: StudentUpdate) => Promise<void>;
}

export default function EditStudentDialog({ student, groups, onClose, onSave }: EditStudentDialogProps) {
  const [form, setForm] = useState({
    name: student.name,
    level: student.level,
    status: student.status,
    group_id: student.group_id ?? "",
    email: student.email ?? "",
    phone: student.phone ?? "",
    parent_name: student.parent_name ?? "",
    parent_email: student.parent_email ?? "",
    parent_phone: student.parent_phone ?? "",
    notes: student.notes ?? "",
  });
  const [schedule, setSchedule] = useState(student.recurring_schedule ?? null);
  const change = (changes: Partial<typeof form>) => setForm({ ...form, ...changes });
  /** An empty field clears the value. */
  const orNull = (value: string) => value.trim() || null;

  return (
    <FormDialog
      title="Edit student"
      submitLabel="Save changes"
      onClose={onClose}
      onSubmit={() =>
        onSave({
          name: form.name.trim(),
          level: form.level,
          status: form.status,
          group_id: orNull(form.group_id),
          email: orNull(form.email),
          phone: orNull(form.phone),
          parent_name: orNull(form.parent_name),
          parent_email: orNull(form.parent_email),
          parent_phone: orNull(form.parent_phone),
          notes: orNull(form.notes),
          // The weekly time of a group applies to its members
          recurring_schedule: form.group_id ? null : schedule,
        })
      }
    >
      <label className="block">
        Full name
        <input required value={form.name} maxLength={100} onChange={(e) => change({ name: e.target.value })} className={FIELD} />
      </label>
      <LevelSelect value={form.level} onChange={(level) => change({ level })} />
      <div className="grid grid-cols-2 gap-3">
        <label>
          Status
          <select
            value={form.status}
            onChange={(e) => change({ status: e.target.value === "PAUSED" ? "PAUSED" : "ACTIVE" })}
            className={FIELD}
          >
            <option value="ACTIVE">Active</option>
            <option value="PAUSED">Paused</option>
          </select>
        </label>
        <label>
          Group
          <select value={form.group_id} onChange={(e) => change({ group_id: e.target.value })} className={FIELD}>
            <option value="">Individual lessons</option>
            {groups.map((group) => (
              <option key={group.id} value={group.id}>{group.name} ({group.level})</option>
            ))}
          </select>
        </label>
        {CONTACTS.map(({ field, label, ...input }) => (
          <label key={field}>
            {label}
            <input {...input} value={form[field]} onChange={(e) => change({ [field]: e.target.value })} className={FIELD} />
          </label>
        ))}
      </div>
      {!form.group_id && <WeeklyTime value={schedule} onChange={setSchedule} />}
      <label className="block">
        Notes
        <textarea rows={3} value={form.notes} maxLength={5000} onChange={(e) => change({ notes: e.target.value })} className={FIELD} />
      </label>
    </FormDialog>
  );
}
