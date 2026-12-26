"use client";

import { useState } from "react";
import FormDialog, { FIELD } from "@/components/FormDialog";
import { createLibraryFolder, updateLibraryFolder, type LibraryFolder } from "@/lib/api";

/** Tailwind classes of the folder icon, stored with the folder. */
export const FOLDER_COLORS: Record<string, string> = {
  blue: "bg-blue-500",
  green: "bg-green-500",
  purple: "bg-purple-500",
  orange: "bg-orange-500",
  pink: "bg-pink-500",
  teal: "bg-teal-500",
};

interface FolderDialogProps {
  /** Missing for a new folder. */
  folder?: LibraryFolder;
  onSaved: () => Promise<void>;
  onClose: () => void;
}

export default function FolderDialog({ folder, onSaved, onClose }: FolderDialogProps) {
  const [name, setName] = useState(folder?.name ?? "");
  const [color, setColor] = useState(folder?.color ?? "blue");

  const save = async () => {
    const values = { name: name.trim(), color };
    await (folder ? updateLibraryFolder(folder.id, values) : createLibraryFolder(values));
    await onSaved();
    onClose();
  };

  return (
    <FormDialog
      title={folder ? "Edit folder" : "New folder"}
      submitLabel="Save"
      canSubmit={name.trim() !== ""}
      onSubmit={save}
      onClose={onClose}
    >
      <label className="block">
        Name
        <input value={name} maxLength={100} onChange={(e) => setName(e.target.value)} className={FIELD} />
      </label>
      <fieldset>
        <legend>Color</legend>
        <div className="mt-2 flex gap-3">
          {Object.entries(FOLDER_COLORS).map(([value, style]) => (
            <label key={value} className={`size-8 rounded-full cursor-pointer ${style} has-checked:ring-2 ring-offset-2 ring-slate-500`}>
              <input
                type="radio"
                name="color"
                aria-label={value}
                checked={color === value}
                onChange={() => setColor(value)}
                className="sr-only"
              />
            </label>
          ))}
        </div>
      </fieldset>
    </FormDialog>
  );
}
