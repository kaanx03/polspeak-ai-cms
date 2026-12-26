package com.polspeak.content;

import static org.assertj.core.api.Assertions.assertThat;

import com.polspeak.common.events.EventEnvelope;
import com.polspeak.common.events.EventHandler;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;

class MediaApiTest extends AbstractApiTest {

  private static final String PATH = "/api/v1/media/files";
  private static final String FOLDERS = "/api/v1/media/folders";
  private static final byte[] PDF = "%PDF-1.7\nA small page".getBytes(StandardCharsets.US_ASCII);

  private final UUID owner = UUID.randomUUID();
  private final UUID learner = UUID.randomUUID();
  private final UUID account = UUID.randomUUID();

  @Autowired private List<EventHandler> handlers;
  @Autowired private TransactionTemplate transaction;

  private MvcTestResult upload(
      String token, String name, byte[] content, Map<String, String> fields) {
    var request =
        mvc.post()
            .uri(PATH)
            .multipart()
            // The type a browser claims is never believed.
            .file(new MockMultipartFile("file", name, "application/pdf", content))
            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
    fields.forEach(request::param);
    return request.exchange();
  }

  private JsonNode stored(String token, Map<String, String> fields) {
    var result = upload(token, "page.pdf", PDF, fields);
    assertThat(result).hasStatus(201);
    return body(result);
  }

  private static String path(JsonNode item) {
    return PATH + "/" + item.get("id").asString();
  }

  private int statusOfOpening(String token, JsonNode file) {
    return send(HttpMethod.GET, path(file), token, null).getResponse().getStatus();
  }

  private void receive(String type, Map<String, Object> payload) {
    var event =
        new EventEnvelope<JsonNode>(
            UUID.randomUUID(), type, 1, Instant.now(), "test", owner, json.valueToTree(payload));
    transaction.executeWithoutResult(
        _ -> handlers.stream().filter(h -> h.types().contains(type)).forEach(h -> h.handle(event)));
  }

  private void addLearner(UUID id, @Nullable UUID user) {
    var payload = new HashMap<String, Object>();
    payload.put("learner_id", id);
    payload.put("owner_id", owner);
    payload.put("user_id", user);
    receive("learner.created", payload);
  }

  private static byte[] archive(String entry) throws IOException {
    var bytes = new ByteArrayOutputStream();
    try (var zip = new ZipOutputStream(bytes)) {
      zip.putNextEntry(new ZipEntry("[Content_Types].xml"));
      zip.putNextEntry(new ZipEntry(entry));
    }
    return bytes.toByteArray();
  }

  @Test
  void anUploadedFileComesBackAsItWas() {
    var file = stored(teacher(owner), Map.of());
    assertThat(file.get("type").asString()).isEqualTo("PDF");
    assertThat(file.get("size").asInt()).isEqualTo(PDF.length);
    assertThat(file.get("url").asString()).isEqualTo(path(file));

    var opened = send(HttpMethod.GET, path(file), teacher(owner), null);
    assertThat(opened).hasStatus(200).hasContentType("application/pdf");
    assertThat(opened.getResponse().getContentAsByteArray()).isEqualTo(PDF);
    assertThat(opened)
        .headers()
        .hasValue("X-Content-Type-Options", "nosniff")
        .hasValue("X-Frame-Options", "SAMEORIGIN");
    assertThat(opened.getResponse().getHeader("Content-Disposition")).startsWith("inline");
    var saved = send(HttpMethod.GET, path(file) + "?download=true", teacher(owner), null);
    assertThat(saved.getResponse().getHeader("Content-Disposition"))
        .startsWith("attachment")
        .contains("page.pdf");
  }

