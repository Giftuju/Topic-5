# Daily Work Log (Honest Record)

**Rule of this log:** every entry describes work that was actually performed on that date. Commit
timestamps are never backdated or manipulated. Days with no real change have no entry and no commit.

| Date | Summary | Commits |
|------|---------|---------|
| 2026-12-18 | Environment setup, database, full backend + frontend implementation, samples, tests, documentation, technical understanding package, first GitHub push | 15 logical commits + merge (`ce197e2`) |
| 2026-12-19 | Prepared Day 6 change-request template, Day 8 peer-testing kit and this daily log; same evening: four real code-quality fixes (A1–A4) with a new test → **113 backend tests** | `docs: add daily work log, change-request template and peer-testing kit` + `fix(search): …` + `refactor(security): …` + `refactor(backend): …` + `chore(config): …` + `docs: …` |
| 2026-12-21 | Morning: five missing edge-case integration tests → **118 backend tests**; 17-slide presentation deck and presenting guide; docs updated. Later: **instructor mid-term change requests CR-5A (Answer Feedback) and CR-5B (Course-Scoped Filtering) implemented end-to-end** — new `answer_feedback` table (9 tables / 16 FKs) + migration, backend endpoints, frontend screens, new tests → **124 backend tests**, 12 Vitest tests, **21 browser E2E checks**, 10 screenshots; CR records, requirements, design, test report, defence package and 19-slide deck updated | `test(backend): …` + `docs(slides): …` + `docs: …` + `feat(db): add answer_feedback table…` (`3f0c568`) + `feat(backend): CR-5A … and CR-5B …` (`4da83e1`) + `test(backend): add FeedbackIntegrationTest…` (`56d7398`) + `fix(backend): reject unknown course filter…` (`55c483c`) + `feat(frontend): CR-5A … CR-5B …` (`0005714`) + `test(frontend): extend browser E2E to 21 checks…` (`13a9533`) + docs commits |
| 2026-12-22 | **Official Mid-Term Change document read verbatim** after an independent review flagged a mismatch: completed the official **CR-5A instructor flow** (Low-Satisfaction Questions page/API with own-course restrictions; one-click Convert to FAQ → prefilled form → reviewed official FAQ with duplicate protection) and **corrected CR-5B to strict FAQ scoping** (general FAQs no longer recalled under a course filter; course dropdown grouped by document category). Tests → **134 backend**, **15 Vitest**, **28 Chrome E2E checks**, 14 screenshots; requirements, design, test plan, CR records, defence package and slides updated. Evening: created `AGENTS.md`; quality audit found and fixed 2 defects (stale `updatedAt` in update responses; mixed local/UTC seed timestamps) with regression assertions; live manual checks MAN-27…MAN-35; full regression re-run (134/15/28); screenshots refreshed. **Peer testing was NOT performed** — practical session moved to **Thu 24 Dec**; Wed 23 Dec = final development day; Fri 25 Dec = defence | `feat(backend): complete CR-5A instructor flow and strict CR-5B FAQ scoping` (`11816aa`) + `test(backend): cover low-satisfaction retrieval, FAQ conversion, duplicates and strict scoping` (`be7f35a`) + `feat(frontend): Low-Satisfaction Questions page with prefilled Convert-to-FAQ (CR-5A), strict CR-5B wording` (`bbe5571`) + `test(frontend): E2E covers CR-5A instructor conversion and strict CR-5B scoping (28 checks)` (`556295c`) + `fix(backend): return fresh updatedAt from update responses and seed UTC timestamps` (`40fa7e6`) + `test(frontend): refresh E2E screenshots after timestamp and timezone fixes` (`8be5640`) + docs commits (11 commits on 22 Dec) |
| 2026-12-23 | **Final development day:** final comprehensive verification on a freshly initialised database — backend **134 tests**, frontend **15 Vitest tests**, `npm run build` success, Chrome E2E **28/28**, 0 console errors, 14 screenshots refreshed; 9 tables / 16 foreign keys, UTC seed check; final report completed incl. the required concise **AI Usage Log (a)–(d)** section (§9.1) and corrected screenshot counts; defence package, slides, AGENTS.md, plan, traceability and test plan updated for the final status. **Evening:** final **23-slide PowerPoint deck** (`slides/courseqa-defence-slides.pptx`, 16:9, speaker notes, annotated result page, ERD-style DB diagram) added and slide references/docs updated. **Late evening: peer-testing session held with classmate Anthony Jay (`Anthony-Jay1`) — 3 issues filed on `Anthony-Jay1/Topic-6` (closed by partner), 3 issues received on `Giftuju/Topic-5` (#1–#3).** Both archives rebuilt; no peer-testing fabrication | `test(frontend): refresh screenshots from final E2E verification run` (`c26a34b`) + `docs: record final verification, AI usage summary and 23 Dec status` (`5ec6217`) + `docs(defence): final 23 Dec verification status for defence package and slides` (`790fb01`) + `docs(slides): add final 23-slide PowerPoint deck and update slide references` (`69d251c`) (4 commits on 23 Dec) |
| 2026-12-24 | **Peer-testing follow-up (early hours):** verified the 3 received issues — #1 wrong password not reproducible (401 + clear UI alert), #2 short abbreviations not reproducible with official CS301 materials (SQL/2NF recalled; PK/FK absent from material), #3 punctuation-only FAQ question confirmed and fixed with a `@Pattern` letter/digit rule + regression assertions; regression `mvn test` 134 / `npm test` 15 / fresh-DB E2E 28/28 pass; peer-testing plan §4–6, final report §8, test plan, development plan, traceability, environment report, AGENTS, defence package, glossaries, slides README and PowerPoint slide 20 updated; GitHub issues commented and closed; archives rebuilt. **Later on 24 Dec:** editable draw.io ERD added (`docs/02-design/CourseQ-ERD.drawio` + PNG preview) and final counts + submission package updated | `fix(faq): reject questions without letters or digits (closes #3)` (`bfeb82e`) + `docs: record genuine peer-testing session and issue outcomes` + `docs(design): add editable draw.io ERD and update final counts` (3 commits on 24 Dec) |

---

## 2026-12-18 — first day of actual work

**Starting point (confirmed honestly):** only the two instructor `.docx` documents existed; official
Day 2 / Day 5 checkpoints had not been produced before this date.

**Work done**

1. **Environment** — verified Oracle JDK 27; checked Spring Initializr (Boot 4.2 supports Java 27, no
   Java 21 install needed); installed Maven 3.10.3 (SHA-512 verified) and MySQL 8.4.13 LTS (Homebrew,
   via VPN proxy); started MySQL; fixed `~/.zshrc` `PATH` typo; added MySQL to `~/.zprofile`.
2. **Database** — wrote `database/init.sql` (8 tables, 14 foreign keys, CHECK/UNIQUE constraints,
   FULLTEXT index, seed accounts/categories/courses/FAQs, least-privilege `course_app` user) and
   `database/init-test.sql`; applied both to MySQL.
3. **Backend** (Spring Boot 4.2.1 / Java 27, 90 main files) — JWT + BCrypt auth; RBAC + ownership
   rules; users, categories, courses; upload validation (extension, magic bytes, ZIP entries, UTF-8,
   20 MB); UUID storage with path-traversal guard; PDFBox / POI / TXT / Markdown extractors;
   normaliser; sentence-aware chunker (1200 / 200 overlap); async processing state machine; MySQL
   FULLTEXT + LIKE fallback retrieval; weighted re-ranking (0.45 / 0.30 / 0.15 / 0.10); offset
   highlighting; FAQ matcher (4 strict rules); history with snapshots and privacy checks; admin
   statistics.
4. **Frontend** (Vue 3 + Element Plus, 26 files) — login, student search/history/courses, instructor
   dashboard/documents/FAQs, admin dashboard/users/categories/courses/repository/FAQs, profile.
5. **Samples** — 4 valid course documents, 8 invalid edge-case files, reproducible generator.
6. **Tests executed** — 112 backend JUnit tests (72 unit + 40 integration on `course_qa_test`),
   12 Vitest frontend tests, 14 browser E2E checks (real Chrome, 8 screenshots), 26 manual API
   checks; `mvn package` builds the JAR.
7. **Documentation** — README, requirements analysis, traceability matrix, architecture, database
   design + ERD, workflows, wireframes, API spec, test report, honest AI usage log, glossary and the
   15-file technical understanding package in `docs/07-defence/`.
8. **Git** — identity `Giftuju <giftujunwa16@gmail.com>` configured; 15 logical commits created at
   10:56 in feature order (repo/docs/samples → backend modules → tests → frontend → docs → package);
   pushed to https://github.com/Giftuju/Topic-5 (remote merge commit → 17 commits total).
9. **Presentation** — progress demonstration given to the instructor using the real running system.

**Honest gaps on 18 Dec:** Day 2 design and Day 5 MVP artefacts existed only from this day onward
(not on their official days); Day 6 change request not announced; Day 8 peer testing not yet done;
slides and final report not yet compiled; optional LLM synthesis not implemented.

---

## 2026-12-19 — second day of actual work

**Work done**

1. Prepared **`docs/04-change-requests/00-change-request-template.md`** so the Day 6 requirement
   change, when announced, is analysed and implemented systematically across database, backend,
   frontend, tests and documentation with regression checks.
2. Prepared the **Day 8 peer-testing kit**:
   `docs/05-peer-testing/00-peer-testing-plan.md` (scenario sheet + issue-quality bar + tracker) and
   `docs/05-peer-testing/01-issue-report-template.md` (reproducible Git Issue template).
3. Created this **daily work log** and linked the new documents from `README.md`.
4. Committed with message `docs: add daily work log, change-request template and peer-testing kit`.
5. **Evening — four small code-quality fixes (A1–A4), each verified and committed separately:**
   - `fix(search)`: `HighlightService.analyzeMatch` now returns matched terms in query-term order
     (unmodifiable `LinkedHashSet`) instead of an unordered `Set.copyOf`; new test
     `matchedTermsFollowQueryTermOrder` → backend suite **113 tests, 0 failures**; live check
     returned `matchedTerms: ["database", "normalization"]`.
   - `refactor(security)`: removed the manual `DaoAuthenticationProvider` bean from `SecurityConfig`;
     Spring Boot auto-configures it from `CustomUserDetailsService` + `PasswordEncoder`. The startup
     warning is gone (0 occurrences in the log) and all security/login tests pass.
   - `refactor(backend)`: `UserService.delete` now uses `CourseRepository.countByInstructorId(id)`
     instead of streaming all courses; removed unused `existsByInstructorId`,
     `UserRepository.existsByUsername`, `FaqRepository.existsByDocumentId`.
   - `chore(config)`: search limits are overridable via `SEARCH_MAX_RESULTS` / `SEARCH_MAX_CANDIDATES`
     (verified live with `SEARCH_MAX_RESULTS=3` → 3 passages returned); README and `.env.example`
     updated.
   - Documentation (this log, README, test report, package docs) updated to 113 backend tests.

**Note:** the earlier preparation made no application-code change; the evening fixes (A1–A4) came
from a real review of the existing code (`Set.copyOf` ordering, startup warning, hard-coded search
limits, unused repository helpers) and were verified by tests and a live run. No empty or backdated
commits were created.

**Next planned real work (in order):** instructor's Day 6 change request (implement + test + commit
per layer), final project report compilation, personal defence rehearsal (mock questions / live
micro-modifications, committed as study notes on the day they are done), Day 8 peer testing and
Day 9 bug fixes.

