# 11–12 (Frontend). Frontend-to-Backend Communication and Frontend Component Reference

## 11.1 The basics in plain language

* **HTTP (Hypertext Transfer Protocol)** is the request/response language of the web. The browser
  sends a *request* (method + URL + headers + optional body); the server sends a *response* (status
  code + headers + optional body).
* **REST (Representational State Transfer)** is a style where URLs name *resources* (`/api/documents/5`)
  and HTTP **methods** name the action: `GET` read, `POST` create/action, `PUT` update, `DELETE` remove.
* **JSON (JavaScript Object Notation)** is the text format used for request and response bodies:
  `{ "query": "What is database normalization?" }`.
* **Status codes used by CourseQ:** `200 OK`, `201 Created`, `204 No Content`, `400 Bad Request`
  (validation/business rule), `401 Unauthorized` (not logged in / bad credentials), `403 Forbidden`
  (logged in but not allowed), `404 Not Found`, `409 Conflict` (duplicate / still in use),
  `413 Payload Too Large` (file > 20 MB), `500 Internal Server Error`.
* **JWT (JSON Web Token)** is sent on every protected request as the header
  `Authorization: Bearer <token>`.
* **CORS (Cross-Origin Resource Sharing)** / **proxy:** in development the browser only talks to
  `http://localhost:5173` (the Vite dev server). Vite forwards every `/api/...` call to
  `http://localhost:8080` (`frontend/vite.config.js`):

```js
server: {
  port: 5173,
  proxy: { '/api': { target: 'http://localhost:8080', changeOrigin: true } }
}
```

  Because the browser sees a single origin, no CORS pre-flight is needed during development.

## 11.2 The single Axios instance (`frontend/src/api/http.js`)

```js
export const TOKEN_KEY = 'courseqa_token'

const http = axios.create({ baseURL: '/api', timeout: 30000 })

// 1) Request interceptor: attach the JWT to every call
http.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_KEY)
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

// 2) Response interceptor: unwrap data, normalise errors, handle expired sessions
http.interceptors.response.use(
  (response) => response.data,
  (error) => {
    const status = error.response?.status
    const data = error.response?.data
    if (status === 401 && !String(error.config?.url || '').includes('/auth/login')) {
      localStorage.removeItem(TOKEN_KEY)
      if (window.location.pathname !== '/login') window.location.assign('/login?expired=1')
    }
    const normalized =
      data && typeof data === 'object' && !(data instanceof Blob)
        ? data
        : { status: status || 0, message: status ? `Request failed with status ${status}`
                                                  : 'Cannot reach the server. Make sure the backend is running on port 8080.' }
    return Promise.reject(normalized)
  }
)
```

Consequences:
* Every API function returns **the parsed JSON body directly** (because the interceptor returns
  `response.data`), e.g. `const data = await searchApi.search({ query })`.
* A failed call rejects with the backend's `ApiError` object `{ status, code, message, fieldErrors }`,
  so views simply do `ElMessage.error(errorMessage(err))` (`utils/format.js` picks the first
  `fieldErrors` message when present).
* A 401 on any endpoint except login clears the token and sends the user to `/login?expired=1`
  (the login page shows "Your session has expired. Please sign in again.").

## 11.3 Endpoint functions (`frontend/src/api/index.js`)

