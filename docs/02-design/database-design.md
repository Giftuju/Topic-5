# Database Design — CourseQ

**Database:** `course_qa` (MySQL 8.4 LTS, InnoDB, `utf8mb4` / `utf8mb4_0900_ai_ci`)
**Source of truth:** `database/init.sql` (schema + seeds, **9 tables / 16 foreign keys**) and `database/init-test.sql` (test schema).
**Upgrade script for existing databases:** `database/migrations/CR-5A_answer_feedback.sql`.
**ORM mapping:** JPA/Hibernate entities validated at startup (`ddl-auto: validate`).
**Editable diagram (added 24 Dec 2026):** `docs/02-design/CourseQ-ERD.drawio` (draw.io / diagrams.net) with PNG preview `docs/02-design/CourseQ-ERD.png`; the Mermaid ERD below is the text source embedded in this document.

---

## 1. Entity Relationship Diagram (ERD)

```mermaid
erDiagram
    USERS ||--o{ COURSES : "instructs (instructor_id)"
    USERS ||--o{ COURSE_DOCUMENTS : "uploads (uploaded_by)"
    USERS ||--o{ FAQS : "creates (created_by)"
    USERS ||--o{ QUERY_HISTORY : "asks (user_id)"
    USERS ||--o{ ANSWER_FEEDBACK : "gives (user_id)"

    COURSE_CATEGORIES ||--o{ COURSES : "groups (category_id)"

    COURSES ||--o{ COURSE_DOCUMENTS : "contains (course_id)"
    COURSES ||--o{ FAQS : "scopes (course_id, nullable)"
    COURSES ||--o{ QUERY_HISTORY : "filter (course_id, nullable)"

    COURSE_DOCUMENTS ||--o{ KNOWLEDGE_CHUNKS : "split into (document_id)"
    COURSE_DOCUMENTS ||--o{ FAQS : "linked material (document_id, nullable)"
    COURSE_DOCUMENTS ||--o{ QUERY_RESULT_PASSAGES : "source (document_id, nullable)"

    KNOWLEDGE_CHUNKS ||--o{ QUERY_RESULT_PASSAGES : "cited by (chunk_id, nullable)"
    FAQS ||--o{ QUERY_HISTORY : "top_faq_id (nullable)"

    QUERY_HISTORY ||--|{ QUERY_RESULT_PASSAGES : "records (query_history_id)"
    QUERY_HISTORY ||--o| ANSWER_FEEDBACK : "rated by (query_history_id, unique)"

    USERS {
        BIGINT id PK
        VARCHAR username UK "unique, 50"
        VARCHAR email UK "unique, 120"
        VARCHAR password_hash "BCrypt, 100"
        VARCHAR full_name "100"
        VARCHAR role "CHECK STUDENT|INSTRUCTOR|ADMIN"
        TINYINT active "1 = enabled"
        DATETIME created_at
        DATETIME updated_at
    }
    COURSE_CATEGORIES {
        BIGINT id PK
        VARCHAR name UK "unique, 100"
        VARCHAR description "500, null"
        DATETIME created_at
        DATETIME updated_at
    }
    COURSES {
        BIGINT id PK
        VARCHAR code UK "unique, 20"
        VARCHAR name "150"
        VARCHAR description "1000, null"
        BIGINT category_id FK "RESTRICT"
        BIGINT instructor_id FK "RESTRICT"
        DATETIME created_at
        DATETIME updated_at
    }
    COURSE_DOCUMENTS {
        BIGINT id PK
        BIGINT course_id FK "RESTRICT"
        BIGINT uploaded_by FK "RESTRICT"
        VARCHAR title "200"
        VARCHAR description "1000, null"
        VARCHAR original_filename "255 display only"
        VARCHAR stored_filename UK "UUID.ext on disk"
        VARCHAR file_extension "pdf|docx|txt|md"
        VARCHAR content_type "100, null"
        BIGINT file_size "bytes > 0"
        VARCHAR status "UPLOADED|PROCESSING|READY|FAILED"
        VARCHAR error_message "1000, null"
        INT chunk_count
        INT extracted_char_count
        DATETIME processed_at "null"
        DATETIME created_at
        DATETIME updated_at
    }
    KNOWLEDGE_CHUNKS {
        BIGINT id PK
        BIGINT document_id FK "CASCADE"
        INT chunk_index "unique per document"
        VARCHAR section_title "255, null"
        INT page_start "PDF only, null otherwise"
        INT page_end "PDF only, null otherwise"
        INT char_start
        INT char_end
        INT word_count
        TEXT content "FULLTEXT with section_title"
        DATETIME created_at
    }
    FAQS {
        BIGINT id PK
        BIGINT course_id FK "CASCADE, null = general"
        BIGINT document_id FK "SET NULL, null"
        VARCHAR question "500"
        TEXT answer
        VARCHAR keywords "500, null"
        INT priority "default 0"
        TINYINT active "default 1"
        BIGINT created_by FK "RESTRICT"
        DATETIME created_at
        DATETIME updated_at
    }
    QUERY_HISTORY {
        BIGINT id PK
        BIGINT user_id FK "CASCADE"
        VARCHAR query_text "500 raw"
        VARCHAR normalized_query "500 content terms"
        BIGINT course_id FK "SET NULL, null"
        VARCHAR course_name_snapshot "200, null"
        INT result_count
        INT faq_match_count
        BIGINT top_faq_id FK "SET NULL, null"
        VARCHAR top_faq_question "500 snapshot, null"
        TEXT top_faq_answer "snapshot, null"
        INT duration_ms
        DATETIME created_at
    }
    QUERY_RESULT_PASSAGES {
        BIGINT id PK
        BIGINT query_history_id FK "CASCADE"
        BIGINT chunk_id FK "SET NULL, null"
        BIGINT document_id FK "SET NULL, null"
        INT rank_position "unique with history"
        DOUBLE score
        VARCHAR matched_terms "500 comma list"
        TEXT passage_text "snapshot"
        VARCHAR document_title_snapshot "200"
        VARCHAR course_code_snapshot "20, null"
        VARCHAR section_title_snapshot "255, null"
        INT page_start_snapshot "null"
        INT page_end_snapshot "null"
        INT chunk_index_snapshot "null"
    }
    ANSWER_FEEDBACK {
        BIGINT id PK
        BIGINT query_history_id FK "UNIQUE, CASCADE"
        BIGINT user_id FK "CASCADE"
        TINYINT helpful "1 = helpful, 0 = not helpful"
        VARCHAR comment "500, null"
        DATETIME created_at
        DATETIME updated_at
    }
```

