# 12 (Backend). Backend Class Reference

All classes live under `backend/src/main/java/com/campus/courseqa/`. **97 Java files** exist (90
before CR-5A added `AnswerFeedback`, `AnswerFeedbackRepository` and `FeedbackDtos` on 21 Dec, and
`LowSatisfactionDtos`, `LowSatisfactionService`, `LowSatisfactionController`,
`FaqQuestionNormalizer` on 22 Dec); every one is listed below with its responsibility and the
details most likely to be asked about.

**Annotations you will see everywhere (quick reminder):**
`@RestController` = class handles HTTP requests and returns JSON; `@RequestMapping("/api/...")` =
base URL; `@GetMapping/@PostMapping/@PutMapping/@DeleteMapping` = HTTP method + path;
`@RequestBody` = JSON body → object; `@RequestParam` / `@PathVariable` = query/form parameter / URL
segment; `@Valid` = run Bean Validation; `@Service` = business-logic Spring bean; `@Repository`
(implicit for repository interfaces) = data access bean; `@Component` = generic Spring bean;
`@Configuration` + `@Bean` = factory configuration; `@Transactional` = wrap method in a database
transaction; `@PreAuthorize` = role check before the method runs; `@Entity` = JPA table mapping;
`@Id`, `@GeneratedValue(IDENTITY)` = auto-increment primary key; `@Column` = column mapping;
`@ManyToOne(fetch = LAZY)` + `@JoinColumn` = foreign-key relation loaded on demand; `@Enumerated(STRING)`
= store enum name; `@PrePersist` / `@PreUpdate` = lifecycle callbacks setting timestamps;
`@ConfigurationProperties` = bind `app.*` YAML into a typed object; `@RestControllerAdvice` +
`@ExceptionHandler` = central exception translation; `@Modifying` = non-SELECT query;
`@Query` = JPQL or (with `nativeQuery = true`) SQL.

---

## 12.1 Entry point and configuration (`config/`)

| Class | Annotations | Responsibility | Details worth knowing |
|-------|-------------|----------------|-----------------------|
| `CourseQaApplication` | `@SpringBootApplication`, `@EnableConfigurationProperties(AppProperties.class)` | Starts embedded Tomcat, component scan from `com.campus.courseqa`, auto-configuration | `main` calls `SpringApplication.run` |
| `AppProperties` | `@ConfigurationProperties(prefix = "app")` | Typed YAML settings | `storage.uploadDir` (default `./data/uploads`), `processing.async` (default true), `upload.maxFileSizeBytes` (20 971 520), `search.maxResults` (5), `search.maxCandidates` (50), `security.jwt.secret`, `security.jwt.expirationMinutes` (120) |
| `SecurityConfig` | `@Configuration`, `@EnableWebSecurity`, `@EnableMethodSecurity` | Security beans & rules | `passwordEncoder()` → `new BCryptPasswordEncoder()`; `authenticationProvider(CustomUserDetailsService, PasswordEncoder)` → `new DaoAuthenticationProvider(userDetailsService)` + encoder; `authenticationManager(AuthenticationConfiguration)`; `securityFilterChain(HttpSecurity)`: csrf disabled, cors, STATELESS, formLogin/httpBasic/logout disabled, permit `POST /api/auth/login` + `/error`, anyRequest authenticated, entry point → JSON 401 `UNAUTHENTICATED`, access denied handler → JSON 403 `FORBIDDEN`, `addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)`; `corsConfigurationSource()` allows localhost/127.0.0.1 5173 & 4173, methods GET/POST/PUT/DELETE/OPTIONS, headers Authorization/Content-Type, maxAge 3600 |
| `AsyncConfig` | `@Configuration` | Thread pool | `@Bean(name = "documentTaskExecutor")` → `ThreadPoolTaskExecutor` core 2, max 4, queue 50, prefix `doc-proc-`, `waitForTasksToCompleteOnShutdown(true)`, `awaitTerminationSeconds(30)`, `initialize()` |

## 12.2 Common (`common/`, `common/exception/`)

