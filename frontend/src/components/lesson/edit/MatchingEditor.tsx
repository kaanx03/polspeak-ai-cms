import { newId } from "@/lib/id";
import { AddButton, change, MediaField, Part, remove, TextField } from "./fields";
import type { EditorProps } from "./types";

export default function MatchingEditor({ data, onChange }: EditorProps<"matching">) {
  const withPictures = data.matching_type === "WORD_IMAGE";
  const setPairs = (pairs: typeof data.pairs) => onChange({ ...data, pairs });
  return (
    <div className="space-y-3">
      <select
        aria-label="What to match"
        value={data.matching_type ?? "WORD_DEFINITION"}
        onChange={(e) =>
          onChange({
            ...data,
            matching_type: e.target.value === "WORD_IMAGE" ? "WORD_IMAGE" : "WORD_DEFINITION",
            // What the other kind showed on the right would stay hidden in the lesson
            pairs: data.pairs.map(({ id, left }) => ({ id, left })),
          })
        }
        className="bg-white rounded border border-slate-200 px-3 py-2 text-sm"
      >
        <option value="WORD_DEFINITION">Word and definition</option>
        <option value="WORD_IMAGE">Word and picture</option>
      </select>
      {data.pairs.map((pair, i) => (
        <Part key={pair.id} label={`Pair ${i + 1}`} onRemove={() => setPairs(remove(data.pairs, pair.id))}>
          <TextField
            label={`Pair ${i + 1}: word`}
            placeholder="Word"
            maxLength={500}
            value={pair.left}
            onChange={(left) => setPairs(change(data.pairs, pair.id, { left }))}
          />
          {withPictures ? (
            <MediaField
              kind="image"
              label="Picture"
              url={pair.right_image_url}
              onChange={({ url }) => setPairs(change(data.pairs, pair.id, { right_image_url: url }))}
            />
          ) : (
            <TextField
              label={`Pair ${i + 1}: definition`}
              placeholder="Definition"
              maxLength={500}
              value={pair.right}
              onChange={(right) => setPairs(change(data.pairs, pair.id, { right }))}
            />
          )}
        </Part>
      ))}
      <AddButton onClick={() => setPairs([...data.pairs, { id: newId(), left: "" }])}>Pair</AddButton>
    </div>
  );
}
