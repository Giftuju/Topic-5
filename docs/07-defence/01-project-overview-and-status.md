# 1. Project Overview and Current Development Status

## 1.1 The project in one paragraph

**CourseQ** is an *Intelligent Course Material Q&A (Question and Answer) and Knowledge Retrieval
System* built for **Topic 5 (Advanced)** of the 10-day individual Software Project Training
programme. Instructors upload course materials in four formats — text-based **PDF (Portable
Document Format)**, **DOCX (Microsoft Word Open XML Document)**, **TXT (plain text)** and
**MD (Markdown)**. The backend extracts the text, cleans it, splits it into overlapping
**knowledge chunks** (searchable passages) and stores them in **MySQL** with a **FULLTEXT index**
(a database index that maps every word to the rows containing it). A student types a
natural-language question or keywords; the system first checks **FAQs (Frequently Asked Questions
— standard question/answer pairs maintained by instructors and administrators)** and then searches
the chunks, returning the **top five ranked passages** with **highlighted keywords**, **real source
citations** (document title, PDF page number, section heading, chunk number) and a transparent
**relevance score**. Every query and the result shown is saved in the student's private **query
history**. An administrator manages users and roles, course categories, courses, the whole document
repository, FAQs and sees site-wide statistics (including the most frequent and unanswered
questions).

## 1.2 The real-world problem and why the application exists

* Course notes are long and spread over PDFs, Word files, text files and Markdown. Students waste
  time searching page by page for one definition.
* A generic search box cannot tell students *where* an answer came from, so they cannot verify it.
* Instructors repeat the same answers to the same questions every semester instead of recording a
  standard FAQ.
* Lecturers have no overview of which topics students ask about most, or which questions the
  materials fail to answer.

CourseQ answers all four points: searchable chunks from the instructor's own materials, citations
back to the exact document/page/section, prioritised standard FAQ answers, and anonymous query
analytics for administrators.

## 1.3 Users and business objectives

| Role | Who | Main objective on CourseQ |
|------|-----|---------------------------|
| **STUDENT** | Enrolled learner | Find relevant information quickly, with proof of the source; review past questions |
| **INSTRUCTOR** | Lecturer who owns courses | Publish and maintain course materials; record standard FAQs for own courses |
| **ADMIN** | System administrator | Keep the catalogue (categories, courses, users, roles) and repository healthy; oversee FAQ quality and learning analytics |

## 1.4 Mandatory vs optional scope (official Topic 5)

| Feature | Type | Status in CourseQ |
|---------|------|-------------------|
| Three roles with secure login | Mandatory | ✅ Implemented (JWT + BCrypt + role/ownership checks) |
| Student: search/Q&A, passages, personal history | Mandatory | ✅ Implemented |
| Instructor: upload/manage own materials, course FAQs | Mandatory | ✅ Implemented |
| Admin: categories, repository oversight, user roles | Mandatory | ✅ Implemented (+ dashboard statistics) |
| Upload PDF / DOCX / TXT / MD (no OCR) | Mandatory | ✅ Implemented (scanned PDFs fail with clear message) |
| Automatic text extraction → knowledge chunks in DB | Mandatory | ✅ Implemented |
| Retrieval with source citations | Mandatory | ✅ Implemented |
| Full-text mode with highlighted keywords | Mandatory (chosen mode) | ✅ Implemented |
| FAQ prioritised during lookup | Mandatory | ✅ Implemented (strict matching rules) |
| Auto-log queries & results for analysis | Mandatory | ✅ Implemented (history + admin analytics) |
| LLM API (Large Language Model — AI text generation), vector database, Elasticsearch, SQLite FTS, RAG (Retrieval-Augmented Generation) | Optional | ⛔ Not implemented (deliberately postponed) |
| Course enrolment | Not required by documents | ⛔ Not implemented |

## 1.5 Current development status (updated 21 December 2026 — after CR-5A and CR-5B)

> This package was first prepared on 18 December 2026; the status below and the rest of the
> package were updated on 21 December 2026 after implementing the instructor's mid-term change
> requests **CR-5A — Answer Feedback** and **CR-5B — Course-Scoped Filtering**.

### What exists and works right now

| Area | Evidence |
|------|----------|
| Database: **9 tables, 16 foreign keys**, constraints, indexes, FULLTEXT index, seed data | `database/init.sql` executed in MySQL 8.4.13; `information_schema` returns 9 tables / 16 FKs; `database/migrations/CR-5A_answer_feedback.sql` upgrades an existing database |
| Backend: **93 Java source files** (Spring Boot 4.2.1, Java 27) | Compiles; `mvn package` builds `target/course-qa-1.0.0.jar` (~85 MB executable JAR — Java ARchive) |
| Backend automated tests | **124 tests, 0 failures** (73 unit + 51 integration, 16 classes; `cd backend && mvn test`) |
| Frontend: **27 source files** (Vue 3 + Element Plus) | `npm test` → **12 tests passed**; `npm run build` succeeds |
| Browser end-to-end test (real Chrome) | **21 checks passed**; **10 screenshots** saved in `docs/screenshots/` |
| Manual API edge-case checks | 26 checks recorded as executed on 18 Dec (`docs/03-testing/test-plan-and-results.md` MAN-01…MAN-26); schema re-checked on 21 Dec (9 tables / 16 FKs) |
| Mid-term change requests | **CR-5A Answer Feedback** and **CR-5B Course-Scoped Filtering** implemented end-to-end on 21 Dec (`docs/04-change-requests/`) |
| Documentation | README + requirements (incl. FR-8 CR requirements) + traceability + design + test report + AI usage log + glossary + this package |
| Presentation slides | `slides/courseqa-defence-slides.html` — **19 slides** + `slides/README.md` presenting guide |

