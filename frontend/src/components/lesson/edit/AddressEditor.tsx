import type { EmbedType } from "@/lib/lesson/modules";
import { AddressField, MediaField, TextField } from "./fields";
import type { EditorProps } from "./types";

type AddressType = EmbedType | "link" | "youtube" | "pdf";

const PLACEHOLDERS: Record<Exclude<AddressType, "pdf">, string> = {
  youtube: "https://www.youtube.com/watch?v=…",
  link: "https://… or the embed code of a page",
  wordwall: "https://wordwall.net/embed/… or the embed code",
  miro: "https://miro.com/app/board/…",
  quizlet: "https://quizlet.com/…/embed or the embed code",
  genially: "https://view.genially.com/…",
  baamboozle: "https://www.baamboozle.com/game/…",
};

const HEIGHTS = { smallest: 100, largest: 2000, usual: 450 };

/** Modules that consist of one address. */
export default function AddressEditor({ data, onChange }: EditorProps<AddressType>) {
  if (data.type === "pdf") {
    return (
      <MediaField kind="pdf" label="PDF" url={data.url} onChange={({ url, name }) => onChange({ ...data, url, name })} />
    );
  }
  return (
    <div className="space-y-3">
      {data.type === "youtube" && (
        <TextField
          label="Title"
          placeholder="Title (optional)"
          maxLength={200}
          value={data.title}
          onChange={(title) => onChange({ ...data, title })}
        />
      )}
      <AddressField
        label="Address"
        placeholder={PLACEHOLDERS[data.type]}
        value={data.url}
        onChange={(url) => onChange({ ...data, url: url || undefined })}
      />
      {data.type === "link" && (
        <label className="flex items-center gap-2 text-xs text-slate-500">
          Height in pixels
          <input
            type="number"
            min={HEIGHTS.smallest}
            max={HEIGHTS.largest}
            step={50}
            value={data.height ?? HEIGHTS.usual}
            onChange={(e) => onChange({ ...data, height: e.target.valueAsNumber || undefined })}
            className="w-24 bg-white rounded border border-slate-200 px-2 py-1 text-sm text-slate-700"
          />
        </label>
      )}
    </div>
  );
}
