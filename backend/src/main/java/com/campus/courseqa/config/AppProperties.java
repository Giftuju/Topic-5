package com.campus.courseqa.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Typed view of all {@code app.*} settings in application.yml.
 * Spring Boot binds YAML keys such as {@code app.storage.upload-dir}
 * to the nested {@link Storage#setUploadDir(String)} setter automatically.
 */
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private final Storage storage = new Storage();
    private final Processing processing = new Processing();
    private final Upload upload = new Upload();
    private final Search search = new Search();
    private final Security security = new Security();

    public Storage getStorage() { return storage; }
    public Processing getProcessing() { return processing; }
    public Upload getUpload() { return upload; }
    public Search getSearch() { return search; }
    public Security getSecurity() { return security; }

    public static class Storage {
        /** Folder where uploaded files are stored (relative paths are resolved from the backend working directory). */
        private String uploadDir = "./data/uploads";
        public String getUploadDir() { return uploadDir; }
        public void setUploadDir(String uploadDir) { this.uploadDir = uploadDir; }
    }

    public static class Processing {
        /** true = extract/chunk documents on a background thread; false = process synchronously in the request thread. */
        private boolean async = true;
        public boolean isAsync() { return async; }
        public void setAsync(boolean async) { this.async = async; }
    }

    public static class Upload {
        /** Maximum accepted upload size in bytes (20 MB). */
        private long maxFileSizeBytes = 20L * 1024 * 1024;
        public long getMaxFileSizeBytes() { return maxFileSizeBytes; }
        public void setMaxFileSizeBytes(long maxFileSizeBytes) { this.maxFileSizeBytes = maxFileSizeBytes; }
    }

    public static class Search {
        /** Number of ranked passages returned to the student. */
        private int maxResults = 5;
        /** Maximum candidates fetched from the full-text index before re-ranking. */
        private int maxCandidates = 50;
        public int getMaxResults() { return maxResults; }
        public void setMaxResults(int maxResults) { this.maxResults = maxResults; }
        public int getMaxCandidates() { return maxCandidates; }
        public void setMaxCandidates(int maxCandidates) { this.maxCandidates = maxCandidates; }
    }

    public static class Security {
        private final Jwt jwt = new Jwt();
        public Jwt getJwt() { return jwt; }
    }

    public static class Jwt {
        /** HMAC secret used to sign tokens. Must be at least 32 characters (256 bits). */
        private String secret;
        /** Token lifetime in minutes. */
        private long expirationMinutes = 120;
        public String getSecret() { return secret; }
        public void setSecret(String secret) { this.secret = secret; }
        public long getExpirationMinutes() { return expirationMinutes; }
        public void setExpirationMinutes(long expirationMinutes) { this.expirationMinutes = expirationMinutes; }
    }
}
