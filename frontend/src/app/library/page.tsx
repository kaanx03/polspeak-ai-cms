"use client";

import { useState, type DragEvent } from "react";
import ConfirmDialog from "@/components/ConfirmDialog";
import Sidebar from "@/components/Sidebar";
import DeleteFileDialog from "@/components/library/DeleteFileDialog";
import FileDialog from "@/components/library/FileDialog";
import FilePreview from "@/components/library/FilePreview";
import FolderDialog, { FOLDER_COLORS } from "@/components/library/FolderDialog";
import { KINDS } from "@/components/library/kinds";
import { useToast } from "@/contexts/ToastContext";
import { useLibrary } from "@/hooks/useLibrary";
import {
  deleteLibraryFile,
  deleteLibraryFolder,
  downloadUrl,
  errorMessage,
  updateLibraryFile,
  uploadFile,
  type LibraryFile,
  type LibraryFolder,
} from "@/lib/api";
import { formatDate, formatFileSize } from "@/lib/format";

type Kind = LibraryFile["type"] | "ALL";
type Dialog =
  | { type: "preview" | "editFile" | "deleteFile"; file: LibraryFile }
  | { type: "editFolder"; folder?: LibraryFolder }
  | { type: "deleteFolder"; folder: LibraryFolder };

const ICON_BUTTON = "size-9 rounded-lg flex items-center justify-center text-slate-500 hover:bg-slate-100";

