package com.polspeak.ai.generation.domain;

import java.util.ArrayList;
import java.util.List;

/** Takes the snippets in order while they fit. */
public final class InOrderContextPacker implements ContextPacker {

  @Override
  public List<String> pack(List<String> snippets, int characters) {
    List<String> packed = new ArrayList<>();
    int left = characters;
    for (String snippet : snippets) {
      if (snippet.length() > left) {
        break;
      }
      packed.add(snippet);
      left -= snippet.length();
    }
    return packed;
  }
}
