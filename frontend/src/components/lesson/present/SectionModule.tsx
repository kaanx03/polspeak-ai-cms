import type { SectionModule as SectionData } from "@/lib/lesson/modules";

export default function SectionModule({ content }: SectionData) {
  return (
    <div className="flex items-center gap-4 pt-2">
      <div className="h-px flex-1 bg-slate-200" />
      <h2 className="text-2xl font-bold text-slate-700 whitespace-nowrap px-2">
        {content.title || "Section"}
      </h2>
      <div className="h-px flex-1 bg-slate-200" />
    </div>
  );
}
