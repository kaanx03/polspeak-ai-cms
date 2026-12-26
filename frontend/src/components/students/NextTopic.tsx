"use client";

import { useEffect, useState } from "react";
import { fetchNextTopic, type CurriculumTopic } from "@/lib/api";
import { runAsync } from "@/lib/async";

interface NextTopicProps {
  coveredTopicIds: string[];
  onCovered: (topicId: string) => void;
}

/** The topic to teach next, following the prerequisites of the curriculum. */
export default function NextTopic({ coveredTopicIds, onCovered }: NextTopicProps) {
  const [topic, setTopic] = useState<CurriculumTopic | null>(null);

  useEffect(() => {
    let isCurrent = true;
    runAsync(async () => {
      const next = await fetchNextTopic(coveredTopicIds);
      if (isCurrent) setTopic(next);
    });
    return () => {
      isCurrent = false;
    };
  }, [coveredTopicIds]);

  if (!topic) return null;
  return (
    <section
      aria-label="Next topic"
      className="flex flex-wrap items-center gap-3 rounded-lg border border-indigo-200 bg-indigo-50 p-4"
    >
      <div className="min-w-0 flex-1">
        <h3 className="text-xs font-semibold text-indigo-700">Next topic</h3>
        <p className="font-bold text-slate-900">{topic.title} <span className="font-medium text-slate-500">{topic.level}</span></p>
        <p className="text-sm text-slate-600">{topic.description}</p>
      </div>
      <button
        type="button"
        onClick={() => onCovered(topic.id)}
        className="rounded-lg bg-indigo-600 px-3 py-2 text-sm font-medium text-white hover:bg-indigo-700"
      >
        Mark as covered
      </button>
    </section>
  );
}
