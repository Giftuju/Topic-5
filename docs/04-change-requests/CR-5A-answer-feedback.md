# CR-5A — Answer Feedback (instructor mid-term change request)

**Status:** ✅ **Implemented, tested, documented and verified against the official Mid-Term Change
document** — first implementation 21 December 2026 (student feedback + admin statistics); instructor
"Low-Satisfaction Questions → Convert to official FAQ" flow added and the whole requirement
re-verified **22 December 2026**. Every official clause has evidence — see §8.

**Official rule (Course Guidelines §3):** the instructor announces 1–2 realistic requirement
changes on Day 6; the database, backend and frontend must be updated accordingly by Day 8, without
breaking existing functionality (15 % of the final grade).

---

## 1. The change request — verbatim from the instructor's document

Source: instructor **Mid-Term Change document** (`Mid-Term Change.docx`, 《软件项目实训》中途需求变更),
**Topic 5 — 智能课程资料问答与知识检索系统** row, read verbatim on **22 December 2026**:

> **CR-5A**
> **EN:** Add "Answer Feedback (Helpful / Not Helpful)": students can rate each Q&A result;
> instructors can view a list of "Low-Satisfaction Questions" in the backend and convert any of them
> into an official FAQ entry with one click.
> **中文：** 增加"回答有用/无用评价"——学生可对问答结果点踩/点赞；教师后台查看"低满意度问题"列表，并支持一键转为官方 FAQ。
> **涉及联动与验收点：** 问答记录表加反馈字段；后台统计过滤；一键转 FAQ 表单预填并入库。

**Translation of the acceptance points:** feedback linked to the Q&A record table; backend
statistics filtering; one-click convert-to-FAQ with a prefilled form saved to the database.

