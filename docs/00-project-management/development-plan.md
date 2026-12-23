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
| P0 | ~~Provide Git identity, create logical commits, push to GitHub~~ ✅ done (54 commits across 18–24 Dec; remote github.com/Giftuju/Topic-5; peer testing + fixes completed 23–24 Dec) | Keep committing only genuine follow-up work |
| P0 | Student walks through the codebase using the glossary + architecture docs + defence guide; runs the app and every test personally; explains modules aloud | Before any checkpoint/defence |
| P1 | ~~Prepare `docs/07-defence/` (15 files), demo script, 130-question bank, 24 exercises, glossary~~ ✅ done and updated 23 Dec to the verified official CR state and final verification; **student must study and rehearse it** | Before defence (Fri 25 Dec) |
| P1 | ~~Create presentation slides~~ ✅ done 23 Dec 2026 — final **23-slide PowerPoint deck** `slides/courseqa-defence-slides.pptx` (16:9, speaker notes, annotated result slide, ERD-style DB diagram) + `slides/README.md`; earlier 19-slide HTML preview kept | Before defence (Fri 25 Dec) |
| P1 | ~~Compile final project report material from the `docs/` sources (`docs/06-report/final-project-report.md`)~~ ✅ done 23 Dec — finalised incl. §9.1 concise AI Usage Log (a)–(d); screenshot counts corrected; finalised; peer-testing evidence added 24 Dec | Done 24 Dec |
| P2 | ~~Instructor's change requests CR-5A and CR-5B: analyse, implement across DB/backend/frontend, regression tests, records~~ ✅ done 21 Dec — **confirm the interpretation with the instructor** | Done |
| P2 | ~~Day 8 peer testing: run the prepared test scenarios against a classmate's system, file 3–5 reproducible Git Issues with screenshots; record received issues in `docs/05-peer-testing/`~~ ✅ done 23 Dec 2026 evening with Anthony Jay (`Anthony-Jay1/Topic-6`): 3 issues filed there (all closed by partner), 3 received here (#1–#3). **Honest limitation:** no screenshots were attached in the six GitHub issue bodies | Done 23 Dec (session) |
| P2 | ~~Day 9: fix peer-reported bugs, re-run regression suite, close issues~~ ✅ done 24 Dec 2026 early hours — #3 real defect fixed (`bfeb82e`), #1/#2 verified not reproducible and closed with evidence; regression 134 / 15 / 28 pass | Done 24 Dec |
| P3 | Optional AI answer synthesis (only if time remains **after** everything mandatory is polished) | Not implemented (honest) |

## 3a. Official Milestones vs Revised Personal Schedule (updated 24 December 2026)

