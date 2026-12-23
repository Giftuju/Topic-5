# 4. System Architecture, Database Tables and Entity Relationship Diagram

## 1. System Architecture Diagram

### 1.1 Component diagram (what talks to what)

```mermaid
flowchart TB
    subgraph Browser["Browser — Vue 3 SPA (Single Page Application)"]
        direction LR
        V["Views & Components\n(Element Plus)\nStudentSearchView · DocumentManagement · AdminDashboard …"]
        R["Vue Router 5\nroute guards by role"]
        P["Pinia auth store\nJWT + user + role"]
        A["Axios instance (src/api/http.js)\nbaseURL /api · Authorization: Bearer …\n401 → /login · errors normalised"]
        V --> R --> P --> A
    end

    subgraph DevServer["Vite dev server :5173 (development only)"]
        PX["Proxy: /api → http://localhost:8080"]
    end

    subgraph Backend["Spring Boot 4.2.1 · embedded Tomcat :8080"]
        direction TB
        F1["JwtAuthenticationFilter\n(verify signature/expiry,\nreload user from DB,\nset SecurityContext)"]
        F2["SecurityFilterChain\npublic: POST /api/auth/login, /error\neverything else: authenticated\n@PreAuthorize role checks on controllers"]
        C["Controllers (REST)\nAuth · User · Course · Document · Search · History · FAQ · Admin"]
        S["Services (business rules, ownership, @Transactional)\nAuthService · DocumentService · SearchService · FaqService · HistoryService ·\nCourseService · CourseCategoryService · UserService · AdminStatsService"]
        PJ["Document pipeline\nFileValidator → DocumentStorage → ExtractorRegistry →\n(Pdf | Docx | PlainText | Markdown)Extractor → TextNormalizer → DocumentChunker"]
        EX["documentTaskExecutor thread pool\n(core 2 · max 4 · queue 50 · prefix doc-proc-)"]
        REPO["Spring Data JPA repositories\n+ native FULLTEXT / LIKE queries"]
        SEC["SecurityConfig · JwtService · CustomUserDetailsService · CurrentUser"]
        ERR["GlobalExceptionHandler (@RestControllerAdvice)\n→ uniform ApiError JSON"]
        F1 --> F2 --> C --> S
        S --> REPO
        S --> PJ
        S -. "after commit (async)" .-> EX --> PJ
        F2 -.-> SEC
        C -. exceptions .-> ERR
    end

    DB[("MySQL 8.4 · course_qa\n9 InnoDB tables\nFULLTEXT ft_chunks_content")]
    FS[("Local disk\nbackend/data/uploads/\nUUID.ext files")]

    A -->|"HTTP JSON / multipart"| PX --> F1
    REPO -->|"JDBC"| DB
    PJ -->|"write / read files"| FS
    PJ -->|"chunks inserted in transaction"| DB
```

### 1.2 Layered request lifecycle (example: `POST /api/search`)

```
1. Browser        Axios POST /api/search   { "query": "What is database normalization?" }
                  Headers: Authorization: Bearer <JWT>, Content-Type: application/json
2. Vite proxy     forwards to http://localhost:8080/api/search
3. Filter chain   JwtAuthenticationFilter: verify HS256 signature + expiry → load user id from DB
                  → check active → set UserPrincipal (authority ROLE_STUDENT)
                  SecurityFilterChain: request is authenticated → continue
4. Dispatcher     Spring MVC maps POST /api/search → SearchController.search(@Valid @RequestBody SearchRequest)
                  Bean Validation checks @NotBlank and @Size(max = 500)
5. Controller     calls SearchService.search(request)   (no business logic in controller)
6. Service        @Transactional:
                    QueryAnalyzer.analyze → QueryAnalysis
                    course filter validated (if provided)
                    FaqMatcher.match → up to 3 FAQ matches
                    PassageRetriever.retrieve → KnowledgeChunkRepository native SQL (FULLTEXT)
                                              → PassageRanker.rank → top 5 ScoredPassage
                    QueryHistory + QueryResultPassage rows saved (snapshots)
7. Response       SearchResponse record → Jackson → JSON 200
8. Frontend       StudentSearchView renders FaqAnswerCard + PassageCard list;
                  HighlightText splits content using highlight offsets and wraps matches in <mark>
9. Failure path   any ApiException → GlobalExceptionHandler → ApiError JSON {timestamp,status,error,code,message,path,fieldErrors}
```

### 1.3 Architectural layers (packages)