> **History of this record (honest).** On 21 December the change requests were known only by the
> titles "Answer Feedback" / "Course-Scoped Filtering" (relayed in the student's deadline brief).
> The 21 December implementation covered the student rating and administrator statistics but
> **missed the instructor-side "Low-Satisfaction Questions → Convert to FAQ" flow** which the
> official document explicitly requires. An independent review on 22 December flagged the mismatch;
> the document was then read verbatim and the missing instructor functionality was implemented the
> same day. §8 lists each official clause and its evidence.

## 2. Requirement analysis

| Question | Answer |
|----------|--------|
| Which requirement does this change touch? | Extends the student question-answering workflow (F/R-4 search, F/R-6 query history), the FAQ workflow (F/R-5) and administrator/instructor analytics (F/R-7). Adds **CR-5A-01…10** in `requirements-analysis.md`. |
| New feature, modification or removal? | **New feature** that extends existing features; nothing removed or weakened. |
| Affected roles | **STUDENT** (gives/changes a rating on own history entries), **INSTRUCTOR** (views Low-Satisfaction Questions for own courses; converts a question into an official FAQ through a prefilled form), **ADMIN** (anonymous feedback statistics; can also view Low-Satisfaction Questions for all courses + unscoped questions and convert them). |
| Acceptance criteria (from the official document) | **A.** Students can rate each Q&A result Helpful / Not helpful (with optional comment). **B.** Feedback is tied to the Q&A record (问答记录表加反馈字段). **C.** Instructors can view a "Low-Satisfaction Questions" list in the backend, with statistics and filtering (后台统计过滤). **D.** Any listed question can be converted into an official FAQ entry with one click: a prefilled FAQ form is opened, reviewed and saved to the database (一键转 FAQ 表单预填并入库). **E.** Instructor course ownership/access rules are enforced. **F.** Validation and duplicate handling. |
| Interpretation choices | One rating per history entry (upsert), optional 500-character comment. "Low-Satisfaction Questions" = student questions whose answer received at least one **Not helpful** rating, aggregated by course + normalised query (counts of Not helpful and Helpful, latest comment, last feedback time). An instructor only sees questions asked with **one of their own courses** selected (unfiltered "All courses" questions could belong to any course, so they are visible to ADMIN only). The "one-click convert" opens a prefilled FAQ form (question, keywords, course, priority) where the instructor writes the official answer and saves through the normal `POST /api/faqs` endpoint — the existing ownership and validation rules apply, plus duplicate rejection. |
| Ambiguities resolved | (1) Whether general FAQs count for "each Q&A result" — yes, students can rate any search result. (2) Whether Low-Satisfaction Questions should include helpful-only questions — no, the list is defined by Not-helpful feedback. (3) Whether "form prefilled" implies the answer is prefilled — the question, keywords, course and priority are prefilled; the answer is deliberately **not** prefilled because the official standard answer must be written and reviewed by the instructor before it is saved. |
| Estimated effort | ≈ 1.5 working days in total (21 Dec student/admin part; 22 Dec instructor part, tests, docs). |

## 3. Impact analysis

### 3.1 Database

- [x] New table `answer_feedback` (21 Dec, migration `database/migrations/CR-5A_answer_feedback.sql`):
      one optional rating per `query_history` row (`UNIQUE query_history_id`), `helpful TINYINT(1)`,
      `comment VARCHAR(500)`, timestamps, two `ON DELETE CASCADE` foreign keys → **9 tables,
      16 foreign keys**, indexes `uk_feedback_history`, `idx_feedback_user`, `idx_feedback_helpful`.
      This satisfies "问答记录表加反馈字段": the feedback is linked 1:1 to the Q&A record
      (`query_history`) through a unique foreign key instead of a column on the same table — the
      normalised form of "the Q&A record has its feedback". `query_history.course_id` +
      `normalized_query` (already indexed) drive the Low-Satisfaction aggregation and filtering; no
      further schema change was needed for the instructor view.
- [x] `database/init.sql` (9 tables) and `database/init-test.sql` updated on 21 Dec; executed from
      scratch on 22 Dec for the E2E run.
- [x] `backend/src/test/resources/db/reset-test-data.sql` deletes `answer_feedback` first.
- [x] Migration applied to the populated development database on 21 Dec (4 documents kept,
      foreign-key count 16).
- [x] JPA entities validated at startup (`ddl-auto: validate`): `AnswerFeedback`.

### 3.2 Backend

**Student + admin part (21 Dec 2026):**
- `knowledge/AnswerFeedback.java`, `AnswerFeedbackRepository.java` (+ `findAllWithHistoryAndCourse`
  for the instructor view, added 22 Dec), `FeedbackDtos.java`.
- `HistoryService.submitFeedback` (ownership → 404/403, upsert on one row), history list
  `feedbackHelpful`, history detail `feedback`.
- `HistoryController`: `PUT /api/history/{id}/feedback`.
- `AdminDtos.RecentFeedback` + `AdminStatsService`: `helpfulFeedbackCount`,
  `notHelpfulFeedbackCount`, anonymous `recentFeedback` (5 latest).

**Instructor part (22 Dec 2026 — the correction):**
- `knowledge/LowSatisfactionDtos.java` — `LowSatisfactionReport(totalQuestions, totalNotHelpful,
  totalHelpful, items)` and `LowSatisfactionItem(courseId, courseCode, courseName, queryText,
  normalizedQuery, suggestedKeywords, notHelpfulCount, helpfulCount, lastFeedbackAt,
  latestComment, faqExists, faqId, faqQuestion, faqActive)` — no student identity.
- `knowledge/LowSatisfactionService.java` — loads all feedback with history + course
  (`AnswerFeedbackRepository.findAllWithHistoryAndCourse`), enforces scope, groups by
  (course, normalised query), keeps groups with ≥ 1 Not-helpful rating, computes statistics, the
  latest non-blank Not-helpful comment, prefilled keywords (normalised content terms) and whether
  an official FAQ with the same normalised question already exists in the same scope. Sort order:
  most Not-helpful first, then most recent feedback, then question. **Scope rules:** INSTRUCTOR —
  only entries whose recorded `course_id` is one of their own courses; another instructor's
  `courseId` → 403 `FORBIDDEN`; unknown course → 400 `INVALID_COURSE_FILTER`; entries asked with
  "All courses" (`course_id IS NULL`) are visible to ADMIN only. ADMIN — all courses and unfiltered
  entries. STUDENT — 403.
- `knowledge/LowSatisfactionController.java` — `GET /api/instructor/low-satisfaction?courseId=`
  with `@PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")`.
- `faq/FaqQuestionNormalizer.java` — canonical question key (NFKC, lower-case, punctuation and
  repeated spaces collapsed) used for duplicate detection and the `faqExists` flag.
- `faq/FaqService.java` — `requireUniqueQuestion(...)` in `create` and `update`: creating or
  editing an FAQ whose normalised question equals another FAQ's question in the **same scope**
  (same course, or general for admins) → **409 `CONFLICT`** naming the existing FAQ
  (`An FAQ with this question already exists for this course (FAQ #1)`); the same question in
  another course is allowed; editing an FAQ without changing its (normalised) question is allowed;
  moving an FAQ into a course where the question already exists is rejected; inactive FAQs also
  block duplicates (they can be re-activated). The conversion reuses `POST /api/faqs`, so all
  ownership (`resolveCourse`: instructor must own the course; only admins may create general FAQs)
  and validation rules (`@NotBlank` question/answer, `@Size` limits, priority 0–1000) apply.

### 3.3 Frontend

- `frontend/src/api/index.js`: `historyApi.submitFeedback`, `lowSatisfactionApi.list`.
- `views/student/StudentSearchView.vue`: "Was this answer helpful?" card (Helpful / Not helpful,
  optional comment ≤ 500, saved state, Change feedback).
- `views/student/HistoryView.vue`: Feedback column + drawer feedback block + "Filter by course".
- `views/admin/AdminDashboard.vue`: "Answer feedback" stat card + "Recent answer feedback" table.
- **`views/instructor/LowSatisfactionView.vue`** (new, 22 Dec; route `/low-satisfaction`,
  `meta.roles: ['INSTRUCTOR', 'ADMIN']`; menu item **Low Satisfaction** for instructors and
  administrators): header, stat cards (low-satisfaction questions; Not-helpful ratings vs helpful
  ratings on the same questions), course filter (`All my courses` for instructors), table
  (question + student comment, course, ratings tags, last feedback, Official FAQ status) and an
  action button: **Convert to FAQ** (or "Open FAQ Management" when the FAQ already exists).
- **Convert to FAQ dialog** (in the same view): prefilled from the item via
  `utils/faqPrefill.js` — question (editable), **empty official answer** (required), keywords
  (normalised search terms, editable), course (prefilled to the recorded course; administrators
  can change it or choose General), priority (10), active (true), optional linked material;
  the dialog explains how many "Not helpful" ratings the question received. Client validation
  requires question + answer; server errors (including 409 duplicates) are shown inside the dialog.
  On success: toast, list reloads, the row shows `FAQ #<id>` and switches to
  "Open FAQ Management".
- `utils/faqPrefill.js` (new pure helper) + `tests/faqPrefill.spec.js` (3 Vitest tests).
- `router/index.js`, `layouts/MainLayout.vue`: `/low-satisfaction` route and menu entries.

### 3.4 Tests added / updated

- `LowSatisfactionIntegrationTest` (**5 integration tests**, new 22 Dec):
  1. `instructorsSeeOnlyNotHelpfulQuestionsOfTheirOwnCoursesWithStatistics` — aggregation
     (2 Not helpful + 1 helpful on the same question → one item with counts, latest comment,
     suggested keywords), helpful-only questions excluded, instructor1 sees only CS301,
     instructor2 sees only CS305, course filter, admin sees all incl. the unfiltered question,
     no student identity in the JSON.
  2. `lowSatisfactionAccessIsRestrictedToOwnCoursesAndStaffRoles` — student 403, no token 401,
     other instructor's course 403, unknown course 400 `INVALID_COURSE_FILTER` (instructor and
     admin), admin course filter works, empty for a course without questions.
  3. `convertingAQuestionCreatesAnOfficialFaqAndIsShownInListAndSearch` — rating → list shows
     `faqExists=false` → POST /api/faqs (the prefilled form payload) → list shows `faqExists=true`
     + `faqId` + `faqQuestion` → the new FAQ is recalled for the same question with the matching
     course filter → it is **not** recalled under another course filter.
  4. `duplicateFaqQuestionsAreRejectedWithinTheSameScopeButAllowedInAnotherCourse` — same
     course/case-punctuation variant → 409 naming the existing FAQ; seeded FAQ 1 duplicate → 409;
     general FAQ duplicate → 409; other course → 201.
  5. `updatingAnFaqToADuplicateQuestionIsRejectedWhileKeepingItsOwnQuestionIsAllowed` — PUT to an
     existing question → 409; PUT keeping own question (re-capitalised) → 200; move into a course
     with the same question → 409.
