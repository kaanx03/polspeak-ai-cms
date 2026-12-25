# 0012 JWT in a secure cookie

**Status:** Accepted

## Situation

Every service has to know who is calling, without asking user-service on each request. The token must not be readable by scripts in the page.

## Decision

user-service issues a signed JWT (RS256) in an `HttpOnly`, `SameSite=Strict` cookie. The gateway checks it and passes it on as a bearer token. Every service checks it again with the public key of user-service.

Requests that change data also carry a CSRF token. Ended sessions are listed in Redis until their tokens expire.

## Alternatives

- **Token in the browser's local storage.** Simple, but any injected script can steal it.
- **Server-side sessions.** Easy to end, but every request would need a lookup in a shared store.
- **Keycloak.** Complete and proven, but heavy for three roles, and it would replace the user service that the lab asks for.

## Consequences

- Signed-in people can go on working while user-service is down.
- A changed role takes effect only after the session ends, so role changes end all sessions of that user.
- The browser and the API have to share one address, which the gateway provides.
