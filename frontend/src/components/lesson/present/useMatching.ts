"use client";

import { useState } from "react";
import type { MatchingPair } from "@/lib/lesson/modules";
import { shuffle } from "./choices";

export type Side = "left" | "right";

export interface Card {
  /** Index of the pair this card belongs to */
  pair: number;
  text: string;
  image: string;
}

type Selection = Record<Side, number | null>;

const NOTHING_SELECTED: Selection = { left: null, right: null };
const MISMATCH_DELAY_MS = 800;

/** Game state of one matching exercise. Selections are positions in the shuffled columns. */
export function useMatching(pairs: MatchingPair[]) {
  const [cards] = useState(() => ({
    left: shuffle(pairs.map((p, pair): Card => ({ pair, text: p.left ?? "", image: "" }))),
    right: shuffle(pairs.map((p, pair): Card => ({ pair, text: p.right ?? "", image: p.right_image_url ?? "" }))),
  }));
  const [selected, setSelected] = useState<Selection>(NOTHING_SELECTED);
  const [matched, setMatched] = useState<ReadonlySet<number>>(() => new Set());

  const select = (side: Side, position: number) => {
    if (matched.has(cards[side][position].pair)) return;

    if (selected[side] === position) {
      setSelected({ ...selected, [side]: null });
      return;
    }

    const next: Selection = { ...selected, [side]: position };
    if (next.left === null || next.right === null) {
      setSelected(next);
    } else if (cards.left[next.left].pair === cards.right[next.right].pair) {
      const pair = cards.left[next.left].pair;
      setMatched((previous) => new Set(previous).add(pair));
      setSelected(NOTHING_SELECTED);
    } else {
      // Show the wrong choice for a moment
      setSelected(next);
      setTimeout(() => setSelected(NOTHING_SELECTED), MISMATCH_DELAY_MS);
    }
  };

  return { cards, selected, matched, select };
}
