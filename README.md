# CourseQ — Intelligent Course Material Q&A and Knowledge Retrieval System

> **Topic 5 (Advanced)** — 10-Day Intensive Individual Software Project Training

CourseQ is an academic knowledge management platform for course materials. Instructors upload
lecture notes and training documents (text-based **PDF**, **DOCX**, **TXT**, **MD**); the system
extracts the text, splits it into searchable **knowledge chunks**, indexes them in MySQL and lets
students ask natural-language questions or search with keywords. Students receive **prioritised
standard FAQ answers** followed by **ranked passages with highlighted keywords and real source
citations** (document title, PDF page number, section heading, chunk number). All searches are
stored in a private personal **query history** that can be filtered by course; students can rate
each answer **Helpful / Not helpful** with an optional comment and browse a **Course FAQs** page;
instructors see a **Low-Satisfaction Questions** list for their courses and can convert any of
those questions into an official FAQ with one click (prefilled, reviewed form). Administrators
oversee users, course categories, courses, the document repository, FAQs and site-wide statistics
(including anonymous answer-feedback counts and recent comments).

![Student search result](docs/screenshots/05-student-search-result.png)

---

## 1. Key Features (Topic 5)

| Role | Capabilities |
|------|--------------|
| **Student** | Secure login; ask a natural-language question or keyword query; filter by course; read prioritised FAQ answers; inspect ranked passages with highlighted keywords and citations; download source documents; browse course materials; **browse Course FAQs scoped to a course (CR-5B)**; review / delete own query history and **filter it by course (CR-5B)**; **rate any answer Helpful / Not helpful with an optional comment and change the rating later (CR-5A)**; change own password |
| **Instructor** | Secure login; upload documents to courses assigned to them; follow processing status (Uploaded → Processing → Ready / Failed); preview chunks; edit metadata, move between own courses, reprocess, download, delete own documents; maintain FAQs for own courses; **view Low-Satisfaction Questions for their own courses and convert any of them into an official FAQ through a prefilled, reviewed form (CR-5A)** |
| **Administrator** | Secure login; dashboard statistics and popular/unanswered queries (aggregated, anonymous) **plus anonymous answer-feedback counts and the latest comments (CR-5A)**; **open Low-Satisfaction Questions for all courses and convert questions to FAQs (CR-5A)**; manage user accounts and roles; manage categories and courses; oversee and manage the whole document repository; maintain any FAQ including general FAQs |

Core workflows implemented:

1. **Document pipeline:** validate extension + real content (magic bytes) + size → store under a generated UUID name → extract text (PDFBox / Apache POI / UTF-8 readers) → normalise → chunk with overlap → store chunks with page/section/offset metadata → mark READY.
2. **Retrieval:** question analysis (tokenise, remove stopwords, sanitise operators) → FAQ matching with strict, explainable thresholds → MySQL InnoDB FULLTEXT candidate generation → explainable Java re-ranking → highlighting → citations → history persistence with snapshots.
3. **History resilience:** when a document, FAQ or course is later deleted, historical results stay readable through stored snapshots and are flagged "source removed".
4. **Answer feedback (CR-5A — official Mid-Term Change, implemented 21 Dec 2026, verified 22 Dec 2026):** one optional rating per history entry (`answer_feedback` table, `PUT /api/history/{id}/feedback`), shown in the student's history and summarised anonymously on the admin dashboard; **instructors view Low-Satisfaction Questions** (`GET /api/instructor/low-satisfaction`, own courses only) and **convert a question to an official FAQ with one click** — a prefilled FAQ form (question, keywords, course, priority) where the instructor writes the official answer and saves it through `POST /api/faqs`; duplicate questions in the same scope are rejected (409 `CONFLICT`).
5. **Course-scoped filtering (CR-5B — official Mid-Term Change, corrected + verified 22 Dec 2026):** the Ask / Search course dropdown (grouped by document category) restricts retrieval strictly to that course — its document passages (`AND d.course_id = :courseId`) and its FAQs only; **general (course-less) FAQs and other courses' FAQs are not recalled under a course filter**. `GET /api/history?courseId=` filters a student's own history, `GET /api/faqs?courseId=` scopes active FAQs strictly, and the **Course FAQs** page exposes this in the UI. Unknown course ids return `400 INVALID_COURSE_FILTER`. Details: `docs/04-change-requests/`.

