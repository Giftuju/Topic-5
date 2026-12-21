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
  added on 19 Dec (7 commits) and 21 Dec (tests, slides and the CR-5A/CR-5B change-request work —
  8 commits so far on 21 Dec).
* On 21 December 2026 the student's final-deadline brief relayed the instructor's mid-term change
  requests **CR-5A — Answer Feedback** and **CR-5B — Course-Scoped Filtering**; both were
  implemented and verified the same day (see `docs/04-change-requests/` and the daily log).
* The first development day is therefore recorded honestly as **18 December 2026** in all
  documentation.

## 2. What Was Actually Completed on 18 December 2026

| Area | Delivered | Verification |
|------|-----------|--------------|
| Environment | Verified JDK 27, Node 26, Git; installed Maven 3.10.3 (checksum-verified); installed and started MySQL 8.4.13 LTS via Homebrew; fixed `~/.zshrc` `PATH` typo; added MySQL to `~/.zprofile` | commands in `environment-report.md` |
| Database | `init.sql` (originally 8 tables; **9 tables since CR-5A on 21 Dec**, constraints, indexes, FULLTEXT, seed data, least-privilege user) and `init-test.sql`; applied to MySQL | `SHOW TABLES`, login smoke test, 112 tests on 18 Dec (124 after the 21 Dec change-request tests, **134 after the 22 Dec official-document corrections**) |
| Backend | Full Spring Boot 4.2.1 application: auth/JWT, RBAC + ownership, categories, courses, users, upload validation & storage, 4 extractors, normaliser, chunker, async processing state machine, FULLTEXT retrieval + re-ranking + highlighting, FAQ matching, history snapshots, admin statistics (**+ CR-5A answer feedback and CR-5B course-scoped filtering on 21 Dec**) | `mvn test`: 112/112 pass on 18 Dec (124/124 on 21 Dec; **134/134 on 22 Dec** after the official-document corrections) |
| Frontend | Vue 3 + Element Plus SPA: login, student search/history/courses, instructor dashboard/documents/FAQs, admin dashboard/users/categories/courses/repository/FAQs, profile (**+ feedback card, history course filter, Course FAQs page, admin feedback table on 21 Dec; + Low-Satisfaction Questions page with prefilled Convert-to-FAQ dialog, category-grouped course select and strict FAQ scoping on 22 Dec**) | `npm test`: 15/15 (22 Dec); `npm run build`; 14-step browser E2E pass on 18 Dec (21 checks on 21 Dec; **28 checks on 22 Dec**) |
| Samples | 4 valid course documents + 8 edge-case invalid files + reproducible Java generator | uploaded/processed in E2E and tests |
| Evidence | 8 real screenshots from the 18 Dec E2E run (**10 after the 21 Dec run**) | `docs/screenshots/` |
| Documentation | README, requirements, traceability matrix, architecture, DB design + ERD, workflows, wireframes, API spec, test report, AI usage log, glossary, environment report, this plan | this folder |

## 3. Recovery Plan (realistic, ordered)

The remaining effort is small compared with a normal project because a verified working system
already exists; the priorities now are **process evidence, understanding, and defence readiness**.