---

## 2026-12-21 — third day of actual work

No project work or commit was recorded on 20 December (honest gap — nothing was done that day).

**Work done in the morning (tests, presentation, documentation — no application code changed)**

1. **Five missing edge-case integration tests added** (real behaviours that existed in code but had
   no explicit test):
   - `AuthSecurityIntegrationTest.changePasswordRejectsReusingTheSamePassword` → 400 `SAME_PASSWORD`;
   - `DocumentIntegrationTest.unsupportedStatusFilterIsRejectedWithBadRequest` → `GET /api/documents?status=ARCHIVED` → 400 `INVALID_PARAMETER`;
   - `SearchAndHistoryIntegrationTest.historyPageSizeIsClampedToFifty` → `size=500` returns page size 50;
   - `FaqIntegrationTest.deletingTheLinkedDocumentKeepsTheFaqWithNullDocument` → `ON DELETE SET NULL` keeps the FAQ without a document link;
   - `AdminManagementIntegrationTest.courseCatalogueCanBeFilteredByCategoryAndInstructor` → `categoryId`, `instructorId` filters, `/api/courses/mine`, 403 for students.
   Full suite re-run: **118 tests, 0 failures** (73 unit + 45 integration).
2. **Presentation slides created** — `slides/courseqa-defence-slides.html` (17 self-contained slides:
   problem/solution, roles, scope, stack, architecture, database, pipeline, scoring formula, FAQ
   rules, history, security, screenshot, test evidence, real problems, honest status, roadmap, Q&A)
   plus `slides/README.md` (how to present, export PDF, timing guide). Added to README index.
