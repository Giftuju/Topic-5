# CourseQ — Final Project Report Material

**Project:** Topic 5 (Advanced) — Intelligent Course Material Q&A (Question and Answer) and Knowledge Retrieval System
**System name:** CourseQ
**Student:** Gift Ujunwa (GitHub: Giftuju; email: giftujunwa16@gmail.com)
**Course:** 10-Day Intensive Individual Software Project Training
**Repository:** https://github.com/Giftuju/Topic-5 (local branch `main`)
**Report material prepared:** 21 December 2026 · **updated 22 December 2026** after reading the official Mid-Term Change document verbatim and after the evening quality audit · **finalised Wednesday 23 December 2026** (final development day) after the final verification pass on a freshly initialised database · **peer-testing follow-up completed 24 December 2026 (early hours)** · **Student's earlier personal deadline:** Wednesday 23 December 2026 · **Final personal schedule:** Wed 23 Dec = final development day + peer-testing session (done) · Thu 24 Dec = peer-testing follow-up, fix and defence preparation · Fri 25 Dec = individual defence

> **How to use this document.** It is the single source for compiling the final written report and
> the final completion report. Every number and claim below was produced by real command runs or
> documented in the referenced files; nothing is invented. Sections that can only be completed by
> Everything is finalised — the final development day was 23 December 2026 and the peer-testing follow-up (issue triage, fix `bfeb82e`, evidence) was completed on 24 December 2026 in the early hours. No section is left pending.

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
anonymous usage statistics. The system implements all mandatory Topic 5 requirements and the
instructor's official mid-term change requests (implemented 21 December 2026, verified against
the official document on 22 December 2026): **CR-5A — Answer Feedback** (students rate answers
Helpful / Not helpful with an optional comment; instructors view a **Low-Satisfaction Questions**
list for their own courses and convert any question into an official FAQ through a prefilled,
reviewed form with duplicate protection; administrators see anonymous feedback statistics) and
**CR-5B — Course-Scoped Filtering** (search/Q&A limited strictly to one chosen course — only that
course's document passages and FAQs are recalled, general FAQs excluded under a filter; history
filter by course; a student "Course FAQs" page). The project is verified by 134 backend tests
(77 unit, 57 integration against real MySQL), 15 frontend tests, 28 real-browser end-to-end checks
with 14 screenshots, and 35 recorded manual API edge-case checks (MAN-01…26 on 18 Dec; MAN-27…35 on 22 Dec after the audit fixes).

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
dashboard; **FR-8 official mid-term change requests** (CR-5A-01…09 and CR-5B-01…05, written
against the verbatim official document). Full text: `docs/01-requirements/requirements-analysis.md`.

### 3.3 Non-functional requirements

Security, data integrity, usability, maintainability, testability, reproducibility,
explainability and course-scale performance (sub-second search: observed 3–84 ms on the sample
corpus), each mapped to its implementation in `requirements-analysis.md` §4.

### 3.4 Official mid-term change requests (verbatim from the instructor's Mid-Term Change document)

The official document (`Mid-Term Change.docx`, 《软件项目实训》中途需求变更) was read **verbatim** on
22 December 2026. Topic 5 row:

> **CR-5A** — EN: Add "Answer Feedback (Helpful / Not Helpful)": students can rate each Q&A result;
> instructors can view a list of "Low-Satisfaction Questions" in the backend and convert any of them
> into an official FAQ entry with one click.
> 中文：增加“回答有用/无用评价”——学生可对问答结果点踩/点赞；教师后台查看“低满意度问题”列表，并支持一键转为官方 FAQ。
> 验收点：问答记录表加反馈字段；后台统计过滤；一键转 FAQ 表单预填并入库。
>
> **CR-5B** — EN: Add "Course-Scoped Filtering": students can restrict search/Q&A to a specific
> course or document category instead of searching the entire repository.
> 中文：增加“按课程范围限定检索”——学生提问时可下拉选择指定课程，仅在该课程对应文档片段与 FAQ 中召回。
> 验收点：检索/召回 SQL 或向量过滤增加 course_id 条件；防止跨课程数据泄漏。

