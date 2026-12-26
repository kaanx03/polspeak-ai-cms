import type { StudentHomework } from "@/lib/api";
import { toIsoDate } from "@/lib/format";

/** What the pages show for a homework: its status, or "overdue" when the due date has passed. */
const STATES = {
  PENDING: { label: "Pending", badge: "bg-amber-100 text-amber-700", dot: "bg-amber-400" },
  OVERDUE: { label: "Overdue", badge: "bg-red-100 text-red-600", dot: "bg-red-500" },
  SUBMITTED: { label: "Submitted", badge: "bg-blue-100 text-blue-700", dot: "bg-blue-500" },
  GRADED: { label: "Graded", badge: "bg-emerald-100 text-emerald-700", dot: "bg-emerald-500" },
};

export function homeworkState({ status, due_date }: Pick<StudentHomework, "status" | "due_date">) {
  const isOverdue = status === "PENDING" && !!due_date && due_date < toIsoDate(new Date());
  return STATES[isOverdue ? "OVERDUE" : status];
}
