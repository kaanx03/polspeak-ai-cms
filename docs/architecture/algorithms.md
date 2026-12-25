# Algorithms

The algorithms that are written in this project and measured against a simpler alternative. They serve FR-15 to FR-17, FR-24 to FR-27, FR-07 and FR-46.

| # | Algorithm | Service | Purpose | Complexity (vs. alternative) | Evidence |
|---|---|---|---|---|---|
| A1 | Inverted index + BM25 + top-k min-heap (tokenizer, stop words, Porter stemmer) | content | Lesson and library search; similar lessons as context for the AI | Index O(T); query O(Σ\|P_t\| + R log k) vs. linear scan O(N·L) | JMH; P@5 and nDCG@10 on ~20 labelled queries vs. a substring/TF-IDF baseline |
| A2 | MinHash + LSH (b bands × r rows, threshold s ≈ (1/b)^(1/r)) | content | Near-duplicate detection of generated lessons and exercises | Signatures O(S·h); candidates ~O(b) vs. all pairs O(N²·S) | JMH; property test of candidate recall vs. exact Jaccard |
| A3 | CEFR lexical-profile level estimator (lemma dictionary → frequency-band hash map → band distribution + sentence length → level) | ai | Checks that AI output matches the requested level; "estimated level" badge in the editor | O(n) | Train/test split of a labelled levelled-text set; confusion matrix on the test split |
| A4 | Myers O(ND) diff (module level and word level) | content | Version history, "AI edit ratio" | O((N+M)·D) vs. DP-LCS O(N·M) | JMH + property test: applying diff(a,b) to a yields b |
| A5 | Kahn topological sort + cycle detection | content | Curriculum prerequisite DAG, "next topic" suggestion | O(V+E) | Property tests: the order respects the edges; cycles are rejected |
| A8 | Token-budgeted context packing (greedy vs. 0/1 knapsack DP) | ai | Fits retrieved snippets into the prompt budget | Greedy O(n log n); DP O(n·B) | Optimality gap and run time vs. budget B |
| A6 *(supporting)* | Weekly recurrence expansion + sweep-line conflict detection | classroom | Double-booking detection in the schedule | O(n log n) vs. pairwise O(n²) | Property test vs. an O(n²) oracle; JMH |
| A7 *(supporting)* | Token bucket weighted by cost (daily AI budget per teacher) | ai | Cost control | O(1) per request | Property test: never exceeds capacity + rate·t |
| A9 *(supporting)* | Sliding window over recent events | user, ai | Pause after repeated failed sign-ins; limit on AI jobs in a short time | O(log n) per event vs. a fixed window, which allows twice the limit at its border | Property test vs. a full scan of all events |
| opt. | TOTP (RFC 6238) | user | Two-factor authentication (optional) | O(1) | Unit tests with the RFC test vectors |

The data sets and their licences are chosen and cited in Step 4:

- for A3, a CEFR word list or frequency bands (candidate: the CEFR-J Wordlist)
- a labelled levelled-text set (candidate: the OneStopEnglish corpus)

Usage terms are checked before use. The Porter stemmer is used only for search (A1); level estimation (A3) uses a lemma dictionary.
