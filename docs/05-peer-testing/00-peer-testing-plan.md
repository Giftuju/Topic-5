# Day 8 Peer Testing (Bug Bash) — Plan, Scenarios and Tracker

**Official rule (Course Guidelines §3):** Day 8 is a 1-on-1 peer testing session: each student is
paired to test a classmate's system and must **file at least 3–5 reproducible issues (with
screenshots) on Git Issues**; owners fix and close the issues on Day 9.

**Honesty rule:** nothing in this file may be invented. Issues are recorded only after they have
really been reproduced on the classmate's system, with real screenshots attached to the Git Issue.
Issues received on our repository are fixed only after verification and closed on Day 9.

**Status:** ⏳ **scheduled for Thursday 24 December 2026** — not yet performed as of this plan
update. The practical session was moved from Tuesday 22 December by the student on 22 Dec evening;
the official milestone label remains **Day 8** of the course guidelines (day numbers only, no
calendar dates). Peer testing was **not** performed on 22 Dec. Partner name and repository URL
are filled in only when they are really known; nothing below is evidence until the session
actually happens. See `docs/00-project-management/development-plan.md` §3a for the conflict flag
with the student's earlier personal deadline of Wed 23 Dec evening.

| Session info | Value |
|--------------|-------|
| Date / time | **Thursday 24 December 2026** (exact time to agree with the partner) |
| Partner name | _to fill_ |
| Partner repository URL | _to fill_ |
| Their system type (topic) | _to fill_ |
| My repository URL given to partner | https://github.com/Giftuju/Topic-5 |

---

## 1. Preparation checklist (before the session)

- [ ] Exchange repository URLs and confirm each partner can run the other's system on their own Mac
  (README setup steps, database script, sample accounts — ours are in `README.md` §5–§6).
- [ ] Ask the partner to create the repository owner's test data they can log in with.
- [ ] On our side: fresh state ready → `mysql -u root < database/init.sql`, backend + frontend running.
- [ ] Prepare a scratch area for screenshots (file names like `peer-CS-xx-01.png`), and a browser
  window for the peer's system.
- [ ] Plan ~45–60 minutes: first 5 min demo by both, then 25 min testing each, then file issues.

## 1a. Thursday 24 December — session runbook (quick start)

_(Moved from Tuesday 22 December; the runbook steps are unchanged.)_

### What the partner needs to test CourseQ (quick facts to send them)

* **URL (on this Mac):** frontend `http://localhost:5173`, backend `http://localhost:8080` (the
  frontend proxies `/api` to the backend). Setup steps are in `README.md` §5.
* **Accounts** (seeded; see `README.md` §6): `admin / Admin@123`, `instructor1 / Instructor@123`
  (owns CS301 Database Systems, SE302 Software Engineering), `instructor2 / Instructor@123`
  (owns CS305 Operating Systems, DS310 Introduction to Data Science), `student1 / Student@123`,
  `student2 / Student@123`.
* **Sample files to upload** (in `samples/valid/`): CS301 PDF, SE302 DOCX, CS305 TXT, DS310 MD.
  Invalid files for negative tests are in `samples/invalid/`.
* **What to try first (5-minute demo):** instructor1 uploads the PDF → student1 asks
  "What is database normalization?" → FAQ answer + cited passages → rate the answer → instructor2
  opens **Low Satisfaction** and converts a Not-helpful question to an FAQ → admin dashboard.
* **Scenario sheet for the partner:** section 3 below (A–I), and the issue template
  `01-issue-report-template.md`.

### Run of the session (≈ 50–60 minutes)

1. **0:00–0:05 — exchange.** Partner opens CourseQ at http://localhost:5173 with the accounts
   above; you open the partner's system following their README.
2. **0:05–0:30 — partner tests ours.** Give them section 3 (A–I). Ask them to note every defect
   with the exact steps and a screenshot, and to note anything confusing in the UI/README.
3. **0:05–0:30 — you test theirs.** Use sections 3 A–G adapted to their topic. Collect 3–5 real
   defects with screenshots.