---

## 2. Technology Stack

| Layer | Technology | Version | Why |
|-------|-----------|---------|-----|
| Language | Java (Oracle JDK) | 27 | Already installed; officially supported by Spring Boot 4.2 (verified via start.spring.io metadata) |
| Backend framework | Spring Boot (Web MVC, Security, Data JPA, Validation) | 4.2.1 | Mature, standard for the course; Spring Boot 4 renamed `spring-boot-starter-web` → `spring-boot-starter-webmvc` |
| Build tool | Apache Maven | 3.10.3 | Installed during Day 1 setup; checksum-verified download from Maven Central |
| Database | MySQL Community Server | 8.4.13 LTS (Homebrew) | Required by the topic; InnoDB FULLTEXT index with `MATCH … AGAINST` |
| PDF parsing | Apache PDFBox | 3.0.8 | Text extraction page by page (real page numbers) |
| DOCX parsing | Apache POI (`poi-ooxml`) | 6.0.1 | Paragraphs, heading styles and tables |
| Auth tokens | JJWT | 0.13.0 | Signed JWT (HS256), BCrypt password hashing via Spring Security |
| Frontend | Vue 3 + Vite + Element Plus + Vue Router + Pinia + Axios | Vue 3.5.47, Vite 8.4.4, Element Plus 2.14.9, Router 5.7.5, Pinia 4.1.1, Axios 1.22.0 | Required stack (Vue 3 + Element Plus) |
| Tests | JUnit 5, Spring Boot Test, Mockito, Vitest + Vue Test Utils, Playwright-core (Chrome) | Spring Boot 4.2.1 test starters, Vitest 5.1.2 | Unit, integration, frontend and real-browser E2E tests |

No optional extensions (LLM API, vector database, Elasticsearch, SQLite FTS) were added; the
mandatory full-text retrieval system was completed first. The architecture leaves room for an
optional LLM synthesis layer (see `docs/01-requirements/requirements-analysis.md`).

---

## 3. Repository Structure

```
course-qa/
├── README.md                     ← this file
├── AGENTS.md                     ← working notes for AI assistants/developers: rules, verified status, schedule, commands, limitations
├── .env.example                  ← optional environment overrides
├── .gitignore
├── database/
│   ├── init.sql                  ← creates `course_qa`, app user, 9 tables, indexes, seed data
│   ├── init-test.sql             ← creates `course_qa_test` schema for the automated tests
│   └── migrations/               ← upgrade scripts for existing databases (CR-5A_answer_feedback.sql)
├── backend/                      ← Spring Boot 4.2.1 / Java 27 / Maven
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/campus/courseqa/
│       │   ├── CourseQaApplication.java
│       │   ├── config/           ← AppProperties, SecurityConfig, AsyncConfig
│       │   ├── common/           ← ApiError, PageResponse, GlobalExceptionHandler, exceptions/
│       │   ├── security/         ← JwtService, JwtAuthenticationFilter, UserPrincipal, CurrentUser
│       │   ├── auth/             ← login, me, change password
│       │   ├── user/             ← User entity, admin user management
│       │   ├── course/           ← categories + courses
│       │   ├── document/         ← upload, validation, processing state machine, service, controller
│       │   ├── storage/          ← DocumentStorage (UUID names, path-traversal protection)
│       │   ├── extraction/       ← 4 extractors, TextNormalizer, DocumentChunker
│       │   ├── knowledge/        ← chunks, QueryAnalyzer, PassageRetriever/Ranker, HighlightService, SearchService, history, answer feedback, low-satisfaction questions
│       │   ├── faq/              ← Faq entity, FaqMatcher, FaqQuestionNormalizer (duplicate key), management service/controller
│       │   └── admin/            ← dashboard statistics
│       ├── main/resources/application.yml
│       └── test/                 ← 134 JUnit tests + application-test.yml + reset-test-data.sql
├── frontend/                     ← Vue 3 + Element Plus (Vite)
│   ├── package.json
│   ├── vite.config.js            ← dev proxy /api → http://localhost:8080
│   ├── src/                      ← api/, stores/, router/, layouts/, components/, views/, utils/, styles/
│   └── tests/                    ← Vitest unit tests + tests/e2e/smoke.e2e.mjs (real Chrome)
├── samples/
│   ├── valid/                    ← 4 demonstration course documents (PDF, DOCX, TXT, MD)
│   ├── invalid/                  ← 8 edge-case files (empty, fake, scanned, locked, corrupted…)
│   └── tools/GenerateSamples.java← reproducible generator for all sample files
├── slides/                       ← final 23-slide PowerPoint deck + guide (earlier 19-slide HTML preview kept)
│   ├── courseqa-defence-slides.pptx ← final PowerPoint deck (16:9, speaker notes on every slide; open in PowerPoint)
│   ├── courseqa-defence-slides.html ← earlier self-contained 19-slide HTML preview (open in Chrome, arrow keys, print to PDF)
│   └── README.md
└── docs/
    ├── 00-project-management/    ← development plan, environment report
    ├── 01-requirements/          ← requirements analysis, requirement traceability matrix
    ├── 02-design/                ← architecture, database design (ERD), workflows, UI wireframes, API spec
    ├── 03-testing/               ← test plan and genuine results
    ├── 04-change-requests/       ← CR-5A answer feedback + CR-5B course-scoped filtering records (verified against the official document on 22 Dec 2026) + template
    ├── 05-peer-testing/          ← Day 8 peer-testing plan, scenario sheet, issue template and trackers
    ├── 06-report/                ← AI usage log, final project report material
    ├── 07-defence/               ← technical understanding package: overview, code reference, 130-question bank, 24 exercises, demo script, glossary
    ├── glossary/                 ← cumulative project technical glossary
    └── screenshots/              ← real screenshots captured by the E2E browser test
```

