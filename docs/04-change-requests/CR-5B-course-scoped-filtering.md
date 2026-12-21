# CR-5B — Course-Scoped Filtering (instructor mid-term change request)

**Status:** ✅ Implemented, tested and documented on 21 December 2026 (Monday, Day 8 of the
re-planned schedule; deadline Wednesday 23 December 2026).

---

## 1. The change request

* **Change ID / title:** CR-5B — **Course-Scoped Filtering** (as named in the instructor's
  mid-term change request, relayed to the development session in the student's final-deadline
  brief on 21 December 2026).
* **Announced by:** the course instructor (mid-term requirement change).
* **Interpretation used for implementation:** "course-scoped filtering" means that the student can
  narrow what they see to one course, consistently and safely:
  1. **Search** already accepted an optional `courseId` (FAQ answers and passages restricted to
     that course; general FAQs with no course stay visible) — unchanged and kept as the first
     course scope.
  2. **Query history** is now filterable by course: `GET /api/history?courseId={id}` returns only
     the caller's own entries that were asked with that course filter. An unknown course id is
     rejected with `400 INVALID_COURSE_FILTER`.
  3. **Course FAQs**: a new student page **"Course FAQs"** (`/faqs`) lists active standard answers
     and can be scoped to one course via `GET /api/faqs?courseId={id}` (the endpoint already
     existed for the search page; it now also validates the course and is exposed as a browsable
     page). General FAQs (no course) remain visible for every course.
  If the instructor's exact wording targets a different screen (for example filtering the
  instructor's document list), the same validated `courseId` pattern can be applied there; the
  scope implemented here is stated openly in the final report.

## 2. Requirement analysis

| Question | Answer |
|----------|--------|
| Which requirement does this change touch? | F-05 search (existing course filter), F-08 query history (new filter), F-07 FAQ browsing (new page + validation). Adds **CR-5B-01…04** in `requirements-analysis.md`. |
| New feature, modification or removal? | **Modification + new feature**: extends existing endpoints and adds one read-only student page. Nothing removed. |
| Affected roles | **STUDENT** (filter own history, browse Course FAQs). INSTRUCTOR/ADMIN: the existing management lists already accept `courseId`; no change needed. |
| Acceptance criteria | (1) `GET /api/history?courseId=4` returns only the caller's entries whose search used course 4 — never another student's entries. (2) Without `courseId` the full personal history is returned as before. (3) Unknown `courseId` on `/api/history` or `/api/faqs` returns `400 INVALID_COURSE_FILTER`. (4) `GET /api/faqs?courseId=1` returns the course's FAQs plus general FAQs and excludes other courses' FAQs. (5) The "Course FAQs" page is reachable from the student menu and its course selector reloads the list. (6) Existing search course filter behaviour is unchanged. |
| Ambiguity to keep in mind | The exact instructor wording was not available verbatim; the interpretation is documented here and in the final report. |
| Estimated effort | ≈ ½ working day (shares backend commit with CR-5A). |

## 3. Impact analysis

### 3.1 Database

- [x] **No schema change** — filtering uses the existing `query_history.course_id` column and its
      foreign key `fk_history_course` (`ON DELETE SET NULL`, so a deleted course turns old entries
      into "All courses" entries instead of deleting history).
- [x] No seed-data change, no migration needed.

### 3.2 Backend

- [x] Repository: `QueryHistoryRepository.findByUserIdAndCourseIdOrderByCreatedAtDesc(userId, courseId, pageable)`.
- [x] Service: `HistoryService.listMine(page, size, courseId)` validates the course
      (`courseRepository.existsById` → `BadRequestException("INVALID_COURSE_FILTER", ...)`) and
      chooses the filtered or unfiltered query; ownership is always the caller's own id.
- [x] Controller: `GET /api/history` accepts `@RequestParam(required = false) Long courseId`.
- [x] `FaqService.listActive` validates a supplied `courseId` and throws the same
      `400 INVALID_COURSE_FILTER`; the filter keeps `faq.course == null` (general) FAQs.
- [x] No change to `SecurityConfig`.

### 3.3 Frontend

- [x] `views/student/HistoryView.vue`: "Filter by course" select (All courses + all courses);
      reloads from the server with `courseId`, resets to page 1 on change, shows a filter-aware
      empty message.
