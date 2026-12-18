package com.campus.courseqa.document;

import com.campus.courseqa.common.exception.BadRequestException;
import com.campus.courseqa.common.exception.PayloadTooLargeException;
import com.campus.courseqa.config.AppProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FileValidatorTest {

    private static final Path VALID_SAMPLES = Path.of("../samples/valid");

    private AppProperties properties;
    private FileValidator validator;

    @BeforeEach
    void setUp() {
        properties = new AppProperties();
        properties.getUpload().setMaxFileSizeBytes(1024 * 1024);
        validator = new FileValidator(properties);
    }

    private static MockMultipartFile file(String filename, byte[] content) {
        return new MockMultipartFile("file", filename, "application/octet-stream", content);
    }

    @Test
    void acceptsAllFourSupportedFormats() throws IOException {
        assertEquals("pdf", validator.validate(file("notes.pdf", "%PDF-1.7\nbody".getBytes(StandardCharsets.UTF_8))));
        assertEquals("docx", validator.validate(file("notes.docx",
                Files.readAllBytes(VALID_SAMPLES.resolve("SE302_Software_Testing_and_Agile.docx")))));
        assertEquals("txt", validator.validate(file("notes.txt", "plain text".getBytes(StandardCharsets.UTF_8))));
        assertEquals("md", validator.validate(file("notes.md", "# Heading".getBytes(StandardCharsets.UTF_8))));
    }

    @Test
    void normalisesExtensionToLowerCase() {
        assertEquals("txt", validator.validate(file("NOTES.TXT", "text".getBytes(StandardCharsets.UTF_8))));
    }

    @Test
    void rejectsEmptyFiles() {
        BadRequestException ex = assertThrows(BadRequestException.class, () -> validator.validate(file("empty.txt", new byte[0])));
        assertEquals("EMPTY_FILE", ex.getCode());
    }

    @Test
    void rejectsUnsupportedExtensions() {
        BadRequestException ex = assertThrows(BadRequestException.class,
                () -> validator.validate(file("document.rtf", "{\\rtf1}".getBytes(StandardCharsets.UTF_8))));
        assertEquals("INVALID_FILE_TYPE", ex.getCode());

        BadRequestException noExtension = assertThrows(BadRequestException.class,
                () -> validator.validate(file("README", "text".getBytes(StandardCharsets.UTF_8))));
        assertEquals("INVALID_FILE_TYPE", noExtension.getCode());
    }

    @Test
    void rejectsContentThatDoesNotMatchTheClaimedFormat() throws IOException {
        BadRequestException pdf = assertThrows(BadRequestException.class,
                () -> validator.validate(file("fake.pdf", "not a pdf".getBytes(StandardCharsets.UTF_8))));
        assertEquals("INVALID_FILE_CONTENT", pdf.getCode());

        BadRequestException docx = assertThrows(BadRequestException.class,
                () -> validator.validate(file("fake.docx", "not a word document".getBytes(StandardCharsets.UTF_8))));
        assertEquals("INVALID_FILE_CONTENT", docx.getCode());

        // A real ZIP archive that is not a Word document must also be rejected.
        ByteArrayOutputStream zipBytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(zipBytes)) {
            zip.putNextEntry(new ZipEntry("readme.txt"));
            zip.write("hello".getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
        }
        BadRequestException zip = assertThrows(BadRequestException.class,
                () -> validator.validate(file("archive.docx", zipBytes.toByteArray())));
        assertEquals("INVALID_FILE_CONTENT", zip.getCode());
    }

    @Test
    void rejectsBinaryAndNonUtf8TextFiles() {
        byte[] binary = new byte[]{'P', 'K', 0, 0, 1, 2, 3};
        BadRequestException binaryEx = assertThrows(BadRequestException.class, () -> validator.validate(file("binary.txt", binary)));
        assertEquals("INVALID_FILE_CONTENT", binaryEx.getCode());

        byte[] invalidUtf8 = new byte[]{(byte) 0xC3, (byte) 0x28, (byte) 0xA0};
        BadRequestException utf8Ex = assertThrows(BadRequestException.class, () -> validator.validate(file("text.md", invalidUtf8)));
        assertEquals("INVALID_FILE_CONTENT", utf8Ex.getCode());
    }

    @Test
    void rejectsFilesAboveTheConfiguredSizeLimit() {
        properties.getUpload().setMaxFileSizeBytes(100);
        byte[] content = new byte[200];
        content[0] = 'a';

        assertThrows(PayloadTooLargeException.class, () -> validator.validate(file("big.txt", content)));
    }

    @Test
    void extractsExtensionsFromVariousNames() {
        assertEquals("pdf", FileValidator.extensionOf("a.b.PDF"));
        assertEquals("txt", FileValidator.extensionOf("dir/sub/file.txt"));
        assertEquals("docx", FileValidator.extensionOf("C:\\docs\\file.docx"));
        assertEquals("", FileValidator.extensionOf("noextension"));
        assertEquals("", FileValidator.extensionOf("trailing."));
        assertEquals("", FileValidator.extensionOf(null));
    }

    @Test
    void errorMessagesAreUserFriendly() {
        BadRequestException ex = assertThrows(BadRequestException.class,
                () -> validator.validate(file("fake.pdf", "nope".getBytes(StandardCharsets.UTF_8))));
        assertTrue(ex.getMessage().contains(".pdf"));
        assertTrue(ex.getMessage().contains("PDF"));
    }
}
