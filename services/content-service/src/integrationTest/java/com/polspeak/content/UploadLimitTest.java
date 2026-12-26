package com.polspeak.content;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;

/** The limit is enforced by the web server, so this test needs a real one. */
@SpringBootTest(
    webEnvironment = WebEnvironment.RANDOM_PORT,
    properties = {
      "polspeak.events.enabled=false",
      "spring.servlet.multipart.max-file-size=1MB",
      "spring.servlet.multipart.max-request-size=2MB"
    })
class UploadLimitTest extends AbstractApiTest {

  private static final int MEGABYTE = 1024 * 1024;

  @LocalServerPort private int port;

  private HttpResponse<String> upload(int size) throws Exception {
    String text =
        "--x\r\nContent-Disposition: form-data; name=\"file\"; filename=\"a.txt\"\r\n\r\n"
            + "a".repeat(size)
            + "\r\n--x--\r\n";
    var request =
        HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/v1/media/files"))
            .header("Authorization", "Bearer " + teacher(UUID.randomUUID()))
            .header("Content-Type", "multipart/form-data; boundary=x")
            .POST(BodyPublishers.ofString(text))
            .build();
    try (var client = HttpClient.newHttpClient()) {
      return client.send(request, BodyHandlers.ofString());
    }
  }

  @Test
  void aFileOfTheLargestSizeIsStored() throws Exception {
    assertThat(upload(MEGABYTE).statusCode()).isEqualTo(201);
  }

  @Test
  void aLargerFileIsRefusedWithTheLimit() throws Exception {
    var slightly = upload(MEGABYTE + 1);
    assertThat(slightly.statusCode()).isEqualTo(413);
    assertThat(slightly.body()).contains("up to 1 MB");
    // Large enough that the server answers before it has read everything
    assertThat(upload(20 * MEGABYTE).statusCode()).isEqualTo(413);
    assertThat(FILES).isDirectoryNotContaining(file -> file.toFile().length() > MEGABYTE);
  }
}
