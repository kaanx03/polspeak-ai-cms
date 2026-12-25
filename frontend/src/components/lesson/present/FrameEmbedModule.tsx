import type { GeniallyModule, MiroModule } from "@/lib/lesson/modules";

/** A shared Miro board link has to be turned into its embeddable form. */
function miroEmbedUrl(url: string) {
  if (url.includes("/live-embed/")) return url;
  return url.replace("/app/board/", "/app/live-embed/");
}

export default function FrameEmbedModule(data: GeniallyModule | MiroModule) {
  const src = data.type === "miro" ? miroEmbedUrl(data.content.miroUrl) : data.content.geniallyUrl;
  if (!src) return null;
  return (
    <div className="w-full h-[400px] lg:h-[500px]">
      <iframe
        src={src}
        title={data.type === "miro" ? "Miro board" : "Genially activity"}
        className="w-full h-full rounded-lg border-0"
        allowFullScreen
      />
    </div>
  );
}
