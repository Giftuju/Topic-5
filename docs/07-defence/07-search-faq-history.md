# 9–10. Search Algorithm, Relevance Score, FAQ Matching and Query History

This document describes exactly what happens inside `POST /api/search` (class `SearchService`):

```
1. QueryAnalyzer.analyze(rawQuery)            → QueryAnalysis (terms, full-text vs short terms)
2. validate optional courseId filter
3. FaqMatcher.match(analysis, courseId)       → up to 3 FAQ matches (strict rules)
4. PassageRetriever.retrieve(analysis, courseId)
      4a. MySQL candidate query (FULLTEXT BOOLEAN MODE, or LIKE fallback for 2-char-only queries)
      4b. PassageRanker.rank(candidates, analysis, maxResults = 5) → scored passages + highlights
5. Save QueryHistory + top-FAQ snapshot + QueryResultPassage snapshots (same transaction)
6. Build SearchResponse DTO (answerMode, faqs, passages, historyId, durationMs …)
```

---

## 9.1 Step 1 — Query analysis (`knowledge/QueryAnalyzer.java`)

Constants: `MAX_QUERY_LENGTH = 500`, `MIN_FULLTEXT_TERM_LENGTH = 3`, `MAX_TERMS = 12`,
`MAX_TERM_LENGTH = 84` (MySQL default maximum indexed token length).

| Rule | Implementation | Error |
|------|----------------|-------|
| Blank / null | `rawQuery == null \|\| rawQuery.isBlank()` | 400 `EMPTY_QUERY` "Please enter a question or some keywords" |
| Too long | trimmed length > 500 | 400 `QUERY_TOO_LONG` |
| Tokenise | regex `[\p{L}\p{N}]+` on the lower-cased query — **letters and digits only**; punctuation, quotes, `+ - * ( ) ; --` and SQL keywords cannot survive as operators | — |
| Over-long tokens | truncated to 84 characters | — |
| Stopwords | removed using `STOPWORDS` (≈ 95 common English words: articles, prepositions, pronouns, auxiliaries, question words `what/is/the/how/which/…`, instruction verbs `explain/define/describe/list/show/…`, fillers `please/just/very/…`) | — |
| Duplicates | removed with `LinkedHashSet` (original order kept) | — |
| No terms left | e.g. "what is the of and ???" | 400 `NO_SEARCHABLE_TERMS` "Your question only contains common words…" |
| Cap | at most `MAX_TERMS = 12` terms | — |
| Split | `fullTextTerms` = terms with length ≥ 3; `shortTerms` = length 1–2 | — |

`QueryAnalysis` record fields: `rawQuery` (trimmed original), `normalizedQuery` (content terms
joined by single spaces, e.g. `"database normalization"` — also the analytics grouping key),
`terms`, `fullTextTerms`, `shortTerms`. Helper methods: `hasFullTextTerms()`,
`booleanQuery()` → `term* term* …` and `likeTerm()` → longest short term (first on ties).

**Worked examples**

| Student typed | terms | normalizedQuery | booleanQuery |
|---------------|-------|-----------------|--------------|
| `What is database normalization?` | `[database, normalization]` | `database normalization` | `database* normalization*` |
| `AI and DB systems` | `[ai, db, systems]` | `ai db systems` | `systems*` (shortTerms `[ai, db]`) |
| `round robin time quantum` | `[round, robin, time, quantum]` | `round robin time quantum` | `round* robin* time* quantum*` |
| `separate chaining open addressing` | `[separate, chaining, open, addressing]` | … | `separate* chaining* open* addressing*` |

*(The last three are real searches from the E2E test and manual checks.)*

---

## 9.2 Step 2 — Candidate retrieval from MySQL (`PassageRetriever` + `KnowledgeChunkRepository`)

Configuration: `app.search.max-candidates = 50`, `app.search.max-results = 5`.

### 9.2.1 Normal path — FULLTEXT `BOOLEAN MODE` (used when at least one term has ≥ 3 chars)

`KnowledgeChunkRepository.findFullTextCandidates` / `findFullTextCandidatesByCourse` (native SQL):

```sql
SELECT c.id AS chunkId, c.document_id AS documentId, d.title AS documentTitle,
       d.course_id AS courseId, co.code AS courseCode, co.name AS courseName,
       c.section_title AS sectionTitle, c.page_start AS pageStart, c.page_end AS pageEnd,
       c.chunk_index AS chunkIndex, c.content AS content, c.word_count AS wordCount,
       MATCH(c.content, c.section_title) AGAINST (:booleanQuery IN BOOLEAN MODE) AS ftScore
FROM knowledge_chunks c
JOIN course_documents d ON d.id = c.document_id
JOIN courses co ON co.id = d.course_id
WHERE d.status = 'READY'
  [AND d.course_id = :courseId]
  AND MATCH(c.content, c.section_title) AGAINST (:booleanQuery IN BOOLEAN MODE) > 0
ORDER BY ftScore DESC, c.id ASC
LIMIT :limit
```

