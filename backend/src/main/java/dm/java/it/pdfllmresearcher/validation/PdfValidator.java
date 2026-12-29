package dm.java.it.pdfllmresearcher.validation;

import dm.java.it.pdfllmresearcher.config.UploadProperties;
import dm.java.it.pdfllmresearcher.exception.PdfValidationException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.springframework.ai.document.Document;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

@RequiredArgsConstructor
@Slf4j
@Component
public class PdfValidator {

    private static final byte[] PDF_MAGIC = "%PDF-".getBytes(StandardCharsets.US_ASCII);
    private static final Pattern UNSAFE_FILENAME_CHARACTERS = Pattern.compile("[^a-zA-Z0-9._-]");

    private final UploadProperties uploadProperties;

    public ValidatedPdf validate(MultipartFile file) {
        log.info("Validating uploaded PDF");
        validateFile(file);
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException exception) {
            throw new PdfValidationException("Unable to read the uploaded PDF file.", exception);
        }
        validatePageCount(bytes);
        return new ValidatedPdf(sanitizeFilename(file.getOriginalFilename()), bytes);
    }

    public void validateExtractedText(List<Document> pages) {
        log.info("Validating extracted PDF text");
        if (pages == null || pages.isEmpty()) {
            throw new PdfValidationException("The PDF does not contain any readable text.");
        }
        long extractedChars = pages.stream()
            .map(Document::getText)
            .filter(Objects::nonNull)
            .mapToLong(String::length)
            .sum();
        if (extractedChars == 0) {
            throw new PdfValidationException("The PDF does not contain any readable text.");
        }
        if (extractedChars > uploadProperties.getMaxTextChars()) {
            throw new PdfValidationException("The extracted PDF text exceeds the allowed limit.");
        }
    }

    private void validateFile(MultipartFile file) {
        log.debug("Validating PDF file metadata and signature");
        if (file == null || file.isEmpty()) {
            throw new PdfValidationException("The uploaded PDF file is empty.");
        }
        if (file.getSize() > uploadProperties.getMaxBytes()) {
            throw new PdfValidationException("The uploaded file exceeds the allowed size.");
        }
        String name = file.getOriginalFilename();
        if (name == null || !name.toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            throw new PdfValidationException("Only .pdf files are allowed.");
        }
        if (!"application/pdf".equalsIgnoreCase(file.getContentType())) {
            throw new PdfValidationException("The file Content-Type must be application/pdf.");
        }
        try (var input = file.getInputStream()) {
            byte[] header = input.readNBytes(PDF_MAGIC.length);
            if (!Arrays.equals(header, PDF_MAGIC)) {
                throw new PdfValidationException("The uploaded file is not a valid PDF.");
            }
        } catch (IOException exception) {
            throw new PdfValidationException("Unable to read the uploaded PDF file.", exception);
        }
    }

    private void validatePageCount(byte[] bytes) {
        log.debug("Validating PDF page count");
        int pageCount;
        try (PDDocument document = Loader.loadPDF(bytes)) {
            pageCount = document.getNumberOfPages();
        } catch (IOException | RuntimeException exception) {
            throw new PdfValidationException("The uploaded file is not a valid PDF.", exception);
        }
        if (pageCount > uploadProperties.getMaxPages()) {
            throw new PdfValidationException("The PDF exceeds the maximum allowed page count.");
        }
    }

    private String sanitizeFilename(String rawName) {
        log.debug("Sanitizing uploaded PDF filename");
        if (rawName == null) {
            return "document.pdf";
        }
        String cleaned = rawName.replaceAll("[\\\\/]", "_");
        cleaned = UNSAFE_FILENAME_CHARACTERS.matcher(cleaned).replaceAll("_");
        return cleaned.isBlank() ? "document.pdf" : cleaned;
    }

    public record ValidatedPdf(String filename, byte[] bytes) {
    }
}