3. Documentation updated to the new verified state: test counts (113 → 118), test report rows and
   execution log, Git status lines (GitHub remote pushed and in sync, 24 commits through 19 Dec),
   AI usage log, requirements/traceability, glossary and the 07-defence package.

**Work done later on 21 December — mid-term change requests CR-5A and CR-5B**

The student's final-deadline brief (for Wednesday 23 December) relayed the instructor's two mid-term
change requests: **CR-5A — Answer Feedback** and **CR-5B — Course-Scoped Filtering**. Their exact
wording was not available verbatim in this working session, so the interpretation was written down
openly in `docs/04-change-requests/` and in the final report (see "Honest notes" below). Work done:

1. **Database (CR-5A)** — added table `answer_feedback` (one optional rating per `query_history`
   row: `UNIQUE query_history_id`, `helpful TINYINT(1)`, `comment VARCHAR(500)`, timestamps; two new
   `ON DELETE CASCADE` foreign keys → **9 tables, 16 foreign keys**). Updated `database/init.sql`
   (header and DDL), `database/init-test.sql`, `reset-test-data.sql`; created
   `database/migrations/CR-5A_answer_feedback.sql` and applied it to the already-populated
   development database (4 documents kept, `fk_count` = 16). Rebuilt `course_qa_test`.
2. **Backend (CR-5A)** — new `AnswerFeedback` entity, `AnswerFeedbackRepository`, `FeedbackDtos`
   (`FeedbackRequest` with `helpful` required and `comment` ≤ 500 chars, `FeedbackResponse`);
   `HistoryDtos` adds `feedbackHelpful` (summary) and `feedback` (detail); `HistoryService.submitFeedback`
   upserts the caller's rating on their own entry (404 unknown / 403 not owner / 400 validation);
   `HistoryController` adds `PUT /api/history/{id}/feedback`; `AdminDtos`/`AdminStatsService` add
   `helpfulFeedbackCount`, `notHelpfulFeedbackCount` and anonymous `recentFeedback` (latest 5).
