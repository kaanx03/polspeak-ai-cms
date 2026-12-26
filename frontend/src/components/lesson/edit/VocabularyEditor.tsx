import { newId } from "@/lib/id";
import { AddButton, change, MediaField, Part, remove, TextField } from "./fields";
import type { EditorProps } from "./types";

export default function VocabularyEditor({ data, onChange }: EditorProps<"vocabulary">) {
  const setItems = (items: typeof data.items) => onChange({ ...data, items });
  return (
    <div className="space-y-3">
      <TextField
        label="Instruction"
        maxLength={200}
        value={data.title}
        onChange={(title) => onChange({ ...data, title })}
      />
      {data.items.map((item, i) => (
        <Part key={item.id} label={`Word ${i + 1}`} onRemove={() => setItems(remove(data.items, item.id))}>
          <TextField
            label={`Word ${i + 1}`}
            placeholder="Word"
            maxLength={200}
            value={item.word}
            onChange={(word) => setItems(change(data.items, item.id, { word }))}
          />
          <TextField
            label={`Definition ${i + 1}`}
            placeholder="Definition"
            maxLength={1000}
            value={item.definition}
            onChange={(definition) => setItems(change(data.items, item.id, { definition }))}
          />
          <MediaField
            kind="image"
            label="Picture"
            url={item.image_url}
            onChange={({ url, name }) =>
              setItems(change(data.items, item.id, { image_url: url, image_name: name }))
            }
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
      <AddButton onClick={() => setItems([...data.items, { id: newId(), word: "", definition: "" }])}>
        Word
      </AddButton>
    </div>
  );
}
