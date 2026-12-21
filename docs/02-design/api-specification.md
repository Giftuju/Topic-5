# REST API Specification

* **Base URL:** `/api` (dev: frontend `http://localhost:5173/api` is proxied to `http://localhost:8080/api`)
* **Authentication:** `Authorization: Bearer <jwt>` on every endpoint except `POST /api/auth/login`
* **Content types:** `application/json` (and `multipart/form-data` for upload)
* **Dates:** ISO-8601 UTC instants (e.g. `2026-12-18T01:35:00.123Z`)

## Error Format

Every error response has the same shape:

```json
{
  "timestamp": "2026-12-18T01:35:00.123Z",
  "status": 403,
  "error": "Forbidden",
  "code": "FORBIDDEN",
  "message": "You can only manage documents that you uploaded",
  "path": "/api/documents/1",
  "fieldErrors": null
}
```

| HTTP | Typical `code` values | Meaning |
|------|-----------------------|---------|
| 400 | `VALIDATION_FAILED`, `BAD_REQUEST`, `EMPTY_FILE`, `INVALID_FILE_TYPE`, `INVALID_FILE_CONTENT`, `EMPTY_QUERY`, `NO_SEARCHABLE_TERMS`, `QUERY_TOO_LONG`, `INVALID_COURSE_FILTER`, `INVALID_CURRENT_PASSWORD`, `SAME_PASSWORD`, `MALFORMED_REQUEST`, `MISSING_PARAMETER`, `INVALID_PARAMETER`, `INVALID_UPLOAD` | Client error, safe message to display |
| 401 | `UNAUTHORIZED`, `UNAUTHENTICATED` | Bad credentials / missing or invalid token |
| 403 | `FORBIDDEN` | Authenticated but wrong role or not the owner |
| 404 | `NOT_FOUND` | Resource does not exist (or hidden from students) |
| 409 | `CONFLICT`, `DATA_CONFLICT` | Duplicate value or record still in use |
| 413 | `FILE_TOO_LARGE` | Upload exceeds 20 MB |
| 500 | `INTERNAL_ERROR` | Unexpected failure (details only in server log) |

Pagination envelope used by history and chunks:

```json
{ "content": [ ... ], "page": 0, "size": 10, "totalElements": 23, "totalPages": 3 }
```

---

## 1. Authentication

### `POST /api/auth/login` — public
Request: `{ "username": "student1", "password": "Student@123" }`

Response `200`:
```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "tokenType": "Bearer",
  "expiresInSeconds": 7200,
  "user": { "id": 4, "username": "student1", "fullName": "Chidi Okeke", "email": "student1@campus.edu", "role": "STUDENT" }
}
```
Errors: `400 VALIDATION_FAILED`; `401 UNAUTHORIZED` ("Invalid username or password" — same message for unknown user, wrong password and disabled account).

### `GET /api/auth/me`
Response `200`: `UserInfo` (id, username, fullName, email, role).

### `PUT /api/auth/me/password`
Request: `{ "currentPassword": "...", "newPassword": "NewPass@123" }` (new password must match the password policy).
Response `204`. Errors: `400 INVALID_CURRENT_PASSWORD`, `400 SAME_PASSWORD`, `400 VALIDATION_FAILED`.

---

## 2. Categories

| Method & path | Role | Body / params | Success | Errors |
|---------------|------|---------------|---------|--------|
| `GET /api/categories` | any | — | `200 [CategoryResponse]` | — |
| `POST /api/categories` | ADMIN | `{ name (required ≤100), description? ≤500 }` | `201 CategoryResponse` | 400 validation, 409 duplicate name |
| `PUT /api/categories/{id}` | ADMIN | same | `200 CategoryResponse` | 400, 404, 409 |
| `DELETE /api/categories/{id}` | ADMIN | — | `204` | 404, 409 "N course(s) still belong to it" |

`CategoryResponse`: `{ id, name, description, courseCount, createdAt, updatedAt }`