---

## 2. Why Each Table Exists

| # | Table | Purpose | Main relationships |
|---|-------|---------|--------------------|
| 1 | `users` | One row per person who can sign in; `role` decides what they may do; `active` disables an account without deleting history. | 1:N to `courses` (instructor), `course_documents` (uploader), `faqs` (creator), `query_history` (asker) |
| 2 | `course_categories` | Top-level grouping (e.g. Computer Science). | 1:N to `courses` (RESTRICT on delete) |
| 3 | `courses` | Individual course (e.g. CS301) with one category and one instructor. | N:1 to category & instructor; 1:N to documents, FAQs, query history filters |
| 4 | `course_documents` | Metadata + processing state of each uploaded file. The binary lives on disk as `stored_filename`. | N:1 to course & uploader; 1:N to chunks; 1:N (optional) to FAQs & history passages |
| 5 | `knowledge_chunks` | Searchable passages produced from a document, with location metadata and the FULLTEXT index. | N:1 to document (CASCADE); referenced by history passages (SET NULL) |
| 6 | `faqs` | Standard question/answer pairs, optionally scoped to a course and linked to a document. | N:1 to course (CASCADE), document (SET NULL), creator (RESTRICT); referenced by `query_history.top_faq_id` (SET NULL) |
| 7 | `query_history` | One row per executed search: raw + normalised query, filter, FAQ snapshot, counts, duration. | N:1 to user (CASCADE), course (SET NULL), top FAQ (SET NULL); 1:N to `query_result_passages` (CASCADE) |
| 8 | `query_result_passages` | Ranked result snapshot for each query; keeps the displayed text, title, course code and location even if the source is later deleted. | N:1 to history (CASCADE); nullable links to chunk and document (SET NULL) |
| 9 | `answer_feedback` | **CR-5A:** the student's optional rating (Helpful / Not helpful + comment) of the answer stored in one history entry. | 1:1 to `query_history` (UNIQUE FK, CASCADE); N:1 to `users` (CASCADE) |

Tables 1–8 were created for the official and refined requirements. **Table 9 (`answer_feedback`)
was added on 21 December 2026 for the instructor's mid-term change request CR-5A**; CR-5B
(course-scoped filtering) needed no schema change. Helper concepts (e.g. token tables) are
unnecessary because MySQL FULLTEXT provides the inverted index.

