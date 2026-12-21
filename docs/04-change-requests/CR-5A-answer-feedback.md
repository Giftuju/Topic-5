# CR-5A — Answer Feedback (instructor mid-term change request)

**Status:** ✅ Implemented, tested and documented on 21 December 2026 (Monday, Day 8 of the
re-planned schedule; deadline Wednesday 23 December 2026).

**Official rule (Course Guidelines §3):** the instructor announces 1–2 realistic requirement
changes on Day 6; the database, backend and frontend must be updated accordingly by Day 8, without
breaking existing functionality (15 % of the final grade).

---

## 1. The change request

* **Change ID / title:** CR-5A — **Answer Feedback** (as named in the instructor's mid-term change
  request, relayed to the development session in the student's final-deadline brief on
  21 December 2026).
* **Announced by:** the course instructor (mid-term requirement change).
* **Interpretation used for implementation:** students can rate the answer they received for a
  search ("Helpful" / "Not helpful") with an optional short comment. The rating belongs to the
  student's own query-history entry, can be changed later, is visible to that student in their
  history, and is summarised anonymously for administrators (counts plus the latest comments).
  If the instructor's exact wording differs (for example a 1–5 star scale or a different placement
  in the interface), only the presentation layer would need adjusting — the stored rating is a
  boolean and a comment.

## 2. Requirement analysis

| Question | Answer |
|----------|--------|
| Which requirement does this change touch? | Extends the student question-answering workflow (F-05 search, F-08 query history) and the administrator analytics (F-12 dashboard). Adds new requirements **CR-5A-01…05** in `requirements-analysis.md`. |
| New feature, modification or removal? | **New feature** that extends existing features; nothing removed or weakened. |
| Affected roles | **STUDENT** (gives/changes feedback on own history entries), **ADMIN** (sees anonymous counts and recent comments). INSTRUCTOR is not given a new screen — instructors already see knowledge gaps through admin-style analytics; feedback is deliberately anonymous to protect students. |
| Acceptance criteria | (1) A signed-in student can rate their own search result Helpful or Not helpful, with an optional comment of at most 500 characters. (2) Rating the same history entry again updates the existing rating (one rating per history entry, not duplicates). (3) A student cannot rate another student's history entry (403) and an unknown entry returns 404. (4) History list shows a feedback flag per entry and the detail endpoint returns the full feedback object. (5) Deleting a history entry also deletes its feedback (no orphan rows). (6) `GET /api/admin/stats` returns helpful count, not-helpful count and the 5 most recent feedback items **without** student identity. (7) The database upgrade script works on a database that already contains data. |
| Ambiguity to keep in mind | The exact instructor wording of "Answer Feedback" was not available verbatim during implementation; the interpretation above is documented openly in the report (limitation noted honestly). |
| Estimated effort | ≈ 1 working day: 9 database-ready statements, 3 new backend classes + 4 modified, 1 new test class + 2 extended test classes, 3 frontend views modified + 1 API function, E2E extension, documentation. |

## 3. Impact analysis

### 3.1 Database

- [x] New table `answer_feedback` (1:1 with a `query_history` row via `UNIQUE query_history_id`),
      columns `helpful TINYINT(1) NOT NULL`, `comment VARCHAR(500) NULL`, timestamps.
- [x] Two new foreign keys → **16 foreign keys in total** (was 14):
      `fk_feedback_history` → `query_history(id)` **ON DELETE CASCADE**,
      `fk_feedback_user` → `users(id)` **ON DELETE CASCADE**.
- [x] Indexes: `uk_feedback_history (UNIQUE)`, `idx_feedback_user`, `idx_feedback_helpful`.
- [x] `database/init.sql` updated (now **9 tables**) and executed from scratch.
- [x] `database/init-test.sql` updated (same table for the integration-test database).
- [x] `backend/src/test/resources/db/reset-test-data.sql` deletes `answer_feedback` first.
- [x] Migration for an already-populated database: `database/migrations/CR-5A_answer_feedback.sql`
      (see §5). Applied to the development database while 4 documents were already stored — the
      migration kept all existing rows.
- [x] JPA entity `AnswerFeedback` mapped to the table; `ddl-auto: validate` confirms the mapping.

### 3.2 Backend

- [x] Entities: new `knowledge/AnswerFeedback.java`.
- [x] Repositories: new `knowledge/AnswerFeedbackRepository` (`findByQueryHistoryId`,
      `findByQueryHistoryIdIn`, `countByHelpful`, `findTop5ByOrderByUpdatedAtDesc`).
- [x] Services: `HistoryService` (`submitFeedback`, feedback flags in `listMine`, feedback object in
      `getMine`); `AdminStatsService` (counts + 5 most recent feedback items).
- [x] DTOs: new `knowledge/FeedbackDtos.java` (`FeedbackRequest`: `helpful` required, `comment`
      ≤ 500 chars; `FeedbackResponse`); `HistoryDtos.HistorySummary` gains `feedbackHelpful`;
      `HistoryDtos.HistoryDetail` gains `feedback`; `AdminDtos` gains `RecentFeedback` and three
      response fields.
- [x] Controllers: `HistoryController` adds `PUT /api/history/{id}/feedback`
      (`@PreAuthorize("isAuthenticated()")` + ownership check in the service); `AdminStats` stays
      `ADMIN`-only through the existing security rules.
- [x] Security: ownership is enforced in the service (`findOwned` → 404 unknown / 403 not owner);
      the admin statistics deliberately expose no user id or name.
