# System Architecture

## 1. High-Level Architecture

```mermaid
flowchart LR
    subgraph Client["Browser — Vue 3 SPA (Vite, port 5173 dev / 4173 preview)"]
        V1[Views & Components\nElement Plus]
        V2[Pinia auth store\nVue Router guards]
        V3[Axios instance\nJWT header + error normaliser]
        V1 --> V2 --> V3
    end

    subgraph Server["Spring Boot 4.2.1 backend (port 8080)"]
        F[JwtAuthenticationFilter → SecurityFilterChain]
        C[Controllers\n@PreAuthorize role checks]
        S[Services\nbusiness rules + ownership checks]
        R[Spring Data JPA repositories\n+ native FULLTEXT queries]
        P[Document pipeline\nFileValidator → DocumentStorage → Extractors → Normalizer → Chunker]
        T[documentTaskExecutor\nbackground thread pool]
        F --> C --> S
        S --> R
        S --> P
        S -. after commit .-> T --> P
    end

    DB[(MySQL 8.4\ncourse_qa\n9 tables + FULLTEXT index)]
    FS[(Local disk\nbackend/data/uploads\nUUID.ext files)]

    V3 -->|"HTTP /api (JSON, multipart, Bearer JWT)"| F
    R --> DB
    P --> FS
    P --> DB
```

* **Frontend → backend:** JSON over HTTP under `/api`; in development Vite proxies `/api` to
  `http://localhost:8080`, so the browser sees a single origin.
* **Backend → database:** Spring Data JPA (Hibernate 7) for CRUD; native SQL for the MySQL
  FULLTEXT candidate queries and bulk chunk deletion.
* **Backend → disk:** `DocumentStorage` only; paths are always server-generated UUIDs with a
  path-traversal guard.
* **Background processing:** after the upload transaction commits, a task is queued on a bounded
  `ThreadPoolTaskExecutor` (core 2, max 4, queue 50, prefix `doc-proc-`).

## 2. Layered Backend Design (packages under `com.campus.courseqa`)

| Layer | Package(s) | Responsibility | Example classes |
|-------|-----------|----------------|-----------------|
| Entry / config | root, `config` | Bootstrapping, typed configuration, security filter chain, async pool | `CourseQaApplication`, `AppProperties`, `SecurityConfig`, `AsyncConfig` |
| Security | `security` | JWT creation/verification, request filter, `UserPrincipal`, current-user helper, user loading | `JwtService`, `JwtAuthenticationFilter`, `CustomUserDetailsService`, `CurrentUser` |
| Web / controllers | `auth`, `user`, `course`, `document`, `knowledge`, `faq`, `admin` | Map HTTP routes, validate request bodies (`@Valid`), apply `@PreAuthorize` role gates, return DTOs | `DocumentController`, `SearchController`, `FaqController`, `AdminUserController` |
| Business services | same domain packages | Authorisation beyond roles (ownership, scope), transactions, orchestration, DTO mapping | `DocumentService`, `SearchService`, `HistoryService`, `FaqService`, `CourseService`, `UserService` |
| Domain / entities | `user`, `course`, `document`, `knowledge`, `faq` | JPA entities mapped 1:1 to the 9 tables | `User`, `Course`, `CourseDocument`, `KnowledgeChunk`, `Faq`, `QueryHistory`, `QueryResultPassage`, `AnswerFeedback` |
| Persistence | repositories next to entities | Derived queries, JPQL with JOIN FETCH, native FULLTEXT queries, bulk delete | `KnowledgeChunkRepository`, `QueryHistoryRepository`, `FaqRepository` |
| Document pipeline | `storage`, `extraction`, `document` | File validation/storage, format-specific extraction, normalisation, chunking, processing state machine | `FileValidator`, `DocumentStorage`, `PdfTextExtractor`, `DocxTextExtractor`, `PlainTextExtractor`, `MarkdownExtractor`, `DocumentChunker`, `DocumentProcessingService`, `DocumentProcessingDispatcher` |
| Retrieval | `knowledge`, `faq` | Query analysis, FAQ matching, candidate retrieval, ranking, highlighting | `QueryAnalyzer`, `FaqMatcher`, `PassageRetriever`, `PassageRanker`, `HighlightService` |
| Cross-cutting | `common` | Uniform error payload, pagination envelope, exception mapping | `ApiError`, `PageResponse`, `GlobalExceptionHandler`, `common.exception.*` |

