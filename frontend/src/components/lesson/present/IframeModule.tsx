import type { IframeModule as IframeData } from "@/lib/lesson/modules";

/** The "link" module: a TikTok embed code, other embed HTML, or a plain address. */
export default function IframeModule({ content }: IframeData) {
  if (!content.iframeCode) return null;
  const code = content.iframeCode.trim();
  const height = `${content.iframeHeight}px`;

  const tiktokId = code.match(/data-video-id="(\d+)"/)?.[1];
  if (tiktokId) {
    return (
      <div className="w-full flex justify-center">
        <iframe
          src={`https://www.tiktok.com/embed/v2/${tiktokId}`}
          title="TikTok video"
          className="rounded-lg border-0"
          style={{ width: "605px", height: "700px", maxWidth: "100%" }}
          allowFullScreen
          allow="encrypted-media"
        />
      </div>
    );
  }

  if (code.startsWith("<")) {
    return (
      <div
        style={{ height }}
        className="w-full [&_iframe]:w-full [&_iframe]:h-full [&_iframe]:rounded-lg [&_iframe]:border-0"
        dangerouslySetInnerHTML={{ __html: code }}
      />
    );
  }

  return (
    <div style={{ height }} className="w-full overflow-x-hidden overflow-y-auto">
      <iframe src={code} title="Embedded page" className="w-full h-full rounded-lg border-0" allowFullScreen />
    </div>
  );
}
