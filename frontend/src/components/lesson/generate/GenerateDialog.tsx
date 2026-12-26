"use client";

import { useEffect, useState } from "react";
import FormDialog, { FIELD } from "@/components/FormDialog";
import {
  CEFR_LEVELS,
  createGeneration,
  fetchCurriculumTopics,
  fetchTopicsWithoutLesson,
  fetchUsage,
  toCefrLevel,
  type CefrLevel,
  type CurriculumTopic,
  type Generation,
  type LessonLength,
  type TextModuleType,
  type Usage,
} from "@/lib/api";
import { runAsync } from "@/lib/async";
import { formatDate, formatTime } from "@/lib/format";

const LENGTHS: { value: LessonLength; label: string }[] = [
  { value: "SHORT", label: "Short" },
  { value: "NORMAL", label: "Normal" },
  { value: "LONG", label: "Long" },
];

const TYPES: { value: TextModuleType; label: string }[] = [
  { value: "section", label: "Section headers" },
  { value: "text", label: "Text" },
  { value: "vocabulary", label: "Vocabulary" },
  { value: "quiz", label: "Quiz" },
  { value: "fill_in_blank", label: "Fill in the blank" },
  { value: "inline_choice", label: "Inline choice" },
  { value: "matching", label: "Matching" },
  { value: "true_false", label: "True or false" },
];

/** How many topics without a lesson are offered. */
const SUGGESTIONS = 3;

interface GenerateDialogProps {
  level?: CefrLevel;
  onClose: () => void;
  onStarted: (generation: Generation) => void;
}

/** The request for a draft that the AI writes in the background. */
export default function GenerateDialog({ level: firstLevel = "A1", onClose, onStarted }: GenerateDialogProps) {
  const [topics, setTopics] = useState<CurriculumTopic[]>([]);
  const [withoutLesson, setWithoutLesson] = useState<CurriculumTopic[]>([]);
  const [usage, setUsage] = useState<Usage | null>(null);
  const [level, setLevel] = useState(firstLevel);
  const [topicId, setTopicId] = useState("");
  const [length, setLength] = useState<LessonLength>("NORMAL");
  const [types, setTypes] = useState<ReadonlySet<TextModuleType>>(new Set(["text", "quiz", "fill_in_blank"]));
  const [note, setNote] = useState("");

  useEffect(() => {
    runAsync(async () => setTopics(await fetchCurriculumTopics()));
    runAsync(async () => setWithoutLesson(await fetchTopicsWithoutLesson()));
    runAsync(async () => setUsage(await fetchUsage()));
  }, []);

  const ofLevel = topics.filter((topic) => topic.level === level);

  const suggested = withoutLesson.filter((topic) => topic.level === level).slice(0, SUGGESTIONS);

  const toggle = (type: TextModuleType) => {
    const next = new Set(types);
    if (!next.delete(type)) next.add(type);
    setTypes(next);
  };

  const submit = async () =>
    onStarted(
      await createGeneration({
        level,
        topic_id: topicId,
        length,
        module_types: TYPES.map(({ value }) => value).filter((type) => types.has(type)),
        note: note.trim() || undefined,
      }),
    );

  const budget = usage && `Budget left today: ${usage.percent}%`;
  const renewal = usage && usage.percent < 100 ? `, full again on ${formatDate(usage.renews_at)} at ${formatTime(usage.renews_at)}` : "";

  return (
    <FormDialog
      title="Generate a lesson"
      submitLabel="Generate"
      canSubmit={types.size > 0}
      onSubmit={submit}
      onClose={onClose}
      footer={budget && budget + renewal}
    >
      <div className="grid grid-cols-[6rem_1fr] gap-3">
        <label>
          Level
          <select
            value={level}
            onChange={(e) => {
              setLevel(toCefrLevel(e.target.value) ?? level);
              setTopicId("");
            }}
            className={FIELD}
          >
            {CEFR_LEVELS.map((value) => <option key={value}>{value}</option>)}
          </select>
        </label>
        <label>
          Topic
          <select required value={topicId} onChange={(e) => setTopicId(e.target.value)} className={FIELD}>
            <option value="">{ofLevel.length > 0 ? "Choose a topic" : "The curriculum has no topic for this level"}</option>
            {ofLevel.map((topic) => <option key={topic.id} value={topic.id}>{topic.title}</option>)}
          </select>
        </label>
      </div>
      {suggested.length > 0 && (
        <div role="group" aria-label="Topics without a lesson" className="flex flex-wrap items-center gap-2 text-xs text-slate-500">
          No lesson yet:
          {suggested.map((topic) => (
            <button
              key={topic.id}
              type="button"
              aria-pressed={topicId === topic.id}
              onClick={() => setTopicId(topic.id)}
              className="rounded-full border border-violet-200 bg-violet-50 px-2.5 py-1 font-medium text-violet-700 hover:bg-violet-100"
            >
              {topic.title}
            </button>
          ))}
        </div>
      )}

      <fieldset>
        <legend className="mb-1">Length</legend>
        <div className="flex gap-4">
          {LENGTHS.map(({ value, label }) => (
            <label key={value} className="flex items-center gap-1.5">
              <input type="radio" name="length" checked={length === value} onChange={() => setLength(value)} />
              {label}
            </label>
          ))}
        </div>
      </fieldset>

      <fieldset>
        <legend className="mb-1">Include</legend>
        <div className="grid grid-cols-2 gap-1.5">
          {TYPES.map(({ value, label }) => (
            <label key={value} className="flex items-center gap-1.5">
              <input type="checkbox" checked={types.has(value)} onChange={() => toggle(value)} />
              {label}
            </label>
          ))}
        </div>
      </fieldset>

      <label className="block">
        Note
        <textarea
          value={note}
          onChange={(e) => setNote(e.target.value)}
          maxLength={500}
          rows={2}
          placeholder="For example: use a travel theme"
          className={FIELD}
        />
      </label>
      <p className="text-xs text-slate-500">Do not enter names or contact details of students.</p>
    </FormDialog>
  );
}
