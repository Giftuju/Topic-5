# AGENTS.md — CourseQ working notes for AI assistants and developers

**Project:** CourseQ — Topic 5 "Intelligent Course Material Q&A (Question and Answer) and Knowledge Retrieval System"
**Student / owner:** Gift Ujunwa (GitHub: Giftuju, `giftujunwa16@gmail.com`)
**Repository:** https://github.com/Giftuju/Topic-5 — local branch `main`
**Last updated:** Thursday 24 December 2026 (early hours — peer-testing follow-up completed)
**History note:** no `AGENTS.md` existed in this repository before 22 December 2026; this file was
created that day as the single quick-start context for assistants and developers.

---

## 0. Read these before changing anything

| Document | Path |
|----------|------|
| Instructor: Course Guidelines & Grading Rubric | `../Course_Guidelines_and_Grading_Rubric.docx` |
| Instructor: Project Topic Bank (Topic 5) | `../Project_Topic_Bank.docx` |
| Instructor: Mid-Term Change document (Topic 5 row: CR-5A, CR-5B) | `~/Downloads/Mid-Term Change.docx` (quoted verbatim in the CR records) |
| Requirements + traceability | `docs/01-requirements/requirements-analysis.md`, `requirement-traceability-matrix.md` |
| Change-request records + verification tables | `docs/04-change-requests/CR-5A-answer-feedback.md`, `CR-5B-course-scoped-filtering.md` |
| Plan, daily log, environment | `docs/00-project-management/development-plan.md`, `daily-log.md`, `environment-report.md` |
| Test plan and genuine results | `docs/03-testing/test-plan-and-results.md` |
| Final report material | `docs/06-report/final-project-report.md` |
| Defence package (15 files) | `docs/07-defence/` |

## 1. Non-negotiable rules

* **Honesty first.** Never fabricate commits, timestamps, test results, screenshots, peer-testing
  issues, partner names or activities. Never backdate commits or create empty/meaningless commits.
  If something was not run, verified or completed, say so plainly. Report test failures with their
  output.
* **Preserve the official milestone labels.** The instructor documents define milestones by **day
  number only** (Day 2 Design Review, Day 5 MVP & Git Check, Day 6 Change Request → implement by
  Day 8, Day 8 Peer Testing, Day 9 fixes, Day 10 Final Defence); they contain **no calendar
  dates**. Keep those labels in the documentation, distinguish them from the student's revised
  personal schedule, and flag conflicts with deadlines (see §3).
* **Never commit secrets.** No `.env` files, real tokens, signed JWTs or private keys in Git or in
  archives (`git status` before every commit). Local development defaults exist only in the
  documented `.env.example` / test configuration. The sanitized study ZIP redacts them.
* **Do not weaken working features** (security rules, ownership checks, strict course scoping,
  duplicate protection) to make anything simpler. No unnecessary new features: fix real defects,
  keep the existing architecture.
* **Tests come with fixes.** A bug fix gets a regression assertion; run the affected suites and a
  fresh-database E2E; update every document that states test counts (see §6).
* **The student is a beginner.** Explain in plain words, expand every acronym at first use, prefer
  small steps, and never claim a task is done without command/test evidence.
* **Peer testing (official Day 8)** is a real session between the student and a classmate. AI must
  never simulate or fabricate it. It was genuinely completed on the evening of 23 December 2026
  with Anthony Jay (`Anthony-Jay1/Topic-6`); evidence and honest limitations are recorded in
  `docs/05-peer-testing/00-peer-testing-plan.md` §4–§6 and the final report §8. Keep it that way
  for any future project.

## 2. Current verified state (Thursday 24 December 2026, early hours)

* **Stack:** Java 27 (Oracle JDK), Spring Boot 4.2.1, MySQL 8.4.13 (InnoDB FULLTEXT), Vue 3 +
  Element Plus + Vite; Maven 3.10.3; Node 26.
* **Database (`course_qa`):** **9 tables, 16 foreign keys** (`answer_feedback` added 21 Dec 2026;
  migration `database/migrations/CR-5A_answer_feedback.sql`). `database/init.sql` and
  `database/init-test.sql` recreate it; timestamps are stored in **UTC** (`SET time_zone =
  '+00:00'` in the SQL scripts, `hibernate.jdbc.time_zone=UTC` in the application).
* **Mandatory Topic 5 features:** all implemented and verified (auth/roles, categories, courses,
  PDF/DOCX/TXT/MD upload + validation + storage, extraction, normalisation, chunking, MySQL
  FULLTEXT retrieval with LIKE fallback, explainable ranking, highlighting, citations, FAQ
  management + priority matching, query history with snapshots, admin dashboard).
