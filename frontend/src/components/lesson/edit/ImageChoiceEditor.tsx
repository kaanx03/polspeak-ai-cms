import { newId } from "@/lib/id";
import { AddButton, change, Choices, MediaField, Part, remove, TextField } from "./fields";
import type { EditorProps } from "./types";

export default function ImageChoiceEditor({ data, onChange }: EditorProps<"image_choice">) {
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
        <Part key={item.id} label={`Picture ${i + 1}`} onRemove={() => setItems(remove(data.items, item.id))}>
          <MediaField
            kind="image"
            label="Picture"
            url={item.image_url}
            onChange={({ url, name }) =>
              setItems(change(data.items, item.id, { image_url: url, image_name: name }))
            }
          />
          <Choices
            name={`Picture ${i + 1}`}
            options={item.options}
            correct={item.correct_option}
            onChange={(options, correct_option) =>
              setItems(change(data.items, item.id, { options, correct_option }))
            }
          />
        </Part>
      ))}
      <AddButton onClick={() => setItems([...data.items, { id: newId(), options: ["", ""] }])}>
        Picture
      </AddButton>
    </div>
  );
}
