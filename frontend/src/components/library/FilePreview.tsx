"use client";

import { useEffect, useRef } from "react";
import PdfViewer from "@/components/PdfViewer";
import { downloadUrl, type LibraryFile } from "@/lib/api";

/** Shows one file in a dialog. The browser closes it on Escape. */
export default function FilePreview({ file, onClose }: { file: LibraryFile; onClose: () => void }) {
  const dialog = useRef<HTMLDialogElement>(null);
  useEffect(() => dialog.current?.showModal(), []);

  return (
    <dialog
      ref={dialog}
      aria-label={file.name}
      onClose={onClose}
      className="m-auto bg-white rounded-2xl shadow-2xl max-w-4xl w-[calc(100%-2rem)] p-5 backdrop:bg-black/60"
    >
      <div className="flex items-center gap-3 mb-4">
        <h2 className="flex-1 min-w-0 truncate font-bold text-slate-900">{file.name}</h2>
        <a href={downloadUrl(file)} className="text-sm font-medium text-indigo-600 hover:underline">
          Download
        </a>
        <button
          type="button"
          aria-label="Close"
          onClick={() => dialog.current?.close()}
          className="size-9 rounded-full hover:bg-slate-100 flex items-center justify-center"
        >
          <span aria-hidden="true" className="material-symbols-outlined">close</span>
        </button>
      </div>
      <Content file={file} />
    </dialog>
  );
}

function Content({ file }: { file: LibraryFile }) {
  switch (file.type) {
    case "PDF":
      return <PdfViewer url={file.url} title={file.name} className="h-[70vh]" />;
    case "IMAGE":
      return <img src={file.url} alt={file.name} className="mx-auto max-h-[70vh] object-contain" />;
    case "AUDIO":
      return <audio controls src={file.url} className="w-full" />;
    case "VIDEO":
      return <video controls src={file.url} className="mx-auto max-h-[70vh] w-full" />;
    case "DOCUMENT":
      return <p className="py-10 text-center text-sm text-slate-500">Download this document to read it.</p>;
  }
}
