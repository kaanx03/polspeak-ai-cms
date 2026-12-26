"use client";

import type { LessonModule } from "@/lib/lesson/modules";
import AddressEditor from "./AddressEditor";
import AudioEditor from "./AudioEditor";
import FillInBlankEditor from "./FillInBlankEditor";
import ImageChoiceEditor from "./ImageChoiceEditor";
import ImageEditor from "./ImageEditor";
import InlineChoiceEditor from "./InlineChoiceEditor";
import MatchingEditor from "./MatchingEditor";
import QuizEditor from "./QuizEditor";
import SectionEditor from "./SectionEditor";
import TextEditor from "./TextEditor";
import TrueFalseEditor from "./TrueFalseEditor";
import VocabularyEditor from "./VocabularyEditor";

interface ModuleEditorProps {
  data: LessonModule;
  onChange: (data: LessonModule) => void;
}

/** The form for one module, chosen by its type. */
export default function ModuleEditor({ data, onChange }: ModuleEditorProps) {
  switch (data.type) {
    case "section":
      return <SectionEditor data={data} onChange={onChange} />;
    case "text":
      return <TextEditor data={data} onChange={onChange} />;
    case "fill_in_blank":
      return <FillInBlankEditor data={data} onChange={onChange} />;
    case "inline_choice":
      return <InlineChoiceEditor data={data} onChange={onChange} />;
    case "quiz":
      return <QuizEditor data={data} onChange={onChange} />;
    case "true_false":
      return <TrueFalseEditor data={data} onChange={onChange} />;
    case "matching":
      return <MatchingEditor data={data} onChange={onChange} />;
    case "vocabulary":
      return <VocabularyEditor data={data} onChange={onChange} />;
    case "image_choice":
      return <ImageChoiceEditor data={data} onChange={onChange} />;
    case "image":
      return <ImageEditor data={data} onChange={onChange} />;
    case "audio":
      return <AudioEditor data={data} onChange={onChange} />;
    default:
      return <AddressEditor data={data} onChange={onChange} />;
  }
}
