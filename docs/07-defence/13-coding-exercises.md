# 16. Practical Coding Exercises Based on the Actual CourseQ Source Code

Do each exercise yourself in IntelliJ IDEA or VS Code **before** reading the "Reference solution".
After every change run the relevant tests and restart the backend. Exercises 1–10 are small
(5–20 minutes), 11–14 touch the frontend or tests, 15–16 are full-stack/live drills, and 17–22
(added 21 December 2026) are follow-on exercises on the mid-term changes **CR-5A Answer Feedback**
and **CR-5B Course-Scoped Filtering**, and 23–24 (added 22 December 2026) cover the official CR-5A
instructor flow (Low-Satisfaction Questions → Convert to official FAQ) and a live drill of it.

> Tip: make one commit per exercise once Git is configured — a perfect practice for the final defence.

---

## Exercise 1 — Return 8 passages instead of 5

**Goal:** change the number of ranked passages per search.
**Where:** `backend/src/main/resources/application.yml` → `app.search.max-results`.
**Steps:** set `max-results: 8`; restart the backend; search "round robin time quantum" as `student1`;
count the `.passage-card` elements (8, or fewer if fewer candidates exist).
**Verify:** also check `app.search.max-candidates` (50) is still ≥ 8.
**Reference solution:**
```yaml
app:
  search:
    max-results: 8
```
No Java change needed: `AppProperties.Search.maxResults` is injected into `PassageRetriever`, which
passes it to `PassageRanker.rank(candidates, analysis, maxResults)`. Update the comment in
`docs/02-design/api-specification.md`/README if you want docs to stay in sync.
**You learn:** externalised configuration and its flow into `PassageRanker`.

---

## Exercise 2 — Change chunk size and overlap

**Goal:** produce smaller chunks (e.g. 900 characters max, 150 overlap) and observe the effect.
**Where:** `backend/src/main/java/.../extraction/DocumentChunker.java` (`MAX_CHARS`, `OVERLAP_CHARS`).
**Steps:** change constants to 900 / 150; run `mvn test -Dtest=DocumentChunkerTest` — some assertions
still hold (≤ MAX_CHARS, overlap) but any hard-coded expectations about chunk counts may need review;
restart the backend; open *My Documents* → **Reprocess** one document; compare `chunkCount` before/after
and click **Chunks**.
**Verify:** `mvn test` (all 134 should pass — chunker tests use the constants; if a chunk-count assertion now fails because chunking really changed, update the expectation after checking the new output), E2E still passes.
**Reference solution:**
```java
public static final int MAX_CHARS = 900;
public static final int OVERLAP_CHARS = 150;
```
**You learn:** the chunker constants are the single knob for passage granularity; reprocessing makes
the change effective for existing documents.

---

## Exercise 3 — Change the ranking weights

**Goal:** make term coverage more important than MySQL's raw score.
**Where:** `knowledge/PassageRanker.java` constants.
**Steps:** change the four constants to `WEIGHT_FULL_TEXT = 0.20`, `WEIGHT_COVERAGE = 0.50`,
`WEIGHT_PHRASE = 0.15`, `WEIGHT_SECTION = 0.15` (sum still 1.00). Run
`mvn test -Dtest=PassageRankerTest`: three expected numbers change and you must recompute them by hand:
* Row 1 "Database normalization removes redundancy." (ft 1, coverage 1, phrase 1, section 0):
  100 × (0.20 + 0.50 + 0.15 + 0) = **85.0**
* Row 2 "A database stores tables." section "Normalization" (ft 0.5, coverage 0.5, phrase 0, section 0.5):
  100 × (0.10 + 0.25 + 0 + 0.075) = **42.5**
* LIKE fallback "AI systems learn from data." (coverage 1, phrase 1, section 0; rescaled by
  0.50 + 0.15 + 0.15 = 0.80): 100 × (0.50 + 0.15) / 0.80 = **81.25**
