package com.polspeak.classroom.student.domain;

import java.util.UUID;

/** Creates logins for students; user-service owns them. */
public interface LearnerAccounts {

  /** Repeating the request for the same learner returns the same account. */
  Account create(UUID learnerId, String email, String password, String displayName);

  /** A login that was created. */
  record Account(UUID userId, String email) {}

  /** Another account already uses the e-mail address. */
  class EmailInUseException extends RuntimeException {}

  /** The e-mail address or password was not accepted. */
  class RejectedException extends RuntimeException {}

  /** The account service did not answer. */
  class UnavailableException extends RuntimeException {
    public UnavailableException(Throwable cause) {
      super(cause);
    }
  }
}