| Priority | Task | Target |
|----------|------|--------|
| P0 | ~~Provide Git identity, create logical commits, push to GitHub~~ ✅ done (42 commits across 18, 19, 21 and 22 Dec; remote github.com/Giftuju/Topic-5) | Keep committing each real work day (22–23 Dec peer-testing fixes) |
| P0 | Student walks through the codebase using the glossary + architecture docs + defence guide; runs the app and every test personally; explains modules aloud | Before any checkpoint/defence |
| P1 | ~~Prepare `docs/07-defence/` (15 files), demo script, 130-question bank, 24 exercises, glossary~~ ✅ done and updated 22 Dec to the verified official CR state; **student must study and rehearse it** | Before defence (Thu onward) |
| P1 | ~~Create presentation slides (`slides/`, 19 slides + guide)~~ ✅ done; PowerPoint export by the student | Before defence |
| P1 | Compile final project report material from the `docs/` sources (`docs/06-report/final-project-report.md`) | 22–23 Dec |
| P2 | ~~Instructor's change requests CR-5A and CR-5B: analyse, implement across DB/backend/frontend, regression tests, records~~ ✅ done 21 Dec — **confirm the interpretation with the instructor** | Done |
| P2 | Day 8 peer testing: run the prepared test scenarios against a classmate's system, file 3–5 reproducible Git Issues with screenshots; record received issues in `docs/05-peer-testing/` — **requires the student and a classmate** | 22 Dec 2026 (session) → issues filed → fixes 23 Dec |
| P2 | Day 9: fix peer-reported bugs, re-run regression suite, close issues | 23 Dec 2026 |
| P3 | Optional AI answer synthesis (only if time remains **after** everything mandatory is polished) | Not implemented (honest) |

## 3a. Final Deadline Plan — 21 to 23 December 2026

Deadline: **Wednesday 23 December 2026 (evening)** — all development work, mandatory requirements,
change requests, genuine peer testing, documentation, archive and the final completion report.

| Day | Work (realistic, in order) | Status |
|-----|----------------------------|--------|
| **Mon 21 Dec** | Implement CR-5A + CR-5B end-to-end: DB table + migration, backend endpoints, backend tests, frontend screens, E2E extension, full regression, update every document/defence file/slide, commit per layer, push | ✅ done (see daily log) |
| **Tue 22 Dec (early hours)** | **Official-document verification and correction:** read `Mid-Term Change.docx` verbatim after the review finding → completed the official **CR-5A instructor flow** (Low-Satisfaction Questions for own courses + one-click Convert to FAQ with prefilled form and duplicate handling) and corrected **CR-5B to strict FAQ scoping**; tests → 134 backend / 15 Vitest / 28 E2E checks, 14 screenshots; CR records, requirements, design, test plan, report, defence package and slides updated; commits `11816aa`, `be7f35a`, `bbe5571`, `556295c` + docs; pushed | ✅ done (see daily log) |
| **Tue 22 Dec (daytime)** | **Genuine peer-testing session with a classmate** (student participation required): test the classmate's system with `docs/05-peer-testing/00-peer-testing-plan.md`, file 3–5 reproducible Git Issues with screenshots; receive issues on our system; record them honestly. Compile final report material. Student: start presentation/code study | ⏳ pending — needs the student + a classmate |
| **Wed 23 Dec** | Fix peer-reported issues with regression tests (commit per fix), final full regression (`mvn test` → 134+ tests, `npm test`, `npm run build`, fresh-DB E2E → 28 checks), complete final report material, rebuild `course-qa-technical-package.zip` and the Desktop study ZIP, push, produce the **final completion report** (the 10 required items) by the evening | ⏳ planned |
| **Thu onward** | PowerPoint preparation, studying the completed code, practising SQL and Git commands, demo rehearsal, theoretical and practical defence questions | Student-led |

**Requires the student's own participation (cannot be done by an AI assistant):** the peer-testing
session and filing of real GitHub Issues on the classmate's repository (Tue 22 Dec), pushing commits
from the Terminal with the GitHub token, exporting the slides to PowerPoint, and rehearsing the live
demo and code explanation.

## 4. Checkpoint Readiness Checklist

