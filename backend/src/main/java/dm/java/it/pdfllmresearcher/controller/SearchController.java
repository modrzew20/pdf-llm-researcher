package dm.java.it.pdfllmresearcher.controller;

import dm.java.it.pdfllmresearcher.config.LocalTenant;
import dm.java.it.pdfllmresearcher.dto.SearchRequest;
import dm.java.it.pdfllmresearcher.dto.SearchResponse;
import dm.java.it.pdfllmresearcher.service.NoRagSearchService;
import dm.java.it.pdfllmresearcher.service.PdfIngestionService;
import dm.java.it.pdfllmresearcher.service.RagSearchService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.io.IOException;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RequiredArgsConstructor
@Slf4j
@RestController
@Validated
@RequestMapping("/api/search")
public class SearchController {

    private final NoRagSearchService noRagSearchService;
    private final RagSearchService ragSearchService;
    private final PdfIngestionService ingestionService;

    @PostMapping(value = "/no-rag", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public SearchResponse noRag(
        @RequestParam("file") MultipartFile file,
        @RequestParam("question") @NotBlank @Size(max = 2000) String question
    ) throws IOException {
        log.info("Handling NO_RAG search request");
        var pdf = ingestionService.extractPdf(file);
        return noRagSearchService.search(question, pdf.text(), pdf.filename());
    }

    @PostMapping("/rag")
    public SearchResponse rag(@Valid @RequestBody SearchRequest request) {
        log.info("Handling RAG search request");
        return ragSearchService.search(request.question(), LocalTenant.OWNER, request.documentId());
    }
}