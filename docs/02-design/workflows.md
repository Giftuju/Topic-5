# Core Business Workflows and Status Diagrams

## 1. Document Processing State Machine

```mermaid
stateDiagram-v2
    [*] --> UPLOADED : instructor uploads valid file\n(metadata row committed, file stored)
    UPLOADED --> PROCESSING : processing starts\n(bg thread after commit, or sync in tests)
    PROCESSING --> READY : text extracted,\nchunks stored (transaction)
    PROCESSING --> FAILED : any error\n(reason saved in error_message)
    FAILED --> UPLOADED : owner clicks Reprocess
    READY --> UPLOADED : owner clicks Reprocess
    UPLOADED --> [*] : deleted by owner/admin
    PROCESSING --> [*] : deleted (processing stops quietly)
    READY --> [*] : deleted (chunks + file removed;\nhistory snapshots kept)
    FAILED --> [*] : deleted
```

Rules enforced in code (`DocumentService`, `DocumentProcessingService`):
* Only `INSTRUCTOR` (own courses) and `ADMIN` can upload; students never.
* Reprocess is rejected with 409 while the document is `PROCESSING`.
* Only `READY` documents are visible to students and searched by MySQL.
* Failure messages are human-readable: scanned PDF (no text), password-protected PDF/DOCX, corrupted file, missing file on disk, unexpected error.

## 2. Document Upload & Processing Flowchart

```mermaid
flowchart TD
    A[Instructor selects course + file] --> B{Role allowed?}
    B -- no --> B1[403 Forbidden]
    B -- yes --> C{Course assigned to instructor?\n(or admin)}
    C -- no --> C1[403 Forbidden]
    C -- yes --> D[FileValidator:\nempty? size ≤ 20 MB?\nextension in pdf/docx/txt/md?]
    D -- invalid --> D1[400 with code EMPTY_FILE /\nINVALID_FILE_TYPE / FILE_TOO_LARGE]
    D -- ok --> E[Content checks:\nPDF %PDF- magic, DOCX zip entries,\ntext NUL bytes + strict UTF-8]
    E -- mismatch --> E1[400 INVALID_FILE_CONTENT]
    E -- ok --> F[DocumentStorage.store:\nUUID.ext inside upload dir]
    F --> G[INSERT course_documents status=UPLOADED]
    G --> H{async mode?}
    H -- yes --> I[after commit → thread pool]
    H -- no (tests) --> J[process in same request]
    I --> K[tx1: status=PROCESSING]
    J --> K
    K --> L[ExtractorRegistry picks PDFBox / POI /\nTXT / Markdown extractor]
    L -- exception --> X[tx3: delete chunks,\nstatus=FAILED, error_message]
    L --> M[TextNormalizer.normalize each block]
    M --> N{Any text?}
    N -- no --> X
    N -- yes --> O[DocumentChunker: sentences → chunks\n≤ 1200 chars, ~200 overlap, metadata]
    O --> P[tx2: delete old chunks, insert new chunks,\nstatus=READY, chunk_count, chars, processed_at]
    P --> Q[Student searches find the chunks]
```

## 3. Student Question → FAQ + Cited Passages (Sequence)

```mermaid
sequenceDiagram
    actor S as Student (Vue SPA)
    participant C as SearchController
    participant SS as SearchService
    participant QA as QueryAnalyzer
    participant FM as FaqMatcher
    participant PR as PassageRetriever
    participant RK as PassageRanker
    participant DB as MySQL
    S->>C: POST /api/search { query, courseId? } + Bearer JWT
    C->>SS: search(request)
    SS->>QA: analyze(rawQuery)
    QA-->>SS: terms, normalizedQuery, fullTextTerms, shortTerms
    SS->>DB: validate course filter (if any)
    SS->>FM: match(analysis, courseId)
    FM->>DB: SELECT active FAQs (+ course, document)
    FM-->>SS: up to 3 FAQ matches (score, priority-ordered)
    SS->>PR: retrieve(analysis, courseId)
    PR->>DB: MATCH(content, section_title) AGAINST('term1* term2*' IN BOOLEAN MODE)\nonly READY docs, optional course filter, LIMIT 50
    DB-->>PR: candidate chunks + ft_score
    PR->>RK: rank(candidates, analysis, maxResults=5)
    RK-->>PR: scored passages with breakdown + highlight ranges
    PR-->>SS: top passages
    SS->>DB: INSERT query_history (FAQ snapshot)\nINSERT query_result_passages (snapshots)
    SS-->>C: SearchResponse (answerMode, faqs, passages, historyId, durationMs)
    C-->>S: JSON 200
    S->>S: render FAQ cards, passages with <mark> highlights, citations
```

