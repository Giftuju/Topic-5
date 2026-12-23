# 15. Project-Specific Question Bank — 130 Questions with Reference Answers

**How to use:** cover the answer column, answer aloud in your own words, then compare. Every answer
refers to the real code/files. Group difficulty: **A** = beginner/foundation (Q1–Q20),
**B** = database (Q21–Q36), **C** = backend & security (Q37–Q58), **D** = document pipeline
(Q59–Q74), **E** = retrieval, FAQ & history (Q75–Q96), **F** = frontend & API (Q97–Q108),
**G** = testing, process & edge cases (Q109–Q120), **H** = official mid-term change requests
CR-5A / CR-5B (Q121–Q130: Q121–Q126 added 21 December 2026, Q127–Q130 added 22 December 2026
after the official Mid-Term Change document was read verbatim).

---

## Part A — Foundations and project overview (Q1–Q20)

**Q1. What real problem does CourseQ solve?**
Course materials (PDF, Word, text, Markdown) are long and scattered; students waste time hunting for a
definition and cannot verify where an answer comes from; instructors answer the same questions
repeatedly and cannot see what students ask most. CourseQ turns uploaded materials into searchable
knowledge chunks, answers with cited passages and prioritised standard FAQs, keeps private query
history and gives administrators aggregated learning analytics.

**Q2. Which three roles exist, and what may each do?**
`STUDENT` (`user/Role.java`): search, read FAQ answers and cited passages, download ready documents,
view own history, change own password. `INSTRUCTOR`: everything a student can do plus upload to own
courses, manage own documents, maintain FAQs for own courses. `ADMIN`: manage categories, courses,
users/roles, the whole document repository, all FAQs including general ones, and view the dashboard.
Server-side checks enforce these rules (`@PreAuthorize` + ownership checks).

**Q3. Which upload formats are supported and which is explicitly not?**
Text-based **PDF**, **DOCX**, **TXT** and **MD** (`FileValidator.ALLOWED_EXTENSIONS =
{pdf, docx, txt, md}`). Scanned/image-only PDFs are **not** supported because OCR (Optical Character
Recognition) is not required; they are stored but end in status `FAILED` with an explanatory message.

**Q4. Describe end-to-end what happens after a student presses Search.**
`StudentSearchView.vue` calls `searchApi.search({query, courseId})` → Axios adds the JWT → Vite
proxies `/api/search` → `JwtAuthenticationFilter` authenticates → `SearchController` validates the
`SearchRequest` → `SearchService` analyses the query, matches FAQs (`FaqMatcher`), retrieves
candidates from MySQL FULLTEXT (`PassageRetriever`), re-ranks them (`PassageRanker`), saves history
and snapshots, returns `SearchResponse` → Vue renders `FaqAnswerCard`s and `PassageCard`s with
highlighted terms (`HighlightText`).

**Q5. What is a knowledge chunk and why not search whole documents?**
A chunk is a passage of roughly ≤ 1200 characters (≈ 200 words, up to 200 characters overlap) produced
by `DocumentChunker`, stored in `knowledge_chunks` with index, section, pages and offsets. Whole
documents would return huge, unfocused results and produce poor relevance ranking; chunks give
focused answers, allow precise citations and make highlighting meaningful.

**Q6. Why are FAQ answers shown first, and what guarantees they don't replace document results?**
The FAQ is the instructor's curated standard answer; showing it first rewards common questions.
`SearchService` returns `faqMatches` and `passages` as two independent lists and computes
`answerMode` (`FAQ_AND_PASSAGES`, `FAQ_ONLY`, `PASSAGES_ONLY`, `NO_RESULTS`). `FaqMatcher` uses strict
thresholds (exact; ≥2 matched terms with precision & recall ≥ 0.5; single-term recall ≥ 1/3;
keyword-assisted ≥ half query terms), so irrelevant FAQs are rejected and passages are always shown.

**Q7. Why Spring Boot 4.2.1 with Java 27?**
The Mac already had Oracle JDK 27; `start.spring.io` metadata officially lists Java 27 for Spring
Boot 4.2.x, so no risky Java 21 install was needed. `4.2.0.RELEASE` returned 404 on Maven Central, so
`4.2.1` (verified 200) was used. Boot 4 renamed the web starter to `spring-boot-starter-webmvc`.

**Q8. Why was Java 21 not installed?**
Two earlier Homebrew downloads failed on the slow network (≈ 9 MB and ≈ 21 MB of ≈ 200 MB). Checking
the Initializr metadata showed Java 27 is supported; using the working JDK avoided another large
download and left the existing installation untouched.

**Q9. Distinguish authentication and authorisation in CourseQ.**
Authentication = who you are: `POST /api/auth/login` verifies username + BCrypt password and returns a
JWT; every later request proves identity with `Authorization: Bearer <jwt>`. Authorisation = what you
may do: `SecurityConfig` URL rules, `@PreAuthorize` role annotations on controllers, and ownership /
scope checks inside services (`DocumentService.requireManageAccess`, `HistoryService.findOwned`,
`FaqService.requireManageAccess`, …).

**Q10. How is the backend organised into layers?**
Packages under `com.campus.courseqa`: `config` (security, properties, thread pool), `security` (JWT,
principal, filter, current user), domain packages `auth, user, course, document, knowledge, faq, admin`
with `*Controller` (HTTP + validation + role gate) → `*Service` (business rules, ownership,
transactions) → `*Repository` (Spring Data JPA + native SQL) and entities; `storage` and `extraction`
for the document pipeline; `common` for errors/pagination/exceptions.

**Q11. Where are uploaded files stored and what does the database store?**
Files on local disk under `app.storage.upload-dir` (default `backend/data/uploads/`) with a
server-generated name `UUID.ext` (`DocumentStorage.store`). The database (`course_documents`) stores
metadata: course, uploader, title, description, original filename (display only), stored filename,
extension, content type, size, status, error message, chunk count, extracted char count, processed
timestamp. Extracted text lives in `knowledge_chunks`.

**Q12. What is the difference between asynchronous and synchronous processing modes?**
`app.processing.async` (`AppProperties.Processing`). `true` (default, production): after the upload
transaction commits, `DocumentProcessingDispatcher` submits the job to `documentTaskExecutor`; the
upload response shows `UPLOADED`/`PROCESSING` and the UI polls. `false` (test profile): processing
runs inside the upload request so the response already shows `READY` or `FAILED` — deterministic for
tests.

**Q13. Which thread pool processes documents and what happens if it is saturated?**
`AsyncConfig.documentTaskExecutor` (`ThreadPoolTaskExecutor`, core 2, max 4, queue 50, prefix
`doc-proc-`, waits up to 30 s on shutdown). If the queue rejects a task (`TaskRejectedException`),
`DocumentProcessingDispatcher.submit` calls `processingService.markFailed(id, "The server is busy
right now. Please click Reprocess in a moment")`.

**Q14. What is `application-test.yml` for and how do tests avoid corrupting development data?**
It points the test profile at database `course_qa_test` (created by `database/init-test.sql`), sets
`app.storage.upload-dir: ./target/test-uploads`, `app.processing.async: false`, and a test JWT
secret. Integration tests commit real data (InnoDB FULLTEXT needs commits), but
`IntegrationTestSupport` runs `@Sql("/db/reset-test-data.sql")` before every test to clear and
re-seed the test database. The real `course_qa` database is never touched by the tests.

**Q15. Name the seeded accounts and their course ownership.**
`admin / Admin@123`; `instructor1 / Instructor@123` (Dr. Daniel Okafor — owns CS301 Database Systems,
SE302 Software Engineering); `instructor2 / Instructor@123` (Dr. Grace Adeyemi — owns CS305 Operating
Systems, DS310 Introduction to Data Science); `student1` and `student2 / Student@123`. Categories:
Computer Science, Software Engineering, Data Science. Five seed FAQs (ids 1–5).

**Q16. What is `answerMode` and what values can it have?**
A `SearchResponse` field computed in `SearchService`: `FAQ_AND_PASSAGES` (both lists non-empty),
`FAQ_ONLY`, `PASSAGES_ONLY`, `NO_RESULTS`. The frontend uses it to decide which sections/empty state
to render.

**Q17. What does the admin dashboard show and how does it protect privacy?**
`GET /api/admin/stats` (`AdminStatsController`, ADMIN only) returns user counts by role, active
users, categories, courses, documents by status, chunks, FAQs, total queries, no-result queries,
queries in the last 7 days, top 10 queries, top 10 unanswered queries and the 5 most recent
documents. Query analytics use `GROUP BY normalized_query` and expose only question text, counts
and last-asked time — never student ids or individual histories.

**Q18. What are the main limitations of the current implementation?**
No OCR (scanned PDFs fail); no stemming in MySQL FULLTEXT (prefix wildcards and FAQ keywords
compensate); 2-character terms use a LIKE fallback; no page numbers for DOCX/TXT/MD (never
invented); single-node local file storage; large global Element Plus bundle (~1 MB uncompressed);
no load testing; optional LLM/vector extensions not implemented.

**Q19. What is the status of optional features such as an LLM integration?**
Deliberately not implemented: the brief required completing the mandatory full-text retrieval system
first. The retrieval layer already produces grounded passages with citations in `SearchResponse`, so
a future `AnswerSynthesisService` could consume the same DTO to generate an LLM answer and keep the
application working when the external service is unavailable.

**Q20. What is `AppProperties` and which settings can be overridden by environment variables?**
`config/AppProperties.java` is a `@ConfigurationProperties(prefix = "app")` class bound from
`application.yml`: `storage.uploadDir` (`APP_UPLOAD_DIR`), `processing.async`
(`APP_PROCESSING_ASYNC`), `upload.maxFileSizeBytes` (20971520), `search.maxResults` (5),
`search.maxCandidates` (50), `security.jwt.secret` (`JWT_SECRET`), `security.jwt.expirationMinutes`
(`JWT_EXPIRATION_MINUTES`, 120). Database settings use `DB_HOST/DB_PORT/DB_NAME/DB_USERNAME/DB_PASSWORD`.

---

## Part B — Database (Q21–Q36)

**Q21. How many tables exist and what is each for?**
Eight tables in `database/init.sql`: `users` (accounts + roles), `course_categories` (top-level
grouping), `courses` (code, category, instructor), `course_documents` (file metadata + processing
state), `knowledge_chunks` (searchable passages + FULLTEXT index), `faqs` (standard Q&A, optional
course/document), `query_history` (one row per search + FAQ snapshot), `query_result_passages`
(ranked passage snapshots per search).