- [x] No change to `SecurityConfig` (no new public route).
- [x] Trigger to `updated_at` handled by JPA lifecycle callbacks and MySQL `ON UPDATE`.
- [x] API docs and README updated.

### 3.3 Frontend

- [x] `frontend/src/api/index.js`: `historyApi.submitFeedback(id, data)`.
- [x] `views/student/StudentSearchView.vue`: "Was this answer helpful?" card under each saved
      result — Helpful / Not helpful buttons, optional comment (≤ 500 chars), saved state with
      comment and "Change feedback".
- [x] `views/student/HistoryView.vue`: Feedback column (Helpful / Not helpful / —) and a feedback
      block in the detail drawer (rating, comment, timestamp, "Change feedback").
- [x] `views/admin/AdminDashboard.vue`: "Answer feedback" stat card (total, helpful, not helpful)
      and "Recent answer feedback" table (question, rating, comment, time — no student name).
- [x] No router or menu change needed for CR-5A.

### 3.4 Tests added / updated

- [x] New `FeedbackIntegrationTest` (4 tests): submit + update same row + list flag + detail
      object; ownership 403 / unknown 404 / validation 400 (`helpful` missing, comment > 500);
      cascade delete with the history entry; admin counts + recent comments + privacy.
- [x] Existing tests unchanged (no behaviour was altered for existing features).
- [x] `frontend/tests/e2e/smoke.e2e.mjs`: three new browser checks (rate helpful with comment;
      mark an unanswered query not helpful; history tags + drawer feedback; admin dashboard
      reflects feedback) plus a refreshed screenshot and a new `10-admin-feedback.png`.
- [x] Manual-check table in `test-plan-and-results.md` notes the automated coverage; the API
      endpoints can also be exercised with `curl` (see `api-specification.md`).

### 3.5 Documentation

- [x] `docs/01-requirements/requirements-analysis.md` — CR-5A-01…05 added.
- [x] `docs/01-requirements/requirement-traceability-matrix.md` — CR-5A rows added.
- [x] `docs/02-design/database-design.md` (9th table, ERD, 16 foreign keys),
      `api-specification.md`, `workflows.md`, `ui-wireframes.md`, `system-architecture.md`.
- [x] `README.md`, `docs/06-report/ai-usage-log.md`, `docs/07-defence/*`, `slides/*`.
- [x] This change record.

## 4. Implementation plan and result

| Step | Layer | Files touched | Commit | Status |
|------|-------|---------------|--------|--------|
| 1 | DB | `init.sql`, `init-test.sql`, `migrations/CR-5A_answer_feedback.sql`, `reset-test-data.sql` | `3f0c568` feat(db): add answer_feedback table for CR-5A with migration script | ✅ |
| 2 | Backend | `AnswerFeedback`, `AnswerFeedbackRepository`, `FeedbackDtos`, `HistoryDtos`, `HistoryService`, `HistoryController`, `AdminDtos`, `AdminStatsService` | `4da83e1` feat(backend): CR-5A answer feedback and CR-5B course-scoped history filter | ✅ |
| 3 | Backend tests | `FeedbackIntegrationTest` | `56d7398` test(backend): add FeedbackIntegrationTest and CR-5B scoping tests | ✅ |
| 4 | Frontend | `api/index.js`, `StudentSearchView.vue`, `HistoryView.vue`, `AdminDashboard.vue` | `0005714` feat(frontend): CR-5A answer feedback UI and CR-5B course-scoped views | ✅ |
| 5 | E2E | `smoke.e2e.mjs`, `docs/screenshots/*` | `13a9533` test(frontend): extend browser E2E to 21 checks and refresh screenshots | ✅ |
| 6 | Docs | this record and the documents listed in §3.5 | `docs: document CR-5A and CR-5B change requests and updated counts` | ✅ |

## 5. Migration SQL (for an existing database)

File: `database/migrations/CR-5A_answer_feedback.sql` (the same DDL is inside `init.sql` for a
fresh install).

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

Verification on the populated development database (21 Dec 2026):
`SHOW TABLES LIKE 'answer_feedback'` → table present; `information_schema` foreign-key count → 16;
the 4 already-uploaded documents were still present after the migration.

## 6. Regression checklist — actual results (21 Dec 2026)

```bash
mysql -u root < database/init.sql          # fresh 9-table database OK
mysql -u root < database/init-test.sql     # test database rebuilt OK
cd backend && mvn test                     # Tests run: 124, Failures: 0, Errors: 0, Skipped: 0
cd ../frontend && npm test && npm run build # 12 passed; production build OK
npm run test:e2e                           # 21 checks passed on a freshly initialised database
```

- [x] All existing tests pass unchanged.
- [x] New tests cover the change (happy path, permission, validation, cascade, admin privacy).
- [x] `git status` clean for this change, commits pushed to GitHub.
- [x] Demo script updated (feedback is now part of the live demo steps).

## 7. Completion summary

| Item | Result |
|------|--------|
| Change request implemented as stated? | Yes — under the interpretation in §1 |
| Database, backend, frontend, tests, docs updated? | Yes |
| Backend tests | **124 / 124 passing** (73 unit + 51 integration, 16 classes) |
| Frontend tests | **12 / 12 passing** |
| E2E checks | **21 / 21 passing** (was 14; 7 new checks in total for CR-5A and CR-5B) |
| Regression verified | Yes — all previous tests, the full E2E workflow and the manual core workflow |
| Known limitations | A "Not helpful" rating is stored for administrators but does not automatically change ranking or create an FAQ suggestion; there is no text moderation on comments (length is limited to 500 characters and output is escaped by Vue) |
