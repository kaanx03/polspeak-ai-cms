import { downloadUrl, type Message } from "@/lib/api";

const PICTURE = /\.(png|jpe?g|gif|webp)$/i;
const SOUND = /\.(mp3|wav|ogg|m4a)$|^Voice message\.webm$/i;

/** Pictures and recordings are shown in the conversation, other files are links. */
export default function MessageFiles({ files }: { files: Message["files"] }) {
  return files.map((file) => {
    if (PICTURE.test(file.name)) {
      return (
        <a key={file.url} href={file.url} target="_blank" rel="noopener noreferrer">
          <img src={file.url} alt={file.name} className="mb-1 max-h-60 rounded-lg" />
        </a>
      );
    }
    if (SOUND.test(file.name)) {
      return <audio key={file.url} controls src={file.url} aria-label={file.name} className="mb-1 h-10 w-60 max-w-full" />;
    }
    return (
      <a key={file.url} href={downloadUrl(file)} className="mb-1 flex items-center gap-1 text-sm underline break-all">
        <span aria-hidden="true" className="material-symbols-outlined text-[18px]">attach_file</span>
        {file.name}
      </a>
    );
  });
}