---

## 4. Prerequisites (verified on this MacBook Air M1, macOS 27, arm64)

| Tool | Version used | Check command |
|------|--------------|---------------|
| Oracle JDK | 27 (`/Library/Java/JavaVirtualMachines/jdk-27.jdk`) | `java -version` |
| Apache Maven | 3.10.3 (`~/tools/apache-maven-3.10.3`, symlinked in `/opt/homebrew/bin/mvn`) | `mvn -version` |
| MySQL Server | 8.4.13 LTS (`brew services start mysql@8.4`) | `mysql --version` |
| Node.js / npm | 26.15.1 / 11.21.3 | `node -v && npm -v` |
| Google Chrome | installed in `/Applications` (used only by the optional E2E test) | — |

If `mysql` is not found in your shell, add `/opt/homebrew/opt/mysql@8.4/bin` to `PATH`
(already added to `~/.zprofile` on this machine).

---

## 5. Reproducible Setup

Run all commands from the `course-qa/` project root.

### Step 1 — Start MySQL

```bash
brew services start mysql@8.4
mysql -u root -e "SELECT VERSION();"
```

### Step 2 — Initialise the databases

```bash
# Main database: drops & recreates `course_qa`, creates app user `course_app`, tables, seed data
mysql -u root < database/init.sql

# Test database schema (needed only for the automated tests)
mysql -u root < database/init-test.sql
```

> ⚠️ `database/init.sql` **deletes and recreates** the `course_qa` database. Re-running it resets
> the system to the seeded demonstration state.

### Step 3 — Start the backend (terminal 1)

```bash
cd backend
mvn spring-boot:run
```

Starts on **http://localhost:8080** after ~3 seconds. Uploaded files are stored in
`backend/data/uploads/`. Hibernate runs with `ddl-auto: validate`, so a schema mismatch fails fast.

### Step 4 — Start the frontend (terminal 2)

```bash
cd frontend
npm install        # first time only
npm run dev
```

Open **http://localhost:5173** in a browser. The Vite dev server proxies `/api` to port 8080.

### Step 5 — Explore

1. Sign in as `instructor1` → **My Documents** → **Upload document** → choose one of the files in
   `samples/valid/` → watch the status change to **Ready**.
2. Sign out, sign in as `student1` → ask *"What is database normalization?"* → see the prioritised
   FAQ answer followed by cited, highlighted passages.
