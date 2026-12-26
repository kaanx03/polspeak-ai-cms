/** Renders **bold**, *italic* and __underline__. */
export function InlineText({ text }: { text: string }) {
  return text.split(/(\*\*.*?\*\*|\*[^*]+\*|__.*?__)/g).map((part, i) => {
    if (part.startsWith("**") && part.endsWith("**")) {
      return <strong key={i}>{part.slice(2, -2)}</strong>;
    }
    if (part.startsWith("__") && part.endsWith("__")) {
      return <u key={i}>{part.slice(2, -2)}</u>;
    }
    if (part.startsWith("*") && part.endsWith("*") && part.length > 2) {
      return <em key={i}>{part.slice(1, -1)}</em>;
    }
    return <span key={i}>{part}</span>;
  });
}

/** Inline formatting plus #, ## and ### headings, one block per line. */
export function BlockText({ text }: { text: string }) {
  if (!text) return null;
  return text.split("\n").map((line, i) => {
    if (line.startsWith("### ")) {
      return <h3 key={i} className="text-xl font-bold text-slate-800 mt-4 mb-1"><InlineText text={line.slice(4)} /></h3>;
    }
    if (line.startsWith("## ")) {
      return <h2 key={i} className="text-2xl font-bold text-slate-800 mt-5 mb-2"><InlineText text={line.slice(3)} /></h2>;
    }
    if (line.startsWith("# ")) {
      return <h1 key={i} className="text-3xl font-bold text-slate-800 mt-6 mb-3"><InlineText text={line.slice(2)} /></h1>;
    }
    if (line === "") return <br key={i} />;
    return <p key={i} className="text-lg text-slate-700 leading-relaxed"><InlineText text={line} /></p>;
  });
}
