import { notFound } from "next/navigation";
import type { ReactNode } from "react";
import { features } from "@/lib/features";

export default function LibraryLayout({ children }: { children: ReactNode }) {
  if (!features.files) notFound();
  return children;
}
