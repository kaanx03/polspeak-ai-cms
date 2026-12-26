import { MarkedText } from "./fields";
import type { EditorProps } from "./types";

const WHITE = "#ffffff";
const BACKGROUNDS = [
  { color: WHITE, name: "White" },
  { color: "#f0efed", name: "Gray" },
  { color: "#f5ede9", name: "Brown" },
  { color: "#f0cdb1", name: "Orange" },
  { color: "#f9f3dc", name: "Yellow" },
  { color: "#e8f1ec", name: "Green" },
  { color: "#e5f2fc", name: "Blue" },
  { color: "#f3ebf9", name: "Purple" },
  { color: "#fae9f1", name: "Pink" },
  { color: "#fce9e7", name: "Red" },
];

export default function TextEditor({ data, onChange }: EditorProps<"text">) {
  const current = data.background_color ?? WHITE;
  return (
    <MarkedText
      label="Text"
      rows={6}
      maxLength={20000}
      placeholder="Enter your text here. A line that starts with # is a heading."
      value={data.text}
      background={current}
      onChange={(text) => onChange({ ...data, text })}
      tools={
        <div role="group" aria-label="Background" className="flex items-center gap-1">
          <span className="text-xs text-slate-500 mx-1">Background:</span>
          {BACKGROUNDS.map(({ color, name }) => (
            <button
              key={color}
              type="button"
              aria-label={name}
              aria-pressed={current === color}
              title={name}
              onClick={() => onChange({ ...data, background_color: color })}
              className={`size-6 rounded border-2 transition-all ${
                current === color ? "border-indigo-500 scale-110" : "border-slate-200 hover:border-slate-300"
              }`}
              style={{ backgroundColor: color }}
            />
          ))}
        </div>
      }
    />
  );
}
