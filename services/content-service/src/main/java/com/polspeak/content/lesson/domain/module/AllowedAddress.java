package com.polspeak.content.lesson.domain.module;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Arrays;
import java.util.Locale;
import org.jspecify.annotations.Nullable;

/** Which addresses a lesson may contain. */
public final class AllowedAddress {

  private static final String UPLOADS = "/api/v1/media/";

  private AllowedAddress() {}

  /** A page of one particular site. */
  public static boolean isEmbed(String address, EmbedSite site) {
    URI uri = parse(address);
    return uri != null && isHttps(uri) && site.serves(uri.getHost().toLowerCase(Locale.ROOT));
  }

  /** Any page reached over https. */
  public static boolean isLink(String address) {
    URI uri = parse(address);
    return uri != null && isHttps(uri);
  }

  /** A file from the web, or one uploaded here. */
  public static boolean isMedia(String address) {
    if (!address.startsWith(UPLOADS)) {
      return isLink(address);
    }
    URI uri = parse(address);
    return uri != null
        && Arrays.stream(uri.getPath().split("/"))
            .noneMatch(part -> part.equals(".") || part.equals(".."));
  }

  private static @Nullable URI parse(String address) {
    // Browsers read backslashes and control characters differently from the parser.
    if (address.chars().anyMatch(c -> c <= ' ' || c == '\\' || Character.isISOControl(c))) {
      return null;
    }
    try {
      return new URI(address);
    } catch (URISyntaxException e) {
      return null;
    }
  }

  private static boolean isHttps(URI uri) {
    // The host is missing when the parser cannot tell it apart from the rest of the address.
    return "https".equalsIgnoreCase(uri.getScheme())
        && uri.getHost() != null
        && uri.getRawUserInfo() == null;
  }
}
