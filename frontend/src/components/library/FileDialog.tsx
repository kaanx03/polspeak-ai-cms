"use client";

import { useState } from "react";
import FormDialog, { FIELD } from "@/components/FormDialog";
import { updateLibraryFile, type LibraryFile, type LibraryFolder } from "@/lib/api";

interface FileDialogProps {
  file: LibraryFile;
  folders: LibraryFolder[];
  onSaved: () => Promise<void>;
  onClose: () => void;
}

/** Renames a file or moves it to another folder. */
export default function FileDialog({ file, folders, onSaved, onClose }: FileDialogProps) {
  const [name, setName] = useState(file.name);
  const [folderId, setFolderId] = useState(file.folder_id ?? "");

  const save = async () => {
    await updateLibraryFile(file.id, { name: name.trim(), folder_id: folderId || null });
    await onSaved();
    onClose();
  };

  return (
    <FormDialog title="Edit file" submitLabel="Save" canSubmit={name.trim() !== ""} onSubmit={save} onClose={onClose}>
      <label className="block">
        Name
        <input value={name} maxLength={255} onChange={(e) => setName(e.target.value)} className={FIELD} />
      </label>
      <label className="block">
        Folder
        <select value={folderId} onChange={(e) => setFolderId(e.target.value)} className={FIELD}>
          <option value="">No folder</option>
          {folders.map((folder) => (
            <option key={folder.id} value={folder.id}>{folder.name}</option>
          ))}
        </select>
      </label>
    </FormDialog>
  );
}
