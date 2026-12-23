# CourseQ — Technical Understanding Package

**Purpose:** everything the student (and any tutor or reviewer) needs in order to understand the
**actual** CourseQ codebase, present progress to the instructor, and answer technical questions
honestly. Every file, class, constant, SQL statement and test result mentioned in this package
exists in this repository and was executed on 18, 19, 21, 22, 23 and 24 December 2026. The package was
first prepared on 18 December, **updated on 21 December 2026** after implementing the mid-term
change requests **CR-5A — Answer Feedback** and **CR-5B — Course-Scoped Filtering**, **updated on
22 December 2026 (evening)** after the official-document verification, the quality-audit fixes
(fresh `updatedAt` responses, UTC seed timestamps) and the schedule revision, **finalised on
23 December 2026** (final development day) after the final verification pass on a freshly
initialised database, and **updated on 24 December 2026 (early hours)** after the peer-testing
follow-up (issue triage, fix `bfeb82e`, evidence).

> **Honest status reminder:** implementation started on 18 December 2026. The system is complete
> and verified (mandatory Topic 5 features + CR-5A + CR-5B), but the official Day 2 / Day 5
> milestones were not met on time. **Peer testing (Day 8) was completed on the evening of
> Wednesday 23 December 2026** with classmate Anthony Jay (`Anthony-Jay1/Topic-6`): the student
> filed 3 issues there (all closed by partner) and received 3 issues on `Giftuju/Topic-5`
> (#1–#3). Two received issues were verified not reproducible; **#3 (punctuation-only FAQ
> question) was confirmed and fixed in `bfeb82e`** with regression assertions. Honest limitation:
> no screenshots were attached in any of the six GitHub issues. The final development day
> (23 Dec) and the peer-testing follow-up (24 Dec early hours) are complete (134 backend tests,
> 15 frontend tests, 28/28 Chrome E2E after the fix; **54 commits** across 18–24 Dec 2026,
> author Giftuju, remote https://github.com/Giftuju/Topic-5). The **official Mid-Term Change
> document was read verbatim on 22 December 2026**; the CR-5A instructor flow was completed and
> CR-5B corrected to strict FAQ scoping (see the CR records §8). The individual defence is
> **Friday 25 December 2026**; the schedule detail is in
> `../00-project-management/development-plan.md` §3a. See `01-project-overview-and-status.md`.

## How the 17 requested items map to this package

| # | Requested item | File in this folder |
|---|----------------|---------------------|
| 1 | Project overview and current development status | `01-project-overview-and-status.md` |
| 2 | Complete project directory structure | `02-directory-structure.md` |
| 3 | Every technology used and why it was selected | `03-technology-stack.md` |
| 4 | System architecture diagram | `04-architecture-and-database.md` §1 (also `../02-design/system-architecture.md`) |
| 5 | Actual database tables, fields, constraints, relationships | `04-architecture-and-database.md` §2–§4 (deeper: `../02-design/database-design.md`) |
| 6 | Complete Entity Relationship Diagram (ERD) | `04-architecture-and-database.md` §5 (also `../02-design/database-design.md` §1 and editable draw.io `../02-design/CourseQ-ERD.drawio` / `CourseQ-ERD.png`) |
| 7 | Authentication and authorization implementation | `05-auth-and-security.md` |
| 8 | Document uploading, validation, extraction and chunking | `06-document-pipeline.md` |
| 9 | Actual search algorithm and relevance score (with formulas) | `07-search-faq-history.md` §1–§3 |
| 10 | FAQ matching and query history storage | `07-search-faq-history.md` §4–§6 |
| 11 | Frontend-to-backend communication with actual API examples | `08-api-and-frontend.md` §1–§3 |
| 12 | All important backend classes and frontend components | `09-backend-class-reference.md` and `08-api-and-frontend.md` §4 |
| 13 | Actual problems encountered and how they were resolved | `10-problems-and-resolutions.md` |
| 14 | Short progress demonstration script for the instructor | `11-progress-demo-script.md` |
| 15 | At least 100 project-specific questions with reference answers | `12-question-bank.md` (**130 questions**, incl. Q121–Q130 on the official CR-5A/CR-5B flows) |
| 16 | Practical coding exercises based on the actual source code | `13-coding-exercises.md` (**24 exercises** + solutions; 17–24 cover the CR-5A/CR-5B flows) |
| 17 | Complete technical glossary | `14-glossary.md` (also `../glossary/project-technical-glossary.md`) |

## Supporting documents already in the repository

| Topic | Path |
|-------|------|
| Official requirements vs engineering decisions | `../01-requirements/requirements-analysis.md` |
| Requirement traceability matrix | `../01-requirements/requirement-traceability-matrix.md` |
| API specification (all endpoints, request/response JSON) | `../02-design/api-specification.md` |
| Workflow and state diagrams | `../02-design/workflows.md` |
| UI wireframes + screenshot references | `../02-design/ui-wireframes.md` |
| Test plan, 134 backend + 15 frontend + 28 E2E + 35 manual results (26 on 18 Dec + 9 on 22 Dec) | `../03-testing/test-plan-and-results.md` |
| Change request records (CR-5A Answer Feedback, CR-5B Course-Scoped Filtering — both with verbatim official text and verification tables §8) | `../04-change-requests/CR-5A-answer-feedback.md`, `CR-5B-course-scoped-filtering.md` |
| Presentation slides — final **23-slide PowerPoint deck** + presenting guide (earlier 19-slide HTML preview kept) | `../../slides/courseqa-defence-slides.pptx`, `../../slides/README.md` (`../../slides/courseqa-defence-slides.html`) |
| Honest AI usage log | `../06-report/ai-usage-log.md` |
| Final project report material | `../06-report/final-project-report.md` |
| Honest daily work log | `../00-project-management/daily-log.md` |
| Environment verification report | `../00-project-management/environment-report.md` |
| Development plan, recovery plan, rubric self-assessment | `../00-project-management/development-plan.md` |
| Real screenshots captured by the E2E browser test | `../screenshots/01-login.png` … `14-student-converted-faq.png` (14 screenshots) |
| Root README: setup, accounts, tests | `../../README.md` |

## How to study this package (suggested order for the student)

1. Read `01` and `03` to be able to describe the project in one minute.
2. Run the application and follow `11-progress-demo-script.md` twice with the real UI.
3. Read `04` and `05`; then open `database/init.sql` side by side.
4. Read `06`, `07`; open `DocumentProcessingService.java`, `PassageRanker.java`, `FaqMatcher.java`.
5. Read `08`, `09`; open the files named in each table row. Read `07` §11 for the CR-5A/CR-5B walkthrough and the two records in `../04-change-requests/`.
6. Read `10`; be ready to tell each problem as a mini story (symptom → cause → fix → proof).
7. Answer `12-question-bank.md` aloud **without** looking at the answers; then check.
8. Do the exercises in `13-coding-exercises.md` yourself in the IDE before reading the solutions.
9. Keep `14-glossary.md` open while studying; every acronym is expanded there.

## Terminology convention used in this package

Every acronym is written with its full meaning and a plain-language explanation at first use, for
example: **JWT (JSON Web Token — a signed token that proves who you are without the server storing
a session)**. The complete list is in `14-glossary.md`.
