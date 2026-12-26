/** Sites hand out embed code, but a lesson stores only the address inside it. */
export function addressFrom(pasted: string): string {
  const input = pasted.trim();
  if (!input.startsWith("<")) return input;
  const address = input.match(/\b(?:src|cite)\s*=\s*["']([^"']+)["']/i)?.[1] ?? "";
  const decoded = address.replaceAll("&amp;", "&");
  return decoded.startsWith("//") ? `https:${decoded}` : decoded;
}

/** The address to show in a frame; other addresses are returned as they are. */
export function frameAddress(address: string): string {
  const tiktok = address.match(/tiktok\.com\/.*\/video\/(\d+)/)?.[1];
  if (tiktok) return `https://www.tiktok.com/embed/v2/${tiktok}`;
  // A shared Miro board has a second address that may be shown in a frame
  return address.replace("miro.com/app/board/", "miro.com/app/live-embed/");
}

const YOUTUBE_ID =
  /(?:youtube(?:-nocookie)?\.com\/(?:.*[?&]v=|(?:embed|shorts|live|v)\/)|youtu\.be\/)([\w-]{11})/;

/** The player for a YouTube address, or null when it names no video. */
export function youtubePlayer(address: string): string | null {
  const id = address.match(YOUTUBE_ID)?.[1];
  return id ? `https://www.youtube-nocookie.com/embed/${id}` : null;
}
