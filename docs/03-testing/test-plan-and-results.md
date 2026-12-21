# Test Plan and Genuine Test Results

**Execution date:** 18 December 2026
**Environment:** Apple M1, macOS 27, Oracle JDK 27, Maven 3.10.3, MySQL 8.4.13 (Homebrew), Node 26.15.1, Chrome (headless via playwright-core 1.66.1).
**Honesty rule:** every result below was actually executed; nothing is marked passed without an observed run.

---

## 1. Testing Strategy

| Level | Tool | Scope | Count / result |
|-------|------|-------|----------------|
| Unit tests | JUnit 5 + Mockito | Query analysis, highlighting, ranking formula, FAQ rules, chunking, normalisation, extractors on real sample files, JWT, storage path safety, file validator | 73 tests — **all pass** |
| Integration tests | JUnit 5 + `@SpringBootTest` + MockMvc + real MySQL (`course_qa_test`) | Real HTTP layer, Spring Security filters, JPA/Hibernate, native FULLTEXT SQL, transactions | 45 tests — **all pass** |
| Frontend tests | Vitest + @vue/test-utils + jsdom | Highlight segmentation, safe component rendering (XSS), formatting/citation helpers | 12 tests — **all pass** |
| End-to-end browser | playwright-core + real Chrome | Full UI workflow across all three roles, polling status, screenshots | 14 checks — **all pass** |
| Manual API edge cases | curl + mysql CLI | Invalid uploads, processing failures, permission matrix, deletion snapshot SQL inspection, least-privilege DB user | MAN-01 … MAN-26 — **all executed as recorded** |

**Backend total: 118 tests, 0 failures, 0 errors, 0 skipped** (last full run 21 Dec 2026, `mvn test`, Surefire 3.6.1).
Commands: `cd backend && mvn test` · `cd frontend && npm test` · `cd frontend && npm run test:e2e`.

---

## 2. Automated Backend Tests (118)

| Test class | Type | Tests | What is verified |
|------------|------|------:|------------------|
| `knowledge.QueryAnalyzerTest` | Unit | 8 | Stopword removal, short-term split, operator/SQL character sanitising, de-duplication, 12-term cap, blank/all-stopword/too-long rejection |
| `knowledge.HighlightServiceTest` | Unit | 7 | Prefix matching, offsets, longest-term highlight, short terms whole-word only, phrase score, null/empty inputs, case-insensitivity, query-term order of `matchedTerms` |
| `knowledge.PassageRankerTest` | Unit | 5 | Exact weighted formula (90.0 and 42.5 examples), LIKE-fallback rescaling + false-positive drop (81.8182), max results, empty candidates, tie-breaking by coverage |
| `faq.FaqMatcherTest` | Unit | 10 | Exact = 1.0, irrelevant FAQ rejected, F1 overlap, single-term rule, keyword-assisted rule, course scoping, global FAQ, priority tie-break, max 3 results |
| `extraction.TextNormalizerTest` | Unit | 6 | NFKC, NBSP/zero-width/whitespace collapse, BOM, strict UTF-8 rejection, word count, truncation |
| `extraction.DocumentChunkerTest` | Unit | 7 | Metadata, ≤1200 chars, overlap between chunks, page ranges, null pages, long-sentence splitting, empty input, termination |
| `extraction.ExtractorsTest` | Unit | 10 | Real PDF (pages 1–3), blank scanned PDF, password PDF, DOCX headings + table rows from sample file, broken DOCX, TXT paragraphs, MD headings/lists/code/inline cleanup, registry |
| `security.JwtServiceTest` | Unit | 6 | Round-trip token, tampered token, foreign secret, expired token, short secret rejected, non-positive expiry rejected |
| `storage.DocumentStorageTest` | Unit | 5 | UUID filename, traversal/name rejection, no deletion outside root, missing file 404, quiet delete |
| `document.FileValidatorTest` | Unit | 9 | All four valid formats, uppercase extension, empty, unsupported, magic-byte/ZIP mismatch, binary/non-UTF-8 text, size limit, extension parsing, friendly messages |
| `AuthSecurityIntegrationTest` | IT | 12 | Login token shape, generic 401, validation, missing/invalid token 401, `/me`, category admin-only, admin endpoints closed, management list closed to students, password change flow, weak password, disabled account login, password reuse rejected |
| `DocumentIntegrationTest` | IT | 9 | Upload all 4 formats → READY + chunks, chunk metadata, students/other instructors forbidden (upload/read/edit/delete/chunks), invalid uploads 400 codes, unreadable files → FAILED with reasons + student 404, download bytes/header, update + move + FAQ-linked move conflict, delete removes chunks, reprocess, invalid status filter 400 |
| `SearchAndHistoryIntegrationTest` | IT | 11 | FAQ + cited passages + highlights, MD section citation, course filter + FAQ exclusion, NO_RESULTS recorded, short-term whole-word fallback, invalid query errors, history privacy (403), pagination order, document deletion keeps snapshots, FAQ deletion keeps snapshot, history page-size clamp |
| `FaqIntegrationTest` | IT | 7 | Instructor own-course scope, admin global/any, management list scope, document-course consistency + derived course, inactive FAQ hidden and unmatched, linked-document deletion sets NULL, validation |
| `AdminManagementIntegrationTest` | IT | 6 | Category uniqueness + restrict delete, course validations + code uniqueness + delete guard, user validation/duplicates/reset password/self-protection/delete guard, list filters, stats aggregation (counts, top queries, unanswered), course catalogue filters |
| **Total** | | **118** | **0 failures** |

