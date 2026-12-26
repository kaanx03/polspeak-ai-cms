"use client";

import { useId, useRef, useState, type ReactNode, type RefObject } from "react";
import { useToast } from "@/contexts/ToastContext";
import { errorMessage, uploadFile } from "@/lib/api";
import { features } from "@/lib/features";
import { addressFrom } from "@/lib/lesson/addresses";
import { processFileForUpload } from "@/lib/upload";

const BOX =
  "w-full bg-white rounded border border-slate-200 px-3 py-2 text-sm focus:ring-2 focus:ring-indigo-500 focus:border-transparent";

interface FieldProps {
  label: string;
  value: string | undefined;
  onChange: (value: string) => void;
  placeholder?: string;
  maxLength?: number;
  /** Shows the label above the field; otherwise only screen readers get it. */
  showLabel?: boolean;
}

export function TextField({ label, value, onChange, placeholder, maxLength, showLabel }: FieldProps) {
  return (
    <label className="block flex-1 min-w-0">
      {showLabel && <span className="block text-xs text-slate-500 mb-1">{label}</span>}
      <input
        type="text"
        aria-label={label}
        value={value ?? ""}
        maxLength={maxLength}
        placeholder={placeholder ?? label}
        onChange={(e) => onChange(e.target.value)}
        className={BOX}
      />
    </label>
  );
}

const MARKS = [
  { mark: "**", name: "Bold", letter: "B", style: "font-bold" },
  { mark: "*", name: "Italic", letter: "I", style: "italic" },
  { mark: "__", name: "Underline", letter: "U", style: "underline" },
];

interface MarkButtonsProps {
  target: RefObject<HTMLTextAreaElement | null>;
  value: string;
  onChange: (value: string) => void;
}

/** Puts the marks for bold, italic and underlined text around the selection. */
function MarkButtons({ target, value, onChange }: MarkButtonsProps) {
  const wrap = (mark: string) => {
    const area = target.current;
    if (!area || area.selectionStart === area.selectionEnd) return;
    const { selectionStart: start, selectionEnd: end } = area;
    onChange(value.slice(0, start) + mark + value.slice(start, end) + mark + value.slice(end));
    area.focus();
  };

  return MARKS.map(({ mark, name, letter, style }) => (
    <button
      key={mark}
      type="button"
      aria-label={name}
      title={`${name} (select text first)`}
      // Keeps the selection in the text field
      onMouseDown={(e) => e.preventDefault()}
      onClick={() => wrap(mark)}
      className="flex items-center justify-center size-8 rounded border border-slate-200 bg-white hover:bg-slate-100 transition-colors text-sm"
    >
      <span className={style}>{letter}</span>
    </button>
  ));
}

interface MarkedTextProps extends FieldProps {
  rows?: number;
  background?: string;
  /** Adds a button that puts a blank at the cursor. */
  onInsertBlank?: (position: number) => void;
  tools?: ReactNode;
}

/** A text with formatting buttons. */
export function MarkedText({
  label,
  value = "",
  onChange,
  placeholder,
  maxLength,
  rows = 3,
  background,
  onInsertBlank,
  tools,
}: MarkedTextProps) {
  const area = useRef<HTMLTextAreaElement>(null);
  return (
    <div className="space-y-2">
      <div className="flex items-center gap-2 flex-wrap">
        {onInsertBlank && (
          <button
            type="button"
            onMouseDown={(e) => e.preventDefault()}
            onClick={() => onInsertBlank(area.current?.selectionStart ?? value.length)}
            className="flex items-center gap-1 px-2 h-8 rounded border border-slate-200 bg-white hover:bg-slate-100 transition-colors text-xs font-medium"
          >
            <span aria-hidden="true" className="material-symbols-outlined text-[16px]">add</span>
            Blank
          </button>
        )}
        <MarkButtons target={area} value={value} onChange={onChange} />
        {tools}
      </div>
      <textarea
        ref={area}
        aria-label={label}
        rows={rows}
        value={value}
        maxLength={maxLength}
        placeholder={placeholder}
        onChange={(e) => onChange(e.target.value)}
        className={BOX}
        style={{ backgroundColor: background }}
      />
    </div>
  );
}

export function RemoveButton({ label, onClick, disabled }: { label: string; onClick: () => void; disabled?: boolean }) {
  return (
    <button
      type="button"
      aria-label={label}
      title={label}
      disabled={disabled}
      onClick={onClick}
      className="p-1.5 rounded text-slate-400 hover:bg-red-50 hover:text-red-600 disabled:opacity-30 disabled:pointer-events-none"
    >
      <span aria-hidden="true" className="material-symbols-outlined text-[18px] block">close</span>
    </button>
  );
}

export function AddButton({ children, onClick, disabled }: { children: ReactNode; onClick: () => void; disabled?: boolean }) {
  return (
    <button
      type="button"
      disabled={disabled}
      onClick={onClick}
      className="inline-flex items-center gap-1 text-xs font-medium text-indigo-600 hover:text-indigo-700 disabled:opacity-40"
    >
      <span aria-hidden="true" className="material-symbols-outlined text-[16px]">add</span>
      {children}
    </button>
  );
}

