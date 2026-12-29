package dm.java.it.pdfllmresearcher.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.time.Instant;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiErrorResponse> handleBadRequest(
        IllegalArgumentException exception,
        HttpServletRequest request
    ) {
        log.warn("Handling bad request");
        return createResponse(HttpStatus.BAD_REQUEST, ApiErrorCode.BAD_REQUEST, exception.getMessage(), request);
    }

    @ExceptionHandler(PdfValidationException.class)
    public ResponseEntity<ApiErrorResponse> handlePdfValidation(
        PdfValidationException exception,
        HttpServletRequest request
    ) {
        log.warn("Handling PDF validation failure");
        return createResponse(HttpStatus.BAD_REQUEST, ApiErrorCode.PDF_VALIDATION_ERROR, exception.getMessage(), request);
    }

    @ExceptionHandler({
        MethodArgumentNotValidException.class,
        HttpMessageNotReadableException.class,
        ConstraintViolationException.class
    })
    public ResponseEntity<ApiErrorResponse> handleInvalidRequest(Exception exception, HttpServletRequest request) {
        log.warn("Handling invalid request");
        return createResponse(HttpStatus.BAD_REQUEST, ApiErrorCode.INVALID_REQUEST, exception.getMessage(), request);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiErrorResponse> handleUploadTooLarge(
        MaxUploadSizeExceededException exception,
        HttpServletRequest request
    ) {
        log.warn("Handling oversized upload request");
        return createResponse(
            HttpStatus.CONTENT_TOO_LARGE,
            ApiErrorCode.FILE_TOO_LARGE,
            exception.getMessage(),
            request
        );
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleGeneric(Exception exception, HttpServletRequest request) {
        log.error("Handling unexpected request failure: type={}", exception.getClass().getSimpleName());
        return createResponse(
            HttpStatus.INTERNAL_SERVER_ERROR,
            ApiErrorCode.INTERNAL_SERVER_ERROR,
            exception.getMessage(),
            request
        );
    }

    private ResponseEntity<ApiErrorResponse> createResponse(
        HttpStatus status,
        ApiErrorCode errorCode,
        String message,
        HttpServletRequest request
    ) {
        log.debug("Creating API error response");
        var response = new ApiErrorResponse(Instant.now(), message, errorCode, request.getRequestURI());
        return ResponseEntity.status(status).body(response);
    }
}