- `faq/FaqQuestionNormalizerTest` (**4 unit tests**, new 22 Dec).
- `FeedbackIntegrationTest` (4, unchanged, still passing) — student feedback, ownership,
  validation, cascade, admin counts + privacy.
- `frontend/tests/faqPrefill.spec.js` (3 Vitest tests).
- `frontend/tests/e2e/smoke.e2e.mjs` — **7 new browser checks** (instructor sees the Not-helpful
  question of their own course with statistics and comment; Convert to FAQ opens the prefilled
  form; the form requires a reviewed answer; saving marks the question as converted; another
  instructor does not see it; the converted FAQ answers the question in student course-scoped
  search; the admin can open the page and see the converted FAQ). Total E2E: **28 checks**,
  **14 screenshots** (`11-instructor-low-satisfaction.png`, `12-convert-faq-dialog.png`,
  `13-low-satisfaction-converted.png`, `14-student-converted-faq.png` are new).
- Manual API notes: the functional checks above are automated; no separate manual curl list was recorded
  for CR-5A beyond the E2E and integration runs.

### 3.5 Documentation

- [x] `docs/01-requirements/requirements-analysis.md` — CR-5A-01…10 (incl. the instructor
      requirement) + official-clause verification table.
- [x] `docs/01-requirements/requirement-traceability-matrix.md` — CR-5A row updated.
- [x] `docs/02-design/database-design.md`, `api-specification.md`, `workflows.md`,
      `ui-wireframes.md`, `system-architecture.md`.
