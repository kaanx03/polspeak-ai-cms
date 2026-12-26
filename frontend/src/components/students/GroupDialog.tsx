"use client";

import { useState } from "react";
import FormDialog, { FIELD } from "@/components/FormDialog";
import LevelSelect from "@/components/LevelSelect";
import type { Group, NewGroup } from "@/lib/api";
import WeeklyTime from "./WeeklyTime";

interface GroupDialogProps {
  /** The group to change, or nothing for a new one. */
  group?: Group;
  onClose: () => void;
  onSave: (group: NewGroup) => Promise<void>;
}

export default function GroupDialog({ group, onClose, onSave }: GroupDialogProps) {
  const [name, setName] = useState(group?.name ?? "");
  const [level, setLevel] = useState(group?.level ?? "A1");
  const [notes, setNotes] = useState(group?.notes ?? "");
  const [schedule, setSchedule] = useState(group?.recurring_schedule ?? null);

  return (
    <FormDialog
      title={group ? "Edit group" : "New group"}
      submitLabel={group ? "Save changes" : "Create group"}
      onClose={onClose}
      onSubmit={() => onSave({ name: name.trim(), level, notes: notes.trim() || null, recurring_schedule: schedule })}
    >
      <label className="block">
        Name
        <input
          required
          value={name}
          maxLength={100}
          onChange={(e) => setName(e.target.value)}
          placeholder="e.g., Morning group"
          className={FIELD}
        />
      </label>
      <LevelSelect value={level} onChange={setLevel} />
      <WeeklyTime value={schedule} onChange={setSchedule} />
      <label className="block">
        Notes
        <textarea rows={3} value={notes} maxLength={5000} onChange={(e) => setNotes(e.target.value)} className={FIELD} />
      </label>
    </FormDialog>
  );
}