| Group | Function | HTTP call |
|-------|----------|-----------|
| auth | `authApi.login(data)` | `POST /auth/login` |
| | `authApi.me()` | `GET /auth/me` |
| | `authApi.changePassword(data)` | `PUT /auth/me/password` |
| categories | `categoryApi.list/create/update/remove` | `GET/POST /categories`, `PUT/DELETE /categories/{id}` |
| courses | `courseApi.list(params)` | `GET /courses?categoryId=&instructorId=` |
| | `courseApi.mine()` | `GET /courses/mine` |
| | `courseApi.create/update/remove` | `POST/PUT/DELETE /courses[/{id}]` |
| documents | `documentApi.list(params)` | `GET /documents?courseId=&status=&q=` |
| | `documentApi.readyByCourse(id)` | `GET /documents/course/{courseId}` |
| | `documentApi.get(id)` | `GET /documents/{id}` |
| | `documentApi.upload(formData)` | `POST /documents` (multipart, `Content-Type: multipart/form-data`) |
| | `documentApi.update(id, data)` | `PUT /documents/{id}` |
| | `documentApi.remove(id)` | `DELETE /documents/{id}` |
| | `documentApi.reprocess(id)` | `POST /documents/{id}/reprocess` |
| | `documentApi.chunks(id, params)` | `GET /documents/{id}/chunks?page=&size=` |
| | `downloadDocument(id, filename)` | `GET /documents/{id}/download` as **Blob** then temporary `<a download>` |
| search | `searchApi.search(data)` | `POST /search` |
| faqs | `faqApi.listActive(params)` | `GET /faqs?courseId=&documentId=` |
| | `faqApi.listManage(params)` | `GET /faqs/manage?courseId=&q=` |
| | `faqApi.create/update/remove` | `POST /faqs`, `PUT/DELETE /faqs/{id}` |
| history | `historyApi.list(params)` | `GET /history?page=&size=&courseId=` (**CR-5B** optional `courseId` filter) |
| | `historyApi.get(id)` | `GET /history/{id}` |
| | `historyApi.remove(id)` | `DELETE /history/{id}` |
| | `historyApi.submitFeedback(id, data)` | `PUT /history/{id}/feedback` (**CR-5A** `{ helpful, comment }`) |
| instructor | `lowSatisfactionApi.list(params)` | `GET /instructor/low-satisfaction?courseId=` (**CR-5A official instructor flow:** Low-Satisfaction Questions + statistics + `faqExists`) |
| admin | `adminApi.stats()` | `GET /admin/stats` |
| | `adminApi.users(params)` | `GET /admin/users?role=&q=` |
| | `adminApi.createUser/updateUser/resetPassword/deleteUser` | `POST /admin/users`, `PUT /admin/users/{id}`, `PUT /admin/users/{id}/password`, `DELETE /admin/users/{id}` |

### Why a Blob download?

A normal `<a href="/api/documents/1/download">` link cannot send the `Authorization` header, so the
API would answer 401. `downloadDocument` therefore fetches the file with Axios (the interceptor
adds the JWT) with `responseType: 'blob'`, creates a temporary object URL
(`URL.createObjectURL`), clicks a temporary `<a download="filename">` and releases the URL.

## 11.4 Actual API conversations (copied from real runs on 18 Dec 2026)

### Example A — Login

```http
POST /api/auth/login HTTP/1.1
Content-Type: application/json

{ "username": "student1", "password": "Student@123" }
```

```json
HTTP/1.1 200 OK
{
  "token": "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiI0IiwidXNlcm5hbWUiOiJzdHVkZW50MSIsInJvbGUiOiJTVFVERU5UIiwiaWF0IjoxNzk3NTU2ODYwLCJleHAiOjE3OTc1NjQwNjB9.…",
  "tokenType": "Bearer",
  "expiresInSeconds": 7200,
  "user": { "id": 4, "username": "student1", "fullName": "Chidi Okeke",
            "email": "student1@campus.edu", "role": "STUDENT" }
}
```

Frontend (`LoginView.vue` → `stores/auth.js`):
```js
const data = await authApi.login({ username, password })
this.token = data.token
localStorage.setItem(TOKEN_KEY, data.token)
this.user = data.user
await router.push(redirect || auth.homePath)   // STUDENT → /search, INSTRUCTOR → /instructor, ADMIN → /admin
```

### Example B — Student question (search)

```http
POST /api/search HTTP/1.1
Authorization: Bearer <student JWT>
Content-Type: application/json

{ "query": "What is database normalization?" }
```

