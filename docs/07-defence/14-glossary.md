# CourseQ — Cumulative Project Technical Glossary

Every acronym is written in full with a plain-language explanation, plus where it appears in this
project. Keep this file growing as new terms are met.

## A

* **ACID (Atomicity, Consistency, Isolation, Durability)** — four guarantees of a reliable database transaction: all-or-nothing, valid states only, no interference between concurrent transactions, and committed changes survive crashes. *CourseQ:* lecture content in the sample PDF; MySQL InnoDB provides ACID transactions that protect uploads and history recording.
* **Annotation (Java)** — metadata written with `@` in front of code (e.g. `@RestController`, `@Transactional`, `@PreAuthorize`). It does not run logic itself; frameworks read it to decide how to treat the class or method. *CourseQ:* used throughout the backend.
* **Answer Feedback (CR-5A)** — the instructor's mid-term change (official document): students rate each Q&A result Helpful or Not helpful with an optional comment (≤ 500 characters); **instructors view a "Low-Satisfaction Questions" list and convert any of them into an official FAQ with one click** (prefilled form saved to the database); administrators see anonymous statistics. *CourseQ:* `answer_feedback` table, `PUT /api/history/{id}/feedback`, `GET /api/instructor/low-satisfaction`, `LowSatisfactionView.vue`, Convert-to-FAQ dialog (`faqPrefill.js`), duplicate rejection (409, `FaqQuestionNormalizer`). Added 21 December 2026, instructor flow + official verification 22 December 2026.
* **API (Application Programming Interface)** — a defined way for two software components to communicate. *CourseQ:* the backend exposes a REST API under `/api`; the Vue frontend calls it with Axios.
* **Authentication** — proving who you are (login). *CourseQ:* username + password → JWT.
* **Authorization** — deciding what an authenticated user is allowed to do. *CourseQ:* `@PreAuthorize` role checks plus ownership checks in services.
* **Axios** — a JavaScript library for sending HTTP requests from the browser. *CourseQ:* `frontend/src/api/http.js` creates one configured Axios instance (base URL, JWT header, error handling).
* **Async / asynchronous processing** — work that continues in the background instead of blocking the request. *CourseQ:* document extraction runs on a background thread pool after the upload commits.

## B

* **BCrypt** — a deliberately slow password hashing function with a random salt, designed to resist brute-force attacks. *CourseQ:* `BCryptPasswordEncoder` (strength 10); `users.password_hash` stores only the hash.
* **Bean (Spring)** — an object whose lifecycle Spring creates and manages. *CourseQ:* services, controllers, repositories and configuration objects are Spring beans.
* **BOOLEAN MODE (MySQL FULLTEXT)** — a full-text search mode where special operators (`+`, `-`, `*`) control matching. *CourseQ:* `PassageRetriever` sends `term1* term2*` so prefixes match inflected forms.
* **BreakIterator (Java)** — JDK utility that finds sentence and word boundaries in text. *CourseQ:* `DocumentChunker` uses it to split blocks into sentences.

## C

