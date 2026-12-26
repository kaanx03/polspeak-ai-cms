"use client";

import { useState } from "react";
import { splitBlanks } from "@/lib/lesson/blanks";
import type { ModuleOf, TextBlank } from "@/lib/lesson/modules";
import CheckButton from "./CheckButton";
import { InlineText } from "./FormattedText";

/** Capital letters, extra spaces and curly apostrophes do not make an answer wrong. */
const normalize = (value: string) =>
  value.toLowerCase().trim().replace(/\s+/g, " ").replaceAll("’", "'");

const isAnswer = (blank: TextBlank, value: string) =>
  [blank.answer, ...(blank.alternatives ?? [])].some(
    (answer) => answer && normalize(answer) === normalize(value),
  );

interface BlankProps {
  number: number;
  value: string;
  blank: TextBlank;
  checked: boolean;
  onChange: (value: string) => void;
}

function Blank({ number, value, blank, checked, onChange }: BlankProps) {
  const isCorrect = checked && isAnswer(blank, value);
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
      {isWrong && <span className="text-green-600 font-medium ml-1 text-sm">{blank.answer}</span>}
    </>
  );
}

export default function FillBlankModule({ data }: { data: ModuleOf<"fill_in_blank"> }) {
  const [values, setValues] = useState(() => new Map<number, string>());
  const [checked, setChecked] = useState(false);
  if (!data.text) return null;

  return (
    <div className="space-y-6">
      {data.text.split("\n").map((line, row) => (
        <p key={row} className="text-lg text-slate-700 leading-loose">
          {splitBlanks(line).map((segment, part) => {
            if (segment.kind === "text") return <InlineText key={part} text={segment.text} />;
            const blank = data.blanks[segment.number - 1];
            if (!blank) return null;
            return (
              <span key={part} className="inline-flex items-center align-middle">
                <Blank
                  number={segment.number}
                  value={values.get(segment.number) ?? ""}
                  blank={blank}
                  checked={checked}
                  onChange={(value) =>
                    setValues((previous) => new Map(previous).set(segment.number, value))
                  }
                />
              </span>
            );
          })}
        </p>
      ))}
      <CheckButton checked={checked} hideLabel="Hide Answers" onToggle={() => setChecked(!checked)} />
    </div>
  );
}
