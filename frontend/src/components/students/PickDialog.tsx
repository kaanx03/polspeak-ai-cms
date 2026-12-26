"use client";

import { useState, type ReactNode } from "react";
import FormDialog, { FIELD } from "@/components/FormDialog";

export interface Pickable {
  id: string;
  name: string;
  detail: string;
}

interface PickDialogProps {
  title: string;
  items: Pickable[];
  /** Shown when there is nothing to choose from. */
  empty: ReactNode;
  onClose: () => void;
  onPick: (ids: string[]) => Promise<void>;
}

/** Chooses any number of items from a list with a search field. */
export default function PickDialog({ title, items, empty, onClose, onPick }: PickDialogProps) {
  const [picked, setPicked] = useState<ReadonlySet<string>>(new Set());
  const [search, setSearch] = useState("");
  const wanted = search.trim().toLowerCase();

  const toggle = (id: string) => {
    const next = new Set(picked);
    if (!next.delete(id)) next.add(id);
    setPicked(next);
  };

  return (
    <FormDialog
      title={title}
      submitLabel={picked.size > 0 ? `Add (${picked.size})` : "Add"}
      canSubmit={picked.size > 0}
      onClose={onClose}
      onSubmit={() => onPick([...picked])}
    >
      {items.length === 0 ? (
        <p className="py-6 text-center font-normal text-slate-500">{empty}</p>
      ) : (
        <>
          <input type="search" aria-label="Search" placeholder="Search…" value={search} onChange={(e) => setSearch(e.target.value)} className={FIELD} />
          <ul className="max-h-72 overflow-y-auto space-y-1">
            {items
              .filter(({ name, detail }) => `${name} ${detail}`.toLowerCase().includes(wanted))
              .map(({ id, name, detail }) => (
                <li key={id}>
                  <label className="flex items-center gap-3 p-3 rounded-lg border border-slate-200 has-checked:border-indigo-400 has-checked:bg-indigo-50">
                    <input type="checkbox" checked={picked.has(id)} onChange={() => toggle(id)} />
                    <span className="flex-1 min-w-0 truncate">{name}</span>
                    <span className="text-xs font-normal text-slate-500">{detail}</span>
                  </label>
                </li>
              ))}
          </ul>
        </>
      )}
    </FormDialog>
  );
}