## 4. FAQ Match Decision Flow (`FaqMatcher`)

```mermaid
flowchart TD
    A[Query terms Q] --> B[For each active FAQ in scope\n(global or same course)]
    B --> C[FAQ question content terms F\nstopwords removed]
    C --> D[M = Q ∩ F; precision = |M|/|Q|; recall = |M|/|F|; F1]
    D --> E{Exact: same term set?}
    E -- yes --> S1[score = 1.0]
    E -- no --> F{Substantial overlap?\n|M| ≥ 2, precision ≥ 0.5, recall ≥ 0.5}
    F -- yes --> S2[score = F1]
    F -- no --> G{Single-term query?\n|Q| = 1, matched, recall ≥ 1/3}
    G -- yes --> S3[score = F1]
    G -- no --> H{Keyword-assisted?\nkeyword matched and\nmatched+keyword ≥ ceil(0.5·|Q|)}
    H -- yes --> S4[score = max(F1, 0.6)]
    H -- no --> X[Not a match]
    S1 --> Z[Keep highest score]; S2 --> Z; S3 --> Z; S4 --> Z
    Z --> O[Sort: score desc → priority desc → id asc;\nreturn at most 3]
```

Irrelevant FAQs (e.g. the verification/validation FAQ for "database normalization") match none of
the rules and are never shown; document passages are returned regardless of whether an FAQ matched.

## 5. Relevance Scoring Model (`PassageRanker`)

```
score = 100 × (0.45 × fullText + 0.30 × coverage + 0.15 × phrase + 0.10 × section)

fullText  = MySQL MATCH score of this chunk ÷ best MATCH score among candidates   (0…1)
coverage  = matched query terms in chunk content ÷ number of query terms         (0…1)
phrase    = adjacent query-term pairs found as adjacent words in order ÷ pairs   (0…1; 1.0 for a single term)
section   = matched query terms in section_title ÷ number of query terms         (0…1)
```

* Word matching rule: terms of 3+ characters match word prefixes (`normaliz` → normalization, normalized); shorter terms must equal the whole word (`ai` never matches "maintain" or "chain").
* LIKE fallback: when *all* query terms are shorter than 3 characters (InnoDB cannot index them), candidates come from `LOWER(content) LIKE '%term%'` and are verified with whole-word matching; `fullText` is 0 and the other three weights are rescaled to total 100%.
* Ties: coverage → section → fullText → chunkIndex → documentId (deterministic).

## 6. Query History Lifecycle

```mermaid
flowchart LR
    Q[POST /api/search] --> H[query_history row\n+ top FAQ snapshot]
    Q --> P[query_result_passages rows\nrank, score, matched terms, text,\ntitle, course code, section, page, chunk index]
    H --> L[GET /api/history\npaged summaries + feedbackHelpful]
    H --> CF[GET /api/history?courseId=id\nCR-5B: only that course's entries\nunknown course → 400]
    H --> D[GET /api/history/id\nchecks owner → 403 otherwise]
    D --> R[Passages re-highlighted from saved terms]
    D --> FB[feedback object if rated\nCR-5A]
    FB --> UP[PUT /api/history/id/feedback\nhelpful + optional comment\nupsert one row per entry]
    UP --> H
    DOC[Document deleted] -. ON DELETE SET NULL .-> P
    FAQ[FAQ deleted] -. ON DELETE SET NULL .-> H
    P --> U[sourceAvailable=false\n+ 'Source document removed' badge]
    H --> S[topFaq.faqStillExists=false\n+ snapshot answer still shown]
    H -. ON DELETE CASCADE .-> AF[answer_feedback row deleted\nwith its history entry]
```

