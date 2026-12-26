import { TextField } from "./fields";
import type { EditorProps } from "./types";

export default function SectionEditor({ data, onChange }: EditorProps<"section">) {
  return (
    <TextField
      label="Section title"
      maxLength={200}
      value={data.title}
      onChange={(title) => onChange({ ...data, title })}
    />
  );
}