**Reference solution:** update the constants and the three assertions in `PassageRankerTest`
(`85.0`, `42.5`, `81.25`); `mvn test` → 134 pass. Restart the backend and hover a relevance tag to see
the tooltip still matches the same components.
**You learn:** the formula is centralised in four constants, every weight change has a visible effect
on the breakdown tooltip, and tests guard the documented behaviour.

---

## Exercise 4 — Return 5 FAQ matches instead of 3

**Where:** `faq/FaqMatcher.java` `MAX_MATCHES = 3`.
**Steps:** change to 5; update `FaqMatcherTest.returnsAtMostThreeMatchesSortedByScore` to create 6 FAQs
and assert 5 results; run tests.
**Reference solution:** `private static final int MAX_MATCHES = 5;` and rename/adapt the test to
`returnsAtMostFiveMatches`. Also `FaqService`/`SearchService` need no change (`faqMatches` is a list).

---

## Exercise 5 — Stricter password rule (minimum 10 characters)

**Where:** `user/PasswordPolicy.java` (`REGEX` and `MESSAGE`).
**Steps:** change `{8,72}` to `{10,72}` and update the message to "10-72 characters…". Check
`UserDtos.CreateUserRequest`/`ResetPasswordRequest` and `AuthDtos.ChangePasswordRequest` use
`PasswordPolicy.REGEX` (they do). Run `mvn test` — tests use `NewUser@123` (10 chars), `NewPass@123`
(10), `ResetPass@123` (12) so they should still pass; add a test that a 9-char password fails.
Also frontend hint text in `ProfileView.vue` (`pattern` regex) and `FaqManagement`/`UsersView`
labels mention 8–72 — update them to 10–72.
**Reference solution:**
```java
public static final String REGEX = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{10,72}$";
public static final String MESSAGE = "Password must be 10-72 characters and include an uppercase letter, a lowercase letter, a digit and a special character";
```
**You learn:** one constant is shared by every password DTO; UI text must be kept consistent.

---

## Exercise 6 — Reduce the upload limit to 10 MB

**Where:** `application.yml` (`spring.servlet.multipart.max-file-size`, `max-request-size`,
`app.upload.max-file-size-bytes`) and `AppProperties.Upload` default.
**Steps:** set `max-file-size: 10MB`, `max-request-size: 11MB`, `max-file-size-bytes: 10485760`.
Create a 12 MB text file: `mkfile 12m /tmp/big.txt`; upload it → expect 413 `FILE_TOO_LARGE`
("The uploaded file exceeds the 10 MB size limit" — the message is computed from
`maxFileSizeBytes / (1024*1024)` in `GlobalExceptionHandler`). Run `mvn test` (the `FileValidatorTest`
sets its own small limit, unaffected).
**Reference solution:** the three YAML values plus `AppProperties.Upload` default
`private long maxFileSizeBytes = 10L * 1024 * 1024;`.
**You learn:** two layers enforce the limit (Spring multipart parser and the explicit `FileValidator` check).

---

## Exercise 7 — Add a stopword

**Where:** `knowledge/QueryAnalyzer.java` `STOPWORDS`.
**Steps:** add `"overview"` to the set; add a test in `QueryAnalyzerTest`:
`analyzer.analyze("overview of hashing").terms()` equals `[hashing]`; run `mvn test -Dtest=QueryAnalyzerTest`.
**Reference solution:** add `"overview"` to the `Set.of(...)` (mind the commas) and the test:
```java
@Test
void removesNewlyAddedStopword() {
    assertEquals(List.of("hashing"), analyzer.analyze("overview of hashing").terms());
}
```
**You learn:** stopwords are plain configuration inside the analyzer; FAQ matching uses the same
`contentTerms` method so FAQ questions are filtered identically.

---

## Exercise 8 — New endpoint: course statistics

