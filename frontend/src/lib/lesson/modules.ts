import type { components } from "@/lib/api/generated/content";

type Schemas = components["schemas"];

/** One block of a lesson, exactly as content-service stores it. */
export type LessonModule = Schemas["Module"];
export type ModuleType = LessonModule["type"];
export type ModuleOf<Type extends ModuleType> = Extract<LessonModule, { type: Type }>;

export type TextBlank = Schemas["TextBlank"];
export type ChoiceBlank = Schemas["ChoiceBlank"];
export type InlineChoiceSentence = Schemas["InlineChoiceSentence"];
export type QuizOption = Schemas["QuizOption"];
export type TrueFalseStatement = Schemas["TrueFalseStatement"];
export type MatchingPair = Schemas["MatchingPair"];
export type VocabularyItem = Schemas["VocabularyItem"];
export type ImageChoiceItem = Schemas["ImageChoiceItem"];
export type ImageItem = Schemas["ImageItem"];
export type AudioItem = Schemas["AudioItem"];

/** Types whose content is the address of a page on one particular site. */
export type EmbedType = "wordwall" | "miro" | "quizlet" | "genially" | "baamboozle";

export const isEmbed = (data: LessonModule): data is ModuleOf<EmbedType> =>
  ["wordwall", "miro", "quizlet", "genially", "baamboozle"].includes(data.type);
