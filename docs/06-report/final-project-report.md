# CourseQ — Final Project Report Material

**Project:** Topic 5 (Advanced) — Intelligent Course Material Q&A (Question and Answer) and Knowledge Retrieval System
**System name:** CourseQ
**Student:** Gift Ujunwa (GitHub: Giftuju; email: giftujunwa16@gmail.com)
**Course:** 10-Day Intensive Individual Software Project Training
**Repository:** https://github.com/Giftuju/Topic-5 (local branch `main`)
**Report material prepared:** 21 December 2026 · **Final deadline:** Wednesday 23 December 2026

> **How to use this document.** It is the single source for compiling the final written report and
> the final completion report. Every number and claim below was produced by real command runs or
> documented in the referenced files; nothing is invented. Sections that can only be completed by
> activities still pending (peer testing on 22–23 December) are marked clearly as **PENDING**.

---

## 1. Abstract

CourseQ is a full-stack academic knowledge management system for course materials. Instructors
upload lecture notes in PDF (Portable Document Format), DOCX (Microsoft Word Open XML), TXT (plain
text) or MD (Markdown) format to the courses assigned to them. The backend validates each file,
extracts its text (Apache PDFBox for PDF, Apache POI for DOCX, UTF-8 readers for text), normalises
it, splits it into overlapping knowledge chunks with page and section metadata, and stores them in
MySQL 8.4 with an InnoDB FULLTEXT index. Students ask natural-language questions or keyword
queries; the system first matches active standard FAQ (Frequently Asked Question) answers, then
retrieves candidate passages with MySQL FULLTEXT BOOLEAN MODE, re-ranks them with an explainable
weighted formula, highlights the matched terms safely, and shows real citations (document title,
course, PDF page, section heading, chunk number). Every search is stored in a private personal
history with snapshots that stay readable after documents or FAQs are deleted; administrators see
anonymous usage statistics. The system implements all mandatory Topic 5 requirements, and two
mid-term change requests were added on 21 December 2026: **CR-5A — Answer Feedback** (students
rate answers Helpful or Not helpful with an optional comment; administrators see anonymous
counts) and **CR-5B — Course-Scoped Filtering** (history filter by course, plus a student
"Course FAQs" page). The project is verified by 124 backend tests (73 unit, 51 integration against
real MySQL), 12 frontend tests, 21 real-browser end-to-end checks with 10 screenshots, and 26
recorded manual API edge-case checks.

**Keywords:** knowledge retrieval; full-text search; question answering; MySQL FULLTEXT; Spring
Boot; Vue 3; JWT (JSON Web Token); RBAC (Role-Based Access Control); document processing; change
management.

---

## 2. Introduction and Background

Students repeatedly ask the same questions about course materials, while instructors repeat the
same answers and cannot easily see which topics are unclear. CourseQ addresses this by turning
uploaded course documents and curated FAQs into a searchable knowledge base with trustworthy,
cited answers.

**Objectives**

1. Implement every mandatory Topic 5 feature: three roles, four text-based formats (no OCR —
   Optical Character Recognition), automatic text extraction and chunking, natural-language and
   keyword queries, top passages with highlighted keywords and real source citations, FAQ
   prioritisation, automatic logging of queries and results for analysis, and admin management.
2. Make retrieval **explainable** (visible score breakdown, strict FAQ rules) rather than a black
   box.
3. Enforce security on the server (RBAC, ownership, input validation, least-privilege database
   account).
4. Deliver an honest, reproducible, well-documented project with a real Git history.
5. Absorb the instructor's mid-term change requests without breaking existing functionality.

---

## 3. Requirements

### 3.1 Official Topic 5 requirements and where they are met