**Q22. Why are `course_documents` and `knowledge_chunks` separate tables?**
A document is one file with one processing state, owner, course and title, while it produces many
chunks, each with its own position, section, pages, offsets and text. Separating them gives a 1:N
relationship, lets chunk rows carry the FULLTEXT index and keeps document metadata stable during
reprocessing (old chunks deleted and replaced in one transaction).

**Q23. What primary-key strategy is used?**
Every table has `id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY`, mapped in JPA with
`@GeneratedValue(strategy = GenerationType.IDENTITY)` — the database assigns the id on insert. Seed
rows use explicit ids 1–5 (users), 1–3 (categories), 1–4 (courses), 1–5 (FAQs), and each table's
`AUTO_INCREMENT` is set to 100 so new rows never collide with seeds.

**Q24. Explain CASCADE, RESTRICT and SET NULL with real examples from this schema.**
CASCADE: deleting a document deletes its `knowledge_chunks` (`fk_chunks_document`) and deleting a
history row deletes its `query_result_passages` (`fk_passages_history`). RESTRICT: a course with
documents cannot be deleted (`fk_documents_course`), an instructor who owns courses cannot be deleted
(`fk_courses_instructor`). SET NULL: deleting a document sets `query_result_passages.chunk_id` and
`document_id` to NULL and `faqs.document_id` to NULL; deleting a FAQ sets `query_history.top_faq_id`
to NULL — history snapshots stay readable.

**Q25. Why does `query_result_passages` store snapshot columns?**
Because history must show what the student actually saw. When a document is edited/deleted its chunks
change or disappear; the snapshot columns (`passage_text`, `document_title_snapshot`,
`course_code_snapshot`, `section_title_snapshot`, `page_start_snapshot`, `page_end_snapshot`,
`chunk_index_snapshot`) preserve the displayed content and citation, and the API sets
`sourceAvailable=false` when the live `document_id` is NULL.

**Q26. What happens in the database when an instructor deletes a READY document?**
`DocumentService.delete` first runs the bulk JPQL delete of its chunks (`deleteByDocumentId`), then
`documentRepository.deleteById(id)`. In the database: chunk rows are already gone (the FK would CASCADE
anyway), `query_result_passages.chunk_id`/`document_id` for old results become NULL, `faqs.document_id`
becomes NULL. After commit the stored file is removed by `storage.deleteQuietly`. History entries and
their text snapshots remain.

**Q27. What happens when an FAQ is deleted?**
`DELETE /api/faqs/{id}` deletes the `faqs` row. `query_history.top_faq_id` becomes NULL (ON DELETE
SET NULL) while `top_faq_question` and `top_faq_answer` snapshots stay; `HistoryService` then returns
`topFaq.faqStillExists = false` with the original question/answer.

**Q28. Why is `query_history.course_id` nullable with ON DELETE SET NULL?**
A search may have no course filter (NULL). If a filter was applied and the course is later deleted,
the history row must survive; SET NULL plus `course_name_snapshot` keeps the entry readable
("CS301 - Database Systems" snapshot remains).

**Q29. Which index powers search and on which columns? Why both?**
`FULLTEXT KEY ft_chunks_content (content, section_title)` on `knowledge_chunks`. Query terms can
occur in the passage text or in the nearest heading; including `section_title` lets heading words
match (e.g. "Collision Resolution") and raises MySQL's relevance. The `MATCH(content, section_title)`
call must list exactly those two columns.

**Q30. List the UNIQUE constraints and their purpose.**
`users.username`, `users.email` (no duplicate accounts), `course_categories.name` (no duplicate
category; ai_ci collation makes it case-insensitive), `courses.code` (no duplicate course code),
`course_documents.stored_filename` (one row per stored file), `knowledge_chunks(document_id,
chunk_index)` (no duplicate chunk positions), `query_result_passages(query_history_id, rank_position)`
(one row per rank per query). Services pre-check duplicates and return friendly 409 messages; the
constraints are the final safety net.

**Q31. Which CHECK constraints exist?**
`chk_users_role`: role in STUDENT/INSTRUCTOR/ADMIN. `chk_documents_status`: status in
UPLOADED/PROCESSING/READY/FAILED. `chk_documents_size`: `file_size > 0`. MySQL 8 enforces them.

**Q32. Why is `original_filename` never used as a disk path?**
It is attacker-controlled (e.g. `../../etc/passwd` or a very long name). `DocumentStorage` generates
its own `UUID.ext` and `resolveSafely` verifies the strict pattern and that the resolved path stays
inside the upload directory. `original_filename` is sanitised (path stripped, control characters
removed, ≤ 255 chars) and used only for display and the download header.

**Q33. Why is `normalized_query` stored separately from `query_text`?**
`query_text` is what the student typed (e.g. "What is database normalization?"). `normalized_query`
is the content terms joined by spaces ("database normalization") from `QueryAnalysis`. It is the
grouping key for analytics: two different phrasings with the same keywords count as one popular
question, and it matches the `idx_history_normalized` prefix index.

**Q34. State the cardinalities between users and the entities they own.**
A user (instructor) 1:N `courses`; a user (uploader) 1:N `course_documents`; a user (creator) 1:N
`faqs`; a user (student) 1:N `query_history`. A course 1:N `course_documents` and 1:N `faqs`
(optional scope); a document 1:N `knowledge_chunks` and 1:N `faqs` (optional); a history row 1:N
`query_result_passages`. Categories 1:N courses. All are drawn in the ERD in `04-architecture-and-database.md`.

**Q35. Why `DATETIME(6)` in MySQL and `Instant` in Java?**
`DATETIME(6)` stores microsecond precision without time zone; `Instant` is a UTC time point.
Hibernate is configured with `hibernate.jdbc.time_zone=UTC` (application.yml) and JPA lifecycle
callbacks (`@PrePersist`, `@PreUpdate`) set `Instant.now()`. The JSON API returns ISO-8601 UTC
instants; the frontend formats them in the browser's local time.

**Q36. What does `spring.jpa.hibernate.ddl-auto: validate` do, and why not `update` or `create`?**
`validate` checks at startup that every entity mapping matches the existing SQL schema and fails
fast on mismatch — the schema is owned by `database/init.sql` (the deliverable SQL script), not
generated by Hibernate. `update` would silently alter tables and hide inconsistencies; `create`
would destroy data on every restart.

---

## Part C — Backend, security & authorisation (Q37–Q58)

**Q37. Walk through login step by step.**
`AuthController.login` (`@Valid LoginRequest`) → `AuthService.login` calls
`authenticationManager.authenticate(UsernamePasswordAuthenticationToken(username, password))` →
`DaoAuthenticationProvider` loads `UserPrincipal` via `CustomUserDetailsService` →
`UserRepository.findByUsername` → checks `isEnabled()` (active) and `BCryptPasswordEncoder.matches`
→ on success `JwtService.generateToken(principal)` and response `{ token, tokenType: "Bearer",
expiresInSeconds, user }`. Any `AuthenticationException` becomes 401 `UNAUTHORIZED` with the same
message "Invalid username or password".

**Q38. What is BCrypt and where is the hash stored?**
BCrypt is a deliberately slow, salted password-hashing function (strength 10 here) designed to resist
brute-force attacks; the salt is embedded in the hash string. Stored in `users.password_hash`
VARCHAR(100) (BCrypt output is 60 chars). `BCryptPasswordEncoder` is the single `PasswordEncoder`
bean in `SecurityConfig`. Plain passwords are never stored or returned.

**Q39. What does a JWT contain and how is it signed in CourseQ?**
`JwtService.generateToken`: subject = user id string, claims `username` and `role`, `iat` now, `exp`
now + `expirationMinutes` (120 default). Signed with HMAC-SHA256 (`Jwts.SIG.HS256`) using a secret
key (`Keys.hmacShaKeyFor(secret)`); the constructor rejects secrets shorter than 32 bytes (256 bits).
A real decoded payload: `{"sub":"1","username":"admin","role":"ADMIN","iat":1797556860,"exp":1797564060}`.

**Q40. Where is the JWT checked on each request and why reload the user from the database?**
`JwtAuthenticationFilter.doFilterInternal` (a `OncePerRequestFilter` registered before
`UsernamePasswordAuthenticationFilter`). It reads `Authorization: Bearer …`, calls
`jwtService.extractUserId(token)` (verifies signature and expiry), then
`userRepository.findById(userId).filter(User::isActive)`. Reloading means a disabled account or a
changed role takes effect on the very next request, even though the token itself is still valid.

**Q41. Why is the API stateless and why is CSRF disabled?**
No HTTP session is created (`SessionCreationPolicy.STATELESS`); every request carries its JWT. CSRF
(Cross-Site Request Forgery) attacks rely on the browser automatically sending cookie credentials;
CourseQ's token is stored in `localStorage` and attached explicitly by Axios as a header, which a
malicious third-party site cannot do. Hence `csrf(csrf -> csrf.disable())` is safe and statelessness
suits the Vue SPA.

**Q42. What does `@PreAuthorize("hasRole('ADMIN')")` do, and why do authorities start with `ROLE_`?**
`@EnableMethodSecurity` in `SecurityConfig` activates method-level security. `hasRole('ADMIN')`
checks for an authority named `ROLE_ADMIN`; `UserPrincipal.getAuthorities()` therefore returns
`new SimpleGrantedAuthority("ROLE_" + role.name())`. If the check fails, Spring throws
`AccessDeniedException`, mapped by `GlobalExceptionHandler` to 403 `FORBIDDEN`.

**Q43. Give two ownership checks that roles alone cannot express.**
(1) `DocumentService.requireManageAccess`: an INSTRUCTOR may edit/delete/reprocess/chunks only a
document whose `uploadedBy` id equals `principal.getId()`; another instructor gets 403 "You can only
manage documents that you uploaded". (2) `HistoryService.findOwned`: a student may read/delete only a
history row whose `user.id` equals `currentUser.id()`; otherwise 403 "You can only view your own
query history".

**Q44. What happens if a student calls `POST /api/documents` directly with curl and a valid student JWT?**
The request is authenticated by `JwtAuthenticationFilter`, then `DocumentController.upload` is guarded
by `@PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")`, so Spring Security denies it → 403
`FORBIDDEN` JSON. `DocumentService.requireUploadRole` is a second check inside the service. Tested in
`DocumentIntegrationTest.studentsAndOtherInstructorsCannotUploadOrModifyForeignDocuments`.

**Q45. How does an admin disable a user, and what happens to their existing token?**
`PUT /api/admin/users/{id}` with `active: false` (`UserService.update`). The next request with any
existing token fails `filter(user -> user.isActive())` in `JwtAuthenticationFilter`, so the user stays
anonymous and receives 401; login is also rejected because `DaoAuthenticationProvider` checks
`isEnabled()`. Verified by `AuthSecurityIntegrationTest.disabledAccountCanNoLongerSignIn`.

