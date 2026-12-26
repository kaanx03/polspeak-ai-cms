"use client";

import WaveformPlayer from "@/components/WaveformPlayer";
import type { AudioItem, ModuleOf } from "@/lib/lesson/modules";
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
        const url = item.audio_url ?? "";
        const isPlaying = url !== "" && playingUrl === url;
        return (
          <div key={item.id} className="flex flex-col items-center">
            <button
              type="button"
              aria-label={`${isPlaying ? "Pause" : "Play"} ${item.title || "audio"}`}
              onClick={() => toggle(url)}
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

function AudioList({ data }: { data: ModuleOf<"audio"> }) {
  if (data.items.length === 0) {
    return <p className="text-slate-500 text-sm">No audio items added</p>;
  }
  if (data.play_mode === "CLICK") return <AudioButtons items={data.items} />;
  return (
    <div className="space-y-4 max-w-2xl">
      {data.items.map((item) => (
        <WaveformPlayer key={item.id} audioUrl={item.audio_url ?? ""} title={item.title ?? ""} />
      ))}
    </div>
  );
}

export default function AudioModule({ data }: { data: ModuleOf<"audio"> }) {
  return (
    <div className="py-4">
      <AudioList data={data} />
    </div>
  );
}
