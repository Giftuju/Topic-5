# 14. Demonstration Script for the Instructor

**Updated 21 December 2026** for the final project state, including the mid-term change requests
**CR-5A — Answer Feedback** and **CR-5B — Course-Scoped Filtering** (the additions are marked
`(CR-5A)` / `(CR-5B)` and can be skipped if time is short).

**Target duration:** about 5–6 minutes (demo ≈ 4–5 min + ≈ 1 min honest status and questions); the
final defence slot is 5–8 minutes, so the optional parts can be expanded or trimmed.
**Goal:** show the complete working workflow, prove the engineering quality with real evidence, and
state the project status honestly.

---

## 0. Before the instructor arrives (5-minute checklist)

```bash
cd "/Users/mac/Documents/School Files/3rd Year/1st Sems/2 weeks project/course-qa"

# 1) MySQL running?
mysql -u root -e "SELECT VERSION();"
#    If not: brew services start mysql@8.4

# 2) Clean demonstration state (WARNING: resets course_qa to seeded accounts/courses/FAQs)
rm -rf backend/data/uploads
mysql -u root < database/init.sql

# 3) Backend (terminal 1)
cd backend && mvn spring-boot:run          # wait for "Started CourseQaApplication"

# 4) Frontend (terminal 2)
cd frontend && npm run dev                 # http://localhost:5173

# 5) Browser: open http://localhost:5173/login, zoom 100 %, close other tabs
# 6) Optional quick pre-check (same as the E2E test, fills all sample data + screenshots):
#    cd frontend && npm run test:e2e        # takes ~40 s, leaves 4 READY docs + 3 history rows + 2 feedback rows
```

**Recommended choice:** do step 6 *before* the meeting if you want a guaranteed pre-loaded state
(4 READY documents: CS301 PDF, SE302 DOCX, CS305 TXT, DS310 MD). If the live upload works (it does
in the E2E), you can also reset with `init.sql` and upload live during the demo — it takes about
4 seconds per document. Keep the `docs/screenshots/` folder open in a second window as visual
backup in case the network/MySQL misbehaves.

**Accounts to have ready:** `student1 / Student@123`, `student2 / Student@123`,
`instructor1 / Instructor@123`, `admin / Admin@123`.

---

## 1. Demonstration script (say this, click that)

### 0:00 – 0:25 · Introduction (no clicks)

> "My project is Topic 5 — Intelligent Course Material Q&A and Knowledge Retrieval System, called
> CourseQ. Instructors upload PDF, DOCX, TXT and Markdown course materials. The backend extracts the
> text, splits it into overlapping knowledge chunks stored in MySQL with a FULLTEXT index, and
> students ask natural-language questions. The system shows prioritised standard FAQ answers first,
> then the most relevant passages with highlighted keywords and real citations — document, page,
> section and chunk. Every query is stored privately in the student's history, and administrators
> get a dashboard over users, courses, materials and aggregated popular/unanswered questions."

### 0:25 – 1:20 · Student: question → FAQ → cited passages → highlighting

1. On the login page click **Use** on the `student1` row → **Sign in** (lands on *Ask / Search*).
2. Type: `What is database normalization?` → click **Search**.
3. Point at the screen while saying:
   > "First the prioritised standard FAQ answer from the database. Below it, five ranked passages.
   > The top passage comes from the CS301 lecture notes PDF, **Page 1**, chunk 2, with relevance **90**
   > — hover the score to see the formula: 45 % full-text relevance, 30 % term coverage, 15 % phrase
   > proximity, 10 % section match. Matched keywords are highlighted with `<mark>`."
4. **(CR-5A)** Scroll to the "Was this answer helpful?" card under the result → type
   `Clear explanation with an example` → click **Helpful**.
   > "This is the mid-term change CR-5A, Answer Feedback. A student can rate the answer they got —
   > Helpful or Not helpful, with an optional comment of up to 500 characters. The rating is saved
   > against this history entry; pressing again or using Change feedback updates the same row instead
   > of creating duplicates, and a student can only rate their own history entry — the backend
   > returns 403 otherwise."
5. Click the example chip **Separate chaining vs open addressing**.
   > "This one is keyword search. Top result is the DS310 Markdown file with the section citation
   > **Collision Resolution** — no page number because Markdown has no pages; we never invent citations."
   *(Optional: choose DS310 in the course list before clicking the chip to show the existing search
   course filter.)*
6. Type `What is the capital of France?` → Search.
   > "When nothing matches we show a clear empty state with suggestions, and the query is still
   > recorded so the administrator can see it as a knowledge gap."
   *(Optional CR-5A: type `No matching material yet` → **Not helpful**.)*

### 1:20 – 2:00 · Student: private query history, feedback and course filter

7. Sidebar **My History** → point at the table (Feedback column shows **Helpful** / **Not helpful**) →
   click **View** on "What is database normalization?".
   > "The history entry stores snapshots: the FAQ answer shown at the time and the passage text,
   > citations and highlighted terms. If the instructor later edits or deletes a document or FAQ, the
   > history still shows what the student saw and marks the source removed. History is private —
   > `student2` calling the same history id gets HTTP 403, which my tests verify. The drawer also
   > shows the feedback I just saved, and it can be changed here."