| Class | Responsibility | Details |
|-------|----------------|---------|
| `ApiError` (record) | Uniform error JSON | `timestamp, status, error, code, message, path, fieldErrors`; static factories `of(...)` |
| `PageResponse<T>` (record) | Pagination envelope | `content, page, size, totalElements, totalPages`; `from(Page<E>, Function<E,T> mapper)` |
| `GlobalExceptionHandler` | `@RestControllerAdvice` — turns exceptions into `ApiError` | Handlers: `ApiException` → its status/code; `MethodArgumentNotValidException` → 400 `VALIDATION_FAILED` + `fieldErrors` map (field → default messages joined by "; "); `ConstraintViolationException`/`HandlerMethodValidationException` → 400; `HttpMessageNotReadableException` → 400 `MALFORMED_REQUEST`; `MissingServletRequestPartException`/`MissingServletRequestParameterException` → 400 `MISSING_PARAMETER`; `MethodArgumentTypeMismatchException` → 400 `INVALID_PARAMETER`; `MaxUploadSizeExceededException` → 413 `FILE_TOO_LARGE` (limit text from `AppProperties`); `MultipartException` → 400 `INVALID_UPLOAD`; `DataIntegrityViolationException` → 409 `DATA_CONFLICT` (warn log with most specific cause); `AccessDeniedException` → 403 `FORBIDDEN`; `AuthenticationException` → 401; `HttpRequestMethodNotSupportedException` → 405; `NoResourceFoundException` → 404; `Exception` → 500 `INTERNAL_ERROR` (error logged, generic message) |
| `ApiException` | Base business exception | fields `HttpStatus status`, `String code` |
| `BadRequestException` | 400 | codes `BAD_REQUEST` or custom (e.g. `EMPTY_QUERY`) |
| `UnauthorizedException` | 401 `UNAUTHORIZED` | login failure, missing current user |
| `ForbiddenException` | 403 `FORBIDDEN` | ownership/scope denials |
| `NotFoundException` | 404 `NOT_FOUND` | missing entity |
| `ConflictException` | 409 `CONFLICT` | duplicates, in-use deletions |
| `PayloadTooLargeException` | 413 `FILE_TOO_LARGE` | explicit size check |
| `DocumentProcessingException` | unchecked, internal | message stored in `course_documents.error_message`; never returned as HTTP |

## 12.3 Security (`security/`)

| Class | Responsibility | Key implementation facts |
|-------|----------------|--------------------------|
| `UserPrincipal` | Implements `UserDetails`; per-request identity | fields `id, username, passwordHash, fullName, role, active`; `from(User)`; `getAuthorities()` → `ROLE_<role>`; `isEnabled()` → active; other account flags true |
| `CustomUserDetailsService` | `UserDetailsService.loadUserByUsername` | `userRepository.findByUsername` → `UserPrincipal.from`; `UsernameNotFoundException` if absent |
| `JwtService` | Issue & verify JWTs | constructor validates secret ≥ 32 bytes and expiry > 0 (else `IllegalStateException`); `generateToken(principal)` builds `Jwts.builder().subject(id).claim("username").claim("role").issuedAt(now).expiration(now+exp).signWith(key, Jwts.SIG.HS256).compact()`; `extractUserId(token)` → `Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload()` → `Long.valueOf(subject)` (throws `JwtException` if bad); `getExpirationSeconds()` |
| `JwtAuthenticationFilter` | `@Component` `OncePerRequestFilter` | reads `Authorization: Bearer …` only when SecurityContext is empty; `extractUserId` → `userRepository.findById` → `.filter(active)` → sets `UsernamePasswordAuthenticationToken(principal, null, authorities)` with web details; catches `JwtException \| IllegalArgumentException` → clears context (anonymous); always `filterChain.doFilter` |
| `CurrentUser` | `@Component` helper | `require()` reads `SecurityContextHolder`; if no authenticated `UserPrincipal` → 401 `UnauthorizedException`; `id()` shortcut |

## 12.4 Authentication (`auth/`)

