package com.example.informationsystemslab1.exception.handler;

import com.example.informationsystemslab1.exception.custom.DuplicateValueException;
import com.example.informationsystemslab1.exception.custom.EntityInUseException;
import com.example.informationsystemslab1.exception.custom.EntityNotFoundException;
import com.example.informationsystemslab1.exception.custom.ImportRelationConflictException;
import com.example.informationsystemslab1.exception.custom.InvalidImportDataException;
import com.example.informationsystemslab1.exception.custom.InvalidRolePromotionException;
import com.example.informationsystemslab1.exception.custom.UsernameAlreadyExistsException;
import jakarta.validation.ConstraintViolationException;
import org.springframework.dao.InvalidDataAccessApiUsageException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(EntityNotFoundException.class)
    public ProblemDetail handleEntityNotFound(EntityNotFoundException ex) {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problemDetail.setTitle("Entity not found");
        return problemDetail;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleMethodArgumentNotValid(MethodArgumentNotValidException ex) {
        List<FieldErrorDto> errors = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> new FieldErrorDto(error.getField(), error.getDefaultMessage()))
                .toList();

        return buildValidationProblemDetail("Request validation failed", errors);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ProblemDetail handleConstraintViolation(ConstraintViolationException ex) {
        List<FieldErrorDto> violations = ex.getConstraintViolations().stream()
                .map(violation -> new FieldErrorDto(violation.getPropertyPath().toString(), violation.getMessage()))
                .toList();

        return buildValidationProblemDetail("Request validation failed", violations);
    }

    @ExceptionHandler(InvalidImportDataException.class)
    public ProblemDetail handleInvalidImportData(InvalidImportDataException ex) {
        List<ImportFieldErrorDto> errors = ex.getConstraintViolations().stream()
                .map(violation -> new ImportFieldErrorDto(
                        ex.getRecordNumber(),
                        violation.getPropertyPath().toString(),
                        violation.getMessage()
                ))
                .toList();

        return buildValidationProblemDetail(ex.getMessage(), errors);
    }

    @ExceptionHandler(ImportRelationConflictException.class)
    public ProblemDetail handleImportRelationConflict(ImportRelationConflictException ex) {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problemDetail.setTitle("Import conflict");
        problemDetail.setProperty("errors", List.of(
                new ImportFieldErrorDto(ex.getRecordNumber(), ex.getField(), ex.getMessage())
        ));
        return problemDetail;
    }

    @ExceptionHandler(DuplicateValueException.class)
    public ProblemDetail handleDuplicateValue(DuplicateValueException ex) {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problemDetail.setTitle("Duplicate value");
        problemDetail.setProperty("errors", List.of(new FieldErrorDto(ex.getField(), ex.getMessage())));
        return problemDetail;
    }

    //для ошибок с чтением и обработкой файла
    @ExceptionHandler({
            MissingServletRequestPartException.class,
            MaxUploadSizeExceededException.class,
            HttpMediaTypeNotSupportedException.class,
            ResponseStatusException.class
    })
    public ResponseEntity<ProblemDetail> handleRequestError(ErrorResponse error) {
        return new ResponseEntity<>(error.getBody(), error.getHeaders(), error.getStatusCode());
    }

    @ExceptionHandler(EntityInUseException.class)
    public ProblemDetail handleEntityInUse(EntityInUseException ex) {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problemDetail.setTitle("Entity still referenced");
        return problemDetail;
    }

    @ExceptionHandler(UsernameAlreadyExistsException.class)
    public ProblemDetail handleUsernameAlreadyExists(UsernameAlreadyExistsException ex) {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problemDetail.setTitle("Username already exists");
        return problemDetail;
    }

    @ExceptionHandler(InvalidRolePromotionException.class)
    public ProblemDetail handleInvalidRolePromotion(InvalidRolePromotionException ex) {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problemDetail.setTitle("Invalid role promotion");
        return problemDetail;
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ProblemDetail handleBadCredentials(BadCredentialsException ex) {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, "Invalid username or password");
        problemDetail.setTitle("Authentication failed");
        return problemDetail;
    }

    @ExceptionHandler(AuthenticationException.class)
    public ProblemDetail handleAuthentication(AuthenticationException ex) {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, "Authentication required");
        problemDetail.setTitle("Unauthorized");
        return problemDetail;
    }

    // нет/неверный CSRF-токен в POST/PUT/DELETE
    @ExceptionHandler(CsrfException.class)
    public ProblemDetail handleCsrf(CsrfException ex) {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, "Invalid or missing CSRF token");
        problemDetail.setTitle("CSRF check failed");
        return problemDetail;
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ProblemDetail handleAccessDenied(AccessDeniedException ex) {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, "Access denied");
        problemDetail.setTitle("Forbidden");
        return problemDetail;
    }

    //для ошибок с кривыми запросами pageble
    @ExceptionHandler(InvalidDataAccessApiUsageException.class)
    public ProblemDetail handleInvalidDataAccessApiUsage(InvalidDataAccessApiUsageException ex) {
        //из ex текст ошибки не вытаскиваем, возвращает gpql и клиенту не нужен, поэтому просто строка дублирующая title
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Invalid query parameter");
        problemDetail.setTitle("Invalid request parameters");
        return problemDetail;
    }

    private ProblemDetail buildValidationProblemDetail(String detail, List<?> errors) {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detail);
        problemDetail.setTitle("Validation failed");
        problemDetail.setProperty("errors", errors);
        return problemDetail;
    }

    private record FieldErrorDto(String field, String message) {}

    private record ImportFieldErrorDto(int record, String field, String message) {}
}