**Official milestones (instructor's documents).** The Guidelines and the project topic bank label
the checkpoints by **day number only** — they contain no calendar dates (Day 2 Design Review; Day 5
MVP & Git repository; Day 6 change request → completed by Day 8; Day 8 peer testing with 3–5 issues
and screenshots; Day 9 fixes; Day 10 final defence, 5–8 minutes). The table below keeps those
official labels; the calendar dates are the student's own schedule.

**Conflict flag (kept on record):** the student's earlier personal completion deadline was
**Wednesday 23 December 2026 (evening)**. On 22 December the student planned to hold the practical
peer-testing session on **Thursday 24 December 2026**. In the event the session was held on the
**evening of Wednesday 23 December 2026** (within the earlier deadline): the student filed three
issues on `Anthony-Jay1/Topic-6` at 20:20–20:21 CST and the partner filed three issues on our
repository at 23:49–23:51 CST. The follow-up triage and the one fix (`bfeb82e`) landed just after
midnight (00:00–00:15 CST on Thursday 24 December 2026), so that small amount of follow-up work
fell a few minutes past Wednesday evening. This is a personal scheduling matter, not a change to
the instructor's documents; it is recorded honestly here and in the final report. Nothing was
simulated or fabricated.

| Date (revised personal schedule) | Official milestone content | Work | Status |
|----------------------------------|----------------------------|------|--------|
| **Mon 21 Dec** | Day 6 change requests | CR-5A + CR-5B first implementation (end-to-end) | ✅ done (see daily log) |
| **Tue 22 Dec (early hours)** | Day 6 change requests | Official-document verification and correction: CR-5A instructor flow (Low-Satisfaction Questions + Convert to FAQ with prefilled form and duplicate handling), strict CR-5B FAQ scoping; tests → 134 backend / 15 Vitest / 28 E2E checks, 14 screenshots; docs, defence package and slides updated; commits `11816aa`, `be7f35a`, `bbe5571`, `556295c` + docs; pushed | ✅ done |
| **Tue 22 Dec (evening)** | Day 5 / Day 6 quality review | Status review against `AGENTS.md`-style working rules, Guidelines, topic bank and the Mid-Term Change document; `AGENTS.md` created; live audit found and fixed 2 defects (**stale `updatedAt` in update responses** → `saveAndFlush` in six services; **mixed local/UTC seed timestamps** → `SET time_zone = '+00:00'` in `init.sql` and `reset-test-data.sql`) with regression assertions; manual HTTP checks MAN-27…MAN-35; full regression 134 / 15 / 28; screenshots refreshed; commits `40fa7e6`, `8be5640` + docs; pushed | ✅ done (see daily log) |
| **Wed 23 Dec — FINAL DEVELOPMENT DAY** | Remaining mandatory work + final verification | **Done:** final verification on a freshly initialised database — backend 134 tests, frontend 15 tests, build success, Chrome E2E 28/28 (0 console errors), 14 screenshots refreshed (`c26a34b`); DB 9 tables / 16 foreign keys, UTC seed verified; final report finalised incl. mandatory concise **AI Usage Log (a)–(d)** (§9.1) and corrected screenshot counts; defence package, slides, AGENTS.md, README, traceability and test plan updated; final 23-slide PowerPoint deck added (evening). **Late evening:** peer-testing session with Anthony Jay (`Anthony-Jay1`): 3 issues filed on `Anthony-Jay1/Topic-6`, 3 issues received on `Giftuju/Topic-5` (#1–#3) | ✅ done (4 commits on 23 Dec; see daily log) |
| **Thu 24 Dec** | **Day 9 fixes** + defence preparation | **Done (early hours):** peer-testing issues triaged — #1 wrong password and #2 short abbreviations verified not reproducible with evidence; #3 punctuation-only FAQ question fixed (`bfeb82e`) with regression assertions; `mvn test` 134, `npm test` 15, fresh-DB Chrome E2E 28/28 pass; evidence recorded; GitHub issues commented/closed; defence preparation continues for Friday | ✅ peer-testing follow-up done (3 commits on 24 Dec incl. editable draw.io ERD); defence prep ongoing |
| **Fri 25 Dec** | Day 10 final defence | Individual defence (5–8 minutes) and questions | ⏳ scheduled |

**Status of the schedule:** all planned development and peer-testing work is done. The
peer-testing session originally planned for Tue 22 Dec was moved and was finally held on
**Wed 23 Dec 2026 in the evening** (before the planned Thu 24 Dec slot); the Day 9 triage/fix and
evidence were completed in the early hours of Thu 24 Dec. The final development day (Wed 23 Dec)
was completed as planned. Only defence preparation for Friday 25 December remains.

**Requires the student's own participation:** the peer-testing session itself was completed with
classmate Anthony Jay on 23 Dec 2026. The remaining student task is preparing for and delivering the
individual defence on Friday 25 December — rehearsing the live demo (23-slide PowerPoint deck +
running app) and the code explanation / Q&A.

## 4. Checkpoint Readiness Checklist

| Checkpoint | Ready now? | What is still needed |
|------------|-----------|----------------------|
| Design review (Day 2 content) | ✅ content ready, ⚠️ late | Present ERD, flowcharts, wireframes, plan as "produced 18 Dec, not on official Day 2" |
| MVP & Git check (Day 5 content) | ✅ working MVP verified; ⚠️ Git history started on 18 Dec (15 logical commits, single day — not multi-day) | Demo the workflow live; push to GitHub; keep committing each new stage on later days |
| Change request (Day 6) | ✅ implemented 21 Dec; **re-verified against the official Mid-Term Change document verbatim on 22 Dec** | CR-5A (student rating + admin stats + **instructor Low-Satisfaction Questions → Convert to official FAQ**) and CR-5B (**strict**: only the selected course's passages and FAQs; general FAQs excluded under a filter) — every official clause verified (CR records §8) |
| Peer testing (Day 8) | ✅ done 23 Dec 2026 evening (evidence limitations noted) | Real session with Anthony Jay (`Anthony-Jay1/Topic-6`): 3 issues filed there (all closed by partner), 3 received on ours (#1–#3): #3 real defect fixed `bfeb82e`, #1/#2 verified not reproducible and closed with evidence. **No screenshots were attached in the six issue bodies** — honest limitation recorded in `docs/05-peer-testing/` §6 and final report §8 |
| Final defence (Day 10) | ✅ materials ready, ⏳ student practice | 15-file package (finalised 23 Dec), demo script, 130 Q&A, 24 exercises, 23-slide PowerPoint deck, 14 screenshots; student rehearsal through Fri 25 Dec (defence day in the revised schedule) |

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
| No classmate available for the peer-testing session | Medium | High | **Resolved 23 Dec 2026:** the session was held with Anthony Jay (`Anthony-Jay1/Topic-6`); 3 issues filed and 3 received. The six issue bodies had no attached screenshots and two received issues were not defects — recorded honestly rather than hidden |

## 6. Honest Self-Assessment Against the Rubric (updated 24 Dec 2026, after peer-testing follow-up)

| Rubric dimension | Points | Current honest estimate | Reason |
|------------------|--------|-------------------------|--------|
| System completeness & engineering quality (30) | 30 | Strong (≈ 27–29 if unbroken) | All mandatory Topic 5 workflows plus the official CR-5A (student rating, admin stats, instructor Low-Satisfaction → Convert-to-FAQ) and CR-5B (strict course scope) implemented and verified (134 backend tests, 15 frontend tests, 28 E2E checks, 14 screenshots); the evening audit on 22 Dec found and fixed two timestamp defects (stale `updatedAt` in update responses; mixed local/UTC seed timestamps) with regression assertions; the final verification on 23 Dec re-ran everything on a freshly initialised database (134 backend, 15 frontend, 28/28 E2E, 0 failures; 9 tables / 16 FKs; UTC seed) with no new defects; RBAC + ownership; consistent error handling; reproducible setup; clean UI |
| Process milestones, Git & peer testing (25) | 25 | Fair–good (≈ 17–21 honestly) | Milestones were late (honest record kept); Git history spans 18–24 Dec with **54 commits** (pushed and confirmed in sync after each session); peer testing was completed on 23 Dec 2026 with Anthony Jay (`Anthony-Jay1/Topic-6`): 3 issues filed (closed by partner), 3 received (one real defect fixed `bfeb82e`, two verified not reproducible). Honest caveats: no screenshots were attached in the six GitHub issue bodies and two received issues were not defects; AI log is honest (final report §9.1) |
| Mid-term change request response (15) | 15 | Strong (≈ 14–15) | First implementation 21 Dec; after the independent review the official Mid-Term Change document was read verbatim and both CRs were corrected/verified on 22 Dec: instructor Low-Satisfaction Questions + Convert-to-FAQ flow (5 integration tests, 3 unit, 3 Vitest, 7 E2E checks) and strict CR-5B FAQ scoping (updated/new tests); per-clause verification tables in both CR records; 134 backend tests, 28 E2E checks |
| Live defence & code mastery (30) | 30 | **Decided by the student's own preparation** | Target Excellent 26–30 requires the student to understand and explain backend logic, SQL, API flow, security and edge cases — study plan in §3 (updated package now covers CR-5A/CR-5B too) |

> A grade is never guaranteed. The biggest lever now is **personal code mastery + Git history +
> honest process evidence**, not more features.