| Layer | Packages | Responsibility rule |
|-------|----------|---------------------|
| Configuration | `config` | Security filter chain, typed `AppProperties`, thread pool |
| Security | `security` | JWT issuing/verification, principal, current-user helper |
| Web (REST) | `auth`, `user`, `course`, `document`, `knowledge`, `faq`, `admin` (`*Controller`) | HTTP mapping, `@Valid`, `@PreAuthorize`, return DTOs only |
| Business logic | same packages (`*Service`) | Ownership checks, scope rules, transactions, DTO mapping |
| Persistence | `*Repository`, entities | Spring Data derived queries, JPQL with `JOIN FETCH`, native FULLTEXT SQL |
| Document pipeline | `storage`, `extraction`, `document` | Validation, file storage, extractors, normalisation, chunking, processing state machine |
| Cross-cutting | `common` | `ApiError`, `PageResponse`, `GlobalExceptionHandler`, typed exceptions |

**Why this matters in the defence:** controllers never access repositories directly; entities are
never returned as JSON; transactions end in the service layer (`spring.jpa.open-in-view: false`).

### 1.4 Concurrency / background execution model

* `AsyncConfig` defines bean `documentTaskExecutor` (`ThreadPoolTaskExecutor`: core 2, max 4, queue 50,
  thread prefix `doc-proc-`, waits up to 30 s on shutdown).
* `DocumentProcessingDispatcher.dispatchAfterCommit(documentId)`:
  * if `app.processing.async = false` (used by tests) → `processingService.process(id)` runs inline;
  * otherwise, if a transaction is active → registers `TransactionSynchronization.afterCommit(...)`
    and submits `() -> processingService.process(id)` to the pool; if no slot is available
    (`TaskRejectedException`) → `markFailed(id, "The server is busy right now…")`.
* `DocumentProcessingService.process(id)` uses `TransactionTemplate` (programmatic transactions):
  1. tx1: set status `PROCESSING`, commit;
  2. extract → normalise → chunk in memory (no DB transaction held);
  3. tx2: delete old chunks, insert new chunks, set `READY` + `chunk_count` + `extracted_char_count` +
     `processed_at`, commit;
  4. any error → tx3: delete chunks, set `FAILED` + `error_message` + `processed_at`, commit.

---

## 2. Database Tables — Actual Fields, Types, Constraints

Database `course_qa`: MySQL 8.4, engine **InnoDB**, charset **utf8mb4**, collation
**utf8mb4_0900_ai_ci** (case-insensitive). Source of truth: `database/init.sql`.
Timestamps are `DATETIME(6)` set by JPA lifecycle callbacks in UTC (`hibernate.jdbc.time_zone=UTC`).
The SQL scripts (`database/init.sql`, `reset-test-data.sql`) begin with `SET time_zone = '+00:00';`
(audit fix, 22 Dec 2026) so rows inserted by SQL defaults are also UTC; before that fix seeded rows
used the local +08 session time zone.

### 2.1 `users`

| Column | Type | Null | Key / Constraint | Purpose |
|--------|------|------|------------------|---------|
| `id` | BIGINT AUTO_INCREMENT | NO | PRIMARY KEY | Surrogate user id |
| `username` | VARCHAR(50) | NO | UNIQUE `uk_users_username` | Login name |
| `email` | VARCHAR(120) | NO | UNIQUE `uk_users_email` | Contact / uniqueness |
| `password_hash` | VARCHAR(100) | NO | — | BCrypt hash (60 chars) — never plain text |
| `full_name` | VARCHAR(100) | NO | — | Display name |
| `role` | VARCHAR(20) | NO | CHECK `chk_users_role (role IN ('STUDENT','INSTRUCTOR','ADMIN'))` | Authorisation role |
| `active` | TINYINT(1) | NO | DEFAULT 1 | 0 = disabled; login blocked, existing tokens stop working |
| `created_at` | DATETIME(6) | NO | DEFAULT CURRENT_TIMESTAMP(6) | Created time |
| `updated_at` | DATETIME(6) | NO | DEFAULT … ON UPDATE | Updated time |

Indexes: `PRIMARY`, `uk_users_username`, `uk_users_email`, `idx_users_role (role)`.

### 2.2 `course_categories`

