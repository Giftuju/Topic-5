# Daily Work Log (Honest Record)

**Rule of this log:** every entry describes work that was actually performed on that date. Commit
timestamps are never backdated or manipulated. Days with no real change have no entry and no commit.

| Date | Summary | Commits |
|------|---------|---------|
| 2026-12-18 | Environment setup, database, full backend + frontend implementation, samples, tests, documentation, technical understanding package, first GitHub push | 15 logical commits + merge (`ce197e2`) |
| 2026-12-19 | Prepared Day 6 change-request template, Day 8 peer-testing kit and this daily log; same evening: four real code-quality fixes (A1–A4) with a new test → **113 backend tests** | `docs: add daily work log, change-request template and peer-testing kit` + `fix(search): …` + `refactor(security): …` + `refactor(backend): …` + `chore(config): …` + `docs: …` |
| 2026-12-21 | Added five missing edge-case integration tests → **118 backend tests**; created the 17-slide presentation deck and presenting guide; updated docs to the new verified state | `test(backend): …` + `docs(slides): …` + `docs: …` |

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

**Work done (tests, presentation, documentation — no application code changed)**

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