**Q46. Why can't an administrator demote or delete themselves, or remove the last active admin?**
`UserService.update` rejects `isSelf && (roleChanged || beingDisabled)` with 400 "You cannot change
your own role or disable your own account"; and if the target is an active ADMIN being demoted or
disabled, `countByRoleAndActiveTrue(ADMIN) − 1 == 0` → 409 "At least one active administrator account
must remain". `UserService.delete` rejects deleting oneself with 400. These prevent lock-out.

**Q47. Why can't an instructor who owns courses be deleted? What is done instead?**
`UserService.delete` checks `courseRepository.findAllWithDetails()` for courses instructed by the
user → 409 "Cannot delete user: they are assigned to N course(s). Reassign the courses or disable the
account instead"; also blocks when they own documents (`countByUploadedById > 0`) or authored FAQs
(`countByCreatedById > 0`). The supported action is disabling the account (`active = false`).

**Q48. How is a new password validated, and which class holds the rule?**
`user/PasswordPolicy.java`: `REGEX = ^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)(?=.*[^A-Za-z0-9]).{8,72}$` and a
human message. It is used by `@Pattern` on `CreateUserRequest.password`, `ResetPasswordRequest.newPassword`
and `ChangePasswordRequest.newPassword`. `AuthService.changePassword` additionally checks the current
password (`matches` → else 400 `INVALID_CURRENT_PASSWORD`) and rejects reusing the same password
(400 `SAME_PASSWORD`).

**Q49. What JSON is returned for missing/invalid tokens versus bad credentials?**
Missing/invalid/expired token: HTTP 401 from `SecurityConfig`'s authentication entry point:
`{"status":401,"error":"Unauthorized","code":"UNAUTHENTICATED","message":"Authentication is required to access this resource","path":"/api/…"}`.
Wrong credentials: `AuthService` throws `UnauthorizedException` → `GlobalExceptionHandler` →
`{"status":401,"error":"Unauthorized","code":"UNAUTHORIZED","message":"Invalid username or password","path":"/api/auth/login","fieldErrors":null}`.
Authenticated but not allowed: 403 `FORBIDDEN`.

**Q50. What is `GlobalExceptionHandler` and give three of its mappings.**
`common/GlobalExceptionHandler.java`, annotated `@RestControllerAdvice`, has `@ExceptionHandler`
methods returning `ResponseEntity<ApiError>`. Examples: `ApiException` → its own status/code/message;
`MethodArgumentNotValidException` → 400 `VALIDATION_FAILED` with a `fieldErrors` map;
`MaxUploadSizeExceededException` → 413 `FILE_TOO_LARGE`; `DataIntegrityViolationException` → 409
`DATA_CONFLICT`; `AccessDeniedException` → 403 `FORBIDDEN`; `Exception` → 500 `INTERNAL_ERROR`
(details logged, generic message returned).

**Q51. What is the `ApiError` shape and why is it useful to the frontend?**
`record ApiError(Instant timestamp, int status, String error, String code, String message, String path,
Map<String,String> fieldErrors)`. Every failure — from controllers, services or the security filter —
has the same shape, so `src/api/http.js` normalises errors once and views show
`errorMessage(err)` (first `fieldErrors` message or `message`).

**Q52. Where does validation happen? Give two Bean Validation and two business-validation examples.**
Bean Validation (annotations on DTO records, triggered by `@Valid` in controllers): `@NotBlank
@Size(max=500)` on `SearchRequest.query`; `@Pattern(PasswordPolicy.REGEX)` on new passwords;
`@Email`, `@Size`, `@Min/@Max` on priority. Business validation in services: course `code` must be
unique (case-insensitive, 409) and instructor must have role INSTRUCTOR (400); FAQ's linked document
must belong to the FAQ's course (400); an FAQ cannot be created by an instructor without their own
course (403); document link conflicts when moving documents (409).

**Q53. What does `@Transactional` do and where is it used?**
It starts a database transaction before the method and commits on return or rolls back on a runtime
exception, using the `PlatformTransactionManager` (HikariCP + MySQL). It is on every public write
method (`DocumentService.upload/update/delete/reprocess`, `SearchService.search`, `FaqService.*`,
`UserService.*`, `CourseService.*`, `AuthService.changePassword`, …) and `readOnly = true` on read
methods so Hibernate can skip dirty checking and the connection is configured read-only.

**Q54. Why does `DocumentProcessingService` use `TransactionTemplate` instead of `@Transactional`?**
Because it needs several short, separately committed transactions around a long non-database step:
tx1 commits `PROCESSING` (so the UI can see it), extraction/chunking runs outside any transaction, tx2
atomically replaces chunks and sets `READY`, and on error tx3 sets `FAILED`. A single `@Transactional`
method would hide `PROCESSING` until the end and could roll back the FAILED status together with the
error.

**Q55. Why is `@Modifying(flushAutomatically = true, clearAutomatically = true)` used on `deleteByDocumentId`?**
It is a bulk JPQL `DELETE` that bypasses the persistence context. `flushAutomatically` first writes
pending changes; `clearAutomatically` detaches entities (otherwise stale managed `KnowledgeChunk`
objects would still reference a deleted `CourseDocument` and Hibernate would throw
`TransientPropertyValueException` at flush). After clearing, the document is re-loaded fresh before
new chunks are inserted (`DocumentProcessingService`) or `deleteById` is called (`DocumentService.delete`).

**Q56. How is CORS configured, and why is it not needed during development?**
`SecurityConfig.corsConfigurationSource()` allows origins `http://localhost:5173`,
`http://127.0.0.1:5173`, `http://localhost:4173`, `http://127.0.0.1:4173`, methods
GET/POST/PUT/DELETE/OPTIONS, headers `Authorization`, `Content-Type`, max age 3600 s on `/api/**`.
In development the browser calls the Vite dev server on :5173, which proxies `/api` to :8080 — same
origin — so the browser never makes a cross-origin request; the CORS bean is a safety net for direct
calls.

**Q57. Which protections against SQL injection are in place?**
All JPA/JPQL queries use named-parameter binding (`:id`, `:booleanQuery`, `:term`), never string
concatenation. The only dynamic SQL fragment is the FULLTEXT `:booleanQuery`, which `QueryAnalyzer`
builds exclusively from `[a-z0-9]+` tokens with `*` appended (regex `[\p{L}\p{N}]+`; then
`term + "*"`), so characters like `+ - " ( ) ; --` never reach SQL. `QueryAnalyzerTest` asserts every
boolean-query part matches `[a-z0-9]+\*`.

**Q58. How does `CurrentUser` work and why use it instead of reading `SecurityContextHolder` everywhere?**
`security/CurrentUser.require()` reads `SecurityContextHolder.getContext().getAuthentication()`, checks
it holds a `UserPrincipal`, or throws `UnauthorizedException`; `id()` returns `require().getId()`.
Services inject this component (`DocumentService`, `FaqService`, `HistoryService`, `SearchService`,
`CourseService`, `UserService`, `AuthService`), centralising the lookup and making the dependency
explicit in constructors.

---

## Part D — Document pipeline (Q59–Q74)

**Q59. List the upload steps in order (`DocumentService.upload`).**
1) `currentUser.require()` + `requireUploadRole`; 2) course lookup (404) and ownership check for
instructors (403); 3) `fileValidator.validate(file)`; 4) `storage.store(stream, extension)`; 5)
sanitise original filename, derive title, validate lengths; 6) load uploader, create `CourseDocument`
(status UPLOADED), `save`; 7) `processingDispatcher.dispatchAfterCommit(id)`; 8) reload with details
and return `DocumentResponse`. Any runtime error after storing deletes the file again.

**Q60. How does `FileValidator` verify a file beyond its extension?**
PDF: first 5 bytes must be `%PDF-`. DOCX: first bytes `P`,`K` and a `ZipInputStream` scan (up to 500
entries) must find `[Content_Types].xml` and `word/document.xml`. TXT/MD: no NUL byte in the first
8192 bytes and the whole file must decode as strict UTF-8 (`TextNormalizer.decodeUtf8Strict`).
Extension itself must be one of `pdf, docx, txt, md`; empty files and files over
`app.upload.maxFileSizeBytes` (20 MB) are rejected first.

**Q61. Why are some problems HTTP 400 at upload and others a FAILED document state?**
400 is used for files that should never enter the system: empty, too large, wrong extension, or
content that clearly is not the claimed format (magic-byte/ZIP/UTF-8 checks in `FileValidator`).
`FAILED` is used for files that are plausibly the claimed format but cannot be processed into text:
scanned/blank PDF, password-protected PDF/DOCX, corrupted Office package, missing stored file —
detected during extraction and stored in `course_documents.status/error_message` by
`DocumentProcessingService.markFailed`, so the instructor sees the reason in the table.

**Q62. How is the stored filename generated and how is path traversal prevented?**
`UUID.randomUUID() + "." + extension` in `DocumentStorage.store`. `resolveSafely` rejects any name
not matching `^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\.(pdf|docx|txt|md)$`,
resolves inside `rootDir` (absolute, normalised) and checks `resolved.startsWith(rootDir)`. The
client's original filename is never used for a path. `DocumentStorageTest` checks rejection of
`../outside.txt`, `../../etc/passwd`, `/tmp/notes.txt`, invalid extensions and that a file outside
the upload directory is never deleted.

**Q63. What happens if the database insert fails after the file has been stored?**
In `DocumentService.upload` the steps after `storage.store(...)` are wrapped in
`try { … } catch (RuntimeException ex) { storage.deleteQuietly(storedFilename); throw ex; }`, so no
orphan file is left in `backend/data/uploads/` and the original exception still reaches
`GlobalExceptionHandler` (e.g. 409 `DATA_CONFLICT` or 500).

**Q64. How does PDF extraction preserve page numbers, and why are section titles `null`?**
`PdfTextExtractor` loops `page = 1..pageCount`, sets `stripper.setStartPage(page); setEndPage(page)`,
gets that page's text, splits it into paragraphs (`\R\s*\R+`) and records
`ExtractedBlock(paragraph, page, null)`. Section titles are deliberately not guessed for PDFs because
PDF text has no reliable heading structure — the requirement says do not invent citations; the
chunker later computes `page_start`/`page_end` from these real page numbers.