8. **(CR-5B)** Close the drawer → in **Filter by course** choose `DS310 — Introduction to Data
   Science` → only the two questions asked with that course filter remain (an unknown course id
   sent directly to the API returns 400 `INVALID_COURSE_FILTER`).
   > "This is CR-5B, Course-Scoped Filtering. The filter runs in SQL on the caller's own rows — the
   > user id comes from the JWT, so it can never return another student's history."
9. **(CR-5B)** Sidebar **Course FAQs** → shows 5 active FAQs → choose `CS301 — Database Systems` →
   3 FAQ(s): the two CS301 FAQs plus the general FAQ.
   > "The second half of CR-5B: a Course FAQs page for students, scoped by course, while general
   > FAQs that are not tied to a course stay visible for every course. Both list endpoints validate
   > the course id and return 400 INVALID_COURSE_FILTER for an unknown course."

### 2:00 – 2:50 · Instructor: upload, processing states, chunks, FAQ management

10. Header avatar → **Sign out**. Login as `instructor1`.
   > "Instructor dashboard: my courses CS301 and SE302, my documents, chunk counts."
11. Sidebar **My Documents** → **Upload document** → Course `CS301 — Database Systems` → choose
   `samples/valid/CS301_Lecture_Notes_Database_Systems.pdf` → click **Upload and process**.
   (If the document is already listed as Ready from the pre-loaded state, upload the TXT or simply
   continue — or mention "I can upload live if you want, it takes about four seconds".)
   > "The upload validates the extension, the real file content — magic bytes for PDF, ZIP entries
   > for DOCX, UTF-8 for text — and the 20 MB limit, stores it under a generated UUID name, inserts
   > a row with status UPLOADED, and processing runs on a background thread pool: PROCESSING then
   > READY with seven chunks. The table polls every two seconds."
12. Click **Chunks** on the PDF row.
   > "Chunks are sentence-packed, at most 1200 characters with 200 characters overlap. Each chunk
   > keeps its real PDF page number, character offsets and word count; for DOCX and Markdown the
   > nearest heading becomes the section title."
13. Sidebar **FAQ Management** → point at the table.
    > "Instructors maintain FAQs only for their own courses; administrators can maintain any FAQ and
    > general ones. The matcher uses strict rules — exact, overlap, single-term, keyword-assisted —
    > so an irrelevant FAQ never pushes out document passages."

### 2:50 – 3:30 · Administrator: dashboard, answer feedback and user management

14. Sign out → login as `admin`.
    > "Dashboard: users by role, categories, courses, documents by status, chunks, FAQs, queries in
    > the last seven days and no-result queries. Most frequent questions and unanswered questions
    > are aggregated anonymously — no student names. Recent documents with uploader and status."
    Scroll down → **(CR-5A)** point at the **Answer feedback** card (total, *N helpful · M not
    helpful*) and the **Recent answer feedback** table (question, rating, comment, time — no student
    names).
    > "CR-5A also adds anonymous feedback analytics: the counts and the five latest ratings with
    > their optional comments, so I can see which answers students found helpful without exposing
    > who rated what."
15. Sidebar **Users** → point at the list.
    > "Admin can create accounts, change roles, disable accounts and reset passwords. You cannot
    > demote or delete yourself, the last active administrator is protected, and users who own
    > courses or documents cannot be deleted — they are disabled instead."

### 3:30 – 4:30 · Evidence and honest status (no clicks, or open docs)

> "Engineering evidence: 124 backend tests pass against real MySQL — 73 unit tests for the chunker,
> ranking formula, FAQ rules, extractors, JWT and upload validation, and 51 integration tests
> through MockMvc for permissions, the search/history flow, answer feedback and course-scoped
> filtering. 12 frontend tests and a 21-check real Chrome end-to-end test pass and saved ten
> screenshots. Twenty-six manual API edge cases are recorded, including scanned PDF,
> password-protected PDF, corrupted DOCX, fake PDF, empty file, path traversal and cross-user
> access attempts.
>
> Mid-term changes: the two change requests, CR-5A Answer Feedback and CR-5B Course-Scoped
> Filtering, are implemented end-to-end — database migration for the new answer_feedback table,
> backend endpoints with ownership checks, frontend screens, new integration tests and browser
> checks, with a full change record for each.
>
> Honest status: I started implementation on 18 December. The system is working, but the Day 2 and
> Day 5 checkpoints were not met on time. The Git history shows 35 commits across 18, 19 and
> 21 December — honestly dated, not backdated — and each real work day adds commits. Peer testing
> with a classmate is scheduled for 22 December and any issues found will be fixed on 23 December;
> nothing is claimed before it actually happens."

### 4:30+ · Invite questions

> "Which part would you like me to open — the security configuration, the ranking method, or the
> database schema?"

---

## 2. Edge cases you can offer if the instructor asks for more

