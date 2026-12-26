"use client";

import { useCallback, useEffect, useState } from "react";
import Avatar from "@/components/Avatar";
import ConfirmDialog from "@/components/ConfirmDialog";
import Conversation from "@/components/Conversation";
import Sidebar from "@/components/Sidebar";
import { useToast } from "@/contexts/ToastContext";
import {
  clearConversation,
  errorMessage,
  fetchLatestMessages,
  fetchStudents,
  fetchUnreadMessageCounts,
  type Message,
  type Student,
} from "@/lib/api";
import { runAsync } from "@/lib/async";
import { formatAge } from "@/lib/format";
import { onLiveEvent } from "@/lib/live";

/** Messages keyed by student id. */
type Latest = Partial<Record<string, Message>>;

export default function MessagesPage() {
  const [students, setStudents] = useState<Student[] | null>(null);
  const [latest, setLatest] = useState<Latest>({});
  const [unread, setUnread] = useState<Record<string, number>>({});
  const [selectedId, setSelectedId] = useState<string | null>(null);
  const [search, setSearch] = useState("");
  const [confirmsClear, setConfirmsClear] = useState(false);
  /** Counts up so that a cleared conversation is loaded again. */
  const [cleared, setCleared] = useState(0);
  const { showToast } = useToast();

  const clear = async (studentId: string) => {
    setConfirmsClear(false);
    try {
      await clearConversation(studentId);
      setLatest((previous) => {
        const next = { ...previous };
        delete next[studentId];
        return next;
      });
      setCleared((count) => count + 1);
    } catch (error) {
      showToast(errorMessage(error), "error");
    }
  };

  const keepLatest = useCallback(
    (message: Message) => setLatest((previous) => ({ ...previous, [message.student_id]: message })),
    [],
  );

  useEffect(() => {
    runAsync(async () => {
      const [all, messages, counts] = await Promise.all([
        fetchStudents(),
        fetchLatestMessages(),
        fetchUnreadMessageCounts(),
      ]);
      setStudents(all.filter((student) => student.status === "ACTIVE"));
      setLatest(Object.fromEntries(messages.map((message) => [message.student_id, message])));
      setUnread(counts);
    });
    return onLiveEvent((event) => {
      if (event.kind !== "message") return;
      keepLatest(event.body);
      runAsync(async () => setUnread(await fetchUnreadMessageCounts()));
    });
  }, [keepLatest]);

  const selected = students?.find((student) => student.id === selectedId);
  const totalUnread = Object.values(unread).reduce((sum, count) => sum + count, 0);
  const lastTime = (student: Student) => latest[student.id]?.created_at ?? "";
  const shown = (students ?? [])
    .filter((student) => student.name.toLowerCase().includes(search.trim().toLowerCase()))
    .sort((a, b) => lastTime(b).localeCompare(lastTime(a)));

  return (
    <div className="flex h-screen overflow-hidden bg-bg-main">
      <Sidebar />
      <div className="flex flex-1 overflow-hidden min-w-0">
        <div className={`${selected ? "hidden md:flex" : "flex"} flex-col w-full md:w-72 shrink-0 border-r border-slate-200 bg-white`}>
          <div className="px-5 py-4 border-b border-slate-100">
            <h1 className="flex items-center gap-2 text-xl font-bold text-slate-800 mb-3">
              Messages
              {totalUnread > 0 && (
                <span className="px-2 py-0.5 bg-indigo-600 text-white text-xs font-bold rounded-full">{totalUnread}</span>
              )}
            </h1>
            <input
              type="search"
              aria-label="Search students"
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              placeholder="Search students…"
              className="w-full h-9 px-3 rounded-xl bg-slate-50 border border-slate-200 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-300"
            />
          </div>

          <div className="flex-1 overflow-y-auto pb-20 xl:pb-0">
            {shown.length === 0 && (
              <p className="text-center text-slate-400 text-sm py-10">{students ? "No students found" : "Loading…"}</p>
            )}
            {shown.map((student) => {
              const count = unread[student.id] ?? 0;
              const last = latest[student.id];
              return (
                <button
                  key={student.id}
                  type="button"
                  aria-current={student.id === selectedId}
                  onClick={() => setSelectedId(student.id)}
                  className={`w-full flex items-center gap-3 px-4 py-3.5 transition-colors text-left border-b border-slate-50 ${
                    student.id === selectedId ? "bg-indigo-50" : "hover:bg-slate-50"
                  }`}
                >
                  <Avatar initials={student.initials} color={student.color} />
                  <span className="flex-1 min-w-0">
                    <span className="flex items-center justify-between gap-1">
                      <span className={`text-sm truncate ${count > 0 ? "font-bold text-slate-900" : "font-medium text-slate-700"}`}>
                        {student.name}
                      </span>
                      {last && <time dateTime={last.created_at} className="text-[10px] text-slate-400 shrink-0">{formatAge(last.created_at)}</time>}
                    </span>
                    <span className="flex items-center justify-between gap-1 mt-0.5">
                      <span className={`text-[11px] truncate ${count > 0 ? "text-slate-600 font-medium" : "text-slate-400"}`}>
                        {last ? last.text || last.files[0]?.name : student.level}
                      </span>
                      {count > 0 && (
                        <span className="min-w-4 h-4 px-1 bg-indigo-600 text-white text-[10px] font-bold rounded-full flex items-center justify-center shrink-0">
                          {count > 9 ? "9+" : count}
                          <span className="sr-only"> unread</span>
                        </span>
                      )}
                    </span>
                  </span>
                </button>
              );
            })}
          </div>
        </div>

        {selected ? (
          <div className="flex-1 flex flex-col overflow-hidden bg-slate-50 min-w-0">
            <div className="bg-white border-b border-slate-200 px-4 py-3 flex items-center gap-3 shrink-0">
              <button
                type="button"
                aria-label="Back to the list"
                onClick={() => setSelectedId(null)}
                className="md:hidden size-9 flex items-center justify-center rounded-full hover:bg-slate-100"
              >
                <span aria-hidden="true" className="material-symbols-outlined text-[20px]">arrow_back</span>
              </button>
              <Avatar initials={selected.initials} color={selected.color} className="size-9 text-sm" />
              <div>
                <h2 className="font-semibold text-slate-800 text-sm">{selected.name}</h2>
                <p className="text-xs text-slate-400">{selected.level}</p>
              </div>
              <button
                type="button"
                onClick={() => setConfirmsClear(true)}
                className="ml-auto px-3 py-2 rounded-lg text-xs font-medium text-slate-500 hover:bg-slate-100"
              >
                Clear conversation
              </button>
            </div>
            <Conversation
              key={`${selected.id}-${cleared}`}
              studentId={selected.id}
              me="teacher"
              hint={`Say hello to ${selected.name}!`}
              onRead={() => setUnread((previous) => ({ ...previous, [selected.id]: 0 }))}
              onSent={keepLatest}
            />
          </div>
        ) : (
          <div className="hidden md:flex flex-1 flex-col items-center justify-center bg-slate-50">
            <span aria-hidden="true" className="material-symbols-outlined text-6xl text-slate-200 mb-3">chat_bubble_outline</span>
            <p className="text-slate-500 text-sm font-medium">Select a student to start messaging</p>
          </div>
        )}
      </div>
      {confirmsClear && selected && (
        <ConfirmDialog
          title="Clear conversation"
          confirmLabel="Delete messages"
          onCancel={() => setConfirmsClear(false)}
          onConfirm={() => void clear(selected.id)}
        >
          All messages with {selected.name} and the files in them will be deleted for both of you. This cannot be undone.
        </ConfirmDialog>
      )}
    </div>
  );
}
