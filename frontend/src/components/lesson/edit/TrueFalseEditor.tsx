import { newId } from "@/lib/id";
import { AddButton, change, remove, RemoveButton, TextField } from "./fields";
import type { EditorProps } from "./types";

export default function TrueFalseEditor({ data, onChange }: EditorProps<"true_false">) {
  const setStatements = (statements: typeof data.statements) => onChange({ ...data, statements });
  return (
    <div className="space-y-3">
      <TextField
        label="Instruction"
        maxLength={200}
        value={data.title}
        onChange={(title) => onChange({ ...data, title })}
      />
      {data.statements.map((statement, i) => (
        <div key={statement.id} className="flex items-center gap-2">
          <TextField
            label={`Statement ${i + 1}`}
            maxLength={1000}
            value={statement.statement}
            onChange={(text) => setStatements(change(data.statements, statement.id, { statement: text }))}
          />
          <select
            aria-label={`Answer to statement ${i + 1}`}
            value={String(statement.is_true === true)}
            onChange={(e) =>
              setStatements(change(data.statements, statement.id, { is_true: e.target.value === "true" }))
            }
            className="bg-white rounded border border-slate-200 px-2 py-2 text-sm"
          >
            <option value="true">True</option>
            <option value="false">False</option>
          </select>
          <RemoveButton
            label={`Remove statement ${i + 1}`}
            onClick={() => setStatements(remove(data.statements, statement.id))}
          />
        </div>
      ))}
      <AddButton
        onClick={() => setStatements([...data.statements, { id: newId(), statement: "", is_true: true }])}
      >
        Statement
      </AddButton>
    </div>
  );
}
