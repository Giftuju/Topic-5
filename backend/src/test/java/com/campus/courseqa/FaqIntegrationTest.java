package com.campus.courseqa;

import com.campus.courseqa.support.IntegrationTestSupport;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Instant;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** FAQ maintenance rules: who may create/edit/delete which FAQ, active flag and document linking. */
class FaqIntegrationTest extends IntegrationTestSupport {

    private String createFaq(String bearer, String body, int expectedStatus) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/faqs").header(HttpHeaders.AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().is(expectedStatus)).andReturn();
        return result.getResponse().getContentAsString();
    }

    @Test
    void instructorsMaintainOnlyFaqsOfTheirOwnCourses() throws Exception {
        String own = "{\"question\":\"What is a composite key?\",\"answer\":\"A key made of two or more columns.\",\"keywords\":\"composite, key\",\"priority\":4,\"active\":true,\"courseId\":1}";
        String created = createFaq(instructor1(), own, 201);
        Number newId = JsonPath.read(created, "$.id");
        String createdUpdatedAt = JsonPath.read(created, "$.updatedAt");
        assertEquals("Database Systems", JsonPath.read(created, "$.courseName"));
        assertEquals("Dr. Daniel Okafor", JsonPath.read(created, "$.createdByName"));

        // Another instructor's course is out of scope.
        createFaq(instructor1(), "{\"question\":\"Q?\",\"answer\":\"A.\",\"courseId\":3}", 403);
        // Only administrators may create general (course-less) FAQs.
        createFaq(instructor1(), "{\"question\":\"Q?\",\"answer\":\"A.\"}", 403);
        // Students cannot maintain FAQs at all.
        createFaq(student1(), "{\"question\":\"Q?\",\"answer\":\"A.\",\"courseId\":1}", 403);

        // instructor2 may not edit or delete instructor1's FAQ.
        mockMvc.perform(put("/api/faqs/" + newId).header(HttpHeaders.AUTHORIZATION, instructor2())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"Changed?\",\"answer\":\"Changed.\",\"courseId\":3}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/faqs/" + newId).header(HttpHeaders.AUTHORIZATION, instructor2()))
                .andExpect(status().isForbidden());

        // The owner can edit and delete it. Regression (22 Dec 2026): the PUT response must already
        // carry the new updatedAt (saveAndFlush runs @PreUpdate before the DTO is mapped).
        Thread.sleep(30);
        String updated = mockMvc.perform(put("/api/faqs/" + newId).header(HttpHeaders.AUTHORIZATION, instructor1())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"What is a composite key (database)?\",\"answer\":\"Updated answer.\",\"keywords\":\"composite\",\"priority\":5,\"active\":true,\"courseId\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.question").value("What is a composite key (database)?"))
                .andExpect(jsonPath("$.priority").value(5))
                .andReturn().getResponse().getContentAsString();
        assertTrue(Instant.parse((String) JsonPath.read(updated, "$.updatedAt")).isAfter(Instant.parse(createdUpdatedAt)),
                "updatedAt in the FAQ PUT response must be newer than the creation timestamp");
        assertEquals((String) JsonPath.read(created, "$.createdAt"), (String) JsonPath.read(updated, "$.createdAt"));
        mockMvc.perform(delete("/api/faqs/" + newId).header(HttpHeaders.AUTHORIZATION, instructor1()))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/faqs/" + newId).header(HttpHeaders.AUTHORIZATION, instructor1()))
                .andExpect(status().isNotFound());
    }

    @Test
    void administratorsCanManageAnyFaqIncludingGeneralOnes() throws Exception {
        String general = createFaq(admin(), "{\"question\":\"How do I reset my password?\",\"answer\":\"Use the profile page.\",\"keywords\":\"password, reset\"}", 201);
        Number generalId = JsonPath.read(general, "$.id");
        assertTrue(JsonPath.read(general, "$.courseId") == null);

        // Admin can edit an FAQ belonging to an instructor's course and create for any course.
        mockMvc.perform(put("/api/faqs/" + generalId).header(HttpHeaders.AUTHORIZATION, admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"How can I change my password?\",\"answer\":\"Open My Profile and use the change password form.\",\"active\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.question").value("How can I change my password?"));
        createFaq(admin(), "{\"question\":\"Admin FAQ for OS?\",\"answer\":\"Answer.\",\"courseId\":3}", 201);

        mockMvc.perform(delete("/api/faqs/" + generalId).header(HttpHeaders.AUTHORIZATION, admin()))
                .andExpect(status().isNoContent());
    }

    @Test
    void managementListIsScopedPerRole() throws Exception {
        // instructor2 owns course 3 (FAQ 4) and nothing else in the seed data.
        mockMvc.perform(get("/api/faqs/manage").header(HttpHeaders.AUTHORIZATION, instructor2()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(4));

        // Admin sees all five seeded FAQs.
        mockMvc.perform(get("/api/faqs/manage").header(HttpHeaders.AUTHORIZATION, admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(5)));

        // Students cannot use the management endpoint.
        mockMvc.perform(get("/api/faqs/manage").header(HttpHeaders.AUTHORIZATION, student1()))
                .andExpect(status().isForbidden());
    }

    @Test
    void linkedDocumentMustBelongToTheSelectedCourse() throws Exception {
        long course3Doc = uploadId(instructor2(), 3, sampleFile("valid/CS305_Process_Scheduling_Notes.txt", "os.txt"), "OS Notes");
        long course1Doc = uploadId(instructor1(), 1, sampleFile("valid/CS301_Lecture_Notes_Database_Systems.pdf", "db.pdf"), "DB Notes");

        // Course 1 + course-3 document -> rejected.
        mockMvc.perform(post("/api/faqs").header(HttpHeaders.AUTHORIZATION, instructor1())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"Q?\",\"answer\":\"A.\",\"courseId\":1,\"documentId\":" + course3Doc + "}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("does not belong")));

        // Matching course + document accepted; response exposes the linked document title.
        String created = createFaq(instructor1(),
                "{\"question\":\"Where are normalization rules explained?\",\"answer\":\"In the attached lecture notes.\",\"courseId\":1,\"documentId\":" + course1Doc + "}", 201);
        assertEquals("DB Notes", JsonPath.read(created, "$.documentTitle"));
        assertEquals(Boolean.TRUE, JsonPath.read(created, "$.active"));
        assertEquals(0, ((Number) JsonPath.read(created, "$.priority")).intValue());

        // Admin may omit courseId when linking a document: the course is derived from the document.
        String derived = createFaq(admin(),
                "{\"question\":\"Admin linked FAQ?\",\"answer\":\"Answer.\",\"documentId\":" + course3Doc + "}", 201);
        assertEquals(3, ((Number) JsonPath.read(derived, "$.courseId")).intValue());

        // Non-existent ids are rejected as bad requests.
        mockMvc.perform(post("/api/faqs").header(HttpHeaders.AUTHORIZATION, admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"Q?\",\"answer\":\"A.\",\"courseId\":9999}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void inactiveFaqIsHiddenFromStudentsAndNeverMatched() throws Exception {
        mockMvc.perform(get("/api/faqs").header(HttpHeaders.AUTHORIZATION, student1()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(5)))
                .andExpect(jsonPath("$[?(@.id == 1)]", hasSize(1)));

        mockMvc.perform(put("/api/faqs/1").header(HttpHeaders.AUTHORIZATION, instructor1())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"What is database normalization?\",\"answer\":\"Temporarily hidden answer.\",\"keywords\":\"normalisation, 1NF, 2NF, 3NF, BCNF\",\"priority\":10,\"active\":false,\"courseId\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        List<Integer> activeIds = JsonPath.read(
                mockMvc.perform(get("/api/faqs").header(HttpHeaders.AUTHORIZATION, student1()))
                        .andReturn().getResponse().getContentAsString(), "$[*].id");
        assertEquals(4, activeIds.size());
        assertTrue(!activeIds.contains(1));

        String searchBody = mockMvc.perform(post("/api/search").header(HttpHeaders.AUTHORIZATION, student1())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"query\":\"what is database normalization\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertTrue(((List<?>) JsonPath.read(searchBody, "$.faqMatches")).isEmpty());
        assertEquals("NO_RESULTS", JsonPath.read(searchBody, "$.answerMode"));
    }

    @Test
    void activeFaqsCanBeScopedToACourse() throws Exception {
        // CR-5B (official wording "only that course's passages and FAQs"): course 1 has exactly
        // FAQs 1 and 2. The general FAQ 5 and course-3 FAQ 4 are NOT returned under a course filter.
        String course1 = mockMvc.perform(get("/api/faqs?courseId=1").header(HttpHeaders.AUTHORIZATION, student1()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andReturn().getResponse().getContentAsString();
        List<Integer> idsCourse1 = JsonPath.read(course1, "$[*].id");
        assertTrue(idsCourse1.contains(1) && idsCourse1.contains(2) && !idsCourse1.contains(5));

        String course3 = mockMvc.perform(get("/api/faqs?courseId=3").header(HttpHeaders.AUTHORIZATION, student1()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andReturn().getResponse().getContentAsString();
        List<Integer> idsCourse3 = JsonPath.read(course3, "$[*].id");
        assertTrue(idsCourse3.contains(4) && !idsCourse3.contains(5));

        // Without a course filter all five active FAQs, including the general FAQ 5, are listed.
        String unfiltered = mockMvc.perform(get("/api/faqs").header(HttpHeaders.AUTHORIZATION, student1()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(5)))
                .andReturn().getResponse().getContentAsString();
        List<Integer> idsUnfiltered = JsonPath.read(unfiltered, "$[*].id");
        assertTrue(idsUnfiltered.contains(5));

        // Regression (22 Dec 2026): seed rows inserted by SQL defaults must be stored in UTC like the
        // application writes them (not in the Mac's local time, which would be 8 hours in the future).
        List<String> faq1CreatedAt = JsonPath.read(unfiltered, "$[?(@.id == 1)].createdAt");
        assertEquals(1, faq1CreatedAt.size());
        assertTrue(Instant.parse(faq1CreatedAt.get(0)).isBefore(Instant.now().plusSeconds(120)),
                "SQL-seeded timestamps must be stored in UTC, not local time");

        mockMvc.perform(get("/api/faqs?courseId=999999").header(HttpHeaders.AUTHORIZATION, student1()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_COURSE_FILTER"));
    }

    @Test
    void faqValidationRejectsMissingQuestionOrAnswer() throws Exception {
        mockMvc.perform(post("/api/faqs").header(HttpHeaders.AUTHORIZATION, admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"\",\"answer\":\"Answer\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.question").exists());

        mockMvc.perform(post("/api/faqs").header(HttpHeaders.AUTHORIZATION, admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"Q?\",\"answer\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.answer").exists());

        // Regression for peer-testing issue #3 (23 Dec 2026): a question made only of punctuation
        // or symbols must be rejected on create and on update, with a clear field error.
        mockMvc.perform(post("/api/faqs").header(HttpHeaders.AUTHORIZATION, instructor1())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"????!!!!!\",\"answer\":\"Test answer.\",\"courseId\":1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors.question").value("Question must contain at least one letter or digit"));

        mockMvc.perform(put("/api/faqs/1").header(HttpHeaders.AUTHORIZATION, admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"????!!!!!\",\"answer\":\"Test answer.\",\"courseId\":1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.question").value("Question must contain at least one letter or digit"));
    }

    @Test
    void deletingTheLinkedDocumentKeepsTheFaqWithNullDocument() throws Exception {
        String instructor = instructor1();
        long docId = uploadId(instructor, 1, sampleFile("valid/CS301_Lecture_Notes_Database_Systems.pdf", "db.pdf"), "DB Notes");
        String created = createFaq(instructor,
                "{\"question\":\"Where is normalization explained?\",\"answer\":\"In the lecture notes.\",\"courseId\":1,\"documentId\":" + docId + "}", 201);
        Number faqId = JsonPath.read(created, "$.id");
        assertEquals("DB Notes", JsonPath.read(created, "$.documentTitle"));

        mockMvc.perform(delete("/api/documents/" + docId).header(HttpHeaders.AUTHORIZATION, instructor))
                .andExpect(status().isNoContent());

        // ON DELETE SET NULL: the FAQ survives with no linked document.
        String activeFaqs = mockMvc.perform(get("/api/faqs?courseId=1").header(HttpHeaders.AUTHORIZATION, student1()))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        List<java.util.Map<String, Object>> faqs = JsonPath.read(activeFaqs, "$[?(@.id == " + faqId.intValue() + ")]");
        assertEquals(1, faqs.size());
        assertEquals("Where is normalization explained?", faqs.get(0).get("question"));
        assertTrue(faqs.get(0).get("documentId") == null);
        assertTrue(faqs.get(0).get("documentTitle") == null);
    }
}
