"use client";

import { useState, useEffect, useRef } from "react";
import Link from "next/link";
import { useParams, useRouter } from "next/navigation";
import {
  LightboxProvider,
  ModuleContent,
  moduleTypeName,
  SectionModule,
  SharedAudioProvider,
} from "@/components/lesson/present";
import { fetchLessonContentById, getCurrentUser, isStudent } from "@/lib/api";
import { runAsync } from "@/lib/async";
import type { LessonModule } from "@/lib/lesson/modules";

interface Section {
  title: string;
  moduleIndex: number;
}

function toSections(modules: LessonModule[]): Section[] {
  return modules.flatMap((data, moduleIndex) =>
    data.type === "section" ? [{ title: data.title || "Section", moduleIndex }] : [],
  );
}

interface SectionSidebarProps {
  lessonTitle: string;
  sections: Section[];
  activeModuleIndex: number;
  onSelect: (moduleIndex: number) => void;
  onFinish: () => void;
}

/** Sidebar of a lesson with sections */
function SectionSidebar({ lessonTitle, sections, activeModuleIndex, onSelect, onFinish }: SectionSidebarProps) {
  const activeSectionIndex = sections.findLastIndex((section) => section.moduleIndex <= activeModuleIndex);

  return (
    <div className="hidden md:flex flex-col w-56 bg-white border-r border-slate-200">
      {/* Logo + Lesson Title */}
      <div className="px-5 pt-5 pb-3 border-b border-slate-100 flex flex-col items-center text-center">
        <span className="text-lg font-bold mb-3 flex items-center gap-1.5 tracking-tight">
          <span aria-hidden="true" className="material-symbols-outlined text-blue-600 text-[22px]">auto_stories</span>
          <span className="text-slate-800">Pol</span><span className="text-blue-600">Speak</span>
        </span>
        <p className="text-base font-bold text-slate-800 leading-snug">{lessonTitle}</p>
      </div>

      {/* Section List */}
      <div className="flex-1 overflow-y-auto py-2">
        {sections.map((section, i) => {
          const isActive = i === activeSectionIndex;
          return (
            <button
              key={section.moduleIndex}
              type="button"
              aria-current={isActive ? "true" : undefined}
              onClick={() => onSelect(section.moduleIndex)}
              className={`relative w-full text-left px-5 py-3 flex items-center gap-3 transition-all ${
                isActive ? "bg-blue-50" : "hover:bg-slate-50"
              }`}
            >
              <span className={`flex-shrink-0 size-2.5 rounded-full ${isActive ? "bg-blue-600" : "bg-slate-300"}`} />
              <span className={`flex-1 text-sm line-clamp-2 ${isActive ? "font-bold text-blue-600" : "font-normal text-slate-500"}`}>
                {section.title}
              </span>
              {isActive && (
                <>
                  <span aria-hidden="true" className="material-symbols-outlined text-blue-400 text-[18px] flex-shrink-0">
                    motion_photos_on
                  </span>
                  <div className="absolute right-0 top-1 bottom-1 w-1 bg-blue-600 rounded-l-full" />
                </>
              )}
            </button>
          );
        })}
      </div>

      <div className="px-5 py-4 border-t border-slate-100 flex flex-col items-center gap-2">
        <button
          type="button"
          onClick={onFinish}
          className="w-full inline-flex items-center justify-center gap-2 h-10 rounded-xl bg-slate-100 hover:bg-slate-200 text-slate-600 hover:text-slate-800 text-sm font-semibold transition-colors"
        >
          <span aria-hidden="true" className="material-symbols-outlined text-[18px]">logout</span>
          Finish lesson
        </button>
      </div>
    </div>
  );
}

interface DotSidebarProps {
  backHref: string;
  modules: LessonModule[];
  activeModuleIndex: number;
  onSelect: (moduleIndex: number) => void;
}

