# Personal Development Plan and Honest Status Report

**Student:** Gift Ujunwa
**Project:** Topic 5 — Intelligent Course Material Q&A and Knowledge Retrieval System (Advanced)
**Plan date:** 18 December 2026 (prepared on the day implementation started)
**Rule followed:** no fabricated historical commits, no invented milestone dates, no invented peer
testing. Everything below reflects the actual state.

---

## 1. Honest Starting Position (confirmed by the student on 18 Dec 2026)

* The official 10-day schedule had **not** produced any project artefacts before 18 December 2026:
  the project folder contained only the two instructor documents and an empty IntelliJ folder.
  Day 2 design and Day 5 MVP checkpoints were **not** completed on their official days.
* No Day 6 requirement-change request has been announced yet.
* The student chose GitHub hosting (via the running VPN proxy). On 18 Dec 2026 the student supplied
  the Git author identity **Giftuju <giftujunwa16@gmail.com>** (configured repo-locally); 15 logical
  commits were created the same day on branch `main` with honest same-day timestamps (no backdating),
  the repository was pushed to **https://github.com/Giftuju/Topic-5**, and further real commits were
  added on 19 Dec (7 commits) and 21 Dec (tests + slides).
* The first development day is therefore recorded honestly as **18 December 2026** in all
  documentation.

## 2. What Was Actually Completed on 18 December 2026

| Area | Delivered | Verification |
|------|-----------|--------------|
| Environment | Verified JDK 27, Node 26, Git; installed Maven 3.10.3 (checksum-verified); installed and started MySQL 8.4.13 LTS via Homebrew; fixed `~/.zshrc` `PATH` typo; added MySQL to `~/.zprofile` | commands in `environment-report.md` |
| Database | `init.sql` (8 tables, constraints, indexes, FULLTEXT, seed data, least-privilege user) and `init-test.sql`; applied to MySQL | `SHOW TABLES`, login smoke test, 112 tests on 18 Dec (118 after later test additions) |
| Backend | Full Spring Boot 4.2.1 application: auth/JWT, RBAC + ownership, categories, courses, users, upload validation & storage, 4 extractors, normaliser, chunker, async processing state machine, FULLTEXT retrieval + re-ranking + highlighting, FAQ matching, history snapshots, admin statistics | `mvn test`: 112/112 pass on 18 Dec (118/118 after later test additions) |
| Frontend | Vue 3 + Element Plus SPA: login, student search/history/courses, instructor dashboard/documents/FAQs, admin dashboard/users/categories/courses/repository/FAQs, profile | `npm test`: 12/12; `npm run build`; 14-step browser E2E pass |
| Samples | 4 valid course documents + 8 edge-case invalid files + reproducible Java generator | uploaded/processed in E2E and tests |
| Evidence | 8 real screenshots from the E2E run | `docs/screenshots/` |
| Documentation | README, requirements, traceability matrix, architecture, DB design + ERD, workflows, wireframes, API spec, test report, AI usage log, glossary, environment report, this plan | this folder |

## 3. Recovery Plan (realistic, ordered)

The remaining effort is small compared with a normal project because a verified working system
already exists; the priorities now are **process evidence, understanding, and defence readiness**.

| Priority | Task | Target |
|----------|------|--------|
| P0 | ~~Provide Git identity, create logical commits, push to GitHub~~ ✅ done (24 commits through 19 Dec, in sync with github.com/Giftuju/Topic-5; more added 21 Dec) | Keep committing each real work day |
| P0 | Student walks through the codebase using the glossary + architecture docs + defence guide; runs the app and every test personally; explains modules aloud | Before any checkpoint/defence |
| P1 | Prepare `docs/07-defence/`: 3–5 min demo script, code walkthrough script, 100-question bank with reference answers, live micro-modification exercises, mock defence Q&A | Next session |
| P1 | Compile final project report (PDF/Word) from the `docs/` sources and create presentation slides | After Day 6–9 items |
| P2 | When the instructor announces the Day 6 change: analyse, implement across DB/backend/frontend, add regression tests, document in `docs/04-change-requests/` | Within 2 days of announcement |
| P2 | Day 8 peer testing: run the prepared test scenarios against a classmate's system, file 3–5 reproducible Git Issues with screenshots; record received issues in `docs/05-peer-testing/` | Official Day 8 |
| P2 | Day 9: fix peer-reported bugs, re-run regression suite, close issues | Official Day 9 |
| P3 | Optional AI answer synthesis (only if time remains **after** everything mandatory is polished) | Only if spare time exists |

## 4. Checkpoint Readiness Checklist

| Checkpoint | Ready now? | What is still needed |
|------------|-----------|----------------------|
| Design review (Day 2 content) | ✅ content ready, ⚠️ late | Present ERD, flowcharts, wireframes, plan as "produced 18 Dec, not on official Day 2" |
| MVP & Git check (Day 5 content) | ✅ working MVP verified; ⚠️ Git history started on 18 Dec (15 logical commits, single day — not multi-day) | Demo the workflow live; push to GitHub; keep committing each new stage on later days |
| Change request (Day 6) | ⏳ waiting for announcement | Keep `docs/04-change-requests/` ready; follow the change workflow in requirements doc |
| Peer testing (Day 8) | ⏳ | Prepare scenario sheet (see defence guide); never fabricate reports |
| Final defence (Day 10) | ⏳ | Master demo script, code walkthrough, question bank, practice live edits |

## 5. Risk Register

| Risk | Likelihood | Impact | Mitigation |
|------|-----------|--------|------------|
| Official deadlines already passed / compressed | High | High | Completed system early; prioritise Git + understanding + defence package; discuss schedule honestly with instructor |
| Cannot explain AI-assisted code at defence | Medium | Very high | Study glossary + walkthrough guide; run mock defence; practise live micro-modifications until fluent |
| GitHub unreachable without VPN | Medium | Medium | VPN proxy configured for pushes; Gitee ready as alternative per guidelines |
| Change request affects schema | Medium | Medium | SQL script + JPA entities + DTOs are cleanly separated; migration steps documented in change template |
| MySQL service stops after reboot | Low | Low | `brew services start mysql@8.4` documented in README |
| Peer-tester finds bugs | Medium | Low | Automated regression suite (124 tests) catches regressions quickly |

## 6. Honest Self-Assessment Against the Rubric (as of 18 Dec 2026)

| Rubric dimension | Points | Current honest estimate | Reason |
|------------------|--------|-------------------------|--------|
| System completeness & engineering quality (30) | 30 | Strong (≈ 26–28 if unbroken) | All mandatory workflows implemented and verified; RBAC + ownership; consistent error handling; reproducible setup; clean UI |
| Process milestones, Git & peer testing (25) | 25 | Improving (≈ 12–16 currently) | Milestones were late; Git history exists but is single-day (18 Dec, 15 commits) and not yet pushed; peer testing not yet done; AI log is honest |
| Mid-term change request response (15) | 15 | Not yet applicable | No change announced; system is structured to absorb changes quickly |
| Live defence & code mastery (30) | 30 | **Decided by the student's own preparation** | Target Excellent 26–30 requires the student to understand and explain backend logic, SQL, API flow, security and edge cases — study plan in §3 |

> A grade is never guaranteed. The biggest lever now is **personal code mastery + Git history +
> honest process evidence**, not more features.
