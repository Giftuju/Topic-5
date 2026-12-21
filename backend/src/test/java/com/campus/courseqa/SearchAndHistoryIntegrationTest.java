package com.campus.courseqa;

import com.campus.courseqa.support.IntegrationTestSupport;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** End-to-end retrieval, FAQ prioritisation, highlighting, citations and query-history behaviour. */
class SearchAndHistoryIntegrationTest extends IntegrationTestSupport {

    private String instructor1Token;
    private String instructor2Token;
    private String student1Token;
    private String student2Token;
    private long pdfDocId;

    @BeforeEach
    void uploadCourseMaterials() throws Exception {
        instructor1Token = instructor1();
        instructor2Token = instructor2();
        student1Token = student1();
        student2Token = student2();
        pdfDocId = uploadId(instructor1Token, 1, sampleFile("valid/CS301_Lecture_Notes_Database_Systems.pdf", "db.pdf"),
                "CS301 Lecture Notes");
        uploadId(instructor2Token, 3, sampleFile("valid/CS305_Process_Scheduling_Notes.txt", "os.txt"),
                "CS305 Process Scheduling");
        uploadId(instructor2Token, 4, sampleFile("valid/DS310_Hashing_and_Hash_Tables.md", "hash.md"),
                "DS310 Hashing");
    }