**Q65. How does the DOCX extractor identify section titles and tables?**
It iterates `XWPFDocument.getBodyElements()` in document order. For each `XWPFParagraph` it
normalises the text; if `paragraph.getStyle()` (style id) lower-cased starts with `"heading"` or is
`"title"`/`"subtitle"`, the paragraph text becomes `currentSection` (truncated to 255). Every
following block gets that `sectionTitle`. Each `XWPFTable` row becomes a block with non-empty cell
texts joined by `" | "` (e.g. "Unit testing | Verify one function or class in isolation | Developer").
Page numbers are always null for DOCX.

**Q66. How does the Markdown extractor treat headings, lists, code blocks and inline markup?**
`MarkdownExtractor` reads line by line: fenced blocks (```` ``` ```` / `~~~`) toggle code mode and
keep inner lines as blocks; `#{1,6} Title` sets the current section and adds a heading block; list
items (`-`, `*`, `+`, `1.`) become their own blocks; horizontal rules are skipped; blockquote `>`
prefixes are stripped; other lines accumulate into a paragraph flushed on blank lines.
`cleanInline` removes inline code backticks, converts images/links to their text, strips bold/strike/
italic markers, then normalises whitespace (tested in `ExtractorsTest.markdownInlineCleanerHandles…`).

**Q67. What does `TextNormalizer` do?**
`normalize(raw)`: Unicode NFKC (`ＳＱＬ` → `SQL`), removes BOM, replaces any run of whitespace/
typographic spaces/zero-width characters (`[\s\u00A0\u1680\u2000-\u200B\u202F\u205F\u3000]+`) with a
single space and trims; never returns null. `decodeUtf8Strict(bytes)`: UTF-8 decoder with
`CodingErrorAction.REPORT` (invalid bytes throw `DocumentProcessingException`), strips a leading BOM.
`countWords(text)`: whitespace-split count. `truncate(text, max)`: cut for section titles/snapshots.

**Q68. Explain the chunking algorithm and its constants.**
`DocumentChunker`: `MAX_CHARS = 1200`, `OVERLAP_CHARS = 200`. Blocks are normalised and split into
sentences with `BreakIterator.getSentenceInstance(Locale.ENGLISH)` keeping absolute character
offsets; sentences longer than 1200 characters are split between words (`\S+`) into greedy pieces.
Sentences are packed in order into a chunk until adding the next would exceed 1200 characters. The
next chunk begins with trailing sentences of the previous chunk while their total length stays
≤ 200 characters (overlap). Each `ChunkDraft` records content, sectionTitle (first non-null),
pageStart/pageEnd (min/max, null if none), charStart/charEnd (first/last sentence offsets), wordCount.

**Q69. How are chunk metadata values derived? Are they invented?**
`sectionTitle` comes only from real headings (DOCX style, Markdown `#`), otherwise null.
`pageStart`/`pageEnd` come only from PDF page numbers reported by PDFBox; for DOCX/TXT/MD they stay
null. `charStart`/`charEnd` are the offsets of the first/last sentence in the normalised full text
(blocks joined with a blank line). `wordCount` = `TextNormalizer.countWords(content)`; `chunkIndex` is
the position in the list (0-based). Nothing is fabricated.

**Q70. Why is there overlap, and why does the packing loop always terminate?**
Overlap repeats up to 200 characters of a chunk's tail at the start of the next chunk so a sentence
or definition that crosses a boundary is fully contained in one of them. Termination: for each chunk
the next start index is computed by walking backwards from `end − 1`; if it ever equals the current
`start` (single-sentence chunk) it is replaced by `end`. Therefore `start` strictly increases and the
loop ends (tested by `DocumentChunkerTest.alwaysTerminatesOnASingleLongBlock`).

**Q71. Describe the processing state machine and the three transactions.**
`UPLOADED → PROCESSING → READY` or `FAILED`; `READY`/`FAILED → UPLOADED` on reprocess.
tx1 (`TransactionTemplate.execute`): find document (missing → skip), set PROCESSING, errorMessage
null, save, return `ProcessingInput(storedFilename, extension)`. Then in memory: check file exists,
extract, normalise blocks, ensure non-empty, build fullText, chunk. tx2
(`executeWithoutResult`): bulk-delete old chunks (flush+clear), reload document (missing → return),
insert new `KnowledgeChunk`s (`saveAll`), set READY, chunkCount, extractedCharCount, processedAt,
save. On `DocumentProcessingException` or any `Exception`) → tx3 `markFailed`: truncate message to
1000 chars, delete chunks, set FAILED, chunkCount 0, extractedCharCount 0, processedAt now.

**Q72. What error messages are stored for scanned PDF, password PDF and corrupted DOCX? Where are they shown?**
Scanned/blank PDF → "No extractable text was found. The PDF may be a scanned image; OCR is not
supported" (`emptyTextMessage("pdf")`). Password PDF → "The PDF is password-protected and cannot be
processed" (`PdfTextExtractor`). Broken DOCX package → "The DOCX file appears to be corrupted or
unreadable" (`DocxTextExtractor`). Stored in `course_documents.error_message`; shown under the red
"Failed" tag in `DocumentManagement.vue` and in the chunks drawer alert; students receive 404 for
non-READY documents.

**Q73. How does reprocess work and when is it blocked?**
`DocumentService.reprocess` (owner or admin): 409 "This document is already being processed" if the
status is PROCESSING; otherwise it sets status `UPLOADED`, clears `errorMessage` and `processedAt`,
saves, calls `dispatchAfterCommit(id)` and returns the refreshed DTO. The worker then runs the
normal pipeline: tx2 replaces all chunks atomically (delete + insert). Useful after a transient disk
problem or after improving extraction logic.

**Q74. What does document deletion do in order, and what happens to related data?**
`DocumentService.delete` (owner or admin): captures `storedFilename`; `chunkRepository.deleteByDocumentId(id)`
(flush/clear bulk delete); `documentRepository.deleteById(id)`; registers `afterCommit` →
`storage.deleteQuietly(storedFilename)`. Database effects: chunks removed; `query_result_passages`
keep text snapshots with `chunk_id`/`document_id` NULL (`sourceAvailable=false`); `faqs.document_id`
becomes NULL. The file is only deleted after the database commit succeeds.

---

## Part E — Retrieval, FAQ and history (Q75–Q96)

**Q75. How does `QueryAnalyzer` turn "What is database normalization?" into search terms?**
Trim + length check (≤ 500). Lower-case, regex `[\p{L}\p{N}]+` → tokens `what, is, database,
normalization`; `what` and `is` are in `STOPWORDS`; duplicates removed; cap 12;
terms `[database, normalization]`; both length ≥ 3 → `fullTextTerms` = both, `shortTerms` = [];
`normalizedQuery` = "database normalization"; `booleanQuery()` = `"database* normalization*"`.
Token `2NF` stays `2nf`, SQL symbols are dropped.

**Q76. Why tokenise with `[\p{L}\p{N}]+` and why does it matter for security?**
It keeps only Unicode letters and digits, so quotes, operators (`+ - * " ( ) ~`), semicolons and
comment markers (`--`) cannot become part of the MySQL BOOLEAN MODE string or SQL text. The
`booleanQuery` is built only from these safe tokens with `*` appended, preventing FULLTEXT operator
injection (e.g. forcing a term with `+` or excluding with `-`) and contributing to SQL-injection
defence.

**Q77. Why is the length-3 split used, and what happens to queries like "AI" or "DB"?**
MySQL InnoDB's default `innodb_ft_min_token_size = 3`: words shorter than 3 characters are not stored
in the FULLTEXT index, so `ai*` would never match. `QueryAnalysis` separates them (`shortTerms`). If
no term has ≥ 3 characters, `PassageRetriever` uses the LIKE fallback with `likeTerm()` (longest
short term), and Java verifies whole-word matches. If a query mixes both (e.g. "AI applications"),
FULLTEXT runs on the long terms and short terms still influence coverage/scoring in Java.

**Q78. What SQL runs for normal full-text search and why BOOLEAN MODE with `term*`?**
`KnowledgeChunkRepository.findFullTextCandidates(ByCourse)`:
`SELECT …, MATCH(c.content, c.section_title) AGAINST (:booleanQuery IN BOOLEAN MODE) AS ftScore
FROM knowledge_chunks c JOIN course_documents d … JOIN courses co … WHERE d.status = 'READY'
[AND d.course_id = :courseId] AND MATCH(…) AGAINST (…) > 0 ORDER BY ftScore DESC, c.id ASC LIMIT :limit`.
BOOLEAN MODE is used because it supports prefix wildcards `term*` (recall for inflections since
InnoDB has no stemmer) and returns a relevance score; space-separated terms are OR-ed, so a chunk
matching any term is a candidate; only READY documents are searched; `LIMIT 50` caps candidates.

**Q79. What does the MySQL `MATCH … AGAINST` value represent and how is it used?**
It is MySQL's full-text relevance (higher = better, based on term frequency and inverse document
frequency across the indexed rows). CourseQ uses it only to choose/rank at most 50 candidates and
as one input to the Java re-ranker: `fullText = ftScore / max(ftScore among candidates)` (0–1).
`PassageRankerTest` and the smoke test show it is relative: the best candidate always gets 1.0.

**Q80. Explain the LIKE fallback and how false positives are avoided.**
When every query term is < 3 chars, `findLikeCandidates(ByCourse)` selects READY chunks where
`LOWER(c.content) LIKE CONCAT('%', :term, '%')` with `ftScore = 0` (`LIMIT 50`). Substring matches
are unreliable ("ai" inside "maintain"/"chain"), so `PassageRanker` calls
`HighlightService.analyzeMatch(content, terms)`: a short term matches only a whole word
(`lowerToken.equals(term)`); if no term matches, the candidate is discarded. Test:
`shortTermsUseWholeWordMatchingOnly` (upload "AI is artificial intelligence … maintain the chain"
→ query "AI" returns it with only "AI" highlighted; query "DB" → NO_RESULTS).

**Q81. State the word-matching rule of `HighlightService` with examples.**
`tokenMatches(term, lowerToken)`: if `term.length() >= 3` → `lowerToken.startsWith(term)` (prefix
rule mirroring MySQL `term*`); else → `lowerToken.equals(term)` (whole word). Examples: `database`
matches `databases`; `normaliz` matches `normalization` and `normalized`; `normalization` does not
match `normalized` (not a prefix); `ai` matches `ai` but not `maintain` or `chain`. When a token
matches several terms, the longest term is highlighted.

**Q82. What is the phrase-proximity score?**
`HighlightService.phraseScore(text, terms)`: fewer than 2 terms → 1.0. Otherwise tokenise the
content into lower-case words; for each adjacent query-term pair `(terms[i], terms[i+1])` count 1 if
there exists an adjacent content word pair `(token[j], token[j+1])` matching them in order (prefix
rule); result = matchedPairs / (terms.size() − 1). Examples: `[database, normalization]` on
"Database normalization removes…" → 1.0; on "Normalization of a database…" → 0.0; three terms on
"Database design uses normalization rules." → 1/2 = 0.5.

