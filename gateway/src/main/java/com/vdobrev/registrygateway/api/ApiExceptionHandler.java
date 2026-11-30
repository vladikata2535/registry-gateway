package com.vdobrev.registrygateway.api;

import com.vdobrev.registrygateway.registry.RegistryException;
import com.vdobrev.registrygateway.registry.RegistryFailure;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.lang.Nullable;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);
    private static final String ERROR_CODE = "errorCode";
    private static final String VIOLATIONS = "violations";

    @ExceptionHandler(RegistryException.class)
    ProblemDetail handleRegistryFailure(RegistryException exception) {
        var failure = exception.failure();
        log.warn("Registry call failed: {}", failure.code());
        return problem(statusOf(failure), describe(failure), failure.code());
    }

    @ExceptionHandler(CheckNotFoundException.class)
    ProblemDetail handleCheckNotFound(CheckNotFoundException exception) {
        return problem(HttpStatus.NOT_FOUND, exception.getMessage(), ErrorCode.CHECK_NOT_FOUND.name());
    }

    @ExceptionHandler(Exception.class)
    ProblemDetail handleUnexpected(Exception exception) {
        log.error("Unexpected error while handling request", exception);
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred",
                ErrorCode.INTERNAL_ERROR.name());
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException exception, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        var violations = exception.getFieldErrors().stream()
                .map(error -> new Violation(error.getField(), error.getDefaultMessage()))
                .toList();
        return handleExceptionInternal(exception, validationProblem(violations), headers, status, request);
    }

    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(
            HandlerMethodValidationException exception, HttpHeaders headers, HttpStatusCode status,
            WebRequest request) {
        var violations = exception.getParameterValidationResults().stream()
                .flatMap(result -> result.getResolvableErrors().stream()
                        .map(error -> new Violation(result.getMethodParameter().getParameterName(),
                                error.getDefaultMessage())))
                .toList();
        return handleExceptionInternal(exception, validationProblem(violations), headers,
                HttpStatus.BAD_REQUEST, request);
    }

    @Override
    protected ResponseEntity<Object> createResponseEntity(
            @Nullable Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        if (body instanceof ProblemDetail problem && !hasErrorCode(problem)) {
            problem.setProperty(ERROR_CODE, defaultErrorCode(statusCode));
        }
        return super.createResponseEntity(body, headers, statusCode, request);
    }

    private static ProblemDetail validationProblem(List<Violation> violations) {
        var problem = problem(HttpStatus.BAD_REQUEST, "Request validation failed",
                ErrorCode.VALIDATION_FAILED.name());
        problem.setProperty(VIOLATIONS, violations);
        return problem;
    }

    private static ProblemDetail problem(HttpStatus status, String detail, String errorCode) {
        var problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setProperty(ERROR_CODE, errorCode);
        return problem;
    }

    private static boolean hasErrorCode(ProblemDetail problem) {
        return problem.getProperties() != null && problem.getProperties().containsKey(ERROR_CODE);
    }

    private static String defaultErrorCode(HttpStatusCode statusCode) {
        if (statusCode.value() == HttpStatus.BAD_REQUEST.value()) {
            return ErrorCode.MALFORMED_REQUEST.name();
        }
        var status = HttpStatus.resolve(statusCode.value());
        return status == null ? ErrorCode.INTERNAL_ERROR.name() : status.name();
    }

    private static HttpStatus statusOf(RegistryFailure failure) {
        return switch (failure) {
            case TIMEOUT -> HttpStatus.GATEWAY_TIMEOUT;
            case UNAVAILABLE, CIRCUIT_OPEN -> HttpStatus.SERVICE_UNAVAILABLE;
            case REQUEST_REJECTED -> HttpStatus.BAD_GATEWAY;
        };
    }

    private static String describe(RegistryFailure failure) {
        return switch (failure) {
            case TIMEOUT -> "The identity registry did not respond in time";
            case UNAVAILABLE -> "The identity registry is currently unavailable";
            case CIRCUIT_OPEN -> "The identity registry is temporarily disabled after repeated failures";
            case REQUEST_REJECTED -> "The identity registry rejected the request";
        };
    }

    record Violation(String field, String message) {
    }
}
