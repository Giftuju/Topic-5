# Requirement Traceability Matrix

Links each official requirement (see `requirements-analysis.md`) to its implementation, source
files, automated tests and demonstration evidence.

Legend for evidence: **UT** = JUnit unit test, **IT** = JUnit integration test (MockMvc + MySQL),
**FT** = Vitest frontend test, **E2E** = browser test (`frontend/tests/e2e/smoke.e2e.mjs`),
**SHOT** = screenshot in `docs/screenshots/`, **MAN** = manual API check recorded in
`docs/03-testing/test-plan-and-results.md`.

## Official Topic 5 requirements

| Requirement | Implementation (main files) | Automated tests | Evidence |
|-------------|-----------------------------|-----------------|----------|
| **T5-01** Three roles with login | `user/Role.java`, `user/User.java`, `auth/AuthService.java`, `security/*`, `config/SecurityConfig.java`, `views/LoginView.vue`, `stores/auth.js`, `router/index.js` | IT `AuthSecurityIntegrationTest` (12 tests), UT `JwtServiceTest` (6) | E2E check 1, SHOT 01-login.png |
| **T5-02** Student: queries, passages, history | `knowledge/SearchService.java`, `SearchController.java`, `HistoryService.java`, `HistoryController.java`, `views/student/StudentSearchView.vue`, `HistoryView.vue` | IT `SearchAndHistoryIntegrationTest` (12 tests) | E2E checks for search, no-result, history; SHOT 05, 06; MAN-01…MAN-10 |
| **T5-03** Instructor: own materials + course FAQs | `document/DocumentService.java`, `DocumentController.java`, `DocumentProcessingService.java`, `faq/FaqService.java`, `components/DocumentManagement.vue`, `FaqManagement.vue` | IT `DocumentIntegrationTest` (9), `FaqIntegrationTest` (8) | E2E checks for upload and FAQ management; SHOT 03, 04 |
| **T5-04** Admin: categories, repository, roles | `course/CourseCategoryService.java`, `course/CourseService.java`, `user/UserService.java`, `admin/AdminStatsService.java`, `views/admin/*.vue` | IT `AdminManagementIntegrationTest` (6), `AuthSecurityIntegrationTest` | E2E checks for admin dashboard, feedback and users; SHOT 07, 08, 10 |
| **T5-05** PDF / DOCX / TXT / MD upload (no OCR) | `document/FileValidator.java`, `extraction/PdfTextExtractor.java`, `DocxTextExtractor.java`, `PlainTextExtractor.java`, `MarkdownExtractor.java`, `ExtractorRegistry.java` | UT `FileValidatorTest` (9), `ExtractorsTest` (10); IT `DocumentIntegrationTest` | E2E step 2–4; MAN-11…MAN-19 (invalid samples) |
| **T5-06** Extract text → knowledge chunks in DB | `extraction/TextNormalizer.java`, `DocumentChunker.java`, `document/DocumentProcessingService.java`, `knowledge/KnowledgeChunk.java`, table `knowledge_chunks` | UT `TextNormalizerTest` (6), `DocumentChunkerTest` (7); IT `DocumentIntegrationTest.uploadAndChunks` | SHOT 03 (chunk counts); MAN-20 (chunk preview) |
| **T5-07** NL/keyword queries → passages with citations | `knowledge/QueryAnalyzer.java`, `PassageRetriever.java`, `PassageRanker.java`, `KnowledgeChunkRepository.java` (FULLTEXT), `PassageCard.vue` | IT `SearchAndHistoryIntegrationTest`; UT `QueryAnalyzerTest` (8), `PassageRankerTest` (5) | E2E step 5 (Page 1 citation, DS310 section citation); SHOT 05 |
| **T5-08** Full-text mode: top passages + highlighted keywords | `knowledge/HighlightService.java`, `PassageRanker.java`, `HighlightText.vue`, `utils/highlight.js` | FT `highlight.spec.js` (5), `HighlightText.spec.js` (3); UT `HighlightServiceTest` (7); IT search tests | E2E check "6 highlighted words"; SHOT 05 |
| **T5-09** FAQ maintenance + prioritised during lookup | `faq/Faq.java`, `FaqMatcher.java`, `FaqService.java`, `FaqController.java`, `FaqAnswerCard.vue` | UT `FaqMatcherTest` (10); IT `FaqIntegrationTest` (8), search tests | E2E check "prioritised standard FAQ answer"; SHOT 04, 05 |
| **T5-10** Auto-log queries & results for review/analysis | `knowledge/QueryHistory.java`, `QueryResultPassage.java`, `SearchService.java`, `HistoryService.java`, `admin/AdminStatsService.java`, `AdminDashboard.vue` | IT `SearchAndHistoryIntegrationTest` (isolation, snapshots, pagination), `AdminManagementIntegrationTest.stats…` | E2E step 6 (history + detail), step 7 (top/unanswered queries); SHOT 06, 07 |
| **T5-11** Spring Boot + Vue + MySQL + PDFBox/POI | `backend/pom.xml`, `frontend/package.json`, versions in README §2 | all suites | build logs |
| **T5-12** Optional extensions (LLM, vector DB, ES, FTS) | Deliberately not implemented; readiness noted in `requirements-analysis.md` §5 | — | — |
| **T5-13** 10-day schedule guidance | Followed via `development-plan.md` (with honest deviation record) | — | `development-plan.md` |
| **CR-5A** Answer feedback (mid-term change) | `knowledge/AnswerFeedback.java`, `AnswerFeedbackRepository.java`, `FeedbackDtos.java`, `HistoryService.submitFeedback`, `HistoryController` (`PUT /api/history/{id}/feedback`), `AdminStatsService`/`AdminDtos.RecentFeedback`, table `answer_feedback`, `StudentSearchView.vue`, `HistoryView.vue`, `AdminDashboard.vue` | IT `FeedbackIntegrationTest` (4 tests); E2E checks "rate an answer as helpful", "mark an answer as not helpful", "history rows show the saved feedback tags", "history detail shows … feedback", "admin dashboard reflects the feedback" | SHOT 05, 06, 10; `docs/04-change-requests/CR-5A-answer-feedback.md`; migration `database/migrations/CR-5A_answer_feedback.sql` |
| **CR-5B** Course-scoped filtering (mid-term change) | `QueryHistoryRepository.findByUserIdAndCourseIdOrderByCreatedAtDesc`, `HistoryService.listMine(page,size,courseId)`, `FaqService.listActive` validation, `HistoryView.vue` course filter, `FaqBrowseView.vue` + route `/faqs` + menu | IT `SearchAndHistoryIntegrationTest.courseScopedHistoryFilteringReturnsOnlyMatchingEntries`, `FaqIntegrationTest.activeFaqsCanBeScopedToACourse`; E2E checks "history can be filtered by course", "student Course FAQs page lists the active FAQs", "Course FAQs can be scoped to a course" | SHOT 09; `docs/04-change-requests/CR-5B-course-scoped-filtering.md` |

