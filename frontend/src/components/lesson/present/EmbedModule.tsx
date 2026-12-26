import { frameAddress } from "@/lib/lesson/addresses";
import type { EmbedType, ModuleOf } from "@/lib/lesson/modules";

/** Enough for exercises to work; the page cannot take over the browser tab. */
const SANDBOX = "allow-scripts allow-same-origin allow-forms allow-popups allow-presentation";
const DEFAULT_LINK_HEIGHT = 450;

interface FrameProps {
  url: string;
  title: string;
  height?: number;
}

function Frame({ url, title, height }: FrameProps) {
  return (
    <div className={height ? "w-full" : "w-full h-[400px] lg:h-[500px]"} style={{ height }}>
      <iframe
        src={frameAddress(url)}
        title={title}
        sandbox={SANDBOX}
        loading="lazy"
        referrerPolicy="strict-origin-when-cross-origin"
        className="w-full h-full rounded-lg border-0"
        allow="encrypted-media; fullscreen"
      />
    </div>
  );
}

const TITLES: Record<Exclude<EmbedType, "baamboozle">, string> = {
  wordwall: "Wordwall activity",
  quizlet: "Quizlet set",
  miro: "Miro board",
  genially: "Genially activity",
};

export default function EmbedModule({ data }: { data: ModuleOf<EmbedType | "link"> }) {
  if (!data.url) return null;
  if (data.type === "link") {
    return <Frame url={data.url} title="Embedded page" height={data.height ?? DEFAULT_LINK_HEIGHT} />;
  }
  // Baamboozle does not allow its games inside other pages
  if (data.type === "baamboozle") {
    return (
      <div className="py-4">
        <a
          href={data.url}
          target="_blank"
          rel="noopener noreferrer"
          className="inline-flex items-center gap-2 px-5 py-2.5 bg-pink-500 hover:bg-pink-600 text-white rounded-lg font-medium transition-colors"
        >
          <span aria-hidden="true" className="material-symbols-outlined text-[20px]">open_in_new</span>
          Open Baamboozle Activity
        </a>
      </div>
    );
  }
  return <Frame url={data.url} title={TITLES[data.type]} />;
}
