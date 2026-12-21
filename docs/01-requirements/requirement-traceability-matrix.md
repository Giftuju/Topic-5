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
| **T5-01** Three roles with login | `user/Role.java`, `user/User.java`, `auth/AuthService.java`, `security/*`, `config/SecurityConfig.java`, `views/LoginView.vue`, `stores/auth.js`, `router/index.js` | IT `AuthSecurityIntegrationTest` (11 tests), UT `JwtServiceTest` (6) | E2E step 1, SHOT 01-login.png |
| **T5-02** Student: queries, passages, history | `knowledge/SearchService.java`, `SearchController.java`, `HistoryService.java`, `HistoryController.java`, `views/student/StudentSearchView.vue`, `HistoryView.vue` | IT `SearchAndHistoryIntegrationTest` (10 tests) | E2E steps 5–6, SHOT 05, 06; MAN-01…MAN-10 |
| **T5-03** Instructor: own materials + course FAQs | `document/DocumentService.java`, `DocumentController.java`, `DocumentProcessingService.java`, `faq/FaqService.java`, `components/DocumentManagement.vue`, `FaqManagement.vue` | IT `DocumentIntegrationTest` (8), `FaqIntegrationTest` (6) | E2E steps 2–3, SHOT 03, 04 |
| **T5-04** Admin: categories, repository, roles | `course/CourseCategoryService.java`, `course/CourseService.java`, `user/UserService.java`, `admin/AdminStatsService.java`, `views/admin/*.vue` | IT `AdminManagementIntegrationTest` (5), `AuthSecurityIntegrationTest` | E2E step 7, SHOT 07, 08 |
| **T5-05** PDF / DOCX / TXT / MD upload (no OCR) | `document/FileValidator.java`, `extraction/PdfTextExtractor.java`, `DocxTextExtractor.java`, `PlainTextExtractor.java`, `MarkdownExtractor.java`, `ExtractorRegistry.java` | UT `FileValidatorTest` (9), `ExtractorsTest` (10); IT `DocumentIntegrationTest` | E2E step 2–4; MAN-11…MAN-19 (invalid samples) |
| **T5-06** Extract text → knowledge chunks in DB | `extraction/TextNormalizer.java`, `DocumentChunker.java`, `document/DocumentProcessingService.java`, `knowledge/KnowledgeChunk.java`, table `knowledge_chunks` | UT `TextNormalizerTest` (6), `DocumentChunkerTest` (7); IT `DocumentIntegrationTest.uploadAndChunks` | SHOT 03 (chunk counts); MAN-20 (chunk preview) |
| **T5-07** NL/keyword queries → passages with citations | `knowledge/QueryAnalyzer.java`, `PassageRetriever.java`, `PassageRanker.java`, `KnowledgeChunkRepository.java` (FULLTEXT), `PassageCard.vue` | IT `SearchAndHistoryIntegrationTest`; UT `QueryAnalyzerTest` (8), `PassageRankerTest` (5) | E2E step 5 (Page 1 citation, DS310 section citation); SHOT 05 |
| **T5-08** Full-text mode: top passages + highlighted keywords | `knowledge/HighlightService.java`, `PassageRanker.java`, `HighlightText.vue`, `utils/highlight.js` | FT `highlight.spec.js` (5), `HighlightText.spec.js` (3); UT `HighlightServiceTest` (7); IT search tests | E2E check "6 highlighted words"; SHOT 05 |
| **T5-09** FAQ maintenance + prioritised during lookup | `faq/Faq.java`, `FaqMatcher.java`, `FaqService.java`, `FaqController.java`, `FaqAnswerCard.vue` | UT `FaqMatcherTest` (10); IT `FaqIntegrationTest` (6), search tests | E2E check "prioritised standard FAQ answer"; SHOT 04, 05 |
| **T5-10** Auto-log queries & results for review/analysis | `knowledge/QueryHistory.java`, `QueryResultPassage.java`, `SearchService.java`, `HistoryService.java`, `admin/AdminStatsService.java`, `AdminDashboard.vue` | IT `SearchAndHistoryIntegrationTest` (isolation, snapshots, pagination), `AdminManagementIntegrationTest.stats…` | E2E step 6 (history + detail), step 7 (top/unanswered queries); SHOT 06, 07 |
| **T5-11** Spring Boot + Vue + MySQL + PDFBox/POI | `backend/pom.xml`, `frontend/package.json`, versions in README §2 | all suites | build logs |
| **T5-12** Optional extensions (LLM, vector DB, ES, FTS) | Deliberately not implemented; readiness noted in `requirements-analysis.md` §5 | — | — |
| **T5-13** 10-day schedule guidance | Followed via `development-plan.md` (with honest deviation record) | — | `development-plan.md` |

