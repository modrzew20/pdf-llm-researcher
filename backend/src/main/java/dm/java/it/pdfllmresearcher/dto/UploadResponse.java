package dm.java.it.pdfllmresearcher.dto;

public record UploadResponse(String filename, String owner, String documentId, int chunksIndexed) {
}