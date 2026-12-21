# CR-5B — Course-Scoped Filtering (instructor mid-term change request)

**Status:** ✅ **Implemented, tested, documented and verified against the official Mid-Term Change
document** — first implementation 21 December 2026; **corrected and re-verified 22 December 2026**
(every official clause has evidence — see §8).

---

## 1. The change request — verbatim from the instructor's document

Source: instructor **Mid-Term Change document** (`Mid-Term Change.docx`, 《软件项目实训》中途需求变更),
**Topic 5 — 智能课程资料问答与知识检索系统** row, read verbatim on **22 December 2026**:

> **CR-5B**
> **EN:** Add "Course-Scoped Filtering": students can restrict search/Q&A to a specific course or
> document category instead of searching the entire repository.
> **中文：** 增加"按课程范围限定检索"——学生提问时可下拉选择指定课程，仅在该课程对应文档片段与 FAQ 中召回。
> **涉及联动与验收点：** 检索/召回 SQL 或向量过滤增加 course_id 条件；防止跨课程数据泄漏。

**Translation of the acceptance points:** the retrieval/recall SQL (or vector filter) adds a
`course_id` condition; cross-course data leakage is prevented.

> **History of this record (honest).** On 21 December the change requests were known only by their
> titles. The 21 December implementation filtered passages strictly by `course_id` but deliberately
> kept **general (course-less) FAQs** in course-filtered results and in the course-filtered FAQ
> list ("general FAQs stay visible for every course"). After reading the official document
> verbatim on 22 December that rule was judged **not compliant** with "仅在该课程对应文档片段与
> FAQ 中召回" (recall only that course's document passages and FAQs) and with the anti-leakage
> acceptance point. On 22 December `FaqMatcher` and `FaqService.listActive` were changed so that
> an active course filter recalls **only FAQs whose `course_id` equals the selected course**;
> general FAQs are recalled only when no course filter is used. Tests, E2E, screenshots and
> documentation were updated accordingly. §8 lists each official clause and its evidence.

## 2. Review of the official wording (22 December 2026)