* `:booleanQuery` is e.g. `database* normalization*`. In MySQL BOOLEAN MODE, space-separated terms
  without `+` mean **OR**, so a chunk containing any of the terms is a candidate. `*` makes each term
  a **prefix wildcard**: `normaliz*` matches normalize / normalized / normalization / normalizes
  (compensating for the missing stemmer).
* `MATCH(c.content, c.section_title)` must list exactly the columns of the FULLTEXT index
  `ft_chunks_content`. Matches in `section_title` raise the MySQL score.
* Only `READY` documents are searched; the optional course filter is applied in SQL.
* `ftScore` is MySQL's IDF-weighted relevance — used only for **candidate ordering** and as one
  normalised input to the Java re-ranker.

### 9.2.2 Fallback path — `LIKE` when every term is shorter than 3 characters

InnoDB's `innodb_ft_min_token_size = 3`, so "AI", "DB", "OS" are never indexed and
`MATCH … AGAINST ('ai*')` returns nothing. When `analysis.hasFullTextTerms()` is false:

```sql
SELECT …, CAST(0.0 AS DOUBLE) AS ftScore
FROM knowledge_chunks c JOIN course_documents d … JOIN courses co …
WHERE d.status = 'READY' [AND d.course_id = :courseId]
  AND LOWER(c.content) LIKE CONCAT('%', :term, '%')
ORDER BY c.id ASC
LIMIT :limit
```

`:term` is `analysis.likeTerm()` (the longest short term). Candidates are then verified with
whole-word matching in Java (see §9.4), so `LIKE '%ai%'` matching "maintain" or "chain" is discarded.
This is a full scan restricted to a campus-scale corpus; it is never used when normal terms exist.

### 9.2.3 Verified MySQL behaviours behind these decisions