---

## 3. Column Notes (why these types and constraints)

### users
* `username` VARCHAR(50) UNIQUE and `email` VARCHAR(120) UNIQUE — login identifier and contact; the collation `_ai_ci` makes uniqueness case-insensitive ("Admin" = "admin"), so duplicates cannot be created with different casing (services also pre-check).
* `password_hash` VARCHAR(100) — BCrypt output is 60 characters; 100 leaves room for future algorithms.
* `role` VARCHAR(20) + `CHECK (role IN ('STUDENT','INSTRUCTOR','ADMIN'))` — JPA `@Enumerated(EnumType.STRING)`; the CHECK protects against bad manual SQL.
* `active` TINYINT(1) — Hibernate maps `boolean`; a disabled user cannot log in and existing tokens stop working because the JWT filter re-checks this column on every request.
* `created_at` / `updated_at` DATETIME(6) — set by JPA lifecycle callbacks (`@PrePersist`, `@PreUpdate`), stored in UTC (`hibernate.jdbc.time_zone=UTC`).

### course_categories
* `name` UNIQUE — prevents two "Data Science" categories; enforced both in service (`existsByNameIgnoreCase`) and database.

### courses
* `code` VARCHAR(20) UNIQUE — e.g. `CS301`; normalised to upper case in the service.
* `category_id` NOT NULL FK RESTRICT — a category in use cannot be deleted; a course must have a category.
* `instructor_id` NOT NULL FK RESTRICT — a user who is an instructor (validated in service); cannot delete a user who still instructs courses.

### course_documents
* `original_filename` — display/download name only. **Never** part of a disk path (path-traversal prevention).
* `stored_filename` UNIQUE — server-generated `UUID.ext`; the storage layer validates the exact pattern `uuid.(pdf|docx|txt|md)` and that the resolved path stays under the upload root.
* `status` + CHECK — four-state lifecycle; defaults to `UPLOADED`.
* `error_message` — human-friendly failure reason shown in the UI (e.g. scanned PDF).
* `chunk_count`, `extracted_char_count`, `processed_at` — denormalised processing summary so list views do not need to aggregate chunks; updated atomically with chunk replacement in one transaction.
* `CHECK (file_size > 0)` — empty files are rejected before insert anyway; the constraint is a second line of defence.

### knowledge_chunks
* `UNIQUE (document_id, chunk_index)` — deterministic order, prevents duplicate chunk numbers on reprocess.
* `section_title` — real heading (DOCX heading styles, Markdown `#`), NULL for PDF/TXT (not invented).
* `page_start` / `page_end` — real PDF page numbers from PDFBox; NULL for other formats.
* `char_start` / `char_end` — offsets in the normalised document text (provenance of the chunk).
* `content` TEXT + `FULLTEXT KEY ft_chunks_content (content, section_title)` — the inverted index used by `MATCH(...) AGAINST(... IN BOOLEAN MODE)`. Terms found in `section_title` raise MySQL's relevance score; the Java re-ranker adds an explicit section-match component.
* InnoDB FULLTEXT characteristics (verified experimentally): default minimum token length 3 (tokens like "AI" are not indexed → LIKE fallback), default stopwords ignored, no stemming (prefix `*` in the boolean query compensates), rows become visible to `MATCH` only after the writing transaction commits.

### faqs
* `course_id` NULL = general FAQ (admin only); `ON DELETE CASCADE` means deleting a course removes its FAQs (the service blocks deleting a course that still has FAQs, so this only happens through direct SQL).
* `document_id` NULL optional; `ON DELETE SET NULL` keeps the FAQ if its linked material is deleted. The service ensures the document belongs to the chosen course and blocks moving a linked document to another course.
* `keywords` — optional comma-separated synonyms/abbreviations used by `FaqMatcher` (e.g. "normalisation, 1NF, BCNF").
* `priority` — higher wins ties between equal FAQ match scores.
* `active` — inactive FAQs are hidden from students and never matched, but kept for editing.
* **Scope rules (CR-5B, 22 Dec 2026):** with a course filter active, only FAQs whose `course_id` equals that course are recalled/listed ("仅在该课程对应文档片段与 FAQ 中召回"). General FAQs (`course_id IS NULL`) are returned only when no course filter is used. `faqs.course_id` is indexed (`idx_faqs_course`).
* **Duplicate rule (CR-5A, 22 Dec 2026):** within one scope (same `course_id`, or general for administrators) a question may exist only once. Because the comparison normalises case/punctuation/whitespace in Java (`FaqQuestionNormalizer`), the rule is enforced in `FaqService.create/update` (409 `CONFLICT` naming the existing FAQ) rather than by a database unique index on `question`.

