"use client";

import { useCallback, useEffect, useState } from "react";
import { fetchLibraryFiles, fetchLibraryFolders, type LibraryFile, type LibraryFolder } from "@/lib/api";
import { runAsync } from "@/lib/async";

/** The files and folders of the signed-in teacher. */
export function useLibrary() {
  const [files, setFiles] = useState<LibraryFile[]>([]);
  const [folders, setFolders] = useState<LibraryFolder[]>([]);

  const reload = useCallback(async () => {
    const [allFiles, allFolders] = await Promise.all([fetchLibraryFiles(), fetchLibraryFolders()]);
    setFiles(allFiles);
    setFolders(allFolders);
  }, []);

  useEffect(() => runAsync(reload), [reload]);

  return { files, folders, reload };
}