* **Official mid-term changes — verified clause-by-clause against the Mid-Term Change document:**
  * **CR-5A Answer Feedback:** student Helpful / Not helpful rating + comment on each Q&A result
    (`answer_feedback` 1:1 with `query_history`); admin anonymous statistics; **instructor
    Low-Satisfaction Questions** (`GET /api/instructor/low-satisfaction`, own courses only) with
    one-click **Convert to FAQ** (prefilled form, reviewed answer, saved via `POST /api/faqs`);
    normalised-question duplicate rejection (409 `CONFLICT`). Tables: CR-5A record §8.
  * **CR-5B Course-Scoped Filtering (strict):** with a course filter selected, only that course's
    READY document passages (`AND d.course_id = :courseId`) and that course's active FAQs are
    recalled — **general (course-less) FAQs are excluded under a filter**; Course FAQs page and
    history course filter are strict too; unknown course → `400 INVALID_COURSE_FILTER`. Tables:
    CR-5B record §8 (wording review in §2).
* **Final verification (23 Dec 2026, final development day — fresh `course_qa` from `init.sql`, backend restarted):** backend **134 tests, 0 failures**; frontend **15 Vitest tests, 0 failures**; `npm run build` success; Chrome E2E **28 checks passed**, 0 console errors, **14 screenshots** refreshed (11 files in `c26a34b`); **9 tables / 16 foreign keys**; seeded FAQ 1 `created_at` = `UTC_TIMESTAMP()` (06:49:30 UTC).
* **Post-peer-fix regression (24 Dec 2026, early hours — after `bfeb82e`):** `mvn test` → **134 tests, 0 failures**; `npm test` → **15 passed**; `npm run build` success; fresh-DB Chrome E2E → **28/28 checks passed**, 0 console errors. Peer issues received: 3 (one real defect fixed — FAQ question must contain a letter/digit; two verified not reproducible).
* **Tests (final verification 23 Dec 2026; post-peer-fix regression 24 Dec 2026):**
  * Backend: **134 tests, 0 failures** — 77 unit + 57 integration, 18 test classes +
    `IntegrationTestSupport` (`cd backend && mvn test`).
  * Frontend: **15 Vitest tests, 0 failures** (`cd frontend && npm test`); `npm run build` OK.
  * Browser E2E: **28 checks passed**, **14 screenshots** in `docs/screenshots/`
    (`cd frontend && npm run test:e2e`, fresh `course_qa` + both servers running).
  * Manual API checks: MAN-01…MAN-26 (18 Dec) + MAN-27…MAN-35 (22 Dec) in the test plan.
* **Presentation deck:** `slides/courseqa-defence-slides.pptx` — final **23-slide PowerPoint** with
  speaker notes, annotated result page and ERD-style database diagram (added 23 Dec 2026 evening);
  `slides/courseqa-defence-slides.html` is the earlier 19-slide interactive preview.
* **Archives:** `~/Desktop/CourseQ_Source_Code_Study.zip` (sanitized study copy; its `COMMIT_ID.txt`
  records the commit) and `../course-qa-technical-package.zip` (tracked files only) — both rebuilt
  at the final commit of 24 Dec 2026 after the peer-testing fix/evidence commits and the draw.io ERD commit (54 commits).
* **Git:** real work days 18, 19, 21, 22, 23 and 24 Dec 2026; **54 commits** after 24 Dec (17 on 18 Dec,
  7 on 19 Dec, 12 on 21 Dec, 11 on 22 Dec, 4 on 23 Dec, 3 on 24 Dec: peer-testing fix `bfeb82e` +
  peer-testing evidence/docs + editable draw.io ERD `CourseQ-ERD.drawio`); every commit has a real timestamp and the trailer
  `Co-Authored-By: Claude Code <noreply@anthropic.com>` when AI-assisted. Remote `origin/main`
  kept in sync after each session (final `main` = `origin/main` after the 24 Dec commits).

## 3. Schedule: official milestones vs revised personal schedule (conflict flagged)

**Official course milestones (from Course Guidelines §3 — day numbers only, calendar dates are not
given in the instructor documents):**

