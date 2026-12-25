"use client";

import { useState } from "react";
import { parseFillBlankSentence, type BlankSegment } from "@/lib/lesson/blanks";
import type { FillBlankModule as FillBlankData } from "@/lib/lesson/modules";
import CheckButton from "./CheckButton";

const normalize = (value: string) => value.toLowerCase().trim();

interface BlankProps {
  number: number;
  value: string;
  answer: string;
  checked: boolean;
  onChange: (value: string) => void;
}

function Blank({ number, value, answer, checked, onChange }: BlankProps) {
  const isCorrect = checked && answer !== "" && normalize(value) === normalize(answer);
  const isWrong = checked && value !== "" && !isCorrect;
  const colors = isCorrect
    ? "border-green-500 bg-green-50 text-green-700"
    : isWrong
      ? "border-red-500 bg-red-50 text-red-700"
      : "border-blue-400 bg-blue-50 text-slate-700 focus:border-blue-600";

  return (
    <>
      <input
        type="text"
        aria-label={`Blank ${number}`}
        aria-invalid={isWrong}
        className={`inline-block w-28 mx-1 px-2 py-1 border-b-2 text-center font-medium focus:outline-none transition-colors ${colors}`}
        placeholder="..."
        value={value}
        onChange={(e) => onChange(e.target.value)}
      />
      {isWrong && <span className="text-green-600 font-medium ml-1 text-sm">{answer}</span>}
    </>
  );
}

function Exercise({ content }: { content: FillBlankData["content"] }) {
  const [values, setValues] = useState<string[]>([]);
  const [checked, setChecked] = useState(false);
  const sentence = parseFillBlankSentence(content.sentence);

  const renderBlank = (index: number) => (
    <Blank
      number={index + 1}
      value={values[index] ?? ""}
      answer={content.answers[index] ?? ""}
      checked={checked}
      onChange={(value) =>
        setValues((previous) => {
          const next = [...previous];
          next[index] = value;
          return next;
        })
      }
    />
  );

  // Numbered blanks are filled in reading order, whatever number the marker carries
  const renderLines = (lines: BlankSegment[][]) => {
    const blanksBefore = (line: number, part: number) =>
      [...lines.slice(0, line).flat(), ...lines[line].slice(0, part)].filter((s) => s.kind === "blank").length;

    return lines.map((segments, line) => (
      <p key={line} className="text-lg text-slate-700 leading-loose">
        {segments.map((segment, part) =>
          segment.kind === "text" ? (
            <span key={part}>{segment.text}</span>
          ) : (
            <span key={part} className="inline-flex items-center align-middle">
              {renderBlank(blanksBefore(line, part))}
            </span>
          ),
        )}
      </p>
    ));
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-6">
        {sentence.style === "numbered" ? (
          renderLines(sentence.lines)
        ) : (
          <>
            <span>{sentence.lead}</span>
            {sentence.blanks.map((blank, index) => (
              <span key={index}>
                {renderBlank(index)}
                {blank.after}
              </span>
            ))}
          </>
        )}
      </div>
      <CheckButton checked={checked} hideLabel="Hide Answers" onToggle={() => setChecked(!checked)} />
    </div>
  );
}

export default function FillBlankModule({ content }: FillBlankData) {
  return content.sentence ? <Exercise content={content} /> : null;
}
