package com.tomato.live.exception;

import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.request.async.AsyncRequestNotUsableException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ApiException.class)
    ResponseEntity<?> api(ApiException e, HttpServletRequest r) {
        return body(e.status(), e.code(), e.getMessage(), r);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<?> invalid(MethodArgumentNotValidException e, HttpServletRequest r) {
        String msg = e.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + " " + f.getDefaultMessage()).findFirst().orElse("Invalid input");
        return body(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", msg, r);
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    ResponseEntity<?> unreadable(Exception e, HttpServletRequest r) {
        return body(HttpStatus.BAD_REQUEST, "BAD_REQUEST", "Malformed request", r);
    }

    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<?> denied(AccessDeniedException e, HttpServletRequest r) {
        return body(HttpStatus.FORBIDDEN, "FORBIDDEN", "Access denied", r);
    }

    @ExceptionHandler(AsyncRequestNotUsableException.class)
    void clientGone() { }

    @ExceptionHandler(Exception.class)
    ResponseEntity<?> other(Exception e, HttpServletRequest r) {
        if (e instanceof ErrorResponse er) {
            return body(er.getStatusCode(), "REQUEST_ERROR", "Request could not be processed", r);
        }
        log.error("Unhandled error", e);
        return body(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "Something went wrong", r);
    }

    private ResponseEntity<?> body(HttpStatusCode s, String code, String msg, HttpServletRequest r) {
        return ResponseEntity.status(s).contentType(MediaType.APPLICATION_JSON).body(Map.of("error",
                Map.of("code", code, "message", msg, "path", r.getRequestURI(), "timestamp", Instant.now().toString())));
    }
}