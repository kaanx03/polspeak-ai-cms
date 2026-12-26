"use client";

import { createContext, useContext, useEffect, useRef, useState, type ReactNode } from "react";

const LightboxContext = createContext<(url: string) => void>(() => {});

/** Holds the one enlarged image of the page. */
export function LightboxProvider({ children }: { children: ReactNode }) {
  const [url, setUrl] = useState<string | null>(null);
  const openerRef = useRef<HTMLElement | null>(null);

  const open = (next: string) => {
    openerRef.current = document.activeElement instanceof HTMLElement ? document.activeElement : null;
    setUrl(next);
  };

  useEffect(() => {
    if (!url) return;
    const closeOnEscape = (event: KeyboardEvent) => {
      if (event.key === "Escape") setUrl(null);
    };
    window.addEventListener("keydown", closeOnEscape);
    return () => {
      window.removeEventListener("keydown", closeOnEscape);
      openerRef.current?.focus({ preventScroll: true });
    };
  }, [url]);

  return (
    <LightboxContext.Provider value={open}>
      {children}
      {url && (
        <div
          role="dialog"
          aria-modal="true"
          aria-label="Expanded image"
          className="fixed inset-0 z-50 bg-black/90 flex items-center justify-center p-4"
          onClick={() => setUrl(null)}
        >
          <button
            type="button"
            autoFocus
            aria-label="Close"
            onClick={() => setUrl(null)}
            className="absolute top-4 right-4 size-12 rounded-full bg-white/10 hover:bg-white/20 flex items-center justify-center text-white transition-colors"
          >
            <span aria-hidden="true" className="material-symbols-outlined text-3xl">close</span>
          </button>
          <img
            src={url}
            alt="Expanded view"
            className="max-w-full max-h-[90vh] object-contain rounded-lg"
            onClick={(e) => e.stopPropagation()}
          />
        </div>
      )}
    </LightboxContext.Provider>
  );
}

interface ZoomableProps {
  url?: string;
  label: string;
  className: string;
  children: ReactNode;
}

/** A frame that enlarges its image when pressed; without an image it is a plain box. */
export function Zoomable({ url, label, className, children }: ZoomableProps) {
  const open = useContext(LightboxContext);
  if (!url) return <div className={className}>{children}</div>;
  return (
    <button type="button" aria-label={label} onClick={() => open(url)} className={className}>
      {children}
    </button>
  );
}