Experiments in a scratch database on 18 Dec 2026 confirmed: stopwords ignored; `MATCH` needs exact
tokens (no stemming); 2-character tokens never match; rows inserted in an uncommitted transaction are
**invisible to `MATCH` until COMMIT** (this last fact forced the dedicated committed test database —
see `10-problems-and-resolutions.md` #5).

---

## 9.3 Step 3 — Word matching and highlighting (`HighlightService`)

A **word token** is any match of `[\p{L}\p{N}]+` (lower-cased for comparison).

**Matching rule** `tokenMatches(term, lowerToken)`:

```
term.length() >= 3  →  lowerToken.startsWith(term)     (prefix rule, mirrors MySQL term*)
term.length() <  3  →  lowerToken.equals(term)          (whole-word rule)
```

Examples: `database` matches `databases`; `normaliz` matches `normalization`/`normalized`;
`normalization` does **not** match `normalized` (not a prefix); `ai` matches `ai` but never
`maintain` or `chain`.

`analyzeMatch(text, terms)` returns `MatchAnalysis(Set<String> matchedTerms, List<HighlightRange> ranges)`:
* walks every word token; collects which query terms match anywhere (`matchedTerms`);
* for a token matched by several terms, highlights the **longest** matching term;
* each `HighlightRange(start, end, term)` holds character offsets `[start, end)` into the original
  text (e.g. `content.substring(start, end)` equals `"Database"`).
  The frontend renders these ranges as `<mark>` elements — never as HTML — so text cannot inject
  scripts.

`phraseScore(text, terms)`:
* a query with fewer than 2 terms → `1.0` (no pair to measure);
* tokenise the text into lower-case words; for each adjacent query-term pair
  `(terms[i], terms[i+1])`, score 1 if some adjacent word pair `(token[j], token[j+1])` matches them
  in that order (prefix rule applied), else 0;
* `phraseScore = matchedPairs / (terms.size() − 1)` ∈ [0, 1].

Example: terms `[database, normalization]`; "Database normalization removes…" → 1.0;
"Normalization of a database…" → 0.0 (wrong order); terms `[database, normalization, rules]` on
"Database design uses normalization rules." → 1 of 2 pairs = 0.5.

---

## 9.4 Step 4 — Re-ranking and the relevance formula (`PassageRanker`)

For every candidate row:

```
1. contentMatch = findMatches(content, terms);  if matchedTerms empty → discard (LIKE false positive)
2. sectionMatch = findMatches(sectionTitle, terms)
3. coverage    = |contentMatch.matchedTerms| / |terms|                ∈ [0,1]
4. section     = |sectionMatch.matchedTerms| / |terms|                ∈ [0,1]
5. phrase      = phraseScore(content, terms)                          ∈ [0,1]
6. maxFullText = maximum ftScore among all candidates (0 if none)
7. fullText    = maxFullText > 0 ? max(0, ftScore) / maxFullText : 0  ∈ [0,1]
```

**Formula (normal FULLTEXT path, `maxFullText > 0`):**

```
score = 100 × ( 0.45 × fullText  +  0.30 × coverage  +  0.15 × phrase  +  0.10 × section )
```

**Formula (LIKE fallback, `maxFullText == 0`; full-text weight removed and the rest rescaled):**

```
score = 100 × ( 0.30 × coverage + 0.15 × phrase + 0.10 × section ) / (0.30 + 0.15 + 0.10)
      = 100 × ( 0.30 × coverage + 0.15 × phrase + 0.10 × section ) / 0.55
```

Constants in `PassageRanker`: `WEIGHT_FULL_TEXT = 0.45`, `WEIGHT_COVERAGE = 0.30`,
`WEIGHT_PHRASE = 0.15`, `WEIGHT_SECTION = 0.10`. Breakdown stored per passage (rounded to 4
decimals): `ScoreBreakdown(fullText, coverage, phrase, section)` — displayed in the tooltip
"Full-text relevance … · Term coverage … · Phrase proximity … · Section match …".

**Sorting (deterministic):** `score` descending → `coverage` descending → `section` descending →
`fullText` descending → `chunkIndex` ascending → `documentId` ascending. The first `maxResults`
(default 5) are returned.

### Worked examples (verified by `PassageRankerTest`)

| Example | ftScore | fullText | coverage | phrase | section | Score |
|---------|---------|----------|----------|--------|---------|-------|
| Query `database normalization`; content "Database normalization removes redundancy." section null; best candidate ft=1.0 | 1.0 | 1.0 | 1.0 (2/2) | 1.0 | 0.0 | 100×(0.45+0.30+0.15+0) = **90.0** |
| Same query; content "A database stores tables." section "Normalization"; ft=0.5 | 0.5 | 0.5 | 0.5 (1/2) | 0.0 | 0.5 (1/2) | 100×(0.225+0.15+0+0.05) = **42.5** |
| Query `AI` (LIKE fallback, ft=0); content "AI systems learn from data." | 0 | 0 | 1.0 | 1.0 | 0.0 | 100×(0.30+0.15)/0.55 = **81.8182** |

### Real observed result (smoke test + E2E, "What is database normalization?")

* FAQ #1 exact match score **1.0**.
* Passage #1 (CS301 PDF, Page 1, chunk 2): `score 90.0`, breakdown `[ft=1.00 cov=1.00 phr=1.00 sec=0.00]`,
  6 highlighted words; citations "CS301 Lecture Notes - Database Systems", "Page 1 · Chunk 2".
* Passages #2–#5 scored 15.8–16.6 (matched only "database").
* Search duration observed: 3–84 ms on the sample corpus.

### Why these weights?

* 0.45 **full-text** — MySQL's inverted-index relevance reflects term rarity (IDF) and frequency across
  the whole corpus; it is the strongest single signal.
* 0.30 **coverage** — rewards passages that contain *all* the student's terms rather than just one;
  this fixed ranking quality (a passage with both terms beats one with only one, even if MySQL scored
  the single-term one similarly).
* 0.15 **phrase** — rewards query terms appearing next to each other in the right order
  ("round robin", "separate chaining", "database normalization").
* 0.10 **section** — small boost when the query terms appear in a real heading (DOCX/MD).
* When MySQL FULLTEXT is unavailable (LIKE fallback), the full-text weight is meaningless and the
  other three are rescaled so the maximum stays 100.

---

## 9.5 FAQ matching (`faq/FaqMatcher.java`)

Active FAQs are loaded once with `FaqRepository.findActiveWithDetails()` (ordered by `priority DESC,
id ASC`, with course and document fetched). For a query with distinct content terms **Q**:

1. **Scope filter (CR-5B, strict since 22 Dec 2026):** if a course filter is applied
   (`courseId != null`), skip every FAQ whose `course` is `null` or belongs to a *different*
   course — **only active FAQs of the selected course are eligible**. Without a course filter all
   active FAQs, including general (course-less) ones, are eligible. This matches the official
   CR-5B wording "仅在该课程对应文档片段与 FAQ 中召回".
2. **FAQ question terms F** = `QueryAnalyzer.contentTerms(question)` (same tokeniser + stopword list).
3. `matched = Q ∩ F`; `precision = |matched| / |Q|`;
   `recall = |matched| / |F|`;
   `f1 = 2·precision·recall / (precision + recall)` (0 if both are 0).
4. **Keyword terms K** = `contentTerms(keywords)` (comma-separated synonyms/abbreviations).
   `keywordMatched` = query terms `q` for which some `k ∈ K` satisfies
   `tokenMatches(q, k) || tokenMatches(k, q)`. `keywordHit = !keywordMatched.isEmpty()`.
5. **Acceptance rules** (any one suffices):

| Rule | Condition | Score contribution |
|------|-----------|--------------------|
| **exact** | Q and F are the same set | 1.0 |
| **substantial overlap** | `|matched| ≥ 2` AND `precision ≥ 0.5` AND `recall ≥ 0.5` | F1 |
| **single-term query** | `|Q| = 1` AND `|matched| = 1` AND `recall ≥ 1/3` (the question has at most 3 content terms) | F1 |
| **keyword-assisted** | `keywordHit` AND `|matched| + |keywordMatched| ≥ max(1, ceil(0.5·|Q|))` | `max(F1, 0.6)` |

6. **Final score** = maximum of the contributions of all rules that hold. If no rule holds → not a match.
7. Sort matches by `score` descending → `faq.priority` descending → `faq.id` ascending;
   return at most **`MAX_MATCHES = 3`**.

### Worked examples (verified by `FaqMatcherTest`, 10 tests)

| Query | FAQ question | matched / P / R | Rule | Score |
|-------|--------------|-----------------|------|-------|
| "What is database normalization?" | "What is database normalization?" (F = {database, normalization}) | 2/2, P=1, R=1 | exact | 1.0 |
| "explain primary key" (Q = {primary, key}) | "What is the difference between a primary key and a foreign key?" (F = {difference, primary, key, foreign}) | 2/4, P=1.0, R=0.5, F1=0.6667 | overlap | 0.6667 |
| "normalization" (Q = {normalization}) | "What is database normalization?" (F = {database, normalization}) | 1/2, R=0.5, F1=0.6667 | single-term | 0.6667 |
| "what is 1NF" (Q = {1nf}) | same FAQ, keywords "normalisation, 1NF, 2NF, 3NF, BCNF" | matched 0, keywordMatched 1 | keyword | 0.6 |
| "What is database normalization?" | "What is the difference between verification and validation…" | 0 | none → rejected | — |
| "What is a deadlock?" | "What is a deadlock in a database transaction?" (F = {deadlock, database, transaction}) | 1/3, R = 1/3 | single-term (recall ≥ 1/3) | F1 = 0.5 (0.6 if keyword "deadlock" present) |

**Design guarantee:** FAQ matches never replace document results. `SearchService` returns both lists
and `answerMode ∈ { FAQ_AND_PASSAGES, FAQ_ONLY, PASSAGES_ONLY, NO_RESULTS }`. The strict thresholds
are why the verification/validation FAQ is *not* shown for a normalization question.

---

## 9.6 `SearchService` orchestration and response building

`@Transactional public SearchResponse search(SearchRequest request)`:

1. `startedNanos = System.nanoTime()`; `principal = currentUser.require()`.
2. `analysis = queryAnalyzer.analyze(request.query())` — validation errors (400) happen here
   before anything is saved.
3. If `request.courseId() != null`: `courseRepository.findById(...)` or 400 `INVALID_COURSE_FILTER`
   "Selected course does not exist".
4. `faqMatches = faqMatcher.match(analysis, request.courseId())`;
   `ranked = passageRetriever.retrieve(analysis, request.courseId())`.
5. `durationMs = (nanoTime − started) / 1_000_000`.
6. Persist `QueryHistory` (see §9.7), then one `QueryResultPassage` per ranked passage:
   `rank = 1..N`, `score` rounded to 2 decimals, `matched_terms` comma-joined, `passage_text` =
   chunk content, snapshots of title/courseCode/sectionTitle/pageStart/pageEnd/chunkIndex; chunk
   and document are JPA references (`getReferenceById`). `saveAll`.
7. Build `FaqMatchResult`s (id, question, answer, score, courseId/name, documentId/title, matched
   terms) and `PassageResult`s (rank, chunkId, documentId, documentTitle, courseId, courseCode,
   courseName, sectionTitle, pageStart, pageEnd, chunkIndex, content, highlights, score, breakdown,
   matchedTerms, sourceAvailable = true).
8. `answerMode` computed from the two lists; return `SearchResponse(query, normalizedQuery, terms,
   faqMatches, passages, totalPassages, answerMode, historyId, durationMs)`.

`SearchRequest` (record): `@NotBlank @Size(max = 500) String query`, `Long courseId` (optional).
A blank query fails Bean Validation → 400 `VALIDATION_FAILED` with `fieldErrors.query`.

---

## 10. Query History Storage and Retrieval

### 10.1 What is saved at search time (`SearchService.search`)

`new QueryHistory(user, analysis.rawQuery(), analysis.normalizedQuery(), courseFilter,
courseNameSnapshot, faqMatchCount, topFaq, topFaqQuestion, topFaqAnswer, durationMs)`
then `history.setResultCount(ranked.size())` → `historyRepository.save(history)`.

| Column | Source at query time |
|--------|----------------------|
| `user_id` | logged-in principal (`userRepository.getReferenceById(principal.getId())`) |
| `query_text` | `analysis.rawQuery()` (trimmed, as typed) |
| `normalized_query` | `analysis.normalizedQuery()` (content terms joined) |
| `course_id` | validated filter course or NULL |
| `course_name_snapshot` | `course.code + " - " + course.name` truncated to 200 (NULL without filter) |
| `result_count` | number of ranked passages stored |
| `faq_match_count` | number of FAQ matches |
| `top_faq_id` / `top_faq_question` / `top_faq_answer` | first FAQ match + snapshot of its question and answer (NULL if none) |
| `duration_ms` | elapsed time |
| `created_at` | `@PrePersist` Instant.now() (stored UTC) |

For each passage (rank 1…N):

| Column | Source |
|--------|--------|
| `query_history_id` | saved history row |
| `chunk_id` / `document_id` | JPA references to the source chunk/document |
| `rank_position`, `score`, `matched_terms` | ranking result |
| `passage_text` | chunk content snapshot |
| `document_title_snapshot`, `course_code_snapshot`, `section_title_snapshot`, `page_start_snapshot`, `page_end_snapshot`, `chunk_index_snapshot` | values from the search row |

**Why snapshots?** So history shows what the student actually saw, even if the instructor later
edits the FAQ, reprocesses the document, deletes the document, or deletes the FAQ/course. When a
source is deleted the FK becomes NULL (ON DELETE SET NULL) and the API reports `sourceAvailable = false`.

### 10.2 History endpoints (`HistoryController` / `HistoryService`)

| Endpoint | Behaviour |
|----------|-----------|
| `GET /api/history?page=0&size=10&courseId=` | If `courseId != null`: validate `courseRepository.existsById(courseId)` → else **400 `INVALID_COURSE_FILTER`**; then `findByUserIdOrderByCreatedAtDesc(...)` (no filter) or **`findByUserIdAndCourseIdOrderByCreatedAtDesc(currentUser.id(), courseId, ...)` (CR-5B)** with `PageRequest.of(page, clamp(size,1,50))`. Feedback flags for the page's entries are loaded in one query (`findByQueryHistoryIdIn`) → `PageResponse<HistorySummary>` (id, queryText, courseName, resultCount, faqMatchCount, topFaqQuestion, **feedbackHelpful** (true/false/null), durationMs, createdAt) |
| `GET /api/history/{id}` | `findWithDetailsById` (JOIN FETCH user, course) → 404 if absent → **403 if `history.user.id ≠ currentUser.id`** ("You can only view your own query history") → loads passages ordered by rank → `TopFaqSnapshot(faqId or null, question, answer, faqStillExists = topFaq != null)` → each `HistoryPassage` re-highlights the saved text with `highlightService.analyzeMatch(passageText, savedMatchedTerms)` and sets `sourceAvailable = passage.getDocument() != null` → **`feedback`** = `FeedbackResponse` of the entry's rating or `null` (CR-5A) |
| `PUT /api/history/{id}/feedback` | **CR-5A (added 21 Dec 2026).** Body `FeedbackRequest(helpful @NotNull, comment @Size(max=500))`. `findOwned(id)` (404 unknown, 403 not owner) → `trimToNull(comment)` → `findByQueryHistoryId(id)`: absent → `new AnswerFeedback(history, history.getUser(), helpful, comment)`; present → update `helpful` and `comment` on the same row → save → `FeedbackResponse(id, queryHistoryId, helpful, comment, createdAt, updatedAt)`. `@Transactional`. Tested by `FeedbackIntegrationTest` (4 tests) |
| `DELETE /api/history/{id}` | `findOwned(id)` (same 404/403 rules) → `historyRepository.delete(history)`; passages **and the feedback row** are removed by `ON DELETE CASCADE` (`fk_passages_history`, `fk_feedback_history`) |

### 10.3 Aggregated analytics for administrators (`AdminStatsService` + `QueryHistoryRepository`)

* `findPopularQueries(PageRequest.of(0, 10))` — JPQL constructor expression into `PopularQueryRow`:
  ```jpql
  SELECT new com.campus.courseqa.knowledge.PopularQueryRow(
      h.normalizedQuery, MIN(h.queryText), COUNT(h),
      SUM(CASE WHEN h.resultCount = 0 AND h.faqMatchCount = 0 THEN 1L ELSE 0L END),
      MAX(h.createdAt))
  FROM QueryHistory h
  GROUP BY h.normalizedQuery
  ORDER BY COUNT(h) DESC, MAX(h.createdAt) DESC
  ```
* `findUnansweredQueries(PageRequest.of(0, 10))` — same with
  `WHERE h.resultCount = 0 AND h.faqMatchCount = 0` (knowledge gaps: questions with neither FAQ
  nor passage).
* `countByResultCountAndFaqMatchCount(0, 0)` → `noResultQueries`;
  `countByCreatedAtAfter(Instant.now().minus(7, ChronoUnit.DAYS))` → `queriesLast7Days`;
  `count()` → `totalQueries`.
* Returned in `GET /api/admin/stats` as `topQueries`, `unansweredQueries`, `totalQueries`,
  `noResultQueries`, `queriesLast7Days`. **No student identity is exposed** — only the first query
  text, counts and last-asked timestamp.
* **CR-5A feedback analytics (added 21 Dec 2026):** `feedbackRepository.countByHelpful(true)` →
  `helpfulFeedbackCount`; `countByHelpful(false)` → `notHelpfulFeedbackCount`;
  `findTop5ByOrderByUpdatedAtDesc()` → `recentFeedback` list of
  `RecentFeedback(queryText, helpful, comment, createdAt)` where the timestamp is the feedback's
  `updatedAt`. Again **no user id or name** is included — the administrator sees the rated question
  text, the rating, the optional comment and the time.

### 10.4 Privacy proof (tests)

`SearchAndHistoryIntegrationTest.queryHistoryIsPrivateToItsOwner`: student1 searches → historyId;
student2 `GET /api/history/{id}` → 403; student2 `DELETE` → 403; student2 list → `totalElements 0`;
student1 list → 1 entry; detail → passages re-highlighted and ordered; student1 delete → 204;
subsequent GET → 404. Deleting a document or FAQ leaves history readable (other tests in the same
class, and MAN-20).

**CR-5A/CR-5B privacy proof (added 21 Dec 2026):**
* `FeedbackIntegrationTest.feedbackRequiresOwnershipAndValidBody`: student2 tries to rate student1's
  history entry → **403**; unknown entry → 404; missing `helpful` → 400 with `fieldErrors.helpful`;
  comment > 500 chars → 400 with `fieldErrors.comment`.
* `FeedbackIntegrationTest.adminStatsIncludeFeedbackCountsAndRecentComments`: the JSON of
  `recentFeedback` contains only `queryText`, `helpful`, `comment`, `createdAt` — the test asserts
  there is no `userId` or `username` key.
* `SearchAndHistoryIntegrationTest.courseScopedHistoryFilteringReturnsOnlyMatchingEntries`:
  student2 filtering by course 4 sees `totalElements 0` — the caller id always comes from the JWT,
  never from a parameter.

---

## 11. Mid-Term Change Requests CR-5A and CR-5B — Implementation Walkthrough

> First implemented on 21 December 2026 from the change-request titles; **on 22 December 2026 the
> instructor's official Mid-Term Change document was read verbatim** and the implementation was
> verified/corrected: the **CR-5A instructor flow** (Low-Satisfaction Questions → Convert to
> official FAQ) was added and **CR-5B was made strict** (general FAQs excluded under a course
> filter). Full records with per-clause verification tables:
> `docs/04-change-requests/CR-5A-answer-feedback.md` §8 and `CR-5B-course-scoped-filtering.md` §8.

### 11.1 CR-5A — Answer Feedback

**Files**

| File | Role |
|------|------|
| `knowledge/AnswerFeedback.java` | JPA entity → `answer_feedback`. `@ManyToOne(LAZY, optional=false)` to `QueryHistory` (`query_history_id`, nullable=false, unique=true) and `User` (`user_id`). Fields `boolean helpful`, `String comment` (≤ 500), `createdAt`/`updatedAt` via `@PrePersist`/`@PreUpdate`. Constructor `(QueryHistory, User, boolean, String)`; setters only for `helpful` and `comment` — the owner of a rating never changes |
| `knowledge/AnswerFeedbackRepository.java` | `findByQueryHistoryId(Long)`, `findByQueryHistoryIdIn(Collection<Long>)`, `countByHelpful(boolean)`, `findTop5ByOrderByUpdatedAtDesc()` |
| `knowledge/FeedbackDtos.java` | `FeedbackRequest(@NotNull Boolean helpful, @Size(max=500) String comment)`; `FeedbackResponse(Long id, Long queryHistoryId, boolean helpful, String comment, Instant createdAt, Instant updatedAt)` with `from(AnswerFeedback)` |
| `knowledge/HistoryDtos.java` | `HistorySummary` gains `Boolean feedbackHelpful`; `HistoryDetail` gains `FeedbackDtos.FeedbackResponse feedback` |
| `knowledge/HistoryService.java` | `submitFeedback(historyId, request)` (shown below); `listMine` loads flags in one `findByQueryHistoryIdIn` query; `getMine` maps `feedbackRepository.findByQueryHistoryId(id)` to `FeedbackResponse` or `null`; `trimToNull` helper |
| `knowledge/HistoryController.java` | `PUT /api/history/{id}/feedback` → `@Valid @RequestBody FeedbackRequest` → `FeedbackResponse` (any authenticated user; ownership enforced in the service) |
| `admin/AdminDtos.java` | `RecentFeedback(String queryText, boolean helpful, String comment, Instant createdAt)`; `AdminStatsResponse` gains `long helpfulFeedbackCount`, `long notHelpfulFeedbackCount`, `List<RecentFeedback> recentFeedback` |
| `admin/AdminStatsService.java` | injects `AnswerFeedbackRepository`; builds `recentFeedback` from `findTop5ByOrderByUpdatedAtDesc()` using `feedback.getQueryHistory().getQueryText()` and `getUpdatedAt()`; counts via `countByHelpful(true/false)` |

**The method to be able to write live:**

```java
@Transactional
public FeedbackResponse submitFeedback(Long historyId, FeedbackRequest request) {
    QueryHistory history = findOwned(historyId);              // 404 unknown / 403 not the owner
    String comment = trimToNull(request.comment());           // null, "  " -> null
    AnswerFeedback feedback = feedbackRepository.findByQueryHistoryId(historyId).orElse(null);
    if (feedback == null) {
        feedback = new AnswerFeedback(history, history.getUser(), request.helpful(), comment);
    } else {
        feedback.setHelpful(request.helpful());
        feedback.setComment(comment);
    }
    return FeedbackResponse.from(feedbackRepository.save(feedback));
}
```

**Database:** new table `answer_feedback` with `UNIQUE(query_history_id)`, two `ON DELETE CASCADE`
foreign keys, indexes `idx_feedback_user`, `idx_feedback_helpful`; migration file
`database/migrations/CR-5A_answer_feedback.sql` (tested on a populated database).

**Frontend:** `historyApi.submitFeedback(id, data)` → `PUT /history/{id}/feedback`;
`StudentSearchView.vue` feedback card (optional comment, Helpful / Not helpful, saved state,
"Change feedback"); `HistoryView.vue` Feedback column and drawer block; `AdminDashboard.vue`
"Answer feedback" stat card + "Recent answer feedback" table.

#### 11.1.1 Instructor side — Low-Satisfaction Questions → Convert to official FAQ (official document, added 22 Dec 2026)

**Files**

| File | Role |
|------|------|
| `knowledge/LowSatisfactionDtos.java` | `LowSatisfactionReport(totalQuestions, totalNotHelpful, totalHelpful, items)` and `LowSatisfactionItem(courseId, courseCode, courseName, queryText, normalizedQuery, suggestedKeywords, notHelpfulCount, helpfulCount, lastFeedbackAt, latestComment, faqExists, faqId, faqQuestion, faqActive)` — no student identity |
| `knowledge/LowSatisfactionService.java` | `list(Long courseId)` (`@Transactional(readOnly = true)`): role check (INSTRUCTOR/ADMIN; student → 403); instructor owns only rows whose `query_history.course` is one of the courses from `courseRepository.findByInstructorIdWithDetails` ("All courses" rows admin-only); explicit `courseId`: unknown → 400 `INVALID_COURSE_FILTER`, another instructor's → 403; loads `AnswerFeedbackRepository.findAllWithHistoryAndCourse()` (ORDER BY `updatedAt DESC, id DESC`), groups by `(courseId, normalizedQuery)`, keeps groups with `notHelpful ≥ 1`, computes counts, `lastFeedbackAt`, latest non-blank Not-helpful comment, `suggestedKeywords` (normalised terms joined by ", ") and `faqExists`/`faqId`/`faqQuestion`/`faqActive` via `FaqQuestionNormalizer.normalize(queryText)` looked up in existing FAQs of the same scope; sorts by Not-helpful count desc → last feedback desc → question; returns totals |
| `knowledge/LowSatisfactionController.java` | `GET /api/instructor/low-satisfaction?courseId=` — `@PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")` → `LowSatisfactionReport` |
| `knowledge/AnswerFeedbackRepository.java` | new `@Query("SELECT f FROM AnswerFeedback f JOIN FETCH f.queryHistory h LEFT JOIN FETCH h.course ORDER BY f.updatedAt DESC, f.id DESC") List<AnswerFeedback> findAllWithHistoryAndCourse()` |
| `faq/FaqQuestionNormalizer.java` | `normalize(question)`: NFKC → lower-case → `[^\p{L}\p{N}]+` replaced by one space → trim (`"What is a composite key?"` = `"  what is a COMPOSITE   key "`) |
| `faq/FaqService.java` | `requireUniqueQuestion(question, courseId, excludeId)` called in `create` and `update` → 409 `ConflictException("An FAQ with this question already exists for this course (FAQ #id)")` / `"... as a general FAQ (FAQ #id)"`; same question in another course allowed; the FAQ being edited is excluded from its own check; converting uses the normal `POST /api/faqs` |

**The flow in one paragraph.** `LowSatisfactionService` answers "which questions of my courses did
students find unhelpful, and how often?" and tells the page whether an FAQ already exists.
`LowSatisfactionView.vue` renders stat cards, a course filter and the table; **Convert to FAQ**
opens the dialog prefilled by `utils/faqPrefill.js` (`question = item.queryText`,
`keywords = item.suggestedKeywords`, `courseId = item.courseId`, `priority = 10`, `active = true`,
`answer = ''`, `documentId = null`). The instructor writes and reviews the official answer; Save
calls `faqApi.create` → `POST /api/faqs` → `FaqService.create` (ownership via `resolveCourse`,
validation, `requireUniqueQuestion`). On success the list reloads: `faqExists = true`, the row shows
`FAQ #id` and the button becomes "Open FAQ Management". The new active FAQ is then matched by
`FaqMatcher` for the same question — under the CR-5B strict rule only when the matching course is
selected.

### 11.2 CR-5B — Course-Scoped Filtering

**Backend files**

| File | Change |
|------|--------|
| `knowledge/QueryHistoryRepository.java` | `Page<QueryHistory> findByUserIdAndCourseIdOrderByCreatedAtDesc(Long userId, Long courseId, Pageable pageable)` — derived Spring Data query: `WHERE user_id = ? AND course_id = ? ORDER BY created_at DESC` |
| `knowledge/HistoryService.java` | `listMine(int page, int size, Long courseId)` — validates the course (`existsById` → `BadRequestException("INVALID_COURSE_FILTER", "Selected course does not exist")`), chooses filtered or unfiltered repository call; user id always `currentUser.id()` |
| `knowledge/HistoryController.java` | `@RequestParam(required = false) Long courseId` on `GET /api/history` |
| `faq/FaqService.java` | `listActive(courseId, documentId)` asks `courseRepository.existsById(courseId)` when `courseId != null` → same `400 INVALID_COURSE_FILTER`; **strict filter (22 Dec):** `courseId == null || (faq.course != null && faq.course.id.equals(courseId))` — only that course's active FAQs (general FAQs only without a filter) |
| `faq/FaqMatcher.java` | **strict scope (22 Dec):** `if (courseId != null && (faq.getCourse() == null || !faq.getCourse().getId().equals(courseId))) continue;` — general and other-course FAQs are not recalled under a course filter |
| `knowledge/KnowledgeChunkRepository.java` | (unchanged, verified) `AND d.course_id = :courseId` in both FULLTEXT and LIKE candidate queries, READY documents only |

**Frontend files:** `HistoryView.vue` — "Filter by course" `el-select` (`courseFilter`) calls
`historyApi.list({ page, size, courseId })` and resets to page 1; new
`views/student/FaqBrowseView.vue` — loads `faqApi.listActive({ courseId })`, local keyword filter,
course selector (strict: a chosen course shows only its FAQs); route `/faqs` in `router/index.js`
(`meta.roles: ALL_ROLES`); menu item **Course FAQs** for STUDENT in `layouts/MainLayout.vue`.
**22 Dec:** `StudentSearchView.vue` course dropdown groups courses by **document category**
(`el-option-group` over `course.categoryName`) with a hint explaining that choosing a course limits
the search to that course's FAQs and passages and that general FAQs are not recalled.

**Why no database change:** the applied course filter was already stored in
`query_history.course_id` (indexed by `idx_history_course`), and FAQ scope in `faqs.course_id`.
Filtering therefore uses the existing schema and survives course deletion via `ON DELETE SET NULL`
(a deleted course turns the old entries into unfiltered history instead of deleting them).

**Tests (updated 22 Dec to strict):** `SearchAndHistoryIntegrationTest.courseScopedHistoryFilteringReturnsOnlyMatchingEntries`
(1 filtered result with course name DS310, 2 unfiltered, unknown course 400, student2 → 0);
new `SearchAndHistoryIntegrationTest.courseFilterDoesNotRecallGeneralFaqs` (general FAQ 5 matches
without a filter; absent with `courseId=1`; passages all CS301);
`FaqIntegrationTest.activeFaqsCanBeScopedToACourse` (course 1 → FAQs **1,2**; course 3 → FAQ **4**;
unfiltered → all 5 incl. general 5; unknown → 400);
`FaqMatcherTest.generalFaqIsExcludedByACourseFilterAndMatchedWithoutOne`;
`LowSatisfactionIntegrationTest` (converted CS305 FAQ not recalled with `courseId=1`);
E2E checks 9, 15, 16, 17, 23 (total 28).
