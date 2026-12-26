/** All reading and changing of placeholders such as {{1}} in exercise text lives here. */

export type BlankSegment = { kind: "text"; text: string } | { kind: "blank"; number: number };

const PLACEHOLDER = /(\{\{\d+\}\})/;

/** Splits "The cat {{1}} on the {{2}}" into its text and its blanks. */
export function splitBlanks(text: string): BlankSegment[] {
  return text
    .split(PLACEHOLDER)
    .filter((part) => part !== "")
    .map((part) => {
      const number = part.match(/^\{\{(\d+)\}\}$/)?.[1];
      return number ? { kind: "blank", number: Number(number) } : { kind: "text", text: part };
    });
}

export interface TextWithBlanks<Blank> {
  text: string;
  blanks: Blank[];
}

/**
 * Brings text and blanks back in step after the text was edited: blanks are numbered in reading
 * order, a blank whose placeholder was deleted disappears, and a new or repeated placeholder gets
 * a new blank.
 */
export function alignBlanks<Blank>(
  text: string,
  blanks: Blank[],
  newBlank: () => Blank,
): TextWithBlanks<Blank> {
  const used = new Set<number>();
  const aligned: Blank[] = [];
  const parts = splitBlanks(text).map((segment) => {
    if (segment.kind === "text") return segment.text;
    const index = segment.number - 1;
    const known = index in blanks && !used.has(index);
    if (known) used.add(index);
    aligned.push(known ? blanks[index] : newBlank());
    return `{{${aligned.length}}}`;
  });
  return { text: parts.join(""), blanks: aligned };
}
