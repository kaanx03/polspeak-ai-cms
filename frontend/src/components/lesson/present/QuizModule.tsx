"use client";

import { useState } from "react";
import type { ModuleOf, QuizOption } from "@/lib/lesson/modules";
import { InlineText } from "./FormattedText";
import { Zoomable } from "./Lightbox";

function optionClasses(isSelected: boolean, isCorrect: boolean, answered: boolean) {
  if (answered && isCorrect) {
    return { button: "border-green-500 bg-green-50", indicator: "border-green-500 bg-green-500" };
  }
  if (answered && isSelected) {
    return { button: "border-red-500 bg-red-50", indicator: "border-red-500" };
  }
  if (isSelected) {
    return { button: "border-blue-500 bg-blue-50", indicator: "border-blue-500 bg-blue-500" };
  }
  return { button: "border-slate-200 hover:border-slate-300 hover:bg-slate-50", indicator: "border-slate-300" };
}

interface OptionButtonProps {
  option: QuizOption;
  isSelected: boolean;
  answered: boolean;
  onSelect: () => void;
}

function OptionButton({ option, isSelected, answered, onSelect }: OptionButtonProps) {
  const classes = optionClasses(isSelected, option.correct === true, answered);
  const showCheck = answered && option.correct;

  return (
    <button
      type="button"
      aria-pressed={isSelected}
      onClick={onSelect}
      className={`w-full text-left px-4 py-3 rounded-lg border transition-all flex items-center gap-3 ${classes.button}`}
    >
      <span className={`flex items-center justify-center size-5 rounded-full border-2 transition-colors ${classes.indicator}`}>
        {(isSelected || showCheck) && (
          <span aria-hidden="true" className="material-symbols-outlined text-white text-[14px]">
            {showCheck ? "check" : ""}
          </span>
        )}
      </span>
      <span className="text-slate-700">{option.text}</span>
      {showCheck && <span className="sr-only">(correct answer)</span>}
      {answered && isSelected && !option.correct && <span className="sr-only">(wrong answer)</span>}
    </button>
  );
}

function QuestionMedia({ imageUrl, audioUrl }: { imageUrl?: string; audioUrl?: string }) {
  if (!imageUrl && !audioUrl) return null;
  return (
    <div className="space-y-3 mb-4">
      {imageUrl && (
        <Zoomable
          url={imageUrl}
          label="Expand question image"
          className="block w-full rounded-lg overflow-hidden border border-slate-200 cursor-pointer hover:opacity-90 transition-opacity"
        >
          <img src={imageUrl} alt="Question" className="w-full h-auto object-contain" />
        </Zoomable>
      )}
      {audioUrl && (
        <audio controls className="w-full" style={{ height: "40px" }}>
          <source src={audioUrl} />
        </audio>
      )}
    </div>
  );
}

export default function QuizModule({ data }: { data: ModuleOf<"quiz"> }) {
  const [selected, setSelected] = useState<string | null>(null);

  return (
    <div className="space-y-4">
      <h3 className="text-lg font-medium text-slate-800 mb-4">
        <InlineText text={data.question ?? ""} />
      </h3>
      <QuestionMedia imageUrl={data.image_url} audioUrl={data.audio_url} />
      <div className="space-y-2">
        {data.options.map((option) => (
          <OptionButton
            key={option.id}
            option={option}
            isSelected={selected === option.id}
            answered={selected !== null}
            onSelect={() => setSelected(option.id)}
          />
        ))}
      </div>
    </div>
  );
}
