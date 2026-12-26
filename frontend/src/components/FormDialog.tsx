"use client";

import { useEffect, useRef, useState, type FormEvent, type ReactNode } from "react";
import { errorMessage } from "@/lib/api";

/** Tailwind classes of an input, select or textarea in a dialog. */
export const FIELD =
  "mt-1 block w-full px-3 py-2 text-sm font-normal border border-slate-200 rounded-lg bg-white focus:outline-none focus:ring-2 focus:ring-indigo-300";

interface FormDialogProps {
  title: string;
  submitLabel: string;
  /** Saves the form. An error is shown in the dialog, which stays open. */
  onSubmit: () => Promise<void>;
  onClose: () => void;
  canSubmit?: boolean;
  /** Shown to the left of the buttons. */
  footer?: ReactNode;
  children: ReactNode;
}

/** A form in a modal dialog. The browser keeps the focus inside and closes it on Escape. */
export default function FormDialog({ title, submitLabel, onSubmit, onClose, canSubmit = true, footer, children }: FormDialogProps) {
  const dialog = useRef<HTMLDialogElement>(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");

  useEffect(() => dialog.current?.showModal(), []);

  const submit = async (event: FormEvent) => {
    event.preventDefault();
    setBusy(true);
    setError("");
    try {
      await onSubmit();
    } catch (e) {
      setError(errorMessage(e));
    } finally {
      setBusy(false);
    }
  };

  return (
    <dialog
      ref={dialog}
      aria-label={title}
      onClose={onClose}
      className="m-auto bg-white rounded-2xl shadow-2xl max-w-lg w-[calc(100%-2rem)] p-6 backdrop:bg-black/50"
    >
      <form onSubmit={(event) => void submit(event)} className="space-y-4 text-sm font-medium text-slate-700">
        <h2 className="text-lg font-bold text-slate-900">{title}</h2>
        {children}
        {error && <p role="alert" className="text-red-600">{error}</p>}
        <div className="flex items-center justify-end gap-3 pt-2">
          {footer && <div className="mr-auto text-xs font-normal text-slate-500">{footer}</div>}
          <button type="button" onClick={() => dialog.current?.close()} className="px-4 py-2.5 bg-slate-100 hover:bg-slate-200 rounded-lg">
            Cancel
          </button>
          <button
            type="submit"
            disabled={busy || !canSubmit}
            className="px-4 py-2.5 bg-indigo-600 hover:bg-indigo-700 text-white rounded-lg disabled:opacity-50"
          >
            {submitLabel}
          </button>
        </div>
      </form>
    </dialog>
  );
}