| Official phrase | Reading | Implementation |
|-----------------|---------|----------------|
| EN: *"restrict search/Q&A to a specific course **or document category**"* | The English sentence allows a course **or** a document category as the scoping unit. | In CourseQ the document hierarchy is **document → course → course category** (`course_documents.course_id`, `courses.category_id`). The official Chinese wording (指定课程 — "a specified course") and the official acceptance point (`检索/召回 SQL … 增加 course_id 条件`) both name the **course** as the scoping unit, so the filter parameter is `courseId` and the SQL condition is `d.course_id = :courseId`. To make the document-category grouping visible, the Ask / Search course dropdown groups courses **under their document category heading** (e.g. *Computer Science* → CS301, CS305; *Software Engineering* → SE302; *Data Science* → DS310). Category-level filtering is not a separate parameter because the acceptance criterion explicitly requires the `course_id` condition. |
| CN: *"学生提问时可下拉选择指定课程"* (students choose a course in a dropdown when asking) | A dropdown on the Ask / Search page, optional ("All courses" = no filter). | `StudentSearchView.vue` — grouped `el-select` bound to `courseId`, sent in `POST /api/search { query, courseId }`. |
| CN: *"仅在该课程对应文档片段与 FAQ 中召回"* (recall only that course's document passages and FAQs) | **Strict**: both passages **and** FAQs must belong to the selected course. | Passages: native FULLTEXT/LIKE candidate queries add `AND d.course_id = :courseId` and only READY documents qualify. FAQs: `FaqMatcher.match(analysis, courseId)` now skips every FAQ whose `course` is null or differs from `courseId`; `FaqService.listActive(courseId, …)` returns only that course's active FAQs. **Corrected 22 Dec** (general FAQs were previously kept). |
| Acceptance: *"检索/召回 SQL 或向量过滤增加 course_id 条件"* | The retrieval SQL must contain the `course_id` condition. | `KnowledgeChunkRepository` queries `findFullTextCandidatesByCourse` / `findLikeCandidatesByCourse` contain `AND d.course_id = :courseId`; FAQ scope predicate compares `faq.getCourse().getId()` with `courseId`; history filter uses `WHERE user_id = ? AND course_id = ?`. |
| Acceptance: *"防止跨课程数据泄漏"* | No passages, FAQs or history rows from another scope may appear; no leakage of other students' data. | Course filter excludes other courses' passages and FAQs **and** general FAQs; `SearchService` validates the course exists (`400 INVALID_COURSE_FILTER`); history filter takes the user id from the JWT so another student's rows are never returned; tests below prove each claim. |

**Decision on "document category".** The official acceptance criterion is satisfied at the
`course_id` level, which is also what the Chinese sentence specifies. The course → category
grouping is shown in the dropdown so students can locate a document category's courses. If the
instructor requires a separate category-level filter (all courses of a category at once), it can
be added as an additional optional `categoryId` parameter; it is not part of the official
acceptance point and is listed as a limitation.

## 3. Requirement analysis

| Question | Answer |
|----------|--------|
| Which requirement does this change touch? | F/R-4 search (course filter, strict FAQ recall), F/R-5 FAQ browsing (strict scoping), F/R-6 query history (course filter added 21 Dec). Adds **CR-5B-01…05** in `requirements-analysis.md`. |
| New feature, modification or removal? | **Modification + new feature**: existing endpoints are tightened; one read-only student page (Course FAQs) and the history course filter were added on 21 Dec. Nothing removed. |
| Affected roles | **STUDENT** (filter search, filter own history, browse Course FAQs). INSTRUCTOR/ADMIN: existing management lists already accept `courseId`; no change needed. |
| Acceptance criteria | (1) With a course selected, search returns only that course's READY document passages and only that course's FAQs — other courses' FAQs **and general course-less FAQs** are excluded. (2) Without a course filter, all active FAQs (incl. general) and all READY documents are searched. (3) The retrieval SQL contains the `course_id` condition. (4) Unknown course → `400 INVALID_COURSE_FILTER` (search, FAQ listing, history filter, low-satisfaction list). (5) No cross-course or cross-student data appears (tests). (6) The Course FAQs page with a course selected shows only that course's FAQs. |
| Ambiguities resolved | See §2 for the "document category" wording decision and the general-FAQ correction. |

## 4. Impact analysis

### 4.1 Database

- [x] **No schema change** — filtering uses the existing indexed `query_history.course_id` and
      `courses.category_id` / `faqs.course_id` columns. `query_history.course_id` is
      `ON DELETE SET NULL`, so history survives course deletion via its snapshot.
- [x] No migration needed; 9 tables / 16 foreign keys unchanged.

### 4.2 Backend

| File | Change |
|------|--------|
| `knowledge/QueryHistoryRepository.java` | `findByUserIdAndCourseIdOrderByCreatedAtDesc(userId, courseId, pageable)` (21 Dec) |
| `knowledge/HistoryService.java` | `listMine(page, size, courseId)` validates the course (`400 INVALID_COURSE_FILTER`) and returns only the caller's own entries recorded with that course (21 Dec) |
| `knowledge/HistoryController.java` | `@RequestParam(required = false) Long courseId` on `GET /api/history` (21 Dec) |
| `faq/FaqService.java` | `listActive(courseId, documentId)` validates the course and **now filters strictly**: `courseId == null || (faq.course != null && faq.course.id.equals(courseId))` (corrected 22 Dec) |
| `faq/FaqMatcher.java` | `match(analysis, courseId)` **now skips general FAQs and other courses' FAQs whenever `courseId != null`** (corrected 22 Dec); without a filter every active FAQ is eligible |
| `knowledge/KnowledgeChunkRepository.java` | existing SQL already contains `AND d.course_id = :courseId` in both FULLTEXT and LIKE candidate queries (verified 22 Dec, unchanged) |

### 4.3 Frontend

- `views/student/StudentSearchView.vue` (21 Dec existing course dropdown; 22 Dec: dropdown groups
  courses by document category via `el-option-group`; helper text explains that choosing a course
  limits the search to that course's FAQs and passages and general FAQs are not recalled).
- `views/student/HistoryView.vue`: "Filter by course" select → `GET /api/history?courseId=` (21 Dec).
- `views/student/FaqBrowseView.vue` (`/faqs`, "Course FAQs", 21 Dec): **wording corrected 22 Dec** —
  "Choose a course to see only that course's FAQs; general FAQs that are not tied to a course are
  shown when no course is selected."
- `layouts/MainLayout.vue` / `router/index.js`: student menu "Course FAQs" (`/faqs`) (21 Dec).

### 4.4 Tests added / updated

- `SearchAndHistoryIntegrationTest.courseFilterRestrictsFaqsAndPassagesToThatCourse` (21 Dec):
  `deadlock` with `courseId=1` → passages only from CS301, course-3 FAQ excluded; unfiltered → FAQ 4.
- **`SearchAndHistoryIntegrationTest.courseFilterDoesNotRecallGeneralFaqs` (new 22 Dec):** the
  general FAQ 5 matches "How do I search the course materials?" **without** a filter, and does
  **not** match with `courseId=1`; every passage returned under the filter is from CS301.
- `SearchAndHistoryIntegrationTest.courseScopedHistoryFilteringReturnsOnlyMatchingEntries`
  (21 Dec): filtered/unfiltered history, unknown course 400, other student 0 entries.
- `faq/FaqMatcherTest.generalFaqIsExcludedByACourseFilterAndMatchedWithoutOne` (rewritten 22 Dec
  from the earlier `generalFaqMatchesAnyCourse`).
- `FaqIntegrationTest.activeFaqsCanBeScopedToACourse` (updated 22 Dec): `courseId=1` → exactly
  FAQs 1 and 2; `courseId=3` → exactly FAQ 4; no filter → all 5 including general FAQ 5; unknown
  course → 400 `INVALID_COURSE_FILTER`.
- `LowSatisfactionIntegrationTest.convertingAQuestionCreatesAnOfficialFaqAndIsShownInListAndSearch`
  (22 Dec): the new CS305 FAQ is recalled with `courseId=3` and **not** with `courseId=1`.
- E2E: "Course FAQs scoped to CS301 return only CS301 FAQs — general and other-course FAQs are
  excluded" and "student Course FAQs page lists all active FAQs including the general FAQ when no
  course is selected"; search with DS310 filter still returns the DS310 passage (check 9);
  converted FAQ recalled under DS310 only.

### 4.5 Documentation

- [x] requirements + traceability (CR-5B-01…05, wording review), `api-specification.md`,
      `workflows.md`, `database-design.md`, `system-architecture.md`, `ui-wireframes.md`,
      `test-plan-and-results.md`, `final-project-report.md`, `README.md`, AI usage log, daily log,
      development plan, `docs/07-defence/*`, glossaries, slides.

## 5. Implementation plan and result

| Step | Layer | Files touched | Commit | Status |
|------|-------|---------------|--------|--------|
| 1 | DB | none | — (no schema change) | ✅ |
| 2 | Backend | `QueryHistoryRepository`, `HistoryService`, `HistoryController`, `FaqService` | `4da83e1` feat(backend): CR-5A answer feedback and CR-5B course-scoped history filter | ✅ |
| 3 | Backend fix | `FaqService` + `FaqIntegrationTest` (unknown course validation) | `55c483c` fix(backend): reject unknown course filter on active FAQ listing (CR-5B) | ✅ |
| 4 | Backend tests | `SearchAndHistoryIntegrationTest`, `FaqIntegrationTest` | `56d7398` / `55c483c` | ✅ |
| 5 | Frontend | `HistoryView.vue`, `FaqBrowseView.vue`, `router/index.js`, `MainLayout.vue` | `0005714` feat(frontend): CR-5A answer feedback UI and CR-5B course-scoped views | ✅ |
| 6 | E2E | `smoke.e2e.mjs`, screenshots | `13a9533` test(frontend): extend browser E2E to 21 checks and refresh screenshots | ✅ |
| 7 | **Backend correction (22 Dec): strict FAQ scoping** | `FaqMatcher`, `FaqService.listActive` | `11816aa` feat(backend): complete CR-5A instructor flow and strict CR-5B FAQ scoping | ✅ |
| 8 | **Backend tests (22 Dec)** | `FaqMatcherTest`, `FaqIntegrationTest`, `SearchAndHistoryIntegrationTest` (+ `LowSatisfactionIntegrationTest` scope assertion) | `be7f35a` test(backend): cover low-satisfaction retrieval, FAQ conversion, duplicates and strict scoping | ✅ |
| 9 | **Frontend wording (22 Dec)** | `StudentSearchView.vue` (category-grouped dropdown + hint), `FaqBrowseView.vue` | `bbe5571` feat(frontend): Low-Satisfaction Questions page with prefilled Convert-to-FAQ (CR-5A), strict CR-5B wording | ✅ |
| 10 | **E2E (22 Dec)** | `smoke.e2e.mjs`, screenshot 09 refreshed | `556295c` test(frontend): E2E covers CR-5A instructor conversion and strict CR-5B scoping (28 checks) | ✅ |
| 11 | Docs | this record + other documents | docs commits of 22 Dec | ✅ |

## 6. Migration SQL

None required. Example read-only verification query:

```sql
-- a student's own history for one course, newest first (what the API runs through JPA)
SELECT id, query_text, course_id, created_at
FROM query_history
WHERE user_id = 4 AND course_id = 4
ORDER BY created_at DESC;
```

## 7. Regression checklist — actual results (22 December 2026)

- [x] Fresh databases: `init.sql` (9 tables, 16 foreign keys) and `init-test.sql` OK.
- [x] Backend suite: **134 tests, 0 failures** (77 unit + 57 integration, 18 classes) — includes the
      updated and new CR-5B tests and all earlier CR-5A/5B tests.
- [x] Frontend: **15 / 15** Vitest tests, `npm run build` OK.
- [x] Browser E2E: **28 / 28 checks** on a freshly initialised database, no console errors,
      14 screenshots (SHOT 09 now shows the strict CS301 result: 2 FAQ(s)).
- [x] `git status` clean; commits pushed to GitHub.

## 8. Completion summary and official verification checklist (22 December 2026)

| # | Official clause (verbatim / translated) | How it is satisfied | Evidence |
|---|------------------------------------------|---------------------|----------|
| 1 | **"students can restrict search/Q&A to a specific course"** / 学生提问时可下拉选择指定课程 | Ask / Search course dropdown (grouped by document category); optional "All courses" | `StudentSearchView.vue`; E2E search with DS310 filter (check 9) |
| 2 | **"or document category"** (EN wording) | Document hierarchy document → course → category; course dropdown grouped under its category heading; SQL condition is `course_id` per the acceptance point (see §2) | `StudentSearchView.vue` grouped select; §2 wording review |
| 3 | **"仅在该课程对应文档片段与 FAQ 中召回"** (only that course's passages and FAQs) | `d.course_id = :courseId` in FULLTEXT/LIKE candidate SQL; `FaqMatcher` accepts only FAQs with `faq.course.id == courseId` when filtered; general FAQs excluded | `SearchAndHistoryIntegrationTest.courseFilterRestrictsFaqsAndPassagesToThatCourse`, `courseFilterDoesNotRecallGeneralFaqs`; `FaqMatcherTest`; SHOT 09 (strict) |
| 4 | **"检索/召回 SQL 或向量过滤增加 course_id 条件"** | `AND d.course_id = :courseId` in `KnowledgeChunkRepository` (FULLTEXT + LIKE); FAQ scope predicate; history filter `WHERE user_id AND course_id`; all three course filters validate the course (400 `INVALID_COURSE_FILTER`) | `KnowledgeChunkRepository.java`; `HistoryService.listMine`; `FaqService.listActive`; tests asserting 400 in Search/FAQ/History/LowSatisfaction suites |
| 5 | **"防止跨课程数据泄漏"** (prevent cross-course leakage) | Other courses' passages/FAQs and general FAQs never recalled under a filter; history/feedback/low-satisfaction always scoped to the caller (JWT) or own courses; tests assert other-course FAQ absent, other student sees 0 history rows, converted CS305 FAQ not matched with `courseId=1` | `courseFilterRestrictsFaqsAndPassagesToThatCourse`, `courseFilterDoesNotRecallGeneralFaqs`, `courseScopedHistoryFilteringReturnsOnlyMatchingEntries`, `LowSatisfactionIntegrationTest` test 3; E2E check 17 |
| 6 | Additional course-scoped surfaces (beyond the minimum, kept from 21 Dec) | Student history filter (`GET /api/history?courseId=`), Course FAQs page (`/faqs`, strict), both with unknown-course validation | tests listed in §4.4; E2E checks 15–17; SHOT 09 |

| Item | Result |
|------|--------|
| Change request implemented as stated in the official document? | **Yes — all clauses verified, see the table above** |
| Database, backend, frontend, tests, docs updated? | Yes (no database change was needed) |
| Backend tests | **134 / 134 passing** |
| Frontend tests | **15 / 15 passing** |
| E2E checks | **28 / 28 passing** |
| Regression verified | Yes |
| Known limitations | History filtering matches the course filter stored when the question was asked ("All courses" entries are never attributed to a course); the filter is single-select; no separate category-level filter parameter (see §2); students can still search "All courses" if they do not choose a filter |