| Official checkpoint | Schedule | Status (honest) |
|---------------------|----------|-----------------|
| Design Review (ERD, flowcharts, wireframes, plan) | Day 2 | Produced late (18 Dec), not on the official day |
| Mid-Term MVP & Git Check | Day 5 | Working MVP + multi-day Git history exist, but started 18 Dec — not on the official day |
| Mid-Term Change Request (CR-5A, CR-5B) | Day 6 → implemented by Day 8 | Implemented 21 Dec; corrected + verified against the official document 22 Dec (late vs official day) |
| Peer Testing (Bug Bash): 3–5 reproducible issues with screenshots; owners fix & close | Day 8 → Day 9 | **Done 23 Dec 2026 evening** with Anthony Jay (`Anthony-Jay1/Topic-6`): 3 issues filed there (all closed by partner), 3 received on ours (#1–#3): #3 fixed `bfeb82e`, #1/#2 verified not reproducible and closed. **Honest limitation:** no screenshots attached in the six GitHub issue bodies |
| Final Defence (5–8 min live demo + code Q&A) | Day 10 | Materials finalised 23 Dec 2026; student practice and rehearsal before Friday 25 Dec 2026 |

**Revised personal schedule (student's decision, 22 December 2026):**

| Date | Plan |
|------|------|
| **Tue 22 Dec** | Official-document verification/correction of CR-5A/CR-5B (done); audit fixes (stale `updatedAt` responses, UTC seed timestamps); functional checks, full regression, docs (done) |
| **Wed 23 Dec — FINAL DEVELOPMENT DAY ✅ done** | Completed: final verification on fresh DB (backend 134, frontend 15, build OK, Chrome E2E 28/28, 0 console errors, 14 screenshots refreshed); report finalised incl. §9.1 AI Usage Log (a)–(d); defence package/slides/AGENTS/plan/test plan updated; final 23-slide PowerPoint deck added in the evening; 4 commits on 23 Dec; late evening peer-testing session with Anthony Jay (`Anthony-Jay1`): 3 issues filed on `Anthony-Jay1/Topic-6`, 3 received on `Giftuju/Topic-5` (#1–#3); archives rebuilt and pushed |
| **Thu 24 Dec — Peer-testing follow-up & defence preparation ✅ follow-up done** | Early hours: peer issues triaged — #1 wrong password and #2 short abbreviations verified not reproducible with evidence; #3 punctuation-only FAQ question fixed (`bfeb82e`) with regression assertions; `mvn test` 134, `npm test` 15, fresh-DB E2E 28/28 pass; evidence recorded in report §8 / peer plan §4–§6; GitHub issues commented and closed; 3 commits on 24 Dec (54 total, incl. editable draw.io ERD). Remaining: defence preparation for Fri 25 Dec |
| **Fri 25 Dec — Individual Defence** | Live defence (official Day 10 content): 3–5 min demo + 2–3 min code Q&A; system operational, reproducible and documented |

**Conflicts / flags:**

1. The student's earlier self-imposed project-completion deadline was **Wednesday 23 December
   2026 (evening)**. The peer-testing session was planned for Thursday 24 December, but was
   actually held on the **evening of Wednesday 23 December 2026** with Anthony Jay
   (`Anthony-Jay1/Topic-6`): the student filed 3 issues there at 20:20–20:21 CST and received 3
   issues on `Giftuju/Topic-5` at 23:49–23:51 CST. The follow-up triage and the one fix
   (`bfeb82e`) landed just after midnight (00:00–00:15 CST, Thu 24 Dec) — a few minutes past the
   Wednesday-evening deadline. Recorded honestly; trial note: no screenshots were attached in the
   six GitHub issue bodies and 2 of the 3 received issues were verified not reproducible.
2. The official documents give only day numbers; they were not delivered on the official days
   (honest record kept). The Thursday/Friday arrangement is the student's own plan and should be
   confirmed with the instructor if a fixed institutional submission deadline exists.
3. Peer testing must **not** be performed, simulated or fabricated before the real session; it is
   marked pending everywhere.

## 4. How to run and test

```bash
# MySQL (Homebrew service) and fresh databases
brew services start mysql@8.4
mysql -u root < database/init.sql          # WARNING: drops & recreates course_qa (9 tables, seed data)
mysql -u root < database/init-test.sql     # test schema course_qa_test

# Backend (terminal 1) — http://localhost:8080
cd backend && mvn spring-boot:run
cd backend && mvn test                     # expect: Tests run: 134, Failures: 0, Errors: 0

# Frontend (terminal 2) — http://localhost:5173 (Vite proxies /api → 8080)
cd frontend && npm run dev
cd frontend && npm test                    # expect: Test Files 4 passed, Tests 15 passed
cd frontend && npm run build

# Browser E2E (needs a freshly initialised course_qa + restarted backend + Vite running)
cd frontend && npm run test:e2e            # expect: 28 checks passed, 14 screenshots
```

Seeded demo accounts: `admin / Admin@123`, `instructor1 / Instructor@123` (CS301, SE302),
`instructor2 / Instructor@123` (CS305, DS310), `student1 / Student@123`, `student2 / Student@123`.
Sample uploads: `samples/valid/`; invalid samples: `samples/invalid/`.

Integration tests commit into `course_qa_test` (InnoDB FULLTEXT only sees rows after COMMIT) and
reset it before each test with `backend/src/test/resources/db/reset-test-data.sql`.

## 5. Architecture quick map

* **Backend** (`backend/src/main/java/com/campus/courseqa/`): `config` (SecurityConfig, AsyncConfig,
  AppProperties), `security` (JwtService, JwtAuthenticationFilter, CurrentUser), `auth`, `user`,
  `course` (categories + courses), `document` + `storage` + `extraction` (upload pipeline),
  `knowledge` (chunks, QueryAnalyzer, PassageRetriever/Ranker, HighlightService, SearchService,
  HistoryService, **LowSatisfactionService/Controller**, AnswerFeedback), `faq` (FaqMatcher,
  **FaqQuestionNormalizer**, FaqService with duplicate rule), `admin` (AdminStatsService).
* **Frontend** (`frontend/src/`): `api/` (axios + endpoint modules incl. `lowSatisfactionApi`),
  `stores/auth.js`, `router/` (meta.roles guard), `layouts/MainLayout.vue`, `components/`
  (HighlightText, PassageCard, FaqAnswerCard, DocumentManagement, FaqManagement),
  `views/student/` (StudentSearchView, HistoryView, CoursesView, FaqBrowseView),
  `views/instructor/` (InstructorDashboard, **LowSatisfactionView**), `views/admin/`, `utils/`
  (highlight.js, format.js, **faqPrefill.js**).
* **Key rules:** JWT + `@PreAuthorize` + service-level ownership; strict course scoping in
  `FaqMatcher`/`FaqService.listActive` and the candidate SQL; `saveAndFlush` in update services so
  responses carry the new `updatedAt`; duplicate FAQ questions compared via `FaqQuestionNormalizer`.

## 6. Repository conventions

* Commit style: `type(scope): short imperative summary` (`feat`, `fix`, `test`, `docs`, `refactor`,
  `chore`); one logical change per commit; end AI-assisted commits with
  `Co-Authored-By: Claude Code <noreply@anthropic.com>`.
* When test counts change, update: `README.md`, `docs/03-testing/test-plan-and-results.md`,
  `docs/04-change-requests/CR-5A/CR-5B` records, `docs/06-report/final-project-report.md`,
  `docs/07-defence/01`, `02`, `09`, `11`, `12`, `13`, `README`, glossaries and `slides/`.
* When the commit count is stated in docs, reconcile it at the end of the work session.
* Record real work in `docs/00-project-management/daily-log.md` (same day, no backdating).
* Rebuild both archives after the final commit of a session; the study ZIP must stay sanitized
  (no DB password / JWT secret / example JWT; `.env`, `.git`, `node_modules`, `target` excluded).

## 7. Known limitations and pending items

* **Peer testing (official Day 8) DONE** — held on the evening of Wed 23 Dec 2026 with Anthony Jay
  (`Anthony-Jay1/Topic-6`): 3 issues filed there (all closed by partner), 3 received on
  `Giftuju/Topic-5` (#1–#3): **#3** punctuation-only FAQ question fixed (`bfeb82e`), **#1** wrong
  password and **#2** short abbreviations verified not reproducible with evidence and closed. Full
  record in `docs/05-peer-testing/00-peer-testing-plan.md` §4–§6 and final report §8. **Honest
  limitations:** no screenshots were attached in any of the six GitHub issues; 2 of the 3 received
  issues were not defects.
* Final development day (Wed 23 Dec) and peer-testing follow-up (24 Dec early hours) COMPLETED:
  verification 134 / 15 / 28 E2E, peer fix `bfeb82e`, evidence/docs and editable draw.io ERD added, 54 commits total
  (including the final 23-slide PowerPoint deck). **Remaining: only the student's own defence
  preparation for Friday 25 December** (rehearse the 23-slide deck + live demo, code walkthrough,
  edge cases and a small live change).
* Low-Satisfaction Questions: grouped by normalised query text; questions asked with "All courses"
  are visible to administrators only; the FAQ answer is written by the instructor (not generated).
* CR-5B: the English wording mentions "a specific course or document category"; the official
  Chinese text and acceptance point specify the course (`course_id`), so the filter is course-level
  with the dropdown grouped by document category — no separate category-level parameter.
* Feedback: boolean rating + optional 500-character comment; does not change ranking; no comment
  moderation. Optional LLM synthesis/vector DB not implemented; no OCR for scanned PDFs.
* Manual API checks MAN-01…MAN-25 were executed on 18 Dec against the 8-table schema; later
  behaviour is covered by the automated suites, E2E and the 22 Dec manual checks MAN-27…MAN-35.
  No new manual curl checks were run on 23 Dec — the final day re-ran the automated suites and
  the 28-check E2E on a freshly initialised database.
