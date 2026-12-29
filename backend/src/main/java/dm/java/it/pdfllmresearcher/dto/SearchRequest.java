package dm.java.it.pdfllmresearcher.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SearchRequest(
    @NotBlank @Size(max = 2000) String question,
    @NotBlank @Size(max = 64) String documentId
) {
}