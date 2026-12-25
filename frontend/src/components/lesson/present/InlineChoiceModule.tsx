"use client";

import { useState } from "react";
import { splitNumberedBlanks } from "@/lib/lesson/blanks";
import type {
  InlineChoiceBlank,
  InlineChoiceModule as InlineChoiceData,
  InlineChoiceSentence,
} from "@/lib/lesson/modules";
import CheckButton from "./CheckButton";
import { choiceClass, shuffledChoices } from "./choices";

interface DropdownProps {
  blank: InlineChoiceBlank;
  options: string[];
  label: string;
  selected: string;
  showResults: boolean;
  onSelect: (value: string) => void;
}

function Dropdown({ blank, options, label, selected, showResults, onSelect }: DropdownProps) {
  const isWrong = showResults && selected !== "" && selected !== blank.correctAnswer;

  return (
    <span className="inline-flex items-center align-middle mx-1">
      <span className="relative inline-block">
        <select
          aria-label={label}
          value={selected}
          onChange={(e) => onSelect(e.target.value)}
          className={`px-2 py-0.5 pr-6 rounded border text-sm appearance-none cursor-pointer transition-colors ${choiceClass(showResults, selected, blank.correctAnswer, "border-slate-300 text-slate-600")}`}
        >
          <option value="">Select...</option>
          {options.map((option, i) => (
            <option key={i} value={option}>{option}</option>
          ))}
        </select>
        <span aria-hidden="true" className="material-symbols-outlined absolute right-1 top-1/2 -translate-y-1/2 text-slate-400 pointer-events-none text-[14px]">
          expand_more
        </span>
      </span>
      {isWrong && <span className="text-green-600 text-xs font-medium ml-1">{blank.correctAnswer}</span>}
    </span>
  );
}

interface SentenceProps {
  sentence: InlineChoiceSentence;
  number: number;
  showResults: boolean;
}

function Sentence({ sentence, number, showResults }: SentenceProps) {
  const [options] = useState(() =>
    sentence.blanks.map((blank) => shuffledChoices(blank.correctAnswer, blank.options)),
  );
  const [selections, setSelections] = useState(() => new Map<number, string>());

  return (
    <p className="text-slate-700 leading-loose">
      <span className="font-semibold text-slate-500 mr-2">{number}.</span>
      {splitNumberedBlanks(sentence.text).map((segment, part) => {
        if (segment.kind === "text") return <span key={part}>{segment.text}</span>;

        // Markers count from 1 and pick the blank with that number
        const index = segment.number - 1;
        const blank = sentence.blanks[index];
        if (!blank) return null;

        return (
          <Dropdown
            key={part}
            blank={blank}
            options={options[index] ?? []}
            label={`Sentence ${number}, blank ${segment.number}`}
            selected={selections.get(index) ?? ""}
            showResults={showResults}
            onSelect={(value) => setSelections((previous) => new Map(previous).set(index, value))}
          />
        );
      })}
    </p>
  );
}

export default function InlineChoiceModule({ content }: InlineChoiceData) {
  const [showResults, setShowResults] = useState(false);

  return (
    <div className="space-y-4">
      {content.inlineChoiceTitle && (
        <h3 className="text-lg font-medium text-slate-800 mb-4">{content.inlineChoiceTitle}</h3>
      )}
      <div className="space-y-4">
        {content.inlineChoiceSentences.map((sentence, index) => (
          <Sentence key={sentence.id} sentence={sentence} number={index + 1} showResults={showResults} />
        ))}
      </div>
      <CheckButton checked={showResults} hideLabel="Hide Results" onToggle={() => setShowResults(!showResults)} />
    </div>
  );
}