3. Try **My History**, the **Course Materials** page, and finally sign in as `admin` for the
   dashboard, users, categories, courses, repository and FAQ management.

---

## 6. Sample Test Accounts

All passwords are stored as BCrypt hashes in the database (plain text shown only for the demo).

| Username | Password | Role | Notes |
|----------|----------|------|-------|
| `admin` | `Admin@123` | ADMIN | Full administration |
| `instructor1` | `Instructor@123` | INSTRUCTOR | Owns **CS301 Database Systems**, **SE302 Software Engineering** |
| `instructor2` | `Instructor@123` | INSTRUCTOR | Owns **CS305 Operating Systems**, **DS310 Introduction to Data Science** |
| `student1` | `Student@123` | STUDENT | Chidi Okeke |
| `student2` | `Student@123` | STUDENT | Amaka Eze (use to verify history isolation) |

Seeded categories: Computer Science, Software Engineering, Data Science. Seeded FAQs: 5 (four
course FAQs + one general). Seeded accounts use IDs 1–5; new rows start at 100+.

---

## 7. Sample Course Documents

| File | Format | Content | What to demonstrate |
|------|--------|---------|---------------------|
| `samples/valid/CS301_Lecture_Notes_Database_Systems.pdf` | PDF (3 pages, text) | Normalisation, keys, SQL, indexes, ACID, transactions | Page-number citations, 1NF/2NF/3NF, deadlock |
| `samples/valid/SE302_Software_Testing_and_Agile.docx` | DOCX | Verification vs validation, TDD, Agile, Git, estimation + table | Heading-based section citations, table extraction |
| `samples/valid/CS305_Process_Scheduling_Notes.txt` | TXT | Processes, scheduling criteria, FCFS/SJF/SRTF/RR, examples | Plain text paragraphs, "round robin time quantum" |
| `samples/valid/DS310_Hashing_and_Hash_Tables.md` | MD | Hash functions, collision resolution, load factor, code block | Markdown headings become section titles, inline markup stripped |
| `samples/invalid/empty.txt` | invalid | 0 bytes | 400 `EMPTY_FILE` |
| `samples/invalid/fake_document.pdf` / `.docx` | invalid | Text renamed with document extension | 400 `INVALID_FILE_CONTENT` (magic-byte check) |
| `samples/invalid/unsupported_format.rtf` | invalid | RTF | 400 `INVALID_FILE_TYPE` |
| `samples/invalid/binary_as_text.txt` | invalid | NUL bytes inside `.txt` | 400 `INVALID_FILE_CONTENT` |
| `samples/invalid/blank_scanned_page.pdf` | invalid | Valid PDF with one empty page | Uploaded, then **FAILED**: "scanned image; OCR is not supported" |
| `samples/invalid/password_protected.pdf` | invalid | Encrypted PDF | Uploaded, then **FAILED**: "password-protected" |
| `samples/invalid/broken_word_package.docx` | invalid | ZIP with the two expected entries but broken XML | Passes upload validation, then **FAILED**: "corrupted or unreadable" |

Regenerate them at any time (from the project root):

```bash
mvn -q -f backend/pom.xml dependency:build-classpath -Dmdep.outputFile=/tmp/courseqa-cp.txt
java -cp "$(cat /tmp/courseqa-cp.txt)" samples/tools/GenerateSamples.java
```

`GenerateSamples.java` creates the four valid documents and six of the invalid ones; the other
two invalid files (`broken_word_package.docx`, `binary_as_text.txt`) are already committed and
documented in the testing docs.

---

## 8. Running the Tests

| Suite | Command | Result (all suites last run 23 Dec 2026 — final verification on a freshly initialised database) |
|-------|---------|------------------------|
| Backend unit + integration (JUnit 5, real MySQL) | `cd backend && mvn test` | **134 tests, 0 failures** (77 unit + 57 integration, 18 test classes) |
| Frontend unit/component (Vitest + Vue Test Utils) | `cd frontend && npm test` | **15 tests, 0 failures** (4 files) |
| Browser end-to-end (real Chrome via Playwright-core) | `cd frontend && npm run test:e2e` | **28 checks passed** (includes the CR-5A instructor Low-Satisfaction → Convert-to-FAQ flow and strict CR-5B scoping), 14 screenshots saved to `docs/screenshots/` |
| Manual API edge-case checks (curl) | see `docs/03-testing/test-plan-and-results.md` | all recorded as executed |

