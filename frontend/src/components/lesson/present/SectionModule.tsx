import type { ModuleOf } from "@/lib/lesson/modules";

export default function SectionModule({ data }: { data: ModuleOf<"section"> }) {
  return (
    <div className="flex items-center gap-4 pt-2">
      <div className="h-px flex-1 bg-slate-200" />
      <h2 className="text-2xl font-bold text-slate-700 whitespace-nowrap px-2">
        {data.title || "Section"}
      </h2>
      <div className="h-px flex-1 bg-slate-200" />
    </div>
  );
}
