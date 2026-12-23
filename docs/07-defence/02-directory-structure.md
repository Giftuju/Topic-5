# 2. Complete Project Directory Structure

Repository root: `course-qa/` (inside `/Users/mac/Documents/School Files/3rd Year/1st Sems/2 weeks project/`).
The tree below lists **every tracked file** (**232 files** after 24 Dec 2026: 230 after the
23 Dec 2026 final development work, which added the final 23-slide PowerPoint deck
`slides/courseqa-defence-slides.pptx` on top of the 229 files from the 22 Dec official-document
corrections and evening audit; no files were added or removed by the early 24 Dec peer-testing
fix/evidence commits; later on 24 Dec two ERD files were added — `docs/02-design/CourseQ-ERD.drawio`
and `docs/02-design/CourseQ-ERD.png`; the first version of this package listed 183 files). Generated folders that are **not** part of the
repository are shown only for orientation:

* `backend/target/` — Maven build output (compiled classes, test reports, JAR) — ignored by Git
* `backend/data/uploads/` — runtime storage for uploaded documents (UUID file names) — ignored by Git
* `frontend/node_modules/` — installed npm dependencies (~205 MB) — ignored by Git
* `frontend/dist/` — production build output — ignored by Git
* `.git/` — Git internal database (branch `main`, 54 commits: 18, 19, 21, 22, 23 and 24 Dec 2026)

