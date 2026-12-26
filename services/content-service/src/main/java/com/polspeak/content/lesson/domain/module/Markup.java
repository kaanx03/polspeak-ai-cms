package com.polspeak.content.lesson.domain.module;

import java.util.regex.Pattern;

/**
 * Recognises HTML. Only real element names count, so that teachers can still write patterns such as
 * {@code <subject> + <verb>}.
 */
public final class Markup {

  private static final Pattern HTML =
      Pattern.compile(
          "<!--|<!doctype|<[a-z][^<>]*[\\s/]on[a-z]+\\s*=|</?(a|abbr|applet|article|aside|audio|b"
              + "|base|blockquote|body|br|button|canvas|center|code|del|details|dialog|div|em|embed"
              + "|font|footer|form|frame|frameset|h[1-6]|head|header|hr|html|i|iframe|img|input|ins"
              + "|label|li|link|main|marquee|math|menu|meta|nav|noscript|object|ol|option|p|pre"
              + "|script|section|select|small|source|span|strong|style|sub|summary|sup|svg|table"
              + "|tbody|td|template|textarea|th|thead|title|tr|track|u|ul|video)(?=[\\s/>]|$)",
          Pattern.CASE_INSENSITIVE);

  private Markup() {}

  public static boolean isHtml(String text) {
    return HTML.matcher(text).find();
  }
}
