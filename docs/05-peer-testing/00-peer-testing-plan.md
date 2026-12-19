# Day 8 Peer Testing (Bug Bash) — Plan, Scenarios and Tracker

**Official rule (Course Guidelines §3):** Day 8 is a 1-on-1 peer testing session: each student is
paired to test a classmate's system and must **file at least 3–5 reproducible issues (with
screenshots) on Git Issues**; owners fix and close the issues on Day 9.

**Honesty rule:** nothing in this file may be invented. Issues are recorded only after they have
really been reproduced on the classmate's system, with real screenshots attached to the Git Issue.
Issues received on our repository are fixed only after verification and closed on Day 9.

**Status:** ⏳ not yet performed (as of 19 December 2026). Pairing, partner's repository URL and
the session date are filled in when they are known.

| Session info | Value |
|--------------|-------|
| Date / time | _to fill when scheduled_ |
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
