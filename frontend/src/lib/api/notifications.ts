import type { components } from "./generated/notification";
import { apiFetch, query, withFallback } from "./http";

type Schemas = components["schemas"];

export type Notification = Schemas["Notification"];
export type NotificationPage = Schemas["NotificationPage"];

export function fetchNotifications(size = 20): Promise<NotificationPage> {
  return withFallback(
    apiFetch<NotificationPage>(`/notifications${query({ size })}`),
    { items: [], page: 0, size, total: 0, unread_count: 0 },
    "Error fetching notifications",
  );
}

export function markNotificationRead(id: string): Promise<Notification> {
  return apiFetch<Notification>(`/notifications/${id}/read`, { method: "POST" });
}

export function markAllNotificationsRead(): Promise<void> {
  return apiFetch<void>("/notifications/read-all", { method: "POST" });
}
