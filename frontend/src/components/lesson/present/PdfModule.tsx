import PdfViewer from "@/components/PdfViewer";
import type { ModuleOf } from "@/lib/lesson/modules";

export default function PdfModule({ data }: { data: ModuleOf<"pdf"> }) {
  return (
    <div>
      {data.url ? (
        <PdfViewer url={data.url} className="h-[500px] lg:h-[700px]" />
      ) : (
        <p className="text-slate-500 text-sm">No PDF uploaded</p>
      )}
    </div>
  );
}
