import { newId } from "@/lib/id";
import { AddButton, change, MarkedText, MediaField, remove, RemoveButton, TextField } from "./fields";
import type { EditorProps } from "./types";

export default function QuizEditor({ data, onChange }: EditorProps<"quiz">) {
  const setOptions = (options: typeof data.options) => onChange({ ...data, options });
  return (
    <div className="space-y-3">
      <MarkedText
        label="Question"
        rows={2}
        maxLength={1000}
        placeholder="Quiz question..."
        value={data.question}
        onChange={(question) => onChange({ ...data, question })}
      />
      <MediaField
        kind="image"
        label="Picture"
        url={data.image_url}
        onChange={({ url, name }) => onChange({ ...data, image_url: url, image_name: name })}
      />
      <MediaField
        kind="audio"
        label="Recording"
        url={data.audio_url}
        onChange={({ url, name }) => onChange({ ...data, audio_url: url, audio_name: name })}
      />
      <div className="space-y-1.5">
        {data.options.map((option, i) => (
          <div key={option.id} className="flex items-center gap-2">
            <input
              type="radio"
              name={`correct-${data.id}`}
              aria-label={`Option ${i + 1} is correct`}
              checked={option.correct === true}
              onChange={() => setOptions(data.options.map((o) => ({ ...o, correct: o.id === option.id })))}
              className="size-4 accent-emerald-600"
            />
            <TextField
              label={`Option ${i + 1}`}
              maxLength={500}
              value={option.text}
              onChange={(text) => setOptions(change(data.options, option.id, { text }))}
            />
            <RemoveButton
              label={`Remove option ${i + 1}`}
              disabled={data.options.length <= 2}
              onClick={() => setOptions(remove(data.options, option.id))}
            />
          </div>
        ))}
        <AddButton onClick={() => setOptions([...data.options, { id: newId(), text: "", correct: false }])}>
          Option
        </AddButton>
      </div>
    </div>
  );
}
