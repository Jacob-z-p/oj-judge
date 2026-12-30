package com.ojjudge.common.web;

import com.ojjudge.common.api.Result;
import com.ojjudge.common.error.BizException;
import com.ojjudge.common.error.ErrorCode;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * 将异常映射为统一的 {@link Result} 信封。
 *
 * @author jacobzp
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BizException.class)
    public ResponseEntity<Result<Void>> handleBizException(BizException ex) {
        ErrorCode errorCode = ex.getErrorCode();
        if (errorCode.getHttpStatus() >= 500) {
            log.error(
                    "Business error code={} message={}", errorCode.getCode(), ex.getMessage(), ex);
        } else {
            log.warn("Business error code={} message={}", errorCode.getCode(), ex.getMessage());
        }
        return ResponseEntity.status(errorCode.getHttpStatus())
                .body(Result.fail(errorCode, ex.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Result<Void>> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex) {
        String detail =
                ex.getBindingResult().getFieldErrors().stream()
                        .map(this::formatFieldError)
                        .collect(Collectors.joining("; "));
        if (detail.isBlank()) {
            detail = ErrorCode.BAD_REQUEST.getMessage();
        }
        String message = ErrorCode.BAD_REQUEST.getMessage() + ": " + detail;
        log.warn("Validation failed: {}", message);
        return ResponseEntity.status(ErrorCode.BAD_REQUEST.getHttpStatus())
                .body(Result.fail(ErrorCode.BAD_REQUEST, message));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Result<Void>> handleConstraintViolation(ConstraintViolationException ex) {
        String detail =
                ex.getConstraintViolations().stream()
                        .map(this::formatViolation)
                        .collect(Collectors.joining("; "));
        if (detail.isBlank()) {
            detail = ErrorCode.BAD_REQUEST.getMessage();
        }
        String message = ErrorCode.BAD_REQUEST.getMessage() + ": " + detail;
        log.warn("Constraint violation: {}", message);
        return ResponseEntity.status(ErrorCode.BAD_REQUEST.getHttpStatus())
                .body(Result.fail(ErrorCode.BAD_REQUEST, message));
    }

    /** JSON 无法解析或类型不匹配时返回 400。不回显、不记录原始请求内容。 */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Result<Void>> handleUnreadable(HttpMessageNotReadableException ex) {
        log.warn("Unreadable request body: {}", ex.getClass().getSimpleName());
        return ResponseEntity.status(ErrorCode.BAD_REQUEST.getHttpStatus())
                .body(Result.fail(ErrorCode.BAD_REQUEST));
    }

    /** 路径或查询参数类型不匹配时返回 400。不回显原始参数值。 */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Result<Void>> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        log.warn("Request parameter type mismatch: {}", ex.getClass().getSimpleName());
        return ResponseEntity.status(ErrorCode.BAD_REQUEST.getHttpStatus())
                .body(Result.fail(ErrorCode.BAD_REQUEST));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Result<Void>> handleUnknown(Exception ex) {
        log.error("Unhandled exception", ex);
        return ResponseEntity.status(ErrorCode.INTERNAL_ERROR.getHttpStatus())
                .body(Result.fail(ErrorCode.INTERNAL_ERROR));
    }

    private String formatFieldError(FieldError error) {
        String field = error.getField();
        String defaultMessage = error.getDefaultMessage();
        if (defaultMessage == null || defaultMessage.isBlank()) {
            return field;
        }
        return field + " " + defaultMessage;
    }

    private String formatViolation(ConstraintViolation<?> violation) {
        String path =
                violation.getPropertyPath() == null ? "" : violation.getPropertyPath().toString();
        String detail = violation.getMessage();
        if (path.isBlank()) {
            return detail;
        }
        return path + " " + detail;
    }
}