| ID | Requirement | Status | Main evidence |
|----|-------------|--------|---------------|
| T5-01 | Three roles (Student, Instructor, Administrator) with login | ✅ | `AuthSecurityIntegrationTest` (12), E2E check 1, screenshot 01 |
| T5-02 | Student: queries, passages, history | ✅ | `SearchAndHistoryIntegrationTest` (12), E2E, screenshots 05–06 |
| T5-03 | Instructor: own materials + course FAQs | ✅ | `DocumentIntegrationTest` (9), `FaqIntegrationTest` (8), screenshots 03–04 |
| T5-04 | Admin: categories, repository, roles | ✅ | `AdminManagementIntegrationTest` (6), E2E, screenshots 07–08 |
| T5-05 | PDF / DOCX / TXT / MD upload (no OCR) | ✅ | `FileValidatorTest` (9), `ExtractorsTest` (10), manual checks MAN-11…19 |
| T5-06 | Extract text → knowledge chunks in DB | ✅ | `TextNormalizerTest` (6), `DocumentChunkerTest` (7) |
| T5-07 | NL/keyword queries → passages with citations | ✅ | `QueryAnalyzerTest` (8), `PassageRankerTest` (5), IT, E2E check 6 |
| T5-08 | Full-text mode: top passages + highlighted keywords | ✅ | `HighlightServiceTest` (7), Vitest (12), E2E check 7 |
| T5-09 | FAQ maintenance + prioritised during lookup | ✅ | `FaqMatcherTest` (10), `FaqIntegrationTest` |
| T5-10 | Auto-log queries & results for review/analysis | ✅ | history tests, `AdminManagementIntegrationTest`, screenshot 06–07 |
| T5-11 | Spring Boot + Vue + MySQL + PDFBox/POI | ✅ | `backend/pom.xml`, `frontend/package.json` |
| T5-12 | Optional extensions (LLM, vector DB, Elasticsearch, SQLite FTS) | ⛔ Not implemented (deliberate) | `requirements-analysis.md` §5 |

### 3.2 Refined functional requirements

FR-1 authentication and roles; FR-2 course organisation; FR-3 document upload and processing;
FR-4 knowledge retrieval and Q&A; FR-5 FAQ management; FR-6 query history; FR-7 administration
dashboard; **FR-8 mid-term change requests** (CR-5A-01…05 and CR-5B-01…04). Full text:
`docs/01-requirements/requirements-analysis.md`.

### 3.3 Non-functional requirements

Security, data integrity, usability, maintainability, testability, reproducibility,
explainability and course-scale performance (sub-second search: observed 3–84 ms on the sample
corpus), each mapped to its implementation in `requirements-analysis.md` §4.

### 3.4 Mid-term change requests (instructor, relayed 21 December 2026)

* **CR-5A — Answer Feedback.** A student can rate the answer of one of their own searches as
  Helpful or Not helpful with an optional comment (≤ 500 characters); one rating per history
  entry, changeable; visible in the student's history; summarised anonymously for administrators.
* **CR-5B — Course-Scoped Filtering.** A student can filter their own query history by course;
  a new "Course FAQs" page lists active FAQs scoped to a chosen course (general FAQs stay
  visible); an unknown course id is rejected with `400 INVALID_COURSE_FILTER` on both filters; the
  existing search course filter continues to work unchanged.

> **Honest note on the change-request wording.** The exact wording of the instructor's
> announcement was available only as the titles "Answer Feedback" and "Course-Scoped Filtering".
> The interpretation above is recorded openly in `docs/04-change-requests/CR-5A-answer-feedback.md`
> and `CR-5B-course-scoped-filtering.md` and should be confirmed with the instructor; if the
> intended screens differ, the same validated patterns can be applied there.

---

## 4. System Design

### 4.1 Architecture

A three-tier architecture: Vue 3 single-page application (Element Plus, Vue Router, Pinia, Axios;
Vite dev server on port 5173 with `/api` proxy) → Spring Boot 4.2.1 REST API on Java 27
(controllers → services → Spring Data JPA repositories, JWT filter, `@PreAuthorize` + ownership
checks) → MySQL 8.4.13 (InnoDB, FULLTEXT) + local disk storage for uploaded files (UUID names).
Document processing runs asynchronously on a bounded thread pool after the upload transaction
commits, with the state machine `UPLOADED → PROCESSING → READY | FAILED`. Diagrams and layer
tables: `docs/02-design/system-architecture.md`, `docs/02-design/workflows.md`.

### 4.2 Database (final state)

**9 tables, 16 foreign keys** (5 RESTRICT, 6 CASCADE, 5 SET NULL), one FULLTEXT index
`ft_chunks_content (content, section_title)`.

