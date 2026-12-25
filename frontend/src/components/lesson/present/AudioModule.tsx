"use client";

import WaveformPlayer from "@/components/WaveformPlayer";
import type { AudioItem, AudioModule as AudioData } from "@/lib/lesson/modules";
import { useSharedAudio } from "./SharedAudio";

function gridClass(count: number) {
  if (count === 1) return "grid-cols-1 max-w-xs";
  if (count === 2) return "grid-cols-2 max-w-md";
  return "grid-cols-2 sm:grid-cols-3 lg:grid-cols-4";
}

/** "Click to play" mode: one round button per recording */
function AudioButtons({ items }: { items: AudioItem[] }) {
  const { playingUrl, toggle } = useSharedAudio();

  return (
    <div className={`grid gap-6 ${gridClass(items.length)}`}>
      {items.map((item) => {
        const isPlaying = playingUrl === item.audioUrl;
        return (
          <div key={item.id} className="flex flex-col items-center">
            <button
              type="button"
              aria-label={`${isPlaying ? "Pause" : "Play"} ${item.title || "audio"}`}
              onClick={() => toggle(item.audioUrl)}
              className={`size-20 rounded-full ${isPlaying ? "bg-blue-600" : "bg-blue-500 hover:bg-blue-600"} active:scale-95 flex items-center justify-center mb-3 transition-all shadow-md`}
            >
              <span aria-hidden="true" className="material-symbols-outlined text-white text-4xl">
                {isPlaying ? "pause" : "volume_up"}
              </span>
            </button>
            {item.title && <p className="text-sm font-medium text-slate-700 text-center">{item.title}</p>}
          </div>
        );
      })}
    </div>
  );
}

function AudioList({ content }: { content: AudioData["content"] }) {
  if (content.audioItems.length === 0) {
    return <p className="text-slate-500 text-sm">No audio items added</p>;
  }
  if (content.audioPlayMode === "click") return <AudioButtons items={content.audioItems} />;
  return (
    <div className="space-y-4 max-w-2xl">
      {content.audioItems.map((item) => (
        <WaveformPlayer key={item.id} audioUrl={item.audioUrl} title={item.title} />
      ))}
    </div>
  );
}

export default function AudioModule({ content }: AudioData) {
  return (
    <div className="py-4">
      <AudioList content={content} />
    </div>
  );
}