| Class | Responsibility | Key methods |
|-------|----------------|-------------|
| `AuthController` | `/api/auth` | `POST /login` (`@Valid LoginRequest`), `GET /me`, `PUT /me/password` → 204 |
| `AuthService` | Login/profile/password business logic | `login`: `authenticationManager.authenticate(UsernamePasswordAuthenticationToken(username,password))` → cast `UserPrincipal` → load `User` → `jwtService.generateToken` → `LoginResponse(token, "Bearer", expiresInSeconds, UserInfo.from(user))`; any `AuthenticationException` → `UnauthorizedException("Invalid username or password")`. `currentUserInfo()`: load by `currentUser.id()`. `changePassword`: `passwordEncoder.matches(current)` else 400 `INVALID_CURRENT_PASSWORD`; matches(new, hash) → 400 `SAME_PASSWORD`; encode & save |
| `AuthDtos` | Records | `LoginRequest(@NotBlank @Size(max=50) username, @NotBlank @Size(max=100) password)`; `UserInfo(id, username, fullName, email, role)` with `from(User)`; `LoginResponse(token, tokenType, expiresInSeconds, user)`; `ChangePasswordRequest(@NotBlank currentPassword, @NotBlank @Pattern(PasswordPolicy.REGEX) newPassword)` |

## 12.5 Users (`user/`)

| Class | Responsibility | Key details |
|-------|----------------|-------------|
| `Role` (enum) | `STUDENT, INSTRUCTOR, ADMIN` | stored as string |
| `User` (entity) | Table `users` | fields id, username, email, passwordHash (`password_hash`), fullName, role, active, createdAt, updatedAt; `@PrePersist`/`@PreUpdate` set Instants; constructor `(username, email, passwordHash, fullName, role)` sets active = true |
| `UserRepository` | JPA repository | `findByUsername`, `existsByUsername`, `existsByUsernameIgnoreCase`, `existsByEmailIgnoreCase`, `existsByEmailIgnoreCaseAndIdNot`, `countByRole`, `countByRoleAndActiveTrue` |
| `PasswordPolicy` | Constants | `REGEX = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{8,72}$"`, `MESSAGE` |
| `UserDtos` | Records | `CreateUserRequest` (username pattern `^[A-Za-z0-9][A-Za-z0-9._-]*$` 3–50, `@Email` email ≤120, fullName ≤100, password pattern, role), `UpdateUserRequest(email, fullName, role, active)`, `ResetPasswordRequest(newPassword)`, `UserResponse.from(User)` |
| `UserService` | Admin user management | `list(role, query)` in-memory filter username/fullName/email; `create`: case-insensitive username/email duplicate checks → 409; encode password. `update`: self role change / disable → 400; last active admin guard (`countByRoleAndActiveTrue(ADMIN) − 1 == 0` → 409); email duplicate excluding self → 409. `resetPassword`. `delete`: self → 400; instructor of any course → 409; owns documents (`countByUploadedById > 0`) → 409; authored FAQs (`countByCreatedById > 0`) → 409; else delete (history cascades in DB) |
| `AdminUserController` | `/api/admin/users` `@PreAuthorize("hasRole('ADMIN')")` | `GET ?role=&q=`, `POST` (201), `PUT /{id}`, `PUT /{id}/password` (204), `DELETE /{id}` (204) |

## 12.6 Courses & categories (`course/`)