Requirements for the automated tests:

* MySQL running and both `database/init.sql` **and** `database/init-test.sql` executed.
* Backend tests use the dedicated `course_qa_test` database (profile `test`). Before every test
  the suite resets that database from `backend/src/test/resources/db/reset-test-data.sql`, so the
  main `course_qa` database is never modified.
* Why committed data? MySQL InnoDB only exposes newly inserted rows to its FULLTEXT index after
  the writing transaction **commits** — a real database behaviour discovered during testing
  (see `docs/06-report/ai-usage-log.md`).
* The E2E test expects a freshly initialised `course_qa` database (run `init.sql`) plus both
  servers running (sections 5.3 and 5.4). It uploads the four valid sample documents and performs
  searches, answer ratings (CR-5A), the instructor Low-Satisfaction → Convert-to-FAQ flow (CR-5A),
  strict course-filtered history checks and Course FAQs checks (CR-5B) through the real UI. On a
  non-macOS machine set `CHROME_PATH`.

---

## 9. Configuration

All settings have development defaults in `backend/src/main/resources/application.yml`; override
them with environment variables (see `.env.example`):

| Variable | Default | Meaning |
|----------|---------|---------|
| `DB_HOST`, `DB_PORT`, `DB_NAME` | `localhost`, `3306`, `course_qa` | MySQL location |
| `DB_USERNAME`, `DB_PASSWORD` | `course_app`, `CourseApp@2026` | Least-privilege application user (DML only) |
| `APP_UPLOAD_DIR` | `./data/uploads` | Where uploaded files are stored |
| `APP_PROCESSING_ASYNC` | `true` | Background processing; `false` = process inside the upload request |
| `JWT_SECRET` | dev-only default (≥ 32 bytes) | **Replace outside local development** |
| `JWT_EXPIRATION_MINUTES` | `120` | Token lifetime |
| `SEARCH_MAX_RESULTS` | `5` | Number of ranked passages returned per search |
| `SEARCH_MAX_CANDIDATES` | `50` | FULLTEXT candidates fetched before re-ranking (keep ≥ `SEARCH_MAX_RESULTS`) |
| `SERVER_PORT` | `8080` | Backend HTTP port |

Upload limit: 20 MB (`spring.servlet.multipart.max-file-size` and `app.upload.max-file-size-bytes`).
Retrieval settings: `app.search.max-results` (5 passages), `app.search.max-candidates` (50).

---

## 10. API Overview

Base URL `/api`. All endpoints except `POST /api/auth/login` require `Authorization: Bearer <jwt>`.
Errors always use the same JSON shape: `{ timestamp, status, error, code, message, path, fieldErrors }`.

