package com.campus.courseqa.document;

import com.campus.courseqa.common.exception.BadRequestException;
import com.campus.courseqa.common.exception.DocumentProcessingException;
import com.campus.courseqa.common.exception.PayloadTooLargeException;
import com.campus.courseqa.config.AppProperties;
import com.campus.courseqa.extraction.TextNormalizer;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Validates an uploaded file BEFORE it is stored:
 * 1. not empty and within the size limit,
 * 2. extension is one of pdf / docx / txt / md,
 * 3. the actual bytes match the claimed format (magic number check), so a renamed
 *    executable or image cannot enter the processing pipeline.
 */
@Component
public class FileValidator {

    public static final Set<String> ALLOWED_EXTENSIONS = Set.of("pdf", "docx", "txt", "md");

    private final AppProperties properties;

    public FileValidator(AppProperties properties) {
        this.properties = properties;
    }

    /**
     * @return the normalised (lower-case) file extension of the validated file
     * @throws BadRequestException    for empty, unsupported or mismatching files
     * @throws PayloadTooLargeException when the file exceeds the configured limit
     */
    public String validate(MultipartFile file) {
        if (file == null || file.isEmpty() || file.getSize() <= 0) {
            throw new BadRequestException("EMPTY_FILE", "The uploaded file is empty");
        }
        long maxBytes = properties.getUpload().getMaxFileSizeBytes();
        if (file.getSize() > maxBytes) {
            throw new PayloadTooLargeException("The uploaded file exceeds the "
                    + (maxBytes / (1024 * 1024)) + " MB size limit");
        }

        String extension = extensionOf(file.getOriginalFilename());
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new BadRequestException("INVALID_FILE_TYPE",
                    "Unsupported file type. Allowed formats are: PDF (.pdf), Word (.docx), plain text (.txt) and Markdown (.md)");
        }

        try {
            switch (extension) {
                case "pdf" -> validatePdf(file);
                case "docx" -> validateDocx(file);
                default -> validatePlainText(file);
            }
        } catch (IOException ex) {
            throw new BadRequestException("INVALID_FILE_CONTENT", "The uploaded file could not be read");
        }
        return extension;
    }

    private void validatePdf(MultipartFile file) throws IOException {
        byte[] header = readHeader(file, 5);
        if (header.length < 5 || header[0] != '%' || header[1] != 'P' || header[2] != 'D' || header[3] != 'F' || header[4] != '-') {
            throw new BadRequestException("INVALID_FILE_CONTENT",
                    "The file extension is .pdf but the content is not a valid PDF document");
        }
    }

    private void validateDocx(MultipartFile file) throws IOException {
        byte[] header = readHeader(file, 4);
        if (header.length < 4 || header[0] != 'P' || header[1] != 'K') {
            throw new BadRequestException("INVALID_FILE_CONTENT",
                    "The file extension is .docx but the content is not a valid Word (.docx) document");
        }
        // A real .docx is a ZIP archive containing [Content_Types].xml and word/document.xml.
        boolean hasContentTypes = false;
        boolean hasWordDocument = false;
        try (ZipInputStream zip = new ZipInputStream(file.getInputStream())) {
            ZipEntry entry;
            int inspected = 0;
            while ((entry = zip.getNextEntry()) != null && inspected < 500) {
                inspected++;
                if ("[Content_Types].xml".equals(entry.getName())) {
                    hasContentTypes = true;
                } else if ("word/document.xml".equals(entry.getName())) {
                    hasWordDocument = true;
                }
                if (hasContentTypes && hasWordDocument) {
                    break;
                }
            }
        } catch (IOException ex) {
            throw new BadRequestException("INVALID_FILE_CONTENT",
                    "The file extension is .docx but the content is not a valid Word (.docx) document");
        }
        if (!hasContentTypes || !hasWordDocument) {
            throw new BadRequestException("INVALID_FILE_CONTENT",
                    "The file extension is .docx but the content is not a valid Word (.docx) document");
        }
    }

    private void validatePlainText(MultipartFile file) throws IOException {
        byte[] bytes = file.getBytes();
        int sampleLength = Math.min(bytes.length, 8192);
        for (int i = 0; i < sampleLength; i++) {
            if (bytes[i] == 0) {
                throw new BadRequestException("INVALID_FILE_CONTENT",
                        "The file appears to contain binary data, not plain text");
            }
        }
        try {
            TextNormalizer.decodeUtf8Strict(bytes);
        } catch (DocumentProcessingException ex) {
            throw new BadRequestException("INVALID_FILE_CONTENT",
                    "The file is not valid UTF-8 text and cannot be read as plain text");
        }
    }

    private static byte[] readHeader(MultipartFile file, int length) throws IOException {
        try (InputStream in = file.getInputStream()) {
            return in.readNBytes(length);
        }
    }

    public static String extensionOf(String filename) {
        if (filename == null) {
            return "";
        }
        String name = filename.trim();
        int lastSlash = Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\'));
        if (lastSlash >= 0) {
            name = name.substring(lastSlash + 1);
        }
        int dot = name.lastIndexOf('.');
        if (dot < 0 || dot == name.length() - 1) {
            return "";
        }
        return name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }
}
