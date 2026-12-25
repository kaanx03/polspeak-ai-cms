# 0011 Redis for shared state

**Status:** Accepted

## Situation

Services can run in several copies. A cache or counter in the memory of one copy is wrong as soon as there is a second one: a rate limit would double, and an old lesson could stay in one cache.

## Decision

**Redis** holds short-lived data that all copies need: the lesson and curriculum cache, request limits, sign-in limits, the AI budget and ended sessions. Lasting data stays in PostgreSQL.

## Alternatives

- **Caffeine, a cache inside each copy.** Faster and without an extra container, but only correct with a single copy.
- **PostgreSQL for counters.** No extra part, but a write for each request.

## Consequences

- Limits and caches are correct with any number of copies.
- Redis is one more part that can fail. Without it, reads go to the database. AI generation stops, because the budget cannot be checked.
- Ended sessions cannot be checked while Redis is down. Tokens are still verified and expire on their own.
- Updates remove the cached entry, and every entry also expires.