**Why this split:** controllers stay thin (HTTP only), services hold every business rule and
transaction boundary, repositories contain no business logic, and DTO records decouple the API
contract from JPA entities. `spring.jpa.open-in-view=false` guarantees entities are never
serialised lazily outside a transaction — every controller receives ready DTOs.

## 3. Request Lifecycle (example: `POST /api/search`)

1. Tomcat receives the request; `JwtAuthenticationFilter` reads `Authorization: Bearer …`,
   verifies the JWT signature/expiry (`JwtService`), loads the user by id, checks `active`, and
   sets a `UserPrincipal` (authority `ROLE_STUDENT`) in the `SecurityContext`.
2. `SecurityFilterChain` confirms the request is authenticated (rules: only `POST /api/auth/login`
   and `/error` are public).
3. Spring MVC binds and validates the JSON body (`SearchRequest`: `@NotBlank`, `@Size(max=500)`).
   Validation errors become 400 `VALIDATION_FAILED` with `fieldErrors` in `GlobalExceptionHandler`.
4. `SearchController.search()` delegates to `SearchService.search()` (one transaction):
   * `QueryAnalyzer` → `QueryAnalysis` (raw, normalised, terms, full-text terms, short terms);
   * course filter validated if present;
   * `FaqMatcher` loads active FAQs (`LEFT JOIN FETCH`) and applies the four matching rules;
   * `PassageRetriever` runs the native FULLTEXT query (or LIKE fallback) and calls `PassageRanker`,
     which computes score components, highlight ranges and ordering;
   * history + passage snapshots are persisted (`query_history`, `query_result_passages`);
   * a `SearchResponse` DTO is returned.
5. Any `ApiException` (e.g. 400 `NO_SEARCHABLE_TERMS`) is converted by `GlobalExceptionHandler`
   into the uniform `ApiError` JSON; unexpected exceptions become 500 with a generic message and
   are logged server-side.
6. The Vue view renders FAQ cards, passage cards (`HighlightText` renders `<mark>` segments from
   offsets — never `v-html`), score breakdown tooltips and citations.

## 4. Document Processing Design Details

* **Synchronous vs asynchronous:** `DocumentProcessingDispatcher` chooses based on
  `app.processing.async` (true in production, false in tests). In async mode it registers a
  `TransactionSynchronization.afterCommit` callback so the worker thread never reads an
  uncommitted row; queue rejection marks the document FAILED with a retry message.
* **Why `TransactionTemplate` instead of `@Transactional` in the processing service:** the
  PROCESSING state must be committed and visible while extraction runs, and a failure must never
  leave partially written chunks. The pipeline therefore uses short explicit transactions:
  claim (`PROCESSING`) → extract/chunk in memory → replace chunks + `READY` (or delete chunks +
  `FAILED`).
* **Extractor strategy:** `TextExtractor` interface with four Spring beans selected by
  `ExtractorRegistry` (map extension → extractor). Adding a format touches no existing class.
* **Chunking algorithm:** normalise blocks → split each block into sentences with
  `java.text.BreakIterator` (long sentences split on words) → greedily pack sentences up to
  `MAX_CHARS = 1200` → begin the next chunk with up to `OVERLAP_CHARS = 200` characters of
  trailing sentences → record `sectionTitle`, real `pageStart/pageEnd`, `charStart/charEnd`,
  `wordCount`. Terminates because the start index strictly advances.

## 5. Retrieval Design Details

