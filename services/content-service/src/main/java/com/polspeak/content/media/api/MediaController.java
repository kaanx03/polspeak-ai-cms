package com.polspeak.content.media.api;

import com.polspeak.common.web.CurrentUser;
import com.polspeak.content.api.MediaApi;
import com.polspeak.content.api.model.CefrLevelDto;
import com.polspeak.content.api.model.FolderDto;
import com.polspeak.content.api.model.FolderUpdateDto;
import com.polspeak.content.api.model.LessonReferenceDto;
import com.polspeak.content.api.model.MediaFileDto;
import com.polspeak.content.api.model.MediaFileUpdateDto;
import com.polspeak.content.api.model.MediaTypeDto;
import com.polspeak.content.api.model.NewFolderDto;
import com.polspeak.content.media.application.FoldersUseCase;
import com.polspeak.content.media.application.LibraryUseCase;
import com.polspeak.content.media.application.OpenFileUseCase;
import com.polspeak.content.media.application.UploadFileUseCase;
import com.polspeak.content.media.application.UploadFileUseCase.Upload;
import com.polspeak.content.media.domain.FileKind;
import com.polspeak.content.media.domain.Folder;
import com.polspeak.content.media.domain.MediaFile;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** The library of the signed-in teacher, and the content of files for teachers and students. */
@RestController
@PreAuthorize("hasRole('TEACHER')")
class MediaController implements MediaApi {

  private final UploadFileUseCase uploadFile;
  private final OpenFileUseCase openFile;
  private final LibraryUseCase library;
  private final FoldersUseCase folders;

  MediaController(
      UploadFileUseCase uploadFile,
      OpenFileUseCase openFile,
      LibraryUseCase library,
      FoldersUseCase folders) {
    this.uploadFile = uploadFile;
    this.openFile = openFile;
    this.library = library;
    this.folders = folders;
  }

  @Override
  @PreAuthorize("hasAnyRole('TEACHER', 'STUDENT')")
  public ResponseEntity<MediaFileDto> uploadFile(
      MultipartFile file, @Nullable UUID folderId, @Nullable UUID learnerId) {
    String name = Objects.requireNonNullElse(file.getOriginalFilename(), "");
    try {
      var stored =
          uploadFile.upload(CurrentUser.get(), new Upload(file, name, folderId, learnerId));
      return ResponseEntity.status(HttpStatus.CREATED).body(toDto(stored));
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  /** Spring answers a Range header with the part that was asked for. */
  @Override
  @PreAuthorize("hasAnyRole('TEACHER', 'STUDENT')")
  public ResponseEntity<Resource> openFile(UUID id, Boolean download) {
    var opened = openFile.open(CurrentUser.get(), id);
    var file = opened.file();
    var disposition =
        download || file.kind() == FileKind.DOCUMENT
            ? ContentDisposition.attachment()
            : ContentDisposition.inline();
    return ResponseEntity.ok()
        .contentType(MediaType.parseMediaType(file.mediaType()))
        .header(
            HttpHeaders.CONTENT_DISPOSITION,
            disposition.filename(file.name(), StandardCharsets.UTF_8).build().toString())
        .header(HttpHeaders.ACCEPT_RANGES, "bytes")
        .body(new FileSystemResource(opened.content()));
  }

  @Override
  public ResponseEntity<List<MediaFileDto>> listFiles() {
    return ResponseEntity.ok(
        library.list(CurrentUser.get().id()).stream().map(MediaController::toDto).toList());
  }

  @Override
  public ResponseEntity<MediaFileDto> updateFile(UUID id, MediaFileUpdateDto request) {
    var changed =
        library.change(
            CurrentUser.get().id(),
            id,
            file -> {
              if (request.getName() != null) {
                file.rename(request.getName());
              }
              if (request.getIsPinned() != null) {
                file.pin(request.getIsPinned());
              }
              if (request.getFolderId().isPresent()) {
                file.moveTo(request.getFolderId().get());
              }
            });
    return ResponseEntity.ok(toDto(changed));
  }

  @Override
  public ResponseEntity<Void> deleteFile(UUID id) {
    library.delete(CurrentUser.get().id(), id);
    return ResponseEntity.noContent().build();
  }

  @Override
  public ResponseEntity<List<LessonReferenceDto>> listLessonsWithFile(UUID id) {
    return ResponseEntity.ok(
        library.lessonsWith(CurrentUser.get().id(), id).stream()
            .map(l ->
                new LessonReferenceDto(l.getId(), l.getTitle(), CefrLevelDto.valueOf(l.getLevel())))
            .toList());
  }

  @Override
  public ResponseEntity<List<FolderDto>> listFolders() {
    return ResponseEntity.ok(
        folders.list(CurrentUser.get().id()).stream().map(MediaController::toDto).toList());
  }

  @Override
  public ResponseEntity<FolderDto> createFolder(NewFolderDto request) {
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(toDto(folders.create(CurrentUser.get().id(), request.getName(), request.getColor())));
  }

  @Override
  public ResponseEntity<FolderDto> updateFolder(UUID id, FolderUpdateDto request) {
    return ResponseEntity.ok(
        toDto(folders.change(CurrentUser.get().id(), id, request.getName(), request.getColor())));
  }

  @Override
  public ResponseEntity<Void> deleteFolder(UUID id) {
    folders.delete(CurrentUser.get().id(), id);
    return ResponseEntity.noContent().build();
  }

  private static MediaFileDto toDto(MediaFile file) {
    return new MediaFileDto(
            file.id(),
            file.name(),
            MediaTypeDto.valueOf(file.kind().name()),
            file.size(),
            file.address(),
            file.pinned(),
            file.createdAt())
        .folderId(file.folderId());
  }

  private static FolderDto toDto(Folder folder) {
    return new FolderDto(folder.id(), folder.name(), folder.color(), folder.createdAt());
  }
}