**Goal:** `GET /api/courses/{id}/stats` → `{ courseId, code, name, documents, readyDocuments, faqs }`.
**Where:** `course/CourseDtos.java`, `course/CourseService.java`, `course/CourseController.java`.
**Reference solution:**
```java
// CourseDtos.java — add inside the class
public record CourseStatsResponse(Long courseId, String code, String name,
                                  long documents, long readyDocuments, long faqs) {}
```
```java
// CourseService.java — add method (faqRepository is already injected)
@Transactional(readOnly = true)
public CourseStatsResponse stats(Long id) {
    Course course = findWithDetails(id);
    return new CourseStatsResponse(course.getId(), course.getCode(), course.getName(),
            documentRepository.countByCourseId(id),
            documentRepository.countByCourseIdAndStatus(id, DocumentStatus.READY),
            faqRepository.countByCourseId(id));
}
```
```java
// CourseController.java — add method
@GetMapping("/{id}/stats")
public CourseDtos.CourseStatsResponse stats(@PathVariable Long id) {
    return courseService.stats(id);
}
```
**Verify:** `cd backend && mvn test`; `curl http://localhost:8080/api/courses/1/stats -H "Authorization: Bearer <token>"`
→ `{"courseId":1,"code":"CS301","name":"Database Systems","documents":1,"readyDocuments":1,"faqs":3}` (after uploading the PDF; values depend on data).
**You learn:** controller → service → repositories, DTO record, any authenticated role because no
`@PreAuthorize` is present.

---

## Exercise 9 — Let the course's instructor manage documents uploaded by an admin

**Goal:** ownership rule change: an instructor may also manage a document if the document's course is
assigned to them.
**Where:** `document/DocumentService.java` `requireManageAccess(...)`.
**Reference solution:**
```java
private static void requireManageAccess(CourseDocument document, UserPrincipal principal) {
    if (principal.getRole() == Role.ADMIN) {
        return;
    }
    if (principal.getRole() == Role.INSTRUCTOR) {
        boolean uploader = Objects.equals(document.getUploadedBy().getId(), principal.getId());
        boolean courseOwner = Objects.equals(document.getCourse().getInstructor().getId(), principal.getId());
        if (uploader || courseOwner) {
            return;
        }
    }
    throw new ForbiddenException("You can only manage documents that you uploaded");
}
```
**Verify:** add an integration test: admin uploads a TXT to course 1; instructor1 edits it → 200;
instructor2 edits it → 403. Existing tests still pass because instructor2 is not course 1's owner.
**You learn:** "ownership" is a business rule you define and test — and you see that `document.getCourse()`
is loaded because the repository uses `JOIN FETCH d.course`.

---

## Exercise 10 — Validation: FAQ question must be at least 10 characters

**Where:** `faq/FaqDtos.java` `FaqRequest.question`.
**Reference solution:** change `@Size(max = 500, …)` to
`@Size(min = 10, max = 500, message = "Question must be 10-500 characters")`.
**Verify:** `mvn test` (seed questions are longer; `FaqIntegrationTest` uses "Q?" in negative tests
expecting 403/400 — the invalid-question case still returns 400 `VALIDATION_FAILED`, check the test
name/message), then `curl -X POST /api/faqs` with `"question":"Short?"` → 400 with `fieldErrors.question`.
**You learn:** Bean Validation messages flow into `GlobalExceptionHandler` → frontend `errorMessage`.
Also update the frontend dialog label if you want consistent hints (`FaqManagement.vue`).

---

## Exercise 11 — Backend test: reject a punctuation-only query

**Where:** `src/test/java/com/campus/courseqa/knowledge/QueryAnalyzerTest.java`.
**Reference solution:**
```java
@Test
void rejectsQueryWithOnlyPunctuation() {
    BadRequestException ex = assertThrows(BadRequestException.class,
            () -> analyzer.analyze("!!! ??? *** ---"));
    assertEquals("NO_SEARCHABLE_TERMS", ex.getCode());
}
```
**Verify:** `mvn test -Dtest=QueryAnalyzerTest` → 9 tests pass.
**You learn:** how the existing `NO_SEARCHABLE_TERMS` path handles symbols (regex finds no tokens).