| Method & path | Roles | Purpose |
|---------------|-------|---------|
| `POST /api/auth/login` | public | Sign in, receive JWT + user info |
| `GET /api/auth/me`, `PUT /api/auth/me/password` | any | Own profile / change password |
| `GET /api/categories` | any | List categories |
| `POST/PUT/DELETE /api/categories[/{id}]` | ADMIN | Category management |
| `GET /api/courses`, `GET /api/courses/{id}` | any | Course catalogue (filter `categoryId`, `instructorId`) |
| `GET /api/courses/mine` | INSTRUCTOR | Courses assigned to the signed-in instructor |
| `POST/PUT/DELETE /api/courses[/{id}]` | ADMIN | Course management |
| `POST /api/documents` (multipart: `file`, `courseId`, optional `title`, `description`) | INSTRUCTOR, ADMIN | Upload + validate + schedule processing |
| `GET /api/documents?courseId=&status=&q=` | INSTRUCTOR (own), ADMIN (all) | Management list |
| `GET /api/documents/course/{courseId}` | any | READY documents of one course |
| `GET /api/documents/{id}` | any (READY) / owner, ADMIN (all states) | Metadata |
| `PUT /api/documents/{id}` | owner, ADMIN | Edit title/description, move between own courses |
| `DELETE /api/documents/{id}` | owner, ADMIN | Delete document, chunks and stored file |
| `POST /api/documents/{id}/reprocess` | owner, ADMIN | Re-run extraction/chunking |
| `GET /api/documents/{id}/chunks?page=&size=` | owner, ADMIN | Chunk preview (processing info) |
| `GET /api/documents/{id}/download` | any (READY) / owner, ADMIN | Download original file |
| `POST /api/search` `{ query, courseId? }` | any | FAQ + passage retrieval, recorded in history; with `courseId` **only that course's passages and FAQs are recalled** (general FAQs excluded); unknown course → 400 `INVALID_COURSE_FILTER` |
| `GET /api/faqs?courseId=&documentId=` | any | Active FAQs; with `courseId` returns **only that course's FAQs** (general FAQs only when no course filter); unknown course → 400 `INVALID_COURSE_FILTER` |
| `GET /api/faqs/manage`, `POST /api/faqs`, `PUT/DELETE /api/faqs/{id}` | INSTRUCTOR (own courses/own FAQs), ADMIN (all) | FAQ maintenance; creating/updating an FAQ with the same normalised question in the same scope → 409 `CONFLICT` naming the existing FAQ |
| `GET /api/history?page=&size=&courseId=`, `GET/DELETE /api/history/{id}` | owner only | Personal query history (optional `courseId` filter, CR-5B; unknown course → 400 `INVALID_COURSE_FILTER`); detail includes stored feedback |
| `PUT /api/history/{id}/feedback` `{ helpful, comment? }` | owner only | **CR-5A:** create or update the rating (Helpful / Not helpful + optional comment ≤ 500 chars) of one of your history entries |
| `GET /api/admin/stats` | ADMIN | Dashboard statistics + popular/unanswered queries + anonymous answer-feedback counts and latest comments (CR-5A) |
| `GET /api/instructor/low-satisfaction?courseId=` | INSTRUCTOR (own courses only; another course → 403), ADMIN (all courses + unfiltered questions) | **CR-5A (official):** aggregated "Low-Satisfaction Questions" (≥ 1 Not-helpful rating) with counts, latest comment, suggested keywords and FAQ conversion status; unknown course → 400 `INVALID_COURSE_FILTER` |
| `GET/POST /api/admin/users`, `PUT/DELETE /api/admin/users/{id}`, `PUT /api/admin/users/{id}/password` | ADMIN | User & role management |

Full request/response details: `docs/02-design/api-specification.md`.

---

## 11. Security Summary

* **Passwords:** BCrypt (strength 10) via `BCryptPasswordEncoder`; policy = 8–72 chars with upper, lower, digit, special.
* **Authentication:** stateless JWT (HS256, ≥ 256-bit secret, 120 min default); the filter reloads the user from the database on every request so role changes and disabled accounts apply immediately.
* **Authorization:** `@PreAuthorize` role checks on controllers **plus** ownership checks in services (document owner / course instructor / FAQ scope / history owner). Students never see non-READY documents.
* **Uploads:** extension whitelist, magic-byte and ZIP-structure validation, strict UTF-8 check, 20 MB cap, generated UUID filenames, path-traversal guard (`resolveSafely`), original filename never used on disk.
* **Injection/XSS:** JPA parameter binding and alphanumeric-only tokenisation for the FULLTEXT boolean query; highlighting is returned as offsets and rendered with Vue text interpolation (no `v-html`).
* **Errors:** global `@RestControllerAdvice` returns consistent safe messages; stack traces and SQL never reach the client.
* **Feedback (CR-5A):** a student can rate only their own history entry (service ownership check → 403/404); comments are stored as plain text (≤ 500 chars) and rendered escaped by Vue; admin statistics and the instructor Low-Satisfaction list never include the student's id or name.
* **Instructor Low-Satisfaction list (CR-5A):** `@PreAuthorize` INSTRUCTOR/ADMIN plus service ownership — instructors see only questions recorded with their own courses; questions asked with "All courses" are administrator-only; another course → 403.
* **Course scoping (CR-5B):** the `course_id` condition is applied in candidate SQL and in FAQ matching; general FAQs are excluded under a course filter; the course id is validated on search, FAQ listing, history filter and the low-satisfaction list.
* **Database:** least-privilege `course_app` user (SELECT/INSERT/UPDATE/DELETE only), FK constraints, CHECK constraints, unique keys, `ON DELETE SET NULL` snapshots for history.
* **Secrets:** environment variables with development defaults; `.env` files ignored by Git.