```
course-qa/
│
├── README.md                         Setup guide, accounts, test commands, API & security summary
├── AGENTS.md                         Working notes for AI assistants/developers: rules, verified status, schedule, commands, limitations (added 22 Dec 2026)
├── .gitignore                        Ignores target/, node_modules/, dist/, data/, .env, .idea/, .DS_Store …
├── .env.example                      Optional environment overrides (DB_*, JWT_SECRET, APP_* …), no real secrets
│
├── database/
│   ├── init.sql                      Drops/creates `course_qa`: course_app user, 9 tables, constraints,
│   │                                 FULLTEXT index, seed users/categories/courses/FAQs
│   ├── init-test.sql                 Drops/creates `course_qa_test` with the same 9-table schema for tests
│   └── migrations/
│       └── CR-5A_answer_feedback.sql  Upgrade script: adds `answer_feedback` to an existing database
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
│       │       │   ├── HistoryDtos.java          HistorySummary (+feedbackHelpful), TopFaqSnapshot, HistoryPassage, HistoryDetail (+feedback)
│       │       │   ├── HistoryService.java       Own history list (+courseId filter, CR-5B)/detail/delete/feedback, 403 ownership checks
│       │       │   ├── HistoryController.java    GET /api/history?courseId=, GET/DELETE /api/history/{id}, PUT /api/history/{id}/feedback
│       │       │   ├── AnswerFeedback.java       Entity → answer_feedback (CR-5A: helpful, comment, queryHistory, user)
│       │       │   ├── AnswerFeedbackRepository.java  findByQueryHistoryId, findByQueryHistoryIdIn, countByHelpful, Top5 by updatedAt, findAllWithHistoryAndCourse
│       │       │   ├── FeedbackDtos.java         FeedbackRequest (helpful required, comment ≤ 500), FeedbackResponse
│       │       │   ├── LowSatisfactionDtos.java  CR-5A instructor view: LowSatisfactionReport, LowSatisfactionItem
│       │       │   ├── LowSatisfactionService.java  Not-helpful aggregation, own-course scope rules, statistics, latest comment, faqExists
│       │       │   └── LowSatisfactionController.java  GET /api/instructor/low-satisfaction (INSTRUCTOR, ADMIN)
│       │       │
│       │       ├── faq/
│       │       │   ├── Faq.java                  Entity → faqs
│       │       │   ├── FaqRepository.java        Active/details finders + counts
│       │       │   ├── FaqMatcher.java           Strict 4-rule matching (exact/overlap/single-term/keyword) → ≤3 matches; strict CR-5B scope (general FAQs excluded under a filter)
│       │       │   ├── FaqQuestionNormalizer.java  CR-5A duplicate key: NFKC, lower-case, punctuation/whitespace collapsed
│       │       │   ├── FaqDtos.java              FaqRequest, FaqResponse
│       │       │   ├── FaqService.java           Active list (strict CR-5B scope), scoped management, create/update/delete rules, duplicate question → 409
│       │       │   └── FaqController.java        /api/faqs + /api/faqs/manage
│       │       │
│       │       └── admin/
│       │           ├── AdminDtos.java            PopularQuery, RecentDocument, RecentFeedback, AdminStatsResponse (+feedback counts)
│       │           ├── AdminStatsService.java    Counts, role/status maps, top queries, unanswered, recent docs, feedback counts + recent feedback
│       │           └── AdminStatsController.java GET /api/admin/stats (ADMIN)
│       │
│       └── test/
│           ├── resources/
│           │   ├── application-test.yml          course_qa_test URL, upload-dir target/test-uploads, async=false, test JWT secret
│           │   └── db/reset-test-data.sql        DELETE all rows + re-insert seed users/categories/courses/FAQs
│           └── java/com/campus/courseqa/
│               ├── support/IntegrationTestSupport.java  @SpringBootTest + @ActiveProfiles("test") + @Sql reset; auth/upload helpers
│               ├── AuthSecurityIntegrationTest.java      (12 tests) login, JWT, RBAC, password, disabled account
│               ├── DocumentIntegrationTest.java          (9 tests) upload, ownership, invalid files, FAILED states, delete, reprocess
│               ├── SearchAndHistoryIntegrationTest.java  (13 tests) FAQ+passages, citations, strict filters (general FAQ excluded), short terms, privacy, snapshots, CR-5B history filter
│               ├── FaqIntegrationTest.java               (8 tests) FAQ scope, admin, inactive, linking, validation, strict CR-5B course scoping
│               ├── AdminManagementIntegrationTest.java   (6 tests) categories, courses, users, filters, stats
│               ├── FeedbackIntegrationTest.java          (4 tests, CR-5A) submit/update, ownership 403/404/400, cascade, admin stats
│               ├── LowSatisfactionIntegrationTest.java   (5 tests, CR-5A instructor) own-course list + stats, access rules, Convert to FAQ + search recall, duplicates
│               ├── document/FileValidatorTest.java       (9 tests)
│               ├── extraction/DocumentChunkerTest.java   (7 tests)
│               ├── extraction/ExtractorsTest.java        (10 tests)
│               ├── extraction/TextNormalizerTest.java    (6 tests)
│               ├── faq/FaqMatcherTest.java               (10 tests) incl. general FAQ excluded under a course filter
│               ├── faq/FaqQuestionNormalizerTest.java     (4 tests, CR-5A duplicate key)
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
│   │   │   │   ├── StudentSearchView.vue  Question textarea, category-grouped course select (strict filter hint), example chips, FAQ cards, passages, no-result tips, feedback card (CR-5A)
│   │   │   │   ├── HistoryView.vue        Course filter (CR-5B), paged table with Feedback column, detail drawer (feedback + FAQ snapshot + passages), run again, delete
│   │   │   │   ├── FaqBrowseView.vue      Course FAQs page: FAQ cards, course filter (strict: only that course's FAQs), keyword filter (CR-5B)
│   │   │   │   └── CoursesView.vue        Course cards + materials dialog with download
│   │   │   ├── instructor/InstructorDashboard.vue  Stats, recent documents, my courses, quick actions
│   │   │   ├── instructor/LowSatisfactionView.vue   CR-5A official flow: Low-Satisfaction Questions table + prefilled Convert-to-FAQ dialog
│   │   │   └── admin/
│   │   │       ├── AdminDashboard.vue     Stat grid (+ answer feedback), top queries, unanswered queries, recent documents, recent feedback (CR-5A)
│   │   │       ├── UsersView.vue          User table, filters, create/edit/reset-password dialogs, delete
│   │   │       ├── CategoriesView.vue     Category table + dialog
│   │   │       └── AdminCoursesView.vue   Course table + dialog (category & instructor selects)
│   │   ├── utils/
│   │   │   ├── highlight.js          buildSegments(text, ranges) → plain/highlight segments; highlightedTerms()
│   │   │   ├── format.js             formatDateTime, formatFileSize, DOCUMENT_STATUS, statusMeta, citationText, roleLabel, errorMessage
│   │   │   └── faqPrefill.js         CR-5A Convert-to-FAQ prefill (question, keywords, course, priority 10, active; answer empty)
│   │   └── styles/main.css           CSS variables (course palette), layout, cards, passage/FAQ cards, stat cards, login, search hero
│   └── tests/
│       ├── highlight.spec.js         (5 tests) segment builder edge cases
│       ├── HighlightText.spec.js     (3 tests) <mark> rendering + XSS escaping
│       ├── format.spec.js            (4 tests) formatters & citations
│       ├── faqPrefill.spec.js        (3 tests) CR-5A Convert-to-FAQ prefill helper
│       └── e2e/smoke.e2e.mjs         Real-Chrome 28-check workflow test + screenshots incl. CR-5A instructor conversion and strict CR-5B (run with npm run test:e2e)
│
├── slides/                           ← presentation decks
│   ├── courseqa-defence-slides.pptx  Final 23-slide PowerPoint deck with speaker notes (16:9; added 23 Dec 2026)
│   ├── courseqa-defence-slides.html  Earlier self-contained 19-slide HTML preview (open in Chrome; arrow keys; print to PDF)
│   └── README.md                     How to open, present, edit and export the final PowerPoint deck
│
└── docs/
    ├── 00-project-management/
    │   ├── daily-log.md              Honest day-by-day work log (18, 19, 21 Dec; later days appended as work happens)
    │   ├── development-plan.md       Honest status, deadline plan, risk register, rubric self-assessment
    │   └── environment-report.md     Verified tool versions, network findings, changes made to the Mac
    ├── 01-requirements/
    │   ├── requirements-analysis.md  Official requirements (T5-xx, G-xx) vs engineering decisions (D-01…D-16), FR/NFR
    │   └── requirement-traceability-matrix.md  Requirement → code → tests → evidence
    ├── 02-design/
    │   ├── system-architecture.md    High-level diagram, layers, request lifecycle, design trade-offs
    │   ├── database-design.md        ERD, column notes, referential actions, indexes, SQL examples, integrity
    │   ├── CourseQ-ERD.drawio        Editable draw.io ERD (9 tables, 16 foreign keys; added 24 Dec 2026)
    │   ├── CourseQ-ERD.png           High-resolution PNG preview of CourseQ-ERD.drawio
    │   ├── workflows.md              State machine, flowcharts, sequence diagrams, FAQ decision flow, scoring formula, RBAC matrix
    │   ├── ui-wireframes.md          ASCII wireframes per screen + screenshots references
    │   └── api-specification.md      Every endpoint with request/response JSON and error format
    ├── 03-testing/
    │   └── test-plan-and-results.md  Strategy, 134 backend tests, 15 frontend tests, 28 E2E checks, 35 manual checks, final verification 23 Dec, limitations
    ├── 04-change-requests/
    │   ├── 00-change-request-template.md     Blank template
    │   ├── CR-5A-answer-feedback.md          CR-5A record: official text, analysis, impact, migration, results, verification table §8 (22 Dec 2026)
    │   └── CR-5B-course-scoped-filtering.md  CR-5B record: official text, wording review §2, impact, results, verification table §8 (22 Dec 2026)
    ├── 05-peer-testing/
    │   ├── 00-peer-testing-plan.md   Day 8 peer-testing plan, scenario sheet and issue trackers
    │   └── 01-issue-report-template.md  Reproducible GitHub Issue template
    ├── 06-report/
    │   ├── ai-usage-log.md           Honest AI usage log (incl. the 22 Dec correction of the CR interpretation)
    │   └── final-project-report.md   Final report material (deadline deliverable)
    ├── 07-defence/                   ← THIS PACKAGE (README + 14 files)
    ├── glossary/
    │   └── project-technical-glossary.md  Cumulative glossary
    └── screenshots/                  01-login.png … 14-student-converted-faq.png (14 real E2E screenshots)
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
