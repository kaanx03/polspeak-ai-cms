"use client";

import { useEffect, useRef, useState } from "react";

/** Records the microphone. `stop` gives the recording as a file. */
export function useRecorder(onRecorded: (file: File) => void) {
  const recorder = useRef<MediaRecorder | null>(null);
  const [recording, setRecording] = useState(false);

  // Leaving the page switches the microphone off.
  useEffect(() => () => recorder.current?.stream.getTracks().forEach((track) => track.stop()), []);

  const start = async () => {
    const stream = await navigator.mediaDevices.getUserMedia({ audio: true });
    const parts: Blob[] = [];
    const current = new MediaRecorder(stream);
    current.ondataavailable = (event) => parts.push(event.data);
    current.onstop = () => {
      stream.getTracks().forEach((track) => track.stop());
      setRecording(false);
      // Safari records MP4, the others WebM.
      const extension = current.mimeType.includes("mp4") ? "m4a" : "webm";
      onRecorded(new File(parts, `Voice message.${extension}`, { type: current.mimeType }));
    };
    recorder.current = current;
    current.start();
    setRecording(true);
  };

  const stop = () => recorder.current?.stop();

  return { recording, start, stop };
}