## 3. Courses

| Method & path | Role | Body / params | Success | Errors |
|---------------|------|---------------|---------|--------|
| `GET /api/courses?categoryId=&instructorId=` | any | optional filters | `200 [CourseResponse]` | — |
| `GET /api/courses/mine` | INSTRUCTOR | — | `200 [CourseResponse]` | 403 |
| `GET /api/courses/{id}` | any | — | `200 CourseResponse` | 404 |
| `POST /api/courses` | ADMIN | `{ code ≤20, name ≤150, description?, categoryId, instructorId }` | `201` | 400 (missing category / user not INSTRUCTOR), 409 duplicate code |
| `PUT /api/courses/{id}` | ADMIN | same | `200` | 400, 404, 409 |
| `DELETE /api/courses/{id}` | ADMIN | — | `204` | 404, 409 when documents or FAQs exist |

`CourseResponse`: `{ id, code, name, description, categoryId, categoryName, instructorId, instructorName, documentCount, readyDocumentCount, createdAt, updatedAt }`

## 4. Documents

### `POST /api/documents` — INSTRUCTOR, ADMIN — `multipart/form-data`
Parts: `file` (required), `courseId` (required), `title` (optional; default = filename without extension), `description` (optional).

Response `201 DocumentResponse` — in default async mode status is `UPLOADED` or `PROCESSING`; in sync mode it is already `READY` or `FAILED`. Poll `GET /api/documents/{id}` until READY/FAILED.
Errors: `400 EMPTY_FILE / INVALID_FILE_TYPE / INVALID_FILE_CONTENT / MISSING_PARAMETER`, `403`, `413 FILE_TOO_LARGE`, `404` course not found.

### Other document endpoints

| Method & path | Access | Result |
|---------------|--------|--------|
| `GET /api/documents?courseId=&status=&q=` | INSTRUCTOR (own uploads), ADMIN (all) | `200 [DocumentResponse]` newest first |
| `GET /api/documents/course/{courseId}` | any authenticated | `200 [DocumentResponse]` READY only |
| `GET /api/documents/{id}` | owner/admin any state; other roles READY only (else 404) | `200 DocumentResponse` |
| `PUT /api/documents/{id}` | owner/admin | body `{ title, description?, courseId }` → `200`; 403 wrong owner; 403 move to course not assigned (instructor); 409 move while FAQ linked; 404 |
| `DELETE /api/documents/{id}` | owner/admin | `204` (chunks + file removed; history snapshots kept) |
| `POST /api/documents/{id}/reprocess` | owner/admin | `200 DocumentResponse`; 409 if already PROCESSING |
| `GET /api/documents/{id}/chunks?page=0&size=20` | owner/admin | `200 PageResponse<ChunkResponse>` (size capped 100) |
| `GET /api/documents/{id}/download` | owner/admin any state; others READY (else 404) | `200` file bytes with `Content-Disposition: attachment; filename*=UTF-8''…` |

`DocumentResponse`:
```json
{
  "id": 1, "courseId": 1, "courseCode": "CS301", "courseName": "Database Systems",
  "uploadedById": 2, "uploadedByName": "Dr. Daniel Okafor",
  "title": "CS301 Lecture Notes - Database Systems", "description": null,
  "originalFilename": "CS301_Lecture_Notes_Database_Systems.pdf",
  "fileExtension": "pdf", "contentType": "application/pdf", "fileSize": 4694,
  "status": "READY", "errorMessage": null, "chunkCount": 7, "extractedCharCount": 6451,
  "processedAt": "2026-12-18T01:35:02Z", "createdAt": "2026-12-18T01:35:01Z", "updatedAt": "2026-12-18T01:35:02Z"
}
```
`ChunkResponse`: `{ id, chunkIndex, sectionTitle, pageStart, pageEnd, charStart, charEnd, wordCount, content }`

## 5. Search / Q&A

