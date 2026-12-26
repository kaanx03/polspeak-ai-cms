import { youtubePlayer } from "@/lib/lesson/addresses";
import type { ModuleOf } from "@/lib/lesson/modules";

export default function YouTubeModule({ data }: { data: ModuleOf<"youtube"> }) {
  if (!data.url) return null;
  const player = youtubePlayer(data.url);
  return (
    <div className="w-full">
      {data.title && <h3 className="text-lg font-semibold text-slate-800 mb-3">{data.title}</h3>}
      {player ? (
        <div className="aspect-video rounded-lg overflow-hidden bg-black">
          <iframe
            src={player}
            title={data.title || "YouTube video"}
            className="w-full h-full"
            allow="accelerometer; autoplay; encrypted-media; gyroscope; picture-in-picture; fullscreen"
            referrerPolicy="strict-origin-when-cross-origin"
          />
        </div>
      ) : (
        <a href={data.url} target="_blank" rel="noopener noreferrer" className="text-blue-600 underline">
          Open on YouTube
        </a>
      )}
    </div>
  );
}