### query_history
* `query_text` — exactly what the student typed (trimmed); `normalized_query` — lower-case content terms joined by spaces, used as the grouping key for "most frequent questions" analytics.
* `course_id` (SET NULL) + `course_name_snapshot` — the applied filter stays readable if the course is deleted.
* `top_faq_id` (SET NULL) + `top_faq_question` / `top_faq_answer` snapshots — history shows the FAQ answer that was displayed at query time even if the FAQ is edited or deleted.
* `result_count`, `faq_match_count`, `duration_ms` — analytics and performance insight.
* Indexes: `(user_id, created_at)` for the personal history page, `normalized_query(191)` for grouping analytics, `course_id` for filters, `created_at` for "last 7 days".

### query_result_passages
* `UNIQUE (query_history_id, rank_position)` — one row per rank; ordering is deterministic.
* Snapshot columns (`passage_text`, `document_title_snapshot`, `course_code_snapshot`, `section_title_snapshot`, `page_*_snapshot`, `chunk_index_snapshot`) preserve the result after deletion or editing.
* `chunk_id` / `document_id` nullable with `ON DELETE SET NULL` — when the source disappears the API returns `sourceAvailable = false` while the text remains readable.
* `score`, `matched_terms` — allow re-highlighting and later analysis without re-running the search.

### answer_feedback (CR-5A, added 21 December 2026)
* `UNIQUE query_history_id` — a history entry can carry **at most one** rating. Rating again updates the same row (`helpful`, `comment`, `updated_at`) instead of inserting a duplicate.
* `helpful` TINYINT(1) NOT NULL — `1` = helpful, `0` = not helpful. A boolean was chosen deliberately: it is the simplest rating that answers "was this answer useful?" and is easy to aggregate.
* `comment` VARCHAR(500) NULL — optional free text; the service trims it and stores `NULL` for blank comments. It is rendered with Vue text interpolation (escaped, no `v-html`), so it cannot inject HTML.
* `user_id` — the student who owns the history entry (also present on `query_history`); stored so the table can be indexed and cascaded directly by user.
* `created_at` / `updated_at` — when the rating was first given and last changed; the admin dashboard shows the 5 most recently updated items.
* Indexes: `uk_feedback_history` (unique lookup by history entry), `idx_feedback_user` (per-student cascade), `idx_feedback_helpful` (counts for the admin dashboard).

---

## 4. Referential Actions Summary

| Child → Parent | Action | Why |
|----------------|--------|-----|
| `courses.category_id → course_categories` | RESTRICT | category in use cannot vanish |
| `courses.instructor_id → users` | RESTRICT | instructor owning courses cannot be deleted |
| `course_documents.course_id → courses` | RESTRICT | course with materials cannot vanish |
| `course_documents.uploaded_by → users` | RESTRICT | uploader of documents cannot be deleted |
| `knowledge_chunks.document_id → course_documents` | CASCADE | chunks have no meaning without their document |
| `faqs.course_id → courses` | CASCADE | course-specific FAQ follows its course (service blocks deletion while FAQs exist) |
| `faqs.document_id → course_documents` | SET NULL | FAQ survives deletion of linked material |
| `faqs.created_by → users` | RESTRICT | author of FAQs cannot be deleted |
| `query_history.user_id → users` | CASCADE | deleting a student removes their private history (service requires user to have no courses/docs/FAQs; history is personal data) |
| `query_history.course_id → courses` | SET NULL | history survives course deletion via snapshot |
| `query_history.top_faq_id → faqs` | SET NULL | history survives FAQ deletion via snapshot |
| `query_result_passages.query_history_id → query_history` | CASCADE | passages belong to one history entry |
| `query_result_passages.chunk_id → knowledge_chunks` | SET NULL | snapshot survives document/chunk deletion |
| `query_result_passages.document_id → course_documents` | SET NULL | snapshot survives document deletion |
| `answer_feedback.query_history_id → query_history` | CASCADE | a rating has no meaning without its history entry; deleting history (or a user, through `query_history.user_id`) removes its feedback |
| `answer_feedback.user_id → users` | CASCADE | ratings are the student's own data and disappear with the account |