### `POST /api/search` — any authenticated user
Request: `{ "query": "What is database normalization?", "courseId": null }`

Response `200`:
```json
{
  "query": "What is database normalization?",
  "normalizedQuery": "database normalization",
  "terms": ["database", "normalization"],
  "faqMatches": [
    { "id": 1, "question": "What is database normalization?", "answer": "Database normalization is …",
      "score": 1.0, "courseId": 1, "courseName": "Database Systems", "documentId": null, "documentTitle": null,
      "matchedTerms": ["database", "normalization"] }
  ],
  "passages": [
    {
      "rank": 1, "chunkId": 2, "documentId": 1, "documentTitle": "CS301 Lecture Notes - Database Systems",
      "courseId": 1, "courseCode": "CS301", "courseName": "Database Systems",
      "sectionTitle": null, "pageStart": 1, "pageEnd": 1, "chunkIndex": 1,
      "content": "…2. Database Normalization Database normalization is the process of organising…",
      "highlights": [ { "start": 190, "end": 198, "term": "database" }, { "start": 199, "end": 212, "term": "normalization" } ],
      "score": 90.0,
      "breakdown": { "fullText": 1.0, "coverage": 1.0, "phrase": 1.0, "section": 0.0 },
      "matchedTerms": ["database", "normalization"],
      "sourceAvailable": true
    }
  ],
  "totalPassages": 5,
  "answerMode": "FAQ_AND_PASSAGES",
  "historyId": 1,
  "durationMs": 54
}
```
* `answerMode` ∈ `FAQ_AND_PASSAGES | FAQ_ONLY | PASSAGES_ONLY | NO_RESULTS`.
* `highlights` are character ranges `[start, end)` into `content`; the frontend wraps them in `<mark>`.
* **CR-5B (official, strict course scoping):** when `courseId` is set, only passages from READY
  documents of that course (`AND d.course_id = :courseId` in the FULLTEXT and LIKE candidate SQL)
  and only active FAQs whose `course.id` equals `courseId` are recalled. **General (course-less)
  FAQs and other courses' FAQs are not returned under a course filter.** With `courseId` omitted
  all READY documents and all active FAQs (including general ones) are searched. The course
  dropdown in the UI groups courses by their document category.
* Errors: `400 VALIDATION_FAILED` (blank/too long), `400 NO_SEARCHABLE_TERMS`, `400 INVALID_COURSE_FILTER`, `401`.

## 6. FAQs

| Method & path | Access | Body / result |
|---------------|--------|---------------|
| `GET /api/faqs?courseId=&documentId=` | any | `200 [FaqResponse]` active only; **CR-5B (strict):** with `courseId` returns **only that course's active FAQs** (general `course_id IS NULL` FAQs are returned only when no `courseId` is given); `400 INVALID_COURSE_FILTER` if the course does not exist |
| `GET /api/faqs/manage?courseId=&q=` | INSTRUCTOR (own courses / created by them), ADMIN (all) | `200 [FaqResponse]` |
| `POST /api/faqs` | INSTRUCTOR (own course required), ADMIN | `201 FaqResponse`; 403 outside scope; 400 document not in course / unknown ids / validation; **409 `CONFLICT`** if an FAQ with the same normalised question already exists in the same scope (message names the existing `FAQ #id`) |
| `PUT /api/faqs/{id}` | same scope rules | `200 FaqResponse`; 403; 404; **409 `CONFLICT`** on a duplicate question in the target scope (the FAQ itself is excluded from the check) |
| `DELETE /api/faqs/{id}` | same scope rules | `204`; history keeps snapshot |

`FaqRequest`: `{ question (required ≤500), answer (required ≤20000), keywords? ≤500, priority? 0–1000 (default 0), active? (default true), courseId?, documentId? }`
`FaqResponse`: `{ id, courseId, courseName, documentId, documentTitle, question, answer, keywords, priority, active, createdById, createdByName, createdAt, updatedAt }`

