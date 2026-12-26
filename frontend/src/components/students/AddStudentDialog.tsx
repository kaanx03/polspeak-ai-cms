"use client";

import { useState } from "react";
import FormDialog, { FIELD } from "@/components/FormDialog";
import LevelSelect from "@/components/LevelSelect";
import type { CefrLevel, Group, NewStudent } from "@/lib/api";

interface AddStudentDialogProps {
  groups: Group[];
  onClose: () => void;
  onSave: (student: NewStudent & { email: string }, password: string) => Promise<void>;
}

/** Creates a student together with a login. */
export default function AddStudentDialog({ groups, onClose, onSave }: AddStudentDialogProps) {
  const [name, setName] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [level, setLevel] = useState<CefrLevel>("A1");
  const [groupId, setGroupId] = useState("");

  return (
    <FormDialog
      title="Add student"
      submitLabel="Add student"
      onClose={onClose}
      // The server chooses the initials and the colour
      onSubmit={() => onSave({ name: name.trim(), email: email.trim(), level, group_id: groupId || null }, password)}
    >
      <label className="block">
        Full name
        <input required value={name} maxLength={100} onChange={(e) => setName(e.target.value)} className={FIELD} />
      </label>
      <label className="block">
        Email
        <input required type="email" value={email} maxLength={254} onChange={(e) => setEmail(e.target.value)} className={FIELD} />
      </label>
      <label className="block">
        Password
        <input
          required
          value={password}
          minLength={8}
          maxLength={128}
          autoComplete="off"
          onChange={(e) => setPassword(e.target.value)}
          placeholder="At least 8 characters"
          className={`${FIELD} font-mono`}
        />
      </label>
      <p className="text-xs font-normal text-slate-500">The student signs in with this email and password.</p>
      <LevelSelect value={level} onChange={setLevel} />
      <label className="block">
        Group (optional)
        <select value={groupId} onChange={(e) => setGroupId(e.target.value)} className={FIELD}>
          <option value="">Individual lessons</option>
          {groups.map((group) => (
            <option key={group.id} value={group.id}>{group.name} ({group.level})</option>
          ))}
        </select>
      </label>
    </FormDialog>
  );
}
