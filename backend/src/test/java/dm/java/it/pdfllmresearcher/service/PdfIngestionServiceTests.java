package dm.java.it.pdfllmresearcher.service;

import dm.java.it.pdfllmresearcher.config.UploadProperties;
import dm.java.it.pdfllmresearcher.exception.PdfValidationException;
import dm.java.it.pdfllmresearcher.utils.PdfParser;
import dm.java.it.pdfllmresearcher.validation.PdfValidator;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.ArgumentMatchers.argThat;

class PdfIngestionServiceTests {

    private final VectorStore vectorStore = mock(VectorStore.class);

    @Test
    void rejectsNonPdfMagicBytes() {
        var service = service(1024, 10, 1000);
        var file = new MockMultipartFile("file", "report.pdf", "application/pdf", "not a pdf".getBytes());

        assertThrows(PdfValidationException.class, () -> service.ingestPdf(file, "tenant-a"));
        verifyNoInteractions(vectorStore);
    }

    @Test
    void rejectsIncorrectContentType() {
        var service = service(1024, 10, 1000);
        var file = new MockMultipartFile("file", "report.pdf", "text/plain", "%PDF-".getBytes());

        assertThrows(PdfValidationException.class, () -> service.ingestPdf(file, "tenant-a"));
        verifyNoInteractions(vectorStore);
    }

    @Test
    void rejectsFilesAboveConfiguredSize() {
        var service = service(5, 10, 1000);
        var file = new MockMultipartFile("file", "report.pdf", "application/pdf", "%PDF-123".getBytes());

        assertThrows(PdfValidationException.class, () -> service.ingestPdf(file, "tenant-a"));
        verifyNoInteractions(vectorStore);
    }

    @Test
    void rejectsPdfAboveConfiguredPageCount() throws IOException {
        var service = service(1024 * 1024, 1, 1000);
        var file = pdfFile(2);

        assertThrows(PdfValidationException.class, () -> service.ingestPdf(file, "tenant-a"));
        verifyNoInteractions(vectorStore);
    }

    @Test
    void indexesPagesWithAuthenticatedOwnerMetadata() throws IOException {
        var service = service(1024 * 1024, 10, 1000);
        var file = pdfFile(1);

        var result = service.ingestPdf(file, "tenant-a");

        assertEquals(".._report.pdf", result.filename());
        assertEquals("tenant-a", result.owner());
        assertEquals(1, result.chunksIndexed());
        assertEquals(36, result.documentId().length());
        verify(vectorStore).add(argThat((List<Document> documents) ->
            documents.size() == 1
                && "tenant-a".equals(documents.get(0).getMetadata().get("owner"))
                && ".._report.pdf".equals(documents.get(0).getMetadata().get("source"))
                && result.documentId().equals(documents.get(0).getMetadata().get("documentId"))
        ));
    }

    @Test
    void extractsPdfTextForDirectSearchWithoutIndexing() throws IOException {
        var service = service(1024 * 1024, 10, 1000);
        var file = pdfFile(1);

        var extractedPdf = service.extractPdf(file);

        assertEquals(".._report.pdf", extractedPdf.filename());
        assertTrue(extractedPdf.text().replaceAll("\\s+", " ")
            .contains("Tenant document content for indexing."));
        verifyNoInteractions(vectorStore);
    }

    private PdfIngestionService service(long maxBytes, int maxPages, int maxTextChars) {
        var properties = new UploadProperties();
        properties.setMaxBytes(maxBytes);
        properties.setMaxPages(maxPages);
        properties.setMaxTextChars(maxTextChars);
        var pdfValidator = new PdfValidator(properties);
        return new PdfIngestionService(vectorStore, new PdfParser(pdfValidator));
    }

    private MockMultipartFile pdfFile(int pages) throws IOException {
        try (var document = new PDDocument(); var output = new ByteArrayOutputStream()) {
            for (int pageNumber = 0; pageNumber < pages; pageNumber++) {
                var page = new PDPage();
                document.addPage(page);
                try (var content = new PDPageContentStream(document, page)) {
                    content.beginText();
                    content.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                    content.newLineAtOffset(50, 700);
                    content.showText("Tenant document content for indexing. ".repeat(20));
                    content.endText();
                }
            }
            document.save(output);
            return new MockMultipartFile("file", "../report.pdf", "application/pdf", output.toByteArray());
        }
    }
}