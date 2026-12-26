import { isDevAuthBypass, type Message, type Notification } from "@/lib/api";

/** What the server pushes. Everything is stored as well, so a lost connection loses nothing. */
export type LiveEvent =
  | { kind: "notification"; body: Notification }
  | { kind: "message"; body: Message };

type Listener = (event: LiveEvent) => void;

const FIRST_RETRY_MS = 1_000;
const LONGEST_RETRY_MS = 60_000;

const listeners = new Set<Listener>();
let socket: WebSocket | null = null;
let retry: number | undefined;
let retryDelay = FIRST_RETRY_MS;

function connect() {
  const { protocol, host } = window.location;
  const current = new WebSocket(`${protocol === "https:" ? "wss" : "ws"}://${host}/ws`);
  const startedAt = Date.now();
  socket = current;
  current.onmessage = ({ data }) => {
    const event = JSON.parse(String(data)) as LiveEvent;
    listeners.forEach((listener) => listener(event));
  };
  current.onclose = () => {
    if (socket !== current) return;
    socket = null;
    if (listeners.size === 0) return;
    // The gateway accepts a connection before it reaches the service, so an open one proves nothing
    if (Date.now() - startedAt > LONGEST_RETRY_MS) retryDelay = FIRST_RETRY_MS;
    retry = window.setTimeout(connect, retryDelay);
    retryDelay = Math.min(retryDelay * 2, LONGEST_RETRY_MS);
  };
}

/**
 * Calls the listener for everything that is pushed to the signed-in user. All listeners share one
 * connection, which closes with the last of them.
 *
 * @returns a function that ends the subscription
 */
export function onLiveEvent(listener: Listener): () => void {
  listeners.add(listener);
  if (listeners.size === 1 && !socket && !isDevAuthBypass()) connect();
  return () => {
    listeners.delete(listener);
    if (listeners.size > 0) return;
    window.clearTimeout(retry);
    const closing = socket;
    socket = null;
    closing?.close();
  };
}