**Answer feedback (CR-5A, added 21 December 2026):**
1. `PUT /api/history/{id}/feedback` → load the history entry by id → `404` if unknown → `403` if its `user_id` is not the caller.
2. Look up an existing `answer_feedback` row for the entry.
   * none → insert (`helpful`, trimmed comment or `NULL`);
   * exists → update `helpful` and `comment` on the **same** row (`updated_at` changes); the unique key `uk_feedback_history` makes a second rating impossible.
3. The history list reads all feedback flags for the page's entries in one query (`findByQueryHistoryIdIn`); the detail endpoint returns the feedback object; the admin dashboard shows counts plus the 5 latest items without any student identity.
4. Deleting the history entry cascades to its feedback row.

**Course-scoped filtering (CR-5B, added 21 December 2026):**
* `GET /api/history?courseId={id}` → validate the course exists (else `400 INVALID_COURSE_FILTER`) → `findByUserIdAndCourseIdOrderByCreatedAtDesc(callerId, courseId, pageable)`. Without `courseId` the normal per-user page is used. Another student's rows can never be returned because the caller id comes from the JWT, not from a request parameter.
* `GET /api/faqs?courseId={id}` → validate the course → active FAQs where `course_id = {id}` **OR** `course_id IS NULL` (general FAQs stay visible). Unknown course → `400 INVALID_COURSE_FILTER`.
* The student "Course FAQs" page and the "Filter by course" select in My History call these endpoints.

## 7. Role Permission Matrix (enforced on the backend)

| Capability | Student | Instructor | Admin |
|------------|:-------:|:----------:|:-----:|
| Read categories & courses | ✅ | ✅ | ✅ |
| Manage categories / courses | ❌ | ❌ | ✅ |
| Upload document | ❌ | own courses only | any course |
| View non-READY document | ❌ (404) | owner only | ✅ |
| Download READY document | ✅ | ✅ | ✅ |
| Edit / move / reprocess / delete / preview chunks | ❌ | own uploads only | ✅ |
| Search & view own history | ✅ | ✅ | ✅ |
| Filter own history by course (CR-5B) | ✅ | ✅ | ✅ |
| Give / change feedback on own history entry (CR-5A) | ✅ | ✅ | ✅ |
| Browse Course FAQs page filtered by course (CR-5B) | ✅ | ✅ | ✅ |
| View another user's history or feedback identity | ❌ | ❌ | ❌ (anonymous aggregates only) |
| Rate another user's history entry (CR-5A) | ❌ (403) | ❌ (403) | ❌ (403 — own entries only) |
| Create/edit/delete FAQ | ❌ | own courses / own FAQs | ✅ incl. general |
| Manage users | ❌ | ❌ | ✅ |
| Admin dashboard statistics | ❌ | ❌ | ✅ |

## 8. Authentication Flow

```mermaid
sequenceDiagram
    participant U as Browser
    participant A as AuthController
    participant AM as AuthenticationManager (DaoAuthenticationProvider)
    participant DB as MySQL users
    participant J as JwtService
    U->>A: POST /api/auth/login {username, password}
    A->>AM: authenticate(token)
    AM->>DB: load user by username (CustomUserDetailsService)
    AM->>AM: check active + BCrypt.matches(password, hash)
    alt valid
        AM-->>A: UserPrincipal
        A->>J: generateToken(principal)  (HS256, exp now+120min)
        J-->>A: JWT
        A-->>U: 200 { token, user }
    else invalid or disabled
        A-->>U: 401 "Invalid username or password"
    end
    U->>U: store token (localStorage)
    Note over U: Later requests send "Authorization: Bearer <token>"
```

On each later request, `JwtAuthenticationFilter` verifies the signature/expiry and **reloads the
user from the database** (so a disabled account or changed role takes effect immediately), then
places a `UserPrincipal` with `ROLE_<role>` in the SecurityContext. Missing/invalid token → 401
JSON from the entry point; authenticated but not allowed → 403 JSON.
