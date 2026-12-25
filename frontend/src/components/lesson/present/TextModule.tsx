import type { TextModule as TextData } from "@/lib/lesson/modules";
import { BlockText } from "./FormattedText";

export default function TextModule({ content }: TextData) {
  return (
    <div
      className="prose prose-slate max-w-none rounded-lg p-4"
      style={{ backgroundColor: content.textBgColor || "transparent" }}
    >
      <div className="text-lg text-slate-700 leading-relaxed">
        <BlockText text={content.text} />
      </div>
    </div>
  );
}
