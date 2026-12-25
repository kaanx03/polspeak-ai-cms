import type { BaamboozleModule as BaamboozleData } from "@/lib/lesson/modules";

export default function BaamboozleModule({ content }: BaamboozleData) {
  if (!content.baamboozleUrl) return null;
  return (
    <div className="py-4">
      <a
        href={content.baamboozleUrl}
        target="_blank"
        rel="noopener noreferrer"
        className="inline-flex items-center gap-2 px-5 py-2.5 bg-pink-500 hover:bg-pink-600 text-white rounded-lg font-medium transition-colors"
      >
        <span aria-hidden="true" className="material-symbols-outlined text-[20px]">open_in_new</span>
        Open Baamboozle Activity
      </a>
    </div>
  );
}
