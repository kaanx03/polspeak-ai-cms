import { newId } from "@/lib/id";
import type { LessonModule, ModuleType } from "./modules";

export interface CatalogEntry {
  type: ModuleType;
  icon: string;
  label: string;
  color: string;
}

/** The module types in the order in which the editor offers them. */
export const CATALOG: CatalogEntry[] = [
  { type: "section", icon: "title", label: "Section Header", color: "bg-slate-100 hover:bg-slate-200 text-slate-700" },
  { type: "text", icon: "text_fields", label: "Text Content", color: "bg-slate-100 hover:bg-slate-200 text-slate-700" },
  { type: "fill_in_blank", icon: "edit_note", label: "Fill in the Blank", color: "bg-indigo-100 hover:bg-indigo-200 text-indigo-700" },
  { type: "pdf", icon: "picture_as_pdf", label: "PDF Document", color: "bg-red-100 hover:bg-red-200 text-red-700" },
  { type: "quiz", icon: "quiz", label: "Multiple Choice Quiz", color: "bg-purple-100 hover:bg-purple-200 text-purple-700" },
  { type: "true_false", icon: "check_circle", label: "True or False", color: "bg-emerald-100 hover:bg-emerald-200 text-emerald-700" },
  { type: "matching", icon: "swap_horiz", label: "Matching Exercise", color: "bg-teal-100 hover:bg-teal-200 text-teal-700" },
  { type: "audio", icon: "volume_up", label: "Audio", color: "bg-green-100 hover:bg-green-200 text-green-700" },
  { type: "image", icon: "image", label: "Image", color: "bg-blue-100 hover:bg-blue-200 text-blue-700" },
  { type: "image_choice", icon: "imagesmode", label: "Image Choice", color: "bg-sky-100 hover:bg-sky-200 text-sky-700" },
  { type: "inline_choice", icon: "list_alt", label: "Inline Choice", color: "bg-violet-100 hover:bg-violet-200 text-violet-700" },
  { type: "youtube", icon: "play_circle", label: "YouTube Video", color: "bg-red-100 hover:bg-red-200 text-red-700" },
  { type: "vocabulary", icon: "dictionary", label: "Vocabulary Cards", color: "bg-lime-100 hover:bg-lime-200 text-lime-700" },
  { type: "wordwall", icon: "extension", label: "Wordwall Activity", color: "bg-orange-100 hover:bg-orange-200 text-orange-700" },
  { type: "baamboozle", icon: "casino", label: "Baamboozle", color: "bg-pink-100 hover:bg-pink-200 text-pink-700" },
  { type: "quizlet", icon: "school", label: "Quizlet", color: "bg-indigo-100 hover:bg-indigo-200 text-indigo-700" },
  { type: "genially", icon: "auto_awesome", label: "Genially", color: "bg-cyan-100 hover:bg-cyan-200 text-cyan-700" },
  { type: "miro", icon: "dashboard", label: "Miro Board", color: "bg-amber-100 hover:bg-amber-200 text-amber-700" },
  { type: "link", icon: "web", label: "Link", color: "bg-teal-100 hover:bg-teal-200 text-teal-700" },
];

export const catalogEntry = (type: ModuleType): CatalogEntry =>
  CATALOG.find((entry) => entry.type === type) ?? CATALOG[0];

/** An empty module, with as many empty parts as a teacher needs to start typing. */
export function newModule(type: ModuleType): LessonModule {
  const id = newId();
  switch (type) {
    case "fill_in_blank":
      return { id, type, blanks: [] };
    case "inline_choice":
      return {
        id,
        type,
        title: "Read each sentence and choose the correct word",
        sentences: [{ id: newId(), text: "", blanks: [] }],
      };
    case "quiz":
      return {
        id,
        type,
        options: [
          { id: newId(), text: "", correct: true },
          { id: newId(), text: "", correct: false },
        ],
      };
    case "true_false":
      return {
        id,
        type,
        title: "True or false?",
        statements: [{ id: newId(), statement: "", is_true: true }],
      };
    case "matching":
      return {
        id,
        type,
        matching_type: "WORD_DEFINITION",
        pairs: [
          { id: newId(), left: "", right: "" },
          { id: newId(), left: "", right: "" },
        ],
      };
    case "vocabulary":
      return { id, type, title: "Listen and repeat", items: [{ id: newId(), word: "", definition: "" }] };
    case "image_choice":
      return {
        id,
        type,
        title: "Look at the pictures and choose the correct words",
        items: [{ id: newId(), options: ["", ""] }],
      };
    case "image":
      return { id, type, items: [{ id: newId(), orientation: "LANDSCAPE" }] };
    case "audio":
      return { id, type, play_mode: "CONTROLS", items: [{ id: newId() }] };
    case "link":
      return { id, type, height: 450 };
    default:
      return { id, type };
  }
}
