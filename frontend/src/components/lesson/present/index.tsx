import type { LessonModule, ModuleType } from "@/lib/lesson/modules";
import AudioModule from "./AudioModule";
import BaamboozleModule from "./BaamboozleModule";
import FillBlankModule from "./FillBlankModule";
import FrameEmbedModule from "./FrameEmbedModule";
import HtmlEmbedModule from "./HtmlEmbedModule";
import IframeModule from "./IframeModule";
import ImageChoiceModule from "./ImageChoiceModule";
import ImageModule from "./ImageModule";
import InlineChoiceModule from "./InlineChoiceModule";
import MatchingModule from "./MatchingModule";
import PdfModule from "./PdfModule";
import QuizModule from "./QuizModule";
import TextModule from "./TextModule";
import TrueFalseModule from "./TrueFalseModule";
import VocabularyModule from "./VocabularyModule";
import YouTubeModule from "./YouTubeModule";

export { LightboxProvider } from "./Lightbox";
export { default as SectionModule } from "./SectionModule";
export { SharedAudioProvider } from "./SharedAudio";

const TYPE_NAMES: Record<Exclude<ModuleType, "unknown">, string> = {
  fillblank: "Fill in the blanks",
  text: "Text",
  quiz: "Choose the answer",
  truefalse: "True or False",
  imagechoice: "Choose the word",
  inlinechoice: "Choose the correct word",
  image: "Image",
  pdf: "PDF Document",
  audio: "Audio",
  matching: "Match the pairs",
  wordwall: "Wordwall",
  baamboozle: "Baamboozle",
  quizlet: "Quizlet",
  genially: "Genially",
  miro: "Miro Board",
  iframe: "Link",
  youtube: "YouTube Video",
  vocabulary: "Vocabulary Cards",
  section: "Section Header",
};

export function moduleTypeName(data: LessonModule): string {
  return data.type === "unknown" ? data.content.storedType : TYPE_NAMES[data.type];
}

/** The body of any module except a section header. */
export function ModuleContent({ data }: { data: Exclude<LessonModule, { type: "section" }> }) {
  switch (data.type) {
    case "text":
      return <TextModule {...data} />;
    case "fillblank":
      return <FillBlankModule {...data} />;
    case "quiz":
      return <QuizModule {...data} />;
    case "truefalse":
      return <TrueFalseModule {...data} />;
    case "imagechoice":
      return <ImageChoiceModule {...data} />;
    case "inlinechoice":
      return <InlineChoiceModule {...data} />;
    case "matching":
      return <MatchingModule {...data} />;
    case "vocabulary":
      return <VocabularyModule {...data} />;
    case "audio":
      return <AudioModule {...data} />;
    case "image":
      return <ImageModule {...data} />;
    case "pdf":
      return <PdfModule {...data} />;
    case "youtube":
      return <YouTubeModule {...data} />;
    case "iframe":
      return <IframeModule {...data} />;
    case "wordwall":
    case "quizlet":
      return <HtmlEmbedModule {...data} />;
    case "genially":
    case "miro":
      return <FrameEmbedModule {...data} />;
    case "baamboozle":
      return <BaamboozleModule {...data} />;
    case "unknown":
      return null;
  }
}
