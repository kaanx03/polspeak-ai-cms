"use client";

import Link from "next/link";
import { useState } from "react";
import { useLibrary, type LibraryFile } from "@/contexts/LibraryContext";
import { newId } from "@/lib/id";
import type { LessonModule } from "@/lib/lesson/modules";

export const LIBRARY_FILE = "library-file";

const KINDS = [
  { type: "all", label: "All" },
  { type: "pdf", label: "PDF" },
  { type: "image", label: "Images" },
  { type: "audio", label: "Audio" },
] as const;

const ICONS: Partial<Record<LibraryFile["type"], string>> = {
  pdf: "picture_as_pdf",
  image: "image",
  audio: "headphones",
};

/** A module that shows a library file, or null for a kind that lessons cannot show. */
export function moduleFromFile({ type, url, name }: LibraryFile): LessonModule | null {
  const id = newId();
  switch (type) {
    case "pdf":
      return { id, type: "pdf", url, name };
    case "image":
      return {
        id,
        type: "image",
        items: [{ id: newId(), image_url: url, image_name: name, caption: name, orientation: "LANDSCAPE" }],
      };
    case "audio":
      return {
        id,
        type: "audio",
        play_mode: "CONTROLS",
        items: [{ id: newId(), audio_url: url, audio_name: name, title: name }],
      };
    default:
      return null;
  }
}

/** Library files that are added to the lesson by a click or by dragging. */
export default function LibraryPanel({ onPick }: { onPick: (file: LibraryFile) => void }) {
  const { files, folders } = useLibrary();
  const [kind, setKind] = useState<(typeof KINDS)[number]["type"]>("all");
  const [folderId, setFolderId] = useState("");
  const shown = files.filter(
    (file) => file.type in ICONS && (kind === "all" || file.type === kind) && (file.folderId ?? "") === folderId,
  );

  return (
    <div className="mt-8 pt-8 border-t border-slate-200 space-y-3">
      <h4 className="text-xs font-bold text-slate-500 uppercase tracking-wider flex items-center justify-between">
        Library Files
        <Link href="/library" aria-label="Open library" className="text-indigo-600">
          <span aria-hidden="true" className="material-symbols-outlined text-[16px]">open_in_new</span>
        </Link>
      </h4>
      {folders.length > 0 && (
        <select
          aria-label="Folder"
          value={folderId}
          onChange={(e) => setFolderId(e.target.value)}
          className="w-full px-2 py-1.5 border border-slate-200 rounded-lg text-xs"
        >
          <option value="">No folder</option>
          {folders.map((folder) => (
            <option key={folder.id} value={folder.id}>{folder.name}</option>
          ))}
        </select>
      )}
      <div className="flex gap-1 flex-wrap">
        {KINDS.map(({ type, label }) => (
          <button
            key={type}
            type="button"
            aria-pressed={kind === type}
            onClick={() => setKind(type)}
            className={`px-2 py-1 text-[10px] rounded ${
              kind === type ? "bg-indigo-100 text-indigo-700" : "bg-slate-100 text-slate-600 hover:bg-slate-200"
            }`}
          >
            {label}
          </button>
        ))}
      </div>
      <div className="flex flex-col gap-2 max-h-64 overflow-y-auto">
        {shown.length === 0 && <p className="text-xs text-slate-400 text-center py-4">No files here</p>}
        {shown.map((file) => (
          <button
            key={file.id}
            type="button"
            draggable
            onDragStart={(e) => e.dataTransfer.setData(LIBRARY_FILE, file.id)}
            onClick={() => onPick(file)}
            className="flex items-center gap-2 p-2 rounded-lg bg-slate-50 hover:bg-indigo-50 border border-slate-200 hover:border-indigo-300 text-left"
          >
            <span aria-hidden="true" className="material-symbols-outlined text-[18px] text-slate-500">{ICONS[file.type]}</span>
            <span className="text-xs font-medium text-slate-900 truncate">{file.name}</span>
          </button>
        ))}
      </div>
    </div>
  );
}