  @Test
  void aPlayerCanAskForAPart() {
    var file = stored(teacher(owner), Map.of());
    var part =
        mvc.get()
            .uri(path(file))
            .header(HttpHeaders.AUTHORIZATION, "Bearer " + teacher(owner))
            .header(HttpHeaders.RANGE, "bytes=1-3")
            .exchange();
    assertThat(part).hasStatus(206).hasBodyTextEqualTo("PDF");
    assertThat(part).headers().hasValue("Content-Range", "bytes 1-3/" + PDF.length);
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "<html><script>alert(1)</script></html>",
        "<svg xmlns='http://www.w3.org/2000/svg'/>"
      })
  void theContentDecidesAndNotTheName(String content) {
    var result =
        upload(teacher(owner), "page.pdf", content.getBytes(StandardCharsets.UTF_8), Map.of());
    assertThat(result).hasStatus(415);
    assertThat(body(result).get("detail").asString()).contains("not supported");
  }

  @Test
  void unknownContentIsNotTakenForWhatItsNameSays() throws IOException {
    byte[] unknown = {0, 1, 2, 3, (byte) 0xF0, 5, 6, 7, 0, 0, 1, 9};
    assertThat(upload(teacher(owner), "film.mp4", unknown, Map.of())).hasStatus(415);
    assertThat(upload(teacher(owner), "a.docx", archive("other/a"), Map.of())).hasStatus(415);
    assertThat(upload(teacher(owner), "a.docx", archive("word/document.xml"), Map.of()))
        .hasStatus(201);
  }

  @Test
  void anEmptyFileIsRefusedAndNothingStays() throws IOException {
    long before = count();
    assertThat(upload(teacher(owner), "a.txt", new byte[0], Map.of()).getResponse().getStatus())
        .isIn(415, 422);
    assertThat(count()).isEqualTo(before);
  }

  private static long count() throws IOException {
    try (var files = Files.list(FILES)) {
      return files.count();
    }
  }

  @Test
  void theLibraryHasFoldersNamesAndPins() {
    var created =
        send(HttpMethod.POST, FOLDERS, teacher(owner), Map.of("name", "Songs", "color", "blue"));
    assertThat(created).hasStatus(201);
    String folderId = body(created).get("id").asString();
    var file = stored(teacher(owner), Map.of("folder_id", folderId));
    assertThat(file.get("folder_id").asString()).isEqualTo(folderId);

    var changed =
        send(
            HttpMethod.PATCH,
            path(file),
            teacher(owner),
            Map.of("name", "../../New name.pdf", "is_pinned", true));
    assertThat(changed).hasStatus(200);
    assertThat(body(changed).get("name").asString()).isEqualTo("New name.pdf");
    assertThat(body(changed).get("is_pinned").asBoolean()).isTrue();
    assertThat(body(changed).get("folder_id").asString()).as("not sent").isEqualTo(folderId);

    assertThat(send(HttpMethod.DELETE, FOLDERS + "/" + folderId, teacher(owner), null))
        .hasStatus(204);
    var left = body(send(HttpMethod.GET, PATH, teacher(owner), null));
    assertThat(left).hasSize(1);
    assertThat(left.get(0).has("folder_id")).as("the file outlives its folder").isFalse();
  }

  @Test
  void aFileMovesOutOfItsFolderAndNotIntoAForeignOne() {
    var own =
        body(send(HttpMethod.POST, FOLDERS, teacher(owner), Map.of("name", "A", "color", "red")));
    var foreign =
        body(
            send(
                HttpMethod.POST,
                FOLDERS,
                teacher(UUID.randomUUID()),
                Map.of("name", "B", "color", "red")));
    var file = stored(teacher(owner), Map.of("folder_id", own.get("id").asString()));

    assertThat(
            send(
                HttpMethod.PATCH,
                path(file),
                teacher(owner),
                Map.of("folder_id", foreign.get("id").asString())))
        .hasStatus(404);
    // Written by hand, because the mapper leaves out null.
    var moved =
        mvc.patch()
            .uri(path(file))
            .header(HttpHeaders.AUTHORIZATION, "Bearer " + teacher(owner))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"folder_id\": null}")
            .exchange();
    assertThat(moved).hasStatus(200);
    assertThat(body(moved).has("folder_id")).isFalse();
  }

  @Test
  void anotherTeacherSeesNothing() {
    var file = stored(teacher(owner), Map.of());
    String other = teacher(UUID.randomUUID());
    assertThat(statusOfOpening(other, file)).isEqualTo(404);
    assertThat(send(HttpMethod.DELETE, path(file), other, null)).hasStatus(404);
    assertThat(send(HttpMethod.GET, path(file) + "/lessons", other, null)).hasStatus(404);
    assertThat(body(send(HttpMethod.GET, PATH, other, null))).isEmpty();
    addLearner(learner, account);
    assertThat(upload(other, "a.pdf", PDF, Map.of("learner_id", learner.toString())))
        .hasStatus(404);
  }

  @Test
  void aStudentOpensTheFilesOfAssignedLessonsOnly() {
    var file = stored(teacher(owner), Map.of());
    var lesson =
        createLesson(
            teacher(owner),
            Map.of("id", "a", "type", "pdf", "title", "Read", "url", file.get("url").asString()));
    addLearner(learner, account);
    assertThat(statusOfOpening(student(account), file)).as("not assigned").isEqualTo(404);

    receive(
        "lesson.assigned",
        Map.of("learner_id", learner, "lesson_id", lesson.get("id").asString(), "owner_id", owner));
    assertThat(statusOfOpening(student(account), file)).as("still a draft").isEqualTo(404);
    assertThat(publish(teacher(owner), lesson)).hasStatus(200);
    assertThat(statusOfOpening(student(account), file)).isEqualTo(200);

    var used = body(send(HttpMethod.GET, path(file) + "/lessons", teacher(owner), null));
    assertThat(used).hasSize(1);
    assertThat(used.get(0).get("title").asString()).isEqualTo("A lesson");
  }

  @Test
  void anAttachmentIsForOneStudentAndNotInTheLibrary() {
    UUID otherAccount = UUID.randomUUID();
    addLearner(learner, account);
    addLearner(UUID.randomUUID(), otherAccount);
    var sent = stored(teacher(owner), Map.of("learner_id", learner.toString()));
    var handedIn = stored(student(account), Map.of());

    for (var file : List.of(sent, handedIn)) {
      assertThat(statusOfOpening(student(account), file)).isEqualTo(200);
      assertThat(statusOfOpening(teacher(owner), file)).isEqualTo(200);
      assertThat(statusOfOpening(student(otherAccount), file)).isEqualTo(404);
    }
    assertThat(body(send(HttpMethod.GET, PATH, teacher(owner), null))).isEmpty();
    assertThat(send(HttpMethod.GET, PATH, student(account), null)).hasStatus(403);
    assertThat(send(HttpMethod.DELETE, path(handedIn), student(account), null)).hasStatus(403);
  }

  @Test
  void attachmentsGoWithTheHomeworkAndTheStudent() {
    addLearner(learner, account);
    var library = stored(teacher(owner), Map.of());
    var first = stored(teacher(owner), Map.of("learner_id", learner.toString()));
    var second = stored(student(account), Map.of());

    receive(
        "homework.deleted",
        Map.of(
            "learner_id",
            learner,
            "file_ids",
            List.of(first.get("id").asString(), library.get("id").asString())));
    assertThat(statusOfOpening(teacher(owner), first)).isEqualTo(404);
    assertThat(FILES.resolve(first.get("id").asString())).doesNotExist();
    assertThat(statusOfOpening(teacher(owner), library)).as("kept in the library").isEqualTo(200);

    receive("learner.deleted", Map.of("learner_id", learner));
    assertThat(statusOfOpening(teacher(owner), second)).isEqualTo(404);
    assertThat(FILES.resolve(second.get("id").asString())).doesNotExist();
  }

  @Test
  void aDeletedFileIsGoneFromTheDisk() {
    var file = stored(teacher(owner), Map.of());
    assertThat(FILES.resolve(file.get("id").asString())).exists();
    assertThat(send(HttpMethod.DELETE, path(file), teacher(owner), null)).hasStatus(204);
    assertThat(statusOfOpening(teacher(owner), file)).isEqualTo(404);
    assertThat(FILES.resolve(file.get("id").asString())).doesNotExist();
  }
}
