import type { Lesson } from "@/lib/api";
import { minutesOf, type Placed } from "./calendar";

interface CalendarEntryProps extends Placed {
  name: string;
  color: string;
  /** Titles and times of the lessons that overlap this one. */
  overlaps: string[];
  pixelsPerMinute: number;
  firstMinute: number;
  onToggle: (lesson: Lesson) => void;
  onDelete: (lesson: Lesson) => void;
}

/** A lesson in the calendar. Its height shows the duration. */
export default function CalendarEntry(props: CalendarEntryProps) {
  const { lesson, column, columns, name, color, overlaps, pixelsPerMinute, firstMinute } = props;
  const time = `${lesson.start_time} – ${lesson.end_time}`;
  const toggleLabel = lesson.completed ? "Mark as not completed" : "Mark as completed";

  return (
    <article
      aria-label={`${name}, ${lesson.title}, ${time}`}
      style={{
        backgroundColor: color,
        top: (minutesOf(lesson.start_time) - firstMinute) * pixelsPerMinute,
        height: lesson.duration * pixelsPerMinute - 2,
        left: `${(column / columns) * 100}%`,
        width: `calc(${100 / columns}% - 2px)`,
      }}
      className={`group absolute z-10 overflow-hidden rounded-lg p-1.5 text-white shadow-sm ${
        lesson.completed ? "opacity-60" : ""
      } ${overlaps.length > 0 ? "ring-2 ring-amber-400" : ""}`}
    >
      <div className={`flex items-start gap-0.5 ${columns > 1 ? "flex-wrap" : ""}`}>
        <p className={`min-w-0 truncate text-[11px] font-bold ${columns > 1 ? "basis-full" : "flex-1"}`}>{name}</p>
        {overlaps.length > 0 && (
          <span
            role="img"
            aria-label={`Overlaps with ${overlaps.join(", ")}`}
            title={`Overlaps with ${overlaps.join(", ")}`}
            className="material-symbols-outlined text-[16px] text-amber-200"
          >
            warning
          </span>
        )}
        <button type="button" aria-label={toggleLabel} title={toggleLabel} onClick={() => props.onToggle(lesson)} className="rounded hover:bg-white/20">
          <span aria-hidden="true" className="material-symbols-outlined block text-[16px]">
            {lesson.completed ? "check_circle" : "radio_button_unchecked"}
          </span>
        </button>
        {/* A lesson from a profile disappears when the weekly time there is removed */}
        {lesson.source === "MANUAL" && (
          <button type="button" aria-label="Delete lesson" title="Delete lesson" onClick={() => props.onDelete(lesson)} className="rounded hover:bg-white/20">
            <span aria-hidden="true" className="material-symbols-outlined block text-[16px]">close</span>
          </button>
        )}
      </div>
      <p className="truncate text-[10px] opacity-90">{lesson.title}</p>
      <p className="flex items-center gap-1 text-[10px] opacity-90">
        {time}
        {lesson.repeat === "WEEKLY" && (
          <span role="img" aria-label="Every week" title="Every week" className="material-symbols-outlined text-[12px]">event_repeat</span>
        )}
      </p>
    </article>
  );
}
