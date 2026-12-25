export function shuffle<T>(entries: T[]): T[] {
  return [...entries].sort(() => Math.random() - 0.5);
}

/** The correct answer and the other options in random order, without empty entries. */
export function shuffledChoices(correct: string, others: string[]): string[] {
  return shuffle([correct, ...others].filter(Boolean));
}

/** Colours of a dropdown once the answers are shown or a value is picked. */
export function choiceClass(
  showResults: boolean,
  selected: string,
  correct: string,
  idleClass: string,
): string {
  if (!selected) return idleClass;
  if (!showResults) return "border-blue-500 bg-blue-50 text-blue-700";
  return selected === correct
    ? "border-green-500 bg-green-50 text-green-700"
    : "border-red-500 bg-red-50 text-red-700";
}
