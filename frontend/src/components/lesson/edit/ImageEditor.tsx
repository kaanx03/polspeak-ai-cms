import { newId } from "@/lib/id";
import { AddButton, change, MediaField, Part, remove, TextField } from "./fields";
import type { EditorProps } from "./types";

export default function ImageEditor({ data, onChange }: EditorProps<"image">) {
  const setItems = (items: typeof data.items) => onChange({ ...data, items });
  return (
    <div className="space-y-3">
      {data.items.map((item, i) => (
        <Part key={item.id} label={`Image ${i + 1}`} onRemove={() => setItems(remove(data.items, item.id))}>
          <MediaField
            kind="image"
            label="Image"
            url={item.image_url}
            onChange={({ url, name }) =>
              setItems(change(data.items, item.id, { image_url: url, image_name: name }))
            }
          />
          <div className="flex items-center gap-2">
            <TextField
              label={`Caption ${i + 1}`}
              placeholder="Caption"
              maxLength={500}
              value={item.caption}
              onChange={(caption) => setItems(change(data.items, item.id, { caption }))}
            />
            <select
              aria-label={`Format of image ${i + 1}`}
              value={item.orientation ?? "LANDSCAPE"}
              onChange={(e) =>
                setItems(
                  change(data.items, item.id, {
                    orientation: e.target.value === "PORTRAIT" ? "PORTRAIT" : "LANDSCAPE",
                  }),
                )
              }
              className="bg-white rounded border border-slate-200 px-2 py-2 text-sm"
            >
              <option value="LANDSCAPE">Landscape</option>
              <option value="PORTRAIT">Portrait</option>
            </select>
          </div>
        </Part>
      ))}
      <AddButton onClick={() => setItems([...data.items, { id: newId(), orientation: "LANDSCAPE" }])}>
        Image
      </AddButton>
    </div>
  );
}
