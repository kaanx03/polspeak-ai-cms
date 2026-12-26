import { FIELD } from "@/components/FormDialog";
import { WEEKDAYS } from "@/components/schedule/calendar";
import type { RecurringSchedule } from "@/lib/api";
import { currentTimeZone } from "@/lib/format";

interface WeeklyTimeProps {
  value: RecurringSchedule | null;
  onChange: (value: RecurringSchedule | null) => void;
}

/** The weekly lesson time of a student or group. It appears in the schedule by itself. */
export default function WeeklyTime({ value, onChange }: WeeklyTimeProps) {
  return (
    <fieldset className="grid grid-cols-3 gap-3">
      <legend className="mb-1">Weekly lesson</legend>
      <label>
        Day
        <select
          value={value?.day ?? ""}
          onChange={(e) => {
            const day = WEEKDAYS.find((weekday) => weekday.value === e.target.value)?.value;
            const usual = { start_time: "09:00", end_time: "10:00", time_zone: currentTimeZone() };
            onChange(day ? { ...usual, ...value, day } : null);
          }}
          className={FIELD}
        >
          <option value="">None</option>
          {WEEKDAYS.map((weekday) => (
            <option key={weekday.value} value={weekday.value}>{weekday.label}</option>
          ))}
        </select>
      </label>
      {value && (
        <>
          <label>
            Start time
            <input required type="time" value={value.start_time} onChange={(e) => onChange({ ...value, start_time: e.target.value })} className={FIELD} />
          </label>
          <label>
            End time
            <input required type="time" value={value.end_time} onChange={(e) => onChange({ ...value, end_time: e.target.value })} className={FIELD} />
          </label>
        </>
      )}
    </fieldset>
  );
}

/** Such as "Every Monday, 09:00 – 10:00". */
export function weeklyTimeText({ day, start_time, end_time }: RecurringSchedule): string {
  const label = WEEKDAYS.find((weekday) => weekday.value === day)?.label ?? day;
  return `Every ${label}, ${start_time} – ${end_time}`;
}
