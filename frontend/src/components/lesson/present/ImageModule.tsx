import type { ImageItem, ModuleOf } from "@/lib/lesson/modules";
import { Zoomable } from "./Lightbox";

const FRAME = "rounded-lg overflow-hidden border border-slate-200 cursor-pointer hover:opacity-90 transition-opacity";

const fittedClass = (item: ImageItem) =>
  item.orientation === "PORTRAIT" ? "h-full w-auto object-contain" : "w-full h-auto object-contain";

const expandLabel = (item: ImageItem) => `Expand ${item.caption || "image"}`;

function Placeholder({ className }: { className: string }) {
  return (
    <div className={`w-full flex items-center justify-center ${className}`}>
      <span aria-hidden="true" className="material-symbols-outlined text-4xl text-slate-400">image</span>
    </div>
  );
}

function Caption({ text, spacing }: { text?: string; spacing: string }) {
  if (!text) return null;
  return <p className={`${spacing} text-sm font-medium text-slate-700 text-center`}>{text}</p>;
}

/** A single picture uses the full width */
function SingleImage({ item }: { item: ImageItem }) {
  const size = item.orientation === "PORTRAIT" ? "h-[70vh] w-auto" : "w-full";
  return (
    <div className="flex flex-col items-center">
      <div className="w-full flex flex-col items-center">
        {item.image_url ? (
          <Zoomable url={item.image_url} label={expandLabel(item)} className={`block ${FRAME} ${size}`}>
            <img src={item.image_url} alt={item.caption || "Image"} className={fittedClass(item)} />
          </Zoomable>
        ) : (
          <Placeholder className="h-64 bg-slate-100 rounded-lg" />
        )}
        <Caption text={item.caption} spacing="mt-3" />
      </div>
    </div>
  );
}

/** Two pictures stand side by side */
function PairedImage({ item }: { item: ImageItem }) {
  const size = item.orientation === "PORTRAIT" ? "h-[50vh] flex justify-center bg-slate-50" : "block w-full";
  return (
    <div className="flex flex-col">
      <Zoomable url={item.image_url} label={expandLabel(item)} className={`${FRAME} ${size}`}>
        {item.image_url ? (
          <img src={item.image_url} alt={item.caption || "Image"} className={fittedClass(item)} />
        ) : (
          <Placeholder className="h-64 bg-slate-100" />
        )}
      </Zoomable>
      <Caption text={item.caption} spacing="mt-2" />
    </div>
  );
}

function GridImage({ item }: { item: ImageItem }) {
  const ratio = item.orientation === "PORTRAIT" ? "aspect-[3/4]" : "aspect-video";
  return (
    <div className="flex flex-col">
      <Zoomable url={item.image_url} label={expandLabel(item)} className={`block w-full bg-slate-100 ${FRAME} ${ratio}`}>
        {item.image_url ? (
          <img src={item.image_url} alt={item.caption || "Image"} className="w-full h-full object-cover" />
        ) : (
          <Placeholder className="h-full" />
        )}
      </Zoomable>
      <Caption text={item.caption} spacing="mt-2" />
    </div>
  );
}

function Gallery({ items }: { items: ImageItem[] }) {
  if (items.length === 0) return <p className="text-slate-500 text-sm">No images added</p>;
  if (items.length === 1) return <SingleImage item={items[0]} />;
  if (items.length === 2) {
    return (
      <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
        {items.map((item) => <PairedImage key={item.id} item={item} />)}
      </div>
    );
  }
  return (
    <div className="grid grid-cols-2 sm:grid-cols-3 gap-4">
      {items.map((item) => <GridImage key={item.id} item={item} />)}
    </div>
  );
}

export default function ImageModule({ data }: { data: ModuleOf<"image"> }) {
  return (
    <div className="py-2">
      <Gallery items={data.items} />
    </div>
  );
}
