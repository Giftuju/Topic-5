package com.campus.courseqa;

import com.campus.courseqa.knowledge.KnowledgeChunkRepository;
import com.campus.courseqa.support.IntegrationTestSupport;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import java.time.Instant;

import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Upload, validation, extraction/chunking, ownership rules, update, delete and reprocess. */
class DocumentIntegrationTest extends IntegrationTestSupport {

    @Autowired
    private KnowledgeChunkRepository chunkRepository;

    @Test
    void instructorUploadsAllFourFormatsAndTheyBecomeSearchableChunks() throws Exception {
        String bearer = instructor1();

        String pdf = upload(bearer, 1, sampleFile("valid/CS301_Lecture_Notes_Database_Systems.pdf", "db.pdf"),
                "CS301 Lecture Notes");
        Number pdfId = JsonPath.read(pdf, "$.id");
        org.junit.jupiter.api.Assertions.assertEquals("READY", JsonPath.read(pdf, "$.status"));
        org.junit.jupiter.api.Assertions.assertTrue(((Number) JsonPath.read(pdf, "$.chunkCount")).intValue() > 0);
        org.junit.jupiter.api.Assertions.assertTrue(chunkRepository.countByDocumentId(pdfId.longValue()) > 0);

        String docx = upload(bearer, 2, sampleFile("valid/SE302_Software_Testing_and_Agile.docx", "se.docx"),
                "SE302 Testing Notes");
        org.junit.jupiter.api.Assertions.assertEquals("READY", JsonPath.read(docx, "$.status"));
        Number docxId = JsonPath.read(docx, "$.id");

        String txt = upload(instructor2(), 3, sampleFile("valid/CS305_Process_Scheduling_Notes.txt", "os.txt"),
                "CS305 Scheduling");
        org.junit.jupiter.api.Assertions.assertEquals("READY", JsonPath.read(txt, "$.status"));

        String md = upload(instructor2(), 4, sampleFile("valid/DS310_Hashing_and_Hash_Tables.md", "hash.md"),
                "DS310 Hashing");
        org.junit.jupiter.api.Assertions.assertEquals("READY", JsonPath.read(md, "$.status"));

        // Chunk metadata: DOCX headings became section titles; PDF chunks carry real page numbers.
        mockMvc.perform(get("/api/documents/" + docxId + "/chunks").header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements", greaterThan(0)))
                .andExpect(jsonPath("$.content[0].sectionTitle", notNullValue()));

        mockMvc.perform(get("/api/documents/" + pdfId + "/chunks").header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].pageStart").value(1))
                .andExpect(jsonPath("$.content[0].content", containsString("Database Systems")))
                .andExpect(jsonPath("$.content[0].sectionTitle").doesNotExist());

        // Students only see READY documents in the course listing.
        mockMvc.perform(get("/api/documents/course/1").header(HttpHeaders.AUTHORIZATION, student1()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("CS301 Lecture Notes"));
    }

    @Test
    void studentsAndOtherInstructorsCannotUploadOrModifyForeignDocuments() throws Exception {
        String owner = instructor1();
        long docId = uploadId(owner, 1, sampleFile("valid/CS301_Lecture_Notes_Database_Systems.pdf", "db.pdf"), "DB Notes");

        // Student cannot upload anywhere.
        mockMvc.perform(multipart("/api/documents").file(textFile("x.txt", "hello world"))
                        .param("courseId", "1").header(HttpHeaders.AUTHORIZATION, student1()))
                .andExpect(status().isForbidden());

        // instructor2 does not own course 1.
        mockMvc.perform(multipart("/api/documents").file(textFile("x.txt", "hello world"))
                        .param("courseId", "1").header(HttpHeaders.AUTHORIZATION, instructor2()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", containsString("assigned to you")));

        // instructor2 cannot read, edit, delete or inspect chunks of instructor1's document.
        String other = instructor2();
        mockMvc.perform(put("/api/documents/" + docId).header(HttpHeaders.AUTHORIZATION, other)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Hacked\",\"description\":null,\"courseId\":3}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/documents/" + docId).header(HttpHeaders.AUTHORIZATION, other))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/documents/" + docId + "/chunks").header(HttpHeaders.AUTHORIZATION, other))
                .andExpect(status().isForbidden());

        // The management list of instructor2 does not contain instructor1's document.
        mockMvc.perform(get("/api/documents").header(HttpHeaders.AUTHORIZATION, other))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // Admin can see and manage everything.
        mockMvc.perform(get("/api/documents").header(HttpHeaders.AUTHORIZATION, admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void invalidUploadsAreRejectedWithClearErrors() throws Exception {
        String bearer = instructor1();

        mockMvc.perform(multipart("/api/documents").file(sampleFile("invalid/empty.txt", "empty.txt"))
                        .param("courseId", "1").header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("EMPTY_FILE"));

        mockMvc.perform(multipart("/api/documents").file(sampleFile("invalid/fake_document.pdf", "fake_document.pdf"))
                        .param("courseId", "1").header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_FILE_CONTENT"));

        mockMvc.perform(multipart("/api/documents").file(sampleFile("invalid/unsupported_format.rtf", "unsupported_format.rtf"))
                        .param("courseId", "1").header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_FILE_TYPE"));

        mockMvc.perform(multipart("/api/documents").file(sampleFile("invalid/binary_as_text.txt", "binary_as_text.txt"))
                        .param("courseId", "1").header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_FILE_CONTENT"));

        mockMvc.perform(multipart("/api/documents").param("courseId", "1").header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unreadableDocumentsEndInFailedStateWithReason() throws Exception {
        String bearer = instructor1();

        String scanned = upload(bearer, 1, sampleFile("invalid/blank_scanned_page.pdf", "blank_scanned_page.pdf"), null);
        org.junit.jupiter.api.Assertions.assertEquals("FAILED", JsonPath.read(scanned, "$.status"));
        org.junit.jupiter.api.Assertions.assertTrue(((String) JsonPath.read(scanned, "$.errorMessage")).contains("scanned"));
        org.junit.jupiter.api.Assertions.assertEquals(0, ((Number) JsonPath.read(scanned, "$.chunkCount")).intValue());

        String locked = upload(bearer, 1, sampleFile("invalid/password_protected.pdf", "password_protected.pdf"), null);
        org.junit.jupiter.api.Assertions.assertEquals("FAILED", JsonPath.read(locked, "$.status"));
        org.junit.jupiter.api.Assertions.assertTrue(((String) JsonPath.read(locked, "$.errorMessage")).contains("password-protected"));

        String broken = upload(bearer, 1, sampleFile("invalid/broken_word_package.docx", "broken_word_package.docx"), null);
        org.junit.jupiter.api.Assertions.assertEquals("FAILED", JsonPath.read(broken, "$.status"));
        org.junit.jupiter.api.Assertions.assertTrue(((String) JsonPath.read(broken, "$.errorMessage")).contains("corrupted"));

        // Default title comes from the file name.
        org.junit.jupiter.api.Assertions.assertEquals("blank_scanned_page", JsonPath.read(scanned, "$.title"));

        // Students cannot see FAILED documents; the owner and the admin can.
        Number failedId = JsonPath.read(scanned, "$.id");
        mockMvc.perform(get("/api/documents/" + failedId).header(HttpHeaders.AUTHORIZATION, student1()))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/documents/" + failedId + "/download").header(HttpHeaders.AUTHORIZATION, student1()))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/documents/" + failedId).header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FAILED"));
        mockMvc.perform(get("/api/documents/" + failedId + "/download").header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isOk());
    }

    @Test
    void downloadReturnsTheOriginalBytesWithAttachmentHeader() throws Exception {
        String bearer = instructor1();
        long id = uploadId(bearer, 1, sampleFile("valid/CS305_Process_Scheduling_Notes.txt", "scheduling-notes.txt"), "Scheduling");

        mockMvc.perform(get("/api/documents/" + id + "/download").header(HttpHeaders.AUTHORIZATION, student2()))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("scheduling-notes.txt")))
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_PLAIN));
    }

    @Test
    void ownerCanUpdateMetadataAndMoveDocumentBetweenOwnCourses() throws Exception {
        String bearer = instructor1();
        long id = uploadId(bearer, 1, sampleFile("valid/CS305_Process_Scheduling_Notes.txt", "notes.txt"), "Old title");

        String beforeUpdate = mockMvc.perform(get("/api/documents/" + id).header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String beforeUpdatedAt = JsonPath.read(beforeUpdate, "$.updatedAt");
        Thread.sleep(30);

        // Regression (22 Dec 2026): the update response must already contain the new updatedAt.
        String updated = mockMvc.perform(put("/api/documents/" + id).header(HttpHeaders.AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"New title\",\"description\":\"Moved to SE302\",\"courseId\":2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("New title"))
                .andExpect(jsonPath("$.courseCode").value("SE302"))
                .andExpect(jsonPath("$.description").value("Moved to SE302"))
                .andReturn().getResponse().getContentAsString();
        org.junit.jupiter.api.Assertions.assertTrue(
                Instant.parse((String) JsonPath.read(updated, "$.updatedAt")).isAfter(Instant.parse(beforeUpdatedAt)),
                "the document update response must contain the new updatedAt");

        // Moving into a course the instructor does not own is forbidden.
        mockMvc.perform(put("/api/documents/" + id).header(HttpHeaders.AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"New title\",\"description\":null,\"courseId\":3}"))
                .andExpect(status().isForbidden());

        // A document linked to an FAQ cannot be moved to another course.
        mockMvc.perform(post("/api/faqs").header(HttpHeaders.AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"Linked FAQ?\",\"answer\":\"Answer.\",\"courseId\":2,\"documentId\":" + id + "}"))
                .andExpect(status().isCreated());
        mockMvc.perform(put("/api/documents/" + id).header(HttpHeaders.AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"New title\",\"description\":null,\"courseId\":1}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("FAQ")));
    }

    @Test
    void deletingADocumentRemovesItsChunksAndTheStoredFile() throws Exception {
        String bearer = instructor1();
        long id = uploadId(bearer, 1, sampleFile("valid/CS301_Lecture_Notes_Database_Systems.pdf", "db.pdf"), "To delete");
        org.junit.jupiter.api.Assertions.assertTrue(chunkRepository.countByDocumentId(id) > 0);

        mockMvc.perform(delete("/api/documents/" + id).header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isNoContent());

        org.junit.jupiter.api.Assertions.assertEquals(0, chunkRepository.countByDocumentId(id));
        mockMvc.perform(get("/api/documents/" + id).header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/documents/" + id + "/download").header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isNotFound());
    }

    @Test
    void reprocessRebuildsChunksForReadyDocument() throws Exception {
        String bearer = instructor1();
        long id = uploadId(bearer, 1, sampleFile("valid/DS310_Hashing_and_Hash_Tables.md", "hash.md"), "Hashing");
        Number chunksBefore = JsonPath.read(
                mockMvc.perform(get("/api/documents/" + id).header(HttpHeaders.AUTHORIZATION, bearer))
                        .andReturn().getResponse().getContentAsString(), "$.chunkCount");

        mockMvc.perform(post("/api/documents/" + id + "/reprocess").header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("READY"))
                .andExpect(jsonPath("$.chunkCount").value(chunksBefore.intValue()));
    }

    @Test
    void unsupportedStatusFilterIsRejectedWithBadRequest() throws Exception {
        mockMvc.perform(get("/api/documents").param("status", "ARCHIVED")
                        .header(HttpHeaders.AUTHORIZATION, instructor1()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PARAMETER"))
                .andExpect(jsonPath("$.message", containsString("status")));
    }
}