- [x] `README.md`, `docs/03-testing/test-plan-and-results.md`,
      `docs/06-report/final-project-report.md`, `docs/06-report/ai-usage-log.md`,
      `docs/00-project-management/daily-log.md`, `development-plan.md`.
- [x] `docs/07-defence/*` (README, 01, 02, 07, 08, 09, 10, 11, 12, 13, 14), glossaries, slides.
- [x] This change record.

## 4. Implementation plan and result

| Step | Layer | Files touched | Commit | Status |
|------|-------|---------------|--------|--------|
| 1 | DB (21 Dec) | `init.sql`, `init-test.sql`, `migrations/CR-5A_answer_feedback.sql`, `reset-test-data.sql` | `3f0c568` feat(db): add answer_feedback table for CR-5A with migration script | ✅ |
| 2 | Backend (21 Dec) | `AnswerFeedback`, `AnswerFeedbackRepository`, `FeedbackDtos`, `HistoryDtos`, `HistoryService`, `HistoryController`, `AdminDtos`, `AdminStatsService` | `4da83e1` feat(backend): CR-5A answer feedback and CR-5B course-scoped history filter | ✅ |
| 3 | Backend tests (21 Dec) | `FeedbackIntegrationTest` | `56d7398` test(backend): add FeedbackIntegrationTest and CR-5B scoping tests | ✅ |
| 4 | Frontend (21 Dec) | `api/index.js`, `StudentSearchView.vue`, `HistoryView.vue`, `AdminDashboard.vue` | `0005714` feat(frontend): CR-5A answer feedback UI and CR-5B course-scoped views | ✅ |
| 5 | E2E (21 Dec) | `smoke.e2e.mjs`, screenshots | `13a9533` test(frontend): extend browser E2E to 21 checks and refresh screenshots | ✅ |
| 6 | Docs (21 Dec) | CR records, requirements, design, test plan, README, AI log, defence package, slides | `91eef3e`, `8dc5bd7`, `ee1227c` | ✅ |
| 7 | **Backend (22 Dec): instructor view, convert flow, duplicate handling, normaliser** | `LowSatisfactionDtos`, `LowSatisfactionService`, `LowSatisfactionController`, `FaqQuestionNormalizer`, `FaqService`, `AnswerFeedbackRepository` | `11816aa` feat(backend): complete CR-5A instructor flow and strict CR-5B FAQ scoping | ✅ |
| 8 | **Backend tests (22 Dec)** | `LowSatisfactionIntegrationTest`, `FaqQuestionNormalizerTest` | `be7f35a` test(backend): cover low-satisfaction retrieval, FAQ conversion, duplicates and strict scoping | ✅ |
| 9 | **Frontend (22 Dec)** | `LowSatisfactionView.vue`, `faqPrefill.js`, `faqPrefill.spec.js`, `api/index.js`, `router/index.js`, `MainLayout.vue` | `bbe5571` feat(frontend): Low-Satisfaction Questions page with prefilled Convert-to-FAQ (CR-5A), strict CR-5B wording | ✅ |
| 10 | **E2E (22 Dec)** | `smoke.e2e.mjs`, screenshots 11–14 + refreshed | `556295c` test(frontend): E2E covers CR-5A instructor conversion and strict CR-5B scoping (28 checks) | ✅ |
| 11 | **Docs (22 Dec)** | this record + documents listed in §3.5 | `docs: verify and correct CR-5A/CR-5B against the official Mid-Term Change document`, `docs(defence): update package and slides for the completed CR-5A/CR-5B` | ✅ |

