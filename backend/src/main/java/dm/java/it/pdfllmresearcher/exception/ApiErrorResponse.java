package dm.java.it.pdfllmresearcher.exception;

import java.time.Instant;

public record ApiErrorResponse(
    Instant time,
    String message,
    ApiErrorCode errorCode,
    String path
) {
}