## Official Course Guidelines requirements

| Requirement | Implementation / evidence | Status |
|-------------|--------------------------|--------|
| **G-01** Git repository with continuous multi-day history | Local repository initialised (`git init -b main`) on 18 Dec 2026; **17 commits on 18 Dec**, **7 on 19 Dec**, and on 21 Dec the test/slide commits plus the CR-5A/CR-5B work (database, backend, tests, frontend, E2E, docs) — **35 commits in total**, by author `Giftuju <giftujunwa16@gmail.com>` in feature order. Honest real timestamps (no backdating). Remote: **https://github.com/Giftuju/Topic-5**; last confirmed pushed state `5a8c83d` (27 commits); the 21 Dec change-request commits are ready to push and the student pushes after each work session. | In progress — multi-day history growing honestly (18, 19, 21 Dec; more on 22–23 Dec with peer testing and fixes) |
| **G-02** README + SQL script + environment + sample accounts | `README.md`, `database/init.sql`, `database/init-test.sql`, `.env.example`, accounts table in README §6 | Done |
| **G-03** Report: requirements, ERD, workflow diagrams, test cases, AI log | `docs/01-requirements/`, `docs/02-design/database-design.md` (ERD), `workflows.md`, `docs/03-testing/`, `docs/06-report/ai-usage-log.md` | Done (final report compilation pending) |
| **G-04** Presentation slides and live demo | `slides/courseqa-defence-slides.html` (19 slides + `slides/README.md`), `docs/screenshots/` (10 screenshots), demo script `docs/07-defence/11-progress-demo-script.md` | Slides and demo script updated to the final CR-5A/CR-5B state |
| **G-05 / G-07** Full code ownership, no black-box dumping | Incremental verified work; glossary + walkthrough guide (`docs/glossary/`, `docs/07-defence/` to follow) | Ongoing study required by student |
| **G-06** AI Usage Log 0.5–1 page with real issues | `docs/06-report/ai-usage-log.md` (lists 7 real issues observed and fixed during this session) | Done |
| **G-08** Day 2 design review artefacts | `database-design.md`, `workflows.md`, `ui-wireframes.md`, `development-plan.md` — **produced on 18 Dec 2026, not on the official Day 2** (honest status: see plan) | Done late |
| **G-09** Day 5 MVP demo + Git check | Working core workflow demonstrated 18 Dec 2026 via API smoke tests, backend tests, browser E2E (now 124 backend tests and 21 E2E checks). Git history starts 18 Dec 2026 (real commits through 19 and 21 Dec) — the official on-time checkpoint cannot be claimed. | Functionality done; process milestone not on time |
| **G-10** Day 6 change request | CR-5A — Answer Feedback and CR-5B — Course-Scoped Filtering received 21 Dec 2026 and implemented the same day (database, backend, frontend, tests, docs). Records: `docs/04-change-requests/CR-5A-answer-feedback.md`, `CR-5B-course-scoped-filtering.md`. | Done (implemented 21 Dec; 3 working days after the CR was relayed) |
| **G-11** Day 8 peer testing 3–5 issues with screenshots | Plan and issue template ready in `docs/05-peer-testing/`. **Not yet performed — requires the student and a classmate** to hold the session and file 3–5 real GitHub Issues with screenshots (scheduled 22 Dec 2026; fixes 23 Dec 2026). | Pending (student participation required) |
| **G-12** Day 10 live defence | `docs/07-defence/` package (15 files: overview, structure, stack, architecture, security, pipeline, search/FAQ/history, API/frontend, class reference, problems, demo script, 126-question bank, 22 exercises, glossary). | Package done — student practice and rehearsal required |
| **G-13** Live micro-modification | Practice exercises in `docs/07-defence/13-coding-exercises.md` (now 22 exercises including CR-5A/CR-5B changes). | Package done — student practice required |
| **G-14 / G-15** Rubric and defence tiers | Self-assessment in `development-plan.md` §6. | Ongoing |

