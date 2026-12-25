"use client";

import { createContext, useContext, useRef, useState, type ReactNode } from "react";

interface SharedAudio {
  playingUrl: string | null;
  toggle: (url: string) => void;
}

const SharedAudioContext = createContext<SharedAudio>({ playingUrl: null, toggle: () => {} });

export const useSharedAudio = () => useContext(SharedAudioContext);

/** One player for the whole page, so starting a sound stops the previous one. */
export function SharedAudioProvider({ children }: { children: ReactNode }) {
  const audioRef = useRef<HTMLAudioElement | null>(null);
  const [currentUrl, setCurrentUrl] = useState<string | null>(null);
  const [isPlaying, setIsPlaying] = useState(false);

  const start = (url: string) => {
    audioRef.current?.pause();
    const audio = new Audio(url);
    audio.onended = () => setIsPlaying(false);
    audioRef.current = audio;
    setCurrentUrl(url);
    setIsPlaying(true);
    audio.play();
  };

  const toggle = (url: string) => {
    const audio = audioRef.current;
    if (!audio || currentUrl !== url) {
      start(url);
    } else if (isPlaying) {
      audio.pause();
      setIsPlaying(false);
    } else {
      audio.play();
      setIsPlaying(true);
    }
  };

  const playingUrl = isPlaying ? currentUrl : null;

  return (
    <SharedAudioContext.Provider value={{ playingUrl, toggle }}>{children}</SharedAudioContext.Provider>
  );
}