- [x] New `views/student/FaqBrowseView.vue` + route `/faqs` (`meta.roles: ALL_ROLES`) + student
      menu item **"Course FAQs"** in `MainLayout.vue`.
- [x] `api/index.js`: `faqApi.listActive(params)` already accepted parameters and is reused.

### 3.4 Tests added / updated

- [x] `SearchAndHistoryIntegrationTest.courseScopedHistoryFilteringReturnsOnlyMatchingEntries`:
      filtered result (1 entry, course name contains DS310), unfiltered result (2), unknown course
      400 `INVALID_COURSE_FILTER`, other student sees 0 entries for the course.
- [x] `FaqIntegrationTest.activeFaqsCanBeScopedToACourse`: course 1 → FAQs 1, 2, 5; course 3 →
      FAQs 4, 5; unknown course → 400 `INVALID_COURSE_FILTER`.
- [x] E2E: "history can be filtered by course (CR-5B)", "student Course FAQs page lists the active
      FAQs", "Course FAQs can be scoped to a course and keep general FAQs" + screenshot
      `09-student-course-faqs.png`.

### 3.5 Documentation

- [x] Requirements + traceability rows (CR-5B-01…04).
- [x] `api-specification.md` (history `courseId` query parameter and error, FAQ error), `workflows.md`,
      `ui-wireframes.md`, `database-design.md` (note that no schema change is needed),
      `system-architecture.md`, `README.md`, `docs/07-defence/*`, `slides/*`, this change record.

## 4. Implementation plan and result

| Step | Layer | Files touched | Commit | Status |
|------|-------|---------------|--------|--------|
| 1 | DB | none | — (no schema change) | ✅ |
| 2 | Backend | `QueryHistoryRepository`, `HistoryService`, `HistoryController`, `FaqService` | `4da83e1` feat(backend): CR-5A answer feedback and CR-5B course-scoped history filter | ✅ |
| 3 | Backend | `FaqService` + `FaqIntegrationTest` (unknown-course validation) | `55c483c` fix(backend): reject unknown course filter on active FAQ listing (CR-5B) | ✅ |
| 4 | Backend tests | `SearchAndHistoryIntegrationTest`, `FaqIntegrationTest` | `56d7398` / `55c483c` | ✅ |
| 5 | Frontend | `HistoryView.vue`, `FaqBrowseView.vue`, `router/index.js`, `MainLayout.vue` | `0005714` feat(frontend): CR-5A answer feedback UI and CR-5B course-scoped views | ✅ |
| 6 | E2E | `smoke.e2e.mjs`, `docs/screenshots/*` | `13a9533` test(frontend): extend browser E2E to 21 checks and refresh screenshots | ✅ |
| 7 | Docs | this record and the documents listed in §3.5 | `docs: document CR-5A and CR-5B change requests and updated counts` | ✅ |

## 5. Migration SQL

None required. The filter reads the existing `query_history.course_id` column. Example read-only
verification query:

```sql
-- entries of one student for one course, newest first (what the API runs, through JPA)
SELECT id, query_text, course_id, created_at
FROM query_history
WHERE user_id = 4 AND course_id = 4
ORDER BY created_at DESC;
```

## 6. Regression checklist — actual results (21 Dec 2026)

- [x] Fresh databases still work from scratch (`init.sql` → 9 tables, 16 foreign keys; `init-test.sql` OK).
- [x] Backend suite: **124 tests, 0 failures** (the 118 previous tests unchanged + 6 new).
- [x] Frontend: **12 / 12** unit tests, production build OK.
- [x] Browser E2E: **21 / 21 checks** on a freshly initialised database, no console errors.
- [x] Core workflow smoke (instructor upload → student question → citations → history → admin
      dashboard) verified by the E2E run.
- [x] `git status` clean, commits pushed to GitHub.

## 7. Completion summary

| Item | Result |
|------|--------|
| Change request implemented as stated? | Yes — under the interpretation in §1 |
| Database, backend, frontend, tests, docs updated? | Yes (no database change was needed) |
| Backend tests | **124 / 124 passing** |
| Frontend tests | **12 / 12 passing** |
| E2E checks | **21 / 21 passing** |
| Regression verified | Yes |
| Known limitations | History filtering matches the course filter stored when the question was asked; it cannot know which course a passage came from when the student searched "All courses". Filtering is single-course (one select), not multi-select. |
