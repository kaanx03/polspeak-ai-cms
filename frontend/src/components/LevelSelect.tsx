import { FIELD } from "@/components/FormDialog";
import { CEFR_LEVELS, toCefrLevel, type CefrLevel } from "@/lib/api";
import { LEVEL_LABELS } from "@/lib/levels";

interface LevelSelectProps {
  value: CefrLevel;
  onChange: (level: CefrLevel) => void;
}

export default function LevelSelect({ value, onChange }: LevelSelectProps) {
  return (
    <label className="block">
      Level
      <select value={value} onChange={(e) => onChange(toCefrLevel(e.target.value) ?? value)} className={FIELD}>
        {CEFR_LEVELS.map((level) => (
          <option key={level} value={level}>{LEVEL_LABELS[level]}</option>
        ))}
      </select>
    </label>
  );
}
