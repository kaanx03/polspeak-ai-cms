import type { LessonHistory } from "@/lib/api";
import { formatDate } from "@/lib/format";

/** Lessons that took place, newest first. */
export default function LessonHistoryList({ entries }: { entries: LessonHistory[] }) {
  if (entries.length === 0) {
    return <p className="text-sm text-slate-500 text-center py-8">No lessons recorded yet</p>;
  }
  return (
    <ul className="space-y-2">
      {[...entries]
        .sort((a, b) => b.date.localeCompare(a.date))
        .map((entry) => (
          <li key={entry.id} className="p-4 bg-slate-50 rounded-lg text-xs text-slate-500">
            <p className="flex items-start justify-between mb-1">
              <span className="text-sm font-semibold text-slate-900">{entry.topic}</span>
              {entry.duration} min
            </p>
            <p>
              {formatDate(entry.date)}
              {entry.start_time && ` • ${entry.start_time} – ${entry.end_time}`}
            </p>
            {entry.notes && <p className="text-slate-600 mt-2 p-2 bg-white rounded border border-slate-200">{entry.notes}</p>}
          </li>
        ))}
    </ul>
  );
}
