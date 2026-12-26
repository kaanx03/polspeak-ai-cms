import type { Lesson, Weekday } from "@/lib/api";
import { addDays, toIsoDate } from "@/lib/format";

export const WEEKDAYS: { value: Weekday; label: string }[] = [
  { value: "MONDAY", label: "Monday" },
  { value: "TUESDAY", label: "Tuesday" },
  { value: "WEDNESDAY", label: "Wednesday" },
  { value: "THURSDAY", label: "Thursday" },
  { value: "FRIDAY", label: "Friday" },
  { value: "SATURDAY", label: "Saturday" },
  { value: "SUNDAY", label: "Sunday" },
];

/** The seven dates of the week that contains the day, from Monday to Sunday. */
export function weekOf(day: Date): string[] {
  const sinceMonday = (day.getDay() + 6) % 7;
  return WEEKDAYS.map((_, index) => toIsoDate(addDays(day, index - sinceMonday)));
}

/** Minutes since midnight of a time such as "09:30". */
export function minutesOf(time: string): number {
  const [hours, minutes] = time.split(":").map(Number);
  return hours * 60 + minutes;
}

export interface Placed {
  lesson: Lesson;
  /** Position from the left, and the number of columns that the overlapping lessons share. */
  column: number;
  columns: number;
}

/** Puts lessons of one day next to each other where they overlap. */
export function placeLessons(lessons: Lesson[]): Placed[] {
  const sorted = [...lessons].sort((a, b) => a.start_time.localeCompare(b.start_time));
  const result: Placed[] = [];
  let cluster: Placed[] = [];
  /** End of the last lesson in each column of the cluster. */
  let ends: number[] = [];

  for (const lesson of sorted) {
    const start = minutesOf(lesson.start_time);
    if (ends.every((end) => end <= start)) {
      cluster = [];
      ends = [];
    }
    const free = ends.findIndex((end) => end <= start);
    const column = free === -1 ? ends.length : free;
    ends[column] = start + lesson.duration;
    const placed = { lesson, column, columns: 1 };
    cluster.push(placed);
    result.push(placed);
    for (const other of cluster) other.columns = ends.length;
  }
  return result;
}