| Column | Type | Null | Key / Constraint | Purpose |
|--------|------|------|------------------|---------|
| `id` | BIGINT AUTO_INCREMENT | NO | PRIMARY KEY | Category id |
| `name` | VARCHAR(100) | NO | UNIQUE `uk_course_categories_name` | e.g. "Computer Science" |
| `description` | VARCHAR(500) | YES | — | Optional description |
| `created_at`, `updated_at` | DATETIME(6) | NO | defaults | Audit timestamps |

### 2.3 `courses`

| Column | Type | Null | Key / Constraint | Purpose |
|--------|------|------|------------------|---------|
| `id` | BIGINT AUTO_INCREMENT | NO | PRIMARY KEY | Course id |
| `code` | VARCHAR(20) | NO | UNIQUE `uk_courses_code` | e.g. CS301 (service upper-cases it) |
| `name` | VARCHAR(150) | NO | — | Course title |
| `description` | VARCHAR(1000) | YES | — | Optional description |
| `category_id` | BIGINT | NO | FK `fk_courses_category` → `course_categories(id)` ON DELETE RESTRICT | Owning category |
| `instructor_id` | BIGINT | NO | FK `fk_courses_instructor` → `users(id)` ON DELETE RESTRICT | Assigned instructor (must have role INSTRUCTOR) |
| `created_at`, `updated_at` | DATETIME(6) | NO | defaults | Audit timestamps |

Indexes: `uk_courses_code`, `idx_courses_category`, `idx_courses_instructor`.

### 2.4 `course_documents`

| Column | Type | Null | Key / Constraint | Purpose |
|--------|------|------|------------------|---------|
| `id` | BIGINT AUTO_INCREMENT | NO | PRIMARY KEY | Document id |
| `course_id` | BIGINT | NO | FK `fk_documents_course` → `courses(id)` ON DELETE RESTRICT | Course the material belongs to |
| `uploaded_by` | BIGINT | NO | FK `fk_documents_uploader` → `users(id)` ON DELETE RESTRICT | Owner (uploader) |
| `title` | VARCHAR(200) | NO | — | Display title (default from filename) |
| `description` | VARCHAR(1000) | YES | — | Optional description |
| `original_filename` | VARCHAR(255) | NO | — | Client filename, display/download only (never a disk path) |
| `stored_filename` | VARCHAR(100) | NO | UNIQUE `uk_documents_stored_filename` | Server-generated `UUID.ext` on disk |
| `file_extension` | VARCHAR(10) | NO | — | `pdf`, `docx`, `txt` or `md` |
| `content_type` | VARCHAR(100) | YES | — | Browser-provided MIME (Multipurpose Internet Mail Extensions) type; informational |
| `file_size` | BIGINT | NO | CHECK `chk_documents_size (file_size > 0)` | Size in bytes |
| `status` | VARCHAR(20) | NO | DEFAULT 'UPLOADED'; CHECK `chk_documents_status IN ('UPLOADED','PROCESSING','READY','FAILED')` | Processing lifecycle |
| `error_message` | VARCHAR(1000) | YES | — | Human-friendly reason when FAILED |
| `chunk_count` | INT | NO | DEFAULT 0 | Number of chunks stored |
| `extracted_char_count` | INT | NO | DEFAULT 0 | Length of normalised extracted text |
| `processed_at` | DATETIME(6) | YES | — | Last processing completion time |
| `created_at`, `updated_at` | DATETIME(6) | NO | defaults | Audit timestamps |

Indexes: `uk_documents_stored_filename`, `idx_documents_course`, `idx_documents_uploaded_by`, `idx_documents_status`.

### 2.5 `knowledge_chunks`

| Column | Type | Null | Key / Constraint | Purpose |
|--------|------|------|------------------|---------|
| `id` | BIGINT AUTO_INCREMENT | NO | PRIMARY KEY | Chunk id |
| `document_id` | BIGINT | NO | FK `fk_chunks_document` → `course_documents(id)` ON DELETE CASCADE | Parent document |
| `chunk_index` | INT | NO | UNIQUE `uk_chunks_document_index (document_id, chunk_index)` | 0-based order inside document |
| `section_title` | VARCHAR(255) | YES | part of FULLTEXT | Nearest heading (DOCX heading styles, MD `#`); NULL for PDF/TXT |
| `page_start` | INT | YES | — | First PDF page covered; NULL for non-PDF (never invented) |
| `page_end` | INT | YES | — | Last PDF page covered; NULL for non-PDF |
| `char_start` | INT | NO | — | Start offset in the normalised document text |
| `char_end` | INT | NO | — | End offset (exclusive) |
| `word_count` | INT | NO | — | Whitespace-separated words in `content` |
| `content` | TEXT | NO | part of FULLTEXT | Normalised chunk text |
| `created_at` | DATETIME(6) | NO | DEFAULT CURRENT_TIMESTAMP(6) | Created time |

