# 14. Short Progress Demonstration Script for the Instructor

**Target duration:** about 4–5 minutes (demo 3–4 min + 1 min honest status and questions).
**Goal of this meeting:** show the working core workflow, prove the engineering quality with real
evidence, and state the current project status honestly.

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
#    cd frontend && npm run test:e2e        # takes ~40 s, leaves 4 READY docs + 3 history rows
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
4. Click the example chip **Separate chaining vs open addressing**.
   > "This one is keyword search. Top result is the DS310 Markdown file with the section citation
   > **Collision Resolution** — no page number because Markdown has no pages; we never invent citations."
5. Type `What is the capital of France?` → Search.
   > "When nothing matches we show a clear empty state with suggestions, and the query is still
   > recorded so the administrator can see it as a knowledge gap."

### 1:20 – 1:45 · Student: private query history with snapshots

6. Sidebar **My History** → point at the table → click **View** on "What is database normalization?".
   > "The history entry stores snapshots: the FAQ answer shown at the time and the passage text,
   > citations and highlighted terms. If the instructor later edits or deletes a document or FAQ, the
   > history still shows what the student saw and marks the source as removed. History is private —
   > `student2` calling the same history id gets HTTP 403, which my tests verify."

### 1:45 – 2:45 · Instructor: upload, processing states, chunks, FAQ management

7. Header avatar → **Sign out**. Login as `instructor1`.
   > "Instructor dashboard: my courses CS301 and SE302, my documents, chunk counts."
8. Sidebar **My Documents** → **Upload document** → Course `CS301 — Database Systems` → choose
   `samples/valid/CS301_Lecture_Notes_Database_Systems.pdf` → click **Upload and process**.
   (If the document is already listed as Ready from the pre-loaded state, upload the TXT or simply
   continue — or mention "I can upload live if you want, it takes about four seconds".)
   > "The upload validates the extension, the real file content — magic bytes for PDF, ZIP entries
   > for DOCX, UTF-8 for text — and the 20 MB limit, stores it under a generated UUID name, inserts
   > a row with status UPLOADED, and processing runs on a background thread pool: PROCESSING then
   > READY with seven chunks. The table polls every two seconds."
9. Click **Chunks** on the PDF row.
   > "Chunks are sentence-packed, at most 1200 characters with 200 characters overlap. Each chunk
   > keeps its real PDF page number, character offsets and word count; for DOCX and Markdown the
   > nearest heading becomes the section title."
10. Sidebar **FAQ Management** → point at the table.
    > "Instructors maintain FAQs only for their own courses; administrators can maintain any FAQ and
    > general ones. The matcher uses strict rules — exact, overlap, single-term, keyword-assisted —
    > so an irrelevant FAQ never pushes out document passages."

### 2:45 – 3:20 · Administrator: dashboard and user management

11. Sign out → login as `admin`.
    > "Dashboard: users by role, categories, courses, documents by status, chunks, FAQs, queries in
    > the last seven days and no-result queries. Most frequent questions and unanswered questions
    > are aggregated anonymously — no student names. Recent documents with uploader and status."
12. Sidebar **Users** → point at the list.
    > "Admin can create accounts, change roles, disable accounts and reset passwords. You cannot
    > demote or delete yourself, the last active administrator is protected, and users who own
    > courses or documents cannot be deleted — they are disabled instead."

### 3:20 – 4:00 · Evidence and honest status (no clicks, or open docs)

> "Engineering evidence: 118 backend tests pass against real MySQL — unit tests for the chunker,
> ranking formula, FAQ rules, extractors, JWT and upload validation, plus integration tests through
> MockMvc for permissions and the full search/history flow. 12 frontend tests and a 14-check real
> Chrome end-to-end test pass and saved eight screenshots. Twenty-six manual API edge cases are
> recorded, including scanned PDF, password-protected PDF, corrupted DOCX, fake PDF, empty file,
> path traversal and cross-user access attempts.
>
> Honest status: I started implementation on 18 December. The system is working, but the Day 2 and
> Day 5 checkpoints were not met on time. The Git history on GitHub now shows 24 commits across
> 18 and 19 December — honestly dated, not backdated — and I keep adding commits on each real work
> day. The Day 6 change request has not been announced yet. I am ready to implement it across
> database, backend and frontend when it is given."

### 4:00+ · Invite questions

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

---

## 3. Commands to show test evidence live (optional, fast)

```bash
# Backend (≈ 30 s) — expect: Tests run: 118, Failures: 0, Errors: 0, Skipped: 0 — BUILD SUCCESS
cd backend && mvn -B test | tail -25

# Frontend unit tests (≈ 1 s) — expect: Test Files 3 passed, Tests 12 passed
cd ../frontend && npm test

# Real-browser E2E (≈ 40 s; resets nothing — run on freshly initialised course_qa) — expect 14 PASS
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
* **"What works right now?"** — Every mandatory Topic 5 workflow, verified by 118 backend tests,
  12 frontend tests, a 14-check real-browser E2E run and 26 recorded manual API checks.
* **"What is not finished?"** — A longer multi-day history (24 commits through 19 Dec are already
  pushed to GitHub), the Day 6 change request (not yet announced), Day 8 peer testing, final report
  compilation, optional AI answer synthesis, and my personal defence preparation — which this
  package is part of.
