package com.polspeak.content.lesson.domain.module;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class AllowedAddressTest {

  @ParameterizedTest
  @ValueSource(
      strings = {
        "https://youtube.com/watch?v=abc",
        "https://www.YouTube.com/embed/abc",
        "https://youtu.be/abc",
        "https://www.youtube-nocookie.com/embed/abc"
      })
  void youtubeAddressesAreAccepted(String address) {
    assertThat(AllowedAddress.isEmbed(address, EmbedSite.YOUTUBE)).isTrue();
  }

  @ParameterizedTest
  @CsvSource({
    "WORDWALL, https://wordwall.net/embed/1",
    "MIRO, https://miro.com/app/live-embed/x/",
    "QUIZLET, https://quizlet.com/1/flashcards/embed",
    "GENIALLY, https://view.genial.ly/abc",
    "GENIALLY, https://view.genially.com/abc",
    "BAAMBOOZLE, https://www.baamboozle.com/game/1"
  })
  void eachSiteHasItsOwnHosts(EmbedSite site, String address) {
    assertThat(AllowedAddress.isEmbed(address, site)).isTrue();
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "http://youtube.com/watch?v=abc",
        "//youtube.com/embed/abc",
        "youtube.com/embed/abc",
        "javascript:alert(1)",
        "JavaScript://youtube.com/%0aalert(1)",
        "data:text/html,<script>alert(1)</script>",
        "vbscript:msgbox(1)",
        "https://youtube.com.evil.example/x",
        "https://evilyoutube.com/x",
        "https://evil.example/youtube.com",
        "https://evil.example/?u=https://youtube.com",
        "https://evil.example#youtube.com",
        "https://youtube.com@evil.example/",
        "https://user:secret@youtube.com/",
        "https://evil.example\\@youtube.com/",
        "https://youtube.com\\.evil.example/",
        "https://youtube.com%2eevil.example/",
        "https://youtube.com./x",
        "https://youtube。com/x",
        "https://уoutube.com/x",
        "https://you\ttube.com/x",
        " https://youtube.com/x",
        "<iframe src=https://youtube.com/x></iframe>"
      })
  void attacksAndLookalikesAreRefused(String address) {
    assertThat(AllowedAddress.isEmbed(address, EmbedSite.YOUTUBE)).isFalse();
  }

  @ParameterizedTest
  @ValueSource(strings = {"https://any.example.org/picture.png", "/api/v1/media/files/abc.png"})
  void mediaMayBeOnTheWebOrUploaded(String address) {
    assertThat(AllowedAddress.isMedia(address)).isTrue();
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "http://example.org/a.png",
        "data:image/png;base64,AAAA",
        "javascript:alert(1)",
        "//evil.example/a.png",
        "/api/v1/users",
        "/api/v1/media/../users",
        "/api/v1/media/%2e%2e/users",
        "https://name@example.org/a.png"
      })
  void otherMediaAddressesAreRefused(String address) {
    assertThat(AllowedAddress.isMedia(address)).isFalse();
  }

  @ParameterizedTest
  @ValueSource(strings = {"http://example.org", "ftp://example.org", "/api/v1/media/a", "https:x"})
  void linksNeedHttpsAndAHost(String address) {
    assertThat(AllowedAddress.isLink(address)).isFalse();
  }
}