## 5. Migration SQL (for an existing database)

File: `database/migrations/CR-5A_answer_feedback.sql` (identical DDL inside `init.sql`).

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

Verification on the populated development database (21 Dec 2026): table present, 16 foreign keys,
the 4 already-uploaded documents still present. No further migration was needed on 22 Dec for the
instructor view (it reads `answer_feedback`, `query_history`, `courses` and `faqs`).

**Example query used by the instructor view** (aggregation is performed in
`LowSatisfactionService` after one fetch with JOIN FETCH; the equivalent SQL is):

```sql
-- Not-helpful questions per course + normalised query, with counts
SELECT h.course_id, h.normalized_query,
       SUM(CASE WHEN f.helpful = 0 THEN 1 ELSE 0 END) AS not_helpful,
       SUM(CASE WHEN f.helpful = 1 THEN 1 ELSE 0 END) AS helpful,
       MAX(f.updated_at) AS last_feedback_at
FROM answer_feedback f
JOIN query_history h ON h.id = f.query_history_id
GROUP BY h.course_id, h.normalized_query
HAVING not_helpful > 0
ORDER BY not_helpful DESC, last_feedback_at DESC;
```

## 6. Regression checklist — actual results (22 December 2026)

- [x] Fresh databases: `mysql -u root < database/init.sql` (9 tables, 16 foreign keys) and
      `init-test.sql` executed without errors.
- [x] Backend: `mvn test` → **Tests run: 134, Failures: 0, Errors: 0, Skipped: 0** — 77 unit +
      57 integration, 18 test classes (previous 124 tests all still pass, plus 10 new).
- [x] Frontend: `npm test` → **15 passed (4 files)**; `npm run build` succeeds.
- [x] Browser E2E: `npm run test:e2e` on a freshly initialised database and restarted backend →
      **28 checks passed**, no console errors, 14 screenshots. The run was executed twice (the
      first attempt exposed a test-selector issue for Element Plus inputs and screenshot animation
      timing; both were fixed in the script, not by weakening checks).
- [x] Existing student feedback and admin analytics unchanged and passing
      (`FeedbackIntegrationTest` 4/4, `AdminManagementIntegrationTest` 6/6, E2E feedback checks).
- [x] Database rows inspected after the E2E run: `faqs` gained FAQ #100
      (`course_id=4`, question "What is the capital of France?", priority 10, active 1);
      `query_history` shows the follow-up search matched it (`faq_match_count=1`); the two
      feedback rows are intact.
- [x] `git status` clean, commits pushed to GitHub.

## 7. Completion summary

