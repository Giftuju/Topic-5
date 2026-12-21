package com.campus.courseqa;

import com.campus.courseqa.support.IntegrationTestSupport;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * CR-5A (instructor side, official wording): "instructors can view a list of Low-Satisfaction
 * Questions in the backend and convert any of them into an official FAQ entry with one click" —
 * retrieval of questions marked Not helpful, course ownership rules, conversion via the normal
 * FAQ creation endpoint, and duplicate handling.
 */
class LowSatisfactionIntegrationTest extends IntegrationTestSupport {

    private long searchAs(String bearer, String query, Long courseId) throws Exception {
        String body = courseId == null
                ? "{\"query\":\"" + json(query) + "\"}"
                : "{\"query\":\"" + json(query) + "\",\"courseId\":" + courseId + "}";
        String response = mockMvc.perform(post("/api/search").header(HttpHeaders.AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        Number id = JsonPath.read(response, "$.historyId");
        return id.longValue();
    }

    private void rate(String bearer, long historyId, boolean helpful, String comment) throws Exception {
        String body = comment == null
                ? "{\"helpful\":" + helpful + "}"
                : "{\"helpful\":" + helpful + ",\"comment\":\"" + json(comment) + "\"}";
        mockMvc.perform(put("/api/history/" + historyId + "/feedback").header(HttpHeaders.AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk());
    }

    private String lowSatisfaction(String bearer, String query) throws Exception {
        return mockMvc.perform(get("/api/instructor/low-satisfaction" + (query == null ? "" : query))
                        .header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }

    private String createFaq(String bearer, String body, int expectedStatus) throws Exception {
        return mockMvc.perform(post("/api/faqs").header(HttpHeaders.AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().is(expectedStatus)).andReturn().getResponse().getContentAsString();
    }

    @Test
    void instructorsSeeOnlyNotHelpfulQuestionsOfTheirOwnCoursesWithStatistics() throws Exception {
        String s1 = student1();
        String s2 = student2();

        // Course 1 (CS301, instructor1): a question that is NOT an existing FAQ, rated Not helpful
        // twice and Helpful once.
        long a1 = searchAs(s1, "Explain BCNF with an example", 1L);
        rate(s1, a1, false, "Missing examples");
        long a2 = searchAs(s1, "Explain BCNF with an example", 1L);
        rate(s1, a2, true, "Good");
        long a3 = searchAs(s2, "explain BCNF with an example", 1L);
        rate(s2, a3, false, "Too short");
        // A question rated Helpful only → must not appear in the low-satisfaction list.
        long d1 = searchAs(s1, "deadlock", 1L);
        rate(s1, d1, true, "Helpful");
        // Course 3 (CS305, instructor2): one Not helpful rating.
        long b1 = searchAs(s2, "What is the capital of France?", 3L);
        rate(s2, b1, false, "No France material");
        // No course filter ("All courses"): could belong to any course → visible to administrators only.
        long c1 = searchAs(s2, "Round robin time quantum", null);
        rate(s2, c1, false, "Unfiltered question");

        // instructor1 (owns CS301, SE302) sees one aggregated question for CS301.
        String own = lowSatisfaction(instructor1(), null);
        assertEquals(1, ((Number) JsonPath.read(own, "$.totalQuestions")).intValue());
        assertEquals(2, ((Number) JsonPath.read(own, "$.totalNotHelpful")).intValue());
        assertEquals(1, ((Number) JsonPath.read(own, "$.totalHelpful")).intValue());
        assertEquals(1, ((List<?>) JsonPath.read(own, "$.items")).size());
        // "explain" is one of QueryAnalyzer's stopwords, so the normalised query keeps the content terms only.
        assertEquals("bcnf example", JsonPath.read(own, "$.items[0].normalizedQuery"));
        assertTrue(((String) JsonPath.read(own, "$.items[0].queryText")).toLowerCase().contains("bcnf"));
        assertEquals(1, ((Number) JsonPath.read(own, "$.items[0].courseId")).intValue());
        assertEquals("CS301", JsonPath.read(own, "$.items[0].courseCode"));
        assertEquals("Database Systems", JsonPath.read(own, "$.items[0].courseName"));
        assertEquals(2, ((Number) JsonPath.read(own, "$.items[0].notHelpfulCount")).intValue());
        assertEquals(1, ((Number) JsonPath.read(own, "$.items[0].helpfulCount")).intValue());
        assertEquals("Too short", JsonPath.read(own, "$.items[0].latestComment"));
        assertEquals("bcnf, example", JsonPath.read(own, "$.items[0].suggestedKeywords"));
        assertEquals(false, JsonPath.read(own, "$.items[0].faqExists"));

        // The optional course filter works for own courses; a course with no questions is empty.
        assertEquals(1, ((Number) JsonPath.read(lowSatisfaction(instructor1(), "?courseId=1"), "$.totalQuestions")).intValue());
        assertEquals(0, ((Number) JsonPath.read(lowSatisfaction(instructor1(), "?courseId=2"), "$.totalQuestions")).intValue());

        // instructor2 (owns CS305, DS310) sees only the CS305 question.
        String other = lowSatisfaction(instructor2(), null);
        assertEquals(1, ((Number) JsonPath.read(other, "$.totalQuestions")).intValue());
        assertEquals("No France material", JsonPath.read(other, "$.items[0].latestComment"));
        assertEquals("CS305", JsonPath.read(other, "$.items[0].courseCode"));
        List<String> otherQueries = JsonPath.read(other, "$.items[*].queryText");
        assertFalse(otherQueries.stream().anyMatch(q -> q.toLowerCase().contains("bcnf")));

        // Admin sees every course plus the question asked without a course filter.
        String all = lowSatisfaction(admin(), null);
        assertEquals(3, ((Number) JsonPath.read(all, "$.totalQuestions")).intValue());
        List<Map<String, Object>> adminItems = JsonPath.read(all, "$.items");
        assertTrue(adminItems.stream().anyMatch(i -> String.valueOf(i.get("queryText")).toLowerCase().contains("capital of france")));
        List<Map<String, Object>> noCourse = adminItems.stream().filter(i -> i.get("courseId") == null).toList();
        assertEquals(1, noCourse.size());
        assertTrue(String.valueOf(noCourse.get(0).get("queryText")).toLowerCase().contains("round robin"));
        assertEquals("Unfiltered question", noCourse.get(0).get("latestComment"));
        // Privacy: the response never exposes the student who gave the feedback.
        for (Map<String, Object> item : adminItems) {
            assertFalse(item.containsKey("userId"));
            assertFalse(item.containsKey("username"));
            assertFalse(item.containsKey("studentName"));
        }
    }

    @Test
    void lowSatisfactionAccessIsRestrictedToOwnCoursesAndStaffRoles() throws Exception {
        String s1 = student1();
        long h1 = searchAs(s1, "What is database normalization?", 1L);
        rate(s1, h1, false, "Not enough detail");
        long h3 = searchAs(s1, "deadlock", 3L);
        rate(s1, h3, false, "Confusing");

        // Students cannot use the instructor endpoint; no token → 401.
        mockMvc.perform(get("/api/instructor/low-satisfaction").header(HttpHeaders.AUTHORIZATION, s1))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/instructor/low-satisfaction")).andExpect(status().isUnauthorized());

        // An instructor cannot request another instructor's course (instructor2: CS305/DS310; instructor1: CS301/SE302).
        mockMvc.perform(get("/api/instructor/low-satisfaction?courseId=1").header(HttpHeaders.AUTHORIZATION, instructor2()))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/instructor/low-satisfaction?courseId=3").header(HttpHeaders.AUTHORIZATION, instructor1()))
                .andExpect(status().isForbidden());

        // Unknown course → 400 for both roles.
        mockMvc.perform(get("/api/instructor/low-satisfaction?courseId=999999").header(HttpHeaders.AUTHORIZATION, instructor1()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_COURSE_FILTER"));
        mockMvc.perform(get("/api/instructor/low-satisfaction?courseId=999999").header(HttpHeaders.AUTHORIZATION, admin()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_COURSE_FILTER"));

        // Admin can filter any existing course.
        String course3 = lowSatisfaction(admin(), "?courseId=3");
        assertEquals(1, ((Number) JsonPath.read(course3, "$.totalQuestions")).intValue());
        assertEquals("deadlock", JsonPath.read(course3, "$.items[0].normalizedQuery"));

        // An instructor without courses sees an empty list, not other courses' questions.
        assertEquals(0, ((Number) JsonPath.read(lowSatisfaction(instructor2(), "?courseId=4"), "$.totalQuestions")).intValue());
    }

    @Test
    void convertingAQuestionCreatesAnOfficialFaqAndIsShownInListAndSearch() throws Exception {
        String s1 = student1();
        long historyId = searchAs(s1, "What is the capital of France?", 3L);
        rate(s1, historyId, false, "No material about France");

        String instructor2Token = instructor2();
        String before = lowSatisfaction(instructor2Token, null);
        assertEquals(1, ((Number) JsonPath.read(before, "$.totalQuestions")).intValue());
        assertEquals(false, JsonPath.read(before, "$.items[0].faqExists"));
        assertEquals("No material about France", JsonPath.read(before, "$.items[0].latestComment"));

        // "Convert to FAQ": the prefilled dialog sends the question, the course, the suggested
        // keywords and the answer the instructor reviewed → normal FAQ creation endpoint.
        String created = createFaq(instructor2Token,
                "{\"question\":\"What is the capital of France?\",\"answer\":\"This question is outside the CS305 syllabus; check the course outline for the topics covered.\","
                        + "\"keywords\":\"capital, France\",\"priority\":10,\"active\":true,\"courseId\":3}", 201);
        Number faqId = JsonPath.read(created, "$.id");

        String after = lowSatisfaction(instructor2Token, null);
        assertEquals(true, JsonPath.read(after, "$.items[0].faqExists"));
        assertEquals(faqId.intValue(), ((Number) JsonPath.read(after, "$.items[0].faqId")).intValue());
        assertEquals(true, JsonPath.read(after, "$.items[0].faqActive"));
        assertEquals("What is the capital of France?", JsonPath.read(after, "$.items[0].faqQuestion"));

        // The new official FAQ is now the standard answer when a student asks the same question.
        String scoped = mockMvc.perform(post("/api/search").header(HttpHeaders.AUTHORIZATION, s1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"query\":\"What is the capital of France?\",\"courseId\":3}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertEquals("FAQ_ONLY", JsonPath.read(scoped, "$.answerMode"));
        assertEquals(1, ((List<?>) JsonPath.read(scoped, "$.faqMatches")).size());
        assertEquals(faqId.intValue(), ((Number) JsonPath.read(scoped, "$.faqMatches[0].id")).intValue());

        // CR-5B strict scoping: another course's filter does not recall this CS305 FAQ.
        String otherCourse = mockMvc.perform(post("/api/search").header(HttpHeaders.AUTHORIZATION, s1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"query\":\"What is the capital of France?\",\"courseId\":1}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertTrue(((List<?>) JsonPath.read(otherCourse, "$.faqMatches")).isEmpty());
    }

    @Test
    void duplicateFaqQuestionsAreRejectedWithinTheSameScopeButAllowedInAnotherCourse() throws Exception {
        String instructor = instructor1();
        String created = createFaq(instructor,
                "{\"question\":\"What is a composite key?\",\"answer\":\"A key made of two or more columns.\",\"courseId\":1}", 201);
        Number faqId = JsonPath.read(created, "$.id");

        // Same question, same course, different case / punctuation / spacing → 409 naming the existing FAQ.
        mockMvc.perform(post("/api/faqs").header(HttpHeaders.AUTHORIZATION, instructor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"  what is a COMPOSITE   key \",\"answer\":\"Duplicate.\",\"courseId\":1}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"))
                .andExpect(jsonPath("$.message", containsString("already exists")))
                .andExpect(jsonPath("$.message", containsString("#" + faqId.intValue())));

        // The same question in another course of the same instructor is allowed (different scope).
        createFaq(instructor, "{\"question\":\"What is a composite key?\",\"answer\":\"SE302 answer.\",\"courseId\":2}", 201);

        // A question that equals a seeded FAQ of the course is a duplicate too.
        mockMvc.perform(post("/api/faqs").header(HttpHeaders.AUTHORIZATION, instructor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"what is database normalization\",\"answer\":\"Again.\",\"courseId\":1}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("FAQ #1")));

        // General FAQs (administrators) follow the same rule in their own scope.
        createFaq(admin(), "{\"question\":\"How do I contact support?\",\"answer\":\"Ask your instructor.\"}", 201);
        createFaq(admin(), "{\"question\":\"How do I contact support\",\"answer\":\"Duplicate.\"}", 409);

        // The same question as a course FAQ is a different scope and is allowed.
        createFaq(instructor, "{\"question\":\"How do I contact support?\",\"answer\":\"Course answer.\",\"courseId\":1}", 201);
    }

    @Test
    void updatingAnFaqToADuplicateQuestionIsRejectedWhileKeepingItsOwnQuestionIsAllowed() throws Exception {
        String instructor = instructor1();
        String created = createFaq(instructor,
                "{\"question\":\"What is a surrogate key?\",\"answer\":\"A system-generated key.\",\"courseId\":1}", 201);
        Number newId = JsonPath.read(created, "$.id");

        // Changing the new FAQ to the seeded FAQ 1 question → 409.
        mockMvc.perform(put("/api/faqs/" + newId).header(HttpHeaders.AUTHORIZATION, instructor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"What is database normalization?\",\"answer\":\"Answer.\",\"courseId\":1}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("already exists")));

        // Editing the FAQ while keeping its own question (even re-capitalised) is allowed.
        mockMvc.perform(put("/api/faqs/" + newId).header(HttpHeaders.AUTHORIZATION, instructor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"WHAT IS A SURROGATE KEY\",\"answer\":\"Improved answer.\",\"courseId\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").value("Improved answer."));

        // Moving it into another course where the same question already exists is rejected too.
        createFaq(instructor, "{\"question\":\"What is a surrogate key?\",\"answer\":\"Course 2 answer.\",\"courseId\":2}", 201);
        mockMvc.perform(put("/api/faqs/" + newId).header(HttpHeaders.AUTHORIZATION, instructor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"What is a surrogate key?\",\"answer\":\"Moved.\",\"courseId\":2}"))
                .andExpect(status().isConflict());
    }
}