export default function LibraryPage() {
  const { showToast } = useToast();
  const { files, folders, reload } = useLibrary();
  const [search, setSearch] = useState("");
  const [kind, setKind] = useState<Kind>("ALL");
  const [folderId, setFolderId] = useState<string | null>(null);
  const [uploading, setUploading] = useState<string[]>([]);
  const [dialog, setDialog] = useState<Dialog | null>(null);

  const folder = folders.find(({ id }) => id === folderId);
  const wanted = search.trim().toLowerCase();
  const shown = files
    .filter((file) => kind === "ALL" || file.type === kind)
    // A search looks everywhere, the folders are for browsing.
    .filter((file) => (wanted ? file.name.toLowerCase().includes(wanted) : (file.folder_id ?? null) === folderId))
    .sort((a, b) => Number(b.is_pinned) - Number(a.is_pinned));

  /** Runs a change, shows the new state, and says what went wrong. */
  const change = async (action: () => Promise<unknown>) => {
    try {
      await action();
      await reload();
    } catch (error) {
      showToast(errorMessage(error), "error");
    }
  };

  // One after the other: a refused file does not stop the rest.
  const upload = async (chosen: File[]) => {
    setUploading(chosen.map(({ name }) => name));
    for (const file of chosen) {
      try {
        await uploadFile(file, { folderId });
      } catch (error) {
        showToast(`${file.name}: ${errorMessage(error)}`, "error");
      }
      setUploading((rest) => rest.slice(1));
    }
    await reload();
  };

  const drop = (event: DragEvent) => {
    event.preventDefault();
    void upload(Array.from(event.dataTransfer.files));
  };

  const removeFolder = async (removed: LibraryFolder) => {
    setDialog(null);
    await change(() => deleteLibraryFolder(removed.id));
    setFolderId(null);
  };

  return (
    <div className="flex h-screen bg-slate-50">
      <Sidebar />
      <main onDragOver={(e) => e.preventDefault()} onDrop={drop} className="flex-1 overflow-y-auto p-4 pb-28 md:p-8 xl:pb-8">
        <header className="flex flex-wrap items-center gap-3 mb-6 xl:pr-14">
          {/* The bell and the profile are at the top right. */}
          <h1 className="w-full pr-28 sm:w-auto sm:pr-0 mr-auto text-2xl font-bold text-slate-900 truncate">
            {folder ? (
              <>
                <button type="button" onClick={() => setFolderId(null)} className="text-slate-400 hover:text-slate-700">
                  Library
                </button>
                {` / ${folder.name}`}
              </>
            ) : (
              "Library"
            )}
          </h1>
          <button
            type="button"
            onClick={() => setDialog({ type: "editFolder" })}
            className="px-4 py-2.5 rounded-lg border border-slate-200 bg-white hover:bg-slate-100 text-sm font-medium"
          >
            New folder
          </button>
          <label className="px-4 py-2.5 rounded-lg bg-indigo-600 hover:bg-indigo-700 text-white text-sm font-medium cursor-pointer focus-within:ring-2 ring-offset-2 ring-indigo-400">
            Upload files
            <input
              type="file"
              multiple
              disabled={uploading.length > 0}
              className="sr-only"
              onChange={(e) => {
                void upload(Array.from(e.target.files ?? []));
                e.target.value = "";
              }}
            />
          </label>
        </header>

        <div className="flex flex-wrap items-center gap-2 mb-6">
          <input
            type="search"
            aria-label="Search files"
            placeholder="Search all files…"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            className="w-full sm:w-64 px-3 py-2 text-sm border border-slate-200 rounded-lg bg-white"
          />
          {(["ALL", ...Object.keys(KINDS)] as Kind[]).map((value) => (
            <button
              key={value}
              type="button"
              aria-pressed={kind === value}
              onClick={() => setKind(value)}
              className={`px-3 py-1.5 rounded-full text-xs font-medium ${
                kind === value ? "bg-indigo-600 text-white" : "bg-white border border-slate-200 text-slate-600 hover:bg-slate-100"
              }`}
            >
              {value === "ALL" ? "All" : KINDS[value].label}
            </button>
          ))}
        </div>

        {uploading.length > 0 && (
          <p role="status" className="mb-4 text-sm text-indigo-700">
            Uploading {uploading[0]}… {uploading.length > 1 && `${uploading.length - 1} more to go.`}
          </p>
        )}

        {!folder && !wanted && folders.length > 0 && (
          <ul aria-label="Folders" className="grid grid-cols-2 md:grid-cols-3 xl:grid-cols-4 gap-3 mb-6">
            {folders.map((entry) => (
              <li key={entry.id}>
                <button
                  type="button"
                  onClick={() => setFolderId(entry.id)}
                  className="w-full flex items-center gap-3 p-3 rounded-xl bg-white border border-slate-200 hover:border-indigo-300 text-left"
                >
                  <span className={`size-9 shrink-0 rounded-lg flex items-center justify-center text-white ${FOLDER_COLORS[entry.color] ?? "bg-slate-500"}`}>
                    <span aria-hidden="true" className="material-symbols-outlined">folder</span>
                  </span>
                  <span className="min-w-0">
                    <span className="block truncate text-sm font-medium text-slate-900">{entry.name}</span>
                    <span className="text-xs text-slate-500">
                      {files.filter((file) => file.folder_id === entry.id).length} files
                    </span>
                  </span>
                </button>
              </li>
            ))}
          </ul>
        )}

        {folder && (
          <div className="flex gap-4 mb-4 text-sm">
            <button type="button" onClick={() => setDialog({ type: "editFolder", folder })} className="text-indigo-600 hover:underline">
              Edit folder
            </button>
            <button type="button" onClick={() => setDialog({ type: "deleteFolder", folder })} className="text-red-600 hover:underline">
              Delete folder
            </button>
          </div>
        )}

        {shown.length === 0 ? (
          <p className="py-16 text-center text-sm text-slate-500">
            {wanted ? "No file has this name." : "No files here. Upload some, or drop them on this page."}
          </p>
        ) : (
          <ul aria-label="Files" className="rounded-xl bg-white border border-slate-200 divide-y divide-slate-100">
            {shown.map((file) => (
              <li key={file.id} className="flex flex-wrap items-center gap-1 px-3 py-2">
                <button
                  type="button"
                  onClick={() => setDialog({ type: "preview", file })}
                  className="w-full sm:w-auto sm:flex-1 min-w-0 flex items-center gap-3 text-left"
                >
                  <span aria-hidden="true" className="material-symbols-outlined text-slate-500">{KINDS[file.type].icon}</span>
                  <span className="min-w-0">
                    <span className="block truncate text-sm font-medium text-slate-900">{file.name}</span>
                    <span className="text-xs text-slate-500">
                      {formatFileSize(file.size)}, {formatDate(file.created_at)}
                    </span>
                  </span>
                </button>
                <button
                  type="button"
                  aria-label={`Pin ${file.name}`}
                  aria-pressed={file.is_pinned}
                  onClick={() => void change(() => updateLibraryFile(file.id, { is_pinned: !file.is_pinned }))}
                  className={`${ICON_BUTTON} ${file.is_pinned ? "bg-amber-100 text-amber-700" : ""}`}
                >
                  <span aria-hidden="true" className="material-symbols-outlined">push_pin</span>
                </button>
                <a href={downloadUrl(file)} aria-label={`Download ${file.name}`} className={ICON_BUTTON}>
                  <span aria-hidden="true" className="material-symbols-outlined">download</span>
                </a>
                <button
                  type="button"
                  aria-label={`Edit ${file.name}`}
                  onClick={() => setDialog({ type: "editFile", file })}
                  className={ICON_BUTTON}
                >
                  <span aria-hidden="true" className="material-symbols-outlined">edit</span>
                </button>
                <button
                  type="button"
                  aria-label={`Delete ${file.name}`}
                  onClick={() => setDialog({ type: "deleteFile", file })}
                  className={ICON_BUTTON}
                >
                  <span aria-hidden="true" className="material-symbols-outlined">delete</span>
                </button>
              </li>
            ))}
          </ul>
        )}
      </main>

      {dialog?.type === "preview" && <FilePreview file={dialog.file} onClose={() => setDialog(null)} />}
      {dialog?.type === "editFile" && (
        <FileDialog file={dialog.file} folders={folders} onSaved={reload} onClose={() => setDialog(null)} />
      )}
      {dialog?.type === "deleteFile" && (
        <DeleteFileDialog
          file={dialog.file}
          onCancel={() => setDialog(null)}
          onConfirm={() => {
            setDialog(null);
            void change(() => deleteLibraryFile(dialog.file.id));
          }}
        />
      )}
      {dialog?.type === "editFolder" && (
        <FolderDialog folder={dialog.folder} onSaved={reload} onClose={() => setDialog(null)} />
      )}
      {dialog?.type === "deleteFolder" && (
        <ConfirmDialog
          title="Delete folder"
          confirmLabel="Delete"
          onCancel={() => setDialog(null)}
          onConfirm={() => void removeFolder(dialog.folder)}
        >
          “{dialog.folder.name}” will be deleted. The files in it stay in the library.
        </ConfirmDialog>
      )}
    </div>
  );
}