---

## 12. Known Limitations & Optional Extensions

* No OCR: scanned/image-only PDFs end in the FAILED state with a clear message.
* Exact-term retrieval: MySQL InnoDB FULLTEXT has no English stemmer; prefix wildcards (`normaliz*`) compensate for inflections but synonyms rely on FAQ keywords. An optional LLM synthesis layer (RAG) could be added later using the retrieved passages as grounded context; the application stays fully functional without it.
* Document processing is single-node local file storage (as required); no distributed storage.
* DOCX page numbers are not invented — only heading-based section titles are recorded; PDF page numbers are real.
* Full Element Plus is imported globally (larger JS bundle, acceptable for a campus LAN deployment).
* Answer feedback (CR-5A) is a simple Helpful / Not helpful rating with an optional comment; it does not automatically re-rank passages or create FAQ suggestions, and comments have no moderation beyond the 500-character limit. "Low-Satisfaction Questions" groups by normalised query text (paraphrases appear separately); questions asked with "All courses" are visible to administrators only; the official FAQ answer is written by the instructor in the prefilled form (nothing is auto-generated).
* History course filtering (CR-5B) matches the course filter recorded when the question was asked (entries asked with "All courses" are not assigned to a course); it is single-select.
* The official Mid-Term Change document was read verbatim on 22 December 2026; both change requests were corrected and verified clause-by-clause (see `docs/04-change-requests/`, verification tables §8). The English CR-5B wording mentions "a specific course or document category"; the Chinese text and acceptance point specify the course (`course_id`), so the filter is course-level with the dropdown grouped by document category — there is no separate category-level filter parameter.

---

## 13. Documentation Index

| Document | Path |
|----------|------|
| Requirements analysis (official vs engineering decisions) | `docs/01-requirements/requirements-analysis.md` |
| Requirement traceability matrix | `docs/01-requirements/requirement-traceability-matrix.md` |
| Development plan & honest status / recovery plan | `docs/00-project-management/development-plan.md` |
| Environment verification report | `docs/00-project-management/environment-report.md` |
| Honest daily work log | `docs/00-project-management/daily-log.md` |
| Change request records (CR-5A Answer Feedback — incl. instructor Low-Satisfaction → Convert to FAQ; CR-5B Course-Scoped Filtering — strict FAQ scope) | `docs/04-change-requests/CR-5A-answer-feedback.md`, `CR-5B-course-scoped-filtering.md` (both with official verification tables §8; + blank template) |
| Day 8 peer-testing plan & issue template | `docs/05-peer-testing/00-peer-testing-plan.md`, `01-issue-report-template.md` |
| System architecture | `docs/02-design/system-architecture.md` |
| Database design & ERD | `docs/02-design/database-design.md`; editable draw.io version `docs/02-design/CourseQ-ERD.drawio` (PNG preview `docs/02-design/CourseQ-ERD.png`) |
| Core business workflows & state diagrams | `docs/02-design/workflows.md` |
| UI wireframes | `docs/02-design/ui-wireframes.md` |
| API specification | `docs/02-design/api-specification.md` |
| Test plan, cases and genuine results | `docs/03-testing/test-plan-and-results.md` |
| AI usage log (honest) | `docs/06-report/ai-usage-log.md` |
| Project technical glossary | `docs/glossary/project-technical-glossary.md` |
| **Technical understanding package (progress presentation, code walkthrough, Q&A bank, exercises, demo script)** | `docs/07-defence/README.md` |
| **Presentation slides — final 23-slide PowerPoint deck + presenting guide** | `slides/courseqa-defence-slides.pptx`, `slides/README.md` (earlier 19-slide HTML preview: `slides/courseqa-defence-slides.html`) |
| Screenshots captured by the E2E test | `docs/screenshots/` |