const ACCEPT = { image: "image/*", audio: "audio/*", pdf: "application/pdf" };

interface MediaFieldProps {
  kind: keyof typeof ACCEPT;
  label: string;
  url: string | undefined;
  onChange: (file: { url?: string; name?: string }) => void;
}

/** A picture, recording or document: an uploaded file, or the address of one on the web. */
export function MediaField({ kind, label, url, onChange }: MediaFieldProps) {
  const { showToast } = useToast();
  const [uploading, setUploading] = useState(false);
  const id = useId();

  const upload = async (file: File | undefined) => {
    if (!file) return;
    setUploading(true);
    try {
      const { processedFile, valid, message } = await processFileForUpload(file);
      if (!valid) throw new Error(message);
      const stored = await uploadFile(processedFile, "lessons");
      onChange({ url: stored.url, name: stored.name });
    } catch (error) {
      showToast(errorMessage(error), "error");
    } finally {
      setUploading(false);
    }
  };

  return (
    <div className="space-y-2">
      <div className="flex items-center gap-2">
        <input
          type="url"
          aria-label={label}
          value={url ?? ""}
          placeholder={`${label}: https://…`}
          onChange={(e) => onChange({ url: e.target.value.trim() || undefined })}
          className={BOX}
        />
        {features.files && (
          <label
            htmlFor={id}
            className="flex-shrink-0 px-3 py-2 rounded border border-slate-200 bg-white hover:bg-slate-100 text-xs font-medium cursor-pointer"
          >
            {uploading ? "Uploading…" : "Upload"}
            <input
              id={id}
              type="file"
              accept={ACCEPT[kind]}
              disabled={uploading}
              className="sr-only"
              onChange={(e) => void upload(e.target.files?.[0])}
            />
          </label>
        )}
        {url && <RemoveButton label={`Remove ${label.toLowerCase()}`} onClick={() => onChange({})} />}
      </div>
      {url && kind === "image" && (
        <img src={url} alt="" className="h-24 max-w-full object-contain rounded border border-slate-200 bg-white" />
      )}
      {url && kind === "audio" && <audio controls src={url} className="w-full h-10" />}
    </div>
  );
}

/** The address of a page; pasted embed code is reduced to the address in it. */
export function AddressField({ label, value, placeholder, onChange }: FieldProps) {
  return (
    <input
      type="text"
      inputMode="url"
      aria-label={label}
      value={value ?? ""}
      placeholder={placeholder}
      onChange={(e) => onChange(addressFrom(e.target.value))}
      className={BOX}
    />
  );
}

interface ChoicesProps {
  name: string;
  options: string[];
  correct: string | undefined;
  onChange: (options: string[], correct: string | undefined) => void;
}

/** Options of which one is right. The mark stays on its option while the text changes. */
export function Choices({ name, options, correct, onChange }: ChoicesProps) {
  const [marked, setMarked] = useState(() => Math.max(0, options.indexOf(correct ?? "")));
  const group = useId();
  const change = (next: string[], mark: number) => {
    setMarked(mark);
    onChange(next, next[mark] || undefined);
  };

  return (
    <div className="space-y-1.5">
      {options.map((option, i) => (
        <div key={i} className="flex items-center gap-2">
          <input
            type="radio"
            name={group}
            aria-label={`${name}: option ${i + 1} is correct`}
            checked={marked === i}
            onChange={() => change(options, i)}
            className="size-4 accent-emerald-600"
          />
          <TextField
            label={`${name}: option ${i + 1}`}
            placeholder={`Option ${i + 1}`}
            maxLength={200}
            value={option}
            onChange={(value) => change(options.with(i, value), marked)}
          />
          <RemoveButton
            label={`Remove option ${i + 1}`}
            disabled={options.length <= 2}
            onClick={() =>
              change(options.toSpliced(i, 1), marked === i ? 0 : marked > i ? marked - 1 : marked)
            }
          />
        </div>
      ))}
      <AddButton onClick={() => change([...options, ""], marked)}>Option</AddButton>
    </div>
  );
}

/** Copies a list with one entry changed. */
export const change = <T extends { id: string }>(entries: T[], id: string, updates: Partial<T>): T[] =>
  entries.map((entry) => (entry.id === id ? { ...entry, ...updates } : entry));

export const remove = <T extends { id: string }>(entries: T[], id: string): T[] =>
  entries.filter((entry) => entry.id !== id);

/** A framed part of an exercise, such as one statement or one picture. */
export function Part({ label, onRemove, children }: { label: string; onRemove: () => void; children: ReactNode }) {
  return (
    <div role="group" aria-label={label} className="flex items-start gap-2 bg-white rounded-lg border border-slate-200 p-3">
      <div className="flex-1 min-w-0 space-y-2">{children}</div>
      <RemoveButton label={`Remove ${label.toLowerCase()}`} onClick={onRemove} />
    </div>
  );
}