**Q83. Write the relevance score formula and explain each weight.**
Normal path: `score = 100 × (0.45·fullText + 0.30·coverage + 0.15·phrase + 0.10·section)`.
`fullText` = candidate's MySQL score ÷ best candidate's score; `coverage` = matched query terms in
the content ÷ number of query terms; `phrase` = adjacent-term-pair score; `section` = matched query
terms in `section_title` ÷ number of terms. Weights: 0.45 full-text rarity/frequency signal from the
inverted index; 0.30 rewards passages containing all query terms; 0.15 rewards terms appearing next
to each other; 0.10 small heading boost. Constants are in `PassageRanker`.

**Q84. What formula is used when MySQL full-text is not available and why?**
`score = 100 × (0.30·coverage + 0.15·phrase + 0.10·section) / 0.55` — the full-text component is 0
and the remaining three weights are rescaled so the maximum is still 100. Example
(`PassageRankerTest`): query "AI", chunk "AI systems learn from data." → coverage 1, phrase 1,
section 0 → 100 × 0.45 / 0.55 = 81.8182.

**Q85. How does `PassageRanker` break ties between equal scores?**
Sort comparator: score descending → coverage descending → section descending → fullText descending →
chunkIndex ascending → documentId ascending. Deterministic ordering; at most `maxResults` (5 from
`app.search.max-results`) are returned.

**Q86. How are highlights represented and why not return HTML from the backend?**
The backend returns `highlights: [{ start, end, term }]`, character offsets into the returned text
(`HighlightRange`). `HighlightText.vue` uses `buildSegments(text, ranges)` (`utils/highlight.js`)
which sorts, clips and splits text into plain and highlighted segments rendered with `{{ }}` and
`<mark>`. This avoids `v-html` and XSS: extracted document text can contain `<script>` and it is
shown as harmless text (proved by `HighlightText.spec.js`).

**Q87. Explain the FAQ matching F1 score and the four acceptance rules.**
For query content terms Q and FAQ question content terms F: matched M = Q∩F; precision = |M|/|Q|,
recall = |M|/|F|, F1 = 2PR/(P+R). Rules (`FaqMatcher.match`): (1) exact — Q and F are the same set →
1.0; (2) substantial overlap — |M| ≥ 2, precision ≥ 0.5, recall ≥ 0.5 → F1; (3) single-term query —
|Q| = 1, matched, recall ≥ 1/3 → F1; (4) keyword-assisted — at least one keyword match and
|M| + |keyword-matched query terms| ≥ max(1, ceil(0.5·|Q|)) → max(F1, 0.6). The highest applicable
score is kept; no rule → not a match. Thresholds are strict so irrelevant FAQs are never shown.

**Q88. Why doesn't "What is database normalization?" match the verification/validation FAQ?**
Q = {database, normalization}; that FAQ's F = {difference, verification, validation, software,
testing}; matched = 0 (precision 0, recall 0), no keywords match either → none of the four rules
holds → rejected. Tested by `FaqMatcherTest.irrelevantFaqIsNotReturned`.

**Q89. How does `priority` affect FAQ ordering, and where does `id` enter as tie-breaker?**
Matches are sorted by `score` descending → `faq.getPriority()` descending → `faq.getId()` ascending;
at most `MAX_MATCHES = 3` are returned (`FaqMatcher`). The repository also fetches active FAQs ordered
by `priority DESC, id ASC`. Test: two FAQs with equal score, priority 9 wins over priority 1.

**Q90. How does the course filter affect FAQ scope versus passages?**
`FaqMatcher.match(analysis, courseId)`: when `courseId != null`, **only FAQs whose `course.id` equals
`courseId` are eligible** — FAQs of other courses **and general (course-less) FAQs are skipped**
(CR-5B strict, 22 Dec 2026; official wording "仅在该课程对应文档片段与 FAQ 中召回"). Without a filter
every active FAQ, including general ones, is eligible. `PassageRetriever` passes `courseId` to the
SQL query which adds `AND d.course_id = :courseId`. Verified: "deadlock" with `courseId=1` returns
CS301 passages only and excludes FAQ #4 (course 3); the general FAQ 5 matches "How do I search the
course materials?" without a filter and is **not** returned with `courseId=1`
(`courseFilterDoesNotRecallGeneralFaqs`); without the filter FAQ #4 appears.

**Q91. What is saved to `query_history` and `query_result_passages` for each search?**
`SearchService`: history row with user reference, `query_text` (raw trimmed), `normalized_query`,
optional course reference + `course_name_snapshot` ("CODE - Name"), `result_count`, `faq_match_count`,
`top_faq_id` + `top_faq_question`/`top_faq_answer` snapshots, `duration_ms`; then one passage row per
ranked result with rank, score (2 decimals), `matched_terms` (comma joined), `passage_text`, title,
course code, section, page start/end, chunk index snapshots and JPA references to chunk and document.
All inside the search transaction.

**Q92. Why are snapshots needed, and what does the API return when a source document is deleted?**
History must remain truthful regardless of later edits/deletions. After deletion the passage's
`chunk_id` and `document_id` become NULL; `HistoryService.getMine` maps this to
`sourceAvailable = false` and still returns `passageText`, `documentTitle`, `sectionTitle`,
`pageStart/pageEnd`, highlights (recomputed from `matched_terms`). `HistoryView.vue` shows the
"Source document removed" tag and a warning alert.

**Q93. How does history listing work, and how is pagination limited?**
`GET /api/history?page=0&size=10` → `HistoryService.listMine`: page ≥ 0, size clamped to 1..50
(`Math.min(Math.max(1, size), 50)`), `historyRepository.findByUserIdOrderByCreatedAtDesc(userId,
PageRequest.of(page, size))` → `PageResponse.from(page, HistorySummary mapper)`. Newest first;
frontend uses 10 per page and pagination controls.

**Q94. How is query-history privacy enforced?**
Every history endpoint derives the user from the JWT (`currentUser.id()`), never from a request
parameter. `HistoryService.findOwned(id)` loads the row with `findWithDetailsById`; missing → 404,
`history.user.id != currentUser.id()` → 403 "You can only view your own query history". The list
query filters by `user_id` in SQL. Administrators only see aggregated counts/top queries in
`/api/admin/stats`, never individual histories. Tested: `queryHistoryIsPrivateToItsOwner` and MAN-04.

**Q95. How does the admin dashboard obtain popular and unanswered questions?**
`QueryHistoryRepository.findPopularQueries(Pageable)` and `findUnansweredQueries(Pageable)` are JPQL
constructor expressions grouping by `normalizedQuery`: select `normalizedQuery`, `MIN(queryText)`
sample, `COUNT(h)`, `SUM(CASE WHEN resultCount = 0 AND faqMatchCount = 0 THEN 1 ELSE 0 END)`,
`MAX(createdAt)`; unanswered adds `WHERE resultCount = 0 AND faqMatchCount = 0`; ordered by count
descending then latest date; limited to 10 (`PageRequest.of(0, 10)` in `AdminStatsService`).

**Q96. What happens when a query returns nothing?**
`SearchService` still saves a `query_history` row with `resultCount = 0`, `faqMatchCount = 0`, no
top FAQ, no passage rows; `answerMode = "NO_RESULTS"`; `historyId` is returned. The frontend shows
the empty-state card with suggestions; the admin dashboard lists the query under "Unanswered
questions (knowledge gaps)" via `countByResultCountAndFaqMatchCount(0, 0)` and the unanswered query.
Tested by `noResultQueryIsHandledGracefullyAndRecorded`.

---

## Part F — Frontend and API (Q97–Q108)

**Q97. How does the browser talk to the backend during development?**
Axios calls relative URLs (`/api/...`) on `http://localhost:5173`; the Vite dev server proxies `/api`
to `http://localhost:8080` (`vite.config.js` `server.proxy`). Each protected request carries
`Authorization: Bearer <jwt>`. Same origin → no CORS pre-flight in dev.

**Q98. What do the two interceptors in `src/api/http.js` do?**
Request interceptor: reads `courseqa_token` from `localStorage` and sets the `Authorization` header.
Response interceptor: returns `response.data` (so callers get parsed JSON directly); on error builds
a normalised rejection object from the backend `ApiError` (or a friendly "Cannot reach the server…"
message); on 401 (except login) removes the token and redirects to `/login?expired=1`.

**Q99. How does the frontend know who is signed in and where to land after login?**
Pinia store `useAuthStore` (`stores/auth.js`) holds `token` (initialised from `localStorage`) and
`user`. After login it stores both; on a page reload `token` exists but `user` is null, so the router
guard calls `auth.fetchMe()` (`GET /api/auth/me`). `homePath` getter: ADMIN → `/admin`, INSTRUCTOR →
`/instructor`, otherwise `/search`; `LoginView` and the guard redirect there.

**Q100. How do router guards protect pages, and is frontend protection enough?**
`router/index.js` `beforeEach`: public `/login` (signed-in users go to `homePath`); no token →
`/login?redirect=…`; missing user → `fetchMe()` (failure logs out); `home` → `homePath`; if
`to.meta.roles` does not include `auth.role` → `homePath`. This is only UX; the backend enforces the
same restrictions with `@PreAuthorize` and ownership checks — a user editing the URL or calling the
API directly still gets 401/403.

**Q101. How does `HighlightText.vue` render highlights safely?**
Props `text` and `highlights`; `segments = buildSegments(text, highlights)` (`utils/highlight.js`)
filters invalid/out-of-range ranges, sorts them, clips overlaps and produces plain/highlight pieces.
Template: `<mark v-if="segment.highlight" class="hl">{{ segment.text }}</mark>` otherwise
`{{ segment.text }}` — text interpolation escapes HTML, so a document containing `<script>` renders
as visible characters, never executed. Tested in `tests/HighlightText.spec.js`.

**Q102. How are protected files downloaded in the browser?**
A plain link cannot attach the JWT header. `downloadDocument(id, filename)` in `src/api/index.js`
calls `http.get('/documents/'+id+'/download', { responseType: 'blob' })` (interceptor adds the
token), creates `URL.createObjectURL(blob)`, clicks a temporary `<a download="filename">`, removes it
and revokes the URL. The backend sends `Content-Disposition: attachment; filename*=UTF-8''…`.

