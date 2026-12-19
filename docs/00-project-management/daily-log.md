# Daily Work Log (Honest Record)

**Rule of this log:** every entry describes work that was actually performed on that date. Commit
timestamps are never backdated or manipulated. Days with no real change have no entry and no commit.

| Date | Summary | Commits |
|------|---------|---------|
| 2026-12-18 | Environment setup, database, full backend + frontend implementation, samples, tests, documentation, technical understanding package, first GitHub push | 15 logical commits + merge (`ce197e2`) |
| 2026-12-19 | Prepared Day 6 change-request handling template, Day 8 peer-testing kit and this daily log; updated README index (no application code changed) | `docs: add daily work log, change-request template and peer-testing kit` |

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

**Work done (documentation / process preparation only; application code unchanged and still at the
verified state of 18 Dec — 112 / 12 / 14 tests passing)**

1. Prepared **`docs/04-change-requests/00-change-request-template.md`** so the Day 6 requirement
   change, when announced, is analysed and implemented systematically across database, backend,
   frontend, tests and documentation with regression checks.
2. Prepared the **Day 8 peer-testing kit**:
   `docs/05-peer-testing/00-peer-testing-plan.md` (scenario sheet + issue-quality bar + tracker) and
   `docs/05-peer-testing/01-issue-report-template.md` (reproducible Git Issue template).
3. Created this **daily work log** and linked the new documents from `README.md`.
4. Committed with message `docs: add daily work log, change-request template and peer-testing kit`
   and pushed to `origin/main` the same day.

**Why no application-code commit today:** the product code was complete and verified on 18 Dec;
no code change was needed or made. Honest practice is to commit only real work — not empty or
backdated commits.

**Next planned real work (in order):** instructor's Day 6 change request (implement + test + commit
per layer), presentation slides, final project report compilation, personal defence rehearsal
(mock questions / live micro-modifications, committed as study notes on the day they are done),
Day 8 peer testing and Day 9 bug fixes.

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
