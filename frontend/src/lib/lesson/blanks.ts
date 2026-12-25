/** All reading of blanks from exercise text lives here. */

export type BlankSegment = { kind: "text"; text: string } | { kind: "blank"; number: number };

export type FillBlankSentence =
  /** "The cat 1. on the 2." with one row per non-empty line */
  | { style: "numbered"; lines: BlankSegment[][] }
  /** Older "The cat {} on the {}" form */
  | { style: "braces"; lead: string; blanks: { after: string }[] };

const NUMBERED_BLANK = /(\d+\.)/g;

/** Splits text at every "1.", "2.", ... marker, keeping the markers as blanks. */
export function splitNumberedBlanks(text: string): BlankSegment[] {
  return text.split(NUMBERED_BLANK).map((part) => {
    const marker = part.match(/^(\d+)\.$/);
    return marker
      ? { kind: "blank", number: Number(marker[1]) }
      : { kind: "text", text: part };
  });
}

export function parseFillBlankSentence(sentence: string): FillBlankSentence {
  if (/\d+\./.test(sentence)) {
    const lines = sentence.split("\n").filter((line) => line.trim() !== "");
    return { style: "numbered", lines: lines.map(splitNumberedBlanks) };
  }
  const [lead, ...rest] = sentence.split("{");
  return {
    style: "braces",
    lead,
    blanks: rest.map((part) => ({ after: part.split("}")[1] ?? "" })),
  };
}
