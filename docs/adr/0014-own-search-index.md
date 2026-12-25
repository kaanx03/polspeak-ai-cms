# 0014 Own search index in content-service

**Status:** Accepted

## Situation

Teachers search their lessons, and generation needs similar lessons and has to detect near-duplicates. The core algorithms of the project have to be implemented and measured by the team.

## Decision

content-service contains its own inverted index with BM25 ranking, and MinHash with LSH for near-duplicates. The index is kept in memory and built from the database at start-up. Each copy updates its index from lesson events.

## Alternatives

- **Elasticsearch or OpenSearch.** Powerful, but a large extra system, and it would hide the algorithms that are to be shown.
- **Full-text search in PostgreSQL.** Little work, but with a different ranking and no near-duplicate detection. It is useful as a baseline for comparison.

## Consequences

- Search needs no extra container and answers from memory.
- A copy needs time at start-up to build its index and reports itself ready only afterwards.
- A change appears in the search of every copy after a short delay.
- The size is limited by memory. This is enough for the target of 1,000 lessons, and far more.
