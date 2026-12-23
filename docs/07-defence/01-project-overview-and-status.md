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

## 1.5 Current development status (updated 24 December 2026, early hours — verified against the official Mid-Term Change document; quality-audit fixes, final verification, peer-testing follow-up)

> This package was first prepared on 18 December 2026 and updated on 21 December 2026 after the
> first implementation of the mid-term change requests **CR-5A — Answer Feedback** and **CR-5B —
> Course-Scoped Filtering**. **On 22 December 2026 the instructor's Mid-Term Change document was
> read verbatim** after an independent review found a mismatch: the official **CR-5A instructor
> flow** (Low-Satisfaction Questions → one-click Convert to official FAQ) was implemented and
> **CR-5B was corrected to strict FAQ scoping** (only the selected course's passages and FAQs;
> general FAQs excluded under a filter). Every official clause is verified in the CR records §8.
> An **evening quality audit** on 22 December fixed two timestamp defects — stale `updatedAt` in
> update responses (`saveAndFlush` in six services) and mixed local/UTC seed timestamps
> (`SET time_zone = '+00:00'` in both SQL scripts) — with regression assertions (`40fa7e6`),
> refreshed screenshots (`8be5640`) and live checks MAN-27…MAN-35. On **23 December 2026 (final
> development day)** the complete verification was re-run on a freshly initialised database
> (`init.sql`): **134 backend tests, 15 frontend tests, build success, 28/28 Chrome E2E checks**,
> 0 console errors, 14 screenshots refreshed (`c26a34b`), **9 tables / 16 foreign keys** and UTC
> seed confirmed — no new defects. **Peer testing** was completed on the evening of 23 December
> 2026 with Anthony Jay (`Anthony-Jay1/Topic-6`): 3 issues filed there (closed by partner), 3
> received on `Giftuju/Topic-5` (#1–#3). #1 and #2 were verified not reproducible with evidence;
> #3 (punctuation-only FAQ question) was fixed in `bfeb82e` with regression assertions; after the
> fix, `mvn test` 134, `npm test` 15 and fresh-DB Chrome E2E 28/28 passed. **Honest limitation:** no
> screenshots were attached in the six GitHub issue bodies.

### What exists and works right now

| Area | Evidence |
|------|----------|
| Database: **9 tables, 16 foreign keys**, constraints, indexes, FULLTEXT index, seed data | `database/init.sql` executed in MySQL 8.4.13; `information_schema` returns 9 tables / 16 FKs; `database/migrations/CR-5A_answer_feedback.sql` upgrades an existing database; fresh `init.sql` re-applied in the 23 Dec final verification (UTC seed matched `UTC_TIMESTAMP()`) |
| Backend: **97 Java source files** (Spring Boot 4.2.1, Java 27) | Compiles; `mvn package` builds `target/course-qa-1.0.0.jar` (~85 MB executable JAR — Java ARchive) |
| Backend automated tests | **134 tests, 0 failures** (77 unit + 57 integration, 18 classes; `cd backend && mvn test`) — re-run in the 23 Dec final verification and after the peer-testing fix on 24 Dec: same result |
| Frontend: **29 source files** (Vue 3 + Element Plus) | `npm test` → **15 tests passed**; `npm run build` succeeds — re-run in the 23 Dec final verification: same result |
| Browser end-to-end test (real Chrome) | **28 checks passed** in the 23 Dec final verification on a fresh database and again after the peer-testing fix on 24 Dec (0 console errors); also 28/28 on 22 Dec evening; **14 screenshots** in `docs/screenshots/` |
| Manual API edge-case checks | **35 checks**: MAN-01…MAN-26 executed 18 Dec; **MAN-27…MAN-35 executed 22 Dec evening after the audit fixes** (UTC seed, fresh `updatedAt` responses, strict scoping, unknown-course 400, Low-Satisfaction access + Convert, feedback validation, upload/search, regression) — `docs/03-testing/test-plan-and-results.md`; schema re-checked 21–22 Dec (9 tables / 16 FKs); UTC seed re-verified 23 Dec; no new curl checks on 23 Dec |
| Mid-term change requests | **CR-5A Answer Feedback** (student rating, admin statistics, **instructor Low-Satisfaction Questions + Convert to official FAQ**) and **CR-5B Course-Scoped Filtering** (**strict**: only the chosen course's passages and FAQs) — verified clause-by-clause against the official document on 22 Dec (`docs/04-change-requests/` §8) |
| Documentation | README + AGENTS.md + requirements (incl. FR-8 CR requirements) + traceability + design + test report + AI usage log (incl. final report §9.1 AI Usage Log (a)–(d)) + glossary + this package |
| Presentation slides | `slides/courseqa-defence-slides.pptx` — **final 23-slide PowerPoint deck** with speaker notes + `slides/README.md` presenting guide (earlier 19-slide HTML preview: `slides/courseqa-defence-slides.html`) |

### Honest timeline and process status

| Item | Status |
|------|--------|
| Real start date of all work | **18 December 2026** (the project folder contained only the two instructor `.docx` files before that) |
| Day 2 design review checkpoint | Artefacts exist (`docs/02-design/`) but were **produced late**, on 18 Dec — not on the official Day 2 |
| Day 5 MVP checkpoint | Working workflow verified on 18 Dec; Git history started 18 Dec (17 commits incl. remote merge), continued 19 Dec (+7), 21 Dec (+12: tests, slides, CR first implementation, docs), 22 Dec (+11: official-document verification and corrections; peer-testing runbook; audit fixes; docs), 23 Dec (+4: final verification screenshots `c26a34b`, final report incl. AI Usage Log, defence/slides, final 23-slide PowerPoint deck) and 24 Dec (+3: peer-testing fix `bfeb82e`, peer-testing evidence/docs, editable draw.io ERD) — honest real timestamps |
| Git repository | Branch `main`; **54 commits** (17 on 18 Dec, 7 on 19 Dec, 12 on 21 Dec, 11 on 22 Dec, 4 on 23 Dec, 3 on 24 Dec) by `Giftuju <giftujunwa16@gmail.com>`. Pushed and confirmed in sync with `origin/main` after each work session (21 Dec: `8dc5bd7`; 22 Dec: 47 commits after the official-document corrections, the audit fixes and the documentation updates; 23 Dec: 50 commits after the final verification and documentation commits, then 51 commits after the final 23-slide PowerPoint deck; 24 Dec: 54 commits after the peer-testing fix `bfeb82e`, evidence updates and editable draw.io ERD) |
| GitHub remote | `https://github.com/Giftuju/Topic-5` (via the VPN proxy `127.0.0.1:7890`) |
| Day 6 requirement-change request | **Implemented 21 Dec 2026 from the titles; corrected and verified against the official Mid-Term Change document on 22 Dec 2026** — CR-5A (student rating + admin stats + instructor Low-Satisfaction Questions → Convert to official FAQ with prefilled form and duplicate handling) and CR-5B (strict course scope: only that course's passages and FAQs; general FAQs excluded under a filter). Verification tables: CR records §8 |
| Day 8 peer testing | **Done 23 Dec 2026 evening** with Anthony Jay (`Anthony-Jay1/Topic-6`): 3 issues filed there (#1–#3, all closed by partner), 3 received on `Giftuju/Topic-5` (#1–#3): **#3** punctuation-only FAQ question fixed `bfeb82e`; **#1** wrong password and **#2** short abbreviations verified not reproducible with evidence and closed. **Honest limitation:** no screenshots attached in the six GitHub issue bodies (see `../05-peer-testing/00-peer-testing-plan.md` §4–§6 and final report §8) |
| Day 10 final defence | Materials finalised (this folder, 130 Q&A, 24 exercises, demo script, 23-slide PowerPoint deck, 14 screenshots; final report incl. §9.1 AI Usage Log finalised 23–24 Dec); student practice and rehearsal before **Friday 25 December** (defence day in the revised personal schedule) |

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
  it does not change ranking automatically and has no comment moderation. The instructor converts
  a Low-Satisfaction Question deliberately by writing the official answer in the prefilled form.
  Low-Satisfaction Questions are grouped by normalised query text; "All courses" questions are
  visible to administrators only.
* History course filtering (CR-5B) matches the course filter stored when the question was asked;
  the search filter is strict (only that course's passages and FAQs). The official English wording
  mentions "a specific course or document category"; the Chinese text and acceptance point specify
  the course (`course_id`), so the filter is course-level with the dropdown grouped by document
  category — no separate category-level filter parameter exists.
* Peer testing (23 Dec): 3 issues were filed on `Anthony-Jay1/Topic-6` and 3 received on ours; one
  real defect (#3, punctuation-only FAQ question) was fixed (`bfeb82e`); #1/#2 were not
  reproducible with evidence. **Limitations:** no screenshots were attached in any of the six
  GitHub issues; 2 of the 3 received issues were not defects (test setup / expected behaviour).
* The 21 Dec implementation was based on the change-request titles only; the official document was
  read verbatim on 22 Dec and the gaps were fixed (recorded honestly in the CR records and daily log).
* Audit fixes (22 Dec evening): update responses use `saveAndFlush` so `updatedAt` is fresh; SQL
  seed scripts set `time_zone = '+00:00'` so seeded timestamps are UTC. Rows seeded in the
  development database before the fix were regenerated by re-running `init.sql`.
* Final verification (23 Dec): re-ran the automated suites and the 28-check E2E on a fresh database
  (no new defects; 0 console errors); MAN-01…MAN-35 were not re-run by curl that day.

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
