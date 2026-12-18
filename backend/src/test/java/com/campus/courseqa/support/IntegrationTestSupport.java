package com.campus.courseqa.support;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Base class for integration tests.
 *
 * <p>Tests run against the real MySQL schema in the dedicated {@code course_qa_test} database
 * (profile "test", created by database/init-test.sql) with document processing switched to
 * synchronous mode. Data is committed for real because MySQL InnoDB only exposes new rows to
 * its FULLTEXT index after commit. Before every test method the reset script empties the test
 * database and re-inserts the seed data, so each test starts from a known state and the real
 * {@code course_qa} database is never touched.</p>
 */
@SpringBootTest
@ActiveProfiles("test")
@Sql(scripts = "/db/reset-test-data.sql", executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
public abstract class IntegrationTestSupport {

    protected static final Path SAMPLES = Path.of("../samples");

    @Autowired
    protected WebApplicationContext webApplicationContext;

    protected MockMvc mockMvc;

    @BeforeEach
    void setUpMockMvc() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();
    }

    protected static String json(String raw) {
        return raw.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    /** Returns the "Bearer <token>" Authorization header value for a seeded account. */
    protected String auth(String username, String password) throws Exception {
        String body = "{\"username\":\"" + json(username) + "\",\"password\":\"" + json(password) + "\"}";
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andReturn();
        String token = JsonPath.read(result.getResponse().getContentAsString(), "$.token");
        return "Bearer " + token;
    }

    protected String student1() throws Exception { return auth("student1", "Student@123"); }
    protected String student2() throws Exception { return auth("student2", "Student@123"); }
    protected String instructor1() throws Exception { return auth("instructor1", "Instructor@123"); }
    protected String instructor2() throws Exception { return auth("instructor2", "Instructor@123"); }
    protected String admin() throws Exception { return auth("admin", "Admin@123"); }

    protected MockMultipartFile sampleFile(String relativePath, String filename) throws IOException {
        return new MockMultipartFile("file", filename, "application/octet-stream",
                Files.readAllBytes(SAMPLES.resolve(relativePath)));
    }

    protected MockMultipartFile textFile(String filename, String content) {
        return new MockMultipartFile("file", filename, "text/plain", content.getBytes(StandardCharsets.UTF_8));
    }

    /** Uploads a file through the real endpoint and returns the JSON response body. */
    protected String upload(String bearer, long courseId, MockMultipartFile file, String title) throws Exception {
        var request = multipart("/api/documents")
                .file(file)
                .param("courseId", String.valueOf(courseId))
                .header(HttpHeaders.AUTHORIZATION, bearer);
        if (title != null) {
            request.param("title", title);
        }
        MvcResult result = mockMvc.perform(request).andExpect(status().isCreated()).andReturn();
        return result.getResponse().getContentAsString();
    }

    protected long uploadId(String bearer, long courseId, MockMultipartFile file, String title) throws Exception {
        Number id = JsonPath.read(upload(bearer, courseId, file, title), "$.id");
        return id.longValue();
    }
}