---

## Exercise 12 — Frontend citation format: "p. 2" instead of "Page 2"

**Where:** `frontend/src/utils/format.js` `citationText` and `frontend/tests/format.spec.js`.
**Reference solution:** in `citationText`, change `Page ${passage.pageStart}` to
`p. ${passage.pageStart}` and `Pages ${pageStart}–${pageEnd}` to `pp. ${pageStart}–${pageEnd}`;
update the two expectations in `tests/format.spec.js` (`'p. 2 · Chunk 4'`, `'pp. 2–4 · Normalization · Chunk 2'`).
**Verify:** `cd frontend && npm test` → 12 pass; reload the search page and look at a PDF result.
**You learn:** presentation strings are isolated in pure functions with unit tests.

---

## Exercise 13 — Admin stats: top 5 popular queries instead of 10

**Where:** `admin/AdminStatsService.java` `TOP_QUERY_LIMIT = 10`.
**Steps:** change to 5; add/verify via an integration test that inserts 6 different queries as
student1 and asserts `topQueries.length == 5` in `GET /api/admin/stats` (in
`AdminManagementIntegrationTest`). Run `mvn test -Dtest=AdminManagementIntegrationTest`.
**Reference solution:** `private static final int TOP_QUERY_LIMIT = 5;` and a test performing six
searches with different queries then expecting `jsonPath("$.topQueries", hasSize(5))`.
**You learn:** a JPQL constructor-expression query with `Pageable` limits the result.

---

## Exercise 14 — Frontend component test: `PassageCard` shows the "source removed" tag

**Where:** new file `frontend/tests/PassageCard.spec.js`.
**Reference solution (idea):**
```js
import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import PassageCard from '../src/components/PassageCard.vue'

describe('PassageCard', () => {
  it('marks removed source documents and hides the download button', () => {
    const wrapper = mount(PassageCard, {
      props: {
        passage: {
          rank: 1, documentId: null, documentTitle: 'Old Notes', courseCode: 'CS301',
          sectionTitle: null, pageStart: 2, pageEnd: 2, chunkIndex: 1,
          content: 'Database normalization removes redundancy.', highlights: [],
          matchedTerms: ['database'], score: 90, breakdown: null, sourceAvailable: false
        }
      },
      global: { stubs: { 'el-tag': true, 'el-tooltip': true, 'el-button': true } }
    })
    expect(wrapper.text()).toContain('Source document removed')
    expect(wrapper.findComponent({ name: 'ElButton' }).exists()).toBe(false)
  })
})
```
(Element Plus components can be stubbed with `global.stubs` to keep the test light; adjust to what
renders in your setup.) Run `npm test`.
**You learn:** how to test a presentational component with props and Element Plus stubs.

---

## Exercise 15 — Full-stack feature: "Clear my history"

**Goal:** a button on *My History* that deletes **all** of the signed-in user's history entries.
**Hints (implement yourself first):**
* Backend: `QueryHistoryRepository` — add `@Modifying @Query("DELETE FROM QueryHistory h WHERE h.user.id = :userId") int deleteAllByUserId(Long userId)`; `HistoryService.clearMine()` (`@Transactional`, uses `currentUser.id()`); `HistoryController` `@DeleteMapping` returning 204.
* Frontend: `historyApi.clearAll = () => http.delete('/history')`; in `HistoryView.vue` a danger button with `ElMessageBox.confirm` then `historyApi.clearAll()`, reload and reset `page = 1`.
* Tests: integration test — student1 searches twice, `DELETE /api/history` → 204, list empty, student2's history unaffected.
**Reference solution sketch:**
```java
// HistoryService
@Transactional
public void clearMine() {
    historyRepository.deleteAllByUserId(currentUser.id());   // passages removed by ON DELETE CASCADE
}
// HistoryController
@DeleteMapping
public ResponseEntity<Void> clearMine() {
    historyService.clearMine();
    return ResponseEntity.noContent().build();
}
```
Note: bulk delete `DELETE FROM QueryHistory` triggers the database `ON DELETE CASCADE` for
`query_result_passages`. **You learn:** a complete vertical slice through every layer.
**Warning:** never accept a `userId` from the client — always use `currentUser.id()`.

