/** Lesson modules as the editor stores them, and their conversion from API data. */

export interface QuizOption {
  text: string;
  isCorrect: boolean;
}

export interface MatchingPair {
  left: string;
  right: string;
  leftImage: string;
  rightImage: string;
}

export interface AudioItem {
  id: string;
  audioUrl: string;
  title: string;
}

export interface ImageItem {
  id: string;
  imageUrl: string;
  caption: string;
  orientation: "landscape" | "portrait";
}

export interface TrueFalseStatement {
  id: string;
  statement: string;
  isTrue: boolean;
}

export interface ImageChoiceItem {
  id: string;
  imageUrl: string;
  correctOption: string;
  options: string[];
}

export interface InlineChoiceBlank {
  correctAnswer: string;
  options: string[];
}

export interface InlineChoiceSentence {
  id: string;
  text: string;
  blanks: InlineChoiceBlank[];
}

export interface VocabularyItem {
  id: string;
  word: string;
  definition: string;
  imageUrl: string;
  audioUrl: string;
}

interface BaseModule<Type extends string, Content> {
  id: string;
  type: Type;
  content: Content;
}

export type SectionModule = BaseModule<"section", { title: string }>;
export type TextModule = BaseModule<"text", { text: string; textBgColor: string }>;
export type FillBlankModule = BaseModule<"fillblank", { sentence: string; answers: string[] }>;
export type QuizModule = BaseModule<
  "quiz",
  { question: string; questionImageUrl: string; questionAudioUrl: string; options: QuizOption[] }
>;
export type TrueFalseModule = BaseModule<
  "truefalse",
  { trueFalseTitle: string; trueFalseStatements: TrueFalseStatement[] }
>;
export type ImageChoiceModule = BaseModule<
  "imagechoice",
  { imageChoiceTitle: string; imageChoiceItems: ImageChoiceItem[] }
>;
export type InlineChoiceModule = BaseModule<
  "inlinechoice",
  { inlineChoiceTitle: string; inlineChoiceSentences: InlineChoiceSentence[] }
>;
export type MatchingModule = BaseModule<"matching", { pairs: MatchingPair[] }>;
export type VocabularyModule = BaseModule<
  "vocabulary",
  { vocabularyTitle: string; vocabularyItems: VocabularyItem[] }
>;
export type AudioModule = BaseModule<
  "audio",
  { audioItems: AudioItem[]; audioPlayMode: "controls" | "click" }
>;
export type ImageModule = BaseModule<"image", { imageItems: ImageItem[] }>;
export type PdfModule = BaseModule<"pdf", { pdfUrl: string }>;
export type YouTubeModule = BaseModule<"youtube", { youtubeUrl: string; youtubeTitle: string }>;
export type IframeModule = BaseModule<"iframe", { iframeCode: string; iframeHeight: number }>;
export type WordwallModule = BaseModule<"wordwall", { wordwallIframe: string }>;
export type MiroModule = BaseModule<"miro", { miroUrl: string }>;
export type QuizletModule = BaseModule<"quizlet", { quizletIframe: string }>;
export type GeniallyModule = BaseModule<"genially", { geniallyUrl: string }>;
export type BaamboozleModule = BaseModule<"baamboozle", { baamboozleUrl: string }>;
/** A stored type this version does not know: it keeps its place but shows no content. */
export type UnknownModule = BaseModule<"unknown", { storedType: string }>;

export type LessonModule =
  | SectionModule
  | TextModule
  | FillBlankModule
  | QuizModule
  | TrueFalseModule
  | ImageChoiceModule
  | InlineChoiceModule
  | MatchingModule
  | VocabularyModule
  | AudioModule
  | ImageModule
  | PdfModule
  | YouTubeModule
  | IframeModule
  | WordwallModule
  | MiroModule
  | QuizletModule
  | GeniallyModule
  | BaamboozleModule
  | UnknownModule;

export type ModuleType = LessonModule["type"];

type Fields = Partial<Record<string, unknown>>;

function isFields(value: unknown): value is Fields {
  return typeof value === "object" && value !== null && !Array.isArray(value);
}

function toFields(value: unknown): Fields {
  return isFields(value) ? value : {};
}

function text(value: unknown): string {
  if (typeof value === "string") return value;
  return typeof value === "number" ? String(value) : "";
}

function list<T>(value: unknown, convert: (entry: unknown, index: number) => T): T[] {
  return Array.isArray(value) ? value.map(convert) : [];
}

/** Converts a list of objects, giving entries without an id their position as one. */
function items<T>(value: unknown, convert: (fields: Fields) => T): (T & { id: string })[] {
  return list(value, (entry, index) => {
    const fields = toFields(entry);
    return { ...convert(fields), id: text(fields.id) || String(index) };
  });
}