**Duplicate rule (CR-5A, 22 Dec 2026):** questions are compared with `FaqQuestionNormalizer`
(NFKC, lower-case, punctuation and repeated spaces collapsed — `"What is a composite key?"` equals
`"  what is a COMPOSITE   key "`). Scope = the FAQ's course, or general when `courseId` is omitted.
The same question in another course is allowed; an inactive FAQ still blocks a duplicate (it can
be re-activated by editing). The 409 message looks like: `An FAQ with this question already exists
for this course (FAQ #1)`.

## 7. Query History (always the caller's own rows)

| Method & path | Result |
|---------------|--------|
| `GET /api/history?page=0&size=10&courseId=` | `200 PageResponse<HistorySummary>` (`id, queryText, courseName, resultCount, faqMatchCount, topFaqQuestion, feedbackHelpful, durationMs, createdAt`). `size` is clamped to 1…50. **CR-5B:** optional `courseId` returns only the caller's entries recorded with that course filter; unknown course → `400 INVALID_COURSE_FILTER` |
| `GET /api/history/{id}` | `200 HistoryDetail`: `{ id, queryText, normalizedQuery, courseId, courseName, resultCount, faqMatchCount, topFaq: { faqId, question, answer, faqStillExists } | null, durationMs, createdAt, passages: [ { rank, chunkId, documentId, documentTitle, courseCode, sectionTitle, pageStart, pageEnd, chunkIndex, passageText, highlights, matchedTerms, score, sourceAvailable } ], feedback: FeedbackResponse | null }` — 404 unknown, **403 another user's entry** |
| `PUT /api/history/{id}/feedback` | **CR-5A** — body `FeedbackRequest` `{ "helpful": true|false (required), "comment": "optional ≤ 500 chars" }` → `200 FeedbackResponse`; creates the rating the first time and updates the same row on later calls; 400 `VALIDATION_FAILED` (missing `helpful`, comment > 500), **403 another user's entry**, 404 unknown entry |
| `DELETE /api/history/{id}` | `204`; 403 another user's entry; 404; the entry's feedback is deleted by the database cascade |

`FeedbackResponse`: `{ id, queryHistoryId, helpful, comment, createdAt, updatedAt }` (`comment` is `null` when blank).
In `HistorySummary`, `feedbackHelpful` is `true`, `false` or `null` (not rated yet).

Example:

```http
PUT /api/history/1/feedback
Authorization: Bearer <student token>
Content-Type: application/json

{ "helpful": true, "comment": "Clear explanation with an example" }
```

```json
{
  "id": 1,
  "queryHistoryId": 1,
  "helpful": true,
  "comment": "Clear explanation with an example",
  "createdAt": "2026-12-21T02:13:20.123Z",
  "updatedAt": "2026-12-21T02:13:20.123Z"
}
```

## 8. Instructor — Low-Satisfaction Questions (CR-5A, official Mid-Term Change)

| Method & path | Access | Result |
|---------------|--------|--------|
| `GET /api/instructor/low-satisfaction?courseId=` | INSTRUCTOR (own courses only), ADMIN (all courses + unfiltered questions); STUDENT → 403 | `200 LowSatisfactionReport` (below); another instructor's `courseId` → 403 `FORBIDDEN`; unknown course → 400 `INVALID_COURSE_FILTER` |

Returns the **Low-Satisfaction Questions** — every student question whose answer received at least
one **Not helpful** rating — aggregated by (course, normalised query), with backend statistics and
filtering. No student identity is exposed. The conversion to an official FAQ is **not** a separate
endpoint: the instructor page opens a prefilled FAQ form and saves it through `POST /api/faqs`
(ownership, validation and duplicate rules above apply).