* **Cascade (ON DELETE CASCADE)** — a database referential action: when a parent row is deleted, its child rows are deleted automatically. *CourseQ:* deleting a document deletes its chunks; deleting a history entry deletes its passage snapshots and its `answer_feedback` rating; deleting a user deletes their history and feedback.
* **Chunk (knowledge chunk)** — a piece of a document small enough to return as one searchable passage. *CourseQ:* `knowledge_chunks` table; ≈ 1200 characters (≈ 200 words) per chunk.
* **CI (Continuous Integration)** — practice of automatically building and testing every change. *CourseQ:* not set up as a service; `mvn test` / `npm test` are the local gate.
* **Context (Spring ApplicationContext)** — the container holding all Spring beans and configuration. *CourseQ:* started by `CourseQaApplication`.
* **Controller** — the web layer class that maps HTTP routes to Java methods. *CourseQ:* e.g. `DocumentController`, `SearchController`.
* **CORS (Cross-Origin Resource Sharing)** — browser rule that restricts requests between different origins (scheme/host/port). *CourseQ:* dev uses the Vite proxy (same origin); `SecurityConfig` also allows `localhost:5173/4173` explicitly because auth uses a header, not cookies.
* **CRUD (Create, Read, Update, Delete)** — the four basic data operations. *CourseQ:* provided for categories, courses, users, FAQs, documents.
* **CSRF (Cross-Site Request Forgery)** — an attack where another site makes the browser send an authenticated request automatically. *CourseQ:* disabled because the JWT is sent explicitly in the `Authorization` header, not stored in a cookie the browser sends automatically.
* **CR (Change Request)** — a formal request (from the instructor or a client) to add or modify requirements during a project. *CourseQ:* the mid-term change requests are CR-5A (Answer Feedback) and CR-5B (Course-Scoped Filtering), received and implemented on 21 December 2026; each has a record in `docs/04-change-requests/`.
* **Course-Scoped Filtering (CR-5B)** — the instructor's mid-term change (official document): students restrict search/Q&A to a specific course; **only that course's document passages and FAQs are recalled** (general course-less FAQs and other courses' FAQs are not recalled under a filter); cross-course leakage is prevented. *CourseQ:* `AND d.course_id = :courseId` in candidate SQL, strict `FaqMatcher`/`FaqService.listActive`, Ask / Search course dropdown grouped by document category, **Course FAQs** page (`/faqs`), history filter (`GET /api/history?courseId=`); unknown course → `400 INVALID_COURSE_FILTER`. No schema change. Added 21 December 2026; made strict 22 December 2026.

## D

* **DBMS (Database Management System)** — software that stores and manages a database. *CourseQ:* MySQL 8.4.
* **Dependency Injection (DI)** — giving an object the collaborators it needs through its constructor instead of letting it create them. *CourseQ:* every service/controller uses constructor injection.
* **Denormalization** — deliberately storing redundant data to read faster or preserve history. *CourseQ:* snapshot columns in `query_history` / `query_result_passages`.
* **DTO (Data Transfer Object)** — a simple object used to carry data between layers, separate from database entities. *CourseQ:* Java `record`s such as `DocumentResponse`, `SearchResponse`.
* **DOCX** — Microsoft Word's XML-based document format (a ZIP package containing `word/document.xml`). *CourseQ:* validated by ZIP entries; parsed by Apache POI `DocxTextExtractor`.

## E

* **Entity (JPA)** — a Java class mapped to a database table. *CourseQ:* `User`, `CourseCategory`, `Course`, `CourseDocument`, `KnowledgeChunk`, `Faq`, `QueryHistory`, `QueryResultPassage`.
* **ERD (Entity Relationship Diagram)** — a diagram of database tables and how they relate. *CourseQ:* `docs/02-design/database-design.md`; editable draw.io version: `docs/02-design/CourseQ-ERD.drawio` (PNG preview `CourseQ-ERD.png`).
* **Exception handling** — catching errors and turning them into safe responses instead of crashing. *CourseQ:* `GlobalExceptionHandler` maps exceptions to `ApiError` JSON.
* **Extractor** — class that reads one file format and returns text blocks. *CourseQ:* `TextExtractor` interface with four implementations.

## F

* **FAQ (Frequently Asked Questions)** — standard question/answer pairs. *CourseQ:* `faqs` table + `FaqMatcher` prioritisation.
* **FK (Foreign Key)** — a column referencing the primary key of another table to enforce a valid relationship. *CourseQ:* e.g. `courses.instructor_id → users.id`.
* **Flush (`saveAndFlush`)** — telling the persistence framework (Hibernate/Spring Data JPA) to write pending changes to the database immediately, instead of waiting until the transaction ends. *CourseQ:* update services call `saveAndFlush` so the `@PreUpdate` callback sets the new `updatedAt` **before** the response is mapped (audit fix, 22 Dec 2026).
* **FULLTEXT index (MySQL)** — a special index that maps every word to the rows containing it (an inverted index) so text can be searched quickly with `MATCH … AGAINST`. *CourseQ:* `ft_chunks_content (content, section_title)`.
* **F1 score** — harmonic mean of precision and recall; balances "how many of the student's words the FAQ covers" and "how much of the FAQ the student asked". *CourseQ:* `FaqMatcher`.

## G

* **Git** — distributed version control system that records snapshots (commits) of a project. *CourseQ:* branch `main`, **54 commits** across 18–24 Dec 2026 (author Giftuju), pushed to https://github.com/Giftuju/Topic-5; each real work day adds commits.
* **GitHub / Gitee** — websites that host Git repositories. *CourseQ:* GitHub chosen (via VPN proxy); Gitee as fallback.

## H

* **Hash function** — a function turning input into a fixed-size value (e.g. a hash of a password). *CourseQ:* BCrypt for passwords; HMAC-SHA256 in JWT.
* **Hibernate** — the JPA implementation used by Spring Data JPA to translate objects ↔ SQL. *CourseQ:* `ddl-auto: validate` checks that entities match `init.sql`.
* **HMAC-SHA256 (Hash-based Message Authentication Code with SHA-256)** — a signing method using a secret key. *CourseQ:* JWT signature algorithm (HS256).
* **HTML (Hypertext Markup Language)** — the markup language of web pages. *CourseQ:* `frontend/index.html` and Vue templates.
* **HTTP (Hypertext Transfer Protocol)** — the request/response protocol of the web. *CourseQ:* status codes 200/201/204/400/401/403/404/409/413/500 are used meaningfully.
* **HTTPS** — HTTP over TLS encryption. *CourseQ:* local development uses plain HTTP on localhost.

## I

* **IDOR (Insecure Direct Object Reference)** — vulnerability where changing an id in a URL lets a user access someone else's data. *CourseQ:* prevented by ownership checks (e.g. `GET /api/history/{id}` → 403 for other users).
* **InnoDB** — MySQL's default transactional storage engine. *CourseQ:* all tables use InnoDB, giving transactions, FKs and FULLTEXT support.
* **`innodb_ft_min_token_size`** — MySQL setting (default 3) for the shortest word stored in an InnoDB FULLTEXT index. *CourseQ:* 2-letter terms like "AI" need the LIKE fallback.
* **Interface (Java)** — a contract listing methods a class must implement. *CourseQ:* `TextExtractor`, repository interfaces.
* **Isolation level** — how much concurrent transactions can see of each other. *CourseQ:* MySQL default REPEATABLE READ; taught in the sample lecture notes.

## J

* **JAR (Java ARchive)** — packaged Java application file. *CourseQ:* `mvn package` produces `target/course-qa-1.0.0.jar`.
* **JDBC (Java Database Connectivity)** — standard Java API for talking to databases. *CourseQ:* `mysql-connector-j` driver; native SQL queries run through it.
* **JPA (Java Persistence API)** — standard specification for mapping Java objects to relational tables (implemented by Hibernate). *CourseQ:* entities and repositories.
* **JSON (JavaScript Object Notation)** — text format for structured data. *CourseQ:* all API request/response bodies.
* **JWT (JSON Web Token)** — a signed, compact token carrying claims (who you are, expiry). *CourseQ:* issued at login, verified on every request by `JwtAuthenticationFilter`.

## L

* **LAZY loading** — loading a related entity only when it is first used (opposite: EAGER). *CourseQ:* `@ManyToOne(fetch = FetchType.LAZY)` everywhere; DTO mapping happens inside transactions.
* **LIKE (SQL)** — pattern matching with `%` wildcards. *CourseQ:* fallback candidate lookup for very short terms.
* **LLM (Large Language Model)** — AI model that processes/generates language. *CourseQ:* optional extension, not used.
* **Lombok** — Java library generating getters/setters via annotations. *CourseQ:* deliberately not used, so every line is explicit and easy to explain.

## M

* **Maven** — build and dependency-management tool for Java. *CourseQ:* `pom.xml`, `mvn test`, `mvn spring-boot:run`.
* **Migration (database migration)** — a versioned SQL script that upgrades an existing database to a new schema without losing its data. *CourseQ:* `database/migrations/CR-5A_answer_feedback.sql` adds the `answer_feedback` table with `CREATE TABLE IF NOT EXISTS`; it was applied to a populated database while keeping all 4 existing documents.
* **MD (Markdown)** — plain-text format with lightweight markup (`#` headings, `-` lists, `**bold**`). *CourseQ:* headings become section titles; inline syntax is stripped for clean text.
* **MVC (Model–View–Controller)** — pattern separating data, UI and request handling. *CourseQ:* Spring MVC controllers return DTOs; the Vue app is the view.
* **MVP (Minimum Viable Product)** — smallest working version proving the core workflow. *CourseQ:* instructor upload → chunks → student question → cited passages.

## N

* **N+1 select problem** — one query for a list plus one extra query per item for a relation. *CourseQ:* avoided in list queries with `JOIN FETCH`.
* **NFKC (Unicode Normalization Form Compatibility Composition)** — Unicode normalisation that converts compatibility characters (e.g. full-width letters) to standard ones. *CourseQ:* `TextNormalizer`.
* **Normalization (database)** — organising tables to reduce redundancy and anomalies (1NF, 2NF, 3NF, BCNF). *CourseQ:* the schema follows 3NF/BCNF except intentional snapshots; also the demo question.
* **Null / NULL** — SQL marker for "no value". *CourseQ:* `page_start` is NULL for DOCX/TXT/MD because those formats have no page numbers.

## O

* **OCR (Optical Character Recognition)** — converting images of text into machine-readable text. *CourseQ:* not supported; scanned PDFs fail with a clear message.
* **ORM (Object-Relational Mapping)** — technique mapping Java objects to database rows automatically. *CourseQ:* Hibernate via Spring Data JPA.
* **Overlap (chunking)** — repeating the end of one chunk at the start of the next so a sentence spanning a boundary is not lost. *CourseQ:* ≈ 200 characters.

## P

* **Pagination** — returning long lists in pages (`page`, `size`). *CourseQ:* history and chunk preview.
* **PDF (Portable Document Format)** — fixed-layout document format. *CourseQ:* text-based PDFs parsed page by page with Apache PDFBox.
* **PK (Primary Key)** — column(s) uniquely identifying each row. *CourseQ:* every table has a `BIGINT AUTO_INCREMENT` `id` primary key.
* **POI (Apache POI)** — Java library for reading Microsoft Office files. *CourseQ:* `poi-ooxml` parses DOCX paragraphs, headings and tables.
* **Prefix wildcard (`term*`)** — in MySQL BOOLEAN MODE, matches words beginning with `term`. *CourseQ:* lets "normalize" match "normalized"/"normalization" despite no stemming.
* **Processing state** — lifecycle label of a document: `UPLOADED → PROCESSING → READY | FAILED`. *CourseQ:* `course_documents.status`.
* **Proxy (dev server)** — forwarding requests from one server to another. *CourseQ:* Vite proxies `/api` to `localhost:8080`.

## Q

* **Query history** — saved record of every search and the results shown. *CourseQ:* `query_history` + `query_result_passages`, private per user.

## R

* **RAG (Retrieval-Augmented Generation)** — retrieving relevant passages first, then letting an LLM write an answer grounded in them. *CourseQ:* retrieval half implemented; LLM generation is optional and not added.
* **RBAC (Role-Based Access Control)** — granting permissions by role. *CourseQ:* `STUDENT`, `INSTRUCTOR`, `ADMIN` authorities `ROLE_*`.
* **Record (Java)** — compact immutable class for carrying data; auto-generates constructor, accessors, `equals`, `hashCode`, `toString`. *CourseQ:* DTOs and internal value objects.
* **Relevance score** — number expressing how well a passage matches a query. *CourseQ:* 0–100 weighted formula in `PassageRanker`.
* **Repository (Spring Data)** — interface whose implementation is generated by Spring to access one entity's table. *CourseQ:* e.g. `CourseDocumentRepository`.
* **REST (Representational State Transfer)** — architectural style for web APIs using resources, HTTP verbs and status codes. *CourseQ:* `/api/documents`, `GET/POST/PUT/DELETE`.
* **Rollback** — undoing an uncommitted transaction. *CourseQ:* a failed chunk save never leaves partial data.

## S

* **Sanitiser / sanitisation** — cleaning input so it cannot cause harm. *CourseQ:* tokens reduced to letters/digits before building the FULLTEXT boolean query; original filenames stripped of control characters and never used on disk.
* **Snapshot (history)** — copied values saved at query time so history remains readable. *CourseQ:* `query_result_passages` text/title/location columns.
* **SPA (Single Page Application)** — web app that updates the page without full reloads. *CourseQ:* Vue app with Vue Router.
* **SQL (Structured Query Language)** — language for relational databases. *CourseQ:* `init.sql`; JPQL/native SQL in repositories.
* **Stopword** — very common word ignored in search (e.g. "what", "the", "is"). *CourseQ:* `QueryAnalyzer.STOPWORDS`.
* **Stored filename** — server-generated file name on disk (`UUID.ext`). *CourseQ:* `course_documents.stored_filename`.
* **Strategy pattern** — choosing an interchangeable algorithm at runtime. *CourseQ:* `ExtractorRegistry` picks a `TextExtractor` per extension.

## T

* **Thread pool** — fixed set of worker threads executing queued tasks. *CourseQ:* `documentTaskExecutor` (core 2, max 4, queue 50).
* **Token (search)** — a single word after splitting text (letters/digits only in CourseQ).
* **Token (JWT)** — the encoded string returned at login. *(Two distinct meanings — know both for the defence.)*
* **Transaction** — a unit of database work that commits fully or rolls back entirely. *CourseQ:* `@Transactional` services; `TransactionTemplate` in processing.
* **TXT** — plain-text file, UTF-8 in CourseQ.

## U

* **UI / UX (User Interface / User Experience)** — what the user sees and how smoothly they can use it. *CourseQ:* Element Plus layout, loading/empty/error states.
* **UTC (Coordinated Universal Time)** — the world-wide reference clock; CourseQ stores every timestamp in UTC (`hibernate.jdbc.time_zone=UTC`, and `SET time_zone = '+00:00';` in the SQL scripts since the 22 Dec 2026 audit fix) so server and database rows agree.
* **Upsert (update or insert)** — saving data so that an existing row is updated and a missing row is inserted, without creating duplicates. *CourseQ:* `HistoryService.submitFeedback` looks up the `answer_feedback` row for the history entry: if none exists it creates one, otherwise it updates `helpful` and `comment` on the same row.
* **UUID (Universally Unique Identifier)** — random 128-bit identifier such as `550e8400-e29b-41d4-a716-446655440000`. *CourseQ:* stored file names.
* **UTF-8** — Unicode text encoding; CourseQ decodes text files strictly and rejects invalid bytes.

## V

* **Validation (input)** — checking requests against rules before processing. *CourseQ:* Bean Validation on DTOs (`@NotBlank`, `@Size`, `@Pattern`, `@Email`) + business checks.
* **Verification and validation (testing)** — "building the product right" vs "building the right product". *CourseQ:* FAQ topic and sample DOCX content.
* **Vite** — fast frontend build/dev server used with Vue. *CourseQ:* `npm run dev`, `npm run build`.
* **Vitest** — unit-test runner for Vite projects. *CourseQ:* frontend tests.
* **Vue Router / Pinia** — official routing and state-management libraries for Vue 3. *CourseQ:* role-guarded routes; `auth` store.

## W

* **WebSocket** — persistent two-way connection. *CourseQ:* not used; status polling (every 2 s) keeps it simple.

## X

* **XSS (Cross-Site Scripting)** — injecting malicious scripts into pages through untrusted content. *CourseQ:* document text is rendered only through Vue text interpolation; highlights are offsets; no `v-html`; tested in `HighlightText.spec.js`.

## Y

* **YAML** — human-readable configuration format used by `application.yml`.

## Project-specific names worth knowing

* **`QueryAnalysis`** — record holding raw query, normalised query, terms, full-text terms, short terms.
* **`FaqMatcher` rules** — exact, substantial overlap, single-term, keyword-assisted (see workflows.md).
* **`PassageRanker` weights** — full-text 0.45, coverage 0.30, phrase 0.15, section 0.10.
* **`DocumentStorage.resolveSafely`** — validates UUID pattern and ensures paths stay inside the upload directory.
* **`DocumentProcessingDispatcher`** — decides sync vs async and starts processing after commit.
* **`TransactionTemplate`** — programmatic transaction helper used by `DocumentProcessingService`.
* **`AnswerFeedback`** — entity for `answer_feedback` (CR-5A): one optional rating per history entry (`helpful`, `comment`), cascades on delete.
* **`HistoryService.submitFeedback`** — upsert of the caller's rating on their own history entry (404 unknown, 403 not owner, 400 validation).
* **`INVALID_COURSE_FILTER`** — error code (HTTP 400) returned by `/api/history?courseId=` and `/api/faqs?courseId=` when the given course does not exist (CR-5B).
* **`FaqBrowseView.vue`** — student "Course FAQs" page (`/faqs`), filterable by course and keyword (CR-5B strict).
* **Low-Satisfaction Questions** — the CR-5A instructor list of student questions whose answer received at least one "Not helpful" rating, with counts, latest comment, suggested keywords and FAQ conversion status. *CourseQ:* `GET /api/instructor/low-satisfaction`, `LowSatisfactionService`, `views/instructor/LowSatisfactionView.vue`; an instructor sees only their own courses' questions.
* **Convert to FAQ** — one click on a Low-Satisfaction Question opens the FAQ form prefilled with the question, keywords, course and priority; the instructor writes and reviews the official answer and saves it through `POST /api/faqs`. *CourseQ:* `utils/faqPrefill.js`, `LowSatisfactionView.vue`, duplicate protection in `FaqService`.
* **`FaqQuestionNormalizer`** — canonical form of an FAQ question (NFKC, lower-case, punctuation/whitespace collapsed) used for duplicate detection (409 `CONFLICT` within the same course or general scope).

---

# Part 2 — Additional Terms, Annotations and HTTP Reference (Package Edition)

## A. Spring / JPA annotations met in the code

* **`@SpringBootApplication`** — convenience annotation combining `@Configuration`, `@EnableAutoConfiguration` (Spring Boot guesses sensible beans from the classpath) and `@ComponentScan` (finds classes in the same package and below). *CourseQ:* `CourseQaApplication`.
* **`@Configuration` / `@Bean`** — marks a class that defines Spring beans; an `@Bean` method's return value is registered as a managed object. *CourseQ:* `SecurityConfig.passwordEncoder()`, `AsyncConfig.documentTaskExecutor()`.
* **`@Service` / `@Component` / `@RestController`** — stereotype annotations that register a class as a Spring bean; `@RestController` also means "every returned object is written as JSON/response body".
* **`@ConfigurationProperties`** — binds a prefix of YAML properties (`app.*`) to a Java object's fields/setters. *CourseQ:* `AppProperties`.
* **`@Autowired`** — asks Spring to inject a dependency (field or setter). *CourseQ:* used only in test base class; production code uses constructor injection.
* **`@Transactional(readOnly = true)`** — runs the method in a database transaction optimised for reads; writes rolled back on runtime exceptions.
* **`@Valid`** — triggers Bean Validation on the annotated argument before the method body runs.
* **`@NotBlank`, `@Size`, `@Pattern`, `@Email`, `@Min`, `@Max`, `@NotNull`** — Jakarta Bean Validation rules (not blank, length range, regular expression, email format, numeric range, not null).
* **`@PreAuthorize`** — Spring Security expression evaluated before the method; `hasRole('ADMIN')`, `hasAnyRole('INSTRUCTOR','ADMIN')`.
* **`@RestControllerAdvice` + `@ExceptionHandler`** — central class whose methods handle specified exception types for all controllers.
* **`@Entity`, `@Table`, `@Id`, `@GeneratedValue(IDENTITY)`, `@Column`, `@Enumerated(STRING)`, `@JoinColumn`, `@ManyToOne(fetch = LAZY)`** — JPA mapping annotations: class ↔ table, field ↔ column, primary key generation by database auto-increment, enum stored as text, foreign-key column, "many rows of this entity belong to one parent row, loaded only when used".
* **`@PrePersist` / `@PreUpdate`** — JPA lifecycle callbacks called automatically before an entity is first inserted / updated; used for `createdAt`/`updatedAt`.
* **`@Query`, `nativeQuery = true`, `@Param`, `@Modifying`** — declare a JPQL/SQL query on a repository method, bind named parameters, and mark non-SELECT statements (required for bulk `DELETE`).
* **`@SpringBootTest` / `@ActiveProfiles("test")` / `@Sql`** — start the full Spring application context in tests, select `application-test.yml`, and run a SQL script before each test method.
* **`@BeforeEach`, `@Test`, `@TempDir`** — JUnit 5: method run before every test, a test method, and a temporary folder injected into a test.
* **`@ConfigurationPropertiesScan` / `@EnableConfigurationProperties(AppProperties.class)`** — activates a properties class so it becomes a bean.

## B. HTTP, API and web terms

* **HTTP method** — the verb of a request: `GET` (read), `POST` (create/action), `PUT` (replace/update), `DELETE` (remove), `OPTIONS` (CORS pre-flight).
* **Status code** — three-digit result of a request: 2xx success (200 OK, 201 Created, 204 No Content), 4xx client errors (400, 401, 403, 404, 409, 413), 5xx server errors (500).
* **Request header** — metadata sent with a request, e.g. `Authorization: Bearer <token>`, `Content-Type: application/json`.
* **Query string** — parameters after `?` in a URL, e.g. `/api/history?page=0&size=10`.
* **Path variable** — a value inside the URL path, e.g. `/api/documents/{id}`.
* **`Content-Disposition`** — response header telling the browser to download a file and what filename to suggest (`attachment; filename*=UTF-8''…`).
* **`Content-Type` / MIME type** — media type of a body: `application/json`, `multipart/form-data`, `application/pdf`, `text/plain; charset=UTF-8`.
* **`multipart/form-data`** — encoding for forms that upload files (fields + binary parts with boundaries).
* **Blob (Binary Large Object)** — browser/JS object holding binary data; used by Axios `responseType: 'blob'` for downloads.
* **Proxy** — a server that forwards requests to another server; Vite's dev proxy forwards `/api` from :5173 to :8080.
* **Polling** — repeatedly asking the server for the current state at a fixed interval; `DocumentManagement.vue` polls every 2 seconds while documents are processing.
* **Stateless** — the server keeps no session between requests; every request carries its own proof of identity (JWT).
* **Idempotent** — an operation whose repeated application has the same effect (e.g. `PUT` update, `DELETE` on an already-deleted id returns 404 instead of side effects).
* **Serialization / deserialization** — converting objects → JSON (serialization) and JSON → objects (deserialization); done by Jackson.
* **MockMvc** — Spring test utility that sends simulated HTTP requests through the real filter chain and controllers without starting a network port.
* **Mockito** — Java mocking library used to replace a repository with a fake in unit tests (`when(repo.findActiveWithDetails()).thenReturn(...)`).
* **Test fixture** — fixed data prepared for a test (here: the seed rows from `reset-test-data.sql` and the upload helpers in `IntegrationTestSupport`).
* **Playwright (core)** — browser automation library; `playwright-core` drives the installed Chrome in `tests/e2e/smoke.e2e.mjs`.
* **Vitest / jsdom** — frontend test runner and its simulated browser DOM (Document Object Model).

## C. Security terms

* **Salt** — random data mixed into a password before hashing so identical passwords produce different hashes and precomputed tables ("rainbow tables") fail; BCrypt stores the salt inside the hash string.
* **Principal** — the authenticated identity object; `UserPrincipal` in CourseQ.
* **Bearer token** — a token presented as "whoever bears it is the user"; protection relies on HTTPS and short lifetime.
* **Claim** — a field inside a JWT payload (`sub`, `username`, `role`, `iat`, `exp`).
* **HMAC (Hash-based Message Authentication Code)** — a signature computed with a secret key; proves the token was issued by someone who knows the key and was not modified.
* **Path traversal** — an attack using `../` sequences to escape a directory; blocked by `DocumentStorage.resolveSafely`.
* **Magic bytes** — first bytes of a file that identify its real format (`%PDF-`, `PK` for ZIP/DOCX); used to detect forged extensions.
* **Least privilege** — granting only the minimum rights required; the `course_app` database user cannot run DDL.
* **Hard-coded secret** — a password/key written in source code and committed; avoided by using environment variables (`JWT_SECRET`, `DB_PASSWORD`) with safe local defaults and `.env` ignored by Git.
* **Rate limiting** — restricting how many requests a client may send in a time window; not implemented (noted as a possible improvement).
* **Token expiry** — the `exp` claim after which a JWT is rejected (`expiration-minutes`, default 120).
* **Spring Security filter chain** — ordered list of filters every request passes through before reaching a controller; `JwtAuthenticationFilter` is inserted before `UsernamePasswordAuthenticationFilter`.

## D. Database terms

* **DDL / DML (Data Definition / Data Manipulation Language)** — DDL defines structures (`CREATE TABLE`), DML works with rows (`SELECT`, `INSERT`, `UPDATE`, `DELETE`).
* **Constraint** — a rule enforced by the database (PRIMARY KEY, UNIQUE, FOREIGN KEY, CHECK, NOT NULL).
* **Referential action** — what happens to child rows when a parent row is deleted/updated (`RESTRICT`, `CASCADE`, `SET NULL`).
* **Surrogate key** — a meaningless generated identifier (`id`) used as primary key instead of natural data such as username.
* **JPQL (Java Persistence Query Language)** — object-oriented query language over entities (`SELECT h FROM QueryHistory h …`), translated to SQL by Hibernate.
* **Native query** — raw SQL sent directly to MySQL (`nativeQuery = true`), used for FULLTEXT and the LIKE fallback.
* **Persistence context** — Hibernate's first-level cache holding managed entities for the current transaction; why `clearAutomatically` mattered when bulk-deleting chunks.
* **Projection (Spring Data interface)** — an interface whose getters receive columns of a query result (`ChunkSearchRow`).
* **Constructor expression** — JPQL `SELECT new com…PopularQueryRow(…)` that builds a Java object directly in the query (`QueryHistoryRepository`).
* **`JOIN FETCH`** — JPQL instruction to load a related entity in the same SQL query, avoiding N+1 select problems.
* **Inverted index** — search index mapping each word to the rows containing it; what MySQL FULLTEXT builds.
* **Stopword list (MySQL)** — MySQL's own list of very frequent English words ignored by FULLTEXT, separate from CourseQ's own `STOPWORDS` in `QueryAnalyzer`.
* **Stemming** — reducing words to a common stem (normalization → normal); MySQL InnoDB has none, hence `term*` prefix wildcards.
* **Candidate set / top-k** — Stage 1 fetches up to 50 candidates; Stage 2 selects top 5 as the final "k" results.
* **IDF (Inverse Document Frequency)** — weighting that gives rare words more importance than very common ones in full-text relevance.

## E. General programming terms

* **Constructor injection** — receiving dependencies as constructor parameters; makes dependencies explicit and fields `final`.
* **Record (Java)** — immutable data carrier with auto-generated constructor, accessors, `equals`, `hashCode`, `toString` (e.g. `SearchResponse`).
* **Dependency** — an external library the project uses (declared in `pom.xml` or `package.json`).
* **Build** — compiling and packaging the project (`mvn package`, `npm run build`).
* **Bundler** — tool that merges/optimises frontend files for production (Vite/Rolldown).
* **Lazy route / code splitting** — loading a page's JavaScript only when first visited (`() => import('../views/...')`).
* **Pinia store** — shared reactive state holder (`useAuthStore`).
* **Router guard** — function that runs before navigation and may redirect (`beforeEach` in `router/index.js`).
* **Reactive (Vue)** — data whose changes automatically update the DOM (`ref`, `computed`, `watch`).
* **Wireframe** — low-fidelity sketch of a screen before UI implementation (`../02-design/ui-wireframes.md`).
* **Environment variable** — OS-level named value used to configure the app without code changes.
* **Debugging** — systematically finding a defect: reproduce → inspect logs/tests → isolate cause → fix → re-test (examples in `10-problems-and-resolutions.md`).
* **Regression** — a previously working feature that breaks after a change; guarded by re-running the 134-test suite and E2E after every fix.
