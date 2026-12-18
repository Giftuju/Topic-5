# 8. Document Uploading, Validation, Extraction and Chunking

The pipeline runs in this order:

```
POST /api/documents (multipart)
  → JwtAuthenticationFilter → @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
  → DocumentService.upload
      1. role check (students forbidden)
      2. course exists? instructor owns the course (admin: any course)
      3. FileValidator.validate(file)            ← rejects before anything is stored
      4. DocumentStorage.store(stream, ext)       ← saves as UUID.ext inside upload dir
      5. sanitise original filename, title, description
      6. INSERT course_documents (status = UPLOADED)         [inside @Transactional upload]
      7. DocumentProcessingDispatcher.dispatchAfterCommit(id)
      8. return DocumentResponse (UPLOADED/PROCESSING in async mode; READY/FAILED in sync mode)
  → (after commit, background thread)
  → DocumentProcessingService.process(id)
      tx1: status = PROCESSING (committed)
      extract → normalise → chunk (in memory)
      tx2: delete old chunks, INSERT knowledge_chunks, status = READY (+counts, processed_at)
      on any error tx3: delete chunks, status = FAILED (+error_message, processed_at)
```

---

## 8.1 Upload endpoint and ownership

`DocumentController.upload` (`POST /api/documents`, `consumes = multipart/form-data`):

```java
@PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
@PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
@ResponseStatus(HttpStatus.CREATED)
public DocumentResponse upload(@RequestParam("file") MultipartFile file,
                               @RequestParam("courseId") Long courseId,
                               @RequestParam(required = false) String title,
                               @RequestParam(required = false) String description)
```

`DocumentService.upload`:
1. `currentUser.require()` → `UserPrincipal`; `requireUploadRole(principal)` throws 403 for STUDENT
   (defence in depth if the annotation were ever removed).
2. `courseRepository.findWithDetailsById(courseId)` → 404 "Course not found" if missing.
3. If role is INSTRUCTOR and `course.getInstructor().getId()` ≠ principal id → 403
   "You can only upload documents to courses assigned to you". ADMIN may upload to any course.
