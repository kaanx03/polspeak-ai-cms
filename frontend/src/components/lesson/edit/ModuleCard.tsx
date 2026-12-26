"use client";

import type { CefrLevel, Violation } from "@/lib/api";
import { catalogEntry } from "@/lib/lesson/catalog";
import type { LessonModule } from "@/lib/lesson/modules";
import ModuleEditor from "./ModuleEditor";
import Suggestion, { isWritable } from "./Suggestion";

interface ModuleCardProps {
  data: LessonModule;
  level: CefrLevel;
  isFirst: boolean;
  isLast: boolean;
  violations: Violation[];
  /** Counts replacements by a suggestion, so that the form starts again with the new content. */
  revision: number;
  onChange: (data: LessonModule) => void;
  onReplace: (data: LessonModule) => void;
  onAddBelow: (data: LessonModule) => void;
  onMove: (by: -1 | 1) => void;
  onDelete: () => void;
}

export default function ModuleCard(props: ModuleCardProps) {
  const { data, level, isFirst, isLast, violations, revision } = props;
  const { icon, label } = catalogEntry(data.type);
  const buttons = [
    { name: "Move up", icon: "arrow_upward", disabled: isFirst, onClick: () => props.onMove(-1) },
    { name: "Move down", icon: "arrow_downward", disabled: isLast, onClick: () => props.onMove(1) },
    { name: "Delete", icon: "delete", disabled: false, onClick: props.onDelete },
  ];

  return (
    <section
      aria-label={label}
      className={`bg-white rounded-lg md:rounded-xl border-2 p-3 md:p-6 group transition-colors ${
        violations.length > 0 ? "border-red-300" : "border-slate-200 hover:border-indigo-300"
      }`}
    >
      <div className="flex items-center justify-between mb-3 md:mb-4">
        <h3 className="flex items-center gap-2 md:gap-3 min-w-0 font-medium text-slate-700 text-sm md:text-base">
          <span aria-hidden="true" className="material-symbols-outlined text-slate-400">{icon}</span>
          <span className="truncate">{label}</span>
        </h3>
        <div className="flex items-center gap-1 xl:opacity-0 xl:group-hover:opacity-100 xl:group-focus-within:opacity-100 transition-opacity">
          {buttons.map((button) => (
            <button
              key={button.name}
              type="button"
              aria-label={`${button.name}: ${label}`}
              title={button.name}
              disabled={button.disabled}
              onClick={button.onClick}
              className="p-1 rounded text-slate-500 hover:bg-slate-100 disabled:opacity-30 last:text-red-600 last:hover:bg-red-50"
            >
              <span aria-hidden="true" className="material-symbols-outlined text-[18px] block">{button.icon}</span>
            </button>
          ))}
        </div>
      </div>

      <div className="bg-slate-50 rounded-lg p-3 md:p-4">
        <ModuleEditor key={revision} data={data} onChange={props.onChange} />
      </div>

      {violations.length > 0 && (
        <ul role="alert" className="mt-3 text-sm text-red-600 list-disc list-inside">
          {violations.map((violation) => (
            <li key={violation.field + violation.message}>{violation.message}</li>
          ))}
        </ul>
      )}

      {isWritable(data) && (
        <Suggestion data={data} level={level} onReplace={props.onReplace} onAdd={props.onAddBelow} />
      )}
    </section>
  );
}