| # | Table | Purpose |
|---|-------|---------|
| 1 | `users` | Accounts and roles (`STUDENT`, `INSTRUCTOR`, `ADMIN`), BCrypt hash, active flag |
| 2 | `course_categories` | Top-level grouping of courses |
| 3 | `courses` | Course code, name, category, one instructor |
| 4 | `course_documents` | Metadata, processing state, UUID stored file name |
| 5 | `knowledge_chunks` | Searchable passages with page/section/offset metadata + FULLTEXT index |
| 6 | `faqs` | Standard questions and answers, optional course/document link, priority, active |
| 7 | `query_history` | One row per search: normalised query, course filter, FAQ snapshot, counts, duration |
| 8 | `query_result_passages` | Ranked passage snapshots (text, title, course, section, page, score, matched terms) |
| 9 | `answer_feedback` | **CR-5A:** one optional rating per history entry (`UNIQUE query_history_id`), `helpful`, `comment`, cascades |

The Entity Relationship Diagram (ERD) is in `docs/02-design/database-design.md` §1 (and
`docs/07-defence/04-architecture-and-database.md` §5); column-level notes, referential actions,
index justification and verification SQL are in the same files. The schema survives deletions
through deliberate snapshot columns plus `ON DELETE SET NULL` foreign keys, so history always
shows what the student actually saw.

### 4.3 Security design

BCrypt (strength 10) password hashing; stateless JWT (HS256, 120-minute expiry) re-validated
against the database on every request; `@PreAuthorize` role gates plus ownership checks in the
services; file validation by extension, magic bytes, ZIP entries and strict UTF-8 with a 20 MB
limit; generated UUID storage with a path-traversal guard; JPA parameter binding and
alphanumeric-only tokens in the FULLTEXT boolean query; offset-based highlighting rendered by Vue
text interpolation (no `v-html`); least-privilege MySQL user `course_app` (DML only); uniform JSON
error format. CR-5A adds ownership-checked feedback (403/404) and anonymous admin statistics.

### 4.4 User interface

Sidebar layout per role: Student — Ask / Search, Course FAQs, Course Materials, My History;
Instructor — Dashboard, My Documents, FAQ Management, Knowledge Search; Admin — Dashboard, Users,
Categories, Courses, Document Repository, FAQ Management. Wireframes:
`docs/02-design/ui-wireframes.md`; real screenshots: `docs/screenshots/` (10 files).

---

## 5. Implementation

### 5.1 Backend (93 Java files, Spring Boot 4.2.1 / Java 27)

Packages: `config`, `common`, `security`, `auth`, `user`, `course`, `document`, `storage`,
`extraction`, `knowledge`, `faq`, `admin`. Key algorithms:

* **Query analysis** — lowercase alphanumeric tokens, stopwords removed, ≤ 12 terms; terms of
  3+ characters use FULLTEXT prefix wildcards (`term*`), shorter terms use whole-word LIKE
  verification.
* **FAQ matching** — strict rules (exact; substantial overlap by F1; single-term recall ≥ 1/3;
  keyword-assisted) with the highest applicable score kept, at most 3 matches, deterministic
  ordering by score → priority → id.
* **Relevance score** — `100 × (0.45·fullText + 0.30·coverage + 0.15·phrase + 0.10·section)`; LIKE
  fallback rescales the other three weights; top 5 returned with full breakdown, highlights and
  citations.
* **Processing pipeline** — validate → store → `UPLOADED` row → async `PROCESSING` → extract →
  normalise → chunk (≤ 1200 characters, 200 overlap, sentence-aware) → `READY` (or `FAILED` with
  reason).
* **History snapshots** — `query_history` + `query_result_passages` stored in the same
  transaction as the search.
* **CR-5A** — `AnswerFeedback` entity, `AnswerFeedbackRepository`, `FeedbackDtos`,
  `HistoryService.submitFeedback` (ownership via `findOwned`, upsert on one row),
  `PUT /api/history/{id}/feedback`, `HistorySummary.feedbackHelpful`, `HistoryDetail.feedback`,
  and admin statistics `helpfulFeedbackCount`, `notHelpfulFeedbackCount`, `recentFeedback`.
* **CR-5B** — `QueryHistoryRepository.findByUserIdAndCourseIdOrderByCreatedAtDesc`,
  `HistoryService.listMine(page, size, courseId)` and `FaqService.listActive` both validating the
  course (`400 INVALID_COURSE_FILTER`); general FAQs (`course_id IS NULL`) stay visible.

### 5.2 Frontend (27 source files, Vue 3 + Element Plus)

