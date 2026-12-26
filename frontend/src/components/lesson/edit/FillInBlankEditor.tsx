import { newId } from "@/lib/id";
import { alignBlanks } from "@/lib/lesson/blanks";
import type { TextBlank } from "@/lib/lesson/modules";
import { change, MarkedText, TextField } from "./fields";
import type { EditorProps } from "./types";

const newBlank = (): TextBlank => ({ id: newId(), answer: "" });

const toAlternatives = (text: string) =>
  text.split(",").map((part) => part.trim()).filter(Boolean);

export default function FillInBlankEditor({ data, onChange }: EditorProps<"fill_in_blank">) {
  const text = data.text ?? "";
  const setText = (next: string) => onChange({ ...data, ...alignBlanks(next, data.blanks, newBlank) });

  return (
    <div className="space-y-3">
      <MarkedText
        label="Text with blanks"
        rows={4}
        maxLength={5000}
        placeholder="Type the text and press “Blank” where a word is missing."
        value={text}
        onChange={setText}
        // An unused number becomes a new blank, whatever its place in the text
        onInsertBlank={(at) => setText(`${text.slice(0, at)}{{${data.blanks.length + 1}}}${text.slice(at)}`)}
      />
      {data.blanks.map((blank, i) => (
        <div key={blank.id} className="flex items-center gap-2">
          <span className="w-10 text-center text-xs font-mono text-slate-500">{`{{${i + 1}}}`}</span>
          <TextField
            label={`Answer ${i + 1}`}
            maxLength={200}
            value={blank.answer}
            onChange={(answer) => onChange({ ...data, blanks: change(data.blanks, blank.id, { answer }) })}
          />
          <Alternatives
            number={i + 1}
            values={blank.alternatives ?? []}
            onChange={(alternatives) =>
              onChange({ ...data, blanks: change(data.blanks, blank.id, { alternatives }) })
            }
          />
        </div>
      ))}
    </div>
  );
}

interface AlternativesProps {
  number: number;
  values: string[];
  onChange: (values: string[]) => void;
}

/** Not controlled, because a comma that was just typed would disappear again. */
function Alternatives({ number, values, onChange }: AlternativesProps) {
  return (
    <input
      type="text"
      aria-label={`Other accepted answers for blank ${number}`}
      placeholder="Also accepted: did not, didn't"
      defaultValue={values.join(", ")}
      onChange={(e) => onChange(toAlternatives(e.target.value))}
      className="flex-1 min-w-0 bg-white rounded border border-slate-200 px-3 py-2 text-sm focus:ring-2 focus:ring-indigo-500 focus:border-transparent"
    />
  );
}
