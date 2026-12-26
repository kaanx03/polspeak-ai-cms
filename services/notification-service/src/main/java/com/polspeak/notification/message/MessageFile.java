package com.polspeak.notification.message;

import java.util.UUID;

/** A file in a message. The file itself is in content-service. */
record MessageFile(String name, String url) {

  /** The address ends with the id. */
  UUID id() {
    return UUID.fromString(url.substring(url.lastIndexOf('/') + 1));
  }
}