**Q103. How does the upload dialog send a file, and how does the table learn when a document is READY?**
`DocumentManagement.vue`: `el-upload` with `:auto-upload="false"` and `:show-file-list="false"`;
`onFileChange(file)` stores `file.raw`; `submitUpload` builds `FormData` (`courseId`, `file`, optional
`title`, `description`) and calls `documentApi.upload(formData)`. After success the dialog closes and
`loadDocuments()` runs. Because rows with status `UPLOADED` or `PROCESSING` exist, `ensurePolling()`
starts `setInterval(() => loadDocuments(true), 2000)`; the interval is cleared when no row is pending
(`onBeforeUnmount` also clears it).

**Q104. How does `HistoryView.vue` display saved passages?**
On **View** it calls `historyApi.get(id)` and opens an `el-drawer`: query summary card; if
`detail.topFaq` exists, a primary `FaqAnswerCard` plus a warning alert when `!faqStillExists`; a
passages section where each `HistoryPassage` is normalised by
`normalizePassage(p) = { ...p, content: p.passageText, rank: p.rank }` and rendered by `PassageCard`
(which shows the "Source document removed" tag and hides the download button when
`sourceAvailable === false`); a warning alert if any passage lost its source. **Run again** navigates
to `/search?q=…`.

**Q105. How does `DocumentManagement.vue` differ between instructor and admin routes?**
Same component on `/instructor/documents` and `/admin/documents`. It reads `useAuthStore().role`:
`isAdmin = role === 'ADMIN'`; courses come from `courseApi.list()` for admin or `courseApi.mine()`
for instructor; the "Uploaded by" column is shown only to admins; title says "Document repository"
vs "My documents"; the backend additionally restricts the list endpoint (admin all, instructor own)
and enforces ownership on every action.

**Q106. How are errors displayed to users throughout the frontend?**
`errorMessage(err, fallback)` (`utils/format.js`) extracts the first `fieldErrors` value or
`err.message`. Views show it via `ElMessage.error(...)` for transient failures (load, delete,
download, reprocess) and inside dialogs using inline `el-alert` refs (`uploadError`, `editError`,
`dialogError`, `createError`, `resetError`) so the dialog stays open and the user can fix the input.
Page-level failures (search, login) use `el-alert` under the form.

**Q107. What do the three frontend test files verify?**
`tests/highlight.spec.js` (5 tests): `buildSegments` — empty ranges, splitting, unsorted/overlapping
ranges, invalid/out-of-bounds ignored, empty text. `tests/HighlightText.spec.js` (3 tests): `<mark>`
rendering; XSS safety (`<script>`/`<img onerror>` rendered as plain text, no script/img elements);
plain rendering. `tests/format.spec.js` (4 tests): file sizes, citation text (pages/range/section/
chunk), status mapping, error message extraction. Run with `npm test` (12 passed).

**Q108. How is the UI styled and kept consistent?**
`src/styles/main.css` defines CSS variables (`--cq-primary #2b5aa7`, `--cq-accent #0f8f83`,
`--cq-bg #f4f6fb`, radius, text colours), overrides Element Plus variables
(`--el-color-primary*`), and reusable classes (`.cq-layout`, `.cq-aside`, `.cq-card`,
`.passage-card`, `.faq-card`, `.stat-card`, `.search-hero`, `.login-page`, `mark.hl`). Components use
scoped or shared classes plus Element Plus components; `MainLayout.vue` gives every page the same
sidebar/header structure.

---

## Part G — Testing, process and edge cases (Q109–Q120)

**Q109. How many backend tests are there and how are they divided?**
**134 tests in 18 test classes, 0 failures** (`cd backend && mvn test`, 22 Dec 2026; re-run 23 Dec 2026 final verification: same result): **77 unit
tests** in 11 classes — QueryAnalyzerTest 8, HighlightServiceTest 7, PassageRankerTest 5,
FaqMatcherTest 10, **FaqQuestionNormalizerTest 4**, TextNormalizerTest 6, DocumentChunkerTest 7,
ExtractorsTest 10, JwtServiceTest 6, DocumentStorageTest 5, FileValidatorTest 9 — and
**57 integration tests** in 7 classes that go through the real HTTP layer and MySQL:
AuthSecurityIntegrationTest 12, DocumentIntegrationTest 9, SearchAndHistoryIntegrationTest 13,
FaqIntegrationTest 8, AdminManagementIntegrationTest 6, FeedbackIntegrationTest 4,
**LowSatisfactionIntegrationTest 5**. History: 112 tests on 18 Dec; five edge-case tests + CR-5A/CR-5B
first tests on 21 Dec (→ 124); on 22 Dec the official-document verification added 10 tests
(`LowSatisfactionIntegrationTest` 5 for the instructor Low-Satisfaction/convert-to-FAQ flow,
`FaqQuestionNormalizerTest` 4, `courseFilterDoesNotRecallGeneralFaqs` 1) and updated three tests
to the strict CR-5B rule (→ 134). In addition: **15 Vitest frontend tests** (incl.
`faqPrefill.spec.js` 3), **28 browser E2E checks**, 14 screenshots and **35 manual API checks** (MAN-01…26 on 18 Dec, MAN-27…35 on 22 Dec). Final verification on 23 Dec 2026 (fresh database, backend restarted): 134 backend tests, 15 frontend tests, build success and 28/28 Chrome E2E checks (0 console errors) — screenshots refreshed.

**Q110. Why do integration tests use a separate database and commit instead of rolling back?**
Because MySQL InnoDB only exposes newly inserted rows to its FULLTEXT index after the writing
transaction commits (verified by experiment). A test that uploads and then searches inside one
rolled-back transaction would never see the new chunks. Tests therefore run against `course_qa_test`
(profile `test`, created by `database/init-test.sql`), commit for real, and rely on a reset script
before every test; the real `course_qa` database stays untouched.

**Q111. What does the test reset script do?**
`backend/src/test/resources/db/reset-test-data.sql` (executed by `@Sql(scripts = "/db/reset-test-data.sql",
executionPhase = BEFORE_TEST_METHOD)` on `IntegrationTestSupport`): deletes rows from
`answer_feedback` (CR-5A, first because it references `query_history`), `query_result_passages`,
`query_history`, `faqs`, `knowledge_chunks`, `course_documents`, `courses`, `course_categories`,
`users` (children first) and re-inserts the seed users 1–5, categories 1–3, courses 1–4 and
FAQs 1–5 — identical to `database/init.sql`.

**Q112. Which test proves query-history isolation, and how?**
`SearchAndHistoryIntegrationTest.queryHistoryIsPrivateToItsOwner`: student1 searches and receives a
`historyId`; student2 `GET /api/history/{id}` → 403 with message containing "own query history";
student2 `DELETE /api/history/{id}` → 403; student2 list → `totalElements 0`; student1 list →
`totalElements 1`; student1 detail → passages non-empty with highlights; student1 delete → 204;
subsequent GET → 404; list → 0. Manual check MAN-04 repeated it over curl.

**Q113. Which tests cover file validation and processing failures?**
`FileValidatorTest` (9 unit tests: valid four formats, lowercase extension, empty, unsupported,
content mismatch incl. non-DOCX ZIP, binary/non-UTF-8 text, size limit, `extensionOf`, messages).
`ExtractorsTest` (blank PDF empty, password PDF exception, corrupted DOCX exception).
`DocumentIntegrationTest.invalidUploadsAreRejectedWithClearErrors` (HTTP 400 codes empty, fake pdf,
RTF, binary txt, missing part) and `unreadableDocumentsEndInFailedStateWithReason` (scanned, password,
corrupted → FAILED with messages; students 404; owner/admin 200). Manual checks MAN-11…MAN-18.

**Q114. Name three real problems from the build and how each was fixed.**
(1) App failed to start: `documentTaskExecutor` returned `java.util.concurrent.Executor` but the
dispatcher injected Spring `TaskExecutor` → changed return type. (2) FAQ single-term rule needed
recall ≥ 0.5, so "What is a deadlock?" missed "What is a deadlock in a database transaction?"
(recall 1/3) → threshold ≥ 1/3 and keep the highest score among rules. (3) Hibernate
`TransientPropertyValueException` when deleting a document because a bulk JPQL delete left managed
chunks → `@Modifying(flushAutomatically = true, clearAutomatically = true)` and reordering
delete/reload. Others: InnoDB FULLTEXT commit visibility, test expectation mistakes, CSS uppercase
E2E assertion, missing favicon.

**Q115. Why did the application fail to start once, and what error did you see?**
After the first `mvn spring-boot:run`, Spring Boot's failure analyser printed "APPLICATION FAILED TO
START … Consider defining a bean of type 'org.springframework.core.task.TaskExecutor' in your
configuration." Cause: `AsyncConfig.documentTaskExecutor()` was declared to return
`java.util.concurrent.Executor`, while `DocumentProcessingDispatcher` asks for
`org.springframework.core.task.TaskExecutor` via `@Qualifier("documentTaskExecutor")`. Fixed the
return type to `TaskExecutor`; the app then started in ~2.5 s on port 8080.

