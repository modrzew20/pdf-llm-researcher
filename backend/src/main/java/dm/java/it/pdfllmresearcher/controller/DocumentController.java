package dm.java.it.pdfllmresearcher.controller;

import dm.java.it.pdfllmresearcher.config.LocalTenant;
import dm.java.it.pdfllmresearcher.dto.UploadResponse;
import dm.java.it.pdfllmresearcher.service.PdfIngestionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RequiredArgsConstructor
@Slf4j
@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    private final PdfIngestionService ingestionService;

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public UploadResponse upload(@RequestParam("file") MultipartFile file) throws IOException {
        log.info("Handling document upload");
        return ingestionService.ingestPdf(file, LocalTenant.OWNER);
    }
}