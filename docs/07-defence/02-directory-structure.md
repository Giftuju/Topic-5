# 2. Complete Project Directory Structure

Repository root: `course-qa/` (inside `/Users/mac/Documents/School Files/3rd Year/1st Sems/2 weeks project/`).
The tree below lists **every tracked file** (183 files). Generated folders that are **not** part of
the repository are shown only for orientation:

* `backend/target/` — Maven build output (compiled classes, test reports, JAR) — ignored by Git
* `backend/data/uploads/` — runtime storage for uploaded documents (UUID file names) — ignored by Git
* `frontend/node_modules/` — installed npm dependencies (~205 MB) — ignored by Git
* `frontend/dist/` — production build output — ignored by Git
* `.git/` — Git internal database (branch `main`, 24 commits through 19 Dec 2026, synced with GitHub `origin`)

```
course-qa/
│
├── README.md                         Setup guide, accounts, test commands, API & security summary
├── .gitignore                        Ignores target/, node_modules/, dist/, data/, .env, .idea/, .DS_Store …
├── .env.example                      Optional environment overrides (DB_*, JWT_SECRET, APP_* …), no real secrets
│
├── database/
│   ├── init.sql                      Drops/creates `course_qa`: course_app user, 8 tables, constraints,
│   │                                 FULLTEXT index, seed users/categories/courses/FAQs
│   └── init-test.sql                 Drops/creates `course_qa_test` with the same 8-table schema for tests
│
├── samples/
│   ├── valid/
│   │   ├── CS301_Lecture_Notes_Database_Systems.pdf    3-page text PDF (normalisation, SQL, ACID …)
│   │   ├── SE302_Software_Testing_and_Agile.docx       DOCX with Heading styles + a table
│   │   ├── CS305_Process_Scheduling_Notes.txt          TXT paragraphs (FCFS, SJF, Round Robin …)
│   │   └── DS310_Hashing_and_Hash_Tables.md            Markdown with headings, lists, code block
│   ├── invalid/
│   │   ├── empty.txt                                   0 bytes → 400 EMPTY_FILE
│   │   ├── fake_document.pdf / fake_document.docx      text with document extension → 400 INVALID_FILE_CONTENT
│   │   ├── unsupported_format.rtf                      RTF → 400 INVALID_FILE_TYPE
│   │   ├── binary_as_text.txt                          NUL bytes in .txt → 400 INVALID_FILE_CONTENT
│   │   ├── blank_scanned_page.pdf                      valid PDF, no text → FAILED (OCR not supported)
│   │   ├── password_protected.pdf                      encrypted PDF → FAILED (password-protected)
│   │   └── broken_word_package.docx                    DOCX-like ZIP with broken XML → FAILED (corrupted)
│   └── tools/
│       └── GenerateSamples.java                        Reproducible generator (PDFBox + POI) for the sample files
│
├── backend/
│   ├── pom.xml                       Maven Project Object Model: Spring Boot 4.2.1 parent, Java 27,
│   │                                 webmvc/security/data-jpa/validation, mysql-connector-j, pdfbox 3.0.8,
│   │                                 poi-ooxml 6.0.1, jjwt 0.13.0, four *-test starters
│   └── src/
│       ├── main/
│       │   ├── resources/
│       │   │   └── application.yml   Datasource URL, ddl-auto=validate, open-in-view=false, UTC time zone,
│       │   │                         multipart 20MB/21MB, server.port 8080, app.* settings, JWT dev secret
│       │   └── java/com/campus/courseqa/
│       │       ├── CourseQaApplication.java      @SpringBootApplication entry point
│       │       │
│       │       ├── config/
│       │       │   ├── AppProperties.java        Typed @ConfigurationProperties for all app.* settings
│       │       │   ├── SecurityConfig.java       PasswordEncoder(BCrypt), DaoAuthenticationProvider,
│       │       │   │                             AuthenticationManager, SecurityFilterChain, CORS, JSON 401/403
│       │       │   └── AsyncConfig.java          documentTaskExecutor (ThreadPoolTaskExecutor 2/4/50, prefix doc-proc-)
│       │       │
│       │       ├── common/
│       │       │   ├── ApiError.java             Uniform error JSON record
│       │       │   ├── PageResponse.java         Pagination envelope record + from(Page, mapper)
│       │       │   ├── GlobalExceptionHandler.java @RestControllerAdvice mapping 15 exception types → ApiError
│       │       │   └── exception/
│       │       │       ├── ApiException.java     Base business exception (HttpStatus + code)
│       │       │       ├── BadRequestException.java       400
│       │       │       ├── UnauthorizedException.java     401
│       │       │       ├── ForbiddenException.java        403
│       │       │       ├── NotFoundException.java         404
│       │       │       ├── ConflictException.java         409
│       │       │       ├── PayloadTooLargeException.java  413
│       │       │       └── DocumentProcessingException.java  internal processing failure (→ FAILED row)
│       │       │
│       │       ├── security/
│       │       │   ├── UserPrincipal.java        UserDetails implementation (id, username, hash, fullName, role, active)
│       │       │   ├── CustomUserDetailsService.java  loadUserByUsername for login password check
│       │       │   ├── JwtService.java           Generate token (HS256), extractUserId() verifying signature + expiry
│       │       │   ├── JwtAuthenticationFilter.java  OncePerRequestFilter: reads Bearer token, reloads user, sets SecurityContext
│       │       │   └── CurrentUser.java          Helper returning the authenticated UserPrincipal of the request
│       │       │
│       │       ├── auth/
│       │       │   ├── AuthController.java       POST /api/auth/login, GET /api/auth/me, PUT /api/auth/me/password
│       │       │   ├── AuthService.java          AuthenticationManager login, profile, change password
│       │       │   └── AuthDtos.java             LoginRequest, UserInfo, LoginResponse, ChangePasswordRequest
│       │       │
│       │       ├── user/
│       │       │   ├── Role.java                 enum STUDENT, INSTRUCTOR, ADMIN
│       │       │   ├── User.java                 Entity → users
│       │       │   ├── UserRepository.java       JpaRepository + exists/count helpers
│       │       │   ├── PasswordPolicy.java       Shared regex + message (8–72 chars, upper/lower/digit/special)
│       │       │   ├── UserDtos.java             CreateUserRequest, UpdateUserRequest, ResetPasswordRequest, UserResponse
│       │       │   ├── UserService.java          Admin user CRUD + guards (self, last admin, data owners)
│       │       │   └── AdminUserController.java  /api/admin/users (class-level @PreAuthorize ADMIN)
│       │       │
│       │       ├── course/
│       │       │   ├── CourseCategory.java       Entity → course_categories
│       │       │   ├── Course.java               Entity → courses (LAZY ManyToOne category, instructor)
│       │       │   ├── CourseCategoryRepository.java / CourseRepository.java   (JOIN FETCH queries)
│       │       │   ├── CourseDtos.java           CategoryRequest/Response, CourseRequest/Response
│       │       │   ├── CourseCategoryService.java / CourseCategoryController.java   /api/categories
│       │       │   └── CourseService.java / CourseController.java                   /api/courses, /api/courses/mine
│       │       │
│       │       ├── document/
│       │       │   ├── DocumentStatus.java       enum UPLOADED, PROCESSING, READY, FAILED
│       │       │   ├── CourseDocument.java       Entity → course_documents
│       │       │   ├── CourseDocumentRepository.java  JOIN FETCH finders + countBy… methods
│       │       │   ├── DocumentDtos.java         DocumentResponse, UpdateDocumentRequest, ChunkResponse
│       │       │   ├── FileValidator.java        Extension + size + magic-byte/ZIP/UTF-8 content validation
│       │       │   ├── DocumentService.java      Upload, list, get, update/move, delete, reprocess, download, chunks
│       │       │   ├── DocumentProcessingService.java  Two/three-transaction processing pipeline (TransactionTemplate)
│       │       │   ├── DocumentProcessingDispatcher.java  Sync vs async-after-commit dispatch, queue rejection → FAILED
│       │       │   └── DocumentController.java   /api/documents (upload, list, get, put, delete, reprocess, chunks, download, course list)
│       │       │
│       │       ├── storage/
│       │       │   ├── DocumentStorage.java      UUID file names, resolveSafely path-traversal guard, store/load/delete
│       │       │   └── StorageException.java     Internal storage failure (→ 500)
│       │       │
│       │       ├── extraction/
│       │       │   ├── ExtractedBlock.java       record(text, pageNumber, sectionTitle)
│       │       │   ├── ExtractionResult.java     record(List<ExtractedBlock>)
│       │       │   ├── TextExtractor.java        Strategy interface (supportedExtension, extract)
│       │       │   ├── PdfTextExtractor.java     PDFBox Loader + PDFTextStripper page by page
│       │       │   ├── DocxTextExtractor.java    POI XWPFDocument body elements (paragraphs, headings, tables)
│       │       │   ├── PlainTextExtractor.java   Strict UTF-8 decode, paragraph split on blank lines
│       │       │   ├── MarkdownExtractor.java    Headings/lists/code blocks/code fences, cleanInline()
│       │       │   ├── ExtractorRegistry.java    Map extension → extractor (Spring injects the 4 beans)
│       │       │   ├── TextNormalizer.java       NFKC, unicode spaces, whitespace collapse, strict UTF-8, countWords, truncate
│       │       │   ├── ChunkDraft.java           record(chunkIndex, content, sectionTitle, pageStart/End, charStart/End, wordCount)
│       │       │   └── DocumentChunker.java      BreakIterator sentences → greedy packing (MAX_CHARS 1200, OVERLAP_CHARS 200)
│       │       │
│       │       ├── knowledge/
│       │       │   ├── KnowledgeChunk.java       Entity → knowledge_chunks
│       │       │   ├── ChunkSearchRow.java       Projection interface for native FULLTEXT rows
│       │       │   ├── KnowledgeChunkRepository.java  Native FULLTEXT/LIKE candidate queries, bulk delete
│       │       │   ├── QueryAnalysis.java        record(raw, normalized, terms, fullTextTerms, shortTerms) + booleanQuery()/likeTerm()
│       │       │   ├── QueryAnalyzer.java        Tokenise, stopwords, dedupe, ≤12 terms, ≥3 vs short split
│       │       │   ├── HighlightRange.java       record(start, end, term)
│       │       │   ├── HighlightService.java     analyzeMatch() word-prefix/exact matching + offsets; phraseScore()
│       │       │   ├── PassageRanker.java        Weighted score (0.45/0.30/0.15/0.10), LIKE rescale, sorting
│       │       │   ├── PassageRetriever.java     Chooses FULLTEXT or LIKE candidates by course filter
│       │       │   ├── SearchDtos.java           SearchRequest, ScoreBreakdown, PassageResult, FaqMatchResult, SearchResponse
│       │       │   ├── SearchService.java        Orchestration + history & passage snapshots in one transaction
│       │       │   ├── SearchController.java     POST /api/search
│       │       │   ├── QueryHistory.java         Entity → query_history
│       │       │   ├── QueryResultPassage.java   Entity → query_result_passages
│       │       │   ├── QueryHistoryRepository.java  Own-history paging, counts, popular/unanswered JPQL
│       │       │   ├── QueryResultPassageRepository.java  findByQueryHistoryIdOrderByRankPositionAsc
│       │       │   ├── PopularQueryRow.java      record for aggregated query stats
│       │       │   ├── HistoryDtos.java          HistorySummary, TopFaqSnapshot, HistoryPassage, HistoryDetail
│       │       │   ├── HistoryService.java       Own history list/detail/delete with 403 ownership check
│       │       │   └── HistoryController.java    GET /api/history, GET/DELETE /api/history/{id}
│       │       │
│       │       ├── faq/
│       │       │   ├── Faq.java                  Entity → faqs
│       │       │   ├── FaqRepository.java        Active/details finders + counts
│       │       │   ├── FaqMatcher.java           Strict 4-rule matching (exact/overlap/single-term/keyword) → ≤3 matches
│       │       │   ├── FaqDtos.java              FaqRequest, FaqResponse
│       │       │   ├── FaqService.java           Active list, scoped management, create/update/delete rules
│       │       │   └── FaqController.java        /api/faqs + /api/faqs/manage
│       │       │
│       │       └── admin/
│       │           ├── AdminDtos.java            PopularQuery, RecentDocument, AdminStatsResponse
│       │           ├── AdminStatsService.java    Counts, role/status maps, top queries, unanswered, recent docs
│       │           └── AdminStatsController.java GET /api/admin/stats (ADMIN)
│       │
│       └── test/
│           ├── resources/
│           │   ├── application-test.yml          course_qa_test URL, upload-dir target/test-uploads, async=false, test JWT secret
│           │   └── db/reset-test-data.sql        DELETE all rows + re-insert seed users/categories/courses/FAQs
│           └── java/com/campus/courseqa/
│               ├── support/IntegrationTestSupport.java  @SpringBootTest + @ActiveProfiles("test") + @Sql reset; auth/upload helpers
│               ├── AuthSecurityIntegrationTest.java      (11 tests) login, JWT, RBAC, password, disabled account
│               ├── DocumentIntegrationTest.java          (8 tests) upload, ownership, invalid files, FAILED states, delete, reprocess
│               ├── SearchAndHistoryIntegrationTest.java  (10 tests) FAQ+passages, citations, filters, short terms, privacy, snapshots
│               ├── FaqIntegrationTest.java               (6 tests) FAQ scope, admin, inactive, linking, validation
│               ├── AdminManagementIntegrationTest.java   (5 tests) categories, courses, users, filters, stats
│               ├── document/FileValidatorTest.java       (9 tests)
│               ├── extraction/DocumentChunkerTest.java   (7 tests)
│               ├── extraction/ExtractorsTest.java        (10 tests)
│               ├── extraction/TextNormalizerTest.java    (6 tests)
│               ├── faq/FaqMatcherTest.java               (10 tests)
│               ├── knowledge/HighlightServiceTest.java   (7 tests)
│               ├── knowledge/PassageRankerTest.java      (5 tests)
│               ├── knowledge/QueryAnalyzerTest.java      (8 tests)
│               ├── security/JwtServiceTest.java          (6 tests)
│               └── storage/DocumentStorageTest.java      (5 tests)
│
├── frontend/
│   ├── package.json                  Scripts (dev, build, preview, test, test:e2e) + dependencies
│   ├── package-lock.json             Exact locked dependency tree for reproducible npm install
│   ├── vite.config.js                Vue plugin, dev proxy /api → localhost:8080, preview proxy, Vitest jsdom config
│   ├── index.html                    SPA (Single Page Application) shell + favicon link
│   ├── public/favicon.svg            Teal magnifying-glass logo
│   ├── src/
│   │   ├── main.js                   createApp + Pinia + Router + Element Plus + main.css
│   │   ├── App.vue                   <router-view/>
│   │   ├── api/
│   │   │   ├── http.js               Axios instance: baseURL /api, Bearer header, response unwrap, error normalise, 401 → /login
│   │   │   └── index.js              All endpoint functions by module + downloadDocument() Blob download
│   │   ├── stores/auth.js            Pinia store: token (localStorage 'courseqa_token'), user, role, homePath, login/fetchMe/logout
│   │   ├── router/index.js           Routes + meta.roles + beforeEach guard (public → token → fetchMe → role check)
│   │   ├── layouts/MainLayout.vue    Navy sidebar menu per role, header title, user dropdown (Profile, Sign out)
│   │   ├── components/
│   │   │   ├── HighlightText.vue     Renders text with <mark> segments from highlight offsets (no v-html)
│   │   │   ├── PassageCard.vue       Rank badge, title, course tag, citation line, relevance tooltip, highlighted text, matched term chips, download
│   │   │   ├── FaqAnswerCard.vue     Standard-answer card (primary/secondary), course & linked-material tags, match score
│   │   │   ├── StatusTag.vue         Document status → coloured el-tag
│   │   │   ├── DocumentManagement.vue  Upload dialog, filters, table with polling, edit dialog, chunks drawer, delete/reprocess/download
│   │   │   └── FaqManagement.vue     Filters, FAQ table, create/edit dialog (course, linked document, priority, active)
│   │   ├── views/
│   │   │   ├── LoginView.vue         Split hero + sign-in card + demo account table ("Use" buttons)
│   │   │   ├── ProfileView.vue       Account descriptions + change-password form with validation rules
│   │   │   ├── student/
│   │   │   │   ├── StudentSearchView.vue  Question textarea, course select, example chips, FAQ cards, passages, no-result tips
│   │   │   │   ├── HistoryView.vue        Paged table, detail drawer (FAQ snapshot + passages + warnings), run again, delete
│   │   │   │   └── CoursesView.vue        Course cards + materials dialog with download
│   │   │   ├── instructor/InstructorDashboard.vue  Stats, recent documents, my courses, quick actions
│   │   │   └── admin/
│   │   │       ├── AdminDashboard.vue     Stat grid, top queries, unanswered queries, recent documents
│   │   │       ├── UsersView.vue          User table, filters, create/edit/reset-password dialogs, delete
│   │   │       ├── CategoriesView.vue     Category table + dialog
│   │   │       └── AdminCoursesView.vue   Course table + dialog (category & instructor selects)
│   │   ├── utils/
│   │   │   ├── highlight.js          buildSegments(text, ranges) → plain/highlight segments; highlightedTerms()
│   │   │   └── format.js             formatDateTime, formatFileSize, DOCUMENT_STATUS, statusMeta, citationText, roleLabel, errorMessage
│   │   └── styles/main.css           CSS variables (course palette), layout, cards, passage/FAQ cards, stat cards, login, search hero
│   └── tests/
│       ├── highlight.spec.js         (5 tests) segment builder edge cases
│       ├── HighlightText.spec.js     (3 tests) <mark> rendering + XSS escaping
│       ├── format.spec.js            (4 tests) formatters & citations
│       └── e2e/smoke.e2e.mjs         Real-Chrome 14-check workflow test + screenshots (run with npm run test:e2e)
│
└── docs/
    ├── 00-project-management/
    │   ├── development-plan.md       Honest status, recovery plan, risk register, rubric self-assessment
    │   └── environment-report.md     Verified tool versions, network findings, changes made to the Mac
    ├── 01-requirements/
    │   ├── requirements-analysis.md  Official requirements (T5-xx, G-xx) vs engineering decisions (D-01…D-16), FR/NFR
    │   └── requirement-traceability-matrix.md  Requirement → code → tests → evidence
    ├── 02-design/
    │   ├── system-architecture.md    High-level diagram, layers, request lifecycle, design trade-offs
    │   ├── database-design.md        ERD, column notes, referential actions, indexes, SQL examples, integrity
    │   ├── workflows.md              State machine, flowcharts, sequence diagrams, FAQ decision flow, scoring formula, RBAC matrix
    │   ├── ui-wireframes.md          ASCII wireframes per screen + screenshots references
    │   └── api-specification.md      Every endpoint with request/response JSON and error format
    ├── 03-testing/
    │   └── test-plan-and-results.md  Strategy, 118 backend tests, 12 frontend tests, 14 E2E checks, 26 manual checks, limitations
    ├── 04-change-requests/           (empty — ready for the Day 6 requirement change)
    ├── 05-peer-testing/              (empty — ready for Day 8)
    ├── 06-report/
    │   └── ai-usage-log.md           Honest AI usage log with 8 real issues observed and fixed
    ├── 07-defence/                   ← THIS PACKAGE (README + 14 files)
    ├── glossary/
    │   └── project-technical-glossary.md  Cumulative glossary
    └── screenshots/                  01-login.png … 08-admin-users.png (real E2E screenshots)
```

## How files communicate (quick map)

```
Browser (Vue view)
  → api/index.js function → api/http.js Axios (adds Bearer JWT)
  → Vite proxy /api → Spring Boot on :8080
  → SecurityFilterChain (JwtAuthenticationFilter → role rules)
  → *Controller (@Valid request DTO, @PreAuthorize)
  → *Service (ownership/business checks, @Transactional)
  → *Repository (Spring Data JPA / native SQL) → MySQL
  → DTO record → JSON → Vue renders (Element Plus + HighlightText)
Uploads additionally: DocumentService → FileValidator → DocumentStorage → disk
  (after commit) DocumentProcessingDispatcher → DocumentProcessingService → Extractor → Normalizer → Chunker → knowledge_chunks
```
