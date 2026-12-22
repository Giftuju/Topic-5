package com.campus.courseqa;

import com.campus.courseqa.support.IntegrationTestSupport;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import java.time.Instant;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Category, course, user management rules and the admin statistics endpoint. */
class AdminManagementIntegrationTest extends IntegrationTestSupport {

    private String createBody(String bearer, String url, String body, int expectedStatus) throws Exception {
        return mockMvc.perform(post(url).header(HttpHeaders.AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().is(expectedStatus)).andReturn().getResponse().getContentAsString();
    }

    @Test
    void categoriesEnforceUniquenessAndReferentialIntegrity() throws Exception {
        String admin = admin();

        String created = createBody(admin, "/api/categories", "{\"name\":\"Mathematics\",\"description\":\"Maths\"}", 201);
        Number id = JsonPath.read(created, "$.id");
        String categoryCreatedUpdatedAt = JsonPath.read(created, "$.updatedAt");

        createBody(admin, "/api/categories", "{\"name\":\"mathematics\"}", 409);
        createBody(admin, "/api/categories", "{\"name\":\"  \"}", 400);

        // Regression (22 Dec 2026): update responses must carry the new updatedAt (saveAndFlush).
        Thread.sleep(30);
        String categoryUpdated = mockMvc.perform(put("/api/categories/" + id).header(HttpHeaders.AUTHORIZATION, admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Applied Mathematics\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Applied Mathematics"))
                .andReturn().getResponse().getContentAsString();
        assertTrue(Instant.parse((String) JsonPath.read(categoryUpdated, "$.updatedAt")).isAfter(Instant.parse(categoryCreatedUpdatedAt)));

        // Category 1 still contains courses -> cannot be deleted.
        mockMvc.perform(delete("/api/categories/1").header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("course(s) still belong")));

        mockMvc.perform(delete("/api/categories/" + id).header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isNoContent());
        mockMvc.perform(put("/api/categories/" + id).header(HttpHeaders.AUTHORIZATION, admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Gone\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void coursesValidateInstructorRoleAndCodeUniqueness() throws Exception {
        String admin = admin();

        // A student cannot be assigned as instructor.
        createBody(admin, "/api/courses",
                "{\"code\":\"MA101\",\"name\":\"Calculus\",\"categoryId\":1,\"instructorId\":4}", 400);
        // Duplicate code (case-insensitive).
        createBody(admin, "/api/courses",
                "{\"code\":\"cs301\",\"name\":\"Duplicate\",\"categoryId\":1,\"instructorId\":2}", 409);
        // Missing category.
        createBody(admin, "/api/courses",
                "{\"code\":\"MA101\",\"name\":\"Calculus\",\"categoryId\":999,\"instructorId\":2}", 400);
        // Invalid code characters.
        createBody(admin, "/api/courses",
                "{\"code\":\"MA 101!\",\"name\":\"Calculus\",\"categoryId\":1,\"instructorId\":2}", 400);

        String created = createBody(admin, "/api/courses",
                "{\"code\":\"ma101\",\"name\":\"Calculus I\",\"description\":\"Limits and derivatives\",\"categoryId\":1,\"instructorId\":3}", 201);
        Number id = JsonPath.read(created, "$.id");
        org.junit.jupiter.api.Assertions.assertEquals("MA101", JsonPath.read(created, "$.code"));
        org.junit.jupiter.api.Assertions.assertEquals("Dr. Grace Adeyemi", JsonPath.read(created, "$.instructorName"));
        org.junit.jupiter.api.Assertions.assertEquals("Computer Science", JsonPath.read(created, "$.categoryName"));

        Thread.sleep(30);
        String courseUpdated = mockMvc.perform(put("/api/courses/" + id).header(HttpHeaders.AUTHORIZATION, admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"MA101\",\"name\":\"Calculus II\",\"categoryId\":3,\"instructorId\":2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Calculus II"))
                .andExpect(jsonPath("$.categoryName").value("Data Science"))
                .andReturn().getResponse().getContentAsString();
        assertTrue(Instant.parse((String) JsonPath.read(courseUpdated, "$.updatedAt")).isAfter(Instant.parse((String) JsonPath.read(created, "$.updatedAt"))));

        // A course that still has documents cannot be deleted.
        uploadId(instructor1(), 1, sampleFile("valid/CS305_Process_Scheduling_Notes.txt", "notes.txt"), "Notes");
        mockMvc.perform(delete("/api/courses/1").header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("document(s)")));

        mockMvc.perform(delete("/api/courses/" + id).header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isNoContent());
    }

    @Test
    void userManagementValidatesInputAndProtectsTheLastAdministrator() throws Exception {
        String admin = admin();

        // Weak password and invalid role/email fail validation.
        createBody(admin, "/api/admin/users",
                "{\"username\":\"newuser\",\"email\":\"new@campus.edu\",\"fullName\":\"New User\",\"password\":\"weak\",\"role\":\"STUDENT\"}", 400);
        createBody(admin, "/api/admin/users",
                "{\"username\":\"newuser\",\"email\":\"not-an-email\",\"fullName\":\"New User\",\"password\":\"NewUser@123\",\"role\":\"STUDENT\"}", 400);
        createBody(admin, "/api/admin/users",
                "{\"username\":\"newuser\",\"email\":\"new@campus.edu\",\"fullName\":\"New User\",\"password\":\"NewUser@123\",\"role\":\"SUPERUSER\"}", 400);

        String created = createBody(admin, "/api/admin/users",
                "{\"username\":\"newuser\",\"email\":\"new@campus.edu\",\"fullName\":\"New User\",\"password\":\"NewUser@123\",\"role\":\"STUDENT\"}", 201);
        Number id = JsonPath.read(created, "$.id");
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"newuser\",\"password\":\"NewUser@123\"}"))
                .andExpect(status().isOk());

        // Duplicate username / email.
        createBody(admin, "/api/admin/users",
                "{\"username\":\"NEWUSER\",\"email\":\"other@campus.edu\",\"fullName\":\"Dup\",\"password\":\"NewUser@123\",\"role\":\"STUDENT\"}", 409);
        createBody(admin, "/api/admin/users",
                "{\"username\":\"anotheruser\",\"email\":\"NEW@campus.edu\",\"fullName\":\"Dup\",\"password\":\"NewUser@123\",\"role\":\"STUDENT\"}", 409);

        // Promote, reset password, then login with the new password.
        Thread.sleep(30);
        String userUpdated = mockMvc.perform(put("/api/admin/users/" + id).header(HttpHeaders.AUTHORIZATION, admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"new@campus.edu\",\"fullName\":\"New Instructor\",\"role\":\"INSTRUCTOR\",\"active\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("INSTRUCTOR"))
                .andReturn().getResponse().getContentAsString();
        assertTrue(Instant.parse((String) JsonPath.read(userUpdated, "$.updatedAt")).isAfter(Instant.parse((String) JsonPath.read(created, "$.updatedAt"))));
        mockMvc.perform(put("/api/admin/users/" + id + "/password").header(HttpHeaders.AUTHORIZATION, admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"newPassword\":\"ResetPass@123\"}"))
                .andExpect(status().isNoContent());
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"newuser\",\"password\":\"NewUser@123\"}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"newuser\",\"password\":\"ResetPass@123\"}"))
                .andExpect(status().isOk());

        // Self-protection rules.
        mockMvc.perform(put("/api/admin/users/1").header(HttpHeaders.AUTHORIZATION, admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@campus.edu\",\"fullName\":\"System Administrator\",\"role\":\"STUDENT\",\"active\":true}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("own role")));
        mockMvc.perform(delete("/api/admin/users/1").header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isBadRequest());

        // Users who own data cannot be deleted, only disabled.
        mockMvc.perform(delete("/api/admin/users/2").header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("assigned to")));

        // A freshly created user without data can be deleted.
        mockMvc.perform(delete("/api/admin/users/" + id).header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/admin/users/" + id).header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isNotFound());
    }

    @Test
    void adminListSupportsRoleAndKeywordFilters() throws Exception {
        mockMvc.perform(get("/api/admin/users?role=INSTRUCTOR").header(HttpHeaders.AUTHORIZATION, admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
        mockMvc.perform(get("/api/admin/users?q=amaka").header(HttpHeaders.AUTHORIZATION, admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].username").value("student2"));
    }

    @Test
    void statsSummariseUsersDocumentsChunksFaqsAndQueries() throws Exception {
        uploadId(instructor1(), 1, sampleFile("valid/CS301_Lecture_Notes_Database_Systems.pdf", "db.pdf"), "DB Notes");
        mockMvc.perform(post("/api/search").header(HttpHeaders.AUTHORIZATION, student1())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"query\":\"what is the capital of france\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/search").header(HttpHeaders.AUTHORIZATION, student1())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"query\":\"What is database normalization?\"}"))
                .andExpect(status().isOk());

        String stats = mockMvc.perform(get("/api/admin/stats").header(HttpHeaders.AUTHORIZATION, admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalUsers").value(5))
                .andExpect(jsonPath("$.usersByRole.STUDENT").value(2))
                .andExpect(jsonPath("$.usersByRole.INSTRUCTOR").value(2))
                .andExpect(jsonPath("$.usersByRole.ADMIN").value(1))
                .andExpect(jsonPath("$.categories").value(3))
                .andExpect(jsonPath("$.courses").value(4))
                .andExpect(jsonPath("$.documents").value(1))
                .andExpect(jsonPath("$.documentsByStatus.READY").value(1))
                .andExpect(jsonPath("$.documentsByStatus.FAILED").value(0))
                .andExpect(jsonPath("$.chunks", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.faqs").value(5))
                .andExpect(jsonPath("$.totalQueries").value(2))
                .andExpect(jsonPath("$.noResultQueries").value(1))
                .andExpect(jsonPath("$.recentDocuments[0].title").value("DB Notes"))
                .andReturn().getResponse().getContentAsString();

        java.util.List<String> unanswered = JsonPath.read(stats, "$.unansweredQueries[*].query");
        org.junit.jupiter.api.Assertions.assertEquals(1, unanswered.size());
        org.junit.jupiter.api.Assertions.assertTrue(unanswered.get(0).toLowerCase().contains("capital of france"));
        java.util.List<String> top = JsonPath.read(stats, "$.topQueries[*].query");
        org.junit.jupiter.api.Assertions.assertEquals(2, top.size());
    }

    @Test
    void courseCatalogueCanBeFilteredByCategoryAndInstructor() throws Exception {
        String student = auth("student1", "Student@123");

        mockMvc.perform(get("/api/courses?categoryId=1").header(HttpHeaders.AUTHORIZATION, student))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].code").value("CS301"))
                .andExpect(jsonPath("$[1].code").value("CS305"));

        mockMvc.perform(get("/api/courses?instructorId=3").header(HttpHeaders.AUTHORIZATION, student))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].code").value("CS305"))
                .andExpect(jsonPath("$[1].code").value("DS310"));

        mockMvc.perform(get("/api/courses/mine").header(HttpHeaders.AUTHORIZATION, instructor1()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].code").value("CS301"))
                .andExpect(jsonPath("$[1].code").value("SE302"));

        mockMvc.perform(get("/api/courses/mine").header(HttpHeaders.AUTHORIZATION, student))
                .andExpect(status().isForbidden());
    }
}
