package com.polspeak.content.lesson.domain.module;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.IntStream;
import org.jspecify.annotations.Nullable;

/** Collects what is wrong with one module, and holds the rules that several types share. */
public final class Findings {

  /** A field of a module and what is wrong with it. */
  public record Finding(String field, String message) {}

  private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{(\\d+)}}");

  private final List<Finding> found = new ArrayList<>();

  public List<Finding> list() {
    return List.copyOf(found);
  }

  void add(String field, String message) {
    found.add(new Finding(field, message));
  }

  /** Free text is simple markup: HTML is refused. */
  void text(String field, @Nullable String value) {
    if (value != null && Markup.isHtml(value)) {
      add(field, "HTML is not allowed in " + label(field));
    } else if (value != null && value.indexOf(0) >= 0) {
      add(field, label(field) + " contains characters that are not allowed");
    }
  }

  void required(String field, @Nullable String value) {
    if (isBlank(value)) {
      add(field, label(field) + " is missing");
    }
  }

  void atLeast(String field, List<?> entries, int minimum) {
    if (entries.size() < minimum) {
      add(field, "add at least " + minimum + " " + label(field));
    }
  }

  void uniqueIds(String field, List<String> ids) {
    var seen = new HashSet<String>();
    for (String id : ids) {
      if (isBlank(id)) {
        add(field, "every entry of " + label(field) + " needs an id");
      } else if (!seen.add(id)) {
        add(field, "two entries of " + label(field) + " have the same id");
      }
    }
  }

  /** Placeholder {{n}} stands for blank n, and each blank has exactly one. */
  void placeholders(String field, @Nullable String text, int blanks) {
    var numbers =
        PLACEHOLDER.matcher(text == null ? "" : text).results().map(m -> m.group(1)).toList();
    Set<String> expected = new HashSet<>();
    IntStream.rangeClosed(1, blanks).forEach(n -> expected.add(Integer.toString(n)));
    if (numbers.size() != blanks || !new HashSet<>(numbers).equals(expected)) {
      add(field, "the placeholders {{1}}, {{2}} and so on must match the blanks one to one");
    }
  }

  /** Rules for a list of choices and the correct one, as far as they apply to a draft. */
  void choices(String field, List<String> options, @Nullable String correct) {
    var seen = new HashSet<String>();
    for (String option : options) {
      text(field, option);
      if (!isBlank(option) && !seen.add(option.strip())) {
        add(field, "an option is repeated");
      }
    }
    if (!isBlank(correct) && !options.contains(correct)) {
      add(field, "the correct option is not one of the options");
    }
  }

  void completeChoices(String field, List<String> options, @Nullable String correct) {
    if (options.size() < 2 || options.stream().anyMatch(Findings::isBlank)) {
      add(field, "give at least two options and leave none empty");
    }
    if (isBlank(correct)) {
      add(field, "choose the correct option");
    }
  }

  void media(String field, @Nullable String address) {
    if (!isBlank(address) && !AllowedAddress.isMedia(address)) {
      add(field, label(field) + " must be an uploaded file or an address starting with https://");
    }
  }

  void link(String field, @Nullable String address) {
    if (!isBlank(address) && !AllowedAddress.isLink(address)) {
      add(field, label(field) + " must be an address starting with https://");
    }
  }

  void embed(String field, @Nullable String address, EmbedSite site) {
    if (!isBlank(address) && !AllowedAddress.isEmbed(address, site)) {
      add(field, label(field) + " must be an https:// address of " + site.description());
    }
  }

  static boolean isBlank(@Nullable String value) {
    return value == null || value.isBlank();
  }

  private static String label(String field) {
    return field.substring(field.lastIndexOf('.') + 1).replace('_', ' ');
  }
}
