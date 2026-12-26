interface AvatarProps {
  initials: string;
  /** A CSS colour. */
  color: string;
  /** Tailwind classes for the size of the circle and the text. */
  className?: string;
}

export default function Avatar({ initials, color, className = "size-10 text-sm" }: AvatarProps) {
  return (
    <span
      aria-hidden="true"
      style={{ backgroundColor: color }}
      className={`rounded-full flex items-center justify-center text-white font-bold shrink-0 ${className}`}
    >
      {initials}
    </span>
  );
}