function toQuizOption(value: unknown): QuizOption {
  // Early lessons stored options as plain strings
  if (typeof value === "string") return { text: value, isCorrect: false };
  const option = toFields(value);
  return { text: text(option.text), isCorrect: Boolean(option.isCorrect) };
}

function toMatchingPair(value: unknown): MatchingPair {
  const pair = toFields(value);
  return {
    left: text(pair.left),
    right: text(pair.right),
    leftImage: text(pair.leftImage),
    rightImage: text(pair.rightImage),
  };
}

function toInlineChoiceBlank(value: unknown): InlineChoiceBlank {
  const blank = toFields(value);
  return { correctAnswer: text(blank.correctAnswer), options: list(blank.options, text) };
}

function toModule(id: string, type: string, c: Fields): LessonModule {
  switch (type) {
    case "section":
      return { id, type, content: { title: text(c.title) } };
    case "text":
      return { id, type, content: { text: text(c.text), textBgColor: text(c.textBgColor) } };
    case "fillblank":
      return { id, type, content: { sentence: text(c.sentence), answers: list(c.answers, text) } };
    case "quiz":
      return {
        id,
        type,
        content: {
          question: text(c.question),
          questionImageUrl: text(c.questionImageUrl),
          questionAudioUrl: text(c.questionAudioUrl),
          options: list(c.options, toQuizOption),
        },
      };
    case "truefalse":
      return {
        id,
        type,
        content: {
          trueFalseTitle: text(c.trueFalseTitle),
          trueFalseStatements: items(c.trueFalseStatements, (s) => ({
            statement: text(s.statement),
            isTrue: s.isTrue === true,
          })),
        },
      };
    case "imagechoice":
      return {
        id,
        type,
        content: {
          imageChoiceTitle: text(c.imageChoiceTitle),
          imageChoiceItems: items(c.imageChoiceItems, (item) => ({
            imageUrl: text(item.imageUrl),
            correctOption: text(item.correctOption),
            options: list(item.options, text),
          })),
        },
      };
    case "inlinechoice":
      return {
        id,
        type,
        content: {
          inlineChoiceTitle: text(c.inlineChoiceTitle),
          inlineChoiceSentences: items(c.inlineChoiceSentences, (sentence) => ({
            text: text(sentence.text),
            blanks: list(sentence.blanks, toInlineChoiceBlank),
          })),
        },
      };
    case "matching":
      return { id, type, content: { pairs: list(c.pairs, toMatchingPair) } };
    case "vocabulary":
      return {
        id,
        type,
        content: {
          vocabularyTitle: text(c.vocabularyTitle),
          vocabularyItems: items(c.vocabularyItems, (item) => ({
            word: text(item.word),
            definition: text(item.definition),
            imageUrl: text(item.imageUrl),
            audioUrl: text(item.audioUrl),
          })),
        },
      };
    case "audio":
      return {
        id,
        type,
        content: {
          audioItems: items(c.audioItems, (item) => ({
            audioUrl: text(item.audioUrl),
            title: text(item.title),
          })),
          audioPlayMode: c.audioPlayMode === "click" ? "click" : "controls",
        },
      };
    case "image":
      return {
        id,
        type,
        content: {
          imageItems: items(c.imageItems, (item) => ({
            imageUrl: text(item.imageUrl),
            caption: text(item.caption),
            orientation: item.orientation === "portrait" ? "portrait" : "landscape",
          })),
        },
      };
    case "pdf":
      return { id, type, content: { pdfUrl: text(c.pdfUrl) } };
    case "youtube":
      return {
        id,
        type,
        content: { youtubeUrl: text(c.youtubeUrl), youtubeTitle: text(c.youtubeTitle) },
      };
    case "iframe":
      return {
        id,
        type,
        content: { iframeCode: text(c.iframeCode), iframeHeight: Number(c.iframeHeight) || 450 },
      };
    case "wordwall":
      return { id, type, content: { wordwallIframe: text(c.wordwallIframe) } };
    case "miro":
      return { id, type, content: { miroUrl: text(c.miroUrl) } };
    case "quizlet":
      return { id, type, content: { quizletIframe: text(c.quizletIframe) } };
    case "genially":
      return { id, type, content: { geniallyUrl: text(c.geniallyUrl) } };
    case "baamboozle":
      return { id, type, content: { baamboozleUrl: text(c.baamboozleUrl) } };
    default:
      return { id, type: "unknown", content: { storedType: type } };
  }
}

/** Accepts whatever the API returned; entries that are not objects are dropped. */
export function toLessonModules(data: unknown): LessonModule[] {
  if (!Array.isArray(data)) return [];
  return data.filter(isFields).map((entry, index) =>
    toModule(text(entry.id) || `module-${index}`, text(entry.type), toFields(entry.content)),
  );
}