Indexes: `PRIMARY`, `uk_chunks_document_index`, `idx_chunks_document (document_id)`,
**`FULLTEXT KEY ft_chunks_content (content, section_title)`**.

### 2.6 `faqs`

| Column | Type | Null | Key / Constraint | Purpose |
|--------|------|------|------------------|---------|
| `id` | BIGINT AUTO_INCREMENT | NO | PRIMARY KEY | FAQ id |
| `course_id` | BIGINT | YES | FK `fk_faqs_course` → `courses(id)` ON DELETE CASCADE | Course scope; NULL = general FAQ (admin only) |
| `document_id` | BIGINT | YES | FK `fk_faqs_document` → `course_documents(id)` ON DELETE SET NULL | Optional linked material |
| `question` | VARCHAR(500) | NO | — | Standard question |
| `answer` | TEXT | NO | — | Standard answer |
| `keywords` | VARCHAR(500) | YES | — | Optional comma-separated synonyms/abbreviations |
| `priority` | INT | NO | DEFAULT 0 | Higher value wins ties between equal scores |
| `active` | TINYINT(1) | NO | DEFAULT 1 | Only active FAQs are listed/matched |
| `created_by` | BIGINT | NO | FK `fk_faqs_creator` → `users(id)` ON DELETE RESTRICT | Author |
| `created_at`, `updated_at` | DATETIME(6) | NO | defaults | Audit timestamps |

Indexes: `idx_faqs_course`, `idx_faqs_document`, `idx_faqs_active`.

### 2.7 `query_history`

| Column | Type | Null | Key / Constraint | Purpose |
|--------|------|------|------------------|---------|
| `id` | BIGINT AUTO_INCREMENT | NO | PRIMARY KEY | History entry id |
| `user_id` | BIGINT | NO | FK `fk_history_user` → `users(id)` ON DELETE CASCADE | Owner (student) |
| `query_text` | VARCHAR(500) | NO | — | Exactly what the student typed (trimmed) |
| `normalized_query` | VARCHAR(500) | NO | indexed prefix(191) | Lower-case content terms joined by spaces (analytics grouping key) |
| `course_id` | BIGINT | YES | FK `fk_history_course` → `courses(id)` ON DELETE SET NULL | Applied course filter, if any |
| `course_name_snapshot` | VARCHAR(200) | YES | — | `CODE - Name` at query time |
| `result_count` | INT | NO | DEFAULT 0 | Number of stored passages |
| `faq_match_count` | INT | NO | DEFAULT 0 | Number of FAQ matches shown |
| `top_faq_id` | BIGINT | YES | FK `fk_history_top_faq` → `faqs(id)` ON DELETE SET NULL | Top FAQ reference |
| `top_faq_question` | VARCHAR(500) | YES | — | Snapshot of displayed FAQ question |
| `top_faq_answer` | TEXT | YES | — | Snapshot of displayed FAQ answer |
| `duration_ms` | INT | NO | DEFAULT 0 | Processing time |
| `created_at` | DATETIME(6) | NO | DEFAULT CURRENT_TIMESTAMP(6) | Asked time |

Indexes: `idx_history_user_created (user_id, created_at)`, `idx_history_created`, `idx_history_normalized (normalized_query(191))`, `idx_history_course`.

### 2.8 `query_result_passages`

| Column | Type | Null | Key / Constraint | Purpose |
|--------|------|------|------------------|---------|
| `id` | BIGINT AUTO_INCREMENT | NO | PRIMARY KEY | Row id |
| `query_history_id` | BIGINT | NO | FK `fk_passages_history` → `query_history(id)` ON DELETE CASCADE | Parent history entry |
| `chunk_id` | BIGINT | YES | FK `fk_passages_chunk` → `knowledge_chunks(id)` ON DELETE SET NULL | Source chunk (NULL after deletion) |
| `document_id` | BIGINT | YES | FK `fk_passages_document` → `course_documents(id)` ON DELETE SET NULL | Source document (NULL after deletion) |
| `rank_position` | INT | NO | UNIQUE `uk_passages_history_rank (query_history_id, rank_position)` | 1 = best result |
| `score` | DOUBLE | NO | — | Final relevance score 0–100 |
| `matched_terms` | VARCHAR(500) | YES | — | Comma-separated matched query terms |
| `passage_text` | TEXT | NO | — | Snapshot of passage text at query time |
| `document_title_snapshot` | VARCHAR(200) | NO | — | Document title snapshot |
| `course_code_snapshot` | VARCHAR(20) | YES | — | Course code snapshot |
| `section_title_snapshot` | VARCHAR(255) | YES | — | Section title snapshot |
| `page_start_snapshot` | INT | YES | — | Page start snapshot |
| `page_end_snapshot` | INT | YES | — | Page end snapshot |
| `chunk_index_snapshot` | INT | YES | — | Chunk index snapshot |

