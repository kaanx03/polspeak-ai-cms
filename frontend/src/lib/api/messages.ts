import type { components } from "./generated/notification";
import { apiFetch, query, withFallback } from "./http";

type Schemas = components["schemas"];

/** One conversation between teacher and student per student. The server knows who the sender is. */
export type Message = Schemas["Message"];

const NEWEST = 100;

/** The newest messages of a conversation, oldest first. */
export function fetchMessages(studentId: string): Promise<Message[]> {
  return withFallback(
    apiFetch<Schemas["MessagePage"]>(`/messages${query({ student_id: studentId, size: NEWEST })}`).then(
      (page) => page.items.reverse(),
    ),
    [],
    "Error fetching messages",
  );
}

/** Latest message of every conversation (teacher inbox previews). */
export function fetchLatestMessages(): Promise<Message[]> {
  return withFallback(apiFetch<Message[]>("/messages/latest"), [], "Error fetching latest messages");
}

export function sendMessage(studentId: string, text: string, files: Message["files"] = []): Promise<Message> {
  return apiFetch<Message>("/messages", { method: "POST", body: { student_id: studentId, text, files } });
}

/** Deletes all messages with a student and the files in them. */
export function clearConversation(studentId: string): Promise<void> {
  return apiFetch<void>(`/messages${query({ student_id: studentId })}`, { method: "DELETE" });
}

/** Marks the other person's messages in a conversation as read. */
export function markMessagesRead(studentId: string): Promise<void> {
  return withFallback(
    apiFetch<void>("/messages/read", { method: "POST", body: { student_id: studentId } }),
    undefined,
    "Error marking messages as read",
  );
}

/** Unread message counts per student (teacher view). */
export function fetchUnreadMessageCounts(): Promise<Record<string, number>> {
  return withFallback(
    apiFetch<Record<string, number>>("/messages/unread-counts"),
    {},
    "Error fetching unread counts",
  );
}

/** Total unread messages from students (teacher navigation badge). */
export async function fetchTeacherUnreadTotal(): Promise<number> {
  const counts = await fetchUnreadMessageCounts();
  return Object.values(counts).reduce((sum, count) => sum + count, 0);
}

/** Unread messages from the teacher in one student's conversation (student view). */
export async function fetchStudentUnreadCount(studentId: string): Promise<number> {
  const result = await withFallback(
    apiFetch<Schemas["UnreadCount"]>(`/messages/unread-count${query({ student_id: studentId })}`),
    { count: 0 },
    "Error fetching unread count",
  );
  return result.count;
}
