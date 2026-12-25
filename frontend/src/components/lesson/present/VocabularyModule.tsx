"use client";

import type { VocabularyItem, VocabularyModule as VocabularyData } from "@/lib/lesson/modules";
import { Zoomable } from "./Lightbox";
import { useSharedAudio } from "./SharedAudio";

function PlayButton({ url, word }: { url: string; word: string }) {
  const { playingUrl, toggle } = useSharedAudio();
  const isPlaying = playingUrl === url;

  return (
    <button
      type="button"
      aria-label={`${isPlaying ? "Pause" : "Play"} ${word || "audio"}`}
      onClick={() => toggle(url)}
      className={`flex-shrink-0 size-10 md:size-12 rounded-full ${isPlaying ? "bg-blue-100" : "bg-slate-100 hover:bg-slate-200"} flex items-center justify-center transition-colors`}
    >
      <span aria-hidden="true" className={`material-symbols-outlined ${isPlaying ? "text-blue-600" : "text-slate-600"} text-xl md:text-2xl`}>
        {isPlaying ? "pause" : "volume_up"}
      </span>
    </button>
  );
}

function WordCard({ item }: { item: VocabularyItem }) {
  return (
    <div className="flex items-center gap-4 p-4 bg-white rounded-xl border border-slate-200 hover:border-slate-300 transition-colors">
      {item.imageUrl && (
        <Zoomable
          url={item.imageUrl}
          label={`Expand picture of ${item.word || "word"}`}
          className="flex-shrink-0 cursor-pointer hover:opacity-90 transition-opacity"
        >
          <img
            src={item.imageUrl}
            alt={item.word}
            className="w-20 h-20 md:w-28 md:h-28 object-cover rounded-xl border border-slate-200"
          />
        </Zoomable>
      )}
      {item.audioUrl && <PlayButton url={item.audioUrl} word={item.word} />}
      <div className="flex-1 min-w-0">
        <h4 className="text-base md:text-lg font-bold text-slate-800">{item.word}</h4>
        {item.definition && <p className="text-sm text-slate-500 mt-0.5">{item.definition}</p>}
      </div>
    </div>
  );
}

export default function VocabularyModule({ content }: VocabularyData) {
  return (
    <div className="w-full">
      {content.vocabularyTitle && (
        <h3 className="text-lg font-semibold text-slate-800 mb-4">{content.vocabularyTitle}</h3>
      )}
      {content.vocabularyItems.length > 0 ? (
        <div className="space-y-3">
          {content.vocabularyItems.map((item) => <WordCard key={item.id} item={item} />)}
        </div>
      ) : (
        <p className="text-slate-500 text-sm">No vocabulary items added</p>
      )}
    </div>
  );
}
