"use client";

import type { MatchingModule as MatchingData } from "@/lib/lesson/modules";
import { useMatching, type Card, type Side } from "./useMatching";

const SIDES: Record<Side, { alt: string; selected: string; idle: string }> = {
  left: {
    alt: "Left",
    selected: "border-blue-500 bg-blue-50 text-blue-700 shadow-sm",
    idle: "border-slate-200 hover:border-blue-300 hover:bg-blue-50/50",
  },
  right: {
    alt: "Right",
    selected: "border-purple-500 bg-purple-50 text-purple-700 shadow-sm",
    idle: "border-slate-200 hover:border-purple-300 hover:bg-purple-50/50",
  },
};

interface CardButtonProps {
  card: Card;
  side: Side;
  isMatched: boolean;
  isSelected: boolean;
  onClick: () => void;
}

function CardButton({ card, side, isMatched, isSelected, onClick }: CardButtonProps) {
  const style = SIDES[side];
  const colors = isMatched
    ? "border-green-500 bg-green-50 text-green-700"
    : isSelected
      ? style.selected
      : style.idle;

  return (
    <button
      type="button"
      aria-pressed={isSelected}
      onClick={onClick}
      disabled={isMatched}
      className={`w-full p-3 rounded-lg border transition-all min-h-[60px] flex items-center justify-center ${colors}`}
    >
      {card.image ? (
        <img src={card.image} alt={style.alt} className="max-h-16 max-w-full object-contain" />
      ) : (
        <span className="text-sm font-medium">{card.text}</span>
      )}
    </button>
  );
}

export default function MatchingModule({ content }: MatchingData) {
  const { cards, selected, matched, select } = useMatching(content.pairs);
  const total = content.pairs.length;

  return (
    <div className="space-y-4">
      {matched.size > 0 && (
        <p role="status" className="text-sm text-green-600 font-medium">
          {matched.size} / {total} matched
          {matched.size === total && " - Complete!"}
        </p>
      )}
      <div className="grid grid-cols-2 gap-3">
        {(["left", "right"] as const).map((side) => (
          <div key={side} className="space-y-2">
            {cards[side].map((card, position) => (
              <CardButton
                key={card.pair}
                card={card}
                side={side}
                isMatched={matched.has(card.pair)}
                isSelected={selected[side] === position}
                onClick={() => select(side, position)}
              />
            ))}
          </div>
        ))}
      </div>
    </div>
  );
}