4. `fileValidator.validate(file)` (see §8.2) returns the normalised lowercase extension.
5. `storage.store(file.getInputStream(), extension)` writes the file (§8.3).
6. Inside a `try` block (any runtime failure triggers `storage.deleteQuietly(storedFilename)` so no
   orphan file is left behind):
   * `sanitizeOriginalFilename`: strip directory parts after `/` or `\`, remove control characters,
     fallback `"document." + extension`, maximum 255 characters. **Display only** — never used on disk.
   * Title: trimmed request title, or filename without extension (fallback "Untitled document",
     max 200 chars). Description trimmed to null if blank (max 1000 chars).
   * `contentType` from the multipart part, truncated to 100 chars (informational).
   * Uploader loaded via `userRepository.findById(principal.getId())`.
   * `new CourseDocument(course, uploader, title, description, originalFilename, storedFilename,
     extension, contentType, fileSize)` → `documentRepository.save(document)` (status UPLOADED; the
     `@PrePersist` callback sets `createdAt`/`updatedAt`).
   * `processingDispatcher.dispatchAfterCommit(document.getId())`.
   * Reload via `findWithDetailsById` and return `DocumentResponse.from(...)`.

The whole method is `@Transactional`. In async mode the worker starts only after this transaction
**commits** (otherwise the worker could not see the row). In sync mode (`app.processing.async=false`,
used by tests) processing runs inside the same call, so the response already says READY or FAILED.

Config limits (`application.yml`): `spring.servlet.multipart.max-file-size: 20MB`,
`max-request-size: 21MB`, plus `app.upload.max-file-size-bytes: 20971520` checked explicitly in
`FileValidator`. Spring's `MaxUploadSizeExceededException` is mapped by `GlobalExceptionHandler` to
413 `FILE_TOO_LARGE` ("The uploaded file exceeds the 20 MB size limit").

---

## 8.2 File validation (`document/FileValidator.java`)

| Check | Code | Failure |
|-------|------|---------|
| Empty file | `file == null \|\| file.isEmpty() \|\| file.getSize() <= 0` | 400 `EMPTY_FILE` "The uploaded file is empty" |
| Too large | `file.getSize() > app.upload.maxFileSizeBytes` (20 971 520 bytes) | 413 `FILE_TOO_LARGE` "The uploaded file exceeds the 20 MB size limit" |
| Extension | `extensionOf(originalFilename)` → must be in `ALLOWED_EXTENSIONS = {pdf, docx, txt, md}` (lower-cased; path stripped; no dot → "") | 400 `INVALID_FILE_TYPE` "Unsupported file type. Allowed formats are: PDF (.pdf), Word (.docx), plain text (.txt) and Markdown (.md)" |
| PDF content | first 5 bytes must be `%PDF-` | 400 `INVALID_FILE_CONTENT` "The file extension is .pdf but the content is not a valid PDF document" |
| DOCX content | first 2 bytes `P`, `K` **and** a ZIP scan (max 500 entries) finds both `[Content_Types].xml` and `word/document.xml` | 400 `INVALID_FILE_CONTENT` "The file extension is .docx but the content is not a valid Word (.docx) document" |
| TXT/MD content | first 8192 bytes contain no NUL byte (`0x00`); whole file must decode as strict UTF-8 (`TextNormalizer.decodeUtf8Strict`) | 400 `INVALID_FILE_CONTENT` "…binary data, not plain text" / "…not valid UTF-8 text…" |

Why magic bytes? An attacker could rename `virus.exe` to `notes.pdf`. Checking the real bytes
prevents disguised files from entering the pipeline. Why is this separate from extraction errors?
Structure-only problems (corrupted but plausible files) pass validation and are reported as the
document's `FAILED` state with a readable `error_message`; obviously wrong files are rejected
immediately at upload with 400.

---

## 8.3 Secure storage (`storage/DocumentStorage.java`)

* **Upload directory:** `app.storage.upload-dir` (default `./data/uploads` relative to `backend/`),
  converted with `Paths.get(...).toAbsolutePath().normalize()`; `Files.createDirectories` on startup.
* **Generated file name:** `UUID.randomUUID() + "." + extension`, e.g.
  `550e8400-e29b-41d4-a716-446655440000.pdf`. The client never supplies it.
* **Pattern guard (`SAFE_STORED_NAME`):**
  `^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\.(pdf|docx|txt|md)$`
* **`resolveSafely(storedFilename)`:** rejects anything not matching the pattern (null, "../x.txt",
  "notes.txt", "/etc/passwd", UUID with `.exe`, …) with `StorageException`; then resolves inside
  `rootDir` and checks `resolved.startsWith(rootDir)` (defence against path traversal such as
  `../`). **Never** is `original_filename` used to build a path.
* `store(InputStream, ext)` copies with `StandardCopyOption.REPLACE_EXISTING`.
* `loadAsResource(name)` → `FileSystemResource`; missing file → `NotFoundException` (404
  "The stored file is no longer available on the server").
* `deleteQuietly(name)` → `Files.deleteIfExists`; failures logged as a warning, never thrown.
  Called after the delete transaction commits (`runAfterCommit` in `DocumentService.delete`).
* Tests: `DocumentStorageTest` (5 tests, `@TempDir`) prove rejection of traversal names and that a
  file outside the upload dir is never deleted.

---

## 8.4 Extractors (`extraction/`) — Strategy pattern

`TextExtractor` interface: `String supportedExtension()` and `ExtractionResult extract(Path file)`.
`ExtractorRegistry` receives all four Spring beans in its constructor and builds an unmodifiable map
`extension → extractor`; `forExtension(ext)` throws `DocumentProcessingException("Unsupported file format: ." + ext)`
when unknown. **Adding a format = add one class implementing `TextExtractor`; nothing else changes.**

`ExtractedBlock(String text, Integer pageNumber, String sectionTitle)` is the common unit.
`ExtractionResult(List<ExtractedBlock> blocks)` with `isEmpty()`.

### 8.4.1 `PdfTextExtractor` (Apache PDFBox 3.0.8) — extension `pdf`

* `Loader.loadPDF(file.toFile())` → `PDDocument`; `getNumberOfPages() == 0` → error "The PDF document has no pages".
* For each page `1..pageCount`: `PDFTextStripper.setStartPage(page); setEndPage(page); getText(document)`.
* Page text split into paragraphs on blank lines (`\R\s*\R+`), each normalised, added as
  `ExtractedBlock(text, page, null)`.
* **Section titles are NOT guessed for PDFs** → `null` (honest citations only).
* `InvalidPasswordException` → "The PDF is password-protected and cannot be processed"; `IOException`
  → "The PDF file appears to be corrupted or unreadable".
* A scanned (image-only) PDF yields zero blocks → processing fails later with
  "No extractable text was found. The PDF may be a scanned image; OCR is not supported".

### 8.4.2 `DocxTextExtractor` (Apache POI 6.0.1) — extension `docx`

* `new XWPFDocument(inputStream)`; iterate `document.getBodyElements()` (order-preserving mix of
  paragraphs and tables).
* `XWPFParagraph`: `getText()` → `TextNormalizer.normalize`; if style id (`paragraph.getStyle()`)
  lower-cased starts with `"heading"` or equals `"title"` / `"subtitle"` → `currentSection = truncate(text, 255)`.
  Every non-empty paragraph becomes `ExtractedBlock(text, null, currentSection)`.
* `XWPFTable`: each row → cell texts (normalised, non-empty) joined by `" | "` → block (for example
  `Unit testing | Verify one function or class in isolation | Developer`).
* DOCX has no fixed page layout → `pageNumber` is always `null`.
* `EncryptedDocumentException` → password-protected message; `IOException`/`RuntimeException` →
  corrupted. Test proof: `ExtractorsTest` on `SE302_Software_Testing_and_Agile.docx` finds sections
  "1. Software Testing Fundamentals", "2. Test-Driven Development and Regression Testing", etc.

### 8.4.3 `PlainTextExtractor` — extension `txt`

* `TextNormalizer.decodeUtf8Strict(Files.readAllBytes(file))` (rejects invalid UTF-8, strips BOM).
* NUL character anywhere → "The file appears to contain binary data, not plain text".
* Split on blank lines (`\R\s*\R+`), each paragraph normalised; `pageNumber = null`, `sectionTitle = null`.

### 8.4.4 `MarkdownExtractor` — extension `md`

Line-by-line state machine:
* ```` ``` ```` or `~~~` toggles `inCodeBlock`; non-empty lines inside a code block become plain
  blocks (fenced blocks stay searchable).