`api/` (Axios instance + endpoint modules), `stores/auth.js`, `router/` (lazy routes +
`meta.roles` guard), `layouts/MainLayout.vue`, components (`HighlightText`, `PassageCard`,
`FaqAnswerCard`, `StatusTag`, `DocumentManagement`, `FaqManagement`), views (login, profile,
student search/history/courses/**Course FAQs**, instructor dashboard, admin dashboard/users/
categories/courses). CR-5A UI: feedback card on the search page, Feedback column and drawer block
in history, "Answer feedback" stat card and "Recent answer feedback" table on the admin
dashboard. CR-5B UI: "Filter by course" select in history, new `FaqBrowseView.vue` at `/faqs`
with course and keyword filters, student menu item "Course FAQs".

### 5.3 Database migration and seed data

`database/init.sql` recreates the 9-table database with seeded accounts, categories, courses and
FAQs; `database/init-test.sql` creates the test database; `database/migrations/CR-5A_answer_feedback.sql`
upgrades an existing database (`CREATE TABLE IF NOT EXISTS`). The migration was applied to the
populated development database on 21 December 2026: the `answer_feedback` table was created, the
foreign-key count became 16, and the 4 previously uploaded documents were still present.

---

## 6. Testing and Verification

**Last full runs: 21 December 2026.**

| Suite | Command | Result |
|-------|---------|--------|
| Backend unit tests (JUnit 5 + Mockito) | `cd backend && mvn test` | **73 tests, 0 failures** (10 classes) |
| Backend integration tests (MockMvc + real MySQL `course_qa_test`) | same | **51 tests, 0 failures** (6 classes) |
| **Backend total** | | **124 tests, 0 failures, 0 errors, 0 skipped** (16 classes) |
| Frontend unit/component (Vitest + Vue Test Utils) | `cd frontend && npm test` | **12 tests, 0 failures** (3 files) |
| Production build | `cd frontend && npm run build` | success |
| Browser end-to-end (real Chrome via playwright-core) | `cd frontend && npm run test:e2e` | **21 checks passed**, 10 screenshots |
| Manual API edge cases (curl + mysql CLI, 18 Dec) | see `docs/03-testing/test-plan-and-results.md` | MAN-01…MAN-26 executed and recorded |

Integration test classes: `AuthSecurityIntegrationTest` (12), `DocumentIntegrationTest` (9),
`SearchAndHistoryIntegrationTest` (12), `FaqIntegrationTest` (8),
`AdminManagementIntegrationTest` (6), `FeedbackIntegrationTest` (4). The E2E run was executed on
a freshly initialised 9-table database and left 4 READY documents, 3 history entries and 2
feedback rows, verified directly in MySQL afterwards.

**Real defects found by tests during development (all fixed):** Spring Boot `4.2.0.RELEASE` 404 →
used 4.2.1; `TaskExecutor` bean type startup failure; FAQ single-term threshold too strict; InnoDB
FULLTEXT rows invisible until commit (led to committed `course_qa_test` strategy); Hibernate
`TransientPropertyValueException` on document delete; `Set.copyOf` losing matched-term order;
several wrong test expectations corrected after inspecting real output; CSS uppercase assertion
and missing favicon in E2E; E2E screenshots with lingering toasts/dropdown (21 Dec); FAQ course
filter silently accepting unknown course ids (21 Dec). Details:
`docs/07-defence/10-problems-and-resolutions.md` and `docs/06-report/ai-usage-log.md`.

---

## 7. Mid-Term Change Requests — Implementation Summary

| Item | CR-5A — Answer Feedback | CR-5B — Course-Scoped Filtering |
|------|-------------------------|--------------------------------|
| Record | `docs/04-change-requests/CR-5A-answer-feedback.md` | `docs/04-change-requests/CR-5B-course-scoped-filtering.md` |
| Database | New table `answer_feedback`, 2 FKs (CASCADE), 3 indexes → 9 tables / 16 FKs; migration applied to populated DB | No schema change (reuses indexed `query_history.course_id`, `faqs.course_id`) |
| Backend | Entity + repository + DTOs; `PUT /api/history/{id}/feedback`; `HistoryService.submitFeedback`; history list/detail fields; admin stats counts + recent 5 anonymous comments | `QueryHistoryRepository.findByUserIdAndCourseIdOrderByCreatedAtDesc`; `HistoryService.listMine(page, size, courseId)`; `FaqService.listActive` validation; `400 INVALID_COURSE_FILTER` |
| Frontend | Feedback card (search), Feedback column + drawer widget (history), Answer feedback card + Recent answer feedback table (admin) | History "Filter by course" select; new Course FAQs page (`/faqs`) + menu item; keyword filter |
| Tests | `FeedbackIntegrationTest` (4); 4 E2E checks; refreshed screenshots 05, 06, 07 + new 10 | 2 integration tests; 3 E2E checks; new screenshot 09 |
| Commits | `3f0c568` (db) · `4da83e1` (backend) · `56d7398` (tests) · `0005714` (frontend) · `13a9533` (e2e) · docs commits | `4da83e1` · `55c483c` (fix) · `56d7398` · `0005714` · `13a9533` · docs commits |
| Regression | All previous tests unchanged and passing; full E2E 21/21 on fresh DB | Same |

---

## 8. Peer Testing (Day 8) — GENUINE EVIDENCE STATUS

**Status as of 21 December 2026: PENDING — requires the student and a classmate.** Nothing is
claimed until the session actually happens.

* Plan and templates: `docs/05-peer-testing/00-peer-testing-plan.md` and `01-issue-report-template.md`.
* Scheduled: **Tuesday 22 December 2026** — test the classmate's system using the plan, file 3–5
  reproducible GitHub Issues with screenshots on their repository, and receive issues on CourseQ.
* **Wednesday 23 December 2026** — fix issues received on CourseQ with regression tests, commit
  and close them; record the received issues and the filed issue links/screenshots in
  `docs/05-peer-testing/`.
* This section will be updated with the real issue numbers, titles, screenshots and fix commits
  after the session. If the session cannot take place, the final report will state that plainly
  rather than invent evidence.

---

## 9. Project Management, Git History and AI Usage

* **Honest timeline:** real work started on **18 December 2026** (before that only the two
  instructor documents existed). Day 2 design and Day 5 MVP artefacts were therefore produced
  late; this is recorded in `docs/00-project-management/development-plan.md` and `daily-log.md`.
* **Real work days and commits (35 commits in total):**

| Date | Commits | Content |
|------|--------:|---------|
| 18 Dec 2026 | 17 (15 logical + merge) | Repository, docs, samples, database, backend modules, tests, frontend, test report, understanding package; first push |
| 19 Dec 2026 | 7 | Daily log, change-request template, peer-testing kit; four code-quality fixes (`HighlightService` order, security auto-config, repository cleanup, env-configurable search limits) |
| 21 Dec 2026 | 11 | Five extra edge-case tests; 17-slide deck; **CR-5A + CR-5B** (db, backend, tests, fix, frontend, E2E); documentation and defence-package updates; the 17-slide deck was extended to 19 slides |
| 22–23 Dec 2026 | *to be added* | Genuine peer testing evidence, fixes with regression tests, final report and archive |

* No commit was backdated, emptied or fabricated; timestamps are real. Remote:
  https://github.com/Giftuju/Topic-5. After the 21 Dec work the push succeeded and `git status -sb`
  confirmed `main` in sync with `origin/main` at `8dc5bd7` (35 commits, including CR-5A/CR-5B and
  all documentation). Later commits (22–23 Dec) are pushed the same way after each session.
* **AI usage:** Claude Code (Anthropic) was used as an assistant for code, tests and
  documentation throughout; all output was verified by real builds, tests and database queries.
  Real AI mistakes and how they were caught are listed in `docs/06-report/ai-usage-log.md`.
* **Daily log:** `docs/00-project-management/daily-log.md`.

---

## 10. Honest Limitations and Unverified Items

1. **Peer testing** (Day 8) had not been performed by 21 December; it depends on a classmate and
   is scheduled for 22 December.
2. **Change-request wording:** CR-5A and CR-5B were implemented from their titles; the
   interpretation is documented and should be confirmed with the instructor.
3. **Optional extensions not implemented:** LLM (Large Language Model) answer synthesis/RAG
   (Retrieval-Augmented Generation), vector database, Elasticsearch, SQLite FTS.
4. **No OCR:** scanned/image-only PDFs end in `FAILED` with a clear message.
5. **No stemming:** MySQL InnoDB FULLTEXT has no English stemmer; prefix wildcards and FAQ
   keywords compensate.
6. **Feedback (CR-5A)** is a boolean rating with an optional comment; it does not change ranking,
   trigger FAQ suggestions, and has no comment moderation beyond the 500-character limit.
7. **History course filter (CR-5B)** matches the course filter recorded at question time; entries
   asked with "All courses" are not attributed to a course; the filter is single-select.
8. **Manual API checks (MAN-01…26)** were executed on 18 December against the 8-table schema;
   after CR-5A the schema was re-checked (9 tables, 16 FKs) and all behaviour is covered by the
   124 automated tests and the 21-check E2E on the 9-table schema, but MAN-01…25 were not re-run
   by curl.
9. **A > 20 MB upload over HTTP** was not executed live; the limit is covered by a unit test
   with a lowered threshold and by configuration.
10. **E2E** was run on headless Google Chrome only; no load/performance testing beyond observed
    3–84 ms searches; no mobile-device testing.
11. **Milestones:** official Day 2/Day 5/Day 6 dates were not met in real time; the work was
    completed on 18–23 December with honest timestamps.

---

## 11. Future Work

Admin feedback review filters and instructor-facing feedback hints; optional feedback-driven
FAQ suggestions; a validated course filter on the instructor management lists; optional LLM
answer synthesis built on top of the returned grounded passages; OCR for scanned PDFs; load
testing; deployment guide for a campus server.

---

## 12. Conclusion

CourseQ fulfils the Topic 5 requirements with a tested, secure, explainable full-stack
implementation. The two mid-term changes were delivered across the database (with a migration for
existing data), backend, frontend, tests and documentation on the day they were received. The
project's evidence — 124 backend tests, 12 frontend tests, 21 browser checks, 10 screenshots,
26 manual checks, recorded defects and honest limitations — is real and reproducible. The
remaining obligations are the genuine peer-testing session (22–23 December), the final archive
and the student's own defence preparation.

---

## Appendix A — Demonstration accounts (seed data)

| Username | Password | Role | Notes |
|----------|----------|------|-------|
| `admin` | `Admin@123` | ADMIN | Full administration |
| `instructor1` | `Instructor@123` | INSTRUCTOR | Owns CS301 Database Systems, SE302 Software Engineering |
| `instructor2` | `Instructor@123` | INSTRUCTOR | Owns CS305 Operating Systems, DS310 Introduction to Data Science |
| `student1` | `Student@123` | STUDENT | Chidi Okeke |
| `student2` | `Student@123` | STUDENT | Amaka Eze |

## Appendix B — Reproduce from scratch

```bash
brew services start mysql@8.4
mysql -u root < database/init.sql          # 9 tables, 16 FKs, seed data
mysql -u root < database/init-test.sql     # test database schema
cd backend && mvn test                     # 124 tests, 0 failures
mvn spring-boot:run                        # http://localhost:8080
cd ../frontend && npm install && npm test  # 12 tests
npm run dev                                # http://localhost:5173
npm run test:e2e                           # 21 checks (fresh course_qa + both servers running)
```

Upgrade an existing database instead of recreating it:
`mysql -u root < database/migrations/CR-5A_answer_feedback.sql`.

## Appendix C — Documentation index

| Topic | File |
|-------|------|
| Requirements and traceability | `docs/01-requirements/requirements-analysis.md`, `requirement-traceability-matrix.md` |
| Architecture, database, workflows, wireframes, API | `docs/02-design/` (5 files) |
| Test plan and results | `docs/03-testing/test-plan-and-results.md` |
| Change request records | `docs/04-change-requests/CR-5A-answer-feedback.md`, `CR-5B-course-scoped-filtering.md` |
| Peer-testing plan and trackers | `docs/05-peer-testing/` |
| AI usage log and this report material | `docs/06-report/ai-usage-log.md`, `final-project-report.md` |
| Defence package (overview, code reference, 126 Q&A, 22 exercises, demo script, glossary) | `docs/07-defence/` (15 files) |
| Presentation slides (19 slides) and guide | `slides/courseqa-defence-slides.html`, `slides/README.md` |
| Real screenshots (10) | `docs/screenshots/` |
| Daily log and plan | `docs/00-project-management/daily-log.md`, `development-plan.md` |
| Setup, accounts, API, security summary | `README.md` |
