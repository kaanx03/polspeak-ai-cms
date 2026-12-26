import type { ModuleOf } from "@/lib/lesson/modules";
import { BlockText } from "./FormattedText";

export default function TextModule({ data }: { data: ModuleOf<"text"> }) {
  return (
    <div
      className="prose prose-slate max-w-none rounded-lg p-4"
      style={{ backgroundColor: data.background_color || "transparent" }}
    >
      <div className="text-lg text-slate-700 leading-relaxed">
        <BlockText text={data.text ?? ""} />
      </div>
    </div>
  );
}
