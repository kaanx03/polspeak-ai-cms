package com.polspeak.content.media.domain;

import java.util.Arrays;
import java.util.Optional;

/** The formats that can be uploaded. Formats that can contain scripts are left out. */
public enum FileFormat {
  PDF(FileKind.PDF, "application/pdf"),
  PNG(FileKind.IMAGE, "image/png"),
  JPEG(FileKind.IMAGE, "image/jpeg"),
  GIF(FileKind.IMAGE, "image/gif"),
  WEBP(FileKind.IMAGE, "image/webp"),
  MP3(FileKind.AUDIO, "audio/mpeg"),
  WAV(FileKind.AUDIO, "audio/wav"),
  OGG(FileKind.AUDIO, "audio/ogg"),
  M4A(FileKind.AUDIO, "audio/mp4"),
  WEBM_AUDIO(FileKind.AUDIO, "audio/webm"),
  MP4(FileKind.VIDEO, "video/mp4"),
  WEBM(FileKind.VIDEO, "video/webm"),
  MOV(FileKind.VIDEO, "video/quicktime"),
  DOCX(
      FileKind.DOCUMENT, "application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
  XLSX(FileKind.DOCUMENT, "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
  PPTX(
      FileKind.DOCUMENT,
      "application/vnd.openxmlformats-officedocument.presentationml.presentation"),
  TXT(FileKind.DOCUMENT, "text/plain");

  private final FileKind kind;
  private final String mediaType;

  FileFormat(FileKind kind, String mediaType) {
    this.kind = kind;
    this.mediaType = mediaType;
  }

  /** The format of a detected media type, or nothing if such files are not accepted. */
  public static Optional<FileFormat> of(String detected) {
    String usual =
        switch (detected) {
          case "audio/vnd.wave", "audio/x-wav" -> WAV.mediaType;
          case "audio/vorbis", "audio/opus", "application/ogg" -> OGG.mediaType;
          case "audio/x-m4a" -> M4A.mediaType;
          case "application/mp4", "video/x-m4v" -> MP4.mediaType;
          default -> detected;
        };
    return Arrays.stream(values()).filter(f -> f.mediaType.equals(usual)).findFirst();
  }

  public FileKind kind() {
    return kind;
  }

  /** The media type that browsers are told. */
  public String mediaType() {
    return mediaType;
  }
}