**What was built for CR-5A:** student rating (Helpful / Not helpful + optional comment) tied 1:1
to the Q&A record (`answer_feedback.query_history_id UNIQUE FK`); administrator anonymous feedback
statistics; **instructor Low-Satisfaction Questions page/API** (aggregated Not-helpful questions of
the instructor's own courses with counts, latest comment, suggested keywords and FAQ status); and
**one-click Convert to FAQ** opening a prefilled FAQ form (question, keywords, course, priority; the
instructor writes and reviews the official answer) saved through `POST /api/faqs`, with
normalised-question duplicate rejection (409) within the same scope.

**What was built for CR-5B:** the search course dropdown (grouped under the course's **document
category**) restricts retrieval to that course: candidate SQL adds `AND d.course_id = :courseId`
and FAQs are matched only when `faq.course.id == courseId`. General (course-less) FAQs are **not**
recalled under a course filter (corrected 22 December; see the correction note below). Unknown
course → `400 INVALID_COURSE_FILTER`. Additional course-scoped surfaces: history filter by course
and the strict Course FAQs page.

> **Correction history (honest).** On 21 December the change requests were known only by their
> titles. The first implementation lacked the CR-5A instructor Low-Satisfaction/convert flow and
> kept general FAQs visible under CR-5B course filters. An independent review on 22 December
> flagged the mismatch; the official document was read verbatim and both gaps were fixed, tested
> and documented the same day. Per-clause verification tables are in the CR records (§8):
> `docs/04-change-requests/CR-5A-answer-feedback.md`, `CR-5B-course-scoped-filtering.md`.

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
`docs/07-defence/04-architecture-and-database.md` §5); an editable draw.io version is
`docs/02-design/CourseQ-ERD.drawio` with a PNG preview `docs/02-design/CourseQ-ERD.png`;
column-level notes, referential actions,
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
error format. CR-5A adds ownership-checked feedback (403/404), anonymous admin statistics, the
instructor Low-Satisfaction Questions endpoint (`GET /api/instructor/low-satisfaction`, own courses
only) and duplicate-safe FAQ creation. CR-5B adds strict course scoping on passages and FAQs.

### 4.4 User interface

Sidebar layout per role: Student — Ask / Search, Course FAQs, Course Materials, My History;
Instructor — Dashboard, My Documents, FAQ Management, Knowledge Search; Admin — Dashboard, Users,
Categories, Courses, Document Repository, FAQ Management. Wireframes:
`docs/02-design/ui-wireframes.md`; real screenshots: `docs/screenshots/` (14 files).

---

## 5. Implementation

### 5.1 Backend (97 Java files, Spring Boot 4.2.1 / Java 27)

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
* **CR-5A (student + admin)** — `AnswerFeedback` entity, `AnswerFeedbackRepository`, `FeedbackDtos`,
  `HistoryService.submitFeedback` (ownership via `findOwned`, upsert on one row),
  `PUT /api/history/{id}/feedback`, `HistorySummary.feedbackHelpful`, `HistoryDetail.feedback`,
  and admin statistics `helpfulFeedbackCount`, `notHelpfulFeedbackCount`, `recentFeedback`.
* **CR-5A (instructor — official document)** — `LowSatisfactionDtos/Service/Controller`
  (`GET /api/instructor/low-satisfaction?courseId=`): aggregated questions with ≥ 1 Not-helpful
  rating for the instructor's own courses (admin: all courses + unfiltered questions; student 403;
  other course 403; unknown course 400); `FaqQuestionNormalizer` and `FaqService.requireUniqueQuestion`
  (409 `CONFLICT` on duplicate normalised question in the same scope, on create and update). The
  conversion reuses `POST /api/faqs` so ownership and validation rules apply.
