"use client";

import { useState } from "react";
import type { TrueFalseModule as TrueFalseData, TrueFalseStatement } from "@/lib/lesson/modules";
import CheckButton from "./CheckButton";
import { InlineText } from "./FormattedText";

function answerClass(value: boolean, answer: boolean | undefined, isTrue: boolean, showResults: boolean) {
  const picked = answer === value;
  if (!showResults || answer === undefined) {
    return picked
      ? "border-blue-500 bg-blue-50 text-blue-700"
      : "border-slate-200 text-slate-600 hover:border-slate-300";
  }
  if (isTrue === value) return "border-green-500 bg-green-50 text-green-700";
  return picked ? "border-red-500 bg-red-50 text-red-700" : "border-slate-200 text-slate-400";
}

interface StatementRowProps {
  statement: TrueFalseStatement;
  answer: boolean | undefined;
  showResults: boolean;
  onAnswer: (value: boolean) => void;
}

function StatementRow({ statement, answer, showResults, onAnswer }: StatementRowProps) {
  return (
    <div className="flex items-center gap-4 py-3">
      <p className="flex-1 text-slate-700">
        <InlineText text={statement.statement} />
      </p>
      <div role="group" aria-label={statement.statement} className="flex items-center gap-2">
        {[true, false].map((value) => (
          <button
            key={String(value)}
            type="button"
            aria-pressed={answer === value}
            onClick={() => onAnswer(value)}
            className={`px-4 py-1.5 rounded-lg border text-sm font-medium transition-all ${answerClass(value, answer, statement.isTrue, showResults)}`}
          >
            {value ? "True" : "False"}
          </button>
        ))}
      </div>
    </div>
  );
}

export default function TrueFalseModule({ content }: TrueFalseData) {
  const [answers, setAnswers] = useState(() => new Map<string, boolean>());
  const [showResults, setShowResults] = useState(false);

  return (
    <div className="space-y-4">
      {content.trueFalseTitle && (
        <h3 className="text-lg font-medium text-slate-800 mb-4">{content.trueFalseTitle}</h3>
      )}
      <div className="space-y-3">
        {content.trueFalseStatements.map((statement) => (
          <StatementRow
            key={statement.id}
            statement={statement}
            answer={answers.get(statement.id)}
            showResults={showResults}
            onAnswer={(value) => setAnswers((previous) => new Map(previous).set(statement.id, value))}
          />
        ))}
      </div>
      <CheckButton checked={showResults} hideLabel="Hide Results" onToggle={() => setShowResults(!showResults)} />
    </div>
  );
}