Response (abridged real response; `passages` has 5 items):
```json
{
  "query": "What is database normalization?",
  "normalizedQuery": "database normalization",
  "terms": ["database", "normalization"],
  "faqMatches": [
    { "id": 1, "question": "What is database normalization?",
      "answer": "Database normalization is the process of organising …",
      "score": 1.0, "courseId": 1, "courseName": "Database Systems",
      "documentId": null, "documentTitle": null, "matchedTerms": ["database", "normalization"] }
  ],
  "passages": [
    { "rank": 1, "chunkId": 2, "documentId": 1,
      "documentTitle": "CS301 Lecture Notes - Database Systems",
      "courseId": 1, "courseCode": "CS301", "courseName": "Database Systems",
      "sectionTitle": null, "pageStart": 1, "pageEnd": 1, "chunkIndex": 1,
      "content": "… 2. Database Normalization Database normalization is the process of organising …",
      "highlights": [ { "start": 190, "end": 198, "term": "database" },
                      { "start": 199, "end": 212, "term": "normalization" } ],
      "score": 90.0,
      "breakdown": { "fullText": 1.0, "coverage": 1.0, "phrase": 1.0, "section": 0.0 },
      "matchedTerms": ["database", "normalization"], "sourceAvailable": true }
  ],
  "totalPassages": 5,
  "answerMode": "FAQ_AND_PASSAGES",
  "historyId": 1,
  "durationMs": 54
}
```
Frontend (`StudentSearchView.vue`):
```js
result.value = await searchApi.search({ query: q, courseId: courseId.value || null })
```
Template: `<FaqAnswerCard v-for="(faq, index) in result.faqMatches" :faq="faq" :primary="index === 0" />`
and `<PassageCard v-for="passage in result.passages" :passage="passage" />`.

### Example C — Instructor uploads a PDF (multipart)

```js
const formData = new FormData()
formData.append('courseId', uploadForm.courseId)
formData.append('file', uploadFile.value)           // File from <el-upload :auto-upload="false">
if (uploadForm.title.trim()) formData.append('title', uploadForm.title.trim())
if (uploadForm.description.trim()) formData.append('description', uploadForm.description.trim())
await documentApi.upload(formData)
```

```http
POST /api/documents HTTP/1.1
Authorization: Bearer <instructor JWT>
Content-Type: multipart/form-data; boundary=----abc

courseId=1 & file=@samples/valid/CS301_Lecture_Notes_Database_Systems.pdf & title=CS301 Lecture Notes
```

```json
HTTP/1.1 201 Created
{ "id": 1, "courseId": 1, "courseCode": "CS301", "title": "CS301 Lecture Notes - Database Systems",
  "status": "UPLOADED", "chunkCount": 0, "errorMessage": null, "fileSize": 4694, … }
```

Then the `DocumentManagement.vue` table **polls** `GET /api/documents/{id}` (via the list call every
2 seconds while any row is `UPLOADED` or `PROCESSING`) until the row shows `READY` (chunkCount 7)
or `FAILED` with `errorMessage`.

### Example D — An error response (permission)

```http
PUT /api/documents/1 HTTP/1.1
Authorization: Bearer <instructor2 JWT>
Content-Type: application/json

{ "title": "Hacked", "description": null, "courseId": 3 }
```

```json
HTTP/1.1 403 Forbidden
{
  "timestamp": "2026-12-18T01:24:15.123Z",
  "status": 403, "error": "Forbidden", "code": "FORBIDDEN",
  "message": "You can only manage documents that you uploaded",
  "path": "/api/documents/1", "fieldErrors": null
}
```

### Example E — History detail (owner only)

