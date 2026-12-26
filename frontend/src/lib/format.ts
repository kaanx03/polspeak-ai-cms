/** Shared English (en-GB) formatting helpers. */

const LOCALE = "en-GB";

export function formatDate(
  value: string | number | Date,
  options: Intl.DateTimeFormatOptions = { day: "numeric", month: "short", year: "numeric" },
): string {
  const date = value instanceof Date ? value : new Date(value);
  if (Number.isNaN(date.getTime())) return "";
  return date.toLocaleDateString(LOCALE, options);
}

export function formatTime(value: string | number | Date): string {
  const date = value instanceof Date ? value : new Date(value);
  if (Number.isNaN(date.getTime())) return "";
  return date.toLocaleTimeString(LOCALE, { hour: "2-digit", minute: "2-digit" });
}

/** "Today", "Yesterday" or a short date, used as separators in conversations. */
export function formatDayLabel(value: string | number | Date): string {
  const date = value instanceof Date ? value : new Date(value);
  const today = new Date();
  const yesterday = new Date(today);
  yesterday.setDate(today.getDate() - 1);
  if (date.toDateString() === today.toDateString()) return "Today";
  if (date.toDateString() === yesterday.toDateString()) return "Yesterday";
  return formatDate(date, { day: "numeric", month: "long", year: "numeric" });
}

export function formatFileSize(bytes: number): string {
  if (!bytes) return "0 B";
  const units = ["B", "KB", "MB", "GB"];
  const exponent = Math.min(Math.floor(Math.log(bytes) / Math.log(1024)), units.length - 1);
  const value = bytes / Math.pow(1024, exponent);
  return `${value.toFixed(exponent === 0 ? 0 : 1)} ${units[exponent]}`;
}

/** A day as the services expect it: YYYY-MM-DD in the time zone of the browser. */
export function toIsoDate(date: Date): string {
  const month = String(date.getMonth() + 1).padStart(2, "0");
  const day = String(date.getDate()).padStart(2, "0");
  return `${date.getFullYear()}-${month}-${day}`;
}

/** The local midnight of a YYYY-MM-DD day. `new Date(day)` alone would take midnight in UTC. */
export function fromIsoDate(day: string): Date {
  return new Date(`${day}T00:00`);
}

export function addDays(date: Date, days: number): Date {
  const result = new Date(date);
  result.setDate(result.getDate() + days);
  return result;
}

const MINUTE_MS = 60_000;
const AGE = new Intl.RelativeTimeFormat(LOCALE, { style: "narrow", numeric: "always" });

/** How long ago something happened, such as "2 h ago". */
export function formatAge(value: string): string {
  const minutes = Math.round((Date.now() - new Date(value).getTime()) / MINUTE_MS);
  if (minutes < 1) return "now";
  if (minutes < 60) return AGE.format(-minutes, "minute");
  if (minutes < 60 * 24) return AGE.format(-Math.round(minutes / 60), "hour");
  return AGE.format(-Math.round(minutes / (60 * 24)), "day");
}

/** The time zone of the browser as an IANA name, such as "Europe/Warsaw". */
export function currentTimeZone(): string {
  return Intl.DateTimeFormat().resolvedOptions().timeZone;
}
