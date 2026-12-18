package com.campus.courseqa.storage;

import com.campus.courseqa.common.exception.NotFoundException;
import com.campus.courseqa.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Local file storage for uploaded documents.
 *
 * <p>Security notes:
 * <ul>
 *   <li>The client's filename is never used as a disk path. Every stored file gets a random
 *       UUID name ("550e8400-e29b-41d4-a716-446655440000.pdf").</li>
 *   <li>Before any file operation the generated name is checked against a strict pattern and
 *       the resolved path must stay inside the upload directory — defence against path
 *       traversal attacks such as "../../etc/passwd".</li>
 *   <li>Only the database stores the mapping from document record to stored filename.</li>
 * </ul>
 */
@Component
public class DocumentStorage {

    private static final Logger log = LoggerFactory.getLogger(DocumentStorage.class);

    /** UUID (8-4-4-4-12 hex) followed by one of the allowed lowercase extensions. */
    private static final Pattern SAFE_STORED_NAME =
            Pattern.compile("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.(pdf|docx|txt|md)$");

    private final Path rootDir;

    public DocumentStorage(AppProperties properties) {
        this.rootDir = Paths.get(properties.getStorage().getUploadDir()).toAbsolutePath().normalize();
        try {
            Files.createDirectories(rootDir);
        } catch (IOException ex) {
            throw new UncheckedIOException("Unable to create upload directory: " + rootDir, ex);
        }
        log.info("Document storage directory: {}", rootDir);
    }

    /** Saves the stream under a new UUID name and returns that generated name. */
    public String store(InputStream inputStream, String extension) {
        String storedFilename = UUID.randomUUID() + "." + extension;
        Path target = resolveSafely(storedFilename);
        try (InputStream in = inputStream) {
            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            throw new StorageException("Failed to save the uploaded file", ex);
        }
        return storedFilename;
    }

    /** Turns a stored filename into an absolute path, rejecting anything unsafe. */
    public Path resolveSafely(String storedFilename) {
        if (storedFilename == null || !SAFE_STORED_NAME.matcher(storedFilename).matches()) {
            throw new StorageException("Invalid stored filename");
        }
        Path resolved = rootDir.resolve(storedFilename).normalize();
        if (!resolved.startsWith(rootDir)) {
            throw new StorageException("Path escapes the upload directory");
        }
        return resolved;
    }

    public boolean exists(String storedFilename) {
        return Files.isRegularFile(resolveSafely(storedFilename));
    }

    public Resource loadAsResource(String storedFilename) {
        Path path = resolveSafely(storedFilename);
        if (!Files.isRegularFile(path)) {
            throw new NotFoundException("The stored file is no longer available on the server");
        }
        return new FileSystemResource(path);
    }

    /** Best-effort deletion (used after the database record has been removed). */
    public void deleteQuietly(String storedFilename) {
        try {
            boolean deleted = Files.deleteIfExists(resolveSafely(storedFilename));
            if (!deleted) {
                log.debug("Stored file already absent: {}", storedFilename);
            }
        } catch (Exception ex) {
            log.warn("Could not delete stored file {}: {}", storedFilename, ex.getMessage());
        }
    }

    public Path getRootDir() {
        return rootDir;
    }
}