### Honest timeline and process status

| Item | Status |
|------|--------|
| Real start date of all work | **18 December 2026** (the project folder contained only the two instructor `.docx` files before that) |
| Day 2 design review checkpoint | Artefacts exist (`docs/02-design/`) but were **produced late**, on 18 Dec — not on the official Day 2 |
| Day 5 MVP checkpoint | Working workflow verified on 18 Dec; Git history started 18 Dec (17 commits incl. remote merge), continued 19 Dec (+7) and 21 Dec (+tests, slides and the CR work) — honest real timestamps |
| Git repository | Branch `main`; **35 commits** (17 on 18 Dec, 7 on 19 Dec, 11 on 21 Dec) by `Giftuju <giftujunwa16@gmail.com>`. Last confirmed pushed state `5a8c83d` (27 commits); the CR-5A/CR-5B and documentation commits of 21 Dec are pushed by the student from their Terminal |
| GitHub remote | `https://github.com/Giftuju/Topic-5` (via the VPN proxy `127.0.0.1:7890`) |
| Day 6 requirement-change request | **Implemented 21 Dec 2026** — CR-5A Answer Feedback + CR-5B Course-Scoped Filtering (DB, backend, frontend, tests, docs). The CR titles came from the student's brief; the interpretation is documented in both CR records and should be confirmed with the instructor |
| Day 8 peer testing | **Not yet performed** — requires the student and a classmate; session planned 22 Dec, fixes 23 Dec; will not be fabricated |
| Day 10 final defence | Materials ready (this folder, 126 Q&A, 22 exercises, demo script, 19 slides); student practice and rehearsal from Thursday |

### Known limitations (honest)

* No OCR (Optical Character Recognition — reading text from images): scanned PDFs are stored but end
  in status `FAILED` with the message that OCR is not supported.
* MySQL InnoDB FULLTEXT has no English stemming (e.g. "normalize" vs "normalization"); the
  boolean query uses prefix wildcards (`normaliz*`) to compensate, and FAQ `keywords` cover synonyms.
* Terms shorter than 3 characters (e.g. "AI", "DB") cannot use the FULLTEXT index; a `LIKE`-based
  fallback handles queries made only of such terms.
* DOCX/TXT/MD have no page numbers (none are invented; only DOCX/MD headings give section titles).
* Full Element Plus is imported globally, so the production JavaScript bundle is large (~1 MB
  uncompressed); acceptable on a campus network.
* No load testing beyond observed search durations of 3–84 ms on the sample corpus.
* Answer feedback (CR-5A) is a Helpful / Not helpful rating with an optional 500-character comment;
  it does not change ranking and has no comment moderation. History course filtering (CR-5B) matches
  the course filter stored when the question was asked.
* The instructor's change-request wording was available as titles only; the implemented
  interpretation is stated openly in `docs/04-change-requests/`.

## 1.6 How to run the system (from `README.md`)

```bash
# 0) once: MySQL running and databases initialised
brew services start mysql@8.4
mysql -u root < database/init.sql        # WARNING: drops & recreates course_qa
mysql -u root < database/init-test.sql   # test schema for automated tests

# 1) terminal 1 — backend on http://localhost:8080
cd backend && mvn spring-boot:run

# 2) terminal 2 — frontend on http://localhost:5173
cd frontend && npm run dev
```

**Seed accounts:** `admin / Admin@123`, `instructor1 / Instructor@123` (owns CS301, SE302),
`instructor2 / Instructor@123` (owns CS305, DS310), `student1 / Student@123`,
`student2 / Student@123`. Passwords are stored as BCrypt hashes in `users.password_hash`.

## 1.7 Module-by-module completion status

| Module (official numbering) | Backend classes | Frontend views/components | Status |
|-----------------------------|-----------------|---------------------------|--------|
| 1. User login & role permissions | `AuthController/Service`, `JwtService`, `JwtAuthenticationFilter`, `SecurityConfig`, `CustomUserDetailsService`, `UserPrincipal`, `CurrentUser`, `AdminUserController/UserService` | `LoginView.vue`, `stores/auth.js`, `router/index.js`, `MainLayout.vue`, `ProfileView.vue`, `UsersView.vue` | ✅ Complete |
| 2. Document upload & text extraction | `DocumentController/Service`, `FileValidator`, `DocumentStorage`, `DocumentProcessingService/Dispatcher`, 4 extractors, `TextNormalizer`, `DocumentChunker` | `DocumentManagement.vue`, `InstructorDashboard.vue` | ✅ Complete |
| 3. Knowledge retrieval & Q&A | `QueryAnalyzer`, `PassageRetriever`, `PassageRanker`, `HighlightService`, `KnowledgeChunkRepository`, `SearchController/Service` | `StudentSearchView.vue`, `PassageCard.vue`, `HighlightText.vue` | ✅ Complete |
| 4. Frequently Asked Questions | `Faq`, `FaqRepository`, `FaqMatcher`, `FaqService`, `FaqController` | `FaqManagement.vue`, `FaqAnswerCard.vue` | ✅ Complete |
| 5. Query history | `QueryHistory`, `QueryResultPassage`, repositories, `HistoryService`, `HistoryController` | `HistoryView.vue` | ✅ Complete |
| 6. Course management | `CourseCategory*`, `Course*`, `CourseDtos` | `CoursesView.vue` (student), `CategoriesView.vue`, `AdminCoursesView.vue` | ✅ Complete |
| 7. Administrative dashboard | `AdminStatsService`, `AdminStatsController`, `AdminDtos` | `AdminDashboard.vue` | ✅ Complete |
| Optional AI answer synthesis | — | — | ⛔ Not started (deliberate) |
