import PdfViewer from "@/components/PdfViewer";
import type { PdfModule as PdfData } from "@/lib/lesson/modules";

export default function PdfModule({ content }: PdfData) {
  return (
    <div>
      {content.pdfUrl ? (
        <PdfViewer url={content.pdfUrl} className="h-[500px] lg:h-[700px]" />
      ) : (
        <p className="text-slate-500 text-sm">No PDF uploaded</p>
      )}
    </div>
  );
}
