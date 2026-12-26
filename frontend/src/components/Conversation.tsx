"use client";

import { useEffect, useRef, useState, type FormEvent } from "react";
import { useToast } from "@/contexts/ToastContext";
import MessageFiles from "@/components/MessageFiles";
import { useRecorder } from "@/hooks/useRecorder";
import {
  ACCEPTED_FILES,
  errorMessage,
  fetchMessages,
  markMessagesRead,
  sendMessage,
  uploadFile,
  type Message,
} from "@/lib/api";
import { runAsync } from "@/lib/async";
import { formatDayLabel, formatTime } from "@/lib/format";
import { onLiveEvent } from "@/lib/live";

/** The server accepts this many files in one message. */
const MOST_FILES = 10;

interface ConversationProps {
  studentId: string;
  me: Message["sender"];
  /** Shown while the conversation is empty. */
  hint: string;
  /** Called when the messages of the other person were marked as read. */
  onRead: () => void;
  onSent?: (message: Message) => void;
}

const TOOL = "size-10 flex items-center justify-center rounded-xl text-slate-500 hover:bg-slate-100 shrink-0";

/** One conversation with its input field. Use the student id as `key`. */
export default function Conversation({ studentId, me, hint, onRead, onSent }: ConversationProps) {
  const { showToast } = useToast();
  const [messages, setMessages] = useState<Message[] | null>(null);
  const [text, setText] = useState("");
  const [files, setFiles] = useState<File[]>([]);
  const [sending, setSending] = useState(false);
  const end = useRef<HTMLDivElement>(null);
  const read = useRef(onRead);
  const addFiles = (added: File[]) => setFiles((previous) => [...previous, ...added].slice(0, MOST_FILES));
  const { recording, start, stop } = useRecorder((file) => addFiles([file]));

  const record = async () => {
    try {
      await start();
    } catch {
      showToast("The microphone cannot be used. Check the permission in your browser.", "error");
    }
  };

  useEffect(() => {
    read.current = onRead;
  }, [onRead]);

  useEffect(() => {
    const markRead = async () => {
      await markMessagesRead(studentId);
      read.current();
    };
    runAsync(async () => {
      setMessages(await fetchMessages(studentId));
      await markRead();
    });
    return onLiveEvent((event) => {
      if (event.kind !== "message" || event.body.student_id !== studentId) return;
      setMessages((previous) => {
        const known = previous ?? [];
        return known.some(({ id }) => id === event.body.id) ? known : [...known, event.body];
      });
      void markRead();
    });
  }, [studentId]);

  useEffect(() => {
    end.current?.scrollIntoView();
  }, [messages]);

  const send = async (event: FormEvent) => {
    event.preventDefault();
    const trimmed = text.trim();
    if ((!trimmed && files.length === 0) || sending) return;
    setSending(true);
    try {
      const uploaded: Message["files"] = [];
      for (const file of files) {
        const { name, url } = await uploadFile(file, { learnerId: studentId });
        uploaded.push({ name, url });
      }
      const sent = await sendMessage(studentId, trimmed, uploaded);
      setMessages((previous) => [...(previous ?? []), sent]);
      setText("");
      setFiles([]);
      onSent?.(sent);
    } catch (error) {
      showToast(errorMessage(error), "error");
    } finally {
      setSending(false);
    }
  };

  return (
    <>
      <div role="log" aria-label="Messages" className="flex-1 overflow-y-auto px-4 py-4 space-y-2.5">
        {messages === null && <p className="text-center text-sm text-slate-400 pt-10">Loading…</p>}
        {messages?.length === 0 && (
          <div className="flex flex-col items-center justify-center h-full text-center py-16">
            <span aria-hidden="true" className="material-symbols-outlined text-5xl text-slate-300 mb-2">chat_bubble_outline</span>
            <p className="text-slate-500 text-sm font-medium">No messages yet</p>
            <p className="text-slate-400 text-xs mt-1">{hint}</p>
          </div>
        )}
        {messages?.map((message, index) => {
          const mine = message.sender === me;
          const day = formatDayLabel(message.created_at);
          const before = messages[index - 1];
          return (
            <div key={message.id}>
              {(!before || formatDayLabel(before.created_at) !== day) && (
                <p className="my-3 text-center text-xs font-medium text-slate-400">{day}</p>
              )}
              <div className={`flex ${mine ? "justify-end" : "justify-start"}`}>
                <div
                  className={`max-w-[70%] rounded-2xl px-4 py-2.5 shadow-sm ${
                    mine
                      ? "bg-indigo-600 text-white rounded-br-sm"
                      : "bg-white text-slate-800 border border-slate-200 rounded-bl-sm"
                  }`}
                >
                  <MessageFiles files={message.files} />
                  {message.text && (
                    <p className="text-sm leading-relaxed break-words whitespace-pre-wrap">{message.text}</p>
                  )}
                  <time
                    dateTime={message.created_at}
                    className={`block text-[10px] mt-1 text-right ${mine ? "text-indigo-200" : "text-slate-400"}`}
                  >
                    {formatTime(message.created_at)}
                  </time>
                </div>
              </div>
            </div>
          );
        })}
        <div ref={end} />
      </div>

      <form
        onSubmit={(event) => void send(event)}
        className="bg-white border-t border-slate-200 px-4 pt-3 pb-[5.5rem] xl:pb-4 shrink-0 flex flex-wrap items-center gap-2"
      >
        {files.length > 0 && (
          <ul aria-label="Files to send" className="w-full flex flex-wrap gap-2">
            {files.map((file, index) => (
              <li key={index} className="flex items-center gap-1 pl-3 pr-1 py-1 rounded-full bg-slate-100 text-xs">
                <span className="max-w-40 truncate">{file.name}</span>
                <button
                  type="button"
                  aria-label={`Remove ${file.name}`}
                  onClick={() => setFiles((previous) => previous.filter((_, i) => i !== index))}
                  className="size-6 rounded-full hover:bg-slate-200 flex items-center justify-center"
                >
                  <span aria-hidden="true" className="material-symbols-outlined text-[16px]">close</span>
                </button>
              </li>
            ))}
          </ul>
        )}
        <label className={`${TOOL} cursor-pointer focus-within:ring-2 ring-indigo-300`}>
          <span aria-hidden="true" className="material-symbols-outlined text-[20px]">attach_file</span>
          <input
            type="file"
            multiple
            aria-label="Add files"
            accept={ACCEPTED_FILES}
            className="sr-only"
            onChange={(e) => {
              addFiles(Array.from(e.target.files ?? []));
              e.target.value = "";
            }}
          />
        </label>
        <button
          type="button"
          aria-label={recording ? "Stop recording" : "Record a voice message"}
          onClick={() => (recording ? stop() : void record())}
          className={recording ? `${TOOL} bg-red-100 text-red-600` : TOOL}
        >
          <span aria-hidden="true" className="material-symbols-outlined text-[20px]">{recording ? "stop" : "mic"}</span>
        </button>
        <input
          type="text"
          aria-label="Message"
          value={text}
          onChange={(e) => setText(e.target.value)}
          maxLength={2000}
          placeholder="Write a message…"
          className="flex-1 min-w-0 h-10 px-4 rounded-xl border border-slate-200 bg-slate-50 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-300"
        />
        <button
          type="submit"
          aria-label="Send"
          disabled={sending || recording || (!text.trim() && files.length === 0)}
          className="size-10 flex items-center justify-center rounded-xl bg-indigo-600 text-white hover:bg-indigo-700 transition-colors disabled:opacity-40 shrink-0"
        >
          <span aria-hidden="true" className="material-symbols-outlined text-[20px]">send</span>
        </button>
      </form>
    </>
  );
}
