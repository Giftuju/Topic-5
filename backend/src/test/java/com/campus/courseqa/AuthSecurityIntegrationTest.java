package com.campus.courseqa;

import com.campus.courseqa.support.IntegrationTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.emptyOrNullString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Authentication, JWT handling and role-based access control at the HTTP layer. */
class AuthSecurityIntegrationTest extends IntegrationTestSupport {

    @Test
    void loginReturnsTokenAndSafeUserProfile() throws Exception {
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"student1\",\"password\":\"Student@123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token", not(emptyOrNullString())))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresInSeconds").value(1800))
                .andExpect(jsonPath("$.user.username").value("student1"))
                .andExpect(jsonPath("$.user.role").value("STUDENT"))
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist());
    }

    @Test
    void wrongPasswordAndUnknownUserGetTheSameGenericError() throws Exception {
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"student1\",\"password\":\"Wrong@123\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.message").value("Invalid username or password"));

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"ghost\",\"password\":\"Wrong@123\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid username or password"));
    }

    @Test
    void loginValidationRejectsBlankFields() throws Exception {
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"student1\",\"password\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors.password").exists());
    }

    @Test
    void protectedEndpointsRejectMissingOrInvalidTokens() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));

        mockMvc.perform(get("/api/auth/me").header(HttpHeaders.AUTHORIZATION, "Bearer not.a.token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
    }

    @Test
    void authenticatedUserCanReadOwnProfile() throws Exception {
        mockMvc.perform(get("/api/auth/me").header(HttpHeaders.AUTHORIZATION, student1()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("student1"))
                .andExpect(jsonPath("$.role").value("STUDENT"))
                .andExpect(jsonPath("$.fullName").value("Chidi Okeke"));
    }

    @Test
    void onlyAdminCanManageCategories() throws Exception {
        String body = "{\"name\":\"Test Category\",\"description\":\"Created by test\"}";

        mockMvc.perform(post("/api/categories").header(HttpHeaders.AUTHORIZATION, student1())
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("FORBIDDEN"));

        mockMvc.perform(post("/api/categories").header(HttpHeaders.AUTHORIZATION, instructor1())
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/categories").header(HttpHeaders.AUTHORIZATION, admin())
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.name").value("Test Category"));

        // Every signed-in role may READ categories.
        mockMvc.perform(get("/api/categories").header(HttpHeaders.AUTHORIZATION, student1()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", org.hamcrest.Matchers.hasSize(greaterThanOrEqualTo(4))));
    }

    @Test
    void adminEndpointsAreClosedToStudentsAndInstructors() throws Exception {
        mockMvc.perform(get("/api/admin/users").header(HttpHeaders.AUTHORIZATION, student1()))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/users").header(HttpHeaders.AUTHORIZATION, instructor1()))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/users").header(HttpHeaders.AUTHORIZATION, admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", org.hamcrest.Matchers.hasSize(greaterThanOrEqualTo(5))));

        mockMvc.perform(get("/api/admin/stats").header(HttpHeaders.AUTHORIZATION, student1()))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/stats").header(HttpHeaders.AUTHORIZATION, instructor1()))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/stats").header(HttpHeaders.AUTHORIZATION, admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usersByRole.STUDENT").exists());
    }

    @Test
    void documentManagementListIsClosedToStudents() throws Exception {
        mockMvc.perform(get("/api/documents").header(HttpHeaders.AUTHORIZATION, student1()))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/documents").header(HttpHeaders.AUTHORIZATION, instructor1()))
                .andExpect(status().isOk());
    }

    @Test
    void changePasswordRequiresTheCurrentPassword() throws Exception {
        String bearer = student1();

        mockMvc.perform(put("/api/auth/me/password").header(HttpHeaders.AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"Wrong@123\",\"newPassword\":\"NewPass@123\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_CURRENT_PASSWORD"));

        mockMvc.perform(put("/api/auth/me/password").header(HttpHeaders.AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"Student@123\",\"newPassword\":\"NewPass@123\"}"))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"student1\",\"password\":\"Student@123\"}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"student1\",\"password\":\"NewPass@123\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void weakNewPasswordIsRejectedByValidation() throws Exception {
        mockMvc.perform(put("/api/auth/me/password").header(HttpHeaders.AUTHORIZATION, student1())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"Student@123\",\"newPassword\":\"weak\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors.newPassword").exists());
    }

    @Test
    void disabledAccountCanNoLongerSignIn() throws Exception {
        mockMvc.perform(put("/api/admin/users/5").header(HttpHeaders.AUTHORIZATION, admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"student2@campus.edu\",\"fullName\":\"Amaka Eze\",\"role\":\"STUDENT\",\"active\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"student2\",\"password\":\"Student@123\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void changePasswordRejectsReusingTheSamePassword() throws Exception {
        mockMvc.perform(put("/api/auth/me/password").header(HttpHeaders.AUTHORIZATION, student1())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"Student@123\",\"newPassword\":\"Student@123\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("SAME_PASSWORD"));
    }
}
