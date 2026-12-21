# Day 6 Requirement Change Request — Analysis & Implementation Template

**Status:** 📋 Blank template. The instructor's mid-term change requests (received 21 December 2026)
are recorded in [`CR-5A-answer-feedback.md`](CR-5A-answer-feedback.md) and
[`CR-5B-course-scoped-filtering.md`](CR-5B-course-scoped-filtering.md), both completed on
21 December 2026. This template stays as the reference structure.

**Official rule (Course Guidelines §3):** the instructor announces 1–2 realistic requirement
changes on Day 6; the database, backend and frontend must be updated accordingly by Day 8, without
breaking existing functionality (15 % of the final grade).

---

## 1. The change request (verbatim)

> _Paste the instructor's exact wording here, with the date and time it was announced._

* **Announced on:** _date / time_
* **Announced by:** _instructor_
* **Change ID:** CR-1 (and CR-2 if a second change is given)

## 2. Requirement analysis

| Question | Answer (fill in) |
|----------|------------------|
| Which official/refined requirement does this change (ID from `requirements-analysis.md`)? | |
| Is it a new feature, a modification, or a removal? | |
| Who are the affected roles (STUDENT / INSTRUCTOR / ADMIN)? | |
| Acceptance criteria — how will we prove it works? | |
| Anything ambiguous that must be confirmed with the instructor? | |
| Estimated effort (hours) | |

## 3. Impact analysis (tick every layer that is affected)

### 3.1 Database

- [ ] New table(s) / column(s) / constraints / indexes / FULLTEXT changes
- [ ] Existing seed data changes
- [ ] `database/init.sql` updated
- [ ] `database/init-test.sql` updated (schema mirrors main)
- [ ] `backend/src/test/resources/db/reset-test-data.sql` updated
- [ ] Migration order documented for an already-populated database (see §5)
- [ ] JPA entities updated to match (`ddl-auto: validate` will fail fast if they don't)

### 3.2 Backend

- [ ] Entity classes (`user/`, `course/`, `document/`, `knowledge/`, `faq/`)
- [ ] Repositories (derived queries, JPQL, native SQL)
- [ ] Services (business rules, ownership/scope checks, `@Transactional`)
- [ ] DTO records (request validation annotations, response mapping)
- [ ] Controllers (`@PreAuthorize` roles, routes, status codes)
- [ ] Security rules (`SecurityConfig` if new public routes)
- [ ] Retrieval / FAQ / history logic if the change touches questions, answers or citation data
- [ ] Admin statistics if new countable entities exist
- [ ] README API table and `docs/02-design/api-specification.md`

### 3.3 Frontend

- [ ] `frontend/src/api/index.js` (new endpoint functions)
- [ ] `frontend/src/router/index.js` (routes / `meta.roles` if new pages)
- [ ] `frontend/src/layouts/MainLayout.vue` (menu items if new screens)
- [ ] New / modified views or components (forms, tables, validation messages, loading/empty/error states)
- [ ] Tests: `tests/*.spec.js` if utilities/components change

### 3.4 Tests to add or update

- [ ] Unit tests (JUnit) for new logic
- [ ] Integration tests (MockMvc + `course_qa_test`) for new endpoints and permission rules
- [ ] Existing tests updated only if behaviour intentionally changed
- [ ] `frontend/tests/e2e/smoke.e2e.mjs` updated if the demo workflow changes
- [ ] Manual API checks added to `docs/03-testing/test-plan-and-results.md`

### 3.5 Documentation

- [ ] `docs/01-requirements/requirements-analysis.md` (mark as change-request addition)
- [ ] `docs/01-requirements/requirement-traceability-matrix.md` (new rows)
- [ ] `docs/02-design/database-design.md` + ERD, `workflows.md`, `ui-wireframes.md` as needed
- [ ] `README.md` (features, API, accounts if seeds change)
- [ ] `docs/06-report/ai-usage-log.md` if AI assistance was used for the change

## 4. Implementation plan (fill before coding)

| Step | Layer | Files to touch | Commit message planned | Status |
|------|-------|----------------|------------------------|--------|
| 1 | DB | | `feat(db): …` | ☐ |
| 2 | Backend | | `feat(backend): …` | ☐ |
| 3 | Backend tests | | `test(backend): …` | ☐ |
| 4 | Frontend | | `feat(frontend): …` | ☐ |
| 5 | Docs | | `docs: …` | ☐ |

**Commit convention for the change:** one commit per layer (`feat(db)`, `feat(backend)`,
`test(backend)`, `feat(frontend)`, `docs`) so the Git history shows the end-to-end change.

## 5. Migration SQL (for an existing database)

Write the exact `ALTER TABLE` / `CREATE TABLE` / `INSERT` statements needed to upgrade a database
that already contains data (not just a fresh `init.sql` run), and test them against a copy:

```sql
-- CR-1 migration
-- ALTER TABLE ... ;
```

## 6. Regression checklist (must all pass before calling the change done)

```bash
# 1) Fresh databases still work from scratch
mysql -u root < database/init.sql && mysql -u root < database/init-test.sql

# 2) Backend suite (existing + new tests)
cd backend && mvn test

# 3) Frontend unit tests + production build
cd ../frontend && npm test && npm run build

# 4) Browser E2E on a freshly initialised course_qa
npm run test:e2e

# 5) Manual smoke of the core workflow: instructor upload → student question → citation → history → admin dashboard
```

- [ ] All existing tests pass unchanged (or were updated only for intentional behaviour changes)
- [ ] New tests cover the change (happy path + permission + validation/edge cases)
- [ ] `git status` clean, commits pushed to GitHub
- [ ] Demo script updated if the change affects the demonstrated workflow

## 7. Completion summary (fill when done — due by Day 8)

| Item | Result |
|------|--------|
| Change request implemented as stated? | |
| Database, backend, frontend, tests, docs updated? | |
| Backend tests: __ / __ passing | |
| Frontend tests: __ / __ passing | |
| E2E checks: __ / __ passing | |
| Regression verified (existing features still work)? | |
| Commits (hashes + messages) | |
| Known limitations of the change | |