---

## Exercise 16 — Live micro-modification drill (defence practice)

Practise these quick edits with a stopwatch (target ≤ 2 minutes each):

1. **Token lifetime:** start the backend with
   `JWT_EXPIRATION_MINUTES=5 mvn spring-boot:run`; login; decode the JWT payload (base64url of the
   middle part) and confirm `exp − iat = 300`. Say which class reads the property (`JwtService`,
   `AppProperties.Security.Jwt`).
2. **Result count:** edit `app.search.max-results: 3` in `application.yml`, restart, search
   "round robin time quantum" → 3 passages; explain the call chain
   `PassageRetriever.retrieve → PassageRanker.rank(…, maxResults)`.
3. **Error message text:** change the message in `QueryAnalyzer` for `EMPTY_QUERY` to
   `"Please type a question"`; send `POST /api/search {"query":""}` — Bean Validation (`@NotBlank`)
   answers first (`VALIDATION_FAILED`), so to see your change send `{"query":"   "}`… which is also
   blank for `@NotBlank`; instead test a stopword-only query message (`NO_SEARCHABLE_TERMS`) to prove
   you understand which validation layer fires first. **Lesson:** `@NotBlank` runs before the service.
4. **Chunk size:** set `DocumentChunker.MAX_CHARS = 600`, reprocess the Markdown sample, observe
   more chunks in the drawer, then revert the constant and reprocess again.

**You learn:** confidence that you can change the real system live and explain every step.

---

## Exercise 17 — Reduce the feedback comment limit to 300 characters (CR-5A)

**Goal:** allow feedback comments of at most 300 characters instead of 500, on the backend **and** in
the two frontend textareas.
**Where:**
* `backend/src/main/java/.../knowledge/FeedbackDtos.java` → `@Size(max = 500, ...)` on `FeedbackRequest.comment`;
* `frontend/src/views/student/StudentSearchView.vue` and `frontend/src/views/student/HistoryView.vue` → the feedback `el-input` has `maxlength="500"`.
**Steps:** change 500 → 300 in all three places; add one assertion to
`FeedbackIntegrationTest.feedbackRequiresOwnershipAndValidBody` sending `"x".repeat(301)` and expecting
`fieldErrors.comment`; run `mvn -Dtest=FeedbackIntegrationTest test`, `npm test`, and try a 301-character
comment in the browser.
**Reference solution sketch:**
```java
@Size(max = 300, message = "Comment must be at most 300 characters")
String comment
```
```html
<el-input v-model="feedbackComment" type="textarea" :rows="2" maxlength="300" show-word-limit ... />
```
Note: the database column `comment VARCHAR(500)` does not need to change (300 fits inside 500);
that is a deliberate safety margin. **You learn:** Bean Validation on the DTO is the real guard; the
HTML `maxlength` is only a convenience for the user.

---

## Exercise 18 — Admin dashboard: show only the 3 latest feedback items

