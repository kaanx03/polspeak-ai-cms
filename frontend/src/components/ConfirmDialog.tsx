"use client";

import { useEffect, useRef, type ReactNode } from "react";

interface ConfirmDialogProps {
  title: string;
  confirmLabel: string;
  children: ReactNode;
  onConfirm: () => void;
  onCancel: () => void;
}

/** Asks before something is deleted. The browser keeps the focus inside and closes it on Escape. */
export default function ConfirmDialog({ title, confirmLabel, children, onConfirm, onCancel }: ConfirmDialogProps) {
  const dialog = useRef<HTMLDialogElement>(null);
  useEffect(() => dialog.current?.showModal(), []);

  return (
    <dialog
      ref={dialog}
      aria-label={title}
      onClose={onCancel}
      className="m-auto bg-white rounded-2xl shadow-2xl max-w-md w-[calc(100%-2rem)] p-6 backdrop:bg-black/50"
    >
      <div className="flex items-center gap-3 mb-4">
        <span className="size-12 rounded-full bg-red-100 flex items-center justify-center">
          <span aria-hidden="true" className="material-symbols-outlined text-red-600 text-2xl">warning</span>
        </span>
        <h3 className="text-lg font-bold text-slate-900">{title}</h3>
      </div>
      <div className="mb-6 text-sm text-slate-600">{children}</div>
      <div className="flex gap-3">
        <button
          type="button"
          onClick={onCancel}
          className="flex-1 px-4 py-2.5 bg-slate-100 hover:bg-slate-200 text-slate-700 font-medium rounded-lg transition-colors"
        >
          Cancel
        </button>
        <button
          type="button"
          onClick={onConfirm}
          className="flex-1 px-4 py-2.5 bg-red-600 hover:bg-red-700 text-white font-medium rounded-lg transition-colors"
        >
          {confirmLabel}
        </button>
      </div>
    </dialog>
  );
}