/** Narrow sidebar of a lesson without sections: one dot per module */
function DotSidebar({ backHref, modules, activeModuleIndex, onSelect }: DotSidebarProps) {
  return (
    <div className="hidden md:flex flex-col w-14 bg-slate-50 border-r border-slate-200 py-4">
      <Link
        href={backHref}
        aria-label="Back to lessons"
        className="mx-auto mb-6 size-9 flex items-center justify-center rounded-full text-slate-500 hover:bg-slate-200 hover:text-slate-700 transition-colors"
      >
        <span aria-hidden="true" className="material-symbols-outlined text-[20px]">arrow_back</span>
      </Link>

      <div className="flex-1 flex flex-col items-center justify-center gap-3">
        {modules.map((data, index) => (
          <button
            key={data.id}
            type="button"
            aria-label={`${index + 1}. ${moduleTypeName(data)}`}
            aria-current={index === activeModuleIndex ? "step" : undefined}
            onClick={() => onSelect(index)}
            className={`group relative size-2.5 rounded-full transition-all ${
              index === activeModuleIndex
                ? "bg-blue-600 scale-150"
                : index < activeModuleIndex
                ? "bg-blue-400"
                : "bg-slate-300 hover:bg-slate-400"
            }`}
          >
            <span className="absolute left-8 top-1/2 -translate-y-1/2 px-2 py-1 bg-slate-800 text-white text-xs rounded whitespace-nowrap opacity-0 group-hover:opacity-100 group-focus-visible:opacity-100 transition-opacity pointer-events-none z-10">
              {moduleTypeName(data)}
            </span>
          </button>
        ))}
      </div>

      <div className="mx-auto text-center">
        <span className="text-xs font-semibold text-blue-600">{activeModuleIndex + 1}</span>
        <span className="text-xs text-slate-400">/{modules.length}</span>
      </div>
    </div>
  );
}

interface MobileTopBarProps {
  backHref: string;
  lessonTitle: string;
  position: number;
  total: number;
}

function MobileTopBar({ backHref, lessonTitle, position, total }: MobileTopBarProps) {
  return (
    <div className="md:hidden flex-shrink-0 bg-white border-b border-slate-200 px-4 py-3">
      <div className="flex items-center justify-between">
        <Link href={backHref} className="inline-flex items-center gap-1 text-sm font-medium text-blue-600">
          <span aria-hidden="true" className="material-symbols-outlined text-[18px]">arrow_back</span>
          Back
        </Link>
        <span className="text-slate-800 font-medium text-sm truncate max-w-[200px]">{lessonTitle}</span>
        <span className="text-slate-500 text-sm font-medium">
          {position}/{total}
        </span>
      </div>
      <div className="mt-2 h-1 bg-slate-200 rounded-full overflow-hidden">
        <div
          className="h-full bg-blue-600 transition-all duration-300"
          style={{ width: `${(position / total) * 100}%` }}
        />
      </div>
    </div>
  );
}

/** A section divider, or a numbered module with its content */
function ModuleBlock({ data, number }: { data: LessonModule; number: number }) {
  if (data.type === "section") return <SectionModule data={data} />;
  return (
    <>
      <div className="flex items-center gap-2 mb-6">
        <span className="flex items-center justify-center size-7 bg-blue-100 text-blue-600 rounded-full font-semibold text-sm">
          {number}
        </span>
        <span className="text-slate-700 font-semibold">{moduleTypeName(data)}</span>
      </div>
      <div>
        <ModuleContent data={data} />
      </div>
    </>
  );
}

/** Index of the module whose top is nearest to a point 30% down the scroll area */
function mostVisibleIndex(container: HTMLElement, elements: (HTMLElement | null)[]): number {
  const focusLine = container.getBoundingClientRect().top + container.clientHeight * 0.3;
  let best = 0;
  let bestDistance = Infinity;
  elements.forEach((element, index) => {
    if (!element) return;
    const distance = Math.abs(element.getBoundingClientRect().top - focusLine);
    if (distance < bestDistance) {
      best = index;
      bestDistance = distance;
    }
  });
  return best;
}

