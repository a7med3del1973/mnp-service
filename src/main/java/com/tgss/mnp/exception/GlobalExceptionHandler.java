package com.tgss.mnp.exception;

import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.TypeMismatchException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import tools.jackson.databind.exc.UnrecognizedPropertyException;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final String CODE = "code";
    private static final String ERRORS = "errors";

    public record FieldViolation(String field, String message) {
    }

    @ExceptionHandler(MissingOrganizationHeaderException.class)
    ProblemDetail handleMissingHeader(MissingOrganizationHeaderException ex) {
        return problem(HttpStatus.UNAUTHORIZED, "MISSING_ORGANIZATION_HEADER", ex.getMessage());
    }

    @ExceptionHandler(UnknownOrganizationException.class)
    ProblemDetail handleUnknownOrganization(UnknownOrganizationException ex) {
        return problem(HttpStatus.UNAUTHORIZED, "UNKNOWN_ORGANIZATION", ex.getMessage());
    }

    @ExceptionHandler(OperatorNotAllowedException.class)
    ProblemDetail handleOperatorNotAllowed(OperatorNotAllowedException ex) {
        return problem(HttpStatus.FORBIDDEN, "OPERATOR_NOT_ALLOWED", ex.getMessage());
    }

    @ExceptionHandler(UnknownPhoneNumberException.class)
    ProblemDetail handleUnknownPhoneNumber(UnknownPhoneNumberException ex) {
        return problem(HttpStatus.NOT_FOUND, "UNKNOWN_PHONE_NUMBER", ex.getMessage());
    }

    @ExceptionHandler(PortingRequestNotFoundException.class)
    ProblemDetail handlePortingRequestNotFound(PortingRequestNotFoundException ex) {
        return problem(HttpStatus.NOT_FOUND, "PORTING_REQUEST_NOT_FOUND", ex.getMessage());
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    ProblemDetail handleResourceNotFound(ResourceNotFoundException ex) {
        return problem(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", ex.getMessage());
    }

    @ExceptionHandler(PendingPortingRequestExistsException.class)
    ProblemDetail handlePendingRequestExists(PendingPortingRequestExistsException ex) {
        return problem(HttpStatus.CONFLICT, "PENDING_REQUEST_EXISTS", ex.getMessage());
    }

    @ExceptionHandler(InvalidPortingRequestStateException.class)
    ProblemDetail handleInvalidState(InvalidPortingRequestStateException ex) {
        return problem(HttpStatus.CONFLICT, "INVALID_REQUEST_STATE", ex.getMessage());
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    ProblemDetail handleConcurrentModification(OptimisticLockingFailureException ex) {
        return problem(HttpStatus.CONFLICT, "CONCURRENT_MODIFICATION",
                "The porting request was changed by someone else; reload it and try again");
    }

    @ExceptionHandler(SameOperatorPortingException.class)
    ProblemDetail handleSameOperator(SameOperatorPortingException ex) {
        return problem(HttpStatus.UNPROCESSABLE_CONTENT, "SAME_OPERATOR", ex.getMessage());
    }

    @ExceptionHandler(BusinessRuleException.class)
    ProblemDetail handleBusinessRule(BusinessRuleException ex) {
        return problem(HttpStatus.UNPROCESSABLE_CONTENT, "BUSINESS_RULE_VIOLATION", ex.getMessage());
    }

    @ExceptionHandler(Exception.class)
    ProblemDetail handleUnexpected(Exception ex) {
        log.error("Unhandled exception", ex);
        return internalError();
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<FieldViolation> violations = ex.getBindingResult().getFieldErrors().stream()
                .map(this::violation)
                .toList();
        return handleExceptionInternal(ex, validationFailed(violations), headers, status, request);
    }

    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<FieldViolation> violations = ex.getParameterValidationResults().stream()
                .flatMap(result -> violations(result).stream())
                .toList();
        Object body = status.is4xxClientError() ? validationFailed(violations) : null;
        return handleExceptionInternal(ex, body, headers, status, request);
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        ProblemDetail body;
        if (ex.getCause() instanceof UnrecognizedPropertyException unknown) {
            body = problem(HttpStatus.BAD_REQUEST, "UNKNOWN_FIELD", "The request body has an unknown field");
            body.setProperty(ERRORS, List.of(new FieldViolation(unknown.getPropertyName(), "unknown field")));
        } else {
            body = problem(HttpStatus.BAD_REQUEST, "MALFORMED_REQUEST", "The request body could not be read");
        }
        return handleExceptionInternal(ex, body, headers, status, request);
    }

    @Override
    protected ResponseEntity<Object> handleTypeMismatch(TypeMismatchException ex, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        String name = ex instanceof MethodArgumentTypeMismatchException mismatch
                ? mismatch.getName()
                : ex.getPropertyName();
        ProblemDetail body = problem(HttpStatus.BAD_REQUEST, "TYPE_MISMATCH",
                "The value of '" + name + "' has the wrong type");
        return handleExceptionInternal(ex, body, headers, status, request);
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        if (status.is5xxServerError()) {
            log.error("Request failed", ex);
            return super.handleExceptionInternal(ex, internalError(), headers, status, request);
        }
        ResponseEntity<Object> response = super.handleExceptionInternal(ex, body, headers, status, request);
        if (response != null && response.getBody() instanceof ProblemDetail problem && !hasCode(problem)) {
            String code = HttpStatus.valueOf(status.value()).name();
            problem.setProperty(CODE, code);
            log.warn("{} {}: {}", status.value(), code, problem.getDetail());
        }
        return response;
    }

    private static boolean hasCode(ProblemDetail problem) {
        return problem.getProperties() != null && problem.getProperties().containsKey(CODE);
    }

    private List<FieldViolation> violations(ParameterValidationResult result) {
        if (result instanceof ParameterErrors errors) {
            return errors.getFieldErrors().stream().map(this::violation).toList();
        }
        String name = result.getMethodParameter().getParameterName();
        return result.getResolvableErrors().stream()
                .map(error -> new FieldViolation(name, error.getDefaultMessage()))
                .toList();
    }

    private FieldViolation violation(FieldError error) {
        return new FieldViolation(error.getField(), error.getDefaultMessage());
    }

    private ProblemDetail validationFailed(List<FieldViolation> violations) {
        ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "The request is not valid");
        problem.setProperty(ERRORS, violations);
        return problem;
    }

    private static ProblemDetail problem(HttpStatus status, String code, String detail) {
        log.warn("{} {}: {}", status.value(), code, detail);
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setProperty(CODE, code);
        return problem;
    }

    private static ProblemDetail internalError() {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR,
                "An unexpected error occurred");
        problem.setProperty(CODE, "INTERNAL_ERROR");
        return problem;
    }
}
