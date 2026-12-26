# Algorithms

The algorithms that are written in this project instead of taken from a library. Each section gives the problem, the method and its data structures, the cost compared with a simpler alternative, and an example that can be used as a test case.

| # | Algorithm | Service | Used for | Requirement |
|---|---|---|---|---|
| [A1](#a1-search-inverted-index-and-bm25) | Inverted index, BM25, top-k heap | content | Search, similar lessons as context for the AI | FR-17, FR-26 |
| [A2](#a2-near-duplicates-minhash-and-lsh) | MinHash and LSH | content | Drafts that repeat an existing lesson | FR-25 |
| [A3](#a3-level-estimate-word-levels-and-sentence-length) | Lexical profile with a linear score | ai | CEFR level of a text | FR-24, FR-60 |
| [A4](#a4-comparing-versions-myers-diff) | Myers diff | content | Version comparison, share of an AI draft that was kept | FR-16, FR-29 |
| [A5](#a5-curriculum-order-kahn) | Kahn topological sort | content | Prerequisites, next topic | FR-15 |
| [A6](#a6-schedule-conflicts-sweep-line) | Recurrence expansion and sweep line | classroom | Overlapping lessons | FR-46 |
| [A7](#a7-ai-budget-token-bucket) | Weighted token bucket | ai | Daily AI budget | FR-27 |
| [A8](#a8-context-packing-knapsack) | 0/1 knapsack | ai | Which excerpts fit into a prompt | FR-26 |
| [A9](#a9-short-term-limits-sliding-window) | Sliding window | user, ai | Failed sign-ins, many AI jobs in a short time | FR-07 |

A6, A7 and A9 support the others and are simpler. Two-factor sign-in (TOTP, RFC 6238) is optional and would be tested with the vectors of the RFC.

**Common rules**

- All numbers called *setting* below can be configured. The value given is the default.
- An algorithm is a plain Java class without Spring, a database or a clock, in `domain` where a service has this package. Time is passed in and random seeds are fixed, so tests are repeatable.
- Limits that all copies of a service share (A7 and A9) run as Redis scripts. Tests check that the scripts agree with the plain classes or follow the same rules.
- Every algorithm has the example below as a unit test, its *always true* list as property tests, and a benchmark against the alternative (Step 25).

**Splitting text into words.** A1, A2 and A4 use the same rule: lower case, typographic apostrophes replaced by `'`, and a word is a run of letters or digits that may contain `'`. A3 has its own rule, because it needs sentences and names.

---

## A1 Search: inverted index and BM25

**Problem.** Find a teacher's lessons for a few words, best match first. Reading every lesson for every search does not scale, and counting matching words favours long lessons.

**Method.** An inverted index maps each term to the lessons that contain it. Terms are words without stop words ("the", "of"), reduced to their stem by the Porter algorithm. BM25 rates a lesson *d* for the query terms *t*:

```
score(d) = Σ idf(t) · tf · (k1 + 1) / (tf + k1 · (1 − b + b · length(d) / average length))
idf(t)   = ln(1 + (N − n(t) + 0.5) / (n(t) + 0.5))
```

*tf* is how often the term occurs in the lesson, *N* the number of lessons, *n(t)* the number of lessons with the term. The constants are `k1 = 1.2` and `b = 0.75`, and a word in the title counts three times. They are fixed in the code.

**Data structures**

- `term → (lesson → tf)` in hash maps, for scoring
- `lesson → its terms and length`, so an updated or deleted lesson can be removed without scanning the index
- A min-heap of size *k* for the best results: a new lesson enters only if it beats the smallest one

Each teacher has a separate index. Statistics then come from the teacher's own lessons, and results can never contain another teacher's material.

**Cost.** *T* = words in all lessons, *P* = entries of the query terms, *R* = lessons that match.

| | This method | Alternative: scan every lesson |
|---|---|---|
| Build | O(T) | – |
| Query | O(P + R log k) | O(T) |
| Memory | O(T) | O(1) |

**Example.** Three lessons, already reduced to terms, all with title weight 1:

| Lesson | Terms | Length |
|---|---|---|
| 1 | present perfect travel story travel | 5 |
| 2 | travel quiz | 2 |
| 3 | food story quiz food recipe perfect | 6 |

Query: *travel perfect*. The average length is 4.3333. Each term occurs in two of three lessons, so idf = ln(1 + 1.5/2.5) = 0.4700.

| Lesson | travel | perfect | Score |
|---|---|---|---|
| 1 | 0.6195 | 0.4422 | **1.0616** |
| 2 | 0.6028 | – | 0.6028 |
| 3 | – | 0.4061 | 0.4061 |

Expected order: 1, 2, 3.

**Always true**

- The heap returns the same as sorting all scores. Equal scores are ordered by lesson id.
- Adding and then removing a lesson leaves the index as before.
- An index built in one go equals one built by updates in any order.
- An empty query, or one of stop words only, returns nothing.

**Quality measure (Step 25).** About 20 queries with hand-labelled results, P@5 and nDCG@10, compared with a plain substring search.

---

## A2 Near-duplicates: MinHash and LSH

**Problem.** Notice when a generated draft nearly repeats an existing lesson. Comparing the draft with every lesson word by word is slow.

**Method**

1. **Shingles.** A lesson becomes the set of its three-word sequences.
2. **Similarity.** The Jaccard index: shared shingles divided by all shingles of both.
3. **Signature.** For each of 128 hash functions, keep the smallest hash of the set. The share of equal positions in two signatures estimates the similarity.
4. **Bands.** The signature is cut into 32 bands of 4. Lessons with an identical band land in the same bucket and are candidates.
5. **Check.** The exact Jaccard index is calculated for candidates only. From **0.6** (setting) a draft counts as a near-duplicate.

The hash functions are `(a · x + b) mod p` with x = 32-bit hash of the shingle, p = 4,294,967,311 (the first prime above 2³²), and a, b below 2³¹ from a fixed seed, with a > 0. Every product then fits into a 64-bit number.

**Why 32 × 4.** Two lessons with similarity *s* become candidates with probability 1 − (1 − s⁴)³²:

| Similarity | 0.3 | 0.5 | 0.6 | 0.7 | 0.8 |
|---|---|---|---|---|---|
| Found with 32 × 4 | 23% | 87% | 98.8% | 99.98% | 100% |
| Found with 16 × 8 | 0.1% | 6% | 24% | 61% | 95% |

With 16 × 8, many real duplicates would be missed. With 32 × 4 there are more unnecessary candidates, but the exact check removes them.

**Cost.** *S* = shingles of a lesson, *N* = lessons, *C* = candidates.

| | This method | Alternative: compare with all |
|---|---|---|
| New lesson | O(128 · S) once | O(S) |
| Search for duplicates | O(32 + C · S) | O(N · S) |

**Examples**

- *Jaccard.* "She has lived in Rome since 2019" and "She has lived in Paris since 2019" have 5 shingles each. They share 2 of 8 different ones, so the similarity is 0.25. In a short text, one changed word has a large effect.
- *Signature.* For the sets {1, 2, 3, 5} and {1, 2, 3, 7} and the four functions `x+1`, `3x+1`, `5x+2`, `7x+3`, each mod 11:

| | x+1 | 3x+1 | 5x+2 | 7x+3 |
|---|---|---|---|---|
| {1, 2, 3, 5} | 2 | 4 | 1 | 2 |
| {1, 2, 3, 7} | 2 | 0 | 1 | 2 |

Three of four positions agree, so the estimate is 0.75. The exact value is 3/5 = 0.6. With 128 functions the standard error is at most 0.045.

**Always true**

- A lesson is a duplicate of itself, and the result does not depend on the order of the two lessons.
- No reported pair has an exact similarity below the limit.
- Of random pairs with a similarity of 0.7 or more, at least 99% are found.
- Texts with fewer than three words have no shingles and are never duplicates.

---

## A3 Level estimate: word levels and sentence length

**Problem.** Decide whether a text fits the requested CEFR level. A language model cannot be trusted to judge its own output, and a readability formula knows nothing about which words learners meet at which level.

**Method**

1. **Split** into sentences after `.`, `!`, `?` and line breaks. A word is a run of the letters A to Z, optionally followed by an apostrophe and more letters. Contractions are reduced: *doesn't* → *does*, *can't* → *can*, *won't* → *will*.
2. **Find the level of each word** in a hash map (A1 = 1 to C2 = 6). A form that is not listed is reduced to its base form: first a table of irregular forms (*went* → *go*), then endings such as *-ies*, *-ed* and *-ing*, also with a doubled consonant (*stopped* → *stop*). A base counts only if it is in the list. If there are several, the easiest level is used.
3. **Handle unknown words.** With a capital letter they count as names and are ignored. Otherwise they count as *unlisted*, because rare words are usually hard.
4. **Calculate three features:** the mean level of the listed words, the natural logarithm of the mean sentence length, and the share of unlisted words.
5. **Combine them:**

```
score = −2.69 + 1.28 · mean level + 1.50 · ln(sentence length) + 9.44 · unlisted share
level = score rounded to the nearest whole number, at least 1 and at most 6
```

**Use in the quality gate.** A draft is rejected if its score is **more than 1.0** (setting) away from the requested level. The lowest and the highest level have no end, so a text that is estimated as the requested level always passes, for example a C2 text with a score of 7.4. A smaller difference is shown to the teacher, because neighbouring levels overlap and people disagree about them as well. A share of unlisted words above 35% (setting) means the text is probably not English, and it is rejected.

**Which text is judged.** The text modules of a lesson together. If they have fewer than 50 words, all texts of the lesson are used, with the right answers filled into the gaps. Below 50 words in total the level is *unknown*, and the check is skipped.

**Cost.** O(n) for n words, because each word needs only a small, fixed number of look-ups in hash maps. The lists hold about 8,700 words and 6,000 irregular forms.

**Example**

> My sister has just returned from a trip to Spain. She had never travelled alone before, so our parents were worried about her. Although she lost her passport on the second day, the police were very helpful. She has already decided to visit another country next summer.

| Step | Value |
|---|---|
| Words and sentences | 47 words, 4 sentences: ln(11.75) = 2.4639 |
| Name | *Spain* is ignored, 46 words remain |
| Level 1 | 36 words |
| Level 2 | 9 words: returned, worried, although, lost, police, helpful, decided, country, next |
| Level 3 | passport |
| Mean level | (36 · 1 + 9 · 2 + 1 · 3) / 46 = 1.2391 |
| Unlisted | 0 |
| Score | −2.69 + 1.5861 + 3.6958 + 0 = **2.592**, level **B1** |

Two more texts for tests, one easy and one hard:

| Text | Mean level | ln(length) | Unlisted | Score | Level |
|---|---|---|---|---|---|
| Anna lives in a small house. She has a dog and two cats. Every morning she drinks tea and reads a book. Her brother works in a shop. | 1.0000 | 1.9459 | 0 | 1.509 | A2 |
| The unprecedented proliferation of digital surveillance has provoked considerable controversy among scholars, who contend that existing legislation is woefully inadequate. Proponents nevertheless maintain that such measures, however intrusive they may appear, constitute an indispensable safeguard against increasingly sophisticated threats to national security. | 2.6053 | 3.0445 | 0.0952 | 6.111 | C2 |

The first one lies on the border between A1 and A2 and is accepted for both.

**Always true**

- Adding the same text again does not change the score.
- Replacing a listed word by a harder listed word never lowers the score.
- Names do not change the mean level.

### Data sets

| Data | Used for | Terms |
|---|---|---|
| [CEFR-J Vocabulary Profile 1.5](https://github.com/openlanguageprofiles/olp-en-cefrj), Tono Laboratory, Tokyo University of Foreign Studies | Word levels A1 to B2 | Free for research and commercial use with citation |
| [Octanove Vocabulary Profile C1/C2 1.0](https://github.com/openlanguageprofiles/olp-en-cefrj), Octanove Labs | Word levels C1 and C2 | CC BY-SA 4.0 |
| [WordNet 3.0](https://wordnet.princeton.edu/), Princeton University | Irregular forms (`*.exc` files) | WordNet licence, free use with the copyright notice |
| [CEFR-SP](https://github.com/yukiar/CEFR-SP), Arase, Uchida and Kajiwara 2022, open part | Weights and accuracy: 10,004 sentences, each labelled by two language education professionals | CC BY-SA 3.0 (Wiki-Auto part), CC BY-NC-SA 4.0 (SCoRE part) |
| [OneStopEnglish](https://github.com/nishkalavallabhi/OneStopEnglishCorpus), Vajjala and Lučić 2018 | Independent check: 189 news articles, each in three reading levels | CC BY-SA 4.0 |

The Cambridge English Readability Dataset was not chosen, because its terms do not allow results or models to be published without approval.

- No data set is stored in this repository. The build of ai-service downloads the word lists and the irregular forms from the fixed versions in [`tools/level-estimator`](../../tools/level-estimator/README.md) and compares their checksums. The other two are needed only for fitting and measuring.
- The sources of the word lists are named in the [README of ai-service](../../services/ai-service/README.md) and in the report, as their terms ask.

### Weights and split

The weights come from weighted least squares on CEFR-SP, which its authors already divided into training, development and test data.

- CEFR-SP labels single sentences. Sentences of the same level are joined into passages of five, because one sentence is too short for a reliable estimate. The label is the average of both annotators, with halves rounded up.
- Training: 1,433 passages. Development: 270 passages, used to choose features and limits.
- **The test data stays unused until the final validation (Step 25).**

Results on the development data, compared with a baseline of the same form that only uses word length and sentence length:

| | A3 | Baseline |
|---|---|---|
| Exact level | 75.9% | 65.2% |
| At most one level off | 100% | 100% |
| Suitable text wrongly rejected | 1.5% | 5.9% |
| Text two or more levels off rejected | 99.5% | 98.3% |
| OneStopEnglish: elementary below advanced | 98.9% | 99.5% |
| OneStopEnglish: all three versions in order | 91.0% | 92.6% |

**Limits**

- Joined sentences are more uniform than real texts, so accuracy on real lessons will be lower. Step 25 therefore also compares the estimate with a teacher's judgement.
- A1 and C2 are rare in the data (9 and 18 training passages).
- On news articles the baseline orders the versions slightly better. The gain of A3 is in the level itself.
- Grammar is not considered, and a word with several meanings always gets its easiest level.

---

## A4 Comparing versions: Myers diff

**Problem.** Show what changed between two versions of a lesson, with as few marked changes as possible, and measure how much of an AI draft survived.

**Method.** Finding the shortest list of insertions and deletions is a shortest path in a grid: a step right deletes a word, a step down inserts one, and a diagonal step keeps a word for free. Myers' algorithm tries *D* = 0, 1, 2, … changes and stores for each diagonal *k* only the furthest point reached. The first path to the end is the shortest.

It is applied twice:

1. To the sequence of module ids. This finds added, removed and moved modules.
2. To the words of modules that exist in both versions.

**Share of an AI draft kept** = unchanged words divided by the words of the draft. Words of removed modules count as not kept.

**Data structures.** An array for the diagonals from −D to D, and a copy of it for each D to walk the path back.

**Cost.** For sequences of length N and M with D changes:

| | This method | Alternative: table for the longest common subsequence |
|---|---|---|
| Time | O((N + M) · D) | O(N · M) |
| Memory | O(D²) | O(N · M) |

Versions of a lesson are usually similar, so D is small. If D exceeds 2,000 (setting), the module is shown as replaced.

**Examples**

- "Tom has went to the shop yesterday" → "Tom went to the old shop yesterday"

```
  Tom
- has
  went to the
+ old
  shop yesterday
```

D = 2, and 6 of 7 words are kept: 86%.

- `ABCABBA` → `CBABAC` has D = 5. This is the example from Myers' paper.

**Always true**

- Applying the changes to the old version gives the new one.
- D = N + M − 2 · (length of the longest common subsequence), checked with the simple method.
- Comparing a version with itself gives no changes, and swapping the versions gives the same D.

---

## A5 Curriculum order: Kahn

**Problem.** Topics can require other topics. A circle must be refused, and the system should suggest what to teach next.

**Method.** Each topic counts its unmet prerequisites. Topics with none wait in a priority queue, ordered by level and position. Taking one out lowers the count of the topics that need it. If the queue is empty before all topics are taken, the rest contains a circle. To show it, the search follows unmet prerequisites from any remaining topic until one repeats.

**Next topic.** Among the topics the student has not covered, the first one in this order whose prerequisites are all covered.

**Data structures.** `topic → topics that need it`, a counter for each topic, a priority queue.

**Cost.** For V topics and E prerequisites:

| | This method | Alternative: search for a free topic again each time |
|---|---|---|
| Time | O((V + E) log V) | O(V² + V · E) |
| Memory | O(V + E) | O(V + E) |

**Example**

| Position | Topic | Requires |
|---|---|---|
| 1 | To be | – |
| 2 | Present simple | 1 |
| 3 | Food words | – |
| 4 | Past simple | 2 |
| 5 | Present perfect | 1, 4 |

| Taken | Queue afterwards |
|---|---|
| start | 1, 3 |
| 1 | 2, 3 |
| 2 | 3, 4 |
| 3 | 4 |
| 4 | 5 |
| 5 | empty: order 1, 2, 3, 4, 5 |

- *Next topic:* a student who has covered 1 and 3 gets **2**.
- *Circle:* if "To be" also required "Present perfect", only topic 3 could be taken. The change is refused with 1 → 5 → 4 → 2 → 1.

**Always true**

- Every topic comes after all its prerequisites.
- An order is found exactly when there is no circle, checked with a depth-first search.
- The same curriculum always gives the same order.

---

## A6 Schedule conflicts: sweep line

**Problem.** Warn a teacher about lessons that overlap, including weekly ones.

**Method**

1. **Expand** weekly lessons into single dates within the visible period. The local time stays the same when the clocks change, so dates are calculated in the time zone of the teacher and converted afterwards.
2. **Sort** all starts and ends by time. At the same moment, ends come before starts, so back-to-back lessons do not conflict.
3. **Sweep** through them. A start conflicts with every lesson that is currently open.

**Data structures.** A sorted list of 2n points and a set of open lessons.

**Cost.** For n single lessons and c conflicts:

| | This method | Alternative: compare every pair |
|---|---|---|
| Time | O(n log n + c) | O(n²) |

**Examples**

| Lesson | Time |
|---|---|
| A | 16:00–17:00 |
| B | 16:30–17:30 |
| C | 17:00–18:00 |
| D | 18:00–19:00 |

Conflicts: A–B and B–C. A–C and C–D only touch.

*Clock change:* a weekly lesson on Mondays at 17:00 in Warsaw from 15 March 2027 takes place at 16:00 UTC on 15 and 22 March, and at 15:00 UTC from 29 March, because summer time starts on 28 March.

**Always true**

- The conflicts equal those of the pairwise comparison.
- The order of the input does not matter.
- Every expanded date has the weekday and the local time of its rule. Only a time that the clock skips in spring moves forward by the skipped hour.

---

## A7 AI budget: token bucket

**Problem.** Limit what each teacher spends on AI, without a fixed hour at which everybody's budget returns.

**Method.** A bucket holds units and refills steadily. A call takes units according to its cost: one unit for an input token and five for an output token (settings, because prices differ between models).

- **Lazy refill.** Only the level and the time of the last change are stored. On each access: `level = min(capacity, level + rate · elapsed time)`.
- **Reserve and settle.** Before each call to the provider, the largest possible cost is taken. Afterwards the difference to the real cost is returned.
- **Daily limit.** A bucket allows its capacity *plus* the refill. For a daily budget of X units, the capacity is X/2 and the refill X/2 per day. No period of 24 hours can then exceed X.
- **Several copies.** The steps run as one Redis script, so two copies cannot spend the same units.

**Cost.** O(1) time and memory for each teacher. The alternative, adding up all usage records of the last 24 hours, is O(n) for each request.

**Example.** Daily budget 200,000, so capacity 100,000 and refill 100,000 per day.

| Time | Event | Level |
|---|---|---|
| 0:00 | Start | 100,000 |
| 0:00 | A call reserves 30,000 | 70,000 |
| 0:01 | It really cost 22,000, so 8,000 are returned (refill of that minute left out) | 78,000 |
| 6:01 | Refill of 25,000, limited by the capacity | 100,000 |

With a level of 10,000, a reservation of 30,000 is refused. The missing 20,000 take 20,000 / 100,000 of a day, so `Retry-After` is 17,280 seconds. A reservation above the capacity can never succeed and gets its own message.

**Always true**

- In any period *t*, the reserved units are at most capacity + rate · t + returned units.
- The level never exceeds the capacity.
- Without calls, the level depends only on the time, not on how often it is read.

---

## A8 Context packing: knapsack

**Problem.** Of the similar lessons found by A1, choose the excerpts that help most and fit into a fixed part of the prompt.

**Method.** Each excerpt has a value, its search score, and a size in tokens, estimated as one token for three characters. This is the 0/1 knapsack problem. Sizes are rounded up to units of 50 tokens, and a table finds the best value for each capacity:

```
best(i, c) = max( best(i−1, c),  best(i−1, c − size(i)) + value(i) )
```

Walking back through the table gives the chosen excerpts. They are placed in the prompt by falling score.

Settings: 20 excerpts, 3,000 tokens. The table then has only 20 × 60 cells, so the exact solution is affordable.

**Cost.** For n excerpts and a capacity of B units:

| | Exact table (used) | Alternative: greedy by value per token |
|---|---|---|
| Time | O(n · B) | O(n log n) |
| Result | Best possible | Can be far from the best |

**Example.** Capacity 10 units:

| Excerpt | Size | Value | Value per unit |
|---|---|---|---|
| A | 6 | 10 | 1.67 |
| B | 5 | 7 | 1.40 |
| C | 5 | 7 | 1.40 |
| D | 2 | 1 | 0.50 |

- Greedy takes A, then only D still fits: value **11**.
- The table finds B and C: value **14**.

Last row of the table, for the capacities 0 to 10: `0 0 1 1 1 7 10 10 11 11 14`.

**Always true**

- The chosen excerpts fit, and each is used at most once.
- The value equals that of trying all combinations (up to 15 excerpts).
- The value is never below the greedy one, and a larger capacity never lowers it.

---

## A9 Short-term limits: sliding window

**Problem.** Slow down password guessing and bursts of AI jobs. A counter that restarts every ten minutes allows twice the limit around the restart.

**Method.** The times of recent events are kept in order. For an event at time *t*, everything up to *t − window* is removed and the rest is counted. A failed sign-in is always added. An AI job is added only if it is accepted.

| Rule | Limit | Reaction |
|---|---|---|
| Failed sign-ins of one account | 5 in 10 minutes | Pause of 15 minutes |
| Accounts with failed sign-ins from one address | 10 in 10 minutes | Pause of 15 minutes |
| AI jobs of one teacher | 10 in 5 minutes | Refused until the oldest one leaves the window |

For the second rule, the entries are accounts with the time of their last failure, so repeated failures of one account count once. A successful sign-in clears the entries of the account, but not those of the address.

**Data structure.** A sorted set in Redis with the time as its order, and an expiry of one window. The steps run as one script.

**Cost.** O(log n) for each event plus the removed entries, and O(n) memory, where n is at most the limit. A fixed counter needs O(1), but is inaccurate at its border.

**Example.** Limit 5 in 600 seconds.

| Failures at (seconds) | Counted at the last one | Result |
|---|---|---|
| 0, 60, 120, 300, 540 | 5 | Paused until 1,440 |
| 0, 200, 400, 590, 605 | 4, because 0 has left the window | Not paused |

**Always true**

- No window of the given length contains more accepted events than the limit, checked by scanning all events.
- Events outside the window never change the result.

---

## Sources

- S. Robertson, H. Zaragoza: *The Probabilistic Relevance Framework: BM25 and Beyond*, 2009 (A1)
- M. F. Porter: *An algorithm for suffix stripping*, 1980 (A1)
- A. Broder: *On the resemblance and containment of documents*, 1997 (A2)
- Y. Arase, S. Uchida, T. Kajiwara: [*CEFR-Based Sentence Difficulty Annotation and Assessment*](https://aclanthology.org/2022.emnlp-main.416), EMNLP 2022 (A3)
- S. Vajjala, I. Lučić: [*OneStopEnglish corpus*](https://aclanthology.org/W18-0535), BEA 2018 (A3)
- *The CEFR-J Wordlist Version 1.5*, compiled by Yukio Tono, Tokyo University of Foreign Studies (A3)
- E. W. Myers: *An O(ND) Difference Algorithm and Its Variations*, 1986 (A4)
- A. B. Kahn: *Topological sorting of large networks*, 1962 (A5)