## Official Course Guidelines requirements

| Requirement | Implementation / evidence | Status |
|-------------|--------------------------|--------|
| **G-01** Git repository with continuous multi-day history | Local repository initialised (`git init -b main`) on 18 Dec 2026; **15 logical commits** created on 18 Dec 2026, 7 more on 19 Dec 2026 and further test/slide commits on 21 Dec 2026, by author `Giftuju <giftujunwa16@gmail.com>` in feature order (repo/docs/samples → backend modules → tests → frontend → test docs → understanding package). Honest real timestamps (no backdating); the repository is pushed to **https://github.com/Giftuju/Topic-5** (24 commits through 19 Dec, in sync). | In progress — multi-day history growing honestly (18, 19, 21 Dec) |
| **G-02** README + SQL script + environment + sample accounts | `README.md`, `database/init.sql`, `database/init-test.sql`, `.env.example`, accounts table in README §6 | Done |
| **G-03** Report: requirements, ERD, workflow diagrams, test cases, AI log | `docs/01-requirements/`, `docs/02-design/database-design.md` (ERD), `workflows.md`, `docs/03-testing/`, `docs/06-report/ai-usage-log.md` | Done (final report compilation pending) |
| **G-04** Presentation slides and live demo | `slides/courseqa-defence-slides.html` (17 slides + `slides/README.md`), `docs/screenshots/`, demo script `docs/07-defence/11-progress-demo-script.md` | Slides and demo script done |
| **G-05 / G-07** Full code ownership, no black-box dumping | Incremental verified work; glossary + walkthrough guide (`docs/glossary/`, `docs/07-defence/` to follow) | Ongoing study required by student |
| **G-06** AI Usage Log 0.5–1 page with real issues | `docs/06-report/ai-usage-log.md` (lists 7 real issues observed and fixed during this session) | Done |
| **G-08** Day 2 design review artefacts | `database-design.md`, `workflows.md`, `ui-wireframes.md`, `development-plan.md` — **produced on 18 Dec 2026, not on the official Day 2** (honest status: see plan) | Done late |
| **G-09** Day 5 MVP demo + Git check | Working core workflow demonstrated 18 Dec 2026 via API smoke tests, 118 backend tests, 14-step browser E2E. Git history starts 18 Dec 2026 (real commits through 19 and 21 Dec) — the official on-time checkpoint cannot be claimed. | Functionality done; process milestone not on time |
| **G-10** Day 6 change request | Not yet announced (confirmed by student 18 Dec 2026). `docs/04-change-requests/` is ready. | Waiting |
| **G-11** Day 8 peer testing 3–5 issues with screenshots | Not yet performed. `docs/05-peer-testing/` template will be prepared. | Waiting |
| **G-12** Day 10 live defence | `docs/07-defence/` package to be produced; demo script, question bank planned. | Pending |
| **G-13** Live micro-modification | Practice exercises planned in `docs/07-defence/`. | Pending |
| **G-14 / G-15** Rubric and defence tiers | Self-assessment in `development-plan.md` §6. | Ongoing |

## Engineering decisions (D-01 … D-16)

| Decision | Where implemented / verified |
|----------|------------------------------|
| D-01 Java 27 + Boot 4.2.1 | `pom.xml`, `README.md` §2, environment report |
| D-02 JWT + BCrypt | `security/JwtService.java`, `config/SecurityConfig.java`, UT `JwtServiceTest`, IT `AuthSecurityIntegrationTest` |
| D-04 Eight tables | `database/init.sql`, `database-design.md` |
| D-05 Ownership rules | `DocumentService.requireManageAccess`, IT `DocumentIntegrationTest.studentsAndOtherInstructorsCannot…` |
| D-06 State machine | `DocumentProcessingState` flow in `DocumentProcessingService`, MAN-13…MAN-15 |
| D-07 Chunking | `DocumentChunker.java` (MAX 1200 / OVERLAP 200), UT `DocumentChunkerTest` |
| D-08 Retrieval & fallback | `QueryAnalyzer`, `PassageRetriever`, `PassageRanker`, IT `shortTermsUseWholeWordMatchingOnly` |
| D-09 / D-15 FAQ thresholds | `FaqMatcher.java`, UT `FaqMatcherTest` |
| D-10 FAQ scope | `FaqService.java`, IT `FaqIntegrationTest.instructorsMaintainOnlyFaqsOfTheirOwnCourses` |
| D-11 / D-12 History privacy & snapshots | `HistoryService.java`, `query_result_passages` FKs, IT history tests |
| D-13 Deletion guards | `CourseCategoryService.delete`, `CourseService.delete`, `UserService.delete`, `DocumentService.update`, IT admin/document/FAQ tests |
