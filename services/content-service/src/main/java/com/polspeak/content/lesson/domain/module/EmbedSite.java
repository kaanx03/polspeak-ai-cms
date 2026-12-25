package com.polspeak.content.lesson.domain.module;

import java.util.List;

/** A site whose pages may be shown inside a lesson. Subdomains of its hosts count too. */
public enum EmbedSite {
  YOUTUBE("YouTube"),
  WORDWALL("Wordwall"),
  MIRO("Miro"),
  QUIZLET("Quizlet"),
  GENIALLY("Genially"),
  BAAMBOOZLE("Baamboozle");

  private final String description;

  EmbedSite(String description) {
    this.description = description;
  }

  String description() {
    return description;
  }

  boolean serves(String host) {
    return hosts().stream()
        .anyMatch(allowed -> host.equals(allowed) || host.endsWith("." + allowed));
  }

  private List<String> hosts() {
    return switch (this) {
      case YOUTUBE -> List.of("youtube.com", "youtu.be", "youtube-nocookie.com");
      case WORDWALL -> List.of("wordwall.net");
      case MIRO -> List.of("miro.com");
      case QUIZLET -> List.of("quizlet.com");
      case GENIALLY -> List.of("genially.com", "view.genial.ly");
      case BAAMBOOZLE -> List.of("baamboozle.com");
    };
  }
}