| Class | Responsibility | Key details |
|-------|----------------|-------------|
| `CourseCategory` (entity) | `course_categories` | id, name, description, timestamps |
| `Course` (entity) | `courses` | id, code, name, description, `@ManyToOne(LAZY) category` (`category_id`), `@ManyToOne(LAZY) instructor` (`instructor_id`), timestamps |
| `CourseCategoryRepository` | JPA | `findAllByOrderByNameAsc`, `existsByNameIgnoreCase`, `existsByNameIgnoreCaseAndIdNot` |
| `CourseRepository` | JPA | `findAllWithDetails` (`JOIN FETCH c.category JOIN FETCH c.instructor ORDER BY c.code`), `findWithDetailsById`, `findByInstructorIdWithDetails`, `existsByCodeIgnoreCase`, `existsByCodeIgnoreCaseAndIdNot`, `countByCategoryId`, `existsByInstructorId` |
| `CourseDtos` | Records | `CategoryRequest(name ≤100, description ≤500)`, `CategoryResponse(…, courseCount, …)`, `CourseRequest(code pattern `^[A-Za-z0-9][A-Za-z0-9 _-]*$` ≤20, name ≤150, description ≤1000, categoryId @NotNull, instructorId @NotNull)`, `CourseResponse(…, categoryName, instructorName, documentCount, readyDocumentCount …)` |
| `CourseCategoryService` | Category logic | `listAll` (with courseCount), `create`/`update` (trim, duplicate name → 409), `delete` (courses exist → 409 "…course(s) still belong to it…") |
| `CourseCategoryController` | `/api/categories` | GET any authenticated; POST/PUT/DELETE `@PreAuthorize("hasRole('ADMIN')")` |
| `CourseService` | Course logic | `list(categoryId, instructorId)` filter in Java over `findAllWithDetails`; `listMine()`; `get(id)`; `create` (code upper-cased, duplicate → 409; category must exist else 400; instructor must exist and have role INSTRUCTOR else 400); `update`; `delete` (documents or FAQs exist → 409 with both counts) |
| `CourseController` | `/api/courses` | GET list, GET `/mine` (INSTRUCTOR), GET `/{id}`, POST/PUT/DELETE (ADMIN) |

## 12.7 Documents (`document/`, `storage/`)

| Class | Responsibility | Key details |
|-------|----------------|-------------|
| `DocumentStatus` (enum) | `UPLOADED, PROCESSING, READY, FAILED` | |
| `CourseDocument` (entity) | `course_documents` | constructor sets status UPLOADED; fields matching every column (§DB doc); `@PrePersist`/`@PreUpdate` timestamps |
| `CourseDocumentRepository` | JPA | `findAllWithDetails`, `findWithDetailsById` (JOIN FETCH course + course.category + uploadedBy), `findByCourseIdAndStatusWithDetails`, `countByCourseId`, `countByCourseIdAndStatus`, `countByUploadedById`, `countByStatus`, `findTop5ByOrderByCreatedAtDesc` |
| `DocumentDtos` | Records | `DocumentResponse.from(CourseDocument)` (19 fields), `UpdateDocumentRequest(@NotBlank title ≤200, description ≤1000, @NotNull courseId)`, `ChunkResponse(id, chunkIndex, sectionTitle, pageStart, pageEnd, charStart, charEnd, wordCount, content)` |
| `FileValidator` | Upload validation | `ALLOWED_EXTENSIONS = Set.of("pdf","docx","txt","md")`; `validate(MultipartFile)` → extension; private `validatePdf` (`%PDF-`), `validateDocx` (PK + zip entries), `validatePlainText` (NUL in first 8192 bytes, strict UTF-8); static `extensionOf(filename)` |
| `DocumentService` | Document use cases | `upload(...)` (§06), `listManaged(courseId,status,query)` (admin all / instructor own, filter in Java), `get(id)` (student sees READY only else 404), `listReadyByCourse`, `update` (move rules + FAQ-link conflict), `delete` (bulk chunk delete → `deleteById` → after-commit file delete), `reprocess`, `download` (returns `DownloadFile(resource, filename, contentType)` by extension), `chunks(id,page,size)` (size clamped 1–100), `requireUploadRole`, `requireManageAccess`, `sanitizeOriginalFilename`, `titleFromFilename`, `runAfterCommit` |
| `DocumentProcessingDispatcher` | Timing of processing | `dispatchAfterCommit(id)`: sync if `!async`; else register `afterCommit` → `submit(id)` → `documentTaskExecutor.execute(() -> processingService.process(id))`; `TaskRejectedException` → `markFailed(id, "The server is busy right now. Please click Reprocess in a moment")` |
| `DocumentProcessingService` | Pipeline + state machine | `process(id)` (tx1 PROCESSING → extract → normalise → chunk → tx2 delete chunks, insert chunks, READY), `markFailed(id,msg)` (tx3), `emptyTextMessage(ext)`, private `ProcessingInput` record; `TransactionTemplate` built from injected `PlatformTransactionManager` |
| `DocumentController` | `/api/documents` | `POST` multipart (201), `GET` list (INSTRUCTOR/ADMIN), `GET /course/{courseId}` (any), `GET /{id}`, `PUT /{id}`, `DELETE /{id}` (204), `POST /{id}/reprocess`, `GET /{id}/chunks?page=&size=`, `GET /{id}/download` → `ResponseEntity<Resource>` with `Content-Disposition.attachment().filename(name, UTF_8)` |
| `DocumentStorage` | Disk storage | see §06 8.3; `SAFE_STORED_NAME` pattern, `resolveSafely`, `store`, `exists`, `loadAsResource`, `deleteQuietly`, `getRootDir` |
| `StorageException` | Runtime storage failure | → 500 via `GlobalExceptionHandler` |