**Totals: 16 foreign keys — 5 RESTRICT, 6 CASCADE, 5 SET NULL.**

---

## 5. Normalisation and Index Justification

* The schema is in **3NF/BCNF**: each table stores one kind of fact; the only deliberate duplication is the **history snapshot** set, which is intentional denormalisation to preserve historical truth (a history entry must show what the student saw, not what the data says later).
* Indexes exist for real access paths:
  * `users`: unique username/email (login, duplicate checks), `idx_users_role` (role filter).
  * `courses`: unique code, category & instructor indexes (JOIN + filters).
  * `course_documents`: `idx_documents_course`, `idx_documents_uploaded_by`, `idx_documents_status` (management lists, student catalogue), unique stored filename.
  * `knowledge_chunks`: unique `(document_id, chunk_index)`, `FULLTEXT (content, section_title)`.
  * `faqs`: `course_id`, `document_id`, `active`.
  * `query_history`: `(user_id, created_at)`, `created_at`, `normalized_query(191)`, `course_id`.
  * `query_result_passages`: unique `(query_history_id, rank_position)`, indexes on the two nullable FKs so SET NULL cascades do not scan the table.
  * `answer_feedback`: unique `query_history_id` (one rating per entry, direct lookup when listing history), `user_id` (cascade), `helpful` (counts).

---

## 6. Useful SQL (for verification and defence)

```sql
-- 1. Documents with processing summary
SELECT d.id, c.code AS course, d.title, d.status, d.chunk_count, d.extracted_char_count, d.error_message
FROM course_documents d JOIN courses c ON c.id = d.course_id
ORDER BY d.created_at DESC;

-- 2. How MySQL scores a query (stage 1 candidates)
SELECT c.id, d.title, MATCH(c.content, c.section_title) AGAINST ('normaliz* databas*' IN BOOLEAN MODE) AS ft_score
FROM knowledge_chunks c
JOIN course_documents d ON d.id = c.document_id
WHERE d.status = 'READY'
  AND MATCH(c.content, c.section_title) AGAINST ('normaliz* databas*' IN BOOLEAN MODE) > 0
ORDER BY ft_score DESC;

-- 3. Chunks with citations of one document
SELECT chunk_index, section_title, page_start, page_end, word_count
FROM knowledge_chunks WHERE document_id = ? ORDER BY chunk_index;

-- 4. A student's history with the FAQ snapshot (only their own rows)
SELECT id, query_text, result_count, faq_match_count, top_faq_question, created_at
FROM query_history WHERE user_id = ? ORDER BY created_at DESC LIMIT 10;

-- 5. Most frequent questions (anonymous aggregation for the admin dashboard)
SELECT normalized_query, MIN(query_text) AS example, COUNT(*) AS total,
       SUM(CASE WHEN result_count = 0 AND faq_match_count = 0 THEN 1 ELSE 0 END) AS no_result
FROM query_history GROUP BY normalized_query ORDER BY total DESC;

-- 6. History passages whose source was deleted (snapshot still readable)
SELECT h.query_text, p.rank_position, p.document_title_snapshot, LEFT(p.passage_text, 80) AS preview
FROM query_result_passages p JOIN query_history h ON h.id = p.query_history_id
WHERE p.document_id IS NULL;

-- 7. Index usage check
EXPLAIN SELECT c.id FROM knowledge_chunks c
WHERE MATCH(c.content, c.section_title) AGAINST ('hashing*' IN BOOLEAN MODE);

-- 8. (CR-5A) Feedback totals for the admin dashboard
SELECT helpful, COUNT(*) AS total FROM answer_feedback GROUP BY helpful;

-- 9. (CR-5A) Latest 5 feedback items (anonymous — no user id or name selected)
SELECT f.id, h.query_text, f.helpful, f.comment, f.updated_at
FROM answer_feedback f JOIN query_history h ON h.id = f.query_history_id
ORDER BY f.updated_at DESC LIMIT 5;

-- 10. (CR-5B) A student's history filtered by course
SELECT id, query_text, course_name_snapshot, created_at
FROM query_history WHERE user_id = 4 AND course_id = 4 ORDER BY created_at DESC;

-- 11. (CR-5A instructor view) Low-Satisfaction Questions per course + normalised query
SELECT h.course_id, h.normalized_query,
       SUM(CASE WHEN f.helpful = 0 THEN 1 ELSE 0 END) AS not_helpful,
       SUM(CASE WHEN f.helpful = 1 THEN 1 ELSE 0 END) AS helpful,
       MAX(f.updated_at) AS last_feedback_at
FROM answer_feedback f
JOIN query_history h ON h.id = f.query_history_id
GROUP BY h.course_id, h.normalized_query
HAVING not_helpful > 0
ORDER BY not_helpful DESC, last_feedback_at DESC;

-- 12. (CR-5B strict) FAQs of one course only (general FAQs are not included)
SELECT id, question, priority, active FROM faqs WHERE active = 1 AND course_id = 1 ORDER BY priority DESC, id ASC;
```

