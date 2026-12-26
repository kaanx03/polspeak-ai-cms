/** Fisher-Yates: every order is equally likely. */
export function shuffle<T>(entries: T[]): T[] {
  const shuffled = [...entries];
  for (let i = shuffled.length - 1; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1));
    [shuffled[i], shuffled[j]] = [shuffled[j], shuffled[i]];
  }
  return shuffled;
}

/** The options in random order, without empty entries. */
export function shuffledChoices(options: string[]): string[] {
  return shuffle(options.filter(Boolean));
}

/** Colours of a dropdown once the answers are shown or a value is picked. */
export function choiceClass(
  showResults: boolean,
  selected: string,
  correct: string | undefined,
  idleClass: string,
): string {
  if (!selected) return idleClass;
  if (!showResults) return "border-blue-500 bg-blue-50 text-blue-700";
  return selected === correct
    ? "border-green-500 bg-green-50 text-green-700"
    : "border-red-500 bg-red-50 text-red-700";
}