```http
GET /api/history/1 HTTP/1.1
Authorization: Bearer <student1 JWT>
```
```json
{
  "id": 1, "queryText": "What is database normalization?", "normalizedQuery": "database normalization",
  "courseId": null, "courseName": null, "resultCount": 5, "faqMatchCount": 1,
  "topFaq": { "faqId": 1, "question": "What is database normalization?",
              "answer": "Database normalization is …", "faqStillExists": true },
  "durationMs": 54, "createdAt": "2026-12-18T01:23:45Z",
  "passages": [ { "rank": 1, "chunkId": 2, "documentId": 1,
                  "documentTitle": "CS301 Lecture Notes - Database Systems", "courseCode": "CS301",
                  "sectionTitle": null, "pageStart": 1, "pageEnd": 1, "chunkIndex": 1,
                  "passageText": "…", "highlights": [ … ], "matchedTerms": ["database", "normalization"],
                  "score": 90.0, "sourceAvailable": true } ],
  "feedback": { "id": 1, "queryHistoryId": 1, "helpful": true,
                "comment": "Clear explanation with an example",
                "createdAt": "2026-12-21T02:13:20.123Z", "updatedAt": "2026-12-21T02:13:20.123Z" }
}
```
(`feedback` is `null` until the student rates the entry — CR-5A, added 21 Dec 2026.)
Another student calling the same URL receives 403 `FORBIDDEN` "You can only view your own query history".

### Example F — Answer feedback (CR-5A, added 21 Dec 2026)

```http
PUT /api/history/1/feedback HTTP/1.1
Authorization: Bearer <student1 JWT>
Content-Type: application/json

{ "helpful": true, "comment": "Clear explanation with an example" }
```
```json
{
  "id": 1, "queryHistoryId": 1, "helpful": true,
  "comment": "Clear explanation with an example",
  "createdAt": "2026-12-21T02:13:20.123Z", "updatedAt": "2026-12-21T02:13:20.123Z"
}
```
Calling it again for the same history entry updates the same row (the test
`FeedbackIntegrationTest.studentCanSubmitAndUpdateFeedbackOnOwnQuery` asserts the row count stays 1
and that a blank comment is stored as `null`). Another student receives 403; `{}` returns 400
`VALIDATION_FAILED` with `fieldErrors.helpful`. These values were also produced by the real Chrome
E2E run and verified in the `answer_feedback` table afterwards.

### Example G — Instructor Low-Satisfaction Questions (CR-5A official flow, added 22 Dec 2026)