## 12.8 Extraction (`extraction/`)

| Class | Responsibility | Key details |
|-------|----------------|-------------|
| `ExtractedBlock` (record) | One paragraph/heading/row | `(String text, Integer pageNumber, String sectionTitle)` |
| `ExtractionResult` (record) | Output of an extractor | `(List<ExtractedBlock> blocks)`, `isEmpty()` |
| `TextExtractor` (interface) | Strategy | `supportedExtension()`, `extract(Path)` |
| `PdfTextExtractor` | PDFBox | `@Component`; extension `pdf`; page-by-page `PDFTextStripper`; paragraphs split `\R\s*\R+`; sectionTitle null; error messages for password/corrupt |
| `DocxTextExtractor` | POI | `@Component`; extension `docx`; `getBodyElements()`; heading styles `heading*`, `title`, `subtitle` update `currentSection`; tables joined `" | "`; pages null |
| `PlainTextExtractor` | TXT | `@Component`; extension `txt`; strict UTF-8; NUL check; blank-line paragraphs |
| `MarkdownExtractor` | Markdown | `@Component`; extension `md`; heading/list/code-fence/rule/blockquote handling; `cleanInline(raw)` static package-private (tested); paragraph buffer |
| `ExtractorRegistry` | Selects extractor | constructor takes `List<TextExtractor>` → unmodifiable map; `forExtension(ext)` throws `DocumentProcessingException` if unknown |
| `TextNormalizer` | Static text utilities | `normalize`, `decodeUtf8Strict`, `countWords`, `truncate` |
| `ChunkDraft` (record) | Chunk before saving | `(chunkIndex, content, sectionTitle, pageStart, pageEnd, charStart, charEnd, wordCount)` |
| `DocumentChunker` | Chunking | `MAX_CHARS = 1200`, `OVERLAP_CHARS = 200`; `chunk(List<ExtractedBlock>)`; private `buildSentences`, `splitLongSentence`, `packIntoChunks`, `Sentence` record |

## 12.9 Knowledge & retrieval (`knowledge/`)

