"use client";

import Link from "next/link";
import { useEffect, useRef, useState } from "react";
import { useToast } from "@/contexts/ToastContext";
import {
  errorMessage,
  fetchNotifications,
  markAllNotificationsRead,
  markNotificationRead,
  type Notification,
} from "@/lib/api";
import { runAsync } from "@/lib/async";
import { formatAge } from "@/lib/format";
import { onLiveEvent } from "@/lib/live";

const SHOWN = 20;

/** The latest notifications. New ones appear without reloading the page. */
export default function NotificationBell({ className = "" }: { className?: string }) {
  const { showToast } = useToast();
  const [items, setItems] = useState<Notification[]>([]);
  const [unread, setUnread] = useState(0);
  const [isOpen, setIsOpen] = useState(false);
  const root = useRef<HTMLDivElement>(null);

  useEffect(() => {
    runAsync(async () => {
      const page = await fetchNotifications(SHOWN);
      setItems(page.items);
      setUnread(page.unread_count);
    });
    return onLiveEvent((event) => {
      if (event.kind !== "notification") return;
      setItems((previous) =>
        [event.body, ...previous.filter((item) => item.id !== event.body.id)].slice(0, SHOWN),
      );
      setUnread((count) => count + 1);
    });
  }, []);

  useEffect(() => {
    if (!isOpen) return;
    const close = (event: Event) => {
      const outside = event.target instanceof Node && !root.current?.contains(event.target);
      if (event instanceof KeyboardEvent ? event.key === "Escape" : outside) setIsOpen(false);
    };
    document.addEventListener("mousedown", close);
    document.addEventListener("keydown", close);
    return () => {
      document.removeEventListener("mousedown", close);
      document.removeEventListener("keydown", close);
    };
  }, [isOpen]);

  const read = async (request: () => Promise<unknown>, isRead: (item: Notification) => boolean) => {
    try {
      await request();
      setItems((previous) => previous.map((item) => (isRead(item) ? { ...item, read: true } : item)));
      setUnread((await fetchNotifications(SHOWN)).unread_count);
    } catch (error) {
      showToast(errorMessage(error), "error");
    }
  };

  return (
    <div ref={root} className={`relative ${className}`}>
      <button
        type="button"
        aria-label={unread > 0 ? `Notifications, ${unread} unread` : "Notifications"}
        aria-expanded={isOpen}
        onClick={() => setIsOpen(!isOpen)}
        className="relative size-10 rounded-full bg-white border border-slate-200 text-slate-600 hover:text-indigo-600 shadow-sm flex items-center justify-center"
      >
        <span aria-hidden="true" className="material-symbols-outlined">notifications</span>
        {unread > 0 && (
          <span className="absolute -top-1 -right-1 min-w-[18px] h-[18px] px-1 bg-red-500 text-white text-[10px] font-bold rounded-full flex items-center justify-center">
            {unread > 99 ? "99+" : unread}
          </span>
        )}
      </button>

      {isOpen && (
        <section
          aria-label="Notifications"
          className="absolute right-0 top-12 z-50 w-80 max-w-[calc(100vw-2rem)] bg-white text-slate-700 rounded-xl shadow-xl border border-slate-200"
        >
          <ul className="max-h-96 overflow-y-auto divide-y divide-slate-100">
            {items.length === 0 && <li className="p-6 text-sm text-slate-500 text-center">Nothing new yet</li>}
            {items.map((item) => (
              <li key={item.id}>
                <Link
                  href={item.link}
                  onClick={() => {
                    setIsOpen(false);
                    if (!item.read) void read(() => markNotificationRead(item.id), ({ id }) => id === item.id);
                  }}
                  className="flex gap-2 p-3 hover:bg-slate-50"
                >
                  <span
                    aria-hidden="true"
                    className={`mt-1.5 size-2 rounded-full flex-shrink-0 ${item.read ? "bg-transparent" : "bg-indigo-500"}`}
                  />
                  <span className="min-w-0 flex-1">
                    <span className={`block text-sm ${item.read ? "" : "font-semibold"}`}>
                      {item.title}
                      {!item.read && <span className="sr-only"> (unread)</span>}
                    </span>
                    <span className="block text-xs text-slate-500">{item.text}</span>
                  </span>
                  <time dateTime={item.created_at} className="text-[11px] text-slate-400 whitespace-nowrap">
                    {formatAge(item.created_at)}
                  </time>
                </Link>
              </li>
            ))}
          </ul>
          {unread > 0 && (
            <button
              type="button"
              onClick={() => void read(markAllNotificationsRead, () => true)}
              className="w-full p-3 border-t border-slate-100 text-xs font-medium text-indigo-600 hover:bg-slate-50 rounded-b-xl"
            >
              Mark all as read
            </button>
          )}
        </section>
      )}
    </div>
  );
}