3. **Backend (CR-5B)** — `QueryHistoryRepository.findByUserIdAndCourseIdOrderByCreatedAtDesc`;
   `HistoryService.listMine(page, size, courseId)` validates the course
   (`400 INVALID_COURSE_FILTER`) and filters only the caller's entries; `HistoryController` accepts
   `courseId`; `FaqService.listActive` validates `courseId` with the same error and keeps general
   (course-less) FAQs visible. *(Superseded on 22 Dec: reading the official document verbatim showed that
   only the selected course's FAQs may be recalled — corrected to strict scoping, see the 22 Dec entry.)*
4. **Backend tests** — new `FeedbackIntegrationTest` (4 tests: submit/update same row + list flag +
   detail object; ownership 403, unknown 404, validation 400; cascade delete with history; admin
   counts + recent comments + privacy); `SearchAndHistoryIntegrationTest.courseScopedHistoryFilteringReturnsOnlyMatchingEntries`;
   `FaqIntegrationTest.activeFaqsCanBeScopedToACourse`. Full suite run twice:
   **124 tests, 0 failures** (73 unit + 51 integration, 16 classes).
5. **Frontend** — `historyApi.submitFeedback`; "Was this answer helpful?" card (Helpful / Not
   helpful + optional comment + change feedback) in `StudentSearchView`; Feedback column, drawer
   feedback block and "Filter by course" select in `HistoryView`; new student page
   `FaqBrowseView.vue` (`/faqs`, menu item "Course FAQs", course filter + keyword filter);
   Admin dashboard "Answer feedback" stat card and "Recent answer feedback" table. `npm test`
   12/12; `npm run build` OK.
6. **Browser E2E** — extended from 14 to **21 checks** (feedback helpful + not helpful, history
   tags and drawer feedback, history course filter, Course FAQs page and course scoping, admin
   feedback card + table). Run on a freshly initialised 9-table database after restarting the
   backend: **21/21 passed**, no console errors; screenshots refreshed and two added
   (`09-student-course-faqs.png`, `10-admin-feedback.png`) → 10 screenshots. Verified the stored
   rows directly in MySQL (2 feedback rows, 3 history rows).
7. **Documentation** — new `docs/04-change-requests/CR-5A-answer-feedback.md` and
   `CR-5B-course-scoped-filtering.md`; requirements FR-8 and traceability rows; database design
   (ERD, 9th table, 16 FKs, migration section); API specification; workflows; wireframes;
   architecture; test plan and results; README; AI usage log; `docs/07-defence/*`; glossary;
   slides extended to 19 slides.

**Honest notes on 21 Dec:** (a) the instructor's change-request wording was not seen verbatim —
only the titles "Answer Feedback" and "Course-Scoped Filtering"; the interpretation used is
documented in both CR records and should be confirmed with the instructor; (b) peer testing (Day 8)
was **not** performed on 21 Dec — it needs the student and a classmate to hold the session and file
3–5 real GitHub Issues with screenshots (planned for 22 Dec, fixes 23 Dec); (c) the new commits
are made with real timestamps; all 21 Dec commits (up to `8dc5bd7`, 35 commits in total) were
pushed to GitHub after the work and `git status -sb` confirmed `main` in sync with `origin/main`.

**Next planned real work:** 22 Dec — genuine peer testing session (student + classmate), receive
and file issues; 23 Dec — fix received issues with regression tests, final full regression
(backend, frontend, E2E), final report material, rebuild the technical package ZIP, push, and
produce the final completion report.

---

## 2026-12-22 — fourth day of actual work

**Trigger.** An independent review of the source-code study archive reported a mismatch between the
implementation and the instructor's official Mid-Term Change document: CR-5A was incomplete and the
CR-5B FAQ scope needed checking. The document was located (`~/Downloads/Mid-Term Change.docx`,
《软件项目实训》中途需求变更, Topic 5 row) and read **verbatim** before any code changed. It states:

* **CR-5A:** students rate each Q&A result; **instructors can view a list of "Low-Satisfaction
  Questions" in the backend and convert any of them into an official FAQ entry with one click**;
  acceptance: feedback field tied to the Q&A record table, backend statistics filtering, one-click
  convert-to-FAQ prefilled form saved to the database.
* **CR-5B:** students restrict search/Q&A to a specific course (or document category); **only that
  course's document passages and FAQs are recalled** (仅在该课程对应文档片段与 FAQ 中召回); acceptance:
  `course_id` condition in the retrieval SQL or vector filter, and prevent cross-course leakage.

**Work done (real corrections)**

1. **CR-5A — instructor functionality added (the missing official part):**
   - Backend: `knowledge/LowSatisfactionDtos.java`, `LowSatisfactionService.java`,
     `LowSatisfactionController.java` → `GET /api/instructor/low-satisfaction?courseId=`
     (`@PreAuthorize` INSTRUCTOR/ADMIN). `LowSatisfactionService` loads all feedback with its
     history entry and course (`AnswerFeedbackRepository.findAllWithHistoryAndCourse`), enforces
     ownership (instructor: only entries recorded with one of their own courses; another course →
     403; unknown course → 400 `INVALID_COURSE_FILTER`; "All courses" questions are admin-only;
     student → 403), groups by (course, normalised query), keeps groups with ≥ 1 Not-helpful
     rating and returns statistics (notHelpfulCount, helpfulCount, totals, lastFeedbackAt,
     latestComment), suggested keywords and FAQ conversion status (`faqExists`, `faqId`,
     `faqQuestion`, `faqActive`) — no student identity.
   - Duplicate handling: new `faq/FaqQuestionNormalizer` (NFKC, lower-case, punctuation/whitespace
     collapsed) and `FaqService.requireUniqueQuestion` in `create` and `update`: same normalised
     question in the same scope (course, or general for admins) → 409 `CONFLICT` naming the
     existing FAQ; another course allowed; self-edit allowed.
   - Frontend: new `views/instructor/LowSatisfactionView.vue` (`/low-satisfaction`, route roles
     INSTRUCTOR/ADMIN, menu item "Low Satisfaction" for both), stat cards, course filter, table and
     the **Convert to FAQ** dialog prefilled via new `utils/faqPrefill.js` (question, keywords,
     course, priority 10, active; official answer left empty and required; 409 shown inline);
     after saving the row shows `FAQ #id` + "Open FAQ Management". `lowSatisfactionApi.list` added.
   - Tests: new `LowSatisfactionIntegrationTest` (5 tests: statistics/scope/privacy; access rules;
     convert → faqExists + recalled in search for that course only; duplicate creates; duplicate
     updates/moves); new `FaqQuestionNormalizerTest` (4 unit tests); new `faqPrefill.spec.js`
     (3 Vitest tests). Two wrong expectations in the first draft of the new integration test were
     corrected after inspecting real API output (the picked question was already seeded FAQ 1;
     "explain" is a stopword; the move-duplicate test needed the same question).
2. **CR-5B — strict FAQ scoping correction:** `FaqMatcher.match(analysis, courseId)` now skips
   general (course-less) FAQs as well as other courses' FAQs when `courseId != null`;
   `FaqService.listActive(courseId, …)` returns only that course's active FAQs; general FAQs are
   returned only when no course filter is used. Updated `FaqMatcherTest`,
   `FaqIntegrationTest.activeFaqsCanBeScopedToACourse` (CS301 → FAQs 1, 2 only; unfiltered → all 5)
   and added `SearchAndHistoryIntegrationTest.courseFilterDoesNotRecallGeneralFaqs`. Wording review
   of "a specific course or document category": the Chinese official text and the acceptance point
   specify the course (`course_id` condition); the Ask / Search course dropdown now groups courses
   by their document category and explains the strict filter. Decision documented in the CR-5B
   record §2.
3. **Browser E2E extended from 21 to 28 checks:** new checks for the instructor Low-Satisfaction
   row, prefilled Convert-to-FAQ dialog, required answer validation, saved + marked question,
   ownership isolation (instructor1 does not see instructor2's question), converted FAQ recalled in
   student course-scoped search, admin Low-Satisfaction page; strict Course FAQs expectation
   (CS301 → 2 only). Run twice on freshly initialised databases (first attempt hit a test selector
   issue because Element Plus puts `data-testid` on the inner input, and screenshots 11/12 needed a
   settle wait): **28/28 passed**, no console errors; 4 new screenshots (11–14) → 14 screenshots.
4. **Regression:** backend `mvn test` → **134 tests, 0 failures** (77 unit + 57 integration,
   18 classes; all 124 earlier tests still pass); frontend `npm test` → **15 tests, 0 failures**;
   `npm run build` OK; `init.sql` / `init-test.sql` executed from scratch (9 tables, 16 FKs — no
   schema change was needed for the correction). Database inspected after E2E: FAQ #100 created
   (`course_id = 4`, "What is the capital of France?", priority 10, active 1); follow-up search
   recorded `faq_match_count = 1`.
5. **Documentation:** CR-5A and CR-5B records rewritten with the **verbatim official text**, wording
   review and per-clause verification tables (§8); requirements FR-8 (CR-5A-01…09, CR-5B-01…05);
   traceability matrix; API specification (low-satisfaction endpoint, strict FAQ scope, 409
   duplicate rule); workflows, database design, architecture, wireframes; test plan and results;
   final project report; README; AI usage log; defence package (01, 02, 04, 07, 08, 09, 10, 11, 12,
   13, 14, README, glossaries) and slides updated.
6. **Git:** commits `11816aa` (backend), `be7f35a` (backend tests), `bbe5571` (frontend),
   `556295c` (E2E + screenshots) and the documentation commits — see the table above; pushed to
   GitHub and confirmed in sync.

**Honest notes on 22 Dec:** (a) the 21 Dec implementation was based on the change-request titles
only; this day's work corrects it against the official document — the earlier "general FAQs stay
visible" rule was wrong for CR-5B and the CR-5A instructor flow was missing; (b) **genuine peer
testing has still not happened on 22 Dec** — it requires the student and a classmate to hold the
session and file 3–5 real GitHub Issues with screenshots; in the evening the student **moved the
practical session to Thursday 24 December 2026** (Wednesday 23 Dec is now the final development
day, Friday 25 Dec the defence — this conflicts with the earlier personal completion deadline of
Wednesday evening and is flagged in `development-plan.md` §3a); nothing about peer testing is
claimed until it is done; (c) no separate manual curl list was recorded **in the early hours** for
the new endpoints beyond the automated integration tests, the E2E run and the SQL inspection —
this was remedied in the evening with live checks MAN-32 (Low-Satisfaction/Convert) and
MAN-30/31/33 (strict scoping, validation, ownership).

**Next planned real work:** Wed 23 Dec (**final development day**) — remaining mandatory checks and
verification not dependent on the peer session, final report and supporting documents (peer
sections kept honestly pending), slides and live-demo preparation, archives rebuilt, final planned
commits and push, final completion report. Thu 24 Dec — genuine peer-testing session with the
classmate, real GitHub Issues, fixes with regression tests if needed, peer-testing report from
actual evidence, defence rehearsal. Fri 25 Dec — individual defence. No peer testing was performed
or simulated on 22 Dec.

### 22 Dec 2026 — evening: quality audit, bug fixes and schedule revision

**Trigger.** The student asked for a full review of the project status against the working rules,
instructor Guidelines, Topic 5 requirements, the official Mid-Term Change document, the plan and
the Git history before making any further changes, and for today's real work to be verified,
fixed, documented, committed and pushed. No `AGENTS.md` existed in the repository, so one was
created to hold the rules, verified status, schedule, commands and limitations.

**Audit findings (both confirmed with live HTTP requests against the running backend and MySQL):**

1. **Stale `updatedAt` in update responses.** `PUT /api/history/{id}/feedback`, `PUT /api/faqs/{id}`,
   document, user, course and category updates returned the DTO mapped *before* Hibernate flushed
   the change, so the response carried the old `updatedAt` while the database row already had the
   new one (observed: feedback response `updatedAt` 12:06:03 vs DB 12:06:05; FAQ response old vs
   DB new). **Fix:** `saveAndFlush()` instead of `save()` in `HistoryService.submitFeedback`,
   `FaqService.update`, `DocumentService.update`, `UserService.update`, `CourseService.update`,
   `CourseCategoryService.update` — flush runs the `@PreUpdate` callback before the response is
   mapped. **Proof:** second PUT 1.1 s later returns `updatedAt` later than the first, `createdAt`
   unchanged (MAN-29; MAN-28).
2. **Mixed time zones in SQL-seeded timestamps.** Rows inserted by `database/init.sql` and
   `reset-test-data.sql` used `DEFAULT CURRENT_TIMESTAMP` in the MySQL session time zone (local
   +08) while Hibernate writes UTC (`hibernate.jdbc.time_zone=UTC`), so a seeded FAQ showed
   `created_at` 8 hours ahead of `updated_at` written by the application. **Fix:** `SET time_zone =
   '+00:00';` at the top of both SQL scripts so seeded timestamps are UTC like every other row.
   **Proof:** seeded FAQ 1 `createdAt=2026-12-22T12:08:15Z`, ≈ 21 s before UTC now (MAN-27).

**Regression assertions added to existing tests (count unchanged at 134):** `FeedbackIntegrationTest`
(updatedAt after re-rate > first, createdAt same), `FaqIntegrationTest` (PUT updatedAt > before,
createdAt same; seeded FAQ createdAt not in the future), `DocumentIntegrationTest` (update
response updatedAt after before), `AdminManagementIntegrationTest` (category/course/user update
updatedAt newer). Backend `mvn test` → **134 tests, 0 failures, 0 errors, 0 skipped, BUILD
SUCCESS**; no warnings in the startup log.

**Live functional checks after rebuilding the backend on a fresh database (all PASS):** MAN-27 UTC
seed; MAN-28 feedback update timestamps; MAN-29 FAQ update timestamp; MAN-30 strict FAQ scoping
(`?courseId=1` → FAQs 1,2; `?courseId=3` → FAQ 4; unfiltered → 1–5; general FAQ 5 not recalled
under a course filter); MAN-31 unknown course → 400 `INVALID_COURSE_FILTER` on faqs, history,
low-satisfaction; MAN-32 Low-Satisfaction access matrix (instructor2 sees 1 CS305 item, instructor1
0, cross-course 403, student 403, admin sees 2 incl. the All-courses item) and Convert to FAQ
(POST 201 → FAQ #100; duplicate `"  what is the CAPITAL of france "` → 409 naming FAQ #100;
recalled only with `courseId=3`); MAN-33 feedback ownership/validation (403, 400 field errors);
MAN-34 upload CS301 PDF → READY 7 chunks 6451 chars; "deadlock" with `courseId=1` →
`PASSAGES_ONLY` 2 CS301 passages, unfiltered → `FAQ_AND_PASSAGES` incl. FAQ 4; MAN-35 full
regression.

**Frontend and end-to-end:** `npm test` → **15 tests, 0 failures**; `npm run build` OK; fresh-DB
Chrome E2E → **28/28 checks passed** with 0 console errors; screenshots 03, 04, 06, 07, 08, 10, 11,
13, 14 refreshed to show the corrected timestamps (commit `8be5640`). Database: **9 tables, 16
foreign keys**; seeded rows now UTC (verified in `course_qa_test` too).

**Git:** `40fa7e6` — `fix(backend): return fresh updatedAt from update responses and seed UTC
timestamps`; `8be5640` — `test(frontend): refresh E2E screenshots after timestamp and timezone
fixes`; plus the documentation commits (daily log, AGENTS.md, plan, traceability, database design,
test plan, peer-testing plan, AI log, final report, environment report, defence package, slides).
Total after today: **47 commits**, 11 of them on 22 Dec; pushed and confirmed in sync.

**Schedule revision (student decision, evening 22 Dec):** the practical peer-testing session is
moved to **Thursday 24 December 2026**; **Wednesday 23 December** is the **final development day**;
**Friday 25 December** is the **individual defence**. Official milestones keep their day-number
labels (Day 8 peer testing, Day 9 fixes, Day 10 defence). The conflict with the student's earlier
personal completion deadline of Wednesday 23 Dec evening is recorded in `development-plan.md` §3a
and the final report. **No peer testing was performed, simulated or fabricated on 22 Dec.**

---

## 2026-12-23 — fifth day of actual work (final development day)

**Trigger.** The student asked to finish the final edits for the project. Today is the **final
development day** in the revised personal schedule; the practical peer-testing session is still
planned for Thursday 24 December and was **not** performed today.

**What was done (real work)**

1. **State and deliverables review.** Working tree clean at `7e3bad1` (47 commits, in sync).
   Re-read the Course Guidelines deliverables and checked the final report against them. Two
   documentation gaps were found and fixed: the final report had only two bullets about AI usage
   instead of the mandatory concise **AI Usage Log (a)–(d)** section (0.5–1 page), and two
   screenshot counts still said "10 files" instead of 14.
2. **Final verification pass on a freshly initialised database** (`mysql -u root < database/init.sql`,
   old backend stopped, backend restarted with no WARN/ERROR lines; Vite dev server already
   running):
   - Database: **9 tables, 16 foreign keys**; seeded FAQ 1 `created_at` = 06:49:30.778 UTC matched
     `UTC_TIMESTAMP()` = 06:49:30 UTC (UTC seed proof repeated on the final database).
   - Backend: `cd backend && mvn test` → **Tests run: 134, Failures: 0, Errors: 0, Skipped: 0,
     BUILD SUCCESS** (25.2 s; 77 unit + 57 integration, 18 classes).
   - Frontend: `npm test` → **Test Files 4 passed (4) · Tests 15 passed (15)**; `npm run build`
     → success.
   - Browser E2E: `cd frontend && npm run test:e2e` on the fresh database → **28/28 checks
     passed**, **0 console errors**; 14 screenshots recaptured with the real 23 Dec timestamps
     (11 files changed; commit `c26a34b`).
   - Database after E2E: 4 READY documents, 18 chunks, 6 FAQs (5 seeded + converted FAQ #100,
     course 4), 4 history entries, 2 feedback rows.
   - No new code defects were found; no code was changed today.
3. **Documentation finalisation:**
   - `docs/06-report/final-project-report.md`: finalised for 23 Dec; added **§9.1 AI Usage Log
     (a)–(d)** as required by the Guidelines; fixed both screenshot counts; added the final
     verification results; updated the commits table (**50 commits**, 3 on 23 Dec); peer-testing
     status remains honestly PENDING for Thu 24 Dec; updated conclusion and Appendix C.
   - `docs/06-report/ai-usage-log.md`: added the 23 Dec update.
   - `docs/03-testing/test-plan-and-results.md`: added the 23 Dec final verification runs for
     backend, frontend, E2E and regression.
   - `docs/00-project-management/development-plan.md`: marked the final development day done,
     updated commit counts (50) and self-assessment date.
   - `docs/00-project-management/environment-report.md`,
     `docs/01-requirements/requirement-traceability-matrix.md`,
     `docs/02-design/database-design.md`, `README.md`, `AGENTS.md`: final status, 50 commits,
     test-run date, AI log status.
   - `docs/07-defence/` (README, 01, 02, 03, 04, 11, 12, 14), both glossaries and `slides/`:
     final verification status, 50 commits, peer-testing still pending, updated next-steps slide.
4. **Archives and sync:** both archives rebuilt at the final commit (`~/Desktop/CourseQ_Source_Code_Study.zip`
   sanitized with redaction scan; `../course-qa-technical-package.zip`); pushed to GitHub and
   confirmed in sync (`main` = `origin/main`).

**Commits on 23 December (3 at this point; 4 including the evening PowerPoint commit below):**
`c26a34b` `test(frontend): refresh screenshots from final E2E verification run`; `docs: record
final verification, AI usage summary and 23 Dec status`; `docs(defence): final 23 Dec
verification status for defence package and slides` — **50 commits in total at this point**
(17 + 7 + 12 + 11 + 3); **51** after the evening PowerPoint commit below.

**Later in the evening — final PowerPoint deck (4th commit of 23 December):**

The student asked for a defence-grade **PowerPoint** version of the slides that explains the whole
work from problem to verification, without the earlier AI-honesty/status/peer-testing slides. The
deck was rebuilt as **23 widescreen slides** (`slides/courseqa-defence-slides.pptx`, 2.3 MB):
custom dark gradient cover and chapter dividers (via generated background images), browser-framed
real screenshots from `docs/screenshots/`, an annotated "inside a result" slide with numbered
pins, an ERD-style database diagram (9 tables, fields, FK arrows), technology stack, worked
example, CR-5A/CR-5B, security, verification, design decisions and a code map; **speaker notes on
all 23 slides**. The deck was exported through Microsoft PowerPoint and all 23 rendered pages were
inspected for overflow/overlap (no clipping; footer numbering 02–22 / 23). No application code or
tests changed (`mvn test` / E2E not re-run for slide work). `slides/README.md` was rewritten for
the PowerPoint version; references and counts were updated across `README.md`, `AGENTS.md`, the
final report, traceability, plan, environment report, test plan/defence package and glossaries
(229 → **230** tracked files; 50 → **51** commits; 4 on 23 Dec); both archives rebuilt at the final
commit. **Commit:** `docs(slides): add final 23-slide PowerPoint deck and update slide references`
— **51 commits total** (17 + 7 + 12 + 11 + 4). The earlier 19-slide HTML deck remains in `slides/`
as an interactive preview only. Peer testing is still **PENDING** for Thu 24 Dec.

**Honest notes on 23 Dec:** (a) at the time of the afternoon/evening work described above peer
testing had not yet happened; it was held later the same evening (23 Dec) — see the 24 Dec entry
below for the genuine evidence; nothing was simulated or fabricated; (b) no new code defects were
found during the afternoon final verification and
no code was modified; (c) MAN-01…MAN-35 were not re-run by curl today — the final day re-ran the
automated suites and the real-browser E2E on a fresh database; (d) no commit was backdated, empty
or meaningless; (e) the final review found only documentation inconsistencies (AI usage section
missing, stale screenshot counts), both fixed.

**Next planned real work (written before the late-evening session):** Thu 24 Dec — genuine
peer-testing session with the classmate, real GitHub Issues, fixes and peer-testing report from
actual evidence, defence rehearsal; Fri 25 Dec — individual defence. *(Later update: the session
took place on the evening of 23 Dec 2026 and the follow-up is recorded in the 24 Dec entry below.)*

---

## 2026-12-24 — peer-testing follow-up: issue triage, one real fix and evidence (early hours)

**Context.** The peer-testing session (official Day 8) was held on the **evening of Wednesday
23 December 2026** with classmate **Anthony Jay (GitHub `Anthony-Jay1`)**, ahead of the rescheduled
Thursday 24 December slot. The student filed **3 issues** on `Anthony-Jay1/Topic-6` (20:20–20:21
CST; all closed by the partner at 23:08 CST); the partner filed **3 issues** on `Giftuju/Topic-5`
(#1–#3, 23:49–23:51 CST). This entry records the follow-up verification and fix completed just
after midnight.

**Triage and verification of the received issues**

1. **#1 [Authentication] Incorrect password is not handled properly → not reproducible.**
   Live API: `POST /api/auth/login` with `student1 / WrongPassword123` → HTTP 401 `UNAUTHORIZED`,
   message "Invalid username or password". Real Chrome: stays on `/login`, shows the alert
   "Invalid username or password", no token is issued. This matches the expected result (deny
   access, stay on login page, clear generic message). Commented with evidence and closed as
   works-as-expected.
2. **#2 [Ask / Search] Short technical abbreviations fail to retrieve relevant course materials
   → not reproducible with real course materials.** The database at test time contained an
   unrelated PDF (the ChatGPT peer-testing prompt as course text, uploaded with an "Advanced
   Database Systems…" title) and the SE302 file; none contained SQL, PK, FK or 2NF. After uploading
   the official `samples/valid/CS301_Lecture_Notes_Database_Systems.pdf` and searching with
   `courseId: 1`: `SQL` → `PASSAGES_ONLY`, 1 passage (score 90.0); `2NF` → `FAQ_AND_PASSAGES`,
   1 FAQ + 3 passages; `Primary key` → FAQ + 5 passages; `Foreign key` → FAQ + 5 passages;
   `Second normal form` → 2 passages; `PK` and `FK` → `NO_RESULTS` because those abbreviations occur
   0 times in the material (it spells out primary key / foreign key; 2-character terms use the
   LIKE whole-word fallback). Abbreviation synonym expansion beyond FAQ keywords is a known future
   enhancement, not a defect. Commented with evidence and closed.
3. **#3 [FAQ Management] FAQ questions containing only punctuation can be saved → confirmed and
   fixed.** The database held the tester's FAQ #101 with question `????!!!!!` (CS301). Root cause:
   `@NotBlank` accepted non-blank punctuation-only strings. **Fix `bfeb82e`:** added
   `@Pattern(regexp = "(?s).*[\\p{L}\\p{N}].*", message = "Question must contain at least one letter or digit")`
   on `FaqRequest.question` (applies to create and update); regression assertions added inside
   `FaqIntegrationTest.faqValidationRejectsMissingQuestionOrAnswer` (create + update) — backend
   test count stays **134** (77 unit + 57 integration). Verified live: API → HTTP 400
   `VALIDATION_FAILED` with `fieldErrors.question = "Question must contain at least one letter or
   digit"`; real Chrome dialog displays that message and stays open; valid `What is 2NF?` accepted
   (201) and removed after the check. Commented with evidence and closed.

**Regression after the fix (24 Dec 2026, early hours):** `cd backend && mvn test` → **Tests run:
134, Failures: 0, Errors: 0, Skipped: 0, BUILD SUCCESS**; `cd frontend && npm test` → **15 passed
(4 files)**; `npm run build` success; Chrome E2E on a freshly initialised database (backend
restarted with the fix) → **28/28 checks passed**, 0 console errors. Screenshot files overwritten
by that run were restored to the committed 23 Dec images, so no binary churn was committed. The
development database was then reset to a clean seeded state (9 tables, 16 foreign keys, 5 FAQs,
0 documents).

**Evidence and documentation:** `docs/05-peer-testing/00-peer-testing-plan.md` §4–§6 filled with
the real links, titles, timestamps and outcomes; final report §8 rewritten from PENDING to the real
evidence (3 filed, 3 received, 1 fixed, 2 not reproducible) and commit table updated; test plan
defect 8 added; development plan, traceability, environment report, `AGENTS.md`, defence package
(README, 01, 02, 03, 04, 09, 10 problem 21, 11, 12, 14), both glossaries, `slides/README.md` and
PowerPoint slide 20 count updated to **53 commits across 18–24 Dec** at that point (later 54 after the ERD commit below).

**Honest notes:** none of the six GitHub issues had an attached screenshot in the issue body
(the three received issues also left the Actual Result placeholder unfilled — the owner verified
them); two of the three received issues were not defects; the session was held on 23 Dec evening
rather than the rescheduled 24 Dec, and the fix/docs landed just after midnight (24 Dec 00:00+ CST).
Nothing was fabricated or backdated.

**Commits on 24 December so far (2):** `bfeb82e` `fix(faq): reject questions without letters or digits
(closes #3)`; `docs: record genuine peer-testing session and issue outcomes` — **53 commits in
total at that point** (17 + 7 + 12 + 11 + 4 + 2).

---

## 2026-12-24 (later) — editable draw.io ERD and final submission package

At the student's request all four required final deliverables were grouped into a submission folder
`~/Desktop/courseq/` (source code + Git history, reproducible setup package, documentation/report,
slides + live demo info; no repository changes at that step). An editable draw.io ERD was created
at `docs/02-design/CourseQ-ERD.drawio` with a PNG preview `docs/02-design/CourseQ-ERD.png` — all 9
tables and 16 foreign keys, PK/FK/UK badges, solid mandatory / dashed nullable relationships and a
legend. It was checked by exporting the PNG with draw.io desktop 32.7.4 and inspecting the render.

Committed as `docs(design): add editable draw.io ERD and update final counts` — **54 commits in
total** (17 + 7 + 12 + 11 + 4 + 3); **232 tracked files**. All documents, `slides/README.md` and
PowerPoint slide 20 (in the repository and Desktop copies) were updated to 54 commits / 232 files;
both archives were rebuilt at the new commit; the submission folder snapshot was refreshed. No
application code, tests or database were changed. Remaining: defence preparation for Friday
25 December.

---

## How to add a new daily entry (routine)

1. Do real work on the project that day (code, tests, docs, fixes, peer-testing reports, slides…).
2. Add a dated section below the table above describing what was actually done and any honest gaps.
3. Commit everything with a clear message and push:

```bash
cd "/Users/mac/Documents/School Files/3rd Year/1st Sems/2 weeks project/course-qa"
git status
git add <changed files>
git commit -m "type(scope): short summary"      # e.g. docs: ..., feat: ..., fix(backend): ..., test: ...
git push                                         # VPN must be on (repo is configured for the proxy)
```

4. Never use `--date`, `GIT_COMMITTER_DATE`, `--allow-empty` or history rewriting to fake activity.
