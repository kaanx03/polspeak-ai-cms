import { newId } from "@/lib/id";
import { alignBlanks } from "@/lib/lesson/blanks";
import type { ChoiceBlank, InlineChoiceSentence } from "@/lib/lesson/modules";
import { AddButton, change, Choices, MarkedText, Part, remove, TextField } from "./fields";
import type { EditorProps } from "./types";

const newBlank = (): ChoiceBlank => ({ id: newId(), options: ["", ""] });

interface SentenceProps {
  sentence: InlineChoiceSentence;
  number: number;
  onChange: (sentence: InlineChoiceSentence) => void;
}

function Sentence({ sentence, number, onChange }: SentenceProps) {
  const text = sentence.text ?? "";
  const setText = (next: string) => onChange({ ...sentence, ...alignBlanks(next, sentence.blanks, newBlank) });

  return (
    <>
      <MarkedText
        label={`Sentence ${number}`}
        rows={2}
        maxLength={1000}
        placeholder="Type the sentence and press “Blank” where the student chooses a word."
        value={text}
        onChange={setText}
        onInsertBlank={(at) =>
          setText(`${text.slice(0, at)}{{${sentence.blanks.length + 1}}}${text.slice(at)}`)
        }
      />
      {sentence.blanks.map((blank, i) => (
        <div key={blank.id} className="pl-3 border-l-2 border-violet-200">
          <p className="text-xs font-mono text-slate-500 mb-1">{`{{${i + 1}}}`}</p>
          <Choices
            name={`Sentence ${number}, blank ${i + 1}`}
            options={blank.options}
            correct={blank.correct_option}
            onChange={(options, correct_option) =>
              onChange({ ...sentence, blanks: change(sentence.blanks, blank.id, { options, correct_option }) })
            }
          />
        </div>
      ))}
    </>
  );
}

export default function InlineChoiceEditor({ data, onChange }: EditorProps<"inline_choice">) {
  return (
    <div className="space-y-3">
      <TextField
        label="Instruction"
        maxLength={200}
        value={data.title}
        onChange={(title) => onChange({ ...data, title })}
      />
      {data.sentences.map((sentence, i) => (
        <Part
          key={sentence.id}
          label={`Sentence ${i + 1}`}
          onRemove={() => onChange({ ...data, sentences: remove(data.sentences, sentence.id) })}
        >
          <Sentence
            sentence={sentence}
            number={i + 1}
            onChange={(next) => onChange({ ...data, sentences: change(data.sentences, sentence.id, next) })}
          />
        </Part>
      ))}
      <AddButton
        onClick={() =>
          onChange({ ...data, sentences: [...data.sentences, { id: newId(), text: "", blanks: [] }] })
        }
      >
        Sentence
      </AddButton>
    </div>
  );
}
