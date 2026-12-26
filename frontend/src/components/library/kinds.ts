import type { LibraryFile } from "@/lib/api";

export const KINDS: Record<LibraryFile["type"], { label: string; icon: string }> = {
  PDF: { label: "PDF", icon: "picture_as_pdf" },
  IMAGE: { label: "Images", icon: "image" },
  AUDIO: { label: "Audio", icon: "headphones" },
  VIDEO: { label: "Video", icon: "movie" },
  DOCUMENT: { label: "Documents", icon: "description" },
};