| Class | Responsibility | Key details |
|-------|----------------|-------------|
| `KnowledgeChunk` (entity) | `knowledge_chunks` | constructor from `ChunkDraft` values; `@PrePersist` createdAt |
| `ChunkSearchRow` (interface) | Projection of native query row | getters chunkId, documentId, documentTitle, courseId, courseCode, courseName, sectionTitle, pageStart, pageEnd, chunkIndex, content, wordCount, ftScore |
| `KnowledgeChunkRepository` | Chunk persistence + search SQL | 4 native candidate queries (`findFullTextCandidates`, `findFullTextCandidatesByCourse`, `findLikeCandidates`, `findLikeCandidatesByCourse`), `deleteByDocumentId` (`@Modifying(flushAutomatically = true, clearAutomatically = true)` JPQL `DELETE FROM KnowledgeChunk c WHERE c.document.id = :documentId`), `findByDocumentIdOrderByChunkIndexAsc(documentId, Pageable)`, `countByDocumentId` |
| `QueryAnalysis` (record) | Analysis result | fields + `hasFullTextTerms()`, `booleanQuery()`, `likeTerm()` |
| `QueryAnalyzer` | Query preprocessing | constants + `analyze(raw)` + static `contentTerms(text)`; `STOPWORDS` set; detailed in §07 |
| `HighlightRange` (record) | One highlighted span | `(int start, int end, String term)` |
| `HighlightService` | Matching/highlighting/phrase | `MatchAnalysis` record + `empty()`; `analyzeMatch(text, terms)`, `phraseScore(text, terms)`, static `tokenMatches(term, lowerToken)` |
| `PassageRanker` | Scoring & ordering | constants `WEIGHT_FULL_TEXT 0.45`, `WEIGHT_COVERAGE 0.30`, `WEIGHT_PHRASE 0.15`, `WEIGHT_SECTION 0.10`; `ScoredPassage` record `(row, score, breakdown, matchedTerms, highlights)`; `rank(candidates, analysis, maxResults)`; static `round(value, decimals)` |
| `PassageRetriever` | Candidate selection | `retrieve(analysis, courseId)` chooses FULLTEXT vs LIKE, calls ranker with `app.search.*` |
| `SearchDtos` | Records | `SearchRequest(@NotBlank @Size(max=500) query, Long courseId)`, `ScoreBreakdown`, `PassageResult`, `FaqMatchResult`, `SearchResponse` |
| `SearchService` | Orchestrator | `@Transactional search(SearchRequest)`; persists `QueryHistory` + `QueryResultPassage`; builds response; `toFaqResult`, `truncate` |
| `SearchController` | `POST /api/search` | `@Valid @RequestBody SearchRequest` → `SearchResponse` |
| `QueryHistory` (entity) | `query_history` | constructor with snapshots; `@PrePersist` createdAt; setters for `resultCount` |
| `QueryResultPassage` (entity) | `query_result_passages` | constructor with all snapshot fields |
| `QueryHistoryRepository` | History queries | `findByUserIdOrderByCreatedAtDesc`, **`findByUserIdAndCourseIdOrderByCreatedAtDesc(userId, courseId, pageable)` (CR-5B)**, `findWithDetailsById` (`JOIN FETCH h.user LEFT JOIN FETCH h.course`), `countByResultCountAndFaqMatchCount`, `countByCreatedAtAfter`, `findPopularQueries(Pageable)`, `findUnansweredQueries(Pageable)` (constructor expression `PopularQueryRow`) |
| `QueryResultPassageRepository` | Passage snapshots | `findByQueryHistoryIdOrderByRankPositionAsc` |
| `PopularQueryRow` (record) | Analytics row | `(normalizedQuery, sampleQuery, total, noResultCount, lastAskedAt)` |
| `HistoryDtos` | Records | `HistorySummary` (**+ `Boolean feedbackHelpful`**), `TopFaqSnapshot(faqId, question, answer, faqStillExists)`, `HistoryPassage`, `HistoryDetail` (**+ `FeedbackDtos.FeedbackResponse feedback`**) |
| `HistoryService` | Own-history logic | `listMine(page, size, courseId)` (**CR-5B:** validates course → 400 `INVALID_COURSE_FILTER`; loads feedback flags with `findByQueryHistoryIdIn`), `getMine(id)` (ownership 403; adds `FeedbackResponse` or null), **`submitFeedback(historyId, FeedbackRequest)` (CR-5A, `@Transactional` upsert; `saveAndFlush` so the response carries the new `updatedAt` — 22 Dec audit)**, `deleteMine(id)`, private `findOwned(id)`, private static `trimToNull(value)`, re-highlights saved passages |
| `HistoryController` | `/api/history` | GET list (`@RequestParam(required = false) Long courseId`), GET `/{id}`, **PUT `/{id}/feedback` (`@Valid FeedbackRequest` → `FeedbackResponse`)**, DELETE `/{id}` → 204 |
| `AnswerFeedback` (entity — **CR-5A, new**) | `answer_feedback` | LAZY `@ManyToOne(optional = false)` `queryHistory` (`@JoinColumn(name = "query_history_id", nullable = false, unique = true)`) and `user` (`user_id`); `boolean helpful`; `@Column(length = 500) String comment`; `createdAt`/`updatedAt` via `@PrePersist`/`@PreUpdate`; constructor `(QueryHistory, User, boolean, String)`; setters only for `helpful`, `comment` |
| `AnswerFeedbackRepository` (**new**) | Feedback queries | `findByQueryHistoryId(Long)`, `findByQueryHistoryIdIn(Collection<Long>)`, `countByHelpful(boolean)`, `findTop5ByOrderByUpdatedAtDesc()`, **`findAllWithHistoryAndCourse()`** (22 Dec — `@Query` JOIN FETCH `queryHistory` + LEFT JOIN FETCH `course`, ORDER BY `updatedAt DESC, id DESC`) |
| `FeedbackDtos` (**new**) | Records | `FeedbackRequest(@NotNull Boolean helpful, @Size(max = 500) String comment)`, `FeedbackResponse(id, queryHistoryId, helpful, comment, createdAt, updatedAt)` with `from(AnswerFeedback)` |
| `LowSatisfactionDtos` (**new, 22 Dec — CR-5A instructor**) | Records | `LowSatisfactionReport(totalQuestions, totalNotHelpful, totalHelpful, items)`; `LowSatisfactionItem(courseId, courseCode, courseName, queryText, normalizedQuery, suggestedKeywords, notHelpfulCount, helpfulCount, lastFeedbackAt, latestComment, faqExists, faqId, faqQuestion, faqActive)` — no student identity |
| `LowSatisfactionService` (**new, 22 Dec — CR-5A instructor**) | Low-Satisfaction aggregation | `@Transactional(readOnly = true) list(Long courseId)`: role check (INSTRUCTOR/ADMIN; student → 403); instructor scope via `courseRepository.findByInstructorIdWithDetails` (own courses only; other course → 403; unknown → 400 `INVALID_COURSE_FILTER`; "All courses" rows admin-only); `feedbackRepository.findAllWithHistoryAndCourse()` grouped by `(courseId, normalizedQuery)`; keeps groups with `notHelpful ≥ 1`; computes counts, `lastFeedbackAt`, latest non-blank Not-helpful comment, `suggestedKeywords` (normalised terms joined by ", "), and `faqExists`/`faqId`/`faqQuestion`/`faqActive` via `FaqQuestionNormalizer` + `faqRepository.findAllWithDetails()`; sorts notHelpful desc → last feedback desc → question; returns totals |
| `LowSatisfactionController` (**new, 22 Dec — CR-5A instructor**) | `GET /api/instructor/low-satisfaction` | `@PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")`; `@RequestParam(required = false) Long courseId` → `LowSatisfactionReport` |