**Goal:** change the "Recent answer feedback" list from 5 items to 3.
**Where:** `knowledge/AnswerFeedbackRepository.java` (`findTop5ByOrderByUpdatedAtDesc()`) and
`admin/AdminStatsService.java` (the call site).
**Steps:** rename the derived query method to `findTop3ByOrderByUpdatedAtDesc()` and update the call
in `AdminStatsService`. Spring Data JPA parses `Top3` from the method name — no SQL is written by
hand. Re-run `mvn test`: `FeedbackIntegrationTest` only submits two ratings, so it still passes
(its `hasSize(2)` assertion is unaffected). Then extend that test: save 4 ratings directly through
`feedbackRepository` (or via 4 searches) and assert `recentFeedback` has size 3 and contains the
newest ones.
**Reference solution sketch:**
```java
List<AnswerFeedback> findTop3ByOrderByUpdatedAtDesc();
```
**You learn:** how Spring Data derived queries encode limits (`TopN`) in the method name, and why a
test that only checks 2 rows cannot detect a limit change — always test the boundary.

---

## Exercise 19 — Full-stack: "Remove my feedback" (undo a rating)

**Goal:** a student can remove the rating on their own history entry (for example from the history
detail drawer), after which the entry shows "—" and the admin counts drop.
**Hints (implement yourself first):**
* Backend: `HistoryController` → `@DeleteMapping("/{id}/feedback")` returning 204;
  `HistoryService.removeFeedback(Long historyId)` (`@Transactional`): `findOwned(historyId)` first
  (404/403 ownership still applies!), then `feedbackRepository.findByQueryHistoryId(historyId).ifPresent(feedbackRepository::delete)`.
  Deleting nothing is not an error — the endpoint is idempotent (204 either way).
* Frontend: `historyApi.removeFeedback = (id) => http.delete(`/history/${id}/feedback`)`; in
  `HistoryView.vue` drawer next to "Change feedback" add a "Remove feedback" text button with
  `ElMessageBox.confirm`; on success set `detail.feedback = null`, keep the form open (empty) and
  reload the table so the Feedback column shows "—" again.
* Tests: in `FeedbackIntegrationTest` (or a new test method) rate a history entry as student1, call
  `DELETE /api/history/{id}/feedback` → 204, assert `feedbackRepository.count() == 0`; as student2 →
  403; unknown id → 404; call it twice → still 204.
**Reference solution sketch:**
```java
@Transactional
public void removeFeedback(Long historyId) {
    findOwned(historyId);                                   // 404 unknown, 403 not the owner
    feedbackRepository.findByQueryHistoryId(historyId).ifPresent(feedbackRepository::delete);
}
```
**You learn:** the same ownership rule (`findOwned`) protects every mutation of a history entry, and
a delete endpoint can be idempotent. **Warning:** never accept the student's id from the request —
always use `findOwned` → `currentUser.id()`.

---

## Exercise 20 — Frontend: show a helpful percentage on the admin dashboard

**Goal:** in `AdminDashboard.vue`, the "Answer feedback" stat card hint should also show the
percentage of helpful ratings, e.g. `50% helpful · 1 helpful · 1 not helpful`.
**Where:** `frontend/src/views/admin/AdminDashboard.vue` (script + the Answer feedback `stat-card`).
**Steps:** add a computed value:
```js
import { computed, onMounted, ref } from 'vue'
const feedbackTotal = computed(() => (stats.value ? stats.value.helpfulFeedbackCount + stats.value.notHelpfulFeedbackCount : 0))
const helpfulPercent = computed(() => (feedbackTotal.value ? Math.round((stats.value.helpfulFeedbackCount * 100) / feedbackTotal.value) : null))
```
and render `{{ helpfulPercent }}% helpful` only when `helpfulPercent !== null` (no division by zero
when nobody has rated yet). Run `npm run build` and look at the dashboard with 0 and with ≥ 1 ratings.
**You learn:** Vue computed properties stay reactive to `stats.value`, and null handling avoids
"NaN %" in the UI.

---

## Exercise 21 — Field rename across layers: `RecentFeedback.createdAt` → `updatedAt`

