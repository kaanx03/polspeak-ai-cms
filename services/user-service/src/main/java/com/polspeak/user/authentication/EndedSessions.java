package com.polspeak.user.authentication;

import com.polspeak.common.web.ProblemException;
import com.polspeak.user.UserProperties;
import java.time.Duration;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * Sessions that ended before their token expires. The gateway reads the same keys on every request,
 * and only this service writes them.
 */
@Component
public class EndedSessions {

  private static final Logger LOG = LoggerFactory.getLogger(EndedSessions.class);

  private final SharedState state;
  private final Duration tokenLifetime;

  EndedSessions(SharedState state, UserProperties properties) {
    this.state = state;
    this.tokenLifetime = properties.token().lifetime();
  }

  /** Ends one session. */
  public void end(String tokenId) {
    write("session:ended:" + tokenId, "1");
  }

  /** Ends all sessions of a user whose token carries a lower version. */
  public void endBefore(UUID user, int sessionVersion) {
    write("session:min-version:" + user, Integer.toString(sessionVersion));
  }

  /** Without Redis, tokens are still verified and expire on their own. */
  boolean isEnded(String tokenId, String user, long sessionVersion) {
    try {
      if (state.get("session:ended:" + tokenId) != null) {
        return true;
      }
      String minimum = state.get("session:min-version:" + user);
      return minimum != null && sessionVersion < Long.parseLong(minimum);
    } catch (DataAccessException e) {
      LOG.warn("Redis is not available, ended sessions cannot be checked: {}", e.getMessage());
      return false;
    }
  }

  /** Reports a failure, because a session that seems ended but is not would be a risk. */
  private void write(String key, String value) {
    try {
      state.put(key, value, tokenLifetime);
    } catch (DataAccessException e) {
      LOG.error("A session could not be ended", e);
      throw new ProblemException(
          HttpStatus.SERVICE_UNAVAILABLE, "This is not possible right now. Please try again.");
    }
  }
}
