package com.polspeak.ai.generation.domain;

import java.util.List;

/** Fits pieces of context into a fixed size. */
public interface ContextPacker {

  /** The snippets to use, given in order of importance, within this many characters. */
  List<String> pack(List<String> snippets, int characters);
}
