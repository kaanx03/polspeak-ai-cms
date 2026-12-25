"use client";

import { useState } from "react";
import type { ImageChoiceItem, ImageChoiceModule as ImageChoiceData } from "@/lib/lesson/modules";
import CheckButton from "./CheckButton";
import { choiceClass, shuffledChoices } from "./choices";
import { Zoomable } from "./Lightbox";

function gridClass(count: number) {
  if (count === 1) return "grid-cols-1 max-w-sm mx-auto";
  if (count === 2) return "grid-cols-2 max-w-2xl mx-auto";
  if (count === 4) return "grid-cols-2";
  return "grid-cols-3";
}

interface ItemCardProps {
  item: ImageChoiceItem;
  number: number;
  showResults: boolean;
}

function ItemCard({ item, number, showResults }: ItemCardProps) {
  const [options] = useState(() => shuffledChoices(item.correctOption, item.options));
  const [selected, setSelected] = useState("");
  const isWrong = showResults && selected !== "" && selected !== item.correctOption;

  return (
    <div className="flex flex-col">
      <Zoomable
        url={item.imageUrl}
        label={`Expand picture ${number}`}
        className="block w-full aspect-square rounded-lg overflow-hidden bg-slate-100 border border-slate-200 mb-2 cursor-pointer hover:opacity-90 transition-opacity"
      >
        {item.imageUrl ? (
          <img src={item.imageUrl} alt="" className="w-full h-full object-cover" />
        ) : (
          <div className="w-full h-full flex items-center justify-center">
            <span aria-hidden="true" className="material-symbols-outlined text-4xl text-slate-400">image</span>
          </div>
        )}
      </Zoomable>
      <div className="relative">
        <select
          aria-label={`Word for picture ${number}`}
          value={selected}
          onChange={(e) => setSelected(e.target.value)}
          className={`w-full px-3 py-2 rounded-lg border text-sm appearance-none cursor-pointer transition-colors ${choiceClass(showResults, selected, item.correctOption, "border-slate-200 text-slate-600")}`}
        >
          <option value="">Select...</option>
          {options.map((option, i) => (
            <option key={i} value={option}>{option}</option>
          ))}
        </select>
        <span aria-hidden="true" className="material-symbols-outlined absolute right-2 top-1/2 -translate-y-1/2 text-slate-400 pointer-events-none text-[18px]">
          expand_more
        </span>
      </div>
      {isWrong && <p className="text-xs text-green-600 mt-1 font-medium">{item.correctOption}</p>}
    </div>
  );
}

export default function ImageChoiceModule({ content }: ImageChoiceData) {
  const [showResults, setShowResults] = useState(false);
  const items = content.imageChoiceItems;

  return (
    <div className="space-y-4">
      {content.imageChoiceTitle && (
        <h3 className="text-lg font-medium text-slate-800 mb-4">{content.imageChoiceTitle}</h3>
      )}
      {items.length > 0 && (
        <div className={`grid gap-4 ${gridClass(items.length)}`}>
          {items.map((item, index) => (
            <ItemCard key={item.id} item={item} number={index + 1} showResults={showResults} />
          ))}
        </div>
      )}
      <CheckButton checked={showResults} hideLabel="Hide Results" onToggle={() => setShowResults(!showResults)} />
    </div>
  );
}
