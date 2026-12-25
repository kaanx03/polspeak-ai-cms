import type { YouTubeModule as YouTubeData } from "@/lib/lesson/modules";

const VIDEO_ID = /(?:youtube\.com\/(?:[^\/]+\/.+\/|(?:v|e(?:mbed)?)\/|.*[?&]v=)|youtu\.be\/)([^"&?\/\s]{11})/;

export default function YouTubeModule({ content }: YouTubeData) {
  if (!content.youtubeUrl) return null;
  const videoId = content.youtubeUrl.match(VIDEO_ID)?.[1] ?? "";
  return (
    <div className="w-full">
      {content.youtubeTitle && (
        <h3 className="text-lg font-semibold text-slate-800 mb-3">{content.youtubeTitle}</h3>
      )}
      <div className="aspect-video rounded-lg overflow-hidden bg-black">
        <iframe
          src={`https://www.youtube.com/embed/${videoId}`}
          title={content.youtubeTitle || "YouTube video"}
          className="w-full h-full"
          allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture"
          allowFullScreen
        />
      </div>
    </div>
  );
}