**Q116. What does the browser E2E test do, and what state does it leave behind?**
`frontend/tests/e2e/smoke.e2e.mjs` (`npm run test:e2e`) launches the installed Chrome headlessly with
playwright-core and runs **28 checks**: instructor1 uploads PDF + DOCX via the dialog and checks FAQ
management; instructor2 uploads TXT + MD; student1 searches a natural-language question → FAQ +
cited passage + 6 highlighted words, **rates the answer Helpful with a comment (CR-5A)**, runs the
example-chip search with the DS310 course filter → DS310 + "Collision Resolution" section, makes a
no-result query and **marks it Not helpful (CR-5A)**, opens history (**feedback tags + drawer
feedback**), **filters history by course (CR-5B)**, opens **Course FAQs** (5 active incl. the
general FAQ; scoped to CS301 → **2 only** — general and other-course FAQs excluded, CR-5B strict);
**instructor2 opens Low Satisfaction, sees the Not-helpful DS310 question with its statistics and
comment, clicks Convert to FAQ → the form is prefilled (question, keywords "capital, france",
course DS310) → an empty answer is rejected → after writing the answer and saving, the row shows
`FAQ #` and Open FAQ Management (CR-5A official instructor flow)**; instructor1 does **not** see
instructor2's question (ownership); student1 then gets the converted FAQ as the answer in
course-scoped search; admin sees the dashboard (feedback counts + recent feedback), opens Low
Satisfaction (sees the converted FAQ) and then users. It fails on any console error, page error or
HTTP 5xx. It requires a freshly initialised `course_qa`; it leaves four READY documents, four
history entries, two feedback rows and the converted FAQ (#100, course DS310) in the database and
saves **14 screenshots** in `docs/screenshots/`.

**Q117. Name five manual edge cases executed against the running backend and their results.**
From `test-plan-and-results.md` MAN-01…MAN-26: MAN-11 `empty.txt` → 400 `EMPTY_FILE`; MAN-12
`fake_document.pdf` → 400 `INVALID_FILE_CONTENT`; MAN-16 `blank_scanned_page.pdf` → 201 then FAILED
"…scanned image; OCR is not supported"; MAN-13 `unsupported_format.rtf` → 400 `INVALID_FILE_TYPE`;
MAN-09 query "AI" → NO_RESULTS because word-boundary check rejects "chain"; MAN-20 deleting doc 1
leaves `chunks_for_doc1 = 0`, passage FKs NULL, snapshots intact; MAN-25 `course_app` DDL denied
(error 1142).

**Q118. What is the honest status of Git and the official milestones?**
Local repository initialised (`git init -b main`), branch `main`. On 18 December 2026 the student
supplied the author identity `Giftuju <giftujunwa16@gmail.com>` and **15 logical commits** were
created that same day in feature order (plus a remote merge commit → 17 commits on 18 Dec) with real
same-day timestamps — nothing was backdated. Seven commits followed on 19 December (documentation
templates, four code-quality fixes), and on 21 December the extra tests, the slides and the CR-5A /
CR-5B work (database, backend, tests, frontend, E2E, docs) — 12 commits on 21 December; and
**11 commits on 22 December** after the official Mid-Term Change document was read verbatim
(instructor Low-Satisfaction/Convert-to-FAQ flow `11816aa`, tests `be7f35a`, frontend `bbe5571`,
E2E `556295c`, docs; evening audit fixes `40fa7e6` and refreshed screenshots `8be5640`; `AGENTS.md`
and documentation); and **4 commits on 23 December** (final verification screenshots `c26a34b`,
final documentation incl. report §9.1 AI Usage Log, defence/slides, final 23-slide PowerPoint
deck) and **3 commits on 24 December** (peer-testing fix `bfeb82e`, peer-testing evidence/docs,
editable draw.io ERD) — **54 commits in total**. The remote is `https://github.com/Giftuju/Topic-5`; after the 21 Dec
work `origin/main` was confirmed at `8dc5bd7` (35 commits), the 22 Dec commits were pushed and
confirmed in sync (47 commits), the 23 Dec commits were pushed and confirmed in sync (51 commits),
and the 24 Dec commits were pushed and confirmed in sync (54 commits). Real work started
18 December 2026; the Day 2 design and Day 5 MVP artefacts exist but were not delivered on their
official days; the Day 6 change requests were first implemented on 21 December and **corrected
and verified against the official document on 22 December**. **Peer testing (Day 8)** was
completed on the evening of 23 December 2026 with classmate Anthony Jay (`Anthony-Jay1/Topic-6`):
3 issues were filed there (all closed by partner) and 3 received on our repository (#1–#3); #1
(wrong password) and #2 (short abbreviations) were verified not reproducible with evidence and
closed; #3 (punctuation-only FAQ question) was confirmed and fixed in `bfeb82e` with regression
assertions. Honest limitations: no screenshots were attached in the six GitHub issue bodies;
2 of the 3 received issues were not defects. See `../05-peer-testing/00-peer-testing-plan.md`
§4–§6 and `../00-project-management/development-plan.md`.

**Q119. Without writing code yet: if the instructor asks "return 10 passages instead of 5", what would you change?**
`backend/src/main/resources/application.yml` → `app.search.max-results: 10` (or environment variable
if exposed). `AppProperties.Search.maxResults` feeds `PassageRetriever.retrieve` →
`PassageRanker.rank(..., maxResults)`; no code change is needed. Then update
`PassageRankerTest`/docs that mention 5 and re-run `mvn test`. (`app.search.max-candidates` stays 50 →
must be ≥ max-results, so increasing candidates to e.g. 80 would also be sensible when raising results
a lot.)

**Q120. What exactly would you have to change to support a new upload format such as `.csv`?**
1) `document/FileValidator`: add `"csv"` to `ALLOWED_EXTENSIONS` and add a content check branch
(e.g. non-binary text / UTF-8); 2) `storage/DocumentStorage`: extend `SAFE_STORED_NAME` regex
extension group to include `csv`; 3) `extraction/`: add a `TextExtractor` component (`supportedExtension()
= "csv"`, e.g. reuse plain-text decoding) — `ExtractorRegistry` picks it up automatically via Spring;
4) `DocumentService.download` switch for content type (`text/csv; charset=UTF-8`); 5) frontend
`DocumentManagement.vue` and `DocumentService` accept string `.csv` in the `el-upload accept`
attribute/help text; 6) update `FileValidatorTest`/`ExtractorsTest` and README. This shows the
strategy pattern working.

---

## Part H — Official Mid-Term Change Requests CR-5A and CR-5B (Q121–Q130)

> Q121–Q126 were written on 21 December 2026 from the change-request titles; they were **revised on
> 22 December 2026 after reading the instructor's `Mid-Term Change.docx` verbatim**, and Q127–Q130
> were added for the newly verified official requirements. Official text is quoted in the CR records
> (`../04-change-requests/CR-5A-answer-feedback.md` §1, `CR-5B-course-scoped-filtering.md` §1).

