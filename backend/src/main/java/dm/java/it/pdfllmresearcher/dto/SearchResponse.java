package dm.java.it.pdfllmresearcher.dto;

import java.util.List;

public record SearchResponse(String mode, String answer, List<String> sources) {
}