Indexes: `uk_passages_history_rank`, `idx_passages_history`, `idx_passages_chunk`, `idx_passages_document`.

### 2.9 `answer_feedback` (CR-5A — added 21 December 2026)

| Column | Type | Null | Key / Constraint | Purpose |
|--------|------|------|------------------|---------|
| `id` | BIGINT AUTO_INCREMENT | NO | PRIMARY KEY | Row id |
| `query_history_id` | BIGINT | NO | **UNIQUE** `uk_feedback_history`; FK `fk_feedback_history` → `query_history(id)` ON DELETE CASCADE ON UPDATE RESTRICT | The rated history entry — the UNIQUE key makes the rating 1:1 |
| `user_id` | BIGINT | NO | FK `fk_feedback_user` → `users(id)` ON DELETE CASCADE ON UPDATE RESTRICT | Student who owns the rating |
| `helpful` | TINYINT(1) | NO | — (mapped as Java `boolean`, only 0/1 written by the application) | `1` = helpful, `0` = not helpful |
| `comment` | VARCHAR(500) | YES | — | Optional reason; trimmed, blank becomes NULL |
| `created_at` | DATETIME(6) | NO | DEFAULT CURRENT_TIMESTAMP(6) | First rating time |
| `updated_at` | DATETIME(6) | NO | DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6) | Last change time (used for "recent feedback") |

Indexes: `uk_feedback_history (query_history_id)` (unique), `idx_feedback_user (user_id)`, `idx_feedback_helpful (helpful)`.
Upgrade script for existing databases: `database/migrations/CR-5A_answer_feedback.sql` (`CREATE TABLE IF NOT EXISTS`, same DDL).
**CR-5B needed no schema change** — the course filter reads the existing indexed `query_history.course_id` and `faqs.course_id` columns (and `courses.category_id` for the category grouping shown in the dropdown).
**CR-5A instructor flow (22 Dec 2026) needed no schema change either** — Low-Satisfaction Questions are aggregated from `answer_feedback` JOIN `query_history` (grouped by course + normalised query) plus `courses` (ownership) and `faqs` (conversion status); the conversion inserts a normal row into `faqs`. Duplicate questions are detected in `FaqService` using `FaqQuestionNormalizer` (409 `CONFLICT`) rather than a database unique index, because normalisation happens in Java.

---

## 3. Relationships and Referential Actions

| Relationship | Cardinality | Foreign key | ON DELETE | Reason |
|--------------|-------------|-------------|-----------|--------|
| category → courses | 1 : N | `courses.category_id` | RESTRICT | A category in use cannot disappear |
| instructor (users) → courses | 1 : N | `courses.instructor_id` | RESTRICT | Instructor owning courses cannot be deleted |
| course → course_documents | 1 : N | `course_documents.course_id` | RESTRICT | Course with documents cannot be deleted |
| uploader (users) → course_documents | 1 : N | `course_documents.uploaded_by` | RESTRICT | Uploader cannot be deleted while owning documents |
| course_document → knowledge_chunks | 1 : N | `knowledge_chunks.document_id` | CASCADE | Chunks have no meaning without their document |
| course → faqs | 1 : N (optional) | `faqs.course_id` | CASCADE | Course FAQ follows its course (service blocks deletion while FAQs exist) |
| course_document → faqs | 1 : N (optional) | `faqs.document_id` | SET NULL | FAQ survives deletion of linked material |
| creator (users) → faqs | 1 : N | `faqs.created_by` | RESTRICT | FAQ author cannot be deleted |
| student (users) → query_history | 1 : N | `query_history.user_id` | CASCADE | Personal history belongs to the user |
| course → query_history | 1 : N (optional) | `query_history.course_id` | SET NULL | History survives course deletion via snapshot |
| faq → query_history | 1 : N (optional) | `query_history.top_faq_id` | SET NULL | History survives FAQ deletion via snapshot |
| query_history → query_result_passages | 1 : N | `query_result_passages.query_history_id` | CASCADE | Passages belong to one history row |
| knowledge_chunk → query_result_passages | 1 : N (optional) | `query_result_passages.chunk_id` | SET NULL | Snapshot survives chunk/document deletion |
| course_document → query_result_passages | 1 : N (optional) | `query_result_passages.document_id` | SET NULL | Snapshot survives document deletion |
| query_history → answer_feedback | 1 : 0..1 | `answer_feedback.query_history_id` (UNIQUE) | CASCADE | One optional rating per history entry; a rating has no meaning without its entry |
| student (users) → answer_feedback | 1 : N | `answer_feedback.user_id` | CASCADE | Ratings are personal data and disappear with the account |