**Goal:** the admin "recent feedback" timestamp is actually the feedback's **update** time
(`feedback.getUpdatedAt()`), but the JSON field is named `createdAt`. Rename it consistently.
**Where:** `admin/AdminDtos.java` (`record RecentFeedback(String queryText, boolean helpful, String comment, Instant createdAt)`),
`admin/AdminStatsService.java` (constructor call — positional, so it still compiles after a rename),
`frontend/src/views/admin/AdminDashboard.vue` (`formatDateTime(row.createdAt)` → `row.updatedAt`),
`docs/02-design/api-specification.md` (the JSON example) — use search (`grep -rn "recentFeedback\|RecentFeedback\|row.createdAt" backend frontend`).
**Steps:** rename the record component; update the Vue template; run `mvn test` and `npm run build`;
check the admin dashboard still shows the time. Notice the backend test does not bind `createdAt`
by name, so the frontend and the docs are what must be updated.
**You learn:** record component names are part of the JSON/API contract (and of the documentation);
a rename must be followed through the DTO, the consumer and the spec.

---

## Exercise 22 — Live drill: CR-5A / CR-5B with curl and SQL (defence practice)

Practise these with a stopwatch (target ≤ 2 minutes each), on a freshly started backend:

1. **Token:** `TOKEN=$(curl -s -X POST localhost:8080/api/auth/login -H "Content-Type: application/json" -d '{"username":"student1","password":"Student@123"}' | python3 -c "import sys,json;print(json.load(sys.stdin)['token'])")`
2. **Ask and rate:** `POST /api/search {"query":"What is database normalization?"}` → copy `historyId`;
   `PUT /api/history/<id>/feedback {"helpful":true,"comment":"clear"}` → 200. Repeat with
   `{"helpful":false}` → same feedback `id`, `helpful` false, `comment` null.
3. **Prove one row and the cascade in SQL:**
   `SELECT id, query_history_id, helpful, comment FROM course_qa.answer_feedback;` → one row;
   `DELETE FROM course_qa.query_history WHERE id = <id>;` → `SELECT COUNT(*) FROM course_qa.answer_feedback;`
   → 0 (the FK cascaded). Reload the database with `mysql -u root < database/init.sql` afterwards.
4. **Filter:** ask one question with the DS310 course filter selected in the search box, then
   `GET /api/history?courseId=4` → only entries asked with course 4 (not the "All courses" ones);
   `GET /api/history?courseId=999999` → `400 INVALID_COURSE_FILTER`;
   `GET /api/faqs?courseId=1` → 2 FAQs (1 and 2 only — the general FAQ 5 is NOT included, CR-5B strict); `GET /api/faqs` (no filter) → 5 incl. the general FAQ 5; `GET /api/faqs?courseId=999999` → 400.
5. **Explain while typing:** where the caller id comes from (JWT → `currentUser.id()`), why
   `UNIQUE (query_history_id)` exists, and why `409`/`400` codes differ (409 = duplicate conflict
   on other tables; feedback uses an upsert, not a duplicate insert).

**You learn:** confidence to reproduce, explain and modify the two mid-term changes live.

---

## Exercise 23 — Low-Satisfaction Questions: filter by minimum Not-helpful count (CR-5A)