| Stage | Component | Technology | Notes |
|-------|-----------|-----------|-------|
| 1. Analysis | `QueryAnalyzer` | Java regex `[\p{L}\p{N}]+` | lowercase, stopword list, dedupe, ≤12 terms, ≤84 chars each; only alphanumeric tokens, so boolean operators cannot be injected |
| 2. FAQ first pass | `FaqMatcher` | Java + JPA | active FAQs in scope; rules in `workflows.md` §4 |
| 3. Candidate generation | `KnowledgeChunkRepository` (native SQL) | MySQL InnoDB FULLTEXT BOOLEAN MODE | `term1* term2*` OR-semantics with prefix wildcards; only READY docs; optional course filter; LIMIT 50; `MATCH(content, section_title)` |
| 3b. Short-term fallback | same repository | `LOWER(content) LIKE '%term%'` | used only when every term is < 3 chars (InnoDB minimum token length) |
| 4. Re-ranking | `PassageRanker` + `HighlightService` | Java | weights 0.45/0.30/0.15/0.10; word-prefix matching for terms ≥3, exact word for shorter; filters LIKE false positives |
| 5. Highlighting | `HighlightService` → offsets | Java | character ranges `[start,end)` + term; frontend splits text safely |
| 6. Persistence | `SearchService` | JPA | history row + top FAQ snapshot + passage snapshots in the same transaction |

## 6. Frontend Architecture

```
src/
├── main.js               createApp + Pinia + Router + Element Plus + global CSS
├── App.vue               <router-view />
├── api/
│   ├── http.js           Axios instance: baseURL /api, Bearer header, unwraps data, normalises errors, 401 → login
│   └── index.js          endpoint functions grouped by module + authenticated blob download helper
├── stores/auth.js        Pinia store: token (localStorage), user, role, homePath, login/fetchMe/logout
├── router/index.js       lazy-loaded routes, meta.roles, navigation guard (token → profile → role check)
├── layouts/MainLayout.vue sidebar menu per role, header with user dropdown
├── components/           HighlightText, PassageCard, FaqAnswerCard, StatusTag, DocumentManagement, FaqManagement
├── views/
│   ├── LoginView.vue
│   ├── ProfileView.vue
│   ├── student/          StudentSearchView, HistoryView, CoursesView, FaqBrowseView (CR-5B)
│   ├── instructor/       InstructorDashboard, LowSatisfactionView (CR-5A official flow)
│   └── admin/            AdminDashboard, UsersView, CategoriesView, AdminCoursesView
├── utils/                highlight.js (segment builder), format.js (dates, sizes, citations, status meta, errors)
└── styles/main.css       design tokens, layout, cards, highlights, responsive login
```

* Role-based navigation is a usability feature only; the backend enforces every rule.
* `DocumentManagement.vue` and `FaqManagement.vue` are shared between instructor and admin routes;
  they adapt course options by role.
* Loading states (skeleton/table `v-loading`), empty states (`el-empty`), inline dialog errors and
  confirmation dialogs are used consistently.
* **CR-5A frontend touch points:** the feedback card in `StudentSearchView`, the Feedback column and
  drawer block in `HistoryView`, the feedback statistics card + "Recent answer feedback" table in
  `AdminDashboard`, and (official instructor flow, 22 Dec) **`LowSatisfactionView`** (route
  `/low-satisfaction`, menu "Low Satisfaction" for INSTRUCTOR + ADMIN) with the prefilled
  **Convert to FAQ** dialog (`utils/faqPrefill.js`). **CR-5B touch points:** the "Filter by course"
  select in `HistoryView`, the strict `FaqBrowseView` page (route `/faqs`, student menu item
  "Course FAQs"), and the Ask / Search course dropdown grouped by document category.

## 7. Key Design Trade-offs (talking points for defence)

