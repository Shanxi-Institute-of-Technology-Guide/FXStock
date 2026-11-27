package com.fxstock.fxstock.api;

import com.fxstock.fxstock.exception.ConflictException;
import com.fxstock.fxstock.exception.NotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Turns every error into a {@link Result} body with a matching HTTP status, so
 * controllers don't need try/catch and clients always get the same JSON shape.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Object> handleBadInput(IllegalArgumentException exception) {
        return failure(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<Object> handleNotFound(NotFoundException exception) {
        return failure(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<Object> handleConflict(ConflictException exception) {
        return failure(HttpStatus.CONFLICT, exception.getMessage());
    }

    /** A database rule caught something the checks missed, e.g. two sign-ups racing for one username. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Object> handleDataIntegrity(DataIntegrityViolationException exception) {
        log.warn("Database constraint violated", exception);
        return failure(HttpStatus.CONFLICT, "The request conflicts with existing data");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleUnexpected(Exception exception) {
        log.error("Unexpected error", exception);
        return failure(HttpStatus.INTERNAL_SERVER_ERROR, "Something went wrong on the server");
    }

    /** @Valid failures: report the first problem with each field. */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException exception, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        Map<String, String> messages = new LinkedHashMap<>();
        exception.getBindingResult().getFieldErrors()
                .forEach(error -> messages.putIfAbsent(error.getField(), error.getDefaultMessage()));
        String message = messages.isEmpty() ? "Invalid request" : String.join("; ", messages.values());
        return failure(HttpStatus.BAD_REQUEST, message);
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException exception, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        return failure(HttpStatus.BAD_REQUEST, "Request body is missing or is not valid JSON");
    }

    /** Every other Spring MVC error (missing parameter, wrong type, unknown URL, ...). */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception exception, Object body, HttpHeaders headers,
            HttpStatusCode statusCode, WebRequest request) {
        String message = null;
        if (body instanceof ProblemDetail problem) {
            message = problem.getDetail();
        } else if (exception instanceof ErrorResponse errorResponse) {
            message = errorResponse.getBody().getDetail();
        }
        return new ResponseEntity<>(
                Result.failure(message != null ? message : "Request failed"), headers, statusCode);
    }

    private static ResponseEntity<Object> failure(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(Result.failure(message));
    }
}