* Blank line flushes the accumulated paragraph buffer.
* Heading `^(#{1,6})\s+(.+?)\s*#*$` → `cleanInline(title)` → `currentSection = truncate(title, 255)`
  → heading itself becomes a block with its own title as section.
* Horizontal rule `^([-*_])(\s*\1){2,}$` → skipped.
* List item `^(?:[-*+]|\d+[.)])\s+(.*)$` → `cleanInline` → its own block.
* Blockquote prefix `^>+\s*` stripped; other text is appended to the paragraph buffer.
* `cleanInline` order: inline code `` `x` `` → x; image `![alt](url)` → alt; link `[text](url)` → text;
  bold `**x**`/`__x__` → x; strike `~~x~~` → x; italic `*x*` → x; italic `_x_` (word-bounded) → x;
  then `TextNormalizer.normalize`.
* `pageNumber = null`. Sections in the sample: "Hash Tables and Hashing", "Collision Resolution",
  "Complexity Analysis", "Applications", "Practice Questions".

---

## 8.5 Text normalisation (`extraction/TextNormalizer.java`)

| Operation | Implementation |
|-----------|----------------|
| Unicode compatibility | `Normalizer.normalize(raw, Normalizer.Form.NFKC)` — full-width letters `ＳＱＬ` become `SQL` |
| BOM | `\uFEFF` removed |
| Whitespace | `WHITESPACE_RUN = [\s\u00A0\u1680\u2000-\u200B\u202F\u205F\u3000]+` → single space; trimmed (NBSP, zero-width space, ideographic space all covered) |
| Strict UTF-8 | `decoder.onMalformedInput(REPORT).onUnmappableCharacter(REPORT)`; failure → `DocumentProcessingException` |
| `countWords` | `text.trim().split("\\s+").length` (0 for blank) |
| `truncate` | cut to max length for section titles / snapshots |

Normalisation runs per block inside the extractors/chunker and again in `DocumentProcessingService`
before counting characters, so different formats become comparable.

---

## 8.6 Chunking algorithm (`extraction/DocumentChunker.java`)

Constants: **`MAX_CHARS = 1200`** (≈ 200 words), **`OVERLAP_CHARS = 200`**.

1. **Build sentences** (`buildSentences`): for each normalised block keep a running character
   `offset` in the conceptual full text (`blockStart = offset; offset += text.length() + 2`).
   `BreakIterator.getSentenceInstance(Locale.ENGLISH)` finds sentence boundaries inside the block.
   Each sentence is trimmed at whitespace boundaries and recorded as an internal `Sentence(text,
   page, section, start, end)` with absolute offsets. A sentence longer than `MAX_CHARS` is split by
   `splitLongSentence` between words (`\S+` matcher) into greedy pieces ≤ `MAX_CHARS`.