**16 foreign keys in total: 5 RESTRICT, 6 CASCADE, 5 SET NULL** (14 before CR-5A).

Additional database rules enforced **in services** (not by FKs):
* a course's `instructor_id` must reference a user whose `role = INSTRUCTOR`;
* a document can only be uploaded by an INSTRUCTOR to their own course (or by an ADMIN to any course);
* an FAQ's `document_id` must belong to the FAQ's `course_id`;
* a document linked to an FAQ cannot be moved to another course until the link is removed;
* a category with courses cannot be deleted; a course with documents or FAQs cannot be deleted;
* a user who instructs courses, owns documents or authored FAQs cannot be deleted (disable instead);
* the administrator cannot change their own role, disable themselves, delete themselves, or remove
  the last active administrator;
* **(CR-5A)** a student can rate only their own history entry (`HistoryService.findOwned` → 404 unknown / 403 not owner);
  a second rating updates the same row through the UNIQUE `query_history_id`;
* **(CR-5A instructor view, 22 Dec 2026)** Low-Satisfaction Questions are entries with `helpful = 0`, grouped by
  (course, `normalized_query`); an INSTRUCTOR sees only entries whose `query_history.course_id` is one of their
  courses (another instructor's course → 403); questions asked with "All courses" (`course_id IS NULL`) are
  ADMIN-only; responses contain no student identity;
* **(CR-5A duplicate rule, 22 Dec 2026)** creating or editing an FAQ whose normalised question equals another FAQ's
  question in the same scope (same course, or general for administrators) is rejected with `409 CONFLICT` naming
  the existing FAQ; the same question in another course is allowed; an inactive FAQ still blocks a duplicate;
* **(CR-5B, strict from 22 Dec 2026)** a `courseId` filter on search, `/api/history`, `/api/faqs` or the
  low-satisfaction list must reference an existing course, otherwise `400 INVALID_COURSE_FILTER`; **under a course
  filter only that course's active FAQs are recalled** — a general FAQ (`course_id IS NULL`) is returned only when
  no course filter is used.

---

## 4. Index Summary

| Table | Index | Columns | Type | Serves |
|-------|-------|---------|------|--------|
| users | `uk_users_username`, `uk_users_email` | username / email | UNIQUE BTREE | Login lookup, duplicate checks |
| users | `idx_users_role` | role | BTREE | Role filter / counts |
| courses | `uk_courses_code` | code | UNIQUE BTREE | Duplicate code check |
| courses | `idx_courses_category`, `idx_courses_instructor` | FKs | BTREE | JOINs / filters |
| course_documents | `uk_documents_stored_filename` | stored_filename | UNIQUE BTREE | File lookup |
| course_documents | `idx_documents_course`, `idx_documents_uploaded_by`, `idx_documents_status` | FK/status | BTREE | Lists, counts, status filters |
| knowledge_chunks | `uk_chunks_document_index` | (document_id, chunk_index) | UNIQUE BTREE | Ordered chunk reads, no duplicates |
| knowledge_chunks | `idx_chunks_document` | document_id | BTREE | Chunk counts, deletes |
| knowledge_chunks | **`ft_chunks_content`** | (content, section_title) | **FULLTEXT** | `MATCH … AGAINST` candidate search |
| faqs | `idx_faqs_course`, `idx_faqs_document`, `idx_faqs_active` | FKs/active | BTREE | Scoping and matching fetch |
| query_history | `idx_history_user_created` | (user_id, created_at) | BTREE | Personal history page (newest first) |
| query_history | `idx_history_created` | created_at | BTREE | "Last 7 days" count |
| query_history | `idx_history_normalized` | normalized_query(191) | BTREE | Grouping analytics |
| query_history | `idx_history_course` | course_id | BTREE | Course filter joins |
| query_result_passages | `uk_passages_history_rank` | (query_history_id, rank_position) | UNIQUE BTREE | Deterministic ranking |
| query_result_passages | `idx_passages_history`, `idx_passages_chunk`, `idx_passages_document` | FK columns | BTREE | Fast SET NULL cascades / fetches |
| answer_feedback | `uk_feedback_history` | query_history_id | UNIQUE BTREE | One rating per history entry; direct lookup when listing history |
| answer_feedback | `idx_feedback_user`, `idx_feedback_helpful` | user_id / helpful | BTREE | Cascade by user; admin counts |

---

## 5. Complete Entity Relationship Diagram (ERD)

> An editable draw.io version of this ERD is `../02-design/CourseQ-ERD.drawio` (PNG preview: `../02-design/CourseQ-ERD.png`).

```mermaid
erDiagram
    USERS ||--o{ COURSES : "instructor_id (RESTRICT)"
    USERS ||--o{ COURSE_DOCUMENTS : "uploaded_by (RESTRICT)"
    USERS ||--o{ FAQS : "created_by (RESTRICT)"
    USERS ||--o{ QUERY_HISTORY : "user_id (CASCADE)"
    USERS ||--o{ ANSWER_FEEDBACK : "user_id (CASCADE)"

    COURSE_CATEGORIES ||--o{ COURSES : "category_id (RESTRICT)"

    COURSES ||--o{ COURSE_DOCUMENTS : "course_id (RESTRICT)"
    COURSES ||--o{ FAQS : "course_id (CASCADE, nullable)"
    COURSES ||--o{ QUERY_HISTORY : "course_id (SET NULL, nullable)"

    COURSE_DOCUMENTS ||--o{ KNOWLEDGE_CHUNKS : "document_id (CASCADE)"
    COURSE_DOCUMENTS ||--o{ FAQS : "document_id (SET NULL, nullable)"
    COURSE_DOCUMENTS ||--o{ QUERY_RESULT_PASSAGES : "document_id (SET NULL, nullable)"

    KNOWLEDGE_CHUNKS ||--o{ QUERY_RESULT_PASSAGES : "chunk_id (SET NULL, nullable)"
    FAQS ||--o{ QUERY_HISTORY : "top_faq_id (SET NULL, nullable)"
    QUERY_HISTORY ||--|{ QUERY_RESULT_PASSAGES : "query_history_id (CASCADE)"
    QUERY_HISTORY ||--o| ANSWER_FEEDBACK : "query_history_id (UNIQUE, CASCADE)"

    USERS {
        BIGINT id PK
        VARCHAR(50) username UK
        VARCHAR(120) email UK
        VARCHAR(100) password_hash
        VARCHAR(100) full_name
        VARCHAR(20) role "STUDENT | INSTRUCTOR | ADMIN"
        TINYINT active
        DATETIME created_at
        DATETIME updated_at
    }
    COURSE_CATEGORIES {
        BIGINT id PK
        VARCHAR(100) name UK
        VARCHAR(500) description
        DATETIME created_at
        DATETIME updated_at
    }
    COURSES {
        BIGINT id PK
        VARCHAR(20) code UK
        VARCHAR(150) name
        VARCHAR(1000) description
        BIGINT category_id FK
        BIGINT instructor_id FK
        DATETIME created_at
        DATETIME updated_at
    }
    COURSE_DOCUMENTS {
        BIGINT id PK
        BIGINT course_id FK
        BIGINT uploaded_by FK
        VARCHAR(200) title
        VARCHAR(1000) description
        VARCHAR(255) original_filename
        VARCHAR(100) stored_filename UK
        VARCHAR(10) file_extension
        VARCHAR(100) content_type
        BIGINT file_size
        VARCHAR(20) status "UPLOADED|PROCESSING|READY|FAILED"
        VARCHAR(1000) error_message
        INT chunk_count
        INT extracted_char_count
        DATETIME processed_at
        DATETIME created_at
        DATETIME updated_at
    }
    KNOWLEDGE_CHUNKS {
        BIGINT id PK
        BIGINT document_id FK
        INT chunk_index "UK with document_id"
        VARCHAR(255) section_title
        INT page_start
        INT page_end
        INT char_start
        INT char_end
        INT word_count
        TEXT content "FULLTEXT with section_title"
        DATETIME created_at
    }
    FAQS {
        BIGINT id PK
        BIGINT course_id FK
        BIGINT document_id FK
        VARCHAR(500) question
        TEXT answer
        VARCHAR(500) keywords
        INT priority
        TINYINT active
        BIGINT created_by FK
        DATETIME created_at
        DATETIME updated_at
    }
    QUERY_HISTORY {
        BIGINT id PK
        BIGINT user_id FK
        VARCHAR(500) query_text
        VARCHAR(500) normalized_query
        BIGINT course_id FK
        VARCHAR(200) course_name_snapshot
        INT result_count
        INT faq_match_count
        BIGINT top_faq_id FK
        VARCHAR(500) top_faq_question
        TEXT top_faq_answer
        INT duration_ms
        DATETIME created_at
    }
    QUERY_RESULT_PASSAGES {
        BIGINT id PK
        BIGINT query_history_id FK
        BIGINT chunk_id FK
        BIGINT document_id FK
        INT rank_position "UK with query_history_id"
        DOUBLE score
        VARCHAR(500) matched_terms
        TEXT passage_text
        VARCHAR(200) document_title_snapshot
        VARCHAR(20) course_code_snapshot
        VARCHAR(255) section_title_snapshot
        INT page_start_snapshot
        INT page_end_snapshot
        INT chunk_index_snapshot
    }
    ANSWER_FEEDBACK {
        BIGINT id PK
        BIGINT query_history_id FK "UNIQUE"
        BIGINT user_id FK
        TINYINT helpful "1 helpful / 0 not helpful"
        VARCHAR(500) comment
        DATETIME created_at
        DATETIME updated_at
    }
```

### Seed data (created by `database/init.sql`)

* **users:** 1 `admin`, 2 `instructor1` (Dr. Daniel Okafor), 3 `instructor2` (Dr. Grace Adeyemi),
  4 `student1` (Chidi Okeke), 5 `student2` (Amaka Eze). `AUTO_INCREMENT` reset to 100+ for new rows.
* **course_categories:** 1 Computer Science, 2 Software Engineering, 3 Data Science.
* **courses:** 1 CS301 Database Systems (cat 1, instructor 2), 2 SE302 Software Engineering (cat 2,
  instructor 2), 3 CS305 Operating Systems (cat 1, instructor 3), 4 DS310 Introduction to Data
  Science (cat 3, instructor 3).
* **faqs:** 1 "What is database normalization?" (course 1, priority 10), 2 "What is the difference
  between a primary key and a foreign key?" (course 1, priority 8), 3 verification vs validation
  (course 2, priority 8), 4 deadlock in an operating system (course 3, priority 8), 5 general
  "How do I search the course materials?" (course NULL, priority 5).
* **documents/chunks/history/answer_feedback:** empty at first; created at runtime through the application.

### Database change history (honest)

| Date | Change | How |
|------|--------|-----|
| 18 Dec 2026 | Initial 8 tables, 14 foreign keys | `database/init.sql` |
| 21 Dec 2026 | **CR-5A:** + `answer_feedback` (9 tables, 16 foreign keys) | `database/migrations/CR-5A_answer_feedback.sql` applied to the populated dev database (4 documents preserved), then `init.sql` / `init-test.sql` updated |
| 21 Dec 2026 | **CR-5B:** no schema change | Existing `query_history.course_id` / `faqs.course_id` columns reused |
| 22 Dec 2026 | **CR-5A instructor flow + CR-5B strict FAQ scope:** no schema change | Aggregation over existing tables; strict FAQ scope in `FaqMatcher`/`FaqService`; duplicate rule in `FaqService` (`FaqQuestionNormalizer`) |
| 22 Dec 2026 (evening) | **Audit fix:** no table change; seed timestamps made UTC | `SET time_zone = '+00:00';` added to `database/init.sql` and `backend/src/test/resources/db/reset-test-data.sql`; six update services use `saveAndFlush()` so responses carry the new `updatedAt` |
| 23 Dec 2026 | **Final verification:** no schema change | Fresh `mysql -u root < database/init.sql` applied: 9 tables, 16 foreign keys; seeded FAQ 1 `created_at` matched `UTC_TIMESTAMP()`; no DDL/DML code changes |
| 24 Dec 2026 | **Peer-testing fix #3 (`bfeb82e`):** no schema change | Added a validation-only `@Pattern` rule on `FaqRequest.question` (must contain a letter or digit); no table/index change |