4. **0:30–0:50 — file the issues.**
   * On the **partner's repository**: Issues → New issue → paste `01-issue-report-template.md`,
     fill every section, drag the screenshot into the issue → submit. Target **3–5 issues**.
   * On **our repository** (`https://github.com/Giftuju/Topic-5/issues` → New issue): ask the
     partner to open **3–5 issues** with screenshots using the same template (clearly written from
     the tester's point of view). If the partner cannot use GitHub, they send you the text and
     screenshots, and you open the issue with the first line `Reported by <partner name> during
     peer testing on 2026-12-24` and attach their real screenshot — never invent an issue.
5. **0:50–1:00 — record.** Copy the real issue links into the trackers in sections 4 and 5 and
   fill section 6. Save the real screenshots (filed and received) under `docs/05-peer-testing/`
   with names like `peer-search-01.png` / `received-01.png`.
6. **After the session — send Claude:** the issue links filed and received, the screenshots, and
   any notes (severity, partner's comments). Fixes after the session use this real evidence with
   regression tests and `fix(scope): … (closes #N)` commits.

### Honest rules for today

* If the partner cancels or no classmate is available, write that plainly in section 6 and in the
  daily log — **do not create placeholder issues, fake screenshots or invented partner names**.
* Only defects that were really observed are filed; cosmetic preferences are labelled "Cosmetic".
* Our app state for the session: freshly initialised database (`mysql -u root < database/init.sql`)
  with the four sample documents uploaded during the demo. If the state gets messy mid-session,
  re-run `mysql -u root < database/init.sql` and restart the backend.

## 2. How to write a good issue ("reproducible")

An issue is reproducible when a busy developer can follow it and see the same wrong result:

1. **Specific title** — `[Area] What is wrong` (e.g. `[Search] PDF page citation shows page 0`).
2. **Environment** — OS/browser/roles/URL, test account used.
3. **Preconditions** — data state needed (e.g. "a READY document with at least 2 pages exists").
4. **Numbered steps** — exact clicks/URLs/inputs.
5. **Expected result** — what the specification says should happen.
6. **Actual result** — what really happened (exact message / wrong value).
7. **Evidence** — screenshot attached (or short screen recording) proving the actual result.
8. **Severity** — Blocker / Major / Minor / Cosmetic.
9. **Reproducibility** — "2/2 attempts".

Use the template in `01-issue-report-template.md`. File **3–5 issues** (quality over quantity; do not
pad with duplicates or cosmetic nitpicks if real defects exist).

## 3. Scenario sheet — what to test on a partner's system

Adapt names to the partner's topic; these follow the Topic 5 core areas. For each item record
PASS or an issue number.

### A. Login, roles and permissions

- [ ] Valid login for each role; wrong password rejected with a generic message; empty fields rejected.
- [ ] After logout, pressing Back / opening a protected page does not show protected data.
- [ ] Student cannot reach instructor/admin functions — try direct URLs **and** a direct API request
  with curl using the student token (hidden buttons are not security).
- [ ] One instructor cannot edit or delete another instructor's documents (test with two accounts if
  available).
- [ ] One student cannot read or delete another student's query history (try changing the id in the URL/API).
- [ ] Admin cannot demote/disable/delete themselves or remove the last admin (if applicable).

### B. Document upload and processing

- [ ] Upload one valid file of each supported format (PDF, DOCX, TXT, MD) → status becomes READY
  and chunk count > 0.
- [ ] Upload an unsupported format (e.g. `.exe`/`.rtf`/image) → clear error, no crash.
- [ ] Upload an empty file → clear error.
- [ ] Upload a file whose content does not match the extension (rename a text file to `.pdf`) → rejected.
- [ ] Upload a scanned/no-text PDF → clear failure message (not a crash/HTTP 500).
- [ ] Upload a password-protected or corrupted file → clear failure message; document stays recoverable.
- [ ] Upload a file over the size limit (if feasible) → clear error.
- [ ] Processing status is visible/updates without manual reload; failure reason is readable.

### C. Knowledge retrieval and Q&A

- [ ] Natural-language question about an uploaded document returns relevant answered passage(s).
- [ ] Every result shows a citation (document title; page number only when the format has pages;
  section when a heading exists) — open the original document and verify the citation is true.
- [ ] Keywords are highlighted and match the query.
- [ ] Keyword-only query works.
- [ ] A question about a topic not in any uploaded document returns a clear "no results" state (not
  random passages or a crash).
- [ ] Empty / whitespace-only query is rejected with a clear message.
- [ ] Very long input (e.g. 1000+ characters) is rejected or handled gracefully.
- [ ] Special characters / SQL / HTML in the query (`' OR 1=1 --`, `<script>alert(1)</script>`) cause
  no error and no script execution.
- [ ] Course filter restricts results to that course (if available).
- [ ] Very short terms (2 letters, e.g. "AI"/"OS") behave sensibly and do not match inside unrelated words.

### D. FAQ behaviour

- [ ] Asking a question identical to an FAQ shows the FAQ answer prominently.
- [ ] A genuinely different question does NOT show an irrelevant FAQ above better document passages.
- [ ] Creating, editing and deleting an FAQ works for the authorized role; another instructor cannot
  edit it.
- [ ] Inactive FAQ is not shown to students (if the feature exists).
- [ ] FAQ answers are escaped — HTML typed in an FAQ is displayed as text.

### E. Query history

- [ ] Every search appears in the student's history with the query text and a result count.
- [ ] Previous results can be reopened and match what was shown.
- [ ] History is paginated or complete; newest first.
- [ ] Deleting a document/FAQ still leaves old history readable (or clearly marked as unavailable).
- [ ] Another student's history is not accessible (API + UI).

### F. Administration & data integrity

- [ ] Admin can create/edit/delete categories and courses; deleting a non-empty category/course is
  blocked with a clear message.
- [ ] Duplicate values (same course code/username/email) are rejected with clear messages.
- [ ] Dashboard numbers are consistent with the data (counts match lists).
- [ ] Deleting a document removes it from student search results.
- [ ] No HTTP 500 errors during the whole session (open browser dev tools → Network/Console).

### G. Usability and robustness

- [ ] Loading indicators, empty states, confirmation dialogs for destructive actions.
- [ ] Error messages are readable and not stack traces.
- [ ] Refreshing the browser on a deep page works (no blank page/404).
- [ ] Double-clicking submit does not create duplicates (or is prevented).
- [ ] Keyboard: Enter submits login; buttons are reachable.

### H. Answer feedback, Low-Satisfaction Questions and Convert to FAQ (CR-5A)

- [ ] Student1 rates a search result **Helpful** with a comment → the rating appears in *My History*
      (Feedback column + drawer) and can be changed ("Change feedback").
- [ ] Student1 marks an unanswered query **Not helpful** with a comment → appears in history as Not helpful.
- [ ] An empty comment is accepted; a comment longer than 500 characters is rejected with a clear
      validation message (not a crash).
- [ ] A student cannot rate another student's history entry: `PUT /api/history/<other id>/feedback`
      with student2's token → 403 (try via curl or browser dev tools).
- [ ] instructor2 opens **Low Satisfaction**: sees only questions asked with their own courses
      (CS305 / DS310), with the Not-helpful count, the student comment and "Not converted yet".
- [ ] instructor1 does **not** see instructor2's question; `GET /api/instructor/low-satisfaction?courseId=3`
      as instructor1 → 403; `?courseId=999999` → 400 `INVALID_COURSE_FILTER`.
- [ ] **Convert to FAQ** opens a form prefilled with the question, keywords and course; saving with an
      empty answer is rejected with a clear message.
- [ ] After writing the answer and saving, the row shows `FAQ #<id>`; asking the same question as
      student1 with that course filter returns the new official FAQ answer.
- [ ] Repeating the same FAQ (same question, same course, different case/punctuation) is rejected
      with a readable "already exists … (FAQ #id)" message; the same question in another course is allowed.
- [ ] Admin dashboard still shows feedback counts + "Recent answer feedback" (no student names);
      admin can open **Low Satisfaction** and sees the converted FAQ.
- [ ] A student cannot open `/low-satisfaction` or call `/api/instructor/low-satisfaction` (403/redirect).

### I. Course-scoped filtering (CR-5B, strict)

- [ ] Ask / Search course dropdown groups courses under their **document category**; choosing a
      course returns passages from that course's documents only.
- [ ] With a course selected, **only that course's FAQs** are returned — general (course-less) FAQs
      and other courses' FAQs do not appear; without a course filter the general FAQ
      "How do I search the course materials?" appears.
- [ ] **Course FAQs** page: no filter → 5 active FAQs; choose CS301 → only the 2 CS301 FAQs (general
      FAQ absent); choose CS305 → only 1 FAQ.
- [ ] **My History → Filter by course** shows only entries recorded with that course filter.
- [ ] Unknown course id via API (`/api/faqs?courseId=999999`, `/api/history?courseId=999999`,
      `/api/instructor/low-satisfaction?courseId=999999`, or a search with `"courseId":999999`) →
      400 `INVALID_COURSE_FILTER`, not a crash or an empty 200.
- [ ] Asking a question with "All courses" still searches all READY documents and all active FAQs.

## 4. Tracker — issues I file on the partner's repository

Fill only real issues that were filed on the partner's Git Issues.

| # | Issue title | Partner repo issue link | Severity | Status (open/closed) |
|---|-------------|-------------------------|----------|----------------------|
| 1 | | | | |
| 2 | | | | |
| 3 | | | | |
| 4 | | | | |
| 5 | | | | |

## 5. Tracker — issues the partner files on our repository (fix on Day 9)

| # | Issue (GitHub link) | Summary | Root cause | Fix commit | Regression run | Closed on |
|---|---------------------|---------|------------|------------|----------------|-----------|
| 1 | | | | | | |
| 2 | | | | | | |
| 3 | | | | | | |
| 4 | | | | | | |
| 5 | | | | | | |

**Day 9 fix routine for each received issue:** reproduce → confirm cause in code → write/adjust a
test that fails → fix → run `mvn test` + `npm test` + E2E → commit `fix(scope): … (closes #N)` →
close the issue with a comment referencing the commit.

## 6. Session summary (fill after the session)

| Item | Value |
|------|-------|
| Issues filed on partner's repo (target 3–5) | __ |
| Issues received on our repo | __ |
| What went well | |
| What the partner found confusing in our UI/README | |
| Follow-up work for Day 9 | |