2. **Greedy packing** (`packIntoChunks`): starting at `start`, add sentences while the joined
   length (with one space between sentences) stays ≤ `MAX_CHARS`; always take at least one sentence.
3. **Chunk draft:** `content` = sentences joined by one space; `sectionTitle` = first non-null
   section in the slice; `pageStart`/`pageEnd` = min/max non-null page numbers (both null if the
   format has no pages); `charStart` = first sentence start, `charEnd` = last sentence end;
   `wordCount` = `countWords(content)`; `chunkIndex` = position in the list (0-based).
4. **Overlap:** to start the next chunk, walk backwards from the last sentence adding trailing
   sentences while their total length stays ≤ `OVERLAP_CHARS`; the next chunk begins there so a
   definition cut at a boundary appears fully in one of the two chunks.
   If the backward walk reaches the chunk's own start (single-sentence chunk), the next chunk starts
   at `end` — therefore `start` always strictly increases and the loop always terminates.
5. Empty blocks are skipped; an empty input returns an empty list.

**Tests (`DocumentChunkerTest`, 7 tests):** metadata & word count (13), multi-chunk sizes ≤ 1200,
overlapping offsets and shared trailing context, page range 1–3 preserved, null pages for formats
without pages, very long sentence split (600 × "word."), empty input, termination.

**Why 1200 / 200?** ~200 words is a focused passage an instructor could read in one screen;
200-character overlap (~1–2 sentences) prevents answers from being split across chunk boundaries;
smaller chunks improve precision but increase row count and lose context.

---

## 8.7 Processing state machine and failure handling (`DocumentProcessingService` / `DocumentProcessingDispatcher`)

```
UPLOADED ──(tx1: set PROCESSING)──► PROCESSING ──(extract/normalise/chunk OK; tx2)──► READY
                                        │
                                        └──(any error; tx3)──► FAILED (+error_message)
FAILED or READY ──(owner clicks Reprocess)──► UPLOADED ──► …
```

* `process(Long documentId)` never throws to the caller; every failure is stored.
* tx1 via `transactionTemplate.execute(...)`: document missing → returns `null` (deleted before
  processing; logged "skipping"); else sets `status=PROCESSING`, `errorMessage=null`, saves, and
  returns `ProcessingInput(storedFilename, extension)`.
* Extraction: `storage.resolveSafely(...)`; `!Files.isRegularFile(path)` → "The stored file is
  missing on disk and cannot be processed"; `extractorRegistry.forExtension(ext).extract(path)`.
* Empty text message by extension: PDF → "No extractable text was found. The PDF may be a scanned
  image; OCR is not supported"; DOCX → "No extractable text was found in the Word document";
  others → "The file contains no readable text".
* tx2: `chunkRepository.deleteByDocumentId(documentId)` (bulk JPQL delete with
  `flushAutomatically = true, clearAutomatically = true`), then reload the document (if deleted
  meanwhile → return), build `KnowledgeChunk` entities from `ChunkDraft`s, `saveAll`, set
  `READY`, `chunkCount`, `extractedCharCount = fullText.length()`, `errorMessage=null`,
  `processedAt=now`, save.
* tx3 (`markFailed`): message truncated to 1000 chars; delete chunks; set `FAILED`, `errorMessage`,
  `chunkCount=0`, `extractedCharCount=0`, `processedAt=now`.
* `DocumentProcessingDispatcher`: sync when `app.processing.async=false`; otherwise after-commit
  submission to `documentTaskExecutor`; `TaskRejectedException` → markFailed with
  "The server is busy right now. Please click Reprocess in a moment".
* **Reprocess** (`DocumentService.reprocess`): owner/admin only; 409 if already PROCESSING; resets
  `UPLOADED / errorMessage=null / processedAt=null`; dispatches; returns refreshed DTO.
* **Delete** (`DocumentService.delete`): owner/admin only; `chunkRepository.deleteByDocumentId(id)`
  then `documentRepository.deleteById(id)`; file removed **after commit**; DB sets history passage
  `chunk_id`/`document_id` to NULL (snapshots stay); FAQ `document_id` NULL.
* **Update/move** (`DocumentService.update`): owner/admin; moving to another course requires that
  the instructor owns the target course; blocked with 409 when `faqRepository.countByDocumentId(id) > 0`.
* **Failures observed live (MAN-16…MAN-18 and `DocumentIntegrationTest`):** scanned/blank PDF →
  FAILED "scanned image"; password PDF → FAILED "password-protected"; broken DOCX → FAILED
  "corrupted or unreadable". Students get 404 on FAILED documents; the owner/admin see the reason.
