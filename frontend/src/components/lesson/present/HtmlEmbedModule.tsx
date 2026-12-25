import type { QuizletModule, WordwallModule } from "@/lib/lesson/modules";

const fillWidthAndHeight = (html: string) =>
  html.replace(/width="[^"]*"/g, 'width="100%"').replace(/height="[^"]*"/g, 'height="100%"');

function embedOf(data: WordwallModule | QuizletModule) {
  if (data.type === "quizlet") {
    return {
      html: fillWidthAndHeight(data.content.quizletIframe),
      className: "w-full h-full [&_iframe]:w-full [&_iframe]:h-full [&_iframe]:rounded-lg",
    };
  }
  return {
    html: fillWidthAndHeight(data.content.wordwallIframe).replace(
      /style="[^"]*"/g,
      'style="width:100%;height:100%"',
    ),
    className: "w-full h-full",
  };
}

/** Wordwall and Quizlet are stored as the embed code the service hands out. */
export default function HtmlEmbedModule(data: WordwallModule | QuizletModule) {
  const { html, className } = embedOf(data);
  if (!html) return null;
  return (
    <div className="w-full h-[400px] lg:h-[500px]">
      <div className={className} dangerouslySetInnerHTML={{ __html: html }} />
    </div>
  );
}