* **CR-5B** — candidate SQL adds `AND d.course_id = :courseId` (FULLTEXT and LIKE);
  `FaqMatcher.match(analysis, courseId)` and `FaqService.listActive(courseId, …)` are **strict**
  (only that course's active FAQs; general FAQs excluded while a filter is active);
  `QueryHistoryRepository.findByUserIdAndCourseIdOrderByCreatedAtDesc` and
  `HistoryService.listMine(page, size, courseId)`; all course filters validate the course
  (`400 INVALID_COURSE_FILTER`).

### 5.2 Frontend (29 source files, Vue 3 + Element Plus)

`api/` (Axios instance + endpoint modules), `stores/auth.js`, `router/` (lazy routes +
`meta.roles` guard), `layouts/MainLayout.vue`, components (`HighlightText`, `PassageCard`,
`FaqAnswerCard`, `StatusTag`, `DocumentManagement`, `FaqManagement`), views (login, profile,
student search/history/courses/**Course FAQs**, instructor dashboard, admin dashboard/users/
categories/courses). CR-5A UI: feedback card on the search page, Feedback column and drawer block
in history, "Answer feedback" stat card and "Recent answer feedback" table on the admin dashboard,
and the **Low-Satisfaction Questions page** (`views/instructor/LowSatisfactionView.vue`,
`/low-satisfaction`, menu "Low Satisfaction" for instructors and administrators) with stat cards,
course filter and the **Convert to FAQ** dialog prefilled via `utils/faqPrefill.js` (question,
keywords, course, priority 10, active; official answer required; 409 duplicates shown inline).
CR-5B UI: "Filter by course" select in history; new `FaqBrowseView.vue` at `/faqs` with course and
keyword filters (strict: a chosen course shows only its FAQs); student menu item "Course FAQs";
the Ask / Search course dropdown now groups courses under their **document category** and explains
the strict filter.

### 5.3 Database migration and seed data

`database/init.sql` recreates the 9-table database with seeded accounts, categories, courses and
FAQs; `database/init-test.sql` creates the test database; `database/migrations/CR-5A_answer_feedback.sql`
upgrades an existing database (`CREATE TABLE IF NOT EXISTS`). The migration was applied to the
populated development database on 21 December 2026: the `answer_feedback` table was created, the
foreign-key count became 16, and the 4 previously uploaded documents were still present.

---

## 6. Testing and Verification

**Last full runs: 23 December 2026 (final development day, final verification on a freshly initialised database: backend 134, frontend 15, build success, browser E2E 28/28, 0 failures, 0 console errors). The previous full run was 22 December 2026 (evening) after the audit fixes, with identical results.**

| Suite | Command | Result |
|-------|---------|--------|
| Backend unit tests (JUnit 5 + Mockito) | `cd backend && mvn test` | **77 tests, 0 failures** (11 classes) |
| Backend integration tests (MockMvc + real MySQL `course_qa_test`) | same | **57 tests, 0 failures** (7 classes) |
| **Backend total** | | **134 tests, 0 failures, 0 errors, 0 skipped** (18 classes) |
| Frontend unit/component (Vitest + Vue Test Utils) | `cd frontend && npm test` | **15 tests, 0 failures** (4 files) |
| Production build | `cd frontend && npm run build` | success |
| Browser end-to-end (real Chrome via playwright-core) | `cd frontend && npm run test:e2e` | **28 checks passed**, 14 screenshots |
| Manual API edge cases (curl + mysql CLI) | see `docs/03-testing/test-plan-and-results.md` | MAN-01…MAN-26 executed and recorded (18 Dec); **MAN-27…MAN-35 executed 22 Dec after the audit fixes** (UTC seed, fresh `updatedAt` responses, strict scoping, unknown-course 400, Low-Satisfaction access + Convert, feedback validation, upload/search, regression) |

Integration test classes: `AuthSecurityIntegrationTest` (12), `DocumentIntegrationTest` (9),
`SearchAndHistoryIntegrationTest` (13), `FaqIntegrationTest` (8),
`AdminManagementIntegrationTest` (6), `FeedbackIntegrationTest` (4),
`LowSatisfactionIntegrationTest` (5 — added 22 Dec). The E2E run was executed on a freshly
initialised 9-table database and left 4 READY documents, 4 history entries, 2 feedback rows and
the converted FAQ #100 (course 4, DS310), all verified directly in MySQL afterwards.

**Final verification on 23 December 2026 (final development day):** `mysql -u root < database/init.sql`
was executed fresh (9 tables, 16 foreign keys; seeded FAQ 1 `created_at` matched `UTC_TIMESTAMP()`
= 2026-12-23 06:49:30 UTC), the backend was restarted and the Vite dev server was running. The suites
were executed again: backend **134 tests, 0 failures**, frontend **15 tests, 0 failures**, `npm run build`
success, Chrome E2E **28/28 checks passed** with **0 console errors** (14 screenshots recaptured with
23 Dec timestamps; 11 files updated in commit `c26a34b`). After the E2E run the database held 4 READY
documents, 18 chunks, 6 FAQs (incl. converted FAQ #100, course 4), 4 history entries and 2 feedback
rows. No new defects were found.

**Verification after the peer-testing fix (24 December 2026, early hours):** backend `mvn test` →
**134 tests, 0 failures**; `npm test` → **15 tests passed (4 files)**; `npm run build` success;
Chrome E2E on a freshly initialised database → **28/28 checks passed**, 0 console errors. The only
code change from peer testing was a validation rule on FAQ questions (defect in §8, commit `bfeb82e`).

**Real defects found by tests during development (all fixed):** Spring Boot `4.2.0.RELEASE` 404 →
used 4.2.1; `TaskExecutor` bean type startup failure; FAQ single-term threshold too strict; InnoDB
FULLTEXT rows invisible until commit (led to committed `course_qa_test` strategy); Hibernate
`TransientPropertyValueException` on document delete; `Set.copyOf` losing matched-term order;
several wrong test expectations corrected after inspecting real output; CSS uppercase assertion
and missing favicon in E2E; E2E screenshots with lingering toasts/dropdown (21 Dec); FAQ course
filter silently accepting unknown course ids (21 Dec); **the CR interpretation gap found by review
on 22 Dec** (missing instructor flow; general-FAQ leakage) and wrong expectations in the first
`LowSatisfactionIntegrationTest` draft. **Peer testing (23 Dec)** also found a real input-validation
defect: an FAQ question made only of punctuation (`????!!!!!`) was accepted — fixed with a content
pattern on `FaqRequest.question` and regression assertions (`bfeb82e`). Details:
`docs/07-defence/10-problems-and-resolutions.md` and `docs/06-report/ai-usage-log.md`.

---

## 7. Official Mid-Term Change Requests — Implementation Summary (verified 22 December 2026; final verification 23 December 2026)

| Item | CR-5A — Answer Feedback | CR-5B — Course-Scoped Filtering |
|------|-------------------------|--------------------------------|
| Official text | Students rate each Q&A result Helpful / Not helpful; instructors view "Low-Satisfaction Questions" and convert any into an official FAQ with one click; acceptance: feedback field tied to Q&A records, backend statistics filtering, prefilled convert-to-FAQ form saved to DB | Restrict search/Q&A to a specific course (or document category); only that course's document passages and FAQs are recalled; acceptance: `course_id` condition in retrieval SQL, prevent cross-course leakage |
| Record | `docs/04-change-requests/CR-5A-answer-feedback.md` (verification table §8) | `docs/04-change-requests/CR-5B-course-scoped-filtering.md` (verification table §8 + wording review §2) |
| Database | New table `answer_feedback` (`UNIQUE query_history_id` → feedback tied 1:1 to the Q&A record), 2 FKs (CASCADE), 3 indexes → 9 tables / 16 FKs; migration applied to populated DB; **no further schema change needed for the instructor view** | No schema change (reuses indexed `query_history.course_id`, `faqs.course_id`, `courses.category_id`) |
| Backend | Entity + repository + DTOs; `PUT /api/history/{id}/feedback`; `HistoryService.submitFeedback`; history list/detail fields; admin stats counts + recent 5 anonymous comments; **`GET /api/instructor/low-satisfaction` + `LowSatisfactionService` (own courses only, statistics, suggested keywords, FAQ status); `FaqQuestionNormalizer` + `FaqService.requireUniqueQuestion` (409 duplicates)** | `AND d.course_id = :courseId` in FULLTEXT/LIKE candidate SQL; **strict `FaqMatcher.match` (general FAQs excluded under a filter)**; **strict `FaqService.listActive`**; `HistoryService.listMine(page, size, courseId)`; `400 INVALID_COURSE_FILTER` everywhere |
| Frontend | Feedback card (search), Feedback column + drawer widget (history), admin feedback card + table, **Low-Satisfaction Questions page (`/low-satisfaction`, instructor + admin menu) with prefilled Convert-to-FAQ dialog and conversion status** | History "Filter by course"; Course FAQs page (`/faqs`, strict); **category-grouped search course dropdown with strict-filter hint** |
| Tests | `FeedbackIntegrationTest` (4), **`LowSatisfactionIntegrationTest` (5)**, **`FaqQuestionNormalizerTest` (4)**, **`faqPrefill.spec.js` (3)**; **11 E2E checks**; SHOT 05, 06, 10, **11–14** | `SearchAndHistoryIntegrationTest` (incl. **`courseFilterDoesNotRecallGeneralFaqs`**), `FaqIntegrationTest` (strict expectations), `FaqMatcherTest` (strict), `LowSatisfactionIntegrationTest` scope assertion; **5 E2E checks**; SHOT 09, 14 |
| Commits (21 Dec) | `3f0c568` (db) · `4da83e1` (backend) · `56d7398` (tests) · `0005714` (frontend) · `13a9533` (e2e) · docs commits | `4da83e1` · `55c483c` (fix) · `56d7398` · `0005714` · `13a9533` · docs commits |
| Commits (22 Dec — official verification) | `11816aa` (backend incl. strict CR-5B) · `be7f35a` (backend tests) · `bbe5571` (frontend) · `556295c` (e2e) · docs commits | `11816aa` · `be7f35a` · `bbe5571` · `556295c` · docs commits |
| Regression | All earlier tests unchanged and passing; full E2E 28/28 on a fresh DB (run three times on 22 Dec, incl. after the evening audit fixes; re-run on 23 Dec final verification: 134 backend, 15 frontend, 28/28 E2E, 0 console errors); 22 Dec audit added regression assertions to 4 existing test files (count still 134) for fresh `updatedAt` responses and UTC seed timestamps | Same |
| Audit fixes (22 Dec evening) | `saveAndFlush()` in six update services so responses carry the new `updatedAt` (`40fa7e6`); `SET time_zone = '+00:00'` in `database/init.sql` and `reset-test-data.sql` so seeded timestamps are UTC (`40fa7e6`); screenshots refreshed (`8be5640`) | Same |

---

## 8. Peer Testing (Day 8) — GENUINE EVIDENCE (completed 23 December 2026)

**Status: performed on the evening of Wednesday 23 December 2026** with classmate **Anthony Jay**
(GitHub `Anthony-Jay1`, project repository https://github.com/Anthony-Jay1/Topic-6) — ahead of the
rescheduled Thursday 24 December slot. Real GitHub Issues were filed in both directions and all
statements below come from the actual issues, timestamps and verification runs. Nothing was invented.

**Issues the student filed on the partner's repository (3, using the issue template):**

| Issue | Title | Area / severity | State |
|-------|-------|-----------------|-------|
| [#1](https://github.com/Anthony-Jay1/Topic-6/issues/1) | [Usability] Unsaved bonus application data is lost without warning | Usability · Low | Closed by partner (23 Dec 2026 23:08 CST) |
| [#2](https://github.com/Anthony-Jay1/Topic-6/issues/2) | [Usability] Missing supported file formats and upload size instructions | Usability · Low | Closed by partner (23 Dec 2026 23:08 CST) |
| [#3](https://github.com/Anthony-Jay1/Topic-6/issues/3) | [Validation] Negative category point cap silently changes to zero | Validation · Low (CR-6A) | Closed by partner (23 Dec 2026 23:08 CST) |

**Issues received on the CourseQ repository (3, reporter `Anthony-Jay1`, 23 Dec 2026 23:49–23:51 CST) and their resolution:**

| Issue | Title | Verification result | Action |
|-------|-------|---------------------|--------|
| [#1](https://github.com/Giftuju/Topic-5/issues/1) | [Authentication] Incorrect password is not handled properly | **Not reproducible.** `POST /api/auth/login` with `student1 / WrongPassword123` → HTTP 401 `UNAUTHORIZED`, message "Invalid username or password"; real Chrome stays on `/login` and shows the alert "Invalid username or password"; no token is issued — this matches the expected result (deny, stay on page, clear generic feedback). | Commented with evidence and closed as works-as-expected |
| [#2](https://github.com/Giftuju/Topic-5/issues/2) | [Ask / Search] Short technical abbreviations fail to retrieve relevant course materials | **Not reproducible with real course materials.** At test time CS301 held an unrelated PDF (the ChatGPT peer-testing prompt text) and the SE302 file; none contained SQL, PK, FK or 2NF. With the official `samples/valid/CS301_Lecture_Notes_Database_Systems.pdf` uploaded to CS301 and filtered by CS301: `SQL` → 1 passage (90.0), `2NF` → FAQ + 3 passages, `Primary key` → FAQ + 5 passages, `Foreign key` → FAQ + 5 passages, `Second normal form` → 2 passages; `PK`/`FK` → NO_RESULTS because those abbreviations occur 0 times in the material (it spells out primary key / foreign key). Synonym expansion beyond FAQ keywords is a known future enhancement. | Commented with evidence and closed as not reproducible |
| [#3](https://github.com/Giftuju/Topic-5/issues/3) | [FAQ Management] FAQ questions containing only punctuation can be saved | **Confirmed and fixed.** The tester's FAQ #101 with question `????!!!!!` existed in the database. Cause: `@NotBlank` accepted non-blank punctuation-only strings. Fix commit `bfeb82e`: `@Pattern(regexp = "(?s).*[\\p{L}\\p{N}].*", message = "Question must contain at least one letter or digit")` on `FaqRequest.question` (create + update). Regression assertions added to `FaqIntegrationTest.faqValidationRejectsMissingQuestionOrAnswer` (count stays 134). Live API → HTTP 400 `VALIDATION_FAILED` with that field message; real Chrome dialog shows the message and stays open; a valid question (`What is 2NF?`) is still accepted (201). | Commented with fix evidence and closed |

**Verification after the fix (24 December 2026, early hours):** backend `mvn test` → **134 tests,
0 failures**; `npm test` → **15 passed (4 files)**; `npm run build` success; real-Chrome E2E on a
freshly initialised database → **28/28 checks passed**, 0 console errors. Exact links, comments and
timestamps are recorded in `docs/05-peer-testing/00-peer-testing-plan.md` §4–§6.

**Honest notes on the peer-testing evidence:**
* All six GitHub issues used the template, but **no screenshot was attached** in any issue body;
  the student's three filed issues had the Actual Result filled, the three received issues left the
  Actual Result placeholder unfilled (the owner verified them). This is recorded plainly.
* Two of the three received issues were not reproducible: #1 describes behaviour that already
  works as expected, and #2 came from a test where the CS301 course did not contain those
  abbreviations (an unrelated PDF had been uploaded as the course document). Only #3 was a real
  product defect, and it was fixed with regression assertions.
* The session was held on the evening of Wednesday 23 December 2026 rather than the planned
  Thursday 24 December; the fix commit `bfeb82e` and this evidence were completed just after
  midnight (00:00–00:15 CST on 24 December 2026).

---

## 9. Project Management, Git History and AI Usage

* **Honest timeline:** real work started on **18 December 2026** (before that only the two
  instructor documents existed). Day 2 design and Day 5 MVP artefacts were therefore produced
  late; this is recorded in `docs/00-project-management/development-plan.md` and `daily-log.md`.
* **Real work days and commits (54 commits in total):**

| Date | Commits | Content |
|------|--------:|---------|
| 18 Dec 2026 | 17 (15 logical + merge) | Repository, docs, samples, database, backend modules, tests, frontend, test report, understanding package; first push |
| 19 Dec 2026 | 7 | Daily log, change-request template, peer-testing kit; four code-quality fixes (`HighlightService` order, security auto-config, repository cleanup, env-configurable search limits) |
| 21 Dec 2026 | 12 | Five extra edge-case tests; 17-slide deck; CR-5A + CR-5B first implementation (db, backend, tests, fix, frontend, E2E); documentation and defence-package updates (deck extended to 19 slides); GitHub sync record |
| 22 Dec 2026 | 11 | **Official Mid-Term Change document read verbatim:** CR-5A instructor Low-Satisfaction Questions + Convert-to-FAQ flow, strict CR-5B FAQ scoping, tests (134 backend, 15 frontend, 28 E2E), documentation and slide updates. **Evening audit:** `saveAndFlush` fresh `updatedAt` responses + UTC seed timestamps with regression assertions (`40fa7e6`), refreshed screenshots (`8be5640`), `AGENTS.md`, manual checks MAN-27…MAN-35, revised schedule docs |
| 23 Dec 2026 | 4 | **Final development day:** final verification on a freshly initialised database (backend 134, frontend 15, build success, Chrome E2E 28/28, 0 console errors), 14 screenshots refreshed (`c26a34b`); 9 tables / 16 foreign keys and UTC seed confirmed; final report completed incl. the required concise **AI Usage Log (a)–(d)** (§9.1) and corrected screenshot counts; defence package, slides, AGENTS.md, plan, traceability and test plan finalised; archives rebuilt; no peer-testing claim. **Evening:** final 23-slide PowerPoint deck (`slides/courseqa-defence-slides.pptx`, 16:9, speaker notes, annotated result page, ERD-style database diagram) added to the repository and slide references/docs updated |
| 24 Dec 2026 | 3 | **Peer-testing follow-up (early hours):** verified the 3 issues received on 23 Dec (#1 and #2 not reproducible; #3 confirmed and fixed in `bfeb82e` with validation pattern + regression assertions), re-ran backend 134 / frontend 15 / fresh-DB Chrome E2E 28/28, recorded the genuine peer-testing evidence in `docs/05-peer-testing/`, final report, test plan, defence package and glossaries, and updated the PowerPoint commit count. **Later on 24 Dec:** editable draw.io ERD added (`docs/02-design/CourseQ-ERD.drawio` + `CourseQ-ERD.png`, 9 tables / 16 foreign keys); counts updated to 54 commits / 232 tracked files |

* No commit was backdated, emptied or fabricated; timestamps are real. Remote:
  https://github.com/Giftuju/Topic-5 — pushed and confirmed in sync with `origin/main` after each
  work session (21 Dec: `8dc5bd7`, 35 commits; 22 Dec: 47 commits after the official-document
  corrections, the evening audit fixes and the documentation updates; 23 Dec: 50 commits after the
  final verification screenshots `c26a34b`, the final documentation and the defence/slides
  updates, then 51 commits after the final 23-slide PowerPoint deck was added with the slide
  reference updates; **24 Dec: 54 commits** after the peer-testing fix `bfeb82e`, the
  peer-testing evidence commit and the editable draw.io ERD commit).
* **AI usage:** Claude Code (Anthropic) was used as an assistant for code, tests and
  documentation throughout; all output was verified by real builds, tests and database queries.
  Real AI mistakes and how they were caught are listed in `docs/06-report/ai-usage-log.md`.
* **Daily log:** `docs/00-project-management/daily-log.md`.

### 9.1 AI Usage Log (concise section required by the Course Guidelines — 0.5–1 page)

**(a) Tools used.** Claude Code (Anthropic) was the only AI coding assistant used, throughout
18–24 December 2026. Its output was never accepted on trust: every change was reviewed in
`git diff`, built, tested and checked against the real database before commit. Full chronological
log: `docs/06-report/ai-usage-log.md`.

**(b) Modules that used AI assistance.** All layers, built under the student's direction: the
Spring Boot 4.2.1 backend (authentication/JWT (JSON Web Token) security, users, categories,
courses, upload validation/storage, PDF/DOCX/TXT/MD extraction, chunking, FULLTEXT (MySQL
full-text index) retrieval, ranking, highlighting, FAQ matching/management, history snapshots,
admin statistics, CR-5A feedback + instructor Low-Satisfaction → Convert-to-FAQ, CR-5B strict
course scoping); MySQL schema, seed and migration SQL (Structured Query Language); the Vue 3 +
Element Plus frontend; all automated tests (JUnit 5 unit/integration, Vitest, Playwright-core
real-Chrome E2E (end-to-end)); and the documentation, diagrams, slides and defence package.

**(c) Specific bugs or design flaws in AI-assisted work.** (i) Spring Boot 4 startup failure:
wrong `TaskExecutor` bean type. (ii) FAQ single-word rule too strict — recall threshold relaxed to
1/3, highest score kept. (iii) Integration tests initially relied on transaction rollback, but
InnoDB FULLTEXT only exposes rows after COMMIT — switched to a committed `course_qa_test` database
with reset scripts. (iv) Document deletion threw `TransientPropertyValueException` from stale
managed chunks — fixed with flush/clear and delete order. (v) Several AI-written test expectations
were wrong (word count, DOCX heading number, prefix highlights, ranker limit, matched-term order,
E2E uppercase text, missing favicon) — corrected after inspecting real output. (vi)
`GET /api/faqs?courseId=999999` silently returned 200 — added `400 INVALID_COURSE_FILTER` and a
test. (vii) **Requirement gap:** the 21 Dec change-request work used titles only, so the official
CR-5A instructor flow was missing and general FAQs leaked into CR-5B course-scoped results; after
an independent review on 22 Dec the Mid-Term Change document was read verbatim, the flow added and
scoping made strict, with per-clause verification tables. (viii) First-draft tests/E2E for that
flow had wrong expectations ("explain" is a stopword; the chosen question was seeded FAQ 1) and
needed an Element Plus selector fix and screenshot settle wait. (ix) **Evening audit (22 Dec)
found two defects the tests missed:** update responses returned stale `updatedAt` because `save()`
deferred `@PreUpdate` until after DTO (Data Transfer Object) mapping — fixed with
`saveAndFlush()` in six services; SQL-seeded rows used the local UTC+8 session time zone while
Hibernate writes UTC (Coordinated Universal Time) — fixed with `SET time_zone = '+00:00';` in both
SQL scripts.

**(d) How these were verified and fixed.** Each fix was followed by real runs: `mvn test`
(**134 tests, 0 failures**), `npm test` (**15 tests, 0 failures**), `npm run build`, a
fresh-database real-Chrome E2E run (**28/28 checks**, 0 console errors, 14 screenshots inspected),
live HTTP (HyperText Transfer Protocol) checks against the running backend and MySQL
(**MAN-01…MAN-26** on 18 Dec; **MAN-27…MAN-35** on 22 Dec), direct schema inspection
(`information_schema`: 9 tables, 16 foreign keys, UTC timestamps) and `git diff` review before
each logical commit. Regression assertions were added inside four existing integration tests for
the 22 Dec audit fixes. On **23 December (final development day)** the whole verification was
re-run on a freshly initialised database with identical results and no new defects. Problems 1–20:
`docs/07-defence/10-problems-and-resolutions.md`. The student remains responsible for every line
and continues studying before the defence on Friday 25 December.

---

## 10. Honest Limitations and Unverified Items

1. **Peer testing (Day 8)** was completed on the evening of Wednesday 23 December 2026 with
   classmate Anthony Jay (GitHub `Anthony-Jay1`, `Anthony-Jay1/Topic-6`): the student filed 3
   issues there (#1–#3, all closed by the partner) and received 3 issues on CourseQ (#1–#3).
   **Honest limitations of that evidence:** no screenshots were attached in any of the six GitHub
   issue bodies; two of the three received issues (#1 and #2) were verified not reproducible with
   evidence; only #3 was a real defect and was fixed (`bfeb82e`). The session was held on 23 Dec
   evening rather than the rescheduled 24 Dec; the fix/evidence were completed early on 24 Dec.
2. **Change requests:** the official Mid-Term Change document was read verbatim on 22 December
   and both CRs were corrected and verified clause-by-clause (CR records §8). The English CR-5B
   wording mentions "a specific course or document category"; the Chinese text and the acceptance
   point specify the course (`course_id`), so the implemented filter is course-level with the
   dropdown grouped by document category; no separate category-level filter parameter exists.
3. **Optional extensions not implemented:** LLM (Large Language Model) answer synthesis/RAG
   (Retrieval-Augmented Generation), vector database, Elasticsearch, SQLite FTS.
4. **No OCR:** scanned/image-only PDFs end in `FAILED` with a clear message.
5. **No stemming:** MySQL InnoDB FULLTEXT has no English stemmer; prefix wildcards and FAQ
   keywords compensate.
6. **Feedback / Low-Satisfaction Questions (CR-5A)** is a boolean rating with an optional comment;
   it does not change ranking automatically; the instructor converts a question deliberately by
   writing the official answer in the prefilled form (nothing is auto-generated); comments have no
   moderation beyond the 500-character limit; the list groups by normalised query text (paraphrases
   appear separately) and questions asked with "All courses" are visible to administrators only.
7. **Course-scoped filter (CR-5B)** applies to search (passages + FAQs, strict), the Course FAQs
   page (strict), the history filter (matches the course filter recorded at question time;
   "All courses" entries are never attributed to a course) and the Low-Satisfaction list; it is
   single-select.
8. **Manual API checks:** MAN-01…MAN-26 were executed on 18 December against the 8-table schema;
   the schema was re-checked after CR-5A (9 tables, 16 FKs) and MAN-27…MAN-35 were executed on
   22 December evening against the rebuilt backend and fresh 9-table database (UTC seed, fresh
   `updatedAt` responses, strict FAQ scoping, unknown-course 400, Low-Satisfaction access +
   Convert, feedback validation, upload/search, regression). MAN-01…25 were not re-run by curl on
   21/22 Dec; they are covered by the 134 automated tests and the 28-check E2E.
9. **A > 20 MB upload over HTTP** was not executed live; the limit is covered by a unit test
   with a lowered threshold and by configuration.
10. **E2E** was run on headless Google Chrome only; no load/performance testing beyond observed
    3–84 ms searches; no mobile-device testing.
11. **Milestones:** official Day 2/Day 5/Day 6 dates were not met in real time (the instructor
    documents give day numbers only, no calendar dates); Day 8 peer testing is planned for
    Thursday 24 December, Day 10 defence for Friday 25 December; timestamps are honest.
12. **Audit fixes (22 December evening):** two defects were found and fixed — update responses
    carried a stale `updatedAt` (`saveAndFlush` in six services) and SQL-seeded rows used local
    +08 time while Hibernate writes UTC (`SET time_zone = '+00:00'` in both scripts). Regression
    assertions were added to existing tests (count unchanged at 134).

## 11. Future Work

Admin feedback review filters and instructor-facing feedback hints; optional feedback-driven
FAQ suggestions; a validated course filter on the instructor management lists; optional LLM
answer synthesis built on top of the returned grounded passages; OCR for scanned PDFs; load
testing; deployment guide for a campus server.

---

## 12. Conclusion

CourseQ fulfils the Topic 5 requirements with a tested, secure, explainable full-stack
implementation. The official mid-term changes were implemented across the database (with a
migration for existing data), backend, frontend, tests and documentation, and — after reading the
instructor's Mid-Term Change document verbatim on 22 December — the CR-5A instructor
Low-Satisfaction/Convert-to-FAQ flow was completed and CR-5B course scoping was tightened to recall
only the selected course's passages and FAQs. A same-day evening audit fixed stale update-response
`updatedAt` timestamps and mixed local/UTC seed timestamps with regression assertions. The final
development day (23 December) re-ran the complete verification on a freshly initialised database
(134 backend tests, 15 frontend tests, build success, 28 browser checks, 0 failures), corrected two
documentation counts and added the concise AI Usage Log (§9.1). The project's evidence — 134
backend tests, 15 frontend tests, 28 browser checks, 14 screenshots, 35 manual checks (MAN-01…26 on
18 Dec, MAN-27…35 on 22 Dec), recorded defects and honest limitations — is real and reproducible.
Peer testing was then completed on the evening of 23 December 2026 with classmate Anthony Jay:
three issues were filed on `Anthony-Jay1/Topic-6` and three issues were received on CourseQ; two
were verified not reproducible and one genuine input-validation defect (punctuation-only FAQ
question) was fixed in commit `bfeb82e` with regression assertions and re-verified (backend 134,
frontend 15, fresh-database Chrome E2E 28/28). The only remaining obligation is the student's own
defence preparation for Friday 25 December; the archives were rebuilt at the final commit
(54 commits across 18–24 December).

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
cd backend && mvn test                     # 134 tests, 0 failures
mvn spring-boot:run                        # http://localhost:8080
cd ../frontend && npm install && npm test  # 15 tests
npm run dev                                # http://localhost:5173
npm run test:e2e                           # 28 checks (fresh course_qa + both servers running)
```

Upgrade an existing database instead of recreating it:
`mysql -u root < database/migrations/CR-5A_answer_feedback.sql`.

## Appendix C — Documentation index

| Topic | File |
|-------|------|
| Requirements and traceability | `docs/01-requirements/requirements-analysis.md`, `requirement-traceability-matrix.md` |
| Architecture, database, workflows, wireframes, API, editable ERD (draw.io + PNG preview) | `docs/02-design/` (7 files) |
| Test plan and results | `docs/03-testing/test-plan-and-results.md` |
| Change request records | `docs/04-change-requests/CR-5A-answer-feedback.md`, `CR-5B-course-scoped-filtering.md` |
| Peer-testing plan and trackers | `docs/05-peer-testing/` |
| Working notes for AI assistants/developers | `AGENTS.md` |
| AI usage log and this report material (incl. §9.1 concise AI Usage Log (a)–(d)) | `docs/06-report/ai-usage-log.md`, `final-project-report.md` |
| Defence package (overview, code reference, 130 Q&A, 24 exercises, demo script, glossary) | `docs/07-defence/` (15 files) |
| Presentation slides (final **23-slide PowerPoint deck**) and guide | `slides/courseqa-defence-slides.pptx`, `slides/README.md` (earlier 19-slide HTML preview: `slides/courseqa-defence-slides.html`) |
| Real screenshots (14) | `docs/screenshots/` |
| Daily log and plan | `docs/00-project-management/daily-log.md`, `development-plan.md` |
| Setup, accounts, API, security summary | `README.md` |
