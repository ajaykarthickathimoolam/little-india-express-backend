package com.littleindiaexpress.shared.infrastructure.web;

import com.littleindiaexpress.shared.kernel.exception.BusinessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiError> handleBusiness(BusinessException exception) {
        HttpStatus status = switch (exception.code()) {
            case "NOT_FOUND" -> HttpStatus.NOT_FOUND;
            case "UNAUTHORIZED" -> HttpStatus.UNAUTHORIZED;
            case "ADDRESS_NOT_OWNED", "FORBIDDEN" -> HttpStatus.FORBIDDEN;
            case "INSUFFICIENT_STOCK", "STOCK_ITEM_EXISTS", "EMAIL_ALREADY_REGISTERED", "SKU_EXISTS", "SLUG_EXISTS",
                 "INVALID_ORDER_STATE", "INVALID_FULFILMENT_STATE", "INVALID_DELIVERY_STATE",
                 "INVALID_PAYMENT_STATE" -> HttpStatus.CONFLICT;
            case "COD_NOT_ALLOWED", "TOO_MANY_VARIANTS", "INVALID_STATUS_FILTER", "INVALID_ROLE",
                 "INVALID_DRIVER", "LAST_ADMIN" -> HttpStatus.BAD_REQUEST;
            default -> HttpStatus.UNPROCESSABLE_ENTITY;
        };
        return ResponseEntity.status(status).body(new ApiError(exception.code(), exception.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException exception) {
        String message = exception.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(error -> error.getField() + " " + error.getDefaultMessage())
                .orElse("Request is invalid");
        return ResponseEntity.badRequest().body(new ApiError("VALIDATION", message));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> handleTypeMismatch(MethodArgumentTypeMismatchException exception) {
        return ResponseEntity.badRequest().body(new ApiError("VALIDATION", exception.getName() + " is not valid"));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiError> handleUploadSize(MaxUploadSizeExceededException exception) {
        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                .body(new ApiError("UPLOAD_TOO_LARGE", "That file is too large. Upload a file of 5 MB or smaller."));
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<ApiError> handleOptimisticLock(OptimisticLockingFailureException exception) {
        String detail = exception.getMessage() == null || exception.getMessage().isBlank()
                ? "Another change happened at the same time. Try again."
                : exception.getMessage();
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ApiError("CONFLICT", detail));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> handleDataIntegrity(DataIntegrityViolationException exception) {
        String root = exception.getMostSpecificCause() == null
                ? exception.getMessage()
                : exception.getMostSpecificCause().getMessage();
        String detail = root == null || root.isBlank()
                ? "That change conflicts with existing data."
                : root;
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ApiError("CONFLICT", detail));
    }
}