**Goal:** add an optional query parameter `minNotHelpful` (default 1) to
`GET /api/instructor/low-satisfaction` so that instructors can see only questions with at least N
"Not helpful" ratings.
**Where:** `knowledge/LowSatisfactionController.java` (`@RequestParam(defaultValue = "1") int minNotHelpful`),
`knowledge/LowSatisfactionService.java` (`list(Long courseId, int minNotHelpful)`).
**Steps:** pass the parameter from the controller; in the service reject values below 1 with
`throw new BadRequestException("INVALID_PARAMETER", "minNotHelpful must be at least 1")`; when
building the items skip groups with `group.notHelpful < minNotHelpful`; totals should reflect the
returned items only. Update `LowSatisfactionIntegrationTest`: with two questions (one rated Not
helpful once, one rated Not helpful twice), `?minNotHelpful=2` returns only the second, and
`?minNotHelpful=0` returns 400 `INVALID_PARAMETER`.
**Reference solution sketch:**
```java
// LowSatisfactionController
@GetMapping
@PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
public LowSatisfactionReport list(@RequestParam(required = false) Long courseId,
                                  @RequestParam(defaultValue = "1") int minNotHelpful) {
    return lowSatisfactionService.list(courseId, minNotHelpful);
}
// LowSatisfactionService.list(Long courseId, int minNotHelpful)
if (minNotHelpful < 1) {
    throw new BadRequestException("INVALID_PARAMETER", "minNotHelpful must be at least 1");
}
// ... inside the grouping loop
if (group.notHelpful == 0 || group.notHelpful < minNotHelpful) continue;
```
**You learn:** how optional query parameters flow from controller to service, how validation
errors use the typed exception, and why the totals must be computed after the filter.
**Warning:** keep the ownership checks (own courses only) before any filtering.

---

## Exercise 24 — Live drill: CR-5A instructor flow with curl and SQL (defence practice)

Practise with a stopwatch (target ≤ 3 minutes), on a freshly reset database
(`mysql -u root < database/init.sql`) and the backend running:

1. **Student asks with a course filter and rates the answer Not helpful.**
   ```bash
   TOKEN=$(curl -s -X POST localhost:8080/api/auth/login -H "Content-Type: application/json" \
     -d '{"username":"student1","password":"Student@123"}' | python3 -c "import sys,json;print(json.load(sys.stdin)['token'])")
   curl -s -X POST localhost:8080/api/search -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
     -d '{"query":"What is the capital of France?","courseId":3}'        # note historyId
   curl -s -X PUT localhost:8080/api/history/<historyId>/feedback -H "Authorization: Bearer $TOKEN" \
     -H "Content-Type: application/json" -d '{"helpful":false,"comment":"No material about France"}'
   ```
2. **Instructor 2 (owns CS305 = course 3) sees the Low-Satisfaction Question.**
   ```bash
   T2=$(curl -s -X POST localhost:8080/api/auth/login -H "Content-Type: application/json" \
     -d '{"username":"instructor2","password":"Instructor@123"}' | python3 -c "import sys,json;print(json.load(sys.stdin)['token'])")
   curl -s localhost:8080/api/instructor/low-satisfaction -H "Authorization: Bearer $T2"
   ```
   Expect one item: `courseCode "CS305"`, `notHelpfulCount 1`, `latestComment "No material about France"`,
   `suggestedKeywords "capital, france"`, `faqExists false`. As instructor1 the same call must NOT
   contain this question (403 if you pass `?courseId=3`).
3. **Convert to FAQ with the prefilled payload.**
   ```bash
   curl -s -X POST localhost:8080/api/faqs -H "Authorization: Bearer $T2" -H "Content-Type: application/json" \
     -d '{"question":"What is the capital of France?","answer":"Not covered by CS305; check the course outline.","keywords":"capital, france","priority":10,"active":true,"courseId":3}'
   ```
   Expect `201` with `id` (e.g. 100). Repeat the same POST → `409 CONFLICT`
   `An FAQ with this question already exists for this course (FAQ #100)`.
   Call the low-satisfaction endpoint again → `faqExists true`, `faqId 100`.
4. **Students now get the official answer — only in that course.**
   Search `{"query":"What is the capital of France?","courseId":3}` as student1 → `answerMode "FAQ_ONLY"`,
   one FAQ match with the new answer; the same query with `"courseId":1` → `faqMatches` empty (strict CR-5B).
5. **SQL proof:** `SELECT id, course_id, question, priority, active FROM course_qa.faqs WHERE id = 100;`
   and `SELECT DISTINCT normalized_query FROM course_qa.query_history;`

**You learn:** to reproduce and explain the official CR-5A instructor flow and the strict CR-5B
scoping live — scope rules, prefilled conversion payload, duplicate rejection and search recall.