```http
GET /api/instructor/low-satisfaction HTTP/1.1
Authorization: Bearer <instructor2 JWT>
```
```json
{
  "totalQuestions": 1, "totalNotHelpful": 1, "totalHelpful": 0,
  "items": [ {
      "courseId": 4, "courseCode": "DS310", "courseName": "Introduction to Data Science",
      "queryText": "What is the capital of France?", "normalizedQuery": "capital france",
      "suggestedKeywords": "capital, france",
      "notHelpfulCount": 1, "helpfulCount": 0,
      "lastFeedbackAt": "2026-12-22T00:26:10.123Z",
      "latestComment": "No matching material yet",
      "faqExists": false, "faqId": null, "faqQuestion": null, "faqActive": false
  } ]
}
```
After the instructor saves the prefilled FAQ form (a normal `POST /api/faqs` with
`{ question, answer, keywords: "capital, france", priority: 10, active: true, courseId: 4 }`), the
same call returns `"faqExists": true, "faqId": 100, "faqQuestion": "What is the capital of France?"`.
Errors: another instructor's `?courseId=` → 403 `FORBIDDEN`; unknown course → 400
`INVALID_COURSE_FILTER`; student → 403 (role). A duplicate `POST /api/faqs` in the same scope → 409
`CONFLICT` `An FAQ with this question already exists for this course (FAQ #100)`. These values are
exactly what the 22 Dec E2E run produced (database FAQ #100, course 4 DS310).

Complete endpoint list with every field: `../02-design/api-specification.md`.

## 11.5 Full error code reference (seen in the backend code)

| HTTP | Codes |
|------|-------|
| 400 | `VALIDATION_FAILED`, `BAD_REQUEST`, `EMPTY_FILE`, `INVALID_FILE_TYPE`, `INVALID_FILE_CONTENT`, `EMPTY_QUERY`, `NO_SEARCHABLE_TERMS`, `QUERY_TOO_LONG`, `INVALID_COURSE_FILTER`, `INVALID_CURRENT_PASSWORD`, `SAME_PASSWORD`, `MALFORMED_REQUEST`, `MISSING_PARAMETER`, `INVALID_PARAMETER`, `INVALID_UPLOAD` |
| 401 | `UNAUTHORIZED` (bad login, from `AuthService`), `UNAUTHENTICATED` (missing/invalid token, from `SecurityConfig`) |
| 403 | `FORBIDDEN` (role denial from `@PreAuthorize` handled by `GlobalExceptionHandler`, or service-level ownership denial) |
| 404 | `NOT_FOUND` |
| 409 | `CONFLICT` (duplicate / in-use from services), `DATA_CONFLICT` (database constraint fallback in `GlobalExceptionHandler`) |
| 413 | `FILE_TOO_LARGE` |
| 500 | `INTERNAL_ERROR` |
| 405 | `METHOD_NOT_ALLOWED` |

---

## 12 (Frontend). Frontend Components and Views — Reference

Stack: Vue 3 `<script setup>` single-file components, Element Plus, Vue Router 5, Pinia 4, Axios.
Root files: `main.js` creates the app and registers Pinia, Router, Element Plus and `styles/main.css`;
`App.vue` is only `<router-view />`.

### 12.1 Core plumbing

| File | What it does | Key details |
|------|--------------|-------------|
| `src/api/http.js` | Axios instance | baseURL `/api`, timeout 30 s, Bearer interceptor, error normaliser, 401 redirect (see §11.2) |
| `src/api/index.js` | All endpoint functions + `downloadDocument` | Grouped objects `authApi`, `categoryApi`, `courseApi`, `documentApi`, `searchApi`, `faqApi`, `historyApi` (incl. **`submitFeedback`** — CR-5A), **`lowSatisfactionApi`** (`list` — CR-5A instructor flow), `adminApi` |
| `src/stores/auth.js` | Pinia store `useAuthStore` | state `{ token (from localStorage `courseqa_token`), user }`; getters `isAuthenticated`, `role`, `homePath` (`ADMIN → /admin`, `INSTRUCTOR → /instructor`, else `/search`); actions `login(username,password)`, `fetchMe()`, `logout()` |
| `src/router/index.js` | Routes + guard | `/login` public; `/` layout with children: `search`, `courses`, `history`, **`faqs`** (ALL roles), `profile`, `instructor` (INSTRUCTOR), `instructor/documents`, `instructor/faqs` (INSTRUCTOR, ADMIN), **`low-satisfaction`** (INSTRUCTOR, ADMIN), `admin` (ADMIN), `admin/users`, `admin/categories`, `admin/courses` (ADMIN), `admin/documents` (ADMIN), `admin/faqs` (ADMIN). guard: public page → if logged in redirect home; no token → `/login?redirect=…`; no user → `fetchMe()` (on failure logout → login); `home` → `auth.homePath`; wrong role → `auth.homePath`. Views use lazy `() => import(...)` (code splitting). |
| `src/layouts/MainLayout.vue` | App shell | Navy sidebar (`menusByRole`), header with page title, user avatar/name/role tag + dropdown (My Profile, Sign out). Student menu: Ask / Search, **Course FAQs**, Course Materials, My History. Instructor: Dashboard, My Documents, FAQ Management, **Low Satisfaction** (`/low-satisfaction`), Knowledge Search. Admin: Dashboard, Users, Categories, Courses, Document Repository, FAQ Management, **Low Satisfaction** (`/low-satisfaction`). |
| `src/utils/highlight.js` | `buildSegments(text, ranges)` | Filters invalid/out-of-bounds ranges, sorts, clips overlaps, returns `[{text, highlight, term?}]`; `highlightedTerms(segments)` helper |
| `src/utils/format.js` | Formatters | `formatDateTime`, `formatFileSize`, `DOCUMENT_STATUS` map, `statusMeta`, `citationText` (Page(s) + Section + Chunk n), `roleLabel`, `roleTagType`, `errorMessage` |
| `src/utils/faqPrefill.js` | **CR-5A Convert-to-FAQ prefill** (22 Dec) | `faqPrefillFromQuestion(item)` → `{ question: item.queryText (trimmed, ≤ 500), answer: '', keywords: item.suggestedKeywords (≤ 500), priority: 10, active: true, courseId: item.courseId ?? null, documentId: null }` |
| `src/styles/main.css` | Global design system | CSS variables (`--cq-primary #2b5aa7`, `--cq-accent #0f8f83`, backgrounds, radius), Element Plus variable overrides, layout, cards, passage/FAQ/stat cards, `mark.hl`, login grid, search hero, responsive breakpoint |

### 12.2 Shared components (`src/components/`)

| Component | Purpose | Props / emits / logic |
|-----------|---------|-----------------------|
| `HighlightText.vue` | Safe highlighted text rendering | props `text: String`, `highlights: Array`; computes `segments = buildSegments(...)`; template uses `<mark v-if="segment.highlight" class="hl">{{ segment.text }}</mark>` else `{{ segment.text }}` — **no `v-html`**; XSS-safe |
| `PassageCard.vue` | One ranked search result | prop `passage`; shows rank circle, document title, course tag, "Source document removed" tag when `sourceAvailable === false`, citation line (`citationText`), relevance tag with tooltip of the four breakdown components (or plain score), `<HighlightText>` body, matched-term chips, "Open source document" button calling `downloadDocument(id, title)` with loading state and `ElMessage` error |
| `FaqAnswerCard.vue` | FAQ answer card | props `faq`, `primary`; label "Prioritised standard answer" (first) or "Standard answer" (others); question, answer, course tag, linked material tag, FAQ match score (`Math.round(score*100)%`) |
| `StatusTag.vue` | Document status badge | prop `status` → `statusMeta` → `el-tag` type/label (Uploaded info, Processing warning, Ready success, Failed danger) |
| `DocumentManagement.vue` | Shared by `/instructor/documents` and `/admin/documents` | Loads courses (`courseApi.list()` for ADMIN, `courseApi.mine()` for INSTRUCTOR) and documents (`documentApi.list({courseId,status,q})`); filters (course, status, keyword debounce 350 ms); table columns document (title/filename/size/description), course, status + error text, chunks, uploader (admin only), uploaded, actions (Chunks, Edit, Reprocess, Download, Delete); **polling** `setInterval(loadDocuments(true), 2000)` while any row is UPLOADED/PROCESSING, stopped when none; Upload dialog (course select, `el-upload` drag with `:auto-upload="false"`, `:show-file-list="false"`, accept `.pdf,.docx,.txt,.md`, title, description, inline `uploadError`); Edit dialog (title, description, course = move); Chunks drawer (`documentApi.chunks(id,{page:0,size:50})` → chunk cards with index, section, pages, word count, char offsets, text); delete uses `ElMessageBox.confirm`; reprocess calls `documentApi.reprocess` |
| `FaqManagement.vue` | Shared by `/instructor/faqs` and `/admin/faqs` | Loads scoped FAQs (`faqApi.listManage`); filters course + keyword; table question/answer preview/keywords, course or "General", linked material, priority, active tag, updated, actions; create/edit dialog: question, answer, keywords, course select (admin clearable = General; instructor required own course), linked material select populated by `documentApi.list({courseId})` on course change, priority `el-input-number 0–1000`, active `el-switch`; client hints + server error alert |

### 12.3 Views (`src/views/`)

| View | Route (roles) | What it does |
|------|---------------|--------------|
| `LoginView.vue` | `/login` (public) | Split hero + sign-in card; `el-form @submit.prevent`; error alert; demo-accounts table with "Use" buttons; shows info toast when `?expired=1`; on success redirects to `route.query.redirect` or `auth.homePath` |
| `student/StudentSearchView.vue` | `/search` (all roles) | Search hero with textarea (`maxlength=500`, `show-word-limit`, Ctrl/⌘+Enter triggers search), **course select (`data-testid="search-course-filter"`) grouped by document category** with a hint that a chosen course limits the search to its FAQs and passages and general FAQs are not recalled (CR-5B strict), example chips calling `useExample(text)`; states: error alert, loading skeleton, initial empty card, results; renders terms chips + duration, FAQ cards, passages section, NO_RESULTS empty state with tips, saved-history note (`historyId`); **CR-5A feedback card** (`data-testid="feedback-card"`): optional comment textarea (500 max), Helpful / Not helpful buttons calling `historyApi.submitFeedback(result.historyId, { helpful, comment })`, saved state ("Thanks — you rated this answer …", comment, "Change feedback"); `runSearch()` resets the feedback state; on mount pre-fills from `?q=` and searches (used by "Run again") |
| `student/HistoryView.vue` | `/history` (all) | **CR-5B "Filter by course"** select (`data-testid="history-course-filter"`, options from `courseApi.list()`) → `onFilterChange()` resets page 1 and reloads `historyApi.list({ page, size, courseId })`; paged table (page size 10) of own history: question (+ FAQ question), course filter, result counts tags, **Feedback column** (Helpful / Not helpful / — from `row.feedbackHelpful`), asked time, actions View / Run again (`/search?q=…`) / Delete (confirm); detail drawer (`historyApi.get`) — query summary, **feedback block** (stored rating + comment + timestamp + "Change feedback", or the same rating form calling `submitFeedback` and refreshing the table), FAQ snapshot card + warning when `!faqStillExists`, passages normalized `{...p, content: p.passageText}` rendered by `PassageCard`, warning when any `!sourceAvailable`, empty state |
| `student/FaqBrowseView.vue` | `/faqs` (all; menu shown to STUDENT) | **CR-5B (strict):** "Course FAQs" page — course select (`data-testid="faq-course-filter"`, reloads `faqApi.listActive({ courseId })` from the server), local keyword filter on question/answer/keywords, Refresh, visible count, one `FaqAnswerCard` per active FAQ (`:primary="false"`); with a course selected only that course's FAQs are returned (5 active incl. general FAQ when no course is selected; 2 for CS301); empty card when nothing matches |
| **`instructor/LowSatisfactionView.vue`** | **`/low-satisfaction` (INSTRUCTOR, ADMIN; menu "Low Satisfaction")** | **CR-5A official instructor flow (22 Dec):** loads `lowSatisfactionApi.list({ courseId })`; stat cards (low-satisfaction questions; Not-helpful ratings vs helpful ratings on the same questions); course filter (own courses via `courseApi.mine()` for instructors, all courses for admins); table (`data-testid="low-satisfaction-table"`): question + "Student comment: …", course, rating tags (`N not helpful`, `M helpful`), last feedback, Official FAQ status (`FAQ #id` or "Not converted yet"), action **Convert to FAQ** (or "Open FAQ Management" when `faqExists`); **Convert to FAQ dialog**: info alert with the rating context, prefilled question, **empty required official answer**, keywords, course (`clearable` for admins → General; instructors pick own courses), optional linked material (`documentApi.list({ courseId })`), priority 10, active true; client validation (question + answer); server errors (e.g. 409 duplicate) shown inline; on success the list reloads and the row shows the new FAQ |
| `student/CoursesView.vue` | `/courses` (all) | Card grid of courses (code, name, category, instructor, description, ready material count); "View materials" dialog loads `documentApi.readyByCourse(id)` → document rows with size/chunks/date + Download |
| `ProfileView.vue` | `/profile` (all) | Account `el-descriptions` (full name, username, email, role tag, id) + change-password form with validation rules (required, password regex, confirm match) calling `authApi.changePassword`; resets fields on success |
| `instructor/InstructorDashboard.vue` | `/instructor` (INSTRUCTOR) | Loads own documents + `courseApi.mine()`; computed stats (total, ready, failed, chunk sum, course count); stat cards; recent documents table (first 6); my courses list; buttons to FAQs / documents |
| `admin/AdminDashboard.vue` | `/admin` (ADMIN) | `adminApi.stats()`; stat cards (users with active + role hints, categories/courses, documents with status hints, chunks, FAQs, queries with last-7-days + no-result, **Answer feedback: total = helpful + not helpful with "N helpful · M not helpful" hint — CR-5A**); "Most frequent student questions" table (with anonymous note), "Unanswered questions (knowledge gaps)" table, "Recently uploaded documents" table, **"Recent answer feedback" table (`data-testid="recent-feedback"`: question asked, Rating tag, Comment or "No comment", When — no student names) — CR-5A**; Refresh button |
| `admin/UsersView.vue` | `/admin/users` (ADMIN) | Filters role + keyword; table id/username/full name/email/role tag/status/created/actions; create dialog (username, full name, email, password, role); edit dialog (email, full name, role, active switch); reset-password dialog; delete confirm; inline `dialogError` alerts from server |
| `admin/CategoriesView.vue` | `/admin/categories` (ADMIN) | Table id/name/description/course count/created/actions; create/edit dialog; delete confirm (server blocks in-use categories with 409 message) |
| `admin/AdminCoursesView.vue` | `/admin/courses` (ADMIN) | Loads courses, categories, instructors (`adminApi.users({role:'INSTRUCTOR'})`); table code/name/category/instructor/doc counts/description/actions; create/edit dialog with selects; delete confirm (server blocks non-empty courses) |

### 12.4 How role-based UI works

The same API is used by all roles; the UI adapts:
* `router/index.js` `meta.roles` + guard keeps users on pages for their role (usability).
* `MainLayout.vue` shows a different sidebar per role.
* `DocumentManagement.vue` and `FaqManagement.vue` check `auth.role === 'ADMIN'` to choose which
  courses to offer and to show admin-only columns (e.g. "Uploaded by"). `LowSatisfactionView.vue`
  does the same for the course filter (`courseApi.list()` vs `courseApi.mine()`) and for the
  Convert-to-FAQ course field (`clearable` → General for admins only).
* **Security is never in the frontend:** every restriction is re-checked on the backend
  (`@PreAuthorize` + ownership checks). Hiding a button is convenience only.

### 12.5 Frontend tests and build

* `npm test` (Vitest): `tests/highlight.spec.js` (5), `tests/HighlightText.spec.js` (3),
  `tests/format.spec.js` (4), **`tests/faqPrefill.spec.js` (3 — CR-5A Convert-to-FAQ prefill**
  helper: prefilled fields, answer empty, 500-char caps, safe with missing item) → **15 passing**.
* `npm run test:e2e` (`tests/e2e/smoke.e2e.mjs`, playwright-core + installed Chrome): **28 checks**
  through the real UI — 14 original checks, 7 added 21 Dec 2026 for the first CR-5A/CR-5B work
  (feedback helpful + not helpful, history feedback tags and drawer feedback, history course
  filter, Course FAQs page), and **7 added 22 Dec 2026 after the official-document verification**
  (strict Course FAQs scoping, instructor Low-Satisfaction row with statistics and comment,
  prefilled Convert-to-FAQ dialog, required official answer, converted FAQ saved + marked,
  instructor ownership isolation, converted FAQ recalled in course-scoped student search, admin
  Low-Satisfaction page). It saves `docs/screenshots/01-login.png` … `14-student-converted-faq.png`
  (**14 screenshots**; new on 22 Dec: `11-instructor-low-satisfaction.png`,
  `12-convert-faq-dialog.png`, `13-low-satisfaction-converted.png`,
  `14-student-converted-faq.png`). A `clearToasts(page)` helper waits for Element Plus toasts to
  fade so screenshots are clean.
* `npm run build` (Vite 8 + Rolldown): lazy route chunks + one main bundle (~1.09 MB, mostly Element
  Plus) built in well under a second.