## 12.10 FAQ (`faq/`)

| Class | Responsibility | Key details |
|-------|----------------|-------------|
| `Faq` (entity) | `faqs` | LAZY ManyToOne course, document, createdBy; fields question, answer, keywords, priority, active, timestamps; `@PrePersist`/`@PreUpdate` |
| `FaqRepository` | JPA | `findAllWithDetails`, `findActiveWithDetails` (WHERE active = true ORDER BY priority DESC, id ASC), `findWithDetailsById` (all LEFT JOIN FETCH), `countByCourseId`, `countByDocumentId`, `countByCreatedById` |
| `FaqMatcher` | Matching algorithm | `MAX_MATCHES = 3`; `FaqMatch` record `(Faq faq, double score, List<String> matchedTerms)`; `match(QueryAnalysis, Long courseId)`; **strict CR-5B scope (22 Dec):** when `courseId != null`, skips general (`course == null`) and other-course FAQs; rules in §07 9.5 |
| `FaqQuestionNormalizer` (**new, 22 Dec — CR-5A**) | Duplicate-detection key | static `normalize(String)`: NFKC → lower-case (`Locale.ROOT`) → every run of `[^\p{L}\p{N}]+` replaced by one space → trim; `"What is a composite key?"` equals `"  what is a COMPOSITE   key "` |
| `FaqDtos` | Records | `FaqRequest(question @NotBlank ≤500 + @Pattern must contain a letter/digit, answer @NotBlank ≤20000, keywords ≤500, priority @Min(0) @Max(1000), active, courseId, documentId)`, `FaqResponse.from(Faq)` — the pattern was added in the peer-testing fix `bfeb82e` |
| `FaqService` | FAQ business rules | `listActive(courseId, documentId)` (**CR-5B:** unknown `courseId` → 400 `INVALID_COURSE_FILTER`; **strict filter (22 Dec):** `courseId == null || (faq.course != null && faq.course.id.equals(courseId))` — general FAQs are returned only when no course filter is given); `listForManagement(courseId, query)`; `create`; `update` (uses `saveAndFlush` so the response carries the new `updatedAt` — 22 Dec audit); `delete`; `resolveCourse(courseId, principal)` (instructor must own course; general only admin); `resolveDocument(documentId, course)` (must belong to course; doc alone derives course); `requireMaintainerRole`, `canViewInManagement`, `requireManageAccess`; **`requireUniqueQuestion(question, courseId, excludeId)` (22 Dec — CR-5A duplicate rule):** throws 409 `ConflictException` naming the existing FAQ when the normalised question already exists in the same scope (same course, or general for admins); called in `create` and `update`; the FAQ being edited is excluded; inactive FAQs also block duplicates |
| `FaqController` | `/api/faqs` | GET active (any), GET `/manage` (INSTRUCTOR/ADMIN), POST (201), PUT `/{id}`, DELETE `/{id}` (204) |