    private String search(String bearer, String query, Long courseId) throws Exception {
        String body = courseId == null
                ? "{\"query\":\"" + json(query) + "\"}"
                : "{\"query\":\"" + json(query) + "\",\"courseId\":" + courseId + "}";
        return mockMvc.perform(post("/api/search").header(HttpHeaders.AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }

    @Test
    void naturalLanguageQuestionReturnsPrioritisedFaqThenCitedPassagesWithHighlights() throws Exception {
        String body = search(student1Token, "What is database normalization?", null);

        assertEquals("FAQ_AND_PASSAGES", JsonPath.read(body, "$.answerMode"));
        assertEquals(1, ((List<?>) JsonPath.read(body, "$.faqMatches")).size(), "only the relevant FAQ must match");
        assertEquals(1, ((Number) JsonPath.read(body, "$.faqMatches[0].id")).intValue());
        assertEquals("What is database normalization?", JsonPath.read(body, "$.faqMatches[0].question"));
        assertEquals(1.0, ((Number) JsonPath.read(body, "$.faqMatches[0].score")).doubleValue(), 0.0001);

        List<String> passageTitles = JsonPath.read(body, "$.passages[*].documentTitle");
        assertFalse(passageTitles.isEmpty());
        assertEquals("CS301 Lecture Notes", passageTitles.get(0), "the definition passage should rank first");

        assertEquals("CS301", JsonPath.read(body, "$.passages[0].courseCode"));
        assertEquals(1, ((Number) JsonPath.read(body, "$.passages[0].pageStart")).intValue(), "PDF page citation");
        assertNull(JsonPath.read(body, "$.passages[0].sectionTitle"), "PDF sections must not be invented");
        assertTrue(((Number) JsonPath.read(body, "$.passages[0].score")).doubleValue() > 50);
        assertNotNull(JsonPath.read(body, "$.historyId"));

        List<Map<String, Object>> highlights = JsonPath.read(body, "$.passages[0].highlights");
        assertFalse(highlights.isEmpty());
        String content = JsonPath.read(body, "$.passages[0].content");
        for (Map<String, Object> highlight : highlights) {
            int start = ((Number) highlight.get("start")).intValue();
            int end = ((Number) highlight.get("end")).intValue();
            String term = (String) highlight.get("term");
            String matchedText = content.substring(start, end).toLowerCase();
            assertTrue(matchedText.startsWith(term) || matchedText.equals(term), "highlight must match the term");
        }
    }

    @Test
    void keywordSearchFindsTheMarkdownPassageWithSectionCitation() throws Exception {
        String body = search(student1Token, "separate chaining open addressing", null);

        assertEquals("PASSAGES_ONLY", JsonPath.read(body, "$.answerMode"));
        List<String> passageTitles = JsonPath.read(body, "$.passages[*].documentTitle");
        assertEquals("DS310 Hashing", passageTitles.get(0), "best passage must come from the hashing notes");
        List<?> matchedTerms = JsonPath.read(body, "$.passages[0].matchedTerms");
        assertEquals(4, matchedTerms.size(), "top passage matches all four query terms");
        assertTrue(matchedTerms.contains("separate"));
        // Lower-ranked passages may match only one of the terms (e.g. "open" in the OS notes),
        // but must never rank above the passage that covers the whole query.
        List<Double> scores = JsonPath.read(body, "$.passages[*].score");
        for (int i = 1; i < scores.size(); i++) {
            assertTrue(scores.get(i) <= scores.get(i - 1), "passages must be ordered by descending score");
        }
        assertTrue(((String) JsonPath.read(body, "$.passages[0].sectionTitle")).length() > 0);
        assertNull(JsonPath.read(body, "$.passages[0].pageStart"), "markdown has no page numbers");
        assertTrue(((List<?>) JsonPath.read(body, "$.passages[0].highlights")).size() >= 4);
    }

    @Test
    void courseFilterRestrictsFaqsAndPassagesToThatCourse() throws Exception {
        String filtered = search(student1Token, "deadlock", 1L);
        assertEquals("PASSAGES_ONLY", JsonPath.read(filtered, "$.answerMode"));
        List<String> titles = JsonPath.read(filtered, "$.passages[*].documentTitle");
        assertFalse(titles.isEmpty());
        assertTrue(titles.stream().allMatch("CS301 Lecture Notes"::equals));
        assertTrue(((List<?>) JsonPath.read(filtered, "$.faqMatches")).isEmpty(), "course-3 FAQ must not appear");

        String unfiltered = search(student1Token, "deadlock", null);
        assertEquals("FAQ_AND_PASSAGES", JsonPath.read(unfiltered, "$.answerMode"));
        assertEquals(4, ((Number) JsonPath.read(unfiltered, "$.faqMatches[0].id")).intValue());
    }

    @Test
    void courseFilterDoesNotRecallGeneralFaqs() throws Exception {
        // FAQ 5 is a general (course-less) FAQ: it matches only when no course filter is active.
        String all = search(student1Token, "How do I search the course materials?", null);
        assertEquals(1, ((List<?>) JsonPath.read(all, "$.faqMatches")).size());
        assertEquals(5, ((Number) JsonPath.read(all, "$.faqMatches[0].id")).intValue());

        // CR-5B (official wording "仅在该课程对应文档片段与 FAQ 中召回"): under a course filter only
        // that course's FAQs/passages may be recalled — the general FAQ must not appear.
        String scoped = search(student1Token, "How do I search the course materials?", 1L);
        assertTrue(((List<?>) JsonPath.read(scoped, "$.faqMatches")).isEmpty(),
                "a general FAQ must not be recalled when a course filter is active");
        List<String> titles = JsonPath.read(scoped, "$.passages[*].documentTitle");
        assertTrue(titles.stream().allMatch("CS301 Lecture Notes"::equals),
                "every passage returned under a course filter must belong to that course");
    }

    @Test
    void noResultQueryIsHandledGracefullyAndRecorded() throws Exception {
        String body = search(student1Token, "What is the capital of France?", null);

        assertEquals("NO_RESULTS", JsonPath.read(body, "$.answerMode"));
        assertTrue(((List<?>) JsonPath.read(body, "$.passages")).isEmpty());
        assertTrue(((List<?>) JsonPath.read(body, "$.faqMatches")).isEmpty());
        Number historyId = JsonPath.read(body, "$.historyId");
        assertNotNull(historyId);

        mockMvc.perform(get("/api/history/" + historyId).header(HttpHeaders.AUTHORIZATION, student1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resultCount").value(0))
                .andExpect(jsonPath("$.topFaq").doesNotExist())
                .andExpect(jsonPath("$.passages", hasSize(0)));
    }

    @Test
    void shortTermsUseWholeWordMatchingOnly() throws Exception {
        upload(instructor1Token, 1, textFile("ai-notes.txt",
                "AI is artificial intelligence. AI systems learn patterns; maintain the chain carefully."), "AI Notes");

        String body = search(student1Token, "AI", null);
        assertEquals("PASSAGES_ONLY", JsonPath.read(body, "$.answerMode"));
        List<String> contents = JsonPath.read(body, "$.passages[*].content");
        assertTrue(contents.stream().anyMatch(text -> text.contains("AI is artificial intelligence")));
        assertTrue(JsonPath.read(body, "$.passages[0].matchedTerms").toString().contains("ai"));
        List<Map<String, Object>> highlights = JsonPath.read(body, "$.passages[0].highlights");
        for (Map<String, Object> highlight : highlights) {
            String content = contents.get(0);
            String matched = content.substring(((Number) highlight.get("start")).intValue(), ((Number) highlight.get("end")).intValue());
            assertEquals("AI", matched, "only whole-word AI tokens may be highlighted, never 'ai' inside 'maintain' or 'chain'");
        }

        // No document contains a standalone "DB" token.
        String db = search(student1Token, "DB", null);
        assertEquals("NO_RESULTS", JsonPath.read(db, "$.answerMode"));
    }

    @Test
    void invalidQueriesAreRejectedWithValidationErrors() throws Exception {
        mockMvc.perform(post("/api/search").header(HttpHeaders.AUTHORIZATION, student1Token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"query\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors.query", containsString("must not be empty")));

        mockMvc.perform(post("/api/search").header(HttpHeaders.AUTHORIZATION, student1Token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"query\":\"what is the of and\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("NO_SEARCHABLE_TERMS"));

        mockMvc.perform(post("/api/search").header(HttpHeaders.AUTHORIZATION, student1Token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"query\":\"" + "a".repeat(501) + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));

        mockMvc.perform(post("/api/search").header(HttpHeaders.AUTHORIZATION, student1Token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"query\":\"normalization\",\"courseId\":99999}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_COURSE_FILTER"));

        mockMvc.perform(post("/api/search").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"query\":\"normalization\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void queryHistoryIsPrivateToItsOwner() throws Exception {
        Number historyId = JsonPath.read(search(student1Token, "round robin quantum", null), "$.historyId");

        mockMvc.perform(get("/api/history/" + historyId).header(HttpHeaders.AUTHORIZATION, student2Token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", containsString("own query history")));
        mockMvc.perform(delete("/api/history/" + historyId).header(HttpHeaders.AUTHORIZATION, student2Token))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/history").header(HttpHeaders.AUTHORIZATION, student2Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));

        mockMvc.perform(get("/api/history").header(HttpHeaders.AUTHORIZATION, student1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].queryText").value("round robin quantum"));

        String detail = mockMvc.perform(get("/api/history/" + historyId).header(HttpHeaders.AUTHORIZATION, student1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.queryText").value("round robin quantum"))
                .andExpect(jsonPath("$.passages", org.hamcrest.Matchers.not(hasSize(0))))
                .andReturn().getResponse().getContentAsString();
        int resultCount = JsonPath.read(detail, "$.resultCount");
        assertEquals(resultCount, ((List<?>) JsonPath.read(detail, "$.passages")).size());
        assertEquals("CS305 Process Scheduling", JsonPath.read(detail, "$.passages[0].documentTitle"));
        assertFalse(((List<?>) JsonPath.read(detail, "$.passages[0].highlights")).isEmpty(), "history re-highlights the saved passage");

        mockMvc.perform(delete("/api/history/" + historyId).header(HttpHeaders.AUTHORIZATION, student1Token))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/history/" + historyId).header(HttpHeaders.AUTHORIZATION, student1Token))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/history").header(HttpHeaders.AUTHORIZATION, student1Token))
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void historyPaginationReturnsNewestFirst() throws Exception {
        search(student1Token, "hash table", null);
        search(student1Token, "load factor", null);

        mockMvc.perform(get("/api/history?page=0&size=1").header(HttpHeaders.AUTHORIZATION, student1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].queryText").value("load factor"));
    }

    @Test
    void deletingADocumentKeepsHistoricalSnapshotsReadable() throws Exception {
        Number historyId = JsonPath.read(search(student1Token, "normalization", null), "$.historyId");

        mockMvc.perform(delete("/api/documents/" + pdfDocId).header(HttpHeaders.AUTHORIZATION, instructor1Token))
                .andExpect(status().isNoContent());

        String detail = mockMvc.perform(get("/api/history/" + historyId).header(HttpHeaders.AUTHORIZATION, student1Token))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        List<Map<String, Object>> passages = JsonPath.read(detail, "$.passages");
        assertFalse(passages.isEmpty());
        for (Map<String, Object> passage : passages) {
            assertEquals(Boolean.FALSE, passage.get("sourceAvailable"));
            assertNull(passage.get("documentId"));
            assertNull(passage.get("chunkId"));
            assertEquals("CS301 Lecture Notes", passage.get("documentTitle"));
        }
        assertTrue(((String) passages.get(0).get("passageText")).toLowerCase().contains("normalization"));

        // After deletion the document no longer contributes passages, but the FAQ still answers.
        String again = search(student1Token, "normalization", null);
        assertEquals("FAQ_ONLY", JsonPath.read(again, "$.answerMode"));
        assertTrue(((List<?>) JsonPath.read(again, "$.passages")).isEmpty());
        assertFalse(((List<?>) JsonPath.read(again, "$.faqMatches")).isEmpty());
    }

    @Test
    void deletingAnFaqKeepsTheHistoricalFaqSnapshot() throws Exception {
        Number historyId = JsonPath.read(search(student1Token, "What is database normalization?", null), "$.historyId");

        mockMvc.perform(delete("/api/faqs/1").header(HttpHeaders.AUTHORIZATION, instructor1Token))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/history/" + historyId).header(HttpHeaders.AUTHORIZATION, student1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.topFaq.question").value("What is database normalization?"))
                .andExpect(jsonPath("$.topFaq.answer", containsString("normalization")))
                .andExpect(jsonPath("$.topFaq.faqStillExists").value(false))
                .andExpect(jsonPath("$.topFaq.faqId").doesNotExist());

        // A new identical search still finds the document passages but no FAQ any more.
        String again = search(student1Token, "What is database normalization?", null);
        assertEquals("PASSAGES_ONLY", JsonPath.read(again, "$.answerMode"));
        assertTrue(((List<?>) JsonPath.read(again, "$.faqMatches")).isEmpty());
        assertTrue(((Number) JsonPath.read(again, "$.passages[0].score")).doubleValue() > 50);
    }

    @Test
    void courseScopedHistoryFilteringReturnsOnlyMatchingEntries() throws Exception {
        search(student1Token, "hash table", null);   // unfiltered -> no course recorded
        search(student1Token, "hash table", 4L);     // CR-5B: filtered to DS310 (course 4)

        mockMvc.perform(get("/api/history?page=0&size=10&courseId=4").header(HttpHeaders.AUTHORIZATION, student1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].courseName", containsString("DS310")));

        mockMvc.perform(get("/api/history?page=0&size=10").header(HttpHeaders.AUTHORIZATION, student1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));

        mockMvc.perform(get("/api/history?courseId=999999").header(HttpHeaders.AUTHORIZATION, student1Token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_COURSE_FILTER"));

        // Another student has no entries for that course.
        mockMvc.perform(get("/api/history?courseId=4").header(HttpHeaders.AUTHORIZATION, student2Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void historyPageSizeIsClampedToFifty() throws Exception {
        search(student1Token, "hash table", null);

        mockMvc.perform(get("/api/history?page=0&size=500").header(HttpHeaders.AUTHORIZATION, student1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(50))
                .andExpect(jsonPath("$.content", hasSize(1)));
    }
}