export default function PresentationPage() {
  const params = useParams<{ level: string; id: string }>();
  const router = useRouter();
  const [lessonTitle, setLessonTitle] = useState("Loading...");
  const [modules, setModules] = useState<LessonModule[]>([]);
  const [notFound, setNotFound] = useState(false);
  const [activeModuleIndex, setActiveModuleIndex] = useState(0);
  const [isStudentViewer, setIsStudentViewer] = useState(false);
  const contentRef = useRef<HTMLDivElement>(null);
  const moduleRefs = useRef<(HTMLDivElement | null)[]>([]);

  useEffect(() => {
    runAsync(async () => {
      const lesson = await fetchLessonContentById(params.id);
      if (lesson) {
        setLessonTitle(lesson.title || "Untitled Lesson");
        setModules(lesson.modules);
      } else {
        setNotFound(true);
        setLessonTitle("Lesson not found");
      }
    });
  }, [params.level, params.id]);

  useEffect(() => {
    getCurrentUser().then((user) => setIsStudentViewer(isStudent(user)));
  }, []);

  useEffect(() => {
    const container = contentRef.current;
    if (!container) return;
    const handleScroll = () => setActiveModuleIndex(mostVisibleIndex(container, moduleRefs.current));
    container.addEventListener("scroll", handleScroll);
    return () => container.removeEventListener("scroll", handleScroll);
  }, [modules]);

  const scrollToModule = (index: number) => {
    const element = moduleRefs.current[index];
    const container = contentRef.current;
    if (!element || !container) return;
    const offset = element.getBoundingClientRect().top - container.getBoundingClientRect().top;
    container.scrollTo({ top: Math.max(0, container.scrollTop + offset), behavior: "smooth" });
  };

  const sections = toSections(modules);
  // Students go back to their portal, teachers to the lesson list
  const exitHref = isStudentViewer ? "/student" : `/lessons/${params.level}`;

  return (
    <LightboxProvider>
      <SharedAudioProvider>
        <div className="flex h-screen w-full bg-white">
          {sections.length > 0 ? (
            <SectionSidebar
              lessonTitle={lessonTitle}
              sections={sections}
              activeModuleIndex={activeModuleIndex}
              onSelect={scrollToModule}
              onFinish={() => router.push(exitHref)}
            />
          ) : (
            <DotSidebar
              backHref={exitHref}
              modules={modules}
              activeModuleIndex={activeModuleIndex}
              onSelect={scrollToModule}
            />
          )}

          <div className="flex-1 flex flex-col overflow-hidden">
            <MobileTopBar
              backHref={exitHref}
              lessonTitle={lessonTitle}
              position={activeModuleIndex + 1}
              total={modules.length}
            />
            <div ref={contentRef} className="flex-1 overflow-y-auto bg-white">
              <div className="max-w-3xl mx-auto px-4 sm:px-6 lg:px-8 py-8 lg:py-12">
                {notFound && (
                  <div className="py-16 text-center">
                    <h1 className="text-xl font-bold text-slate-900">Lesson not found</h1>
                    <p className="mt-2 text-slate-600">It does not exist, or it is not shared with you.</p>
                    <Link href={exitHref} className="mt-6 inline-block font-medium text-indigo-600 hover:underline">
                      Go back
                    </Link>
                  </div>
                )}
                <div className="space-y-10">
                  {modules.map((data, index) => (
                    <div key={data.id} ref={(element) => { moduleRefs.current[index] = element; }}>
                      <ModuleBlock
                        data={data}
                        number={modules.slice(0, index).filter((m) => m.type !== "section").length + 1}
                      />
                    </div>
                  ))}
                </div>
              </div>
            </div>
          </div>
        </div>
      </SharedAudioProvider>
    </LightboxProvider>
  );
}