| Instructor might ask | Do this | Expected result |
|----------------------|---------|-----------------|
| "Show an invalid upload." | *My Documents* → Upload → choose `samples/invalid/fake_document.pdf` | Red error: "The file extension is .pdf but the content is not a valid PDF document" (400 `INVALID_FILE_CONTENT`) |
| "Show a scanned PDF." | Upload `samples/invalid/blank_scanned_page.pdf` | Row becomes **Failed** with "No extractable text was found. The PDF may be a scanned image; OCR is not supported" |
| "Show a corrupted Word file." | Upload `samples/invalid/broken_word_package.docx` | **Failed** "The DOCX file appears to be corrupted or unreadable" |
| "Can a student do this?" | As student1, open browser dev tools/curl: `curl -X POST localhost:8080/api/documents -H "Authorization: Bearer <student token>" -F courseId=1 -F file=@samples/valid/CS305_Process_Scheduling_Notes.txt` | `403 FORBIDDEN` — role check is on the backend |
| "Can student2 read student1's history?" | Login as student2 → open `http://localhost:5173/history/1` (or curl `GET /api/history/1` with student2 token) | UI shows only student2's own empty history; API returns 403 "You can only view your own query history" |
| "Can instructor2 edit instructor1's document?" | As instructor2 call `PUT /api/documents/1` (curl) or observe instructor2's list contains only own docs | 403 "You can only manage documents that you uploaded" |
| "What happens if a document is deleted?" | Delete a document as its owner, then open student1's old history entry | Passages still readable, badge "Source document removed", warning alert in the drawer |
| "Is the database least-privilege?" | `mysql -u course_app -p'CourseApp@2026' course_qa -e "CREATE TABLE x(id INT);"` | `ERROR 1142 … CREATE command denied` |
| "Show CR-5A (answer feedback)." | In *My History* open an entry → rate Helpful / Not helpful with a comment → check the Feedback column and the admin dashboard | Rating saved and updated in place; admin sees counts + comment, no student name |
| "Show CR-5B (course-scoped filtering)." | History **Filter by course**; **Course FAQs** with a course selected; `curl "localhost:8080/api/history?courseId=999999" -H "Authorization: Bearer <student token>"` | Only that course's entries / its FAQs + general FAQ; API returns `400 INVALID_COURSE_FILTER` |
| "Can student2 rate student1's answer?" | `curl -X PUT localhost:8080/api/history/1/feedback -H "Authorization: Bearer <student2 token>" -H "Content-Type: application/json" -d '{"helpful":true}'` | `403 FORBIDDEN` "You can only view your own query history" |

---

## 3. Commands to show test evidence live (optional, fast)

```bash
# Backend (≈ 30 s) — expect: Tests run: 124, Failures: 0, Errors: 0, Skipped: 0 — BUILD SUCCESS
cd backend && mvn -B test | tail -25

# Frontend unit tests (≈ 1 s) — expect: Test Files 3 passed, Tests 12 passed
cd ../frontend && npm test

# Real-browser E2E (≈ 40 s; run on freshly initialised course_qa) — expect 21 PASS
npm run test:e2e
```

---

## 4. Emergency troubleshooting during the demo

| Problem | Quick fix |
|---------|-----------|
| Page shows "Cannot reach the server" | Backend not running: `cd backend && mvn spring-boot:run` and wait for `Started CourseQaApplication` |
| Login fails for every account | Database was modified: `mysql -u root < database/init.sql`, then re-upload the four files from `samples/valid/` |
| Upload never becomes Ready | Check terminal 1 for processing WARN/ERROR lines; click **Reprocess**; check `backend/data/uploads` exists and is writable |
| Port 8080 or 5173 already in use | `lsof -ti:8080 \| xargs kill` (or 5173) then start again |
| Search returns nothing | Confirm documents show **Ready** in *My Documents* and no course filter is selected |
| MySQL not running | `brew services start mysql@8.4`, wait 3 s, `mysql -u root -e "SELECT 1;"` |
| Demo state messed up | Re-run `mysql -u root < database/init.sql`; if the browser shows stale data press hard reload (Ctrl/⌘+Shift+R) |
| Internet down | Everything is local — no internet is needed during the demo; GitHub is not used |

---

## 5. One-sentence answers for the three most likely opening questions

* **"What did you build?"** — A full-stack course-material Q&A system: Spring Boot 4 + MySQL 8
  backend with FULLTEXT retrieval and explainable ranking, Vue 3 + Element Plus frontend, three
  roles, document pipeline with four format extractors, FAQ prioritisation, private history and an
  admin dashboard.
* **"What works right now?"** — Every mandatory Topic 5 workflow plus the two mid-term changes
  CR-5A (answer feedback) and CR-5B (course-scoped filtering), verified by 124 backend tests,
  12 frontend tests, a 21-check real-browser E2E run and 26 recorded manual API checks.
* **"What is not finished?"** — Day 8 peer testing with a classmate (scheduled 22 Dec, fixes
  23 Dec), the final report compilation, optional AI answer synthesis (not implemented), and my
  personal defence preparation — which this package supports.
