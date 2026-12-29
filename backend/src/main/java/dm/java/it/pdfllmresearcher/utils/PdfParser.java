package dm.java.it.pdfllmresearcher.utils;

import dm.java.it.pdfllmresearcher.exception.PdfValidationException;
import dm.java.it.pdfllmresearcher.validation.PdfValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.reader.pdf.config.PdfDocumentReaderConfig;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

@RequiredArgsConstructor
@Slf4j
@Component
public class PdfParser {

    private final PdfValidator pdfValidator;

    public ParsedPdf parse(MultipartFile file) throws IOException {
        log.info("Parsing uploaded PDF");
        var validatedPdf = pdfValidator.validate(file);
        String filename = validatedPdf.filename();
        var resource = new ByteArrayResource(validatedPdf.bytes()) {
            @Override
            public String getFilename() {
                log.debug("Reading validated PDF filename metadata");
                return filename;
            }
        };
        var readerConfig = PdfDocumentReaderConfig.builder()
            .withPagesPerDocument(1)
            .build();

        List<Document> pages;
        try {
            pages = new PagePdfDocumentReader(resource, readerConfig).read();
        } catch (RuntimeException exception) {
            throw new PdfValidationException("Unable to read the uploaded PDF document.", exception);
        }

        pdfValidator.validateExtractedText(pages);
        String text = pages.stream()
            .map(Document::getText)
            .collect(Collectors.joining("\n\n"));
        log.info("Completed PDF parsing: pageCount={}", pages.size());
        return new ParsedPdf(filename, pages, text);
    }

    public record ParsedPdf(String filename, List<Document> pages, String text) {
    }
}