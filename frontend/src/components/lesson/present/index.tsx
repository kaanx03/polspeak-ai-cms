import type { LessonModule, ModuleType } from "@/lib/lesson/modules";
import AudioModule from "./AudioModule";
import EmbedModule from "./EmbedModule";
import FillBlankModule from "./FillBlankModule";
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

const TYPE_NAMES: Record<ModuleType, string> = {
  fill_in_blank: "Fill in the blanks",
  text: "Text",
  quiz: "Choose the answer",
  true_false: "True or False",
  image_choice: "Choose the word",
  inline_choice: "Choose the correct word",
  image: "Image",
  pdf: "PDF Document",
  audio: "Audio",
  matching: "Match the pairs",
  wordwall: "Wordwall",
  baamboozle: "Baamboozle",
  quizlet: "Quizlet",
  genially: "Genially",
  miro: "Miro Board",
  link: "Link",
  youtube: "YouTube Video",
  vocabulary: "Vocabulary Cards",
  section: "Section Header",
};

export function moduleTypeName(data: LessonModule): string {
  return TYPE_NAMES[data.type];
}

/** The body of any module except a section header. */
export function ModuleContent({ data }: { data: Exclude<LessonModule, { type: "section" }> }) {
  switch (data.type) {
    case "text":
      return <TextModule data={data} />;
    case "fill_in_blank":
      return <FillBlankModule data={data} />;
    case "quiz":
      return <QuizModule data={data} />;
    case "true_false":
      return <TrueFalseModule data={data} />;
    case "image_choice":
      return <ImageChoiceModule data={data} />;
    case "inline_choice":
      return <InlineChoiceModule data={data} />;
    case "matching":
      return <MatchingModule data={data} />;
    case "vocabulary":
      return <VocabularyModule data={data} />;
    case "audio":
      return <AudioModule data={data} />;
    case "image":
      return <ImageModule data={data} />;
    case "pdf":
      return <PdfModule data={data} />;
    case "youtube":
      return <YouTubeModule data={data} />;
    case "link":
    case "wordwall":
    case "quizlet":
    case "genially":
    case "miro":
    case "baamboozle":
      return <EmbedModule data={data} />;
  }
}