| Checkpoint | Ready now? | What is still needed |
|------------|-----------|----------------------|
| Design review (Day 2 content) | ✅ content ready, ⚠️ late | Present ERD, flowcharts, wireframes, plan as "produced 18 Dec, not on official Day 2" |
| MVP & Git check (Day 5 content) | ✅ working MVP verified; ⚠️ Git history started on 18 Dec (15 logical commits, single day — not multi-day) | Demo the workflow live; push to GitHub; keep committing each new stage on later days |
| Change request (Day 6) | ✅ implemented 21 Dec; **re-verified against the official Mid-Term Change document verbatim on 22 Dec** | CR-5A (student rating + admin stats + **instructor Low-Satisfaction Questions → Convert to official FAQ**) and CR-5B (**strict**: only the selected course's passages and FAQs; general FAQs excluded under a filter) — every official clause verified (CR records §8) |
| Peer testing (Day 8) | ⏳ not yet done | Kit ready (`docs/05-peer-testing/`); **hold the real session with a classmate on 22 Dec**, file/receive 3–5 issues with screenshots; never fabricate reports |
| Final defence (Day 10) | ✅ materials ready, ⏳ student practice | 15-file package, demo script, 130 Q&A, 24 exercises, 19 slides, 14 screenshots; rehearse from Thursday |

## 5. Risk Register

| Risk | Likelihood | Impact | Mitigation |
|------|-----------|--------|------------|
| Official deadlines already passed / compressed | High | High | Completed system early; prioritise Git + understanding + defence package; discuss schedule honestly with instructor |
| Cannot explain AI-assisted code at defence | Medium | Very high | Study glossary + walkthrough guide; run mock defence; practise live micro-modifications until fluent |
| GitHub unreachable without VPN | Medium | Medium | VPN proxy configured for pushes; Gitee ready as alternative per guidelines |
| Change request affects schema | Medium | Medium | SQL script + JPA entities + DTOs are cleanly separated; migration steps documented in change template |
| MySQL service stops after reboot | Low | Low | `brew services start mysql@8.4` documented in README |
| Peer-tester finds bugs | Medium | Low | Automated regression suite (134 tests + 28 E2E checks) catches regressions quickly |
| Change-request wording misinterpreted | Medium | Medium | **Happened on 21 Dec** (titles only): caught by an independent review on 22 Dec, official document read verbatim, gaps fixed with tests and per-clause verification tables |
| No classmate available for the peer-testing session | Medium | High | Arrange the session on 22 Dec with a coursemate; if it truly cannot happen, state it honestly in the report — never invent issues or screenshots |

## 6. Honest Self-Assessment Against the Rubric (updated 22 Dec 2026)

| Rubric dimension | Points | Current honest estimate | Reason |
|------------------|--------|-------------------------|--------|
| System completeness & engineering quality (30) | 30 | Strong (≈ 27–29 if unbroken) | All mandatory Topic 5 workflows plus the official CR-5A (student rating, admin stats, instructor Low-Satisfaction → Convert-to-FAQ) and CR-5B (strict course scope) implemented and verified (134 backend tests, 15 frontend tests, 28 E2E checks, 14 screenshots); RBAC + ownership; consistent error handling; reproducible setup; clean UI |
| Process milestones, Git & peer testing (25) | 25 | Improving (≈ 15–19 currently, depends on peer testing) | Milestones were late (honest record kept); Git history now spans 18, 19, 21 and 22 Dec with 42 commits (pushed and confirmed in sync after each session); peer testing still pending (needs the student + a classmate); AI log is honest |
| Mid-term change request response (15) | 15 | Strong (≈ 14–15) | First implementation 21 Dec; after the independent review the official Mid-Term Change document was read verbatim and both CRs were corrected/verified on 22 Dec: instructor Low-Satisfaction Questions + Convert-to-FAQ flow (5 integration tests, 3 unit, 3 Vitest, 7 E2E checks) and strict CR-5B FAQ scoping (updated/new tests); per-clause verification tables in both CR records; 134 backend tests, 28 E2E checks |
| Live defence & code mastery (30) | 30 | **Decided by the student's own preparation** | Target Excellent 26–30 requires the student to understand and explain backend logic, SQL, API flow, security and edge cases — study plan in §3 (updated package now covers CR-5A/CR-5B too) |

> A grade is never guaranteed. The biggest lever now is **personal code mastery + Git history +
> honest process evidence**, not more features.