---

## 7. Data Integrity During Processing and Deletion

* **Upload:** file validated → stored → metadata row inserted (`UPLOADED`) → after commit, processing starts.
* **Processing (two/three short transactions via `TransactionTemplate`):**
  1. mark `PROCESSING` (committed so the UI can show it);
  2. extract/normalise/chunk in memory (no transaction held open);
  3. one transaction: delete old chunks → insert new chunks → mark `READY` with counts and timestamp; on failure: delete chunks → mark `FAILED` with reason.
  No state can exist where some chunks are written and the status says READY incorrectly.
* **Deletion:** chunks are bulk-deleted, then the document row; dependent passages/FAQs become NULL through FKs; the stored file is deleted **after commit** (no orphan rows pointing at already-deleted files; a failed file delete only leaves an unused file and is logged).
* **Reprocess:** only allowed when not `PROCESSING`; resets status to `UPLOADED` and re-runs the pipeline; old chunks are replaced atomically.
* **Feedback (CR-5A):** one rating per history entry enforced by `uk_feedback_history`; updating a rating changes the existing row inside one transaction; deleting a history entry (or the user) cascades to its feedback, so no orphan ratings can exist.
* **Low-Satisfaction Questions (CR-5A instructor view, 22 Dec 2026):** reads `answer_feedback` JOIN `query_history` (grouped by `course_id` + `normalized_query`, keeping groups with at least one `helpful = 0`), `faqs` (for the `faqExists` flag via the normalised question) and `courses` (ownership). No additional table or column is needed.

---

## 8. Schema Changes after the Mid-Term Change Requests (21 December 2026)

| Change | Schema impact | Where |
|--------|---------------|-------|
| **CR-5A** Answer feedback | New table `answer_feedback` (+2 foreign keys, 3 indexes) → **9 tables, 16 foreign keys** | `init.sql`, `init-test.sql`, `database/migrations/CR-5A_answer_feedback.sql` |
| **CR-5A** instructor Low-Satisfaction Questions + Convert to FAQ (22 Dec 2026) | **None** — aggregation reads `answer_feedback` + `query_history` + `courses` + `faqs`; conversion inserts a normal row in `faqs` | no migration needed |
| **CR-5B** Course-scoped filtering (strict from 22 Dec 2026) | None — reuses the existing indexed `query_history.course_id`, `faqs.course_id` and `courses.category_id` columns | `init.sql` unchanged |
| **Audit fix** UTC seed timestamps (22 Dec 2026) | None — `SET time_zone = '+00:00';` added to `database/init.sql` and `backend/src/test/resources/db/reset-test-data.sql` so rows inserted by SQL (`DEFAULT CURRENT_TIMESTAMP`) are stored in UTC like Hibernate writes | scripts changed; no table change |
| **Final verification** (23 Dec 2026) | None — fresh `mysql -u root < database/init.sql` re-applied: 9 tables, 16 foreign keys; seeded FAQ 1 `created_at` matched `UTC_TIMESTAMP()`; no DDL/DML code changes | scripts unchanged |

**Timestamp time zone (audit fix, 22 Dec 2026):** all `DATETIME(6)` columns are stored in UTC. Hibernate sets `hibernate.jdbc.time_zone=UTC`; the SQL scripts now begin with `SET time_zone = '+00:00';` so seeded rows written by `DEFAULT CURRENT_TIMESTAMP` are also UTC. Before this fix, SQL-seeded rows used the local +08 session time zone and appeared 8 hours ahead of rows written by the application (observed: seeded FAQ `created_at` 19:26 local vs application `updated_at` 12:06 UTC).

The migration was applied to the already-populated development database (4 documents present at
the time) before any data was reset; all existing rows were preserved and the new table was empty.
A fresh `mysql -u root < database/init.sql` creates the same 9-table structure.