| Item | Result |
|------|--------|
| Change request implemented as stated in the official document? | **Yes — all clauses verified, see §8** |
| Database, backend, frontend, tests, docs updated? | Yes |
| Backend tests | **134 / 134 passing** (77 unit + 57 integration, 18 classes) |
| Frontend tests | **15 / 15 passing** (4 files) |
| E2E checks | **28 / 28 passing** (7 checks added on 22 Dec for the official instructor flow) |
| Regression verified | Yes — all 124 earlier tests unchanged and passing; E2E re-run on fresh DB |
| Known limitations | A "Not helpful" rating does not automatically change ranking or create an FAQ — the instructor converts it deliberately after reviewing the prefilled form; comments have no moderation beyond the 500-character limit (rendered escaped); Low-Satisfaction Questions are grouped by normalised query text, so two paraphrases of the same question appear as separate rows; questions asked with "All courses" are visible to administrators only (not attributable to an instructor's course) |

## 8. Official requirement verification checklist (22 December 2026)

Every clause of the official CR-5A text, checked against the real implementation and evidence:

| # | Official clause (verbatim / translated) | How it is satisfied | Evidence |
|---|------------------------------------------|---------------------|----------|
| 1 | **"students can rate each Q&A result"** / 学生可对问答结果点踩/点赞 | `PUT /api/history/{id}/feedback` on every saved Q&A result; Helpful / Not helpful + optional comment; changeable | `FeedbackIntegrationTest` (4); E2E checks "rate an answer as helpful…", "mark an answer as not helpful"; SHOT 05, 06 |
| 2 | **"问答记录表加反馈字段"** (feedback field on the Q&A record) | `answer_feedback` table with `UNIQUE query_history_id` FK → one feedback row per `query_history` (Q&A) record; `helpful`, `comment`, timestamps | `database/init.sql`, migration `CR-5A_answer_feedback.sql`; FK count 16; SHOT 06/10 |
| 3 | **"instructors can view a list of 'Low-Satisfaction Questions' in the backend"** / 教师后台查看"低满意度问题"列表 | New instructor page **Low-Satisfaction Questions** (`/low-satisfaction`, menu "Low Satisfaction") backed by `GET /api/instructor/low-satisfaction`, listing every question with ≥ 1 Not-helpful rating | `LowSatisfactionIntegrationTest` tests 1–2; E2E check "instructor sees the Not-helpful question…"; SHOT 11 |
| 4 | **"后台统计过滤"** (backend statistics filtering) | Backend aggregates per (course, normalised query): `notHelpfulCount`, `helpfulCount`, totals (`totalQuestions`, `totalNotHelpful`, `totalHelpful`), `latestComment`, `lastFeedbackAt`; optional `courseId` filter validated in the service; sorted by most Not-helpful then most recent | `LowSatisfactionIntegrationTest` test 1 (counts 2 not helpful / 1 helpful, comment, keywords, course filter, admin all); SHOT 11 |
| 5 | **Instructor course ownership and access restrictions** (from the review; implied by "instructors… in the backend") | INSTRUCTOR sees only questions recorded with their own courses; another course → 403; unknown course → 400 `INVALID_COURSE_FILTER`; student → 403; ADMIN sees all courses + unfiltered questions; no student identity in responses | `LowSatisfactionIntegrationTest` tests 1–2; E2E check "Low-Satisfaction list is restricted to the instructor's own courses"; SHOT 11/13 |
| 6 | **"convert any of them into an official FAQ entry with one click"** / 支持一键转为官方 FAQ | Each row has a **Convert to FAQ** button that opens the FAQ creation dialog prefilled from that question; after saving, the row shows the new FAQ number and the question becomes an official (active) FAQ | `LowSatisfactionIntegrationTest` test 3; E2E checks "Convert to FAQ opens a form prefilled…", "saved as an official FAQ and marked as converted"; SHOT 12, 13 |
| 7 | **"一键转 FAQ 表单预填并入库"** (prefilled FAQ form saved to the database) | Prefill: question, keywords (normalised search terms), course, priority 10, active; official answer required (validation) and written by the instructor; saved through `POST /api/faqs` → row inserted into `faqs` | `faqPrefill.spec.js` (3); E2E "requires a reviewed official answer" + DB row FAQ #100; `LowSatisfactionIntegrationTest` test 3 |
| 8 | **Appropriate validation and duplicate handling** (review item) | Bean Validation (question ≤ 500, answer required ≤ 20000, keywords ≤ 500, priority 0–1000); ownership rule (`resolveCourse`); `FaqQuestionNormalizer` + `requireUniqueQuestion` in `FaqService.create/update` → 409 `CONFLICT` naming the existing FAQ for a duplicate in the same scope; other course allowed; self-edit allowed; list shows `faqExists`/`faqId`/`faqActive` | `LowSatisfactionIntegrationTest` tests 4–5; `FaqQuestionNormalizerTest` (4); E2E "requires a reviewed official answer" |
| 9 | **"Preserve the existing student feedback and administrator analytics"** (review requirement) | Student rating, history feedback display/change and admin `helpfulFeedbackCount` / `notHelpfulFeedbackCount` / `recentFeedback` untouched | `FeedbackIntegrationTest` 4/4; `AdminManagementIntegrationTest` 6/6; E2E "admin dashboard reflects the feedback…"; SHOT 10 |
| 10 | **Converted answer actually helps students** | The new FAQ is matched by `FaqMatcher` for the same question and returned as the prioritised standard answer (and, per CR-5B, only when the course filter matches its course) | `LowSatisfactionIntegrationTest` test 3; E2E "the converted official FAQ is returned to students in course-scoped search"; SHOT 14; real DB row `faq_match_count=1` |