## Engineering decisions (D-01 … D-16)

| Decision | Where implemented / verified |
|----------|------------------------------|
| D-01 Java 27 + Boot 4.2.1 | `pom.xml`, `README.md` §2, environment report |
| D-02 JWT + BCrypt | `security/JwtService.java`, `config/SecurityConfig.java`, UT `JwtServiceTest`, IT `AuthSecurityIntegrationTest` |
| D-04 Tables (originally eight; nine after CR-5A) | `database/init.sql`, `database-design.md`, `database/migrations/CR-5A_answer_feedback.sql` |
| D-05 Ownership rules | `DocumentService.requireManageAccess`, IT `DocumentIntegrationTest.studentsAndOtherInstructorsCannot…` |
| D-06 State machine | `DocumentProcessingState` flow in `DocumentProcessingService`, MAN-13…MAN-15 |
| D-07 Chunking | `DocumentChunker.java` (MAX 1200 / OVERLAP 200), UT `DocumentChunkerTest` |
| D-08 Retrieval & fallback | `QueryAnalyzer`, `PassageRetriever`, `PassageRanker`, IT `shortTermsUseWholeWordMatchingOnly` |
| D-09 / D-15 FAQ thresholds | `FaqMatcher.java`, UT `FaqMatcherTest` |
| D-10 FAQ scope | `FaqService.java`, IT `FaqIntegrationTest.instructorsMaintainOnlyFaqsOfTheirOwnCourses` |
| D-11 / D-12 History privacy & snapshots | `HistoryService.java`, `query_result_passages` FKs, IT history tests |
| D-13 Deletion guards | `CourseCategoryService.delete`, `CourseService.delete`, `UserService.delete`, `DocumentService.update`, IT admin/document/FAQ tests |
