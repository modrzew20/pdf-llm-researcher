package dm.java.it.pdfllmresearcher.service;

import dm.java.it.pdfllmresearcher.dto.UploadResponse;
import dm.java.it.pdfllmresearcher.exception.PdfValidationException;
import dm.java.it.pdfllmresearcher.utils.PdfParser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RequiredArgsConstructor
@Slf4j
@Service
public class PdfIngestionService {

    private final VectorStore vectorStore;
    private final PdfParser pdfParser;
    private final TokenTextSplitter textSplitter = TokenTextSplitter.builder().build();

    public UploadResponse ingestPdf(MultipartFile file, String owner) throws IOException {
        log.info("Starting PDF ingestion and indexing");
        PdfParser.ParsedPdf pdf = pdfParser.parse(file);
        String documentId = UUID.randomUUID().toString();

        List<Document> enrichedPages = pdf.pages().stream().map(page -> {
            Map<String, Object> metadata = new HashMap<>(page.getMetadata());
            metadata.put("owner", owner);
            metadata.put("source", pdf.filename());
            metadata.put("documentId", documentId);
            return new Document(page.getText(), metadata);
        }).toList();

        List<Document> chunks = textSplitter.apply(enrichedPages);
        if (chunks.isEmpty()) {
            throw new PdfValidationException("Unable to split the PDF text for indexing.");
        }
        vectorStore.add(chunks);
        log.info("Indexed PDF chunks: count={}", chunks.size());
        return new UploadResponse(pdf.filename(), owner, documentId, chunks.size());
    }

    public ExtractedPdf extractPdf(MultipartFile file) throws IOException {
        log.info("Extracting PDF for NO_RAG processing");
        PdfParser.ParsedPdf pdf = pdfParser.parse(file);
        log.info("Completed PDF extraction for NO_RAG processing");
        return new ExtractedPdf(pdf.filename(), pdf.text());
    }

    public record ExtractedPdf(String filename, String text) {
    }
}