## 12.11 Administration (`admin/`)

| Class | Responsibility | Key details |
|-------|----------------|-------------|
| `AdminDtos` | Records | `PopularQuery(query, total, noResultCount, lastAskedAt)`, `RecentDocument(id, title, courseCode, uploaderName, status, chunkCount, createdAt)`, **`RecentFeedback(queryText, helpful, comment, createdAt)` (CR-5A, no student identity)**, `AdminStatsResponse(… + helpfulFeedbackCount, notHelpfulFeedbackCount, recentFeedback)` |
| `AdminStatsService` | Aggregation | `@Transactional(readOnly = true) getStats()`: role counts via `Role.values()`, status counts via `DocumentStatus.values()`, `sevenDaysAgo`, top 10 queries, top 10 unanswered, top 5 recent documents (`toRecentDocument` reads lazy course/uploader inside transaction), `totalUsers`, `activeUsers` (count over `findAll()` where active), **CR-5A:** `feedbackRepository.countByHelpful(true/false)` and `findTop5ByOrderByUpdatedAtDesc()` mapped to `RecentFeedback` |
| `AdminStatsController` | `GET /api/admin/stats` | `@PreAuthorize("hasRole('ADMIN')")` |

## 12.12 Transactions, exceptions and logging — the rules used consistently

* Every public **write** service method is `@Transactional`; read methods use `@Transactional(readOnly = true)`.
* Controllers never catch exceptions; `GlobalExceptionHandler` translates them.
* Expected business failures use the typed exceptions (`BadRequestException`, `NotFoundException`, …)
  so the HTTP status is explicit at the throw site.
* Internal failures that should never leak details are logged (`log.error`) and return a generic 500.
* Processing failures are **not** HTTP errors: they are stored in the database (`FAILED` + message)
  because processing happens after the upload response (async) or inside it (sync tests).
* Logging is SLF4J (`LoggerFactory.getLogger(Class)`) — `INFO` for lifecycle (storage directory,
  processing success), `WARN` for expected failures (invalid processing, data conflicts), `ERROR`
  for unexpected exceptions.
* Update methods that return a DTO call `saveAndFlush` (not `save`) so the JPA `@PreUpdate`
  callback runs before the response is mapped and `updatedAt` is fresh (22 Dec 2026 audit). SQL
  seed scripts set `SET time_zone = '+00:00';` so SQL-written timestamps are UTC like Hibernate's
  (`hibernate.jdbc.time_zone=UTC`).