```json
{
  "totalQuestions": 1, "totalNotHelpful": 1, "totalHelpful": 0,
  "items": [
    {
      "courseId": 4, "courseCode": "DS310", "courseName": "Introduction to Data Science",
      "queryText": "What is the capital of France?", "normalizedQuery": "capital france",
      "suggestedKeywords": "capital, france",
      "notHelpfulCount": 1, "helpfulCount": 0,
      "lastFeedbackAt": "2026-12-22T00:25:10.123Z",
      "latestComment": "No matching material yet",
      "faqExists": false, "faqId": null, "faqQuestion": null, "faqActive": false
    }
  ]
}
```

* `items` contains only questions with `notHelpfulCount ≥ 1`, ordered by most Not-helpful ratings
  first, then most recent feedback, then question text.
* `suggestedKeywords` = the normalised content terms joined by commas (prefilled keywords of the
  Convert-to-FAQ form); `latestComment` = latest non-blank comment on a Not-helpful rating, or null.
* `faqExists` / `faqId` / `faqQuestion` / `faqActive` report whether an official FAQ with the same
  normalised question already exists in the same scope (the item's course, or general for an
  administrator's unfiltered question).
* **Scope rules:** INSTRUCTOR sees only questions whose recorded `query_history.course_id` is one
  of their own courses (`courseRepository.findByInstructorIdWithDetails`); questions asked with
  "All courses" (`courseId == null`) are visible to ADMIN only. ADMIN sees every course and the
  unfiltered questions; the optional `courseId` filter is validated for both roles.

## 9. Administration

| Method & path | Result |
|---------------|--------|
| `GET /api/admin/stats` | `200 AdminStatsResponse` (below) |
| `GET /api/admin/users?role=&q=` | `200 [UserResponse]` |
| `POST /api/admin/users` | body `{ username, email, fullName, password, role }` → `201`; 400 validation; 409 duplicate username/email |
| `PUT /api/admin/users/{id}` | body `{ email, fullName, role, active }` → `200`; 400 own role/disable; 409 last active admin |
| `PUT /api/admin/users/{id}/password` | body `{ newPassword }` → `204`; 400 policy |
| `DELETE /api/admin/users/{id}` | `204`; 400 self; 409 owns courses/documents/FAQs |

`UserResponse`: `{ id, username, email, fullName, role, active, createdAt, updatedAt }`

`AdminStatsResponse`:
```json
{
  "totalUsers": 5, "activeUsers": 5,
  "usersByRole": { "STUDENT": 2, "INSTRUCTOR": 2, "ADMIN": 1 },
  "categories": 3, "courses": 4, "documents": 4,
  "documentsByStatus": { "UPLOADED": 0, "PROCESSING": 0, "READY": 4, "FAILED": 0 },
  "chunks": 18, "faqs": 5, "totalQueries": 3, "noResultQueries": 1, "queriesLast7Days": 3,
  "topQueries": [ { "query": "What is database normalization?", "total": 1, "noResultCount": 0, "lastAskedAt": "2026-12-18T01:35:10Z" } ],
  "unansweredQueries": [ { "query": "What is the capital of France?", "total": 1, "noResultCount": 1, "lastAskedAt": "2026-12-18T01:35:12Z" } ],
  "recentDocuments": [ { "id": 4, "title": "DS310 Hashing and Hash Tables", "courseCode": "DS310", "uploaderName": "Dr. Grace Adeyemi", "status": "READY", "chunkCount": 3, "createdAt": "2026-12-18T01:35:05Z" } ],
  "helpfulFeedbackCount": 1,
  "notHelpfulFeedbackCount": 1,
  "recentFeedback": [
    { "queryText": "What is the capital of France?", "helpful": false, "comment": "No matching material yet", "createdAt": "2026-12-21T02:13:25.456Z" },
    { "queryText": "What is database normalization?", "helpful": true, "comment": "Clear explanation with an example", "createdAt": "2026-12-21T02:13:20.123Z" }
  ]
}
```

**CR-5A:** `helpfulFeedbackCount`, `notHelpfulFeedbackCount` and `recentFeedback` (latest 5 by
`updated_at`) are anonymous — they contain the question text, the rating, the optional comment and
the time, never a student id or name.