Execution log excerpt (last full run, 21 Dec 2026):

```
Tests run: 9,  Failures: 0, Errors: 0 -- DocumentIntegrationTest
Tests run: 12, Failures: 0, Errors: 0 -- AuthSecurityIntegrationTest
Tests run: 11, Failures: 0, Errors: 0 -- SearchAndHistoryIntegrationTest
Tests run: 6,  Failures: 0, Errors: 0 -- JwtServiceTest
Tests run: 10, Failures: 0, Errors: 0 -- FaqMatcherTest
Tests run: 9,  Failures: 0, Errors: 0 -- FileValidatorTest
Tests run: 5,  Failures: 0, Errors: 0 -- DocumentStorageTest
Tests run: 8,  Failures: 0, Errors: 0 -- QueryAnalyzerTest
Tests run: 7,  Failures: 0, Errors: 0 -- HighlightServiceTest
Tests run: 5,  Failures: 0, Errors: 0 -- PassageRankerTest
Tests run: 7,  Failures: 0, Errors: 0 -- FaqIntegrationTest
Tests run: 6,  Failures: 0, Errors: 0 -- AdminManagementIntegrationTest
Tests run: 6,  Failures: 0, Errors: 0 -- TextNormalizerTest
Tests run: 7,  Failures: 0, Errors: 0 -- DocumentChunkerTest
Tests run: 10, Failures: 0, Errors: 0 -- ExtractorsTest
Tests run: 118, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

> **Re-run on 19 Dec 2026** after the same-day code-quality fixes (`fix(search)`, `refactor(security)`,
> `refactor(backend)`, `chore(config)`): `Tests run: 113, Failures: 0, Errors: 0, Skipped: 0` — the new
> test is `HighlightServiceTest.matchedTermsFollowQueryTermOrder`. Frontend tests (12) are unchanged.

> **Re-run on 21 Dec 2026** after adding five edge-case integration tests (password reuse rejected,
> invalid document-status filter, history page-size clamp, FAQ survival after linked-document
> deletion, course catalogue filters): `Tests run: 118, Failures: 0, Errors: 0, Skipped: 0`.

### Defects found by these tests during development (all fixed before the final run)

1. `FaqMatcherTest.faqOfAnotherCourseIsExcludedByCourseFilter` — single-term query "What is a deadlock?" did not match an FAQ whose question had three content words (recall 1/3 < 0.5). **Fix:** single-term rule requires recall ≥ 1/3; when several rules apply the highest score is kept.
2. Several integration tests returned NO_RESULTS after uploading in the same transaction. **Root cause (verified by SQL experiment):** InnoDB FULLTEXT indexes only expose rows after commit. **Fix:** dedicated `course_qa_test` database with committed data and a reset script before each test (`@Sql`).
3. `DocumentIntegrationTest.deletingADocumentRemovesItsChunks…` and history tests failed with `TransientPropertyValueException`. **Root cause:** bulk chunk delete left managed chunk entities pointing at the deleted document in the persistence context. **Fix:** `@Modifying(flushAutomatically = true, clearAutomatically = true)` + delete chunks before reloading the document; `deleteById` after the bulk delete.
4. Wrong expectations in AI-written tests (word count 12 vs 13; DOCX heading includes its number "1. Software Testing Fundamentals"; prefix "normaliz" matches both "normalization" and "normalized"; ranker cannot return more results than candidates). **Fix:** expectations corrected after inspecting actual output — the production code was right.

---

## 3. Frontend Tests (12)

| File | Tests | Verified |
|------|------:|----------|
| `tests/highlight.spec.js` | 5 | Empty ranges, splitting, unsorted/overlapping ranges, invalid/out-of-bounds ranges ignored, empty text |
| `tests/HighlightText.spec.js` | 3 | `<mark>` wrapping; **XSS:** `<script>`/`<img onerror>` rendered as plain text, no script/img elements; plain rendering |
| `tests/format.spec.js` | 4 | File sizes, citation text (never invents page numbers; "Pages 2–4" range), status mapping, API error message extraction |

Result: `Test Files 3 passed (3) · Tests 12 passed (12)`.

---

## 4. Browser End-to-End Test (14 checks, real Chrome, 18 Dec 2026)

`cd frontend && npm run test:e2e` (fresh `course_qa` database, backend on 8080, Vite on 5173)

| # | Check | Result | Evidence |
|---|-------|--------|----------|
| 1 | Login page shows sign-in form and demo accounts | PASS | `01-login.png` |
| 2 | Instructor1 uploads PDF (CS301) and DOCX (SE302); both reach READY by polling | PASS | `03-instructor-documents.png` |
| 3 | Instructor FAQ management lists seeded FAQs | PASS | `04-instructor-faqs.png` |
| 4 | Instructor2 uploads TXT (CS305) and MD (DS310); both reach READY | PASS | — |
| 5 | Student question shows prioritised FAQ answer | PASS | `05-student-search-result.png` |
| 6 | Top passage cites CS301 document and "Page 1" | PASS | `05-student-search-result.png` |
| 7 | Matched keywords highlighted | PASS (6 highlighted words) | `05-student-search-result.png` |
| 8 | Keyword search returns DS310 markdown passage with "Collision Resolution" section citation | PASS | — |
| 9 | No-result query shows informative empty state | PASS | — |
| 10 | History lists previous searches | PASS | — |
| 11 | History detail shows saved FAQ answer and passages | PASS | `06-student-history-detail.png` |
| 12 | Admin dashboard shows statistics, popular queries, unanswered questions, recent documents | PASS | `07-admin-dashboard.png` |
| 13 | User management lists accounts | PASS | `08-admin-users.png` |
| 14 | No console errors, page errors or HTTP 5xx responses during the whole run | PASS | — |

First E2E runs failed twice and were fixed: (a) assertion checked "Prioritised standard answer" while CSS `text-transform: uppercase` made `innerText()` return capitals; (b) missing `/favicon.ico` produced a 404 console error — a real `favicon.svg` was added.

---

## 5. Manual API Edge-Case Checks (curl against the running async backend)

All executed on 18 Dec 2026 between 09:21 and 09:24 (before the final database reset); outputs were observed directly.

| ID | Requirement / case | Request | Expected | Actual | Status |
|----|--------------------|---------|----------|--------|--------|
| MAN-01 | Login all seeded roles | `POST /api/auth/login` ×5 | 200 + JWT | 200, token lengths 171–185 | PASS |
| MAN-02 | Unauthenticated access | `GET /api/auth/me`, `/api/courses` | 401 `UNAUTHENTICATED` | 401 + JSON | PASS |
| MAN-03 | Invalid token / wrong password / disabled user | various | 401 | 401; generic "Invalid username or password"; disabled user 401 | PASS |
| MAN-04 | Cross-role & ownership matrix | student upload; instructor2 upload to course 1; instructor2 PUT/DELETE/chunks doc 1; student2 read history #1; student admin stats; student documents list | 403 | all 403 with specific messages ("You can only upload documents to courses assigned to you", "You can only manage documents that you uploaded", "You can only view your own query history", …) | PASS |
| MAN-05 | Upload 4 valid formats (async) | multipart POST `/api/documents` | 201 UPLOADED → READY | 201 `UPLOADED`; after ~4 s READY with chunks 7 (PDF), 5 (DOCX), 3 (TXT), 3 (MD) | PASS |
| MAN-06 | Natural-language search | `POST /api/search` "What is database normalization?" | FAQ #1 + passage p.1 | `FAQ_AND_PASSAGES`, FAQ score 1.0, top passage 90.0 (p.1, 6 highlights), 84 ms | PASS |
| MAN-07 | No-result query | "What is the capital of France?" | `NO_RESULTS` + history row | `NO_RESULTS`, historyId 5, recorded | PASS |
| MAN-08 | Course filter | "deadlock" with `courseId:1` | only CS301 FAQ/passages | 2 passages, both CS301, no course-3 FAQ | PASS |
| MAN-09 | Short-term fallback false positives | "AI" | no false match on "chain" | `NO_RESULTS` (LIKE candidates rejected by whole-word check) | PASS |
| MAN-10 | Query validation | blank; "what is the of and"; 510 chars; courseId 999 | 400 codes | `VALIDATION_FAILED` / `NO_SEARCHABLE_TERMS` / `VALIDATION_FAILED` / `INVALID_COURSE_FILTER` | PASS |
| MAN-11 | Empty file | `empty.txt` | 400 `EMPTY_FILE` | 400 `EMPTY_FILE` | PASS |
| MAN-12 | Extension/content mismatch | `fake_document.pdf`, `.docx` | 400 `INVALID_FILE_CONTENT` | 400 `INVALID_FILE_CONTENT` | PASS |
| MAN-13 | Unsupported format | `unsupported_format.rtf` | 400 `INVALID_FILE_TYPE` | 400 `INVALID_FILE_TYPE` | PASS |
| MAN-14 | Binary content in .txt | `binary_as_text.txt` | 400 `INVALID_FILE_CONTENT` | 400 `INVALID_FILE_CONTENT` | PASS |
| MAN-15 | Missing file part | multipart with only courseId | 400 | 400 `MISSING_PARAMETER` | PASS |
| MAN-16 | Scanned (blank) PDF | `blank_scanned_page.pdf` | 201 then FAILED | FAILED: "No extractable text was found. The PDF may be a scanned image; OCR is not supported" | PASS |
| MAN-17 | Password-protected PDF | `password_protected.pdf` | FAILED | FAILED: "The PDF is password-protected and cannot be processed" | PASS |
| MAN-18 | Corrupted DOCX package | `broken_word_package.docx` | FAILED | FAILED: "The DOCX file appears to be corrupted or unreadable" | PASS |
| MAN-19 | Download rules | student downloads READY doc; FAILED doc as student/admin | 200 / 404 / 200 | 200 (4694 bytes) / 404 / 200 | PASS |
| MAN-20 | Delete document → snapshots | DELETE doc 1 as owner; inspect history #1 + SQL | 204; chunks 0; passage FKs NULL; text kept | 204; `chunks_for_doc1=0`; `chunk_id=NULL, document_id=NULL`, titles kept; new search → `FAQ_ONLY` | PASS |
| MAN-21 | FAQ scope | instructor own 201; other course 403; general 403; student 403; instructor2 edit 403; admin general 201; management lists scoped | as expected | all matched; instructor1 list had FAQs 1,2,3,100; instructor2 list had FAQ 4 only; student active list 7 | PASS |
| MAN-22 | Admin CRUD guards | delete used category 409; duplicate category 409; student-as-instructor 400; duplicate course code 409; weak password 400; self role change 400; self delete 400; delete instructor with courses 409; disable user → login 401 | as expected | all matched | PASS |
| MAN-23 | Reprocess + chunk preview | POST reprocess doc 4; GET chunks | READY, same chunk count; section titles | READY 3 chunks; chunk sections "Hash Tables and Hashing", "Collision Resolution", "Complexity Analysis" | PASS |
| MAN-24 | History detail | GET /api/history/1 | FAQ snapshot + 5 passages with highlights | topFaq present, passages with page + highlight counts | PASS |
| MAN-25 | DB least privilege | `mysql -u course_app … CREATE TABLE` | denied | `ERROR 1142 (42000): CREATE command denied` | PASS |
| MAN-26 | Schema & indexes | `SHOW TABLES`, `SHOW INDEX FROM knowledge_chunks` | 8 tables; FULLTEXT on (content, section_title) | 8 tables; FULLTEXT `ft_chunks_content` on content + section_title | PASS |

**SQL experiments (verification of retrieval assumptions):**
* NL vs BOOLEAN mode, stopword handling, prefix wildcard `normaliz*`, no stemming, 2-char terms ignored.
* *Uncommitted rows are invisible to `MATCH … AGAINST` until `COMMIT`* (scratch database experiment). This finding changed the integration-test strategy.

---

## 6. Test Case Summary by Required Category

| Category | Representative test cases | Status |
|----------|---------------------------|--------|
| Normal successful operations | TC-01 login, TC-05 upload 4 formats, TC-10 search, TC-15 FAQ CRUD, TC-20 admin CRUD | PASS |
| Invalid credentials | IT `wrongPasswordAndUnknownUserGetTheSameGenericError` | PASS |
| Incorrect permissions | IT `studentsAndOtherInstructorsCannotUploadOrModifyForeignDocuments`, `onlyAdminCanManageCategories`, `adminEndpointsAreClosed…`, `documentManagementListIsClosedToStudents`, `instructorsMaintainOnlyFaqsOfTheirOwnCourses` | PASS |
| Accessing another user's records | IT `queryHistoryIsPrivateToItsOwner` (GET 403, DELETE 403, list empty for student2) | PASS |
| Empty queries | IT `invalidQueriesAreRejectedWithValidationErrors` (blank → `VALIDATION_FAILED`) | PASS |
| Queries without matching documents | IT `noResultQueryIsHandledGracefullyAndRecorded` | PASS |
| Duplicate submissions | IT duplicate category 409, duplicate course code 409, duplicate username/email 409 | PASS |
| Empty documents | IT/MAN empty.txt → `EMPTY_FILE` | PASS |
| Corrupted documents | IT/MAN broken_word_package.docx → FAILED "corrupted or unreadable" | PASS |
| Unsupported file formats | IT/MAN .rtf → `INVALID_FILE_TYPE`; fake PDF/DOCX → `INVALID_FILE_CONTENT` | PASS |
| Text-based PDF extraction | UT `ExtractorsTest.pdfExtractor…`; IT upload PDF | PASS |
| DOCX extraction | UT `docxExtractorReadsHeadingsTables…`; IT upload DOCX | PASS |
| TXT extraction | UT `plainTextExtractorReadsParagraphs`; IT | PASS |
| Markdown extraction | UT `markdownExtractorTracksHeadings…`; IT | PASS |
| Document processing failures | IT `unreadableDocumentsEndInFailedStateWithReason` (scanned, password, corrupted) | PASS |
| Search relevance | UT `PassageRankerTest`; IT `keywordSearchFinds…` (scores descending) | PASS |
| Keyword highlighting | UT `HighlightServiceTest`; FT highlight specs; E2E check 7; IT highlight offsets | PASS |
| Accurate source citations | IT page 1 citation & null section for PDF; MD section citation & null page; FT `citationText` | PASS |
| FAQ prioritization | UT `FaqMatcherTest` (10); IT natural-language test; IT priority tie | PASS |
| Query history isolation | IT `queryHistoryIsPrivateToItsOwner` | PASS |
| Database consistency | IT deletion keeps snapshot; MAN-20 SQL check; Hibernate `validate`; FK constraints | PASS |
| Document deletion and updating | IT `deletingADocumentRemovesItsChunks…`, `ownerCanUpdateMetadataAndMove…` | PASS |
| Regression testing | Full suite (118 tests since 21 Dec) re-run after every fix; E2E re-run after fixes | PASS |

---

## 7. Not Executed / Limitations (honest)

* A real > 20 MB upload through HTTP was **not executed**; the limit is covered by `FileValidatorTest.rejectsFilesAboveTheConfiguredSizeLimit` (lowered threshold) and Spring multipart configuration (`max-file-size: 20MB`). The 413 handler path is therefore verified at unit level and by configuration review, not by a live 21 MB request.
* E2E was executed with headless Google Chrome only (no Firefox/Safari run).
* No load/performance testing beyond observed 3–84 ms search times on the sample corpus.
* Peer testing (Day 8) and the Day 6 change-request tests have not happened yet and are not claimed.
* Mobile/responsive layout was not manually tested on physical devices.