| Choice | Alternative | Why chosen |
|--------|-------------|------------|
| Synchronous re-ranking in Java after MySQL FULLTEXT | Pure SQL `ORDER BY MATCH` | Explainable multi-factor score, keyword coverage/phrase/section boosts, testable units |
| MySQL FULLTEXT instead of Elasticsearch | Elasticsearch / vector DB | Mandatory feature works with required MySQL only; no extra service to install/operate |
| Two/three short transactions in processing | Single long @Transactional | PROCESSING state visible immediately; no half-written chunks |
| JWT re-validated against DB each request | Trust token claims until expiry | Disabled users/role changes take effect instantly |
| Snapshots in history | Live joins to chunks/FAQs | History stays truthful after deletions/edits |
| LIKE fallback for 2-char tokens | Change server `innodb_ft_min_token_size` | Works on default MySQL settings everywhere; dataset is campus-scale |
| Separate `answer_feedback` table (CR-5A) | Two columns on `query_history` | Feedback is optional and 1:1 (`UNIQUE query_history_id` — the feedback of the Q&A record); its own `updated_at` and `CASCADE` keep `query_history` focused on the search snapshot and remove ratings automatically with the entry |
| Low-Satisfaction aggregation in the service after one JOIN FETCH query (CR-5A) | Native `GROUP BY` SQL with window functions | Small campus dataset; the same Java code computes the `faqExists` flag (via `FaqQuestionNormalizer`), the latest comment and the scope rules in one place, and is covered by integration tests; the equivalent SQL is documented in the CR-5A record |
| Duplicate FAQ rule in `FaqService` (CR-5A) | Unique DB index on the question text | Normalisation (case/punctuation/whitespace) is done in Java; the service check covers create, update and course moves and gives a message naming the existing FAQ |
| Strict FAQ scope under a course filter (CR-5B, 22 Dec) | Keep general FAQs visible for every course | Official wording: "仅在该课程对应文档片段与 FAQ 中召回" — general FAQs are not tied to the selected course, so they are excluded while a filter is active (and returned when no filter is used) |
| Filtering by the stored `query_history.course_id` (CR-5B) | Joining results back to chunks per history row | The stored filter is exactly what the student chose, is indexed, needs no extra table, and survives deletion of documents |

## 8. Where the Mid-Term Changes Live (CR-5A / CR-5B — verified against the official document 22 December 2026)

| Layer | CR-5A — Answer Feedback (official) | CR-5B — Course-Scoped Filtering (official, strict) |
|-------|-------------------------------------|-----------------------------------------------------|
| Database | new table `answer_feedback` (+2 FKs → 9 tables, 16 FKs); migration `CR-5A_answer_feedback.sql`; no further schema change for the instructor view | none (existing indexed `query_history.course_id`, `faqs.course_id`, `courses.category_id`) |
| Backend | `AnswerFeedback`, `AnswerFeedbackRepository` (+ `findAllWithHistoryAndCourse`), `FeedbackDtos`, `HistoryService.submitFeedback`, `HistoryController` (`PUT /api/history/{id}/feedback`), `AdminStatsService` + `AdminDtos.RecentFeedback`; **`LowSatisfactionDtos/Service/Controller` (`GET /api/instructor/low-satisfaction`), `FaqQuestionNormalizer`, `FaqService.requireUniqueQuestion` (409 duplicates)** | `KnowledgeChunkRepository` (`AND d.course_id = :courseId`), **`FaqMatcher.match` + `FaqService.listActive` (strict scope, general FAQs excluded under a filter)**, `QueryHistoryRepository.findByUserIdAndCourseIdOrderByCreatedAtDesc`, `HistoryService.listMine(page, size, courseId)`, `HistoryController` `courseId` param |
| Frontend | `StudentSearchView`, `HistoryView`, `AdminDashboard`, `historyApi.submitFeedback`; **`LowSatisfactionView` (`/low-satisfaction`), `utils/faqPrefill.js`, `lowSatisfactionApi.list`, menu "Low Satisfaction"** | `HistoryView` course select, strict `FaqBrowseView`, router `/faqs`, student menu "Course FAQs"; **Ask / Search course dropdown grouped by document category with strict-filter hint** |
| Tests | `FeedbackIntegrationTest` (4), **`LowSatisfactionIntegrationTest` (5), `FaqQuestionNormalizerTest` (4), `faqPrefill.spec.js` (3)**; 11 E2E checks; SHOT 05, 06, 10, 11–14 | `SearchAndHistoryIntegrationTest` (incl. **`courseFilterDoesNotRecallGeneralFaqs`**), `FaqIntegrationTest` (strict), `FaqMatcherTest` (strict); 5 E2E checks; SHOT 09, 14 |
| Docs | `CR-5A-answer-feedback.md` §8 verification table, requirements, API spec, DB design, workflows, test plan, defence package, slides | `CR-5B-course-scoped-filtering.md` §2 wording review + §8 verification table, requirements, API spec, workflows, test plan, defence package, slides |
