package com.campus.courseqa.storage;

import com.campus.courseqa.common.exception.NotFoundException;
import com.campus.courseqa.config.AppProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DocumentStorageTest {

    @TempDir
    Path tempDir;

    private DocumentStorage storage;

    @BeforeEach
    void setUp() {
        AppProperties properties = new AppProperties();
        properties.getStorage().setUploadDir(tempDir.resolve("uploads").toString());
        storage = new DocumentStorage(properties);
    }

    @Test
    void storesContentUnderAGeneratedUuidName() throws Exception {
        String stored = storage.store(new ByteArrayInputStream("hello".getBytes(StandardCharsets.UTF_8)), "txt");

        assertTrue(stored.matches("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.txt$"));
        assertTrue(storage.exists(stored));
        Path file = storage.resolveSafely(stored);
        assertEquals("hello", Files.readString(file));
        assertTrue(file.startsWith(storage.getRootDir()));
    }

    @Test
    void rejectsPathTraversalAndUnexpectedNames() {
        assertThrows(StorageException.class, () -> storage.resolveSafely("../outside.txt"));
        assertThrows(StorageException.class, () -> storage.resolveSafely("../../etc/passwd"));
        assertThrows(StorageException.class, () -> storage.resolveSafely("notes.txt"));
        assertThrows(StorageException.class, () -> storage.resolveSafely("/tmp/notes.txt"));
        assertThrows(StorageException.class, () -> storage.resolveSafely("550e8400-e29b-41d4-a716-446655440000.exe"));
        assertThrows(StorageException.class, () -> storage.resolveSafely(null));
        assertThrows(StorageException.class, () -> storage.resolveSafely(""));
    }

    @Test
    void deleteQuietlyNeverTouchesFilesOutsideTheUploadDirectory() throws Exception {
        Path outside = tempDir.resolve("outside.txt");
        Files.writeString(outside, "keep me");

        storage.deleteQuietly("../outside.txt");

        assertTrue(Files.exists(outside), "path traversal deletion must be blocked");
    }

    @Test
    void loadsStoredFileAndReportsMissingFilesAsNotFound() {
        String stored = storage.store(new ByteArrayInputStream("x".getBytes(StandardCharsets.UTF_8)), "md");

        assertTrue(storage.loadAsResource(stored).exists());
        String missing = "550e8400-e29b-41d4-a716-446655440000.md";
        assertFalse(storage.exists(missing));
        assertThrows(NotFoundException.class, () -> storage.loadAsResource(missing));
    }

    @Test
    void deleteQuietlyRemovesStoredFilesAndIgnoresAbsentOnes() {
        String stored = storage.store(new ByteArrayInputStream("x".getBytes(StandardCharsets.UTF_8)), "pdf");

        storage.deleteQuietly(stored);
        assertFalse(storage.exists(stored));
        storage.deleteQuietly(stored); // second call must not throw
    }
}