**Q121. What is CR-5A (Answer Feedback) and how is it implemented end-to-end?**
The official CR-5A has three parts: (1) students rate each Q&A result Helpful / Not helpful with
an optional comment; (2) **instructors view a list of "Low-Satisfaction Questions" in the backend**;
(3) **instructors convert any of those questions into an official FAQ with one click** (a prefilled
form saved to the database). Implementation: the rating is the `answer_feedback` table (UNIQUE
`query_history_id` — tied 1:1 to the Q&A record `query_history`; two `ON DELETE CASCADE` FKs;
indexes on `user_id`, `helpful`), `PUT /api/history/{id}/feedback`
(`HistoryService.submitFeedback`, ownership + upsert), the feedback card on `StudentSearchView.vue`,
Feedback column + drawer block in `HistoryView.vue`; admin statistics `helpfulFeedbackCount`,
`notHelpfulFeedbackCount`, `recentFeedback` on `AdminDashboard.vue` (`AdminStatsService`). Instructor
side: `LowSatisfactionDtos/Service/Controller` → `GET /api/instructor/low-satisfaction?courseId=`
(aggregated Not-helpful questions of the instructor's own courses, with statistics, latest comment,
suggested keywords and `faqExists`), `LowSatisfactionView.vue` (`/low-satisfaction`, menu "Low
Satisfaction") with the **Convert to FAQ** dialog prefilled by `utils/faqPrefill.js`; saving calls
`POST /api/faqs` (ownership + validation + duplicate 409 via `FaqQuestionNormalizer` and
`FaqService.requireUniqueQuestion`). Tests: `FeedbackIntegrationTest` (4),
`LowSatisfactionIntegrationTest` (5), `FaqQuestionNormalizerTest` (4), `faqPrefill.spec.js` (3),
11 E2E checks. Full record + verification table: `../04-change-requests/CR-5A-answer-feedback.md` §8.

**Q122. Walk through `HistoryService.submitFeedback`. How does the upsert work, and where are ownership and validation enforced?**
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
Validation: `@Valid @RequestBody FeedbackRequest` on the controller — `@NotNull Boolean helpful`
(missing → `fieldErrors.helpful`) and `@Size(max = 500) String comment` (too long →
`fieldErrors.comment`), both answered with 400 `VALIDATION_FAILED` by `GlobalExceptionHandler`.
Ownership: `findOwned` loads the history row with `findWithDetailsById`; if absent → 404
`NotFoundException`; if `history.user.id ≠ currentUser.id()` → 403 `ForbiddenException` ("You can
only view your own query history"). Upsert: `findByQueryHistoryId` returns the existing row or
`null`; a new `AnswerFeedback` is created only once; later calls mutate `helpful`/`comment` on the
same managed entity, so the `UNIQUE uk_feedback_history` row is updated and `updated_at` changes via
`@PreUpdate`. Tests assert the row count stays 1 after a second rating.

**Q123. Write the SQL to add the feedback table to an existing database. Why these constraints?**
```sql
USE course_qa;
CREATE TABLE IF NOT EXISTS answer_feedback (
    id BIGINT NOT NULL AUTO_INCREMENT,
    query_history_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    helpful TINYINT(1) NOT NULL COMMENT '1 = helpful, 0 = not helpful',
    comment VARCHAR(500) NULL COMMENT 'Optional free-text reason',
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_feedback_history (query_history_id),
    KEY idx_feedback_user (user_id),
    KEY idx_feedback_helpful (helpful),
    CONSTRAINT fk_feedback_history FOREIGN KEY (query_history_id) REFERENCES query_history (id)
        ON DELETE CASCADE ON UPDATE RESTRICT,
    CONSTRAINT fk_feedback_user FOREIGN KEY (user_id) REFERENCES users (id)
        ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
```
This exact script is `database/migrations/CR-5A_answer_feedback.sql`. `UNIQUE (query_history_id)`
enforces "at most one rating per history entry" at the database level (not only in Java).
`ON DELETE CASCADE` on both FKs means deleting a history entry (or its user) never leaves orphan
feedback. `TINYINT(1)` maps to Java `boolean`; `idx_feedback_helpful` serves the
`countByHelpful` queries; `idx_feedback_user` supports the user cascade. The migration was applied
to the already-populated development database (4 documents present) with `CREATE TABLE IF NOT
EXISTS`, which left every existing row untouched.

**Q124. What is CR-5B (Course-Scoped Filtering), and what does `GET /api/history?courseId=` do?**
CR-5B lets students narrow what they see to one course: (1) the search page already had an optional
course filter; (2) My History now has a **Filter by course** select that calls
`GET /api/history?page=&size=&courseId=`; (3) a new **Course FAQs** page calls
`GET /api/faqs?courseId=`. In `HistoryService.listMine(page, size, courseId)`: if `courseId != null`
the service checks `courseRepository.existsById(courseId)` and otherwise throws
`BadRequestException("INVALID_COURSE_FILTER", "Selected course does not exist")` → HTTP 400 with
that code. It then calls `findByUserIdAndCourseIdOrderByCreatedAtDesc(userId, courseId, pageable)`
instead of `findByUserIdOrderByCreatedAtDesc(...)`, where `userId = currentUser.id()` from the JWT.
So another student's rows can never be returned (`student2` gets `totalElements 0` in the test),
and entries asked with "All courses" (`course_id IS NULL`) are not included in a course filter. No
schema change was needed because `query_history.course_id` already existed and is indexed
(`idx_history_course`); it is `ON DELETE SET NULL`, so if a course is deleted its old history
entries survive as unfiltered entries. Test:
`SearchAndHistoryIntegrationTest.courseScopedHistoryFilteringReturnsOnlyMatchingEntries` (4
assertions: filtered 1, unfiltered 2, unknown course 400, student2 0) plus E2E check 15.

**Q125. When a course filter is active, are general (course-less) FAQs recalled? Show the predicate.**
**No — corrected on 22 December 2026.** The official CR-5B text says "仅在该课程对应文档片段与 FAQ
中召回" (recall only that course's document passages and FAQs), so a general FAQ (`course_id NULL`,
e.g. seeded FAQ 5 "How do I search the course materials?") is **not** recalled when a course filter
is active; it is available only when no course filter is used. Predicates:
* `FaqService.listActive`: `courseId == null || (faq.getCourse() != null && faq.getCourse().getId().equals(courseId))`
* `FaqMatcher.match`: `if (courseId != null && (faq.getCourse() == null || !faq.getCourse().getId().equals(courseId))) continue;`

Verified by `FaqIntegrationTest.activeFaqsCanBeScopedToACourse`: course 1 (CS301) → FAQs **1, 2
only**; course 3 (CS305) → FAQ **4 only**; no filter → all 5 including general FAQ 5; unknown
course → 400 `INVALID_COURSE_FILTER`. `SearchAndHistoryIntegrationTest.courseFilterDoesNotRecallGeneralFaqs`:
the general FAQ matches without a filter and its `faqMatches` is empty with `courseId=1`, while all
returned passages are CS301. `FaqMatcherTest.generalFaqIsExcludedByACourseFilterAndMatchedWithoutOne`
covers the unit level. The earlier 21 Dec rule ("general FAQs stay visible for every course") was
wrong against the official wording and was replaced.

**Q126. What are the honest limitations of CR-5A and CR-5B, and what would you add next?**
CR-5A: the rating is a boolean with an optional comment — no stars, no categories; a "Not helpful"
rating does **not** automatically change ranking or create an FAQ — the instructor converts it
deliberately by writing and reviewing the official answer in the prefilled form (nothing is
auto-generated); comments have no moderation beyond the 500-character limit (plain text rendered
escaped by Vue); Low-Satisfaction Questions are grouped by normalised query text, so paraphrases
appear as separate rows; questions asked with "All courses" are visible to administrators only
(they cannot be attributed to an instructor's course). CR-5B: the filter is single-select and
course-level; history filtering matches the course filter recorded when the question was asked
("All courses" entries are not attributed to a course); an unknown course id is a 400 error rather
than an empty list, on purpose; the English wording also mentions "document category" — the Chinese
text and acceptance point specify the course (`course_id`), so the dropdown groups courses by
document category but no separate category filter parameter exists (see Q130). Next steps: a
minimum-Not-helpful filter and admin feedback review; optional feedback shown next to FAQs and
documents; a validated category filter; validated course filters on instructor management lists.

**Q127. What are "Low-Satisfaction Questions" and how does the backend compute them?**
Every student question (a `query_history` row) whose answer received at least one **Not helpful**
rating (`answer_feedback.helpful = 0`). `LowSatisfactionService.list(courseId)`:
(1) checks the role (`@PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")` plus a service check;
students get 403); (2) loads all feedback with its Q&A record and course in one query
(`AnswerFeedbackRepository.findAllWithHistoryAndCourse()`: `JOIN FETCH f.queryHistory h LEFT JOIN
FETCH h.course ORDER BY f.updatedAt DESC, f.id DESC`); (3) for an INSTRUCTOR keeps only rows whose
`query_history.course_id` is one of the instructor's courses (`courseRepository.findByInstructorIdWithDetails`);
questions asked with "All courses" (`course_id IS NULL`) are kept only for ADMIN; an explicit
`courseId` is validated (unknown → 400 `INVALID_COURSE_FILTER`; another instructor's → 403);
(4) groups rows by `(courseId, normalizedQuery)` and keeps groups with `notHelpful ≥ 1`;
(5) computes `notHelpfulCount`, `helpfulCount`, `lastFeedbackAt`, the latest non-blank comment on a
Not-helpful rating, `suggestedKeywords` (normalised content terms joined by commas), and
`faqExists`/`faqId`/`faqQuestion`/`faqActive` by normalising the question with
`FaqQuestionNormalizer` and looking it up among existing FAQs of the same scope;
(6) sorts by not-helpful count desc → last feedback desc → question, and returns totals
(`totalQuestions`, `totalNotHelpful`, `totalHelpful`). No student identity is returned.
Endpoint: `GET /api/instructor/low-satisfaction?courseId=`; page: `LowSatisfactionView.vue`.

**Q128. Walk through the one-click "Convert to official FAQ" flow. What is prefilled, what must the instructor write, and how is it saved?**
On the Low-Satisfaction Questions page each row without an official FAQ has a **Convert to FAQ**
button. Clicking it opens a dialog that `openConvert(item)` fills using
`faqPrefillFromQuestion(item)` (`utils/faqPrefill.js`): `question = item.queryText` (trimmed,
≤ 500, editable), `keywords = item.suggestedKeywords` (e.g. "capital, france"), `courseId =
item.courseId`, `priority = 10`, `active = true`, `documentId = null`, and **`answer = ''`** — the
official answer is deliberately empty so the instructor writes and reviews it. The dialog also
shows how many "Not helpful" ratings the question received. Client validation requires both
question and answer; the instructor may adjust keywords/course (admins can also pick General) and
optionally link a document of the course. "Save official FAQ" calls `faqApi.create(payload)` →
`POST /api/faqs` → `FaqService.create` (instructor must own the course via `resolveCourse`,
Bean Validation, `requireUniqueQuestion`). On success the dialog closes, the list reloads and the
row shows `FAQ #<id>` with "Open FAQ Management" (`faqExists = true`). The new active FAQ is
matched by `FaqMatcher` for the same question — subject to CR-5B strict scoping, only when that
course is selected. Tested by `LowSatisfactionIntegrationTest.convertingAQuestionCreatesAnOfficialFaqAndIsShownInListAndSearch`
and E2E checks 18–23 (screenshot 12 shows the prefilled dialog, 13 the converted row, 14 the
converted FAQ answering a student's search); the E2E created FAQ #100 in the database.

**Q129. How is duplicate FAQ handling implemented, and why is it in the service instead of a database unique index?**
`FaqQuestionNormalizer.normalize(question)` builds a canonical key: NFKC normalisation → lower-case
→ every run of characters that is not a Unicode letter or digit becomes one space → trim. So
"What is a composite key?" and "  what is a COMPOSITE   key " are the same question. In
`FaqService`, `requireUniqueQuestion(question, courseId, excludeId)` scans the existing FAQs
(`findAllWithDetails`) and compares the normalised key **within the same scope** — same course, or
general when `courseId` is null. It is called in `create` (excludeId null) and in `update`
(excludeId = the FAQ's own id, so an FAQ can keep its own question even when re-capitalised). A
duplicate throws `ConflictException` → HTTP 409 `CONFLICT` with a message naming the existing FAQ,
e.g. `An FAQ with this question already exists for this course (FAQ #1)` or `... as a general FAQ
(FAQ #2)`. Rules: the same question in **another course** is allowed (different scope); moving an
FAQ into a course where the question already exists is rejected; an **inactive** FAQ still blocks
a duplicate (it can be re-activated by editing); the Low-Satisfaction list exposes `faqExists` /
`faqId` / `faqActive` (and switches the button to "Open FAQ Management") so the instructor normally
avoids a duplicate in the first place. The check lives in the service because the equality is
defined by Java normalisation (case, punctuation, whitespace) that a plain MySQL unique index cannot
express; the dataset is small and the check is covered by integration tests
(`duplicateFaqQuestionsAreRejectedWithinTheSameScopeButAllowedInAnotherCourse`,
`updatingAnFaqToADuplicateQuestionIsRejectedWhileKeepingItsOwnQuestionIsAllowed`) and a unit test
(`FaqQuestionNormalizerTest`, 4 tests).

**Q130. Review the official CR-5B wording: "restrict search/Q&A to a specific course or document category" — how is that satisfied and how is cross-course leakage prevented?**
The official document has three parts: **EN** "students can restrict search/Q&A to a specific
course or document category instead of searching the entire repository"; **中文** "学生提问时可下拉选择
指定课程，仅在该课程对应文档片段与 FAQ 中召回"; **acceptance** "检索/召回 SQL 或向量过滤增加 course_id
条件；防止跨课程数据泄漏". Decision: the scoping unit is the **course**, because the Chinese
official sentence and the acceptance point both specify the course (`course_id` condition). In
CourseQ's data model documents belong to a course (`course_documents.course_id`) and courses belong
to a **course category** (`courses.category_id`), so the Ask / Search dropdown groups courses under
their document-category heading to make the hierarchy visible, while the applied SQL condition is
`d.course_id = :courseId` as required. There is no separate category-level parameter; that is
stated as a limitation. Prevention of leakage:
* **Passages:** `KnowledgeChunkRepository.findFullTextCandidatesByCourse` / `findLikeCandidatesByCourse`
  contain `AND d.course_id = :courseId` and only READY documents; unfiltered variants are used only
  when no course is chosen.
* **FAQs:** `FaqMatcher.match` skips FAQs with `course == null` or another course when `courseId !=
  null`; `FaqService.listActive(courseId, …)` returns only that course's active FAQs (strict from
  22 Dec; general FAQs only when no filter is used).
* **Validation:** every course filter (search, `/api/faqs`, `/api/history`, low-satisfaction list)
  rejects an unknown course with `400 INVALID_COURSE_FILTER`.
* **History/feedback:** always scoped to `currentUser.id()` from the JWT, so another student's
  rows can never be returned; `GET /api/history?courseId=` adds `AND course_id = ?`.
* **Proof tests:** `courseFilterRestrictsFaqsAndPassagesToThatCourse`,
  `courseFilterDoesNotRecallGeneralFaqs`, `FaqMatcherTest.generalFaqIsExcludedByACourseFilterAndMatchedWithoutOne`,
  `FaqIntegrationTest.activeFaqsCanBeScopedToACourse` (CS301 → FAQs 1, 2 only; CS305 → FAQ 4 only;
  unfiltered → 5), `courseScopedHistoryFilteringReturnsOnlyMatchingEntries`, and
  `LowSatisfactionIntegrationTest` (the converted CS305 FAQ is recalled with `courseId=3` and not
  with `courseId=1`); E2E checks 9, 15, 16, 17, 23.
