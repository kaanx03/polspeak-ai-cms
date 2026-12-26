import { newId } from "@/lib/id";
import { AddButton, change, MediaField, Part, remove, TextField } from "./fields";
import type { EditorProps } from "./types";

export default function AudioEditor({ data, onChange }: EditorProps<"audio">) {
  const setItems = (items: typeof data.items) => onChange({ ...data, items });
  return (
    <div className="space-y-3">
      <select
        aria-label="How the recordings are shown"
        value={data.play_mode ?? "CONTROLS"}
        onChange={(e) => onChange({ ...data, play_mode: e.target.value === "CLICK" ? "CLICK" : "CONTROLS" })}
        className="bg-white rounded border border-slate-200 px-3 py-2 text-sm"
      >
        <option value="CONTROLS">Full player</option>
        <option value="CLICK">Click to play</option>
      </select>
      {data.items.map((item, i) => (
        <Part key={item.id} label={`Recording ${i + 1}`} onRemove={() => setItems(remove(data.items, item.id))}>
          <TextField
            label={`Title ${i + 1}`}
            placeholder="Title"
            maxLength={200}
            value={item.title}
            onChange={(title) => setItems(change(data.items, item.id, { title }))}
          />
          <MediaField
            kind="audio"
            label="Recording"
            url={item.audio_url}
            onChange={({ url, name }) =>
              setItems(change(data.items, item.id, { audio_url: url, audio_name: name }))
            }
          />
        </Part>
      ))}
      <AddButton onClick={() => setItems([...data.items, { id: newId() }])}>Recording</AddButton>
    </div>
  );
}
