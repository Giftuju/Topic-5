package com.campus.courseqa;

import com.campus.courseqa.knowledge.AnswerFeedbackRepository;
import com.campus.courseqa.support.IntegrationTestSupport;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** CR-5A — answer feedback: submit/update, ownership, validation, cascade and admin statistics. */
class FeedbackIntegrationTest extends IntegrationTestSupport {

    @Autowired
    private AnswerFeedbackRepository feedbackRepository;

    private long searchAs(String bearer, String query) throws Exception {
        String body = mockMvc.perform(post("/api/search").header(HttpHeaders.AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"query\":\"" + json(query) + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        Number id = JsonPath.read(body, "$.historyId");
        return id.longValue();
    }

    @Test
    void studentCanSubmitAndUpdateFeedbackOnOwnQuery() throws Exception {
        String bearer = student1();
        long historyId = searchAs(bearer, "What is database normalization?");

        String firstResponse = mockMvc.perform(put("/api/history/" + historyId + "/feedback").header(HttpHeaders.AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"helpful\":true,\"comment\":\"Very clear explanation\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.queryHistoryId").value(historyId))
                .andExpect(jsonPath("$.helpful").value(true))
                .andExpect(jsonPath("$.comment").value("Very clear explanation"))
                .andReturn().getResponse().getContentAsString();
        String firstCreatedAt = JsonPath.read(firstResponse, "$.createdAt");
        String firstUpdatedAt = JsonPath.read(firstResponse, "$.updatedAt");

        // The list shows the feedback flag; the detail shows the full feedback object.
        mockMvc.perform(get("/api/history").header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].feedbackHelpful").value(true));
        mockMvc.perform(get("/api/history/" + historyId).header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.feedback.helpful").value(true))
                .andExpect(jsonPath("$.feedback.comment").value("Very clear explanation"));

        // Changing the rating updates the same row (still one feedback row) and clears the comment.
        // Regression (22 Dec 2026): the response must already carry the NEW updatedAt, not the old one
        // (the service now uses saveAndFlush so the @PreUpdate callback runs before the DTO is built).
        Thread.sleep(30);
        String updatedResponse = mockMvc.perform(put("/api/history/" + historyId + "/feedback").header(HttpHeaders.AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"helpful\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.helpful").value(false))
                .andExpect(jsonPath("$.comment").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        assertEquals(firstCreatedAt, JsonPath.read(updatedResponse, "$.createdAt"));
        assertTrue(Instant.parse((String) JsonPath.read(updatedResponse, "$.updatedAt")).isAfter(Instant.parse(firstUpdatedAt)),
                "updatedAt in the response after an update must be newer than the previous timestamp");
        assertEquals(1, feedbackRepository.count());
    }

    @Test
    void feedbackRequiresOwnershipAndValidBody() throws Exception {
        String owner = student1();
        long historyId = searchAs(owner, "hash table");

        mockMvc.perform(put("/api/history/" + historyId + "/feedback").header(HttpHeaders.AUTHORIZATION, student2())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"helpful\":true}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", containsString("own query history")));

        mockMvc.perform(put("/api/history/999999/feedback").header(HttpHeaders.AUTHORIZATION, owner)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"helpful\":true}"))
                .andExpect(status().isNotFound());

        mockMvc.perform(put("/api/history/" + historyId + "/feedback").header(HttpHeaders.AUTHORIZATION, owner)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors.helpful").exists());

        mockMvc.perform(put("/api/history/" + historyId + "/feedback").header(HttpHeaders.AUTHORIZATION, owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"helpful\":false,\"comment\":\"" + "x".repeat(501) + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.comment").exists());

        assertEquals(0, feedbackRepository.count());
    }

    @Test
    void deletingHistoryEntryAlsoDeletesItsFeedback() throws Exception {
        String bearer = student1();
        long historyId = searchAs(bearer, "round robin quantum");
        mockMvc.perform(put("/api/history/" + historyId + "/feedback").header(HttpHeaders.AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"helpful\":true}"))
                .andExpect(status().isOk());
        assertTrue(feedbackRepository.findByQueryHistoryId(historyId).isPresent());

        mockMvc.perform(delete("/api/history/" + historyId).header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isNoContent());

        assertFalse(feedbackRepository.findByQueryHistoryId(historyId).isPresent());
        assertEquals(0, feedbackRepository.count());
    }

    @Test
    void adminStatsIncludeFeedbackCountsAndRecentComments() throws Exception {
        String s1 = student1();
        String s2 = student2();
        long h1 = searchAs(s1, "What is database normalization?");
        long h2 = searchAs(s2, "What is the capital of France?");

        mockMvc.perform(put("/api/history/" + h1 + "/feedback").header(HttpHeaders.AUTHORIZATION, s1)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"helpful\":true}"))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/history/" + h2 + "/feedback").header(HttpHeaders.AUTHORIZATION, s2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"helpful\":false,\"comment\":\"No matching material yet\"}"))
                .andExpect(status().isOk());

        String stats = mockMvc.perform(get("/api/admin/stats").header(HttpHeaders.AUTHORIZATION, admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.helpfulFeedbackCount").value(1))
                .andExpect(jsonPath("$.notHelpfulFeedbackCount").value(1))
                .andExpect(jsonPath("$.recentFeedback", hasSize(2)))
                .andReturn().getResponse().getContentAsString();

        List<Map<String, Object>> recent = JsonPath.read(stats, "$.recentFeedback[*]");
        assertTrue(recent.stream().anyMatch(f -> "No matching material yet".equals(f.get("comment"))));
        // Privacy: recent feedback never exposes the student's identity.
        for (Map<String, Object> row : recent) {
            assertFalse(row.containsKey("userId"));
            assertFalse(row.containsKey("username"));
        }
